"""Report which plans the solitary ground routine compiles, and why the others stop.

    python3 tools/routine_coverage.py

For every plan: its class, its wander, feed and rest (compiled, declared or
absent), what a compiled plan defers and a rejected plan's first rejection.
Then the count per class and per reason. A declared routine is not a running
one, and the first rejection can hide others behind it.
"""
import os
import re
import sys
from collections import Counter

import behaviour_check as bc
from ground_plan import compile_plan

BASIC = ("wander", "feed", "rest")
CLASSES = ("compiled", "invalid", "unsupported ground", "other locomotion")
MESSAGE = re.compile(r"^(?P<file>\S+)(?: (?P<key>[^:]+))?: (?P<text>.*)$", re.S)


def gaits(table):
    """Every gait a behaviour names, in move, feed, hurry, steps or any other table."""
    if isinstance(table, dict):
        for k, v in table.items():
            if k == "gait":
                yield v
            else:
                yield from gaits(v)
    elif isinstance(table, list):
        for v in table:
            yield from gaits(v)


def reason(key, text, behaviours):
    """A rejection keyed by the behaviour's template, so graze.source and forage.source count together."""
    text = re.sub(r"\(\d[\d.]*\)", "(N)", text)
    if not key:
        return text
    parts = key.split(".")
    if parts[0] == "behaviours" and len(parts) > 1:
        parts[1] = behaviours.get(parts[1], {}).get("template") or parts[1]
        parts = parts[1:]
    return f"{'.'.join(parts)}: {text}"


def cover(root, mob, problems):
    """One plan's row: mob, class, the state of each basic routine, deferred names and the first rejection.
    problems: the checker's for the catalogue, run once (compile_plan checks each plan again)."""
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    vocab = bc.Vocab(root)
    behaviours = bc.merged_behaviours(plan, vocab)
    templates = {b.get("template") for b in behaviours.values()}
    row = {"mob": mob, "deferred": [], "rejection": None, "reason": None,
           "routines": {k: "declared" if k in templates else "absent" for k in BASIC}}
    errors = sorted(p for p in problems if p[0] == "error" and p[1].startswith(f"mobs/{mob}/"))
    if errors:
        _, file, key, text = errors[0]
        row.update({"class": "invalid", "rejection": f"{file} {key}: {text}", "reason": reason(key, text, {})})
        return row
    try:
        _, row["deferred"] = compile_plan(root, mob)
    except ValueError as error:
        found = MESSAGE.match(str(error))
        key, text = found["key"] or "", found["text"]
        moves = plan["profile"]["moves"]
        name = key.split(".")[1] if key.startswith("behaviours.") else None
        ground = set(moves.get("ground", {}))
        other = {g for m, speeds in moves.items() if m != "ground" for g in speeds} - ground
        # A flier with no wander on a ground gait (the eagle) gets around by another mode, whatever stops it first.
        walks = any(b.get("template") == "wander" and set(gaits(b)) & ground for b in behaviours.values())
        away = not ground or bool(set(gaits(behaviours.get(name, {}))) & other) or bool(other and not walks)
        row.update({"class": "other locomotion" if away else "unsupported ground",
                    "rejection": str(error), "reason": reason(key, text, behaviours)})
        return row
    row["class"] = "compiled"
    row["routines"] = dict.fromkeys(BASIC, "compiled")
    return row


def report(rows):
    lines = []
    for r in rows:
        basic = " ".join(f"{k}={v}" for k, v in r["routines"].items())
        tail = f"deferred: {', '.join(r['deferred']) or '-'}" if r["class"] == "compiled" else r["rejection"]
        lines.append(f"{r['mob']}: {r['class']}; {basic}; {tail}")
    classes = Counter(r["class"] for r in rows)
    lines += ["", f"{len(rows)} plans checked: " + ", ".join(f"{classes[c]} {c}" for c in CLASSES)]
    reasons = Counter(r["reason"] for r in rows if r["reason"])
    lines += ["", "First rejection, per reason:"]
    lines += [f"{n:3} {why}" for why, n in sorted(reasons.items(), key=lambda i: (-i[1], i[0]))]
    return "\n".join(lines)


def coverage(root):
    problems = bc.check(root, [])
    return [cover(root, mob, problems) for mob in bc.plan_ids(root)]


def main():
    # shortcut: compile_plan's only() names the first of several unsupported fields in set order, which follows the
    # hash seed; pin the seed until ground_plan sorts them (that file is frozen for #375).
    if os.environ.get("PYTHONHASHSEED") != "0":
        os.execve(sys.executable, [sys.executable, *sys.argv], {**os.environ, "PYTHONHASHSEED": "0"})
    print(report(coverage(bc.ROOT)))


if __name__ == "__main__":
    main()
