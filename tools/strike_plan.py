"""Compile a checked plan's wait_and_strike feed on water_catch for the kit's StrikeFeed (#450).

    python3 tools/strike_plan.py heron

Shows the Java expression for new StrikeFeed(plan, random) and what is still deferred. A wait_and_strike without that
source hunts live prey: tools/hunt_plan.py compiles it.
"""
import json
import math
import sys

import behaviour_check as bc
import ground_season

SOURCE = "water_catch"


def compile_strike(root, mob, walk=None):
    """The StrikeFeed.Plan Java expression and what the plan has that it does not play; None without such a feed.

    `walk`: the (gait, speed) of its wander. Without an approach, `in_zone` then holds where it eats, not where it sets
    out, as for a feed (#385): it walks to a spot in that zone."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{key}: {message}")

    feeds = [n for n, b in behaviours.items() if b.get("template") == "wait_and_strike" and b.get("source") == SOURCE]
    if not feeds:
        return None
    require(len(feeds) == 1, "wait_and_strike", f"expected one on {SOURCE}, found {len(feeds)}")
    name, feed = feeds[0], behaviours[feeds[0]]
    for field in sorted(feed.keys() - {"template", "starts", "approach", "wait", "strike", "finish", "source", "hold",
                                       "strike_within"}):
        require(False, f"{name}.{field}", "not supported by the strike feed")
    numbers = vocab.templates["wait_and_strike"]["numbers"]

    def action(slot, gait=False):
        """The clip of an action slot, None when unfilled. `gait`: may add one, which moves nothing here."""
        if slot not in feed:
            return None
        for field in sorted(feed[slot].keys() - ({"action", "gait"} if gait else {"action"})):
            require(False, f"{name}.{slot}.{field}", "not supported by the strike feed")
        return feed[slot]["action"]

    starts = feed.get("starts", {})
    try:
        season, starts = ground_season.split(starts, plan.get("seasons", {}))
    except ValueError as error:
        require(False, f"{name}.starts", str(error).removeprefix("starts: "))
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    found = {k: v for test in tests for k, v in test.items()}
    require("hunger_above" in found and set(found) <= {"hunger_above", "in_zone"}
            and len(found) == sum(map(len, tests)),
            f"{name}.starts", "expected hunger_above, alone or with (all) in_zone")

    entries = [d for d in plan.get("diet", []) if d.get("source") == SOURCE]
    require(len(entries) == 1, f"{name}.source", f"{SOURCE} needs one [[diet]] entry, not {len(entries)}")
    zones = set(entries[0].get("where") or vocab.sources[SOURCE]["where"])
    start_zone = found.get("in_zone")
    require(start_zone is None or start_zone in zones, f"{name}.starts.in_zone",
            f"its diet takes no {SOURCE} in {start_zone}")

    gait, speed, wait_zone = None, 0, None
    if "approach" in feed:
        require(set(feed["approach"]) == {"gait"}, f"{name}.approach", "expected a gait alone")
        gait = feed["approach"]["gait"]
        speeds = {g: s for mode in plan["profile"].get("moves", {}).values() for g, s in mode.items()}
        speed = speeds.get(gait, 0)
        require(speed > 0, f"{name}.approach.gait", f"{gait} has no speed in profile.moves")
    elif walk and start_zone is not None:
        (gait, speed), wait_zone, start_zone = walk, start_zone, None

    wait = action("wait")
    require("loop" in clips[wait], f"{name}.wait.action", f"{wait} needs a hold loop")
    strike, finish = action("strike", gait=True), action("finish")

    seconds = feed.get("hold", numbers["hold"])
    low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
    require(0.05 <= low <= high <= 86400, f"{name}.hold", "expected one tick to one day in seconds")
    within = feed.get("strike_within", numbers["strike_within"])
    require(isinstance(within, (int, float)) and 0 < within < math.inf, f"{name}.strike_within", "expected blocks > 0")

    def optional(value):
        return "null" if value is None else quote(value)

    where = f"Set.of({', '.join(map(quote, sorted(zones)))})"
    deferred = [f"{n} ({b.get('template', n)})" for n, b in behaviours.items() if n != name]
    return (f"new StrikeFeed.Plan({quote(name)}, {found['hunger_above']}, {optional(start_zone)}, "
            f"new GroundFood.Source({quote(SOURCE)}, {where}), {optional(gait)}, {speed}F, {within}, "
            f"new GroundPlan.Duration({round(low * 20)}, {round(high * 20)}), {quote(wait)}, {optional(strike)}, "
            f"{optional(finish)})" + (f".during({ground_season.java(season)})" if season else "")
            + (f".in({quote(wait_zone)})" if wait_zone else "")), deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_strike(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled is None:
        raise SystemExit(f"{mob} has no wait_and_strike feed on {SOURCE}.")
    print(compiled[0])
    print(f"Deferred: {', '.join(compiled[1])}.")


if __name__ == "__main__":
    main()
