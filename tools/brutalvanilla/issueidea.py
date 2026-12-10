"""A mob or item issue's backlog idea: the Mob (owner) form's fields become backlog/<id>.md, the Item (owner)
form's backlog/items/<id>.md.

Run by the GitHub Action idea-from-issue (.github/workflows/idea-from-issue.yml) whenever a `mob` or `item`
issue is opened or edited, so every such issue has its idea file: it writes the idea from the form, or adds the
issue's link to an idea that already exists. Each run goes through every open mob and item issue, not only the
one that started it: GitHub keeps one waiting run of the Action and drops the others, so of several issues
opened at once only the last starts a run that is sure to happen. Standard library only, so the Action needs no
installs.

    python tools/brutalvanilla/issueidea.py <issues.jsonl> <issue number> <comments dir>

<issues.jsonl> has the open mob and item issues as the GitHub API gives them, one per line. The comment for
issue <n> goes to <comments dir>/<n>.md, and the commit's subject is printed (nothing when no file changed).
"""
import json
import os
import re
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MOB_ID = re.compile(r"^[a-z][a-z0-9]*(_[a-z0-9]+)*$")
TIERS = ("ambient", "common", "signature")
TRUSTED = ("OWNER", "MEMBER", "COLLABORATOR")                      # whose issues become idea files
NO_RESPONSE = "_No response_"
# the form's labels (.github/ISSUE_TEMPLATE/1-mob.yml) -> the fields here
FIELDS = {"Name": "name", "Id": "id", "Real animal": "real_animal", "Where it lives": "habitat", "Rig": "rig",
          "Tier": "tier", "Size in blocks": "size", "Vanilla neighbours": "neighbours", "Forms": "forms",
          "Coats": "coats",
          "What it does": "behaviour", "Animations wanted": "animations", "References": "references"}
OLD_FIELDS = {"Variants": "variants", "Ecotype of": "ecotype_of"}            # labels of issues written with an earlier form
REQUIRED = ("name", "id", "real_animal", "habitat", "rig", "tier", "size", "neighbours", "behaviour", "animations")
FOOTAGE = "Footage of the animal moving, side view: search for it and note the leg or wing order."
# the Item (owner) form's labels (.github/ISSUE_TEMPLATE/7-item.yml) -> the fields here; Cut is Drawing's other
# name, used by the issues of meat cuts
ITEM_FIELDS = {"Name": "name", "Id": "id", "What": "what", "Vanilla neighbours": "neighbours", "Parts": "parts",
               "Held": "held", "Drawing": "drawing", "Members": "members", "What it is": "description",
               "References": "references"}
ITEM_OTHER_FIELDS = {"Cut": "cut"}
ITEM_REQUIRED = ("name", "id", "what", "neighbours", "parts", "description")
ITEM_PARTS = ("icon", "held")                    # the open parts (items.OPEN_PARTS)
ITEM_HELD = ("handheld", "handheld_rod", "generated")   # items.HELD
MOB_LABELS, ITEM_LABELS = {**FIELDS, **OLD_FIELDS}, {**ITEM_FIELDS, **ITEM_OTHER_FIELDS}   # what parse_form reads


def parse_form(body: str, known: dict = MOB_LABELS) -> dict:
    """The answers of an issue form as GitHub writes them into the body (### <label>, then the answer), for the
    labels in known (label -> field)."""
    fields, label, lines = {}, None, []
    for line in (body or "").replace("\r\n", "\n").split("\n") + ["### "]:
        if line.startswith("### "):
            if label in known:
                text = "\n".join(lines).strip()
                fields[known[label]] = "" if text == NO_RESPONSE else text
            label, lines = line[4:].strip(), []
        else:
            lines.append(line)
    return fields


def title_id(title: str):
    """The id in a mob or item issue's title, '<Name> (<id>)'."""
    m = re.search(r"\(([a-z][a-z0-9_]*)\)\s*$", title or "")
    return m.group(1) if m else None


def _size(text: str):
    numbers = re.findall(r"\d+(?:\.\d+)?", text)
    if len(numbers) != 3:
        raise ValueError("Size in blocks: give length, height and width, e.g. 'length 3.2, height 1.7, width 1.2'")
    return [float(n) for n in numbers]


def _named_lines(label: str, text: str) -> dict:
    """'name: what differs' per line, as {name: what}; ValueError naming the field."""
    out = {}
    for line in filter(None, (line.strip().lstrip("-* ").strip() for line in text.split("\n"))):
        name, sep, what = line.partition(":")
        name = name.strip().lower().replace(" ", "_")
        if not sep or not MOB_ID.match(name) or not what.strip():
            raise ValueError(f"{label}: write one per line as 'name: what differs' ({line!r})")
        out[name] = what.strip()
    return out


def idea_text(fields: dict, issue_url: str, rigs: list) -> str:
    """backlog/<id>.md in the layout of backlog/TEMPLATE.md; ValueError naming every problem."""
    problems = [f"{label}: missing" for label, key in FIELDS.items() if key in REQUIRED and not fields.get(key)]
    if problems:
        raise ValueError("\n".join(problems))
    if not MOB_ID.match(fields["id"]):
        problems.append(f"Id: {fields['id']!r} must be snake_case, e.g. red_deer")
    if fields["rig"] not in rigs:
        problems.append(f"Rig: {fields['rig']!r} is not one of {', '.join(rigs)}")
    if fields["tier"] not in TIERS:
        problems.append(f"Tier: {fields['tier']!r} is not one of {', '.join(TIERS)}")
    neighbours = [n.lower() for n in re.split(r"[,\s]+", fields["neighbours"]) if n]
    if not all(MOB_ID.match(n) for n in neighbours):
        problems.append("Vanilla neighbours: vanilla mob ids, separated by commas, e.g. 'cow, ravager'")
    ecotype_of = (fields.get("ecotype_of") or "").strip().lower()
    if ecotype_of and not MOB_ID.match(ecotype_of):
        problems.append(f"Ecotype of: {ecotype_of!r} must be the id of a mob, e.g. bear")
    size, tables = None, {}
    try:
        size = _size(fields.get("size") or "")
    except ValueError as e:
        problems.append(str(e))
    for label, key in (("Forms", "forms"), ("Coats", "coats"), ("Variants", "variants")):
        try:
            tables[key] = _named_lines(label, fields.get(key) or "")
        except ValueError as e:
            problems.append(str(e))
    if problems:
        raise ValueError("\n".join(problems))
    q = lambda text: json.dumps(" ".join(text.split()), ensure_ascii=False)     # a TOML string on one line
    card = [f'id = {q(fields["id"])}', f'name = {q(fields["name"])}', f'rig = {q(fields["rig"])}',
            f'tier = {q(fields["tier"])}', f'real_animal = {q(fields["real_animal"])}',
            f'habitat = {q(fields["habitat"])}',
            "size = { length = %g, height = %g, width = %g }   # blocks, standing" % tuple(size),
            "neighbours = [" + ", ".join(q(n) for n in neighbours) + "]"]
    if ecotype_of:
        card.append(f"ecotype_of = {q(ecotype_of)}")
    for key, entries in tables.items():
        if entries:
            card += ["", f"[{key}]"] + [f"{name} = {q(what)}" for name, what in entries.items()]
    tomllib.loads("\n".join(card))                                   # a slip here is a bug, not the form's
    references = _references(fields.get("references") or "")
    animations = fields["animations"].strip().rstrip(".")
    return "\n".join([f"# {fields['name']}", "", f"Issue: {issue_url}", "", "```toml",
                      "# Copy these into mobs/<id>/mob.toml when you claim the idea.", *card, "```", "",
                      "## What it does", "", fields["behaviour"].strip(), "",
                      f"Animations wanted, in order of importance: {animations}.", "", "## References", "",
                      *[f"- {r}" for r in references], f"- {FOOTAGE}", ""])


def _references(text: str) -> list:
    """The References field's lines, bare links in <>."""
    references = [line.strip().lstrip("-* ").strip() for line in text.split("\n")]
    return [f"<{r}>" if re.match(r"^https?://\S+$", r) else r for r in references if r]


def item_idea_text(fields: dict, issue_url: str) -> str:
    """backlog/items/<id>.md in the layout of backlog/items/TEMPLATE.md; ValueError naming every problem. The
    Drawing (or Cut) and the Members are kept as they are written, as sections of their own."""
    problems = [f"{label}: missing" for label, key in ITEM_FIELDS.items()
                if key in ITEM_REQUIRED and not fields.get(key)]
    if problems:
        raise ValueError("\n".join(problems))
    if not MOB_ID.match(fields["id"]):
        problems.append(f"Id: {fields['id']!r} must be snake_case, e.g. meat_steak")
    neighbours = [n.lower() for n in re.split(r"[,\s]+", fields["neighbours"]) if n]
    if not all(MOB_ID.match(n) for n in neighbours):
        problems.append("Vanilla neighbours: vanilla item ids, separated by commas, e.g. 'beef, cooked_beef'")
    parts = [p.lower() for p in re.split(r"[,\s]+", fields["parts"]) if p]
    if not all(p in ITEM_PARTS for p in parts) or len(set(parts)) != len(parts):
        problems.append(f"Parts: {fields['parts']!r} must be some of {', '.join(ITEM_PARTS)}, separated by commas")
    held = (fields.get("held") or "").strip()
    if held and held not in ITEM_HELD:
        problems.append(f"Held: {held!r} is not one of {', '.join(ITEM_HELD)}")
    elif ("held" in parts) != bool(held):
        problems.append("Held: give it when Parts has held, and only then")
    if problems:
        raise ValueError("\n".join(problems))
    q = lambda text: json.dumps(" ".join(text.split()), ensure_ascii=False)     # a TOML string on one line
    card = [f'id = {q(fields["id"])}', f'name = {q(fields["name"])}', f'what = {q(fields["what"])}',
            "neighbours = [" + ", ".join(q(n) for n in neighbours) + "]",
            "parts = [" + ", ".join(q(p) for p in [p for p in ITEM_PARTS if p in parts]) + "]"]
    if held:
        card.append(f"held = {q(held)}")
    tomllib.loads("\n".join(card))                                   # a slip here is a bug, not the form's
    sections = [("Drawing", fields.get("drawing")), ("Cut", fields.get("cut")), ("Members", fields.get("members")),
                ("What it is", fields["description"])]     # the form's order: its prose says "the colours above"
    text = [f"# {fields['name']}", "", f"Issue: {issue_url}", "", "```toml",
            "# Copy these into items/<id>/item.toml when you claim the idea.", *card, "```", ""]
    for heading, body in sections:
        if body:
            text += [f"## {heading}", "", body.strip(), ""]
    references = _references(fields.get("references") or "")
    return "\n".join(text + ["## References", "", *[f"- {r}" for r in references], ""])


def link_issue(path: Path, issue_url: str) -> bool:
    """Add 'Issue: <url>' under an idea's title if it has no issue line; whether it changed the file."""
    text = path.read_text(encoding="utf-8")
    if re.search(r"^Issue: ", text, re.M):
        return False
    head, _, rest = text.partition("\n\n")
    path.write_text(f"{head}\n\nIssue: {issue_url}\n\n{rest}", encoding="utf-8", newline="\n")
    return True


def apply(root: Path, body: str, title: str, issue_url: str, kind: str = "mob") -> tuple:
    """Write or link the idea of a mob issue, or of an item issue with kind 'item': the comment for the issue
    ('' when there is nothing to say), and whether a file changed."""
    item = kind == "item"
    fields = parse_form(body, ITEM_LABELS if item else MOB_LABELS)
    backlog, folder = ("backlog/items", "items") if item else ("backlog", "mobs")
    asset_id = fields.get("id") or title_id(title)
    if not asset_id:
        return (f"This {kind} issue has no idea file yet, and no id to make one from. Fill in the "
                f"**{kind.capitalize()} (owner)** form's fields (edit the issue), or add `{backlog}/<id>.md` by hand "
                f"with a line `Issue: {issue_url}` under its title."), False
    for existing in (root / backlog / f"{asset_id}.md", root / folder / asset_id / "idea.md"):
        if existing.is_file():
            if link_issue(existing, issue_url):
                return f"Linked the existing idea `{existing.relative_to(root).as_posix()}` to this issue.", True
            return "", False
    if (root / folder / asset_id).is_dir():
        return "", False                                             # made before ideas had files
    try:
        if item:
            text = item_idea_text(fields, issue_url)
        else:
            text = idea_text(fields, issue_url, sorted(p.stem for p in (root / "rigs").glob("*.toml")))
    except ValueError as e:
        lines = "\n".join(f"- {line}" for line in str(e).split("\n"))
        return (f"`{backlog}/{asset_id}.md` could not be written from this issue yet:\n\n{lines}\n\nEdit the issue "
                "to fix these; the idea file is written as soon as the fields are complete."), False
    path = root / backlog / f"{asset_id}.md"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")
    repo = issue_url.split("/issues/")[0]
    return (f"Wrote the idea [`{backlog}/{asset_id}.md`]({repo}/blob/main/{backlog}/{asset_id}.md) from this "
            f"issue. Claim it with `python tools/assets.py claim {asset_id}`."), True


def run(root: Path, body: str, title: str, issue_url: str, kind: str = "mob") -> str:
    """Write or link the idea of a mob or item issue; the comment for the issue, or '' when there is nothing to
    say."""
    return apply(root, body, title, issue_url, kind)[0]


def issue_kind(issue: dict) -> str:
    """'item' for an issue labelled item, else 'mob' (the Action lists only mob and item issues)."""
    return "item" if any(label.get("name") == "item" for label in issue.get("labels") or []) else "mob"


def sweep(root: Path, issues: list, current: int) -> tuple:
    """Write or link the idea of every open mob and item issue (the GitHub API's issue objects): the comments by issue
    number, and the issues whose idea file changed. Only the issue that started the run is told what is still
    missing; the others hear only of a file written or linked, so that no run repeats a complaint."""
    comments, changed = {}, []
    for issue in sorted(issues, key=lambda issue: issue["number"]):
        if "pull_request" in issue or issue.get("author_association") not in TRUSTED:
            continue
        comment, wrote = apply(root, issue.get("body") or "", issue["title"], issue["html_url"], issue_kind(issue))
        if wrote:
            changed.append(issue)
        if comment and (wrote or issue["number"] == current):
            comments[issue["number"]] = comment
    return comments, changed


def subject(changed: list) -> str:
    """The commit's subject for the issues whose idea file changed; '' for none."""
    if len(changed) == 1:
        return f"Backlog: {changed[0]['title']}, from #{changed[0]['number']}"
    return "Backlog: ideas from " + ", ".join(f"#{issue['number']}" for issue in changed) if changed else ""


if __name__ == "__main__":
    issues_file, current, comments_dir = Path(sys.argv[1]), int(sys.argv[2]), Path(sys.argv[3])
    open_issues = [json.loads(line) for line in issues_file.read_text(encoding="utf-8").splitlines() if line.strip()]
    comments, changed = sweep(Path(os.environ.get("REPO_ROOT") or ROOT), open_issues, current)
    comments_dir.mkdir(parents=True, exist_ok=True)
    for number, comment in comments.items():
        (comments_dir / f"{number}.md").write_text(comment + "\n", encoding="utf-8", newline="\n")
    print(subject(changed))
    sys.exit(0)
