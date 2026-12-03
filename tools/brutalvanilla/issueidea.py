"""A mob issue's backlog idea: the Mob (owner) form's fields become backlog/<id>.md.

Run by the GitHub Action idea-from-issue (.github/workflows/idea-from-issue.yml) whenever a `mob` issue is
opened or edited, so every mob issue has its idea file: it writes backlog/<id>.md from the form, or adds the
issue's link to an idea that already exists. It prints the comment for the issue (nothing when there is
nothing to say). Standard library only, so the Action needs no installs.

    ISSUE_BODY=... ISSUE_TITLE=... ISSUE_URL=... python tools/brutalvanilla/issueidea.py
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
NO_RESPONSE = "_No response_"
# the form's labels (.github/ISSUE_TEMPLATE/1-mob.yml) -> the fields here
FIELDS = {"Name": "name", "Id": "id", "Real animal": "real_animal", "Where it lives": "habitat", "Rig": "rig",
          "Tier": "tier", "Size in blocks": "size", "Vanilla neighbours": "neighbours", "Ecotype of": "ecotype_of", "Forms": "forms",
          "Coats": "coats",
          "What it does": "behaviour", "Animations wanted": "animations", "References": "references"}
OLD_FIELDS = {"Variants": "variants"}            # labels of issues written with an earlier form
REQUIRED = ("name", "id", "real_animal", "habitat", "rig", "tier", "size", "neighbours", "behaviour", "animations")
FOOTAGE = "Footage of the animal moving, side view: search for it and note the leg or wing order."


def parse_form(body: str) -> dict:
    """The answers of an issue form as GitHub writes them into the body (### <label>, then the answer)."""
    fields, label, lines = {}, None, []
    for line in (body or "").replace("\r\n", "\n").split("\n") + ["### "]:
        if line.startswith("### "):
            known = {**FIELDS, **OLD_FIELDS}
            if label in known:
                text = "\n".join(lines).strip()
                fields[known[label]] = "" if text == NO_RESPONSE else text
            label, lines = line[4:].strip(), []
        else:
            lines.append(line)
    return fields


def title_id(title: str):
    """The id in a mob issue's title, '<Name> (<id>)'."""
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
    references = [line.strip().lstrip("-* ").strip() for line in (fields.get("references") or "").split("\n")]
    references = [f"<{r}>" if re.match(r"^https?://\S+$", r) else r for r in references if r]
    animations = fields["animations"].strip().rstrip(".")
    return "\n".join([f"# {fields['name']}", "", f"Issue: {issue_url}", "", "```toml",
                      "# Copy these into mobs/<id>/mob.toml when you claim the idea.", *card, "```", "",
                      "## What it does", "", fields["behaviour"].strip(), "",
                      f"Animations wanted, in order of importance: {animations}.", "", "## References", "",
                      *[f"- {r}" for r in references], f"- {FOOTAGE}", ""])


def link_issue(path: Path, issue_url: str) -> bool:
    """Add 'Issue: <url>' under an idea's title if it has no issue line; whether it changed the file."""
    text = path.read_text(encoding="utf-8")
    if re.search(r"^Issue: ", text, re.M):
        return False
    head, _, rest = text.partition("\n\n")
    path.write_text(f"{head}\n\nIssue: {issue_url}\n\n{rest}", encoding="utf-8", newline="\n")
    return True


def run(root: Path, body: str, title: str, issue_url: str) -> str:
    """Write or link the idea of a mob issue; the comment for the issue, or '' when there is nothing to say."""
    fields = parse_form(body)
    mob_id = fields.get("id") or title_id(title)
    if not mob_id:
        return ("This mob issue has no idea file yet, and no id to make one from. Fill in the **Mob (owner)** "
                "form's fields (edit the issue), or add `backlog/<id>.md` by hand with a line `Issue: "
                f"{issue_url}` under its title.")
    for existing in (root / "backlog" / f"{mob_id}.md", root / "mobs" / mob_id / "idea.md"):
        if existing.is_file():
            if link_issue(existing, issue_url):
                return f"Linked the existing idea `{existing.relative_to(root).as_posix()}` to this issue."
            return ""
    if (root / "mobs" / mob_id).is_dir():
        return ""                                                    # made before ideas had files
    rigs = sorted(p.stem for p in (root / "rigs").glob("*.toml"))
    try:
        text = idea_text(fields, issue_url, rigs)
    except ValueError as e:
        lines = "\n".join(f"- {line}" for line in str(e).split("\n"))
        return (f"`backlog/{mob_id}.md` could not be written from this issue yet:\n\n{lines}\n\nEdit the issue to "
                "fix these; the idea file is written as soon as the fields are complete.")
    path = root / "backlog" / f"{mob_id}.md"
    path.write_text(text, encoding="utf-8", newline="\n")
    repo = issue_url.split("/issues/")[0]
    return (f"Wrote the idea [`backlog/{mob_id}.md`]({repo}/blob/main/backlog/{mob_id}.md) from this issue. "
            f"Claim it with `python tools/assets.py claim {mob_id}`.")


if __name__ == "__main__":
    print(run(Path(os.environ.get("REPO_ROOT") or ROOT), os.environ.get("ISSUE_BODY", ""),
              os.environ.get("ISSUE_TITLE", ""), os.environ.get("ISSUE_URL", "")))
    sys.exit(0)
