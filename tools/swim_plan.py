"""Compile the swimmer inputs of a checked plan for SwimRoutine (#472, input agreement on #448).

    python3 tools/swim_plan.py green_sea_turtle

A plan is a swimmer when its wander's gait is a profile.moves.swim gait. Shows the three fields the shared generator
writes beside or instead of PLAN, and what is still deferred:

    public static final SwimRoutine SWIM = <SWIM>;
    public static final GroundTime.Gate SWIM_WINDOW = <SWIM_WINDOW>;
    public static final float SWIM_SPEED = <SWIM_SPEED>;
"""
import json
import math
import sys

import behaviour_check as bc
from ground_plan import rest_tests
from recovery_plan import compile_recovery

RULES = {None: "TIRED_ONLY", "all": "TIRED_AND_WINDOW", "any": "TIRED_OR_WINDOW"}


def compile_swim(root, mob):
    """The SWIM, SWIM_WINDOW and SWIM_SPEED Java expressions, and what the plan has that SwimRoutine does not play."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    swim = plan["profile"].get("moves", {}).get("swim", {})
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{key}: {message}")

    def only(name, table, allowed, prefix=""):
        for field in sorted(table.keys() - set(allowed)):
            require(False, f"{name}.{prefix}{field}", "not supported by the swim routine")

    def one(kind):
        names = [n for n, b in behaviours.items() if b.get("template") == kind]
        require(len(names) == 1, kind, f"expected one {kind}, found {len(names)}")
        return names[0], behaviours[names[0]]

    def action(name, b, slot):
        clip = b[slot]["action"]
        require("loop" in clips[clip], f"{name}.{slot}.action", f"{clip} needs a hold loop")
        seconds = b.get("hold", vocab.templates[b["template"]]["numbers"]["hold"])
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, f"{name}.hold", "expected one tick to one day in seconds")
        return f"new Action({quote(name)}, {quote(clip)}, new Duration({round(low * 20)}, {round(high * 20)}))"

    def java_set(names):
        return f"Set.of({', '.join(map(quote, sorted(names)))})"

    # A swimmer is a plan with a wander on a swim gait; its other wanders belong to the ground routine.
    swims = [n for n, b in behaviours.items() if b.get("template") == "wander"
             and swim.get(b.get("move", {}).get("gait"), 0) > 0]
    require(swims, "wander.move.gait", "no wander on a profile.moves.swim gait: not a swimmer")
    require(len(swims) == 1, "wander", f"expected one wander on a swim gait, found {len(swims)}")
    wander_name, wander = swims[0], behaviours[swims[0]]
    only(wander_name, wander, ["template", "starts", "move", "stay_in", "range"])
    # SwimDriver has no wander gate: a time or other condition would be dropped silently.
    require(wander.get("starts", {"idle": True}) == {"idle": True}, f"{wander_name}.starts", "expected idle")
    gait = wander["move"]["gait"]
    stay_in = set(wander.get("stay_in", []))
    require(stay_in, f"{wander_name}.stay_in", "expected the zones it swims in")
    radius = wander.get("range", vocab.templates["wander"]["numbers"]["range"])
    require(isinstance(radius, (int, float)) and 0 < radius < math.inf, f"{wander_name}.range", "expected blocks > 0")

    feed_name, feed = one("feed")
    only(feed_name, feed, ["template", "starts", "feed", "source", "hold"])
    tests = feed.get("starts", {})
    tests = tests["all"] if set(tests) == {"all"} else [tests]
    starts = {k: v for test in tests for k, v in test.items()}
    require("hunger_above" in starts and set(starts) <= {"hunger_above", "in_zone"}
            and len(starts) == sum(map(len, tests)),
            f"{feed_name}.starts", "expected hunger_above, alone or with (all) in_zone")
    feed_gait = feed["feed"].get("gait")
    require(feed_gait is None or feed_gait in clips[feed["feed"]["action"]].get("with", []),
            f"{feed_name}.feed.gait", "not allowed while feeding")
    source = feed["source"]
    entries = [d for d in plan.get("diet", []) if d.get("source") == source]
    require(len(entries) == 1, f"{feed_name}.source", f"{source} needs one [[diet]] entry, not {len(entries)}")
    where, own = set(vocab.sources[source]["where"]), entries[0].get("where")
    zones = set(own or where)
    if "in_zone" in starts:
        # The one zone it starts in narrows the diet's, as the runtime asks only where the food counts.
        own = zones = zones & {starts["in_zone"]}
        require(zones, f"{feed_name}.starts.in_zone", f"its diet takes no {source} in {starts['in_zone']}")
    require(zones & stay_in, f"{feed_name}.source",
            f"{source} only in {', '.join(sorted(zones))}, none of them its stay_in")
    eaten = (f"new GroundFood(List.of(new GroundFood.Diet({quote(source)}, {java_set(own) if own else 'null'}))), "
             f"new GroundFood.Source({quote(source)}, {java_set(where)})")

    rest_name, rest = one("rest")
    only(rest_name, rest, ["template", "starts", "lie", "hold", "wake", "wake_above", "at"])
    ashore, place = "null", rest.get("at")
    if place:
        place_zone = vocab.places[place]["zone"]
        require(place_zone in {"ground", "burrow"}, f"{rest_name}.at",
                f"{place} is in {place_zone}, where a swimmer never walks")
        require(place_zone in {"ground", *plan["profile"].get("zones", [])}, f"{rest_name}.at",
                f"{place} is in {place_zone}, not one of its zones (profile.zones)")
        walk = plan["profile"].get("moves", {}).get("ground", {}).get("walk", 0)
        require(walk > 0, f"{rest_name}.at", f"going to its {place} needs a profile.moves.ground.walk")
        ashore = f"new SwimRoutine.Ashore(new GroundRestPlace({quote(place)}, {quote(place_zone)}), {walk}F)"
    rest_starts = rest.get("starts", {})
    haul_name = None
    if not place and {"not": {"in_zone": "water"}} in rest_starts.get("all", []):
        # Anywhere out of the water: the change_mode onto the ground is its way there.
        hauls = [n for n, b in behaviours.items() if b.get("template") == "change_mode" and b.get("into") == "ground"]
        require(len(hauls) == 1, f"{rest_name}.starts",
                f"resting out of the water needs one change_mode into the ground, not {len(hauls)}")
        haul_name, haul = hauls[0], behaviours[hauls[0]]
        only(haul_name, haul, ["template", "starts", "act", "into"])
        tests = haul.get("starts", {}).get("all", [])
        found = {k: v for test in tests for k, v in test.items()}
        rest_starts = {"all": [t for t in rest_starts["all"] if t != {"not": {"in_zone": "water"}}]}
        tired = (rest_tests(rest_starts) or {}).get("tired_above", 0)
        require(set(haul["starts"]) == {"all"} and len(tests) == 2 and set(found) == {"in_zone", "tired_above"}
                and found["in_zone"] == "water" and found["tired_above"] <= tired, f"{haul_name}.starts",
                "expected in_zone water and a tired_above no higher than its rest's")
        walk = plan["profile"].get("moves", {}).get("ground", {}).get("walk", 0)
        require(walk > 0, haul_name, "going on from the shore needs a profile.moves.ground.walk")
        ashore = (f"new SwimRoutine.Ashore(GroundRestPlace.ANYWHERE, {walk}F, new SwimRoutine.HaulOut("
                  f"{quote(haul_name)}, {quote(haul['act']['action'])}, {found['tired_above']}))")
    conditions = rest_tests(rest_starts)
    require(conditions, f"{rest_name}.starts", "expected tired_above, alone or with (all) or instead of (any) day or night")
    time = conditions.get("time_is")
    rule = RULES[next(iter(rest_starts)) if time else None]
    window = f"GroundTime.Gate.is(GroundTime.Phase.{time.upper()})" if time else "GroundTime.Gate.ANY"

    played = {wander_name, feed_name, rest_name, haul_name}
    deferred = [f"{n} ({b.get('template', n)})" for n, b in behaviours.items() if n not in played]
    if place and place_zone == "burrow":
        deferred.append(f"{rest_name}.at (sleeps visibly at the entrance of its {place}; going inside waits)")
    if "wake_above" in rest:
        deferred.append(f"{rest_name}.wake_above (only a hit wakes a swimmer; it senses no threats asleep)")
    recovery, no_recovery = compile_recovery(behaviours)
    if no_recovery:
        deferred.append(f"recovery after a hit ({no_recovery})")
    hurry = str(rest.get("wake", "release") == "hurry").lower()
    return {
        "SWIM": (f"new SwimRoutine({java_set(stay_in)}, {radius}, "
                 f"new SwimRoutine.Feed({action(feed_name, feed, 'feed')}, {eaten}, {starts['hunger_above']}), "
                 f"new SwimRoutine.Rest({action(rest_name, rest, 'lie')}, {conditions['tired_above']}, "
                 f"SwimRoutine.RestRule.{rule}, {ashore}, {hurry}, {recovery}))"),
        "SWIM_WINDOW": window,
        "SWIM_SPEED": f"{swim[gait]}F",
    }, deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        fields, deferred = compile_swim(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    for name, value in fields.items():
        print(f"{name} = {value}")
    print(f"Deferred: {', '.join(deferred)}.")


if __name__ == "__main__":
    main()
