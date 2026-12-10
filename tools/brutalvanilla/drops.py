"""The drops table, style/drops.toml: which items each mob drops (docs/items/drops.md), and its check.

The format is a problem; the table against the mobs and the item families is a warning.
"""
import tomllib
from pathlib import Path

from . import check, items, workflow
from .check import SNAKE, Report

TABLE = Path("style") / "drops.toml"
LISTS = ("meat", "other", "vanilla")             # meat cuts, item families of ours, vanilla item ids
NOTHING = "nothing"                              # nothing = true: the mob drops nothing
CUT_FAMILY = "meat_"                             # the cut <cut> is made by the family meat_<cut>


def families(entry: dict) -> list:
    """The item families of ours that a mob's entry drops: meat_<cut> for each cut, then its other drops."""
    return [CUT_FAMILY + cut for cut in entry.get("meat", [])] + list(entry.get("other", []))


def mob_ids(root: Path) -> set:
    """Every mob: a folder in mobs/ or an idea in backlog/."""
    return set(check.mob_ids(root)) | set(workflow.ideas(Path(root), workflow.MOB))


def check_drops(root: Path, warnings: list = None) -> list:
    """The table's format problems, one line each. Given a list, `warnings` gets where the table and the mobs
    or the item families disagree."""
    root = Path(root)
    r, w, path = Report(root), Report(root), root / TABLE
    if not path.is_file():
        w.add(path, "missing", "Add the drops table as docs/items/drops.md shows")
    else:
        try:
            table = tomllib.loads(path.read_text(encoding="utf-8"))
        except (tomllib.TOMLDecodeError, UnicodeDecodeError) as e:
            r.add(path, f"is not valid TOML ({e})", "Fix the syntax")
        else:
            table = check_format(r, path, table)
            check_mobs(w, path, table, mob_ids(root))
            check_families(w, path, table)
    if warnings is not None:
        warnings += w.lines
    return r.lines


def check_format(r: Report, path: Path, table: dict) -> dict:
    """Each entry's keys and lists; returns the entries that can be read."""
    good = {}
    for mob, entry in table.items():
        if not isinstance(entry, dict):
            r.add(path, f"'{mob}' is not a table", f"Write it as [{mob}] with its drops")
            continue
        problems = len(r.lines)
        for key, value in entry.items():
            if key == NOTHING:
                if value is not True:
                    r.add(path, f"[{mob}] nothing is {value!r}", "Write nothing = true, or leave it out")
            elif key not in LISTS:
                r.add(path, f"[{mob}] has '{key}'", "Use " + ", ".join(LISTS) + " or nothing")
            elif not (isinstance(value, list) and all(isinstance(x, str) and SNAKE.match(x) for x in value)):
                r.add(path, f"[{mob}] {key} is {value!r}", "Make it a list of snake_case ids")
            elif len(set(value)) != len(value):
                r.add(path, f"[{mob}] {key} names an id twice", "Name each once")
        drops = any(entry.get(key) for key in LISTS)
        if entry.get(NOTHING) is True and drops:
            r.add(path, f"[{mob}] has drops and nothing = true", "Give its drops or nothing = true, not both")
        elif not drops and entry.get(NOTHING) is not True:
            r.add(path, f"[{mob}] drops nothing", "Write nothing = true if that is the decision, or give its drops")
        if len(r.lines) == problems:
            good[mob] = entry
    return good


def check_mobs(w: Report, path: Path, table: dict, mobs: set) -> None:
    """An entry for every mob, and every entry a mob's."""
    for mob in sorted(mobs - set(table)):
        w.add(path, f"mob '{mob}' has no entry", f"Add [{mob}] with its drops, or nothing = true")
    for mob in sorted(set(table) - mobs):
        w.add(path, f"[{mob}] is no mob: there is neither mobs/{mob}/ nor backlog/{mob}.md", "Use the mob's id")


def check_families(w: Report, path: Path, table: dict) -> None:
    """Every drop is made by an item folder or an item idea; a family whose card has mob_axis has a value for
    exactly the mobs whose entries drop it."""
    root = w.root
    made = set(items.item_ids(root)) | set(workflow.ideas(root, workflow.ITEM))
    for mob, entry in table.items():
        for family in families(entry):
            if family not in made:
                w.add(path, f"[{mob}] drops {family}, which no item makes: there is neither items/{family}/ nor "
                            f"backlog/items/{family}.md", "Fix the drop, or add the item's idea")
    for family in items.item_ids(root):
        card_path = root / items.FOLDER / family / items.CARD
        try:
            card = tomllib.loads(card_path.read_text(encoding="utf-8"))
            axis = card.get("mob_axis")
            if not axis:
                continue
            values = {chosen.get(axis) for chosen in items.member_values(card, family).values()} - {None}
        except (OSError, tomllib.TOMLDecodeError, TypeError, AttributeError, KeyError):
            continue   # check_item reports the card
        dropping = {mob for mob, entry in table.items() if family in families(entry)}
        for mob in sorted(values - dropping):
            if mob in table:
                w.add(card_path, f"[axes.{axis}] has '{mob}', but {TABLE.as_posix()} [{mob}] does not drop "
                                 f"{family}", f"Add the drop to [{mob}] first, or remove the value")
        for mob in sorted(dropping - values):
            w.add(path, f"[{mob}] drops {family}, but items/{family}/{items.CARD} has no '{mob}' in [axes.{axis}]",
                  "Add the value to the family, or remove the drop")
