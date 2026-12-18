"""The commands that move a mob through docs/mobs/workflow.md: next, claim, update, status and ship.

A claim is a branch `mob/<id>` pushed to the remote: a second push of the same
name is refused by the remote, which is the lock. An update of a merged mob is
a branch `update/<id>-<n>`, locked the same way. Git and gh run as argument
lists, never through a shell.
"""
import json
import re
from dataclasses import dataclass
import shutil
import subprocess
import sys
import tomllib
from pathlib import Path

from . import check, items, review

REMOTE = "origin"
BASE = "main"
NOT_IDEAS = ("README.md", "TEMPLATE.md")
TOML_BLOCK = re.compile(r"```toml\n(.*?)```", re.S)
ISSUE_LINE = re.compile(r"^Issue: \S*/issues/(\d+)\s*$", re.M)
UPDATE_BRANCH = re.compile(r"^update/([a-z0-9_]+)-(\d+)$")
ISSUE_MOB = re.compile(r"\(([a-z0-9_]+)\)")    # the mob id in an issue title "<Name> (<id>): ..."
WORK_LABELS = ("animations", "variants")         # issues of work on a merged mob that anyone may pick
STATUS_TEXT = 3000                               # characters of a pull request review or comment that status prints
SKILLS = {"concept": "mob-concept", "model": "mob-model", "texture": "mob-texture", "animated": "mob-animation"}
# The mob's feedback note, feedback/<id>.md, written last before ship: these headings, each with text under it.
FEEDBACK_HEADINGS = ("What worked well", "What did not work", "Tips and tricks", "Problems found")


@dataclass(frozen=True)
class Kind:
    """A kind of asset the workflow carries from an idea to a pull request."""
    name: str          # the word for it, and its branch's prefix: mob/<id>, item/<id>
    folder: str        # where its assets lie: mobs/<id>/
    card: str          # its card's file name
    backlog: str       # where its ideas wait
    guide: str         # its workflow guide


MOB = Kind("mob", "mobs", "mob.toml", "backlog", "docs/mobs/workflow.md")
ITEM = Kind("item", items.FOLDER, items.CARD, "backlog/items", "docs/items/workflow.md")
ITEM_STEPS = {"concept": "write concept.md and settle the card (the item-concept skill)",
              "icon": "draw the sprite in icon.py and build it (the item-icon skill)",
              "held": "settle how it is held: the card's held (the item-held skill)"}


class WorkflowError(Exception):
    """A step that cannot go on; the message says why and what to do."""


def git(root: Path, *args: str, check_ok: bool = True) -> subprocess.CompletedProcess:
    exe = shutil.which("git")
    if exe is None:
        raise WorkflowError("git is not installed or not on PATH (docs/setup.md, step 2)")
    done = subprocess.run([exe, *args], cwd=root, capture_output=True, text=True)
    if check_ok and done.returncode != 0:
        raise WorkflowError(f"git {' '.join(args)} failed: {(done.stderr or done.stdout).strip()}")
    return done


def gh_json(root: Path, *args: str):
    """The JSON a gh command prints, or None if gh is not installed or fails. Not covered by the tests."""
    exe = shutil.which("gh")
    if exe is None:
        return None
    done = subprocess.run([exe, *args], cwd=root, capture_output=True, text=True)
    try:
        return json.loads(done.stdout) if done.returncode == 0 else None
    except ValueError:
        return None


def run_gh(root: Path, *args: str) -> bool:
    """Run the GitHub CLI if it is installed; False if it is not or it fails. Not covered by the tests."""
    exe = shutil.which("gh")
    if exe is None:
        return False
    done = subprocess.run([exe, *args], cwd=root, capture_output=True, text=True)
    if done.returncode != 0:
        print(f"gh {args[0]} {args[1]} failed: {(done.stderr or done.stdout).strip()}")
        return False
    if done.stdout.strip():
        print(done.stdout.strip())
    return True


def remote_url(root: Path, remote: str) -> str:
    done = git(root, "remote", "get-url", remote, check_ok=False)
    if done.returncode != 0:
        raise WorkflowError(f"there is no remote '{remote}'. Clone the repository from GitHub, or add it: "
                            f"git remote add {remote} <url>")
    return done.stdout.strip()


def fetch(root: Path, remote: str) -> None:
    remote_url(root, remote)
    git(root, "fetch", "--prune", remote)


def claimed(root: Path, remote: str, kind: Kind = MOB) -> set:
    """The ids with a branch mob/<id> (item/<id> for items) on the remote, as of the last fetch."""
    refs = git(root, "for-each-ref", "--format=%(refname)", f"refs/remotes/{remote}/{kind.name}/").stdout.split()
    return {ref.rsplit("/", 1)[-1] for ref in refs}


def mob_of_branch(branch: str) -> str | None:
    """The mob a branch works on: mob/<id> (a claim) or update/<id>-<n> (an update); None for other branches."""
    for kind in (MOB, ITEM):
        if branch.startswith(kind.name + "/"):
            return branch[len(kind.name) + 1:]
    m = UPDATE_BRANCH.match(branch)
    return m.group(1) if m else None


def update_branches(root: Path, remote: str, mob_id: str) -> list:
    """The branches update/<id>-<n> on the remote as of the last fetch, oldest first."""
    refs = git(root, "for-each-ref", "--format=%(refname)", f"refs/remotes/{remote}/update/").stdout.split()
    found = [ref.split("/", 3)[3] for ref in refs]
    found = [b for b in found if (m := UPDATE_BRANCH.match(b)) and m.group(1) == mob_id]
    return sorted(found, key=lambda b: int(UPDATE_BRANCH.match(b).group(2)))


def unmerged(root: Path, remote: str, base: str, branch: str) -> bool:
    """Whether the remote's branch has work its base does not (its pull request is not merged): commits the base
    lacks, unless a pull request merged the branch exactly as it stands. A squash or rebase merge puts new commits
    on the base, so the branch's own commits never reach it (#406). Without gh this cannot be asked, and the branch
    counts as unmerged."""
    if not git(root, "rev-list", "--max-count=1", f"{remote}/{base}..{remote}/{branch}").stdout.strip():
        return False
    return not merged_as_it_stands(root, remote, base, branch)


def merged_as_it_stands(root: Path, remote: str, base: str, branch: str) -> bool:
    """Whether a pull request merged into the base on GitHub had the remote branch's current tip as its head. A
    commit pushed after the merge is not merged, so the branch is still in work then; nor does a merge into any
    other branch count, as the base may never receive it."""
    tip = git(root, "rev-parse", f"{remote}/{branch}").stdout.strip()
    pulls = gh_json(root, "pr", "list", "--head", branch, "--base", base, "--state", "merged", "--json", "headRefOid",
                    "--limit", "20")
    return any(isinstance(p, dict) and p.get("headRefOid") == tip for p in pulls or [])


def merged_mob(root: Path, remote: str, base: str, mob_id: str, kind: Kind = MOB) -> bool:
    """Whether the mob (or item) is on the remote's base branch, as of the last fetch."""
    return git(root, "cat-file", "-e", f"{remote}/{base}:{kind.folder}/{mob_id}/{kind.card}",
               check_ok=False).returncode == 0


def read_idea(path: Path) -> tuple:
    """(the idea's TOML block as text, its fields)."""
    text = path.read_text(encoding="utf-8")
    m = TOML_BLOCK.search(text)
    if m is None:
        raise WorkflowError(f"{path.name} has no ```toml block; backlog/TEMPLATE.md shows the format")
    try:
        return m.group(1), tomllib.loads(m.group(1))
    except tomllib.TOMLDecodeError as e:
        raise WorkflowError(f"{path.name}: its TOML block is not valid ({e})")


def ideas(root: Path, kind: Kind = MOB) -> list:
    folder = root / kind.backlog
    return sorted(p.stem for p in folder.glob("*.md") if p.name not in NOT_IDEAS) if folder.is_dir() else []


def free_ideas(root: Path, remote: str = REMOTE, kind: Kind = MOB) -> list:
    fetch(root, remote)
    taken = claimed(root, remote, kind)
    return [i for i in ideas(root, kind) if i not in taken]


def kind_of(root: Path, asset_id: str, remote: str = REMOTE) -> Kind:
    """Whether the id is an item's: it has a folder in items/, an idea in backlog/items/ or a branch item/<id>,
    and there is no mob of that id. As of the last fetch."""
    if (root / MOB.folder / asset_id).is_dir() or (root / MOB.backlog / f"{asset_id}.md").is_file():
        return MOB
    item = ((root / ITEM.folder / asset_id).is_dir() or (root / ITEM.backlog / f"{asset_id}.md").is_file()
            or git(root, "rev-parse", "--verify", "--quiet", f"refs/remotes/{remote}/item/{asset_id}",
                   check_ok=False).returncode == 0)
    return ITEM if item else MOB


def item_card_text(block: str, author: str) -> str:
    """The item card: the idea's fields, then what a claim adds, then the idea's tables."""
    lines = [line for line in block.splitlines() if not line.startswith("# Copy these")]
    first_table = next((i for i, line in enumerate(lines) if line.startswith("[")), len(lines))
    added = ['stage = "concept"', "palettes = []", f"authors = [{json.dumps(author)}]",
             'tools = "icon.py with a coding agent"']
    head = lines[:first_table]
    while head and not head[-1].strip():
        head.pop()
    return "\n".join(head + added + [""] + lines[first_table:]).rstrip() + "\n"


def card_text(block: str, author: str) -> str:
    """The mob card: the idea's fields, then what a claim adds, then the idea's tables."""
    lines = [line for line in block.splitlines() if not line.startswith("# Copy these")]
    first_table = next((i for i, line in enumerate(lines) if line.startswith("[")), len(lines))
    added = ['stage = "concept"', 'source = "script"', "palettes = []",
             f"authors = [{json.dumps(author)}]", 'tools = "build.py with a coding agent"']
    head = lines[:first_table]
    while head and not head[-1].strip():
        head.pop()
    return "\n".join(head + added + [""] + lines[first_table:]).rstrip() + "\n"


def start_point(root: Path) -> list:
    """The arguments of git switch that come back to where the checkout is: its branch, or its commit in a
    worktree made detached at the remote's main (docs/mobs/workflow.md#0-pull-first-in-a-worktree-of-the-mobs-own)."""
    branch = git(root, "rev-parse", "--abbrev-ref", "HEAD").stdout.strip()
    if branch != "HEAD":
        return [branch]
    return ["--detach", git(root, "rev-parse", "HEAD").stdout.strip()]


def claim(root: Path, mob_id: str, remote: str = REMOTE, base: str = BASE, kind: Kind = MOB) -> str:
    """Claim an idea: branch mob/<id> from <remote>/<base>, the card in mobs/<id>/, push (the lock),
    draft pull request. Returns the branch name. An item's is item/<id>, with its card in items/<id>/."""
    if git(root, "status", "--porcelain", "--untracked-files=no").stdout.strip():
        raise WorkflowError("there are uncommitted changes; commit or stash them first")
    fetch(root, remote)
    branch = f"{kind.name}/{mob_id}"
    if mob_id in claimed(root, remote, kind):
        raise WorkflowError(f"'{mob_id}' is already claimed ({remote}/{branch}); pick another with: "
                            "python tools/assets.py next")
    start = start_point(root)
    upstream = f"{remote}/{base}"
    has_base = git(root, "rev-parse", "--verify", "--quiet", upstream, check_ok=False).returncode == 0
    git(root, "switch", "-c", branch, upstream if has_base else "HEAD")

    def abandon(message):
        git(root, "switch", "--force", *start)
        git(root, "branch", "-D", branch)
        return WorkflowError(message)

    idea = root / kind.backlog / f"{mob_id}.md"
    if not idea.exists():
        raise abandon(f"there is no idea {kind.backlog}/{mob_id}.md on {upstream if has_base else start}; "
                      "run: python tools/assets.py next")
    try:
        block, fields = read_idea(idea)
    except WorkflowError as e:
        raise abandon(str(e))
    if fields.get("id") != mob_id:
        raise abandon(f"{kind.backlog}/{mob_id}.md says id = {fields.get('id')!r}; make it '{mob_id}'")
    issue = ISSUE_LINE.search(idea.read_text(encoding="utf-8"))
    author = git(root, "config", "user.name", check_ok=False).stdout.strip() or "unknown"
    folder = root / kind.folder / mob_id
    folder.mkdir(parents=True, exist_ok=True)
    git(root, "mv", f"{kind.backlog}/{mob_id}.md", f"{kind.folder}/{mob_id}/idea.md")
    if (root / kind.backlog / "concepts" / f"{mob_id}.png").exists():
        git(root, "mv", f"{kind.backlog}/concepts/{mob_id}.png", f"{kind.folder}/{mob_id}/concept.png")
    card = item_card_text(block, author) if kind is ITEM else card_text(block, author)
    (folder / kind.card).write_text(card, encoding="utf-8", newline="\n")
    git(root, "add", f"{kind.folder}/{mob_id}")
    git(root, "commit", "-m", f"Claim {mob_id}")
    # The lease with nothing after ':' lets the push only create the branch, never update one.
    pushed = git(root, "push", f"--force-with-lease=refs/heads/{branch}:", "--set-upstream", remote,
                 f"{branch}:refs/heads/{branch}", check_ok=False)
    if pushed.returncode != 0:
        raise abandon(f"the push of {branch} was refused, so someone else claimed '{mob_id}' first "
                      f"(or the remote cannot be written): {pushed.stderr.strip()}")
    name = fields.get("name", mob_id)
    body = f"Claims `{mob_id}`. Made by following {kind.guide}; ready for review when marked ready."
    if issue:
        body += f"\n\nCloses #{issue.group(1)}."
    if not run_gh(root, "pr", "create", "--draft", "--base", base, "--head", branch,
                  "--title", f"{name} ({mob_id})", "--body", body):
        print("Open the draft pull request yourself: " + compare_url(remote_url(root, remote), base, branch)
              + "  (choose 'Create draft pull request'" + (f"; add 'Closes #{issue.group(1)}' to its description"
                                                           if issue else "") + ")")
    if issue and not run_gh(root, "issue", "edit", issue.group(1), "--remove-label", "status: free",
                            "--add-label", "status: concept", "--add-assignee", "@me"):
        print(f"Set issue #{issue.group(1)} to 'status: concept' and assign yourself on GitHub ({kind.guide})")
    return branch


def free_work(root: Path) -> list | None:
    """The open issues labelled one of WORK_LABELS and 'status: free' as (number, mob id, title), or None without
    gh. Not covered by the tests."""
    work = set()
    for label in WORK_LABELS:
        found = gh_json(root, "issue", "list", "--state", "open", "--label", label, "--label", "status: free",
                        "--json", "number,title", "--limit", "100")
        if found is None:
            return None
        work |= {(i["number"], m.group(1) if (m := ISSUE_MOB.search(i["title"])) else None, i["title"]) for i in found}
    return sorted(work)


def update(root: Path, mob_id: str, reason: str, remote: str = REMOTE, base: str = BASE,
           work_issue: int | None = None) -> str:
    """Start an update of a merged mob: branch update/<id>-<n> from <remote>/<base>, the mob taken back to just
    before Ship (its approvals stand), push (the lock), draft pull request. With an issue (one of free_work), the
    pull request closes it and the issue is assigned to you with 'status: animated'. Returns the branch name."""
    reason = " ".join(reason.split())
    if not reason:
        raise WorkflowError("say what the update is for, in English: --reason \"...\"")
    if git(root, "status", "--porcelain", "--untracked-files=no").stdout.strip():
        raise WorkflowError("there are uncommitted changes; commit or stash them first")
    fetch(root, remote)
    upstream = f"{remote}/{base}"
    if not merged_mob(root, remote, base, mob_id):
        if mob_id in claimed(root, remote):
            raise WorkflowError(f"'{mob_id}' is not merged yet; it is in work on mob/{mob_id}: continue it there "
                                "(docs/mobs/workflow.md#continuing-a-mob)")
        raise WorkflowError(f"there is no mob '{mob_id}' on {upstream}")
    earlier = update_branches(root, remote, mob_id)
    still_open = [b for b in earlier if unmerged(root, remote, base, b)]
    if still_open:
        raise WorkflowError(f"an update of '{mob_id}' is open on {still_open[-1]}; continue it in its worktree: "
                            f"git worktree add .worktrees/{mob_id} "
                            f"{still_open[-1]} (docs/mobs/workflow.md#continuing-a-mob). If its pull request was closed "
                            "without merging, the owner deletes that branch first. If it was merged, gh must be "
                            "installed and logged in to see that (gh auth status)")
    number = int(UPDATE_BRANCH.match(earlier[-1]).group(2)) + 1 if earlier else 1
    branch = f"update/{mob_id}-{number}"
    start = start_point(root)
    git(root, "switch", "-c", branch, upstream)

    def abandon(message):
        git(root, "switch", "--force", *start)
        git(root, "branch", "-D", branch)
        return WorkflowError(message)

    folder = root / "mobs" / mob_id
    review.start_update(folder, reason)
    git(root, "add", f"mobs/{mob_id}")
    git(root, "commit", "-m", f"Start an update of {mob_id}")
    pushed = git(root, "push", f"--force-with-lease=refs/heads/{branch}:", "--set-upstream", remote,
                 f"{branch}:refs/heads/{branch}", check_ok=False)
    if pushed.returncode != 0:
        raise abandon(f"the push of {branch} was refused, so someone else started this update of '{mob_id}' "
                      f"first (or the remote cannot be written): {pushed.stderr.strip()}")
    review.mark_events_seen(folder)
    name = review.read_card(folder).get("name", mob_id)
    body = (f"Updates `{mob_id}`: {reason}\n\nMade by following docs/mobs/workflow.md (updating a merged mob); "
            "ready for review when marked ready.")
    idea = folder / "idea.md"
    issue = ISSUE_LINE.search(idea.read_text(encoding="utf-8")) if idea.is_file() else None
    if issue:
        body += f"\n\nThe mob's issue: #{issue.group(1)}."
    if work_issue:
        body += f"\n\nCloses #{work_issue}."
    if not run_gh(root, "pr", "create", "--draft", "--base", base, "--head", branch,
                  "--title", f"{name} ({mob_id}): update", "--body", body):
        print("Open the draft pull request yourself: " + compare_url(remote_url(root, remote), base, branch)
              + "  (choose 'Create draft pull request'" + (f"; add 'Closes #{work_issue}' to its description"
                                                           if work_issue else "") + ")")
    if work_issue and not run_gh(root, "issue", "edit", str(work_issue), "--remove-label", "status: free",
                                 "--add-label", "status: animated", "--add-assignee", "@me"):
        print(f"Set issue #{work_issue} to 'status: animated' and assign yourself on GitHub "
              "(docs/mobs/workflow.md#picking-an-open-issue)")
    return branch


def compare_url(url: str, base: str, branch: str) -> str:
    """The GitHub page that opens a pull request, from an https or ssh remote URL."""
    m = re.match(r"^(?:https://github\.com/|git@github\.com:|ssh://git@github\.com/)([^/]+/[^/]+?)(?:\.git)?/?$", url)
    if m is None:
        return f"(remote {url} is not on GitHub; open a pull request from {branch} into {base} there)"
    return f"https://github.com/{m.group(1)}/compare/{base}...{branch}?expand=1"


def feedback_refusal(root: Path, mob_id: str) -> str | None:
    """Why feedback/<id>.md is not the mob's feedback note yet: missing, a heading missing or one without text."""
    name = f"feedback/{mob_id}.md"
    path = root / name
    if not path.is_file():
        problem = f"{name} is missing"
    else:
        sections, current = {}, None
        for line in path.read_text(encoding="utf-8").splitlines():
            if line.startswith(("# ", "## ")):
                current = line[3:].strip() if line.startswith("## ") else None
                sections.setdefault(current, False)
            elif current is not None and line.strip():
                sections[current] = True
        missing = [f"'## {h}'" for h in FEEDBACK_HEADINGS if h not in sections]
        empty = [f"'## {h}'" for h in FEEDBACK_HEADINGS if sections.get(h) is False]
        if not missing and not empty:
            return None
        problem = " and ".join(([f"{name} has no heading {', '.join(missing)}"] if missing else [])
                               + ([f"{name} has nothing under {', '.join(empty)}"] if empty else []))
    return (f"{problem}; write the mob's feedback note with the headings "
            + ", ".join(f"'## {h}'" for h in FEEDBACK_HEADINGS)
            + ", each with at least one line (a line such as 'Nothing.' is fine), as feedback/README.md describes")


def ship_refusals(root: Path, mob_id: str, kind: Kind = MOB) -> list:
    """Why the mob (or item) cannot ship yet; empty when it can."""
    refusals = items.check_item(root, mob_id) if kind is ITEM else check.check_mob(root, mob_id)
    folder = root / kind.folder / mob_id
    if not folder.is_dir():
        return refusals
    if kind is ITEM and review.card_stage(folder) != review.stages_of(folder)[-1]:
        refusals.append(f"the card's stage is '{review.card_stage(folder)}', not the item's last, "
                        f"'{review.stages_of(folder)[-1]}'; finish the stages first")
    if kind is MOB and review.card_stage(folder) == "animated":
        for kind, names in (("form", review.form_names(folder)), ("variant", review.variant_names(folder))):
            for name in names:
                if not (folder / f"{mob_id}_{name}.bbmodel").is_file():
                    refusals.append(f"the {kind} '{name}' in the card is not built; run: python tools/assets.py "
                                    f"build {mob_id} --{kind} {name}, or remove it from the card")
        files = review.model_files(folder)
        for name in review.wanted_looks(folder):
            file, coat = review.split_look(name)
            if coat and file in files and f"{file.removesuffix('.bbmodel')}_{coat}" not in review.texture_names(
                    folder / file):
                refusals.append(f"{file} has no texture of the coat '{coat}'; add the coats in build.py "
                                "(docs/mobs/building.md#coats) and build again")
    data = review.load_notes(folder)
    for note in review.open_notes(data):
        what = "has a revert request; undo that change and answer" if note["status"] == "revert" else "is open; answer"
        refusals.append(f"note #{note['number']} {what} it with: python tools/assets.py notes {mob_id} "
                        f"--resolve {note['number']} --reply \"...\"")
    done = review.progress(data["events"], review.stages_of(folder))
    if not done["shipped"]:
        refusals.append("the contributor has not pressed Ship on the review page; wait with: "
                        f"python tools/assets.py notes {mob_id} --wait")
    elif done["detour"]:
        refusals.append(f"the contributor reopened stage '{done['detour']['stage']}'; change it, answer the notes and "
                        f"wait for their confirm with: python tools/assets.py notes {mob_id} --wait")
    feedback = feedback_refusal(root, mob_id)
    if feedback:
        refusals.append(feedback)
    return refusals


def ship(root: Path, mob_id: str, remote: str = REMOTE, kind: Kind = MOB) -> None:
    """Commit the mob, push it and mark the pull request ready, once ship_refusals() is empty. On the claim's
    branch mob/<id>, or on an update's update/<id>-<n>."""
    branch = git(root, "rev-parse", "--abbrev-ref", "HEAD").stdout.strip()
    if mob_of_branch(branch) != mob_id:
        raise WorkflowError(f"you are on '{branch}'; ship from the {kind.name}'s worktree on {kind.name}/{mob_id}"
                            + (f" (or the open update/{mob_id}-<n>)" if kind is MOB else "")
                            + f": cd .worktrees/{mob_id}")
    refusals = ship_refusals(root, mob_id, kind)
    if refusals:
        raise WorkflowError("not shipped:\n  " + "\n  ".join(refusals))
    remote_url(root, remote)
    review.mark_shipped(root / kind.folder / mob_id)     # from now on the agent cannot take the Ship back
    paths = [f"{kind.folder}/{mob_id}"] + (["style/palettes"] if (root / "style" / "palettes").is_dir() else [])
    paths += [f"feedback/{mob_id}.md"]
    paths += sorted(p.relative_to(root).as_posix() for p in (root / "feedback").glob(f"{mob_id}-*.md"))
    git(root, "add", "--", *paths)
    if git(root, "diff", "--cached", "--quiet", check_ok=False).returncode != 0:
        git(root, "commit", "-m", f"Ship {mob_id}" if branch.startswith(kind.name + "/") else f"Ship the update of {mob_id}")
    git(root, "push", remote, f"{branch}:refs/heads/{branch}")
    if not run_gh(root, "pr", "ready", branch):
        print(f"Pushed {branch}. Mark its pull request 'Ready for review' on GitHub.")


def where_in_work(root: Path, mob_id: str, remote: str = REMOTE, base: str = BASE, kind: Kind = MOB) -> tuple:
    """(the branch the mob is in work on, or None; a sentence saying where it is), as of the last fetch: an
    open update, else its claim's branch while unmerged, else nowhere (merged, or neither claimed nor merged)."""
    still_open = [b for b in update_branches(root, remote, mob_id) if unmerged(root, remote, base, b)] \
        if kind is MOB else []
    if still_open:
        return still_open[-1], f"an update is open on {still_open[-1]}"
    claim_branch = f"{kind.name}/{mob_id}"
    has_claim = mob_id in claimed(root, remote, kind)
    if merged_mob(root, remote, base, mob_id, kind):
        if has_claim and unmerged(root, remote, base, claim_branch):
            return claim_branch, f"merged into {base}, with later commits on {claim_branch} not merged yet"
        if kind is ITEM:
            return None, f"merged into {base}; nothing is in work (updating a merged item is not built yet)"
        return None, f"merged into {base}; nothing is in work (an update starts with: python tools/assets.py " \
                     f"update {mob_id} --reason \"...\")"
    if has_claim:
        return claim_branch, f"claimed, in work on {claim_branch}"
    if mob_id in ideas(root, kind):
        return None, f"a free idea in {kind.backlog}/, not claimed yet"
    raise WorkflowError(f"there is no mob, item or idea '{mob_id}' (on {remote}/{base} or a branch of {remote})")


def item_next_step(root: Path, item_id: str, pr: dict | None = None) -> str:
    """What to do next on the item's branch, from its card and review/notes.json (and its pull request)."""
    folder = root / ITEM.folder / item_id
    stage, stages = review.card_stage(folder), review.stages_of(folder)
    data = review.load_notes(folder)
    done = review.progress(data["events"], stages)
    notes = review.open_notes(data)
    wait = f"python tools/assets.py notes {item_id} --wait"
    if done["detour"]:
        return (f"stage '{done['detour']['stage']}' is reopened (a detour): change it, build, answer the notes, hand "
                f"it over and wait for the reviewer's confirm: {wait}")
    if notes:
        return f"answer the open notes {', '.join('#' + str(n['number']) for n in notes)}, then wait: {wait}"
    ships = [e for e in data["events"] if e["kind"] == "ship"]
    if done["shipped"] and ships and not ships[-1].get("committed"):
        return f"the reviewer pressed Ship and it is not shipped yet: build, check and ship ({ITEM.guide}#ship)"
    if done["shipped"]:
        if pr and (pr.get("reviewDecision") == "CHANGES_REQUESTED" or pr.get("comments") or pr.get("reviews")):
            return ("shipped; read the owner's review and comments on the pull request and make what they ask "
                    "for on this branch")
        return "shipped: the owner reviews and merges the pull request; nothing to do until they ask for changes"
    if stage in done["approved"] and stage != stages[-1]:
        following = stages[stages.index(stage) + 1]
        return (f"stage '{stage}' is approved: commit and push it, then set the card's stage to '{following}' and "
                f"{ITEM_STEPS[following]}")
    return f"stage '{stage}' is in work: {ITEM_STEPS.get(stage, ITEM.guide)}, hand it over on the page and wait: {wait}"


def next_step(root: Path, mob_id: str, pr: dict | None = None) -> str:
    """What to do next on the mob's branch, from its card and review/notes.json (and its pull request)."""
    folder = root / "mobs" / mob_id
    stage = review.card_stage(folder)
    data = review.load_notes(folder)
    done = review.progress(data["events"])
    notes = review.open_notes(data)
    skill = SKILLS.get(stage, "mob-concept")
    if done["detour"]:
        stage_back = done["detour"]["stage"]
        return (f"stage '{stage_back}' is reopened (a detour): change it with the {SKILLS[stage_back]} skill, rebuild, "
                f"answer the notes, hand it over and wait for the reviewer's confirm (docs/mobs/workflow.md#back-to-an-earlier-stage)")
    if notes:
        return (f"answer the open notes {', '.join('#' + str(n['number']) for n in notes)} with the skill of each "
                f"note's stage, then wait: python tools/assets.py notes {mob_id} --wait")
    ships = [e for e in data["events"] if e["kind"] == "ship"]
    if done["shipped"] and ships and not ships[-1].get("committed"):
        return ("the reviewer pressed Ship and it is not shipped yet: preview, check and ship "
                "(docs/mobs/workflow.md#4-ship)")
    if done["shipped"]:
        if pr and (pr.get("reviewDecision") == "CHANGES_REQUESTED" or pr.get("comments") or pr.get("reviews")):
            return ("shipped; read the owner's review and comments on the pull request and make what they ask "
                    "for on this branch (docs/mobs/workflow.md#the-owners-change-requests)")
        return "shipped: the owner reviews and merges the pull request; nothing to do until they ask for changes"
    kinds = [e["kind"] for e in data["events"]]
    if review.UPDATE in kinds and "ship" not in kinds[len(kinds) - kinds[::-1].index(review.UPDATE):]:
        return ("an update: change what it is for, rebuild, hand it over on the page and wait for notes and Ship "
                "(the mob-update skill)")
    if stage in done["approved"] and stage != review.STAGES[-1]:
        following = review.STAGES[review.STAGES.index(stage) + 1]
        return (f"stage '{stage}' is approved: commit and push it, then set the card's stage to '{following}' and "
                f"go on with the {SKILLS[following]} skill (docs/mobs/workflow.md#3-show-it-ask-change-answer)")
    if stage == review.STAGES[-1] and stage in done["approved"]:
        return "the animated stage is approved: build the forms and coats (docs/mobs/workflow.md#the-variants-step), then wait"
    return (f"stage '{stage}' is in work: go on with the {skill} skill, hand it over on the page and wait "
            f"(docs/mobs/workflow.md#3-show-it-ask-change-answer)")


def status(root: Path, mob_id: str, remote: str = REMOTE, base: str = BASE, kind: Kind = MOB) -> list:
    """Where the mob is and what to do next, as lines: its branch, card stage, approvals, notes and pull request.
    Reads only; it fetches the remote."""
    fetch(root, remote)
    branch, where = where_in_work(root, mob_id, remote, base, kind)
    here = git(root, "rev-parse", "--abbrev-ref", "HEAD").stdout.strip()
    lines = [f"{mob_id}: {where}", f"you are on: {here}"]
    if branch is None:
        return lines
    if here != branch:
        lines.append(f"next: go into its worktree (cd .worktrees/{mob_id}; or make it from the main checkout: "
                     f"git worktree add .worktrees/{mob_id} {branch}), git pull, git merge {remote}/{base}, then run "
                     f"status again there ({kind.guide})")
        return lines
    behind = git(root, "rev-list", "--count", f"HEAD..{remote}/{branch}").stdout.strip()
    folder = root / kind.folder / mob_id
    data = review.load_notes(folder)
    done = review.progress(data["events"], review.stages_of(folder))
    variants = [] if kind is ITEM else review.form_names(folder) + review.coat_names(folder) + review.variant_names(folder)
    lines.append(f"card: stage = \"{review.card_stage(folder)}\"; approved on the page: "
                 f"{', '.join(done['approved']) or 'nothing'}; {'shipped' if done['shipped'] else 'not shipped'}"
                 + (f"; forms and coats: {', '.join(variants)}" if variants else ""))
    if done["detour"]:
        lines.append(f"reopened: stage '{done['detour']['stage']}'")
    notes = review.open_notes(data)
    lines.append("open notes: " + (", ".join(f"#{n['number']} ({n.get('stage', '?')})" for n in notes) or "none"))
    for event in data["events"][-3:]:
        lines.append("event: " + review.event_text(event))
    try:
        port = json.loads(review.server_path(folder).read_text(encoding="utf-8"))["port"]
        lines.append(f"review page: http://127.0.0.1:{port}/ (if it does not open: python tools/assets.py review {mob_id})")
    except (OSError, ValueError, KeyError, TypeError):
        lines.append(f"review page: not running; start it: python tools/assets.py review {mob_id}")
    pr = gh_json(root, "pr", "view", branch, "--json",
                 "number,url,state,isDraft,reviewDecision,reviews,comments")
    if pr:
        state = "draft" if pr.get("isDraft") else pr.get("state", "?").lower()
        lines.append(f"pull request: #{pr.get('number')} {pr.get('url')} ({state}"
                     + (f", {pr['reviewDecision'].lower().replace('_', ' ')}" if pr.get("reviewDecision") else "") + ")")
        said = [(r.get("submittedAt") or "", r.get("author", {}).get("login", "?"), r.get("state", "").lower(),
                 r.get("body") or "") for r in pr.get("reviews") or []]
        said += [(c.get("createdAt") or "", c.get("author", {}).get("login", "?"), "comment", c.get("body") or "")
                 for c in pr.get("comments") or []]
        for at, who, kind, body in sorted(said)[-5:]:
            text = " ".join(body.split())
            lines.append(f"  {at} {who} ({kind}): {text[:STATUS_TEXT]}{'...' if len(text) > STATUS_TEXT else ''}")
    else:
        lines.append("pull request: not found with gh (look on GitHub)")
    if behind not in ("", "0"):
        lines.append(f"next: git pull ({behind} commits on {remote}/{branch} are not here yet), then status again")
    else:
        lines.append("next: " + (item_next_step if kind is ITEM else next_step)(root, mob_id, pr))
    return lines


def add_parsers(sub) -> None:
    p = sub.add_parser("next", help="list the backlog ideas nobody has claimed and the free open issues of work on "
                                    "merged mobs (fetches the remote)")
    p.add_argument("--remote", default=REMOTE)
    p.set_defaults(run=cmd_next)
    p = sub.add_parser("claim", help="claim an idea: push branch mob/<id>, make its card, open a draft pull request")
    p.add_argument("mob")
    p.add_argument("--remote", default=REMOTE)
    p.add_argument("--base", default=BASE, help=f"the branch the pull request goes into (default {BASE})")
    p.set_defaults(run=cmd_claim)
    p = sub.add_parser("update", help="start an update of a merged mob: push branch update/<id>-<n>, the mob as "
                                      "just before Ship, a draft pull request")
    p.add_argument("mob")
    p.add_argument("--reason", required=True, help="what the update is for, in English")
    p.add_argument("--issue", type=int, help="the open issue this update does (from next): the pull request closes "
                                             "it, and it is assigned to you")
    p.add_argument("--remote", default=REMOTE)
    p.add_argument("--base", default=BASE, help=f"the branch the pull request goes into (default {BASE})")
    p.set_defaults(run=cmd_update)
    p = sub.add_parser("status", help="where a mob is and what to do next: branch, stage, approvals, notes, pull "
                                      "request (fetches the remote, changes nothing)")
    p.add_argument("mob")
    p.add_argument("--remote", default=REMOTE)
    p.add_argument("--base", default=BASE)
    p.set_defaults(run=cmd_status)
    p = sub.add_parser("ship", help="after Ship on the review page: check, commit, push, mark the pull request ready")
    p.add_argument("mob")
    p.add_argument("--remote", default=REMOTE)
    p.set_defaults(run=cmd_ship)


def cmd_next(args) -> int:
    try:
        free = free_ideas(args.root, args.remote)
        free_items = free_ideas(args.root, args.remote, ITEM)
    except WorkflowError as e:
        sys.exit(str(e))
    for item_id in free_items:
        try:
            fields = read_idea(args.root / ITEM.backlog / f"{item_id}.md")[1]
        except WorkflowError as e:
            print(f"item  {item_id}  ({e})")
            continue
        print(f"item  {item_id}  {fields.get('name', '')}: {fields.get('what', '')}")
    work = free_work(args.root)
    if work is None:
        print(f"(open issues labelled {' or '.join(WORK_LABELS)} not listed: gh is not installed or failed; see "
              "them on GitHub)")
    for number, mob_id, title in work or []:
        print(f"#{number}  {title}")
    if work:
        number, mob_id, _ = work[0]
        print(f"pick one: python tools/assets.py update {mob_id or '<id>'} --issue {number} --reason "
              f"\"... (#{number})\"  (docs/mobs/workflow.md#picking-an-open-issue)")
    if not free:
        print("no unclaimed ideas in backlog/")
        return 0
    for mob_id in free:
        try:
            fields = read_idea(args.root / "backlog" / f"{mob_id}.md")[1]
        except WorkflowError as e:
            print(f"{mob_id}  ({e})")
            continue
        print(f"{mob_id}  {fields.get('name', '')}: {fields.get('rig', '?')}, {fields.get('tier', '?')}; "
              f"{fields.get('habitat', '')}")
    print(f"next: python tools/assets.py claim {free[0]}")
    return 0


def cmd_claim(args) -> int:
    kind = kind_of(args.root, args.mob, args.remote)
    try:
        branch = claim(args.root, args.mob, args.remote, args.base, kind)
    except WorkflowError as e:
        sys.exit(str(e))
    if kind is ITEM:
        print(f"claimed {args.mob}: pushed {branch}; the card is items/{args.mob}/item.toml (stage = \"concept\")")
        print(f"next, in this turn and without asking: start the review page in the background (python "
              f"tools/assets.py review {args.mob}), give the contributor its address and the item's basics, and begin "
              f"the concept stage (skill item-concept); your turn ends only in notes {args.mob} --wait")
        print("Reminder: a new item is made in a new agent session; if this session worked on anything else, "
              f"say so and ask for a new one ({ITEM.guide}).")
        return 0
    print(f"claimed {args.mob}: pushed {branch}; the card is mobs/{args.mob}/mob.toml (stage = \"concept\")")
    print(f"next, in this turn and without asking: start the review page in the background (python tools/assets.py "
          f"review {args.mob}), give the contributor its address and the mob's basics, and begin the concept stage "
          f"(skill mob-concept); your turn ends only in notes {args.mob} --wait")
    print("Reminder: a new mob is made in a new agent session; if this session worked on anything else, "
          "say so and ask for a new one (docs/mobs/workflow.md).")
    return 0


def cmd_update(args) -> int:
    try:
        branch = update(args.root, args.mob, args.reason, args.remote, args.base, args.issue)
    except WorkflowError as e:
        sys.exit(str(e))
    print(f"update of {args.mob} started: pushed {branch}; the mob is as just before Ship, its approvals stand")
    print(f"next, in this turn: start the review page in the background (python tools/assets.py review {args.mob}), "
          f"give the contributor its address, and go on with the update (skill mob-update, step 3); your turn ends "
          f"only in notes {args.mob} --wait")
    print("Reminder: an update is made in a new agent session, like a new mob (docs/mobs/workflow.md).")
    return 0


def cmd_status(args) -> int:
    try:
        print("\n".join(status(args.root, args.mob, args.remote, args.base, kind_of(args.root, args.mob, args.remote))))
    except WorkflowError as e:
        sys.exit(str(e))
    return 0


def cmd_ship(args) -> int:
    try:
        ship(args.root, args.mob, args.remote, kind_of(args.root, args.mob, args.remote))
    except WorkflowError as e:
        sys.exit(str(e))
    print(f"shipped {args.mob}")
    return 0
