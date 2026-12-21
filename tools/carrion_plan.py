"""Compile a ground plan's feed on carrion into the kit's GroundPlan.Carrion (#450).

    python3 tools/carrion_plan.py spotted_hyena

Shows the Java expression for GroundPlan's carrion component and what is still deferred. The shared generator (#385)
writes it; besides GroundPlan.* the expression needs GroundPlan, GroundTime, PredatorFeed and java.util.Set.
"""
import json
import math
import sys

import behaviour_check as bc
from ground_plan import WALKED

STARTS = {"hunger_above", "carcass_within", "time_is"}


def compile_carrion(root, mob):
    """The Java expression, and what of the feed waits. (None, []) for a plan without a feed on carrion: carrion in the
    diet alone, or live prey, is no such feed (PredatorFeed). A ValueError names the key that is not supported."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    feeds = [(n, b) for n, b in bc.merged_behaviours(plan, vocab).items()
             if b.get("template") == "feed" and b.get("source") == "carrion"]
    if not feeds:
        return None, []
    quote = json.dumps
    name, b = feeds[-1]

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{name}.{field}: {message}")

    def only(table, allowed, prefix=""):
        for field in sorted(table.keys() - set(allowed)):
            require(False, prefix + field, "not supported by the carrion feed")

    require(len(feeds) == 1, "source", "only one feed on carrion supported")
    only(b, ["template", "starts", "source", "feed", "move", "hold", "sends"])

    starts = b.get("starts", {})
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    found = {k: v for t in tests for k, v in t.items()}
    require("hunger_above" in found and set(found) <= STARTS and len(found) == sum(map(len, tests)), "starts",
            "expected hunger_above, alone or with (all) carcass_within and time_is")
    within = found.get("carcass_within")
    require(within is None or 0 < within < math.inf, "starts.carcass_within", "expected blocks > 0")
    gate = f"is(GroundTime.Phase.{found['time_is'].upper()})" if "time_is" in found else "ANY"

    only(b["feed"], ["action"], "feed.")
    clip = b["feed"]["action"]
    require("loop" in bc.Card(folder).clips[clip], "feed.action", f"{clip} needs a hold loop")
    seconds = b.get("hold", vocab.templates["feed"]["numbers"]["hold"])
    low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
    require(0.05 <= low <= high <= 86400, "hold", "expected one tick to one day in seconds")

    # The gait it goes to the carcass in; it stands while it eats.
    only(b.get("move", {}), ["gait"], "move.")
    gait = b.get("move", {}).get("gait", "walk")
    speed = plan["profile"]["moves"].get("ground", {}).get(gait, 0)
    require(0 < speed < math.inf, "move.gait", f"{gait} needs a positive profile.moves.ground speed")

    entries = [d for d in plan.get("diet", []) if d.get("source") == "carrion"]
    require(len(entries) == 1, "source", f"carrion needs one [[diet]] entry, not {len(entries)}")
    where, own = set(vocab.sources["carrion"]["where"]), entries[0].get("where")
    require(own is None or set(own) <= where, "source", "its diet takes carrion where the source never is")
    zones = sorted(own or where)
    require(set(zones) & WALKED & bc.zones_of(plan["profile"], vocab), "source",
            f"carrion only in {', '.join(zones)}, where it never walks")

    deferred = [f"{name}.sends (the {b['sends']} signal waits)"] if b.get("sends") else []
    # float(): Java boxes no int into the feed's Double.
    return (f"new GroundPlan.Carrion(new Action({quote(name)}, {quote(clip)}, "
            f"new Duration({round(low * 20)}, {round(high * 20)})), "
            f"new PredatorFeed.CarrionFeed({quote(name)}, {found['hunger_above']}, "
            f"{'null' if within is None else float(within)}, Set.of({', '.join(map(quote, zones))})), "
            f"{speed}F, GroundTime.Gate.{gate})"), deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        value, deferred = compile_carrion(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    print(value or f"{mob}: no feed on carrion.")
    if deferred:
        print(f"Deferred: {', '.join(deferred)}.")


if __name__ == "__main__":
    main()
