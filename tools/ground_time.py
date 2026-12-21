"""Separate the time_is part of a ground behaviour's starts into a GroundTime.Gate (#474, contract on #447).

    python3 tools/ground_time.py common_hippopotamus

Shows, for each wander, feed and rest, the gate the shared writer passes as the last argument and the starts left
for the existing checks (zone, hunger, idle stay there):

    graze: Gate.of(List.of("night")) starts {"hunger_above": 0.3}
"""
import json
import sys
from pathlib import Path

import behaviour_check as bc

# GroundTime.Phase order, so the written list is stable.
PHASES = ("dawn", "day", "dusk", "night")


def phases(condition):
    """The phases in which a condition made only of time_is, not, all and any holds; None if it tests anything else."""
    if set(condition) == {"time_is"}:
        if condition["time_is"] not in PHASES:
            raise ValueError(f"time_is: unknown time of day {condition['time_is']!r}, expected one of {', '.join(PHASES)}")
        return {condition["time_is"]}
    if set(condition) == {"not"}:
        inner = phases(condition["not"])
        return None if inner is None else set(PHASES) - inner
    if set(condition) in ({"all"}, {"any"}):
        parts = [phases(c) for c in next(iter(condition.values()))]
        if not parts or None in parts:
            return None
        return set.intersection(*parts) if "all" in condition else set.union(*parts)
    return None


def has_time(condition):
    return any(isinstance(v, dict) and has_time(v) or isinstance(v, list) and any(map(has_time, v)) or k == "time_is"
               for k, v in condition.items())


def split(starts):
    """The gate's phases (None: any time) and the starts without them. Raises if the time cannot be separated."""
    alone = phases(starts)
    if alone is not None:
        return gate_of(alone), {}
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    timed = [t for t in tests if phases(t) is not None]
    rest = [t for t in tests if phases(t) is None]
    if any(map(has_time, rest)):
        raise ValueError("starts: time_is is combined with other tests, so it cannot become a gate")
    if not timed:
        return None, starts
    return gate_of(set.intersection(*map(phases, timed))), rest[0] if len(rest) == 1 else {"all": rest}


def gate_of(open_phases):
    if not open_phases:
        raise ValueError("starts: its time conditions never hold together")
    return None if len(open_phases) == len(PHASES) else [p for p in PHASES if p in open_phases]


def java(gate):
    """The Java Gate for split's phases."""
    return f"Gate.of(List.of({', '.join(map(json.dumps, gate))}))" if gate else "Gate.ANY"


def gates(root, mob):
    """split for each wander, feed and rest of a checked plan, by behaviour name; the ValueError for one whose time
    cannot be separated, such as a rest's tired_above or time_is (any), which the writer keeps as it is."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    behaviours = bc.merged_behaviours(plan, bc.Vocab(root))
    out = {}
    for name, b in behaviours.items():
        if b.get("template") in ("wander", "feed", "rest"):
            try:
                out[name] = split(b.get("starts", {}))
            except ValueError as error:
                out[name] = ValueError(f"mobs/{mob}/behaviour.toml behaviours.{name}.{error}")
    return out


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    try:
        found = gates(Path(__file__).resolve().parent.parent, sys.argv[1])
    except ValueError as error:
        sys.exit(str(error))
    for name, result in found.items():
        print(f"{name}: kept, {result}" if isinstance(result, ValueError) else
              f"{name}: {java(result[0])} starts {json.dumps(result[1])}")


if __name__ == "__main__":
    main()
