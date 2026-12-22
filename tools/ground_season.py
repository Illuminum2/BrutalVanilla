"""Separate the season part of a ground behaviour's starts into a GroundSeason gate (#385).

    python3 tools/ground_season.py reindeer

Shows, for each behaviour that waits for a season, the gate in calendar seasons and the starts left for the other
checks:

    crater: GroundSeason.of(List.of("winter")) starts {"hunger_above": 0.3}
"""
import json
import sys
from pathlib import Path

import behaviour_check as bc

# GroundSeason.Season order, so the written list is stable.
SEASONS = ("spring", "summer", "autumn", "winter")


def seasons(condition, named):
    """The calendar seasons in which a condition made only of season, not, all and any holds; None if it tests
    anything else. `named` is the plan's [seasons]."""
    if set(condition) == {"season"}:
        name = condition["season"]
        found = named.get(name, name)
        found = {found} if isinstance(found, str) else set(found)
        if not found <= set(SEASONS):
            raise ValueError(f"season: unknown season {name!r}, expected a [seasons] name or one of {', '.join(SEASONS)}")
        return found
    if set(condition) == {"not"}:
        inner = seasons(condition["not"], named)
        return None if inner is None else set(SEASONS) - inner
    if set(condition) in ({"all"}, {"any"}):
        parts = [seasons(c, named) for c in next(iter(condition.values()))]
        if not parts or None in parts:
            return None
        return set.intersection(*parts) if "all" in condition else set.union(*parts)
    return None


def has_season(condition):
    return any(isinstance(v, dict) and has_season(v) or isinstance(v, list) and any(map(has_season, v)) or k == "season"
               for k, v in condition.items())


def split(starts, named):
    """The gate's calendar seasons (None: any) and the starts without them. Raises if the season cannot be separated."""
    alone = seasons(starts, named)
    if alone is not None:
        return gate_of(alone), {}
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    found = [(t, seasons(t, named)) for t in tests]
    rest = [t for t, s in found if s is None]
    if any(map(has_season, rest)):
        raise ValueError("starts: season is combined with other tests, so it cannot become a gate")
    if len(rest) == len(tests):
        return None, starts
    return (gate_of(set.intersection(*(s for _, s in found if s is not None))),
            rest[0] if len(rest) == 1 else {"all": rest})


def gate_of(open_seasons):
    if not open_seasons:
        raise ValueError("starts: its season conditions never hold together")
    return None if len(open_seasons) == len(SEASONS) else [s for s in SEASONS if s in open_seasons]


def java(gate):
    """The Java gate for split's seasons."""
    return f"GroundSeason.of(List.of({', '.join(map(json.dumps, gate))}))" if gate else "GroundSeason.ANY"


def gates(root, mob):
    """split for each behaviour of a checked plan whose starts test the season, by name; the ValueError for one whose
    season cannot be separated."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    out = {}
    for name, b in bc.merged_behaviours(plan, bc.Vocab(root)).items():
        if has_season(b.get("starts", {})):
            try:
                out[name] = split(b["starts"], plan.get("seasons", {}))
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
