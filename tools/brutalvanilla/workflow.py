"""The commands that move a mob through docs/workflow.md: next, claim and ship.

A claim is a branch `mob/<id>` pushed to the remote: a second push of the same
name is refused by the remote, which is the lock. Git and gh run as argument
lists, never through a shell.
"""
import json
import re
import shutil
import subprocess
import sys
import tomllib
from pathlib import Path

from . import check, review

REMOTE = "origin"
BASE = "main"
NOT_IDEAS = ("README.md", "TEMPLATE.md")
TOML_BLOCK = re.compile(r"```toml\n(.*?)```", re.S)
ISSUE_LINE = re.compile(r"^Issue: \S*/issues/(\d+)\s*$", re.M)
# The mob's feedback note, feedback/<id>.md, written last before ship: these headings, each with text under it.
FEEDBACK_HEADINGS = ("What worked well", "What did not work", "Tips and tricks", "Problems found")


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


def claimed(root: Path, remote: str) -> set:
    """The ids with a branch mob/<id> on the remote, as of the last fetch."""
    refs = git(root, "for-each-ref", "--format=%(refname)", f"refs/remotes/{remote}/mob/").stdout.split()
    return {ref.rsplit("/", 1)[-1] for ref in refs}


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


def ideas(root: Path) -> list:
    folder = root / "backlog"
    return sorted(p.stem for p in folder.glob("*.md") if p.name not in NOT_IDEAS) if folder.is_dir() else []


def free_ideas(root: Path, remote: str = REMOTE) -> list:
    fetch(root, remote)
    taken = claimed(root, remote)
    return [i for i in ideas(root) if i not in taken]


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


def claim(root: Path, mob_id: str, remote: str = REMOTE, base: str = BASE) -> str:
    """Claim an idea: branch mob/<id> from <remote>/<base>, the card in mobs/<id>/, push (the lock),
    draft pull request. Returns the branch name."""
    if git(root, "status", "--porcelain", "--untracked-files=no").stdout.strip():
        raise WorkflowError("there are uncommitted changes; commit or stash them first")
    fetch(root, remote)
    branch = f"mob/{mob_id}"
    if mob_id in claimed(root, remote):
        raise WorkflowError(f"'{mob_id}' is already claimed ({remote}/{branch}); pick another with: "
                            "python tools/assets.py next")
    start = git(root, "rev-parse", "--abbrev-ref", "HEAD").stdout.strip()
    upstream = f"{remote}/{base}"
    has_base = git(root, "rev-parse", "--verify", "--quiet", upstream, check_ok=False).returncode == 0
    git(root, "switch", "-c", branch, upstream if has_base else "HEAD")

    def abandon(message):
        git(root, "switch", "--force", start)
        git(root, "branch", "-D", branch)
        return WorkflowError(message)

    idea = root / "backlog" / f"{mob_id}.md"
    if not idea.exists():
        raise abandon(f"there is no idea backlog/{mob_id}.md on {upstream if has_base else start}; "
                      "run: python tools/assets.py next")
    try:
        block, fields = read_idea(idea)
    except WorkflowError as e:
        raise abandon(str(e))
    if fields.get("id") != mob_id:
        raise abandon(f"backlog/{mob_id}.md says id = {fields.get('id')!r}; make it '{mob_id}'")
    issue = ISSUE_LINE.search(idea.read_text(encoding="utf-8"))
    author = git(root, "config", "user.name", check_ok=False).stdout.strip() or "unknown"
    folder = root / "mobs" / mob_id
    folder.mkdir(parents=True, exist_ok=True)
    git(root, "mv", f"backlog/{mob_id}.md", f"mobs/{mob_id}/idea.md")
    if (root / "backlog" / "concepts" / f"{mob_id}.png").exists():
        git(root, "mv", f"backlog/concepts/{mob_id}.png", f"mobs/{mob_id}/concept.png")
    (folder / "mob.toml").write_text(card_text(block, author), encoding="utf-8", newline="\n")
    git(root, "add", f"mobs/{mob_id}")
    git(root, "commit", "-m", f"Claim {mob_id}")
    # The lease with nothing after ':' lets the push only create the branch, never update one.
    pushed = git(root, "push", f"--force-with-lease=refs/heads/{branch}:", "--set-upstream", remote,
                 f"{branch}:refs/heads/{branch}", check_ok=False)
    if pushed.returncode != 0:
        raise abandon(f"the push of {branch} was refused, so someone else claimed '{mob_id}' first "
                      f"(or the remote cannot be written): {pushed.stderr.strip()}")
    name = fields.get("name", mob_id)
    body = f"Claims `{mob_id}`. Made by following docs/workflow.md; ready for review when marked ready."
    if issue:
        body += f"\n\nCloses #{issue.group(1)}."
    if not run_gh(root, "pr", "create", "--draft", "--base", base, "--head", branch,
                  "--title", f"{name} ({mob_id})", "--body", body):
        print("Open the draft pull request yourself: " + compare_url(remote_url(root, remote), base, branch)
              + "  (choose 'Create draft pull request'" + (f"; add 'Closes #{issue.group(1)}' to its description"
                                                           if issue else "") + ")")
    if issue and not run_gh(root, "issue", "edit", issue.group(1), "--remove-label", "status: free",
                            "--add-label", "status: concept", "--add-assignee", "@me"):
        print(f"Set issue #{issue.group(1)} to 'status: concept' and assign yourself on GitHub "
              "(docs/workflow.md#the-mobs-issue)")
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


def ship_refusals(root: Path, mob_id: str) -> list:
    """Why the mob cannot ship yet; empty when it can."""
    refusals = check.check_mob(root, mob_id)
    folder = root / "mobs" / mob_id
    if not folder.is_dir():
        return refusals
    for name in review.variant_names(folder) if review.card_stage(folder) == "animated" else []:
        if not (folder / f"{mob_id}_{name}.bbmodel").is_file():
            refusals.append(f"the variant '{name}' in the card is not built; run: python tools/assets.py build "
                            f"{mob_id} --variant {name}, or remove it from [variants]")
    data = review.load_notes(folder)
    for note in review.open_notes(data):
        what = "has a revert request; undo that change and answer" if note["status"] == "revert" else "is open; answer"
        refusals.append(f"note #{note['number']} {what} it with: python tools/assets.py notes {mob_id} "
                        f"--resolve {note['number']} --reply \"...\"")
    done = review.progress(data["events"])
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


def ship(root: Path, mob_id: str, remote: str = REMOTE) -> None:
    """Commit the mob, push it and mark the pull request ready, once ship_refusals() is empty."""
    branch = f"mob/{mob_id}"
    here = git(root, "rev-parse", "--abbrev-ref", "HEAD").stdout.strip()
    if here != branch:
        raise WorkflowError(f"you are on '{here}'; switch to {branch} first: git switch {branch}")
    refusals = ship_refusals(root, mob_id)
    if refusals:
        raise WorkflowError("not shipped:\n  " + "\n  ".join(refusals))
    remote_url(root, remote)
    review.mark_shipped(root / "mobs" / mob_id)          # from now on the agent cannot take the Ship back
    paths = [f"mobs/{mob_id}"] + (["style/palettes"] if (root / "style" / "palettes").is_dir() else [])
    paths += [f"feedback/{mob_id}.md"]
    paths += sorted(p.relative_to(root).as_posix() for p in (root / "feedback").glob(f"{mob_id}-*.md"))
    git(root, "add", "--", *paths)
    if git(root, "diff", "--cached", "--quiet", check_ok=False).returncode != 0:
        git(root, "commit", "-m", f"Ship {mob_id}")
    git(root, "push", remote, f"{branch}:refs/heads/{branch}")
    if not run_gh(root, "pr", "ready", branch):
        print(f"Pushed {branch}. Mark its pull request 'Ready for review' on GitHub.")


def add_parsers(sub) -> None:
    p = sub.add_parser("next", help="list the backlog ideas nobody has claimed (fetches the remote)")
    p.add_argument("--remote", default=REMOTE)
    p.set_defaults(run=cmd_next)
    p = sub.add_parser("claim", help="claim an idea: push branch mob/<id>, make its card, open a draft pull request")
    p.add_argument("mob")
    p.add_argument("--remote", default=REMOTE)
    p.add_argument("--base", default=BASE, help=f"the branch the pull request goes into (default {BASE})")
    p.set_defaults(run=cmd_claim)
    p = sub.add_parser("ship", help="after Ship on the review page: check, commit, push, mark the pull request ready")
    p.add_argument("mob")
    p.add_argument("--remote", default=REMOTE)
    p.set_defaults(run=cmd_ship)


def cmd_next(args) -> int:
    try:
        free = free_ideas(args.root, args.remote)
    except WorkflowError as e:
        sys.exit(str(e))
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
    try:
        branch = claim(args.root, args.mob, args.remote, args.base)
    except WorkflowError as e:
        sys.exit(str(e))
    print(f"claimed {args.mob}: pushed {branch}; the card is mobs/{args.mob}/mob.toml (stage = \"concept\")")
    print("Reminder: a new mob is made in a new agent session; if this session worked on anything else, "
          "start a new one now (docs/workflow.md).")
    return 0


def cmd_ship(args) -> int:
    try:
        ship(args.root, args.mob, args.remote)
    except WorkflowError as e:
        sys.exit(str(e))
    print(f"shipped {args.mob}")
    return 0
