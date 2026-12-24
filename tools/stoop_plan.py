"""Compile a soaring plan's hunt from the air into the kit's StoopDriver.Plan (#385, #450).

    python3 tools/stoop_plan.py golden_eagle

What it is to hunt (HuntRoutine) is hunt_plan.py's; this adds the dive, its `hit` mark and what it plays over its kill.
Shows the Java expression and what is still deferred. flight_plan.py puts it into the bird's FlightDriver.Plan. The names
it uses are those of HuntRoutine (all its records), StoopDriver (qualified), FlightDriver.Gait and GroundPlan's Action
and Duration.
"""
import json
import math
import sys

import behaviour_check as bc
from ground_plan import hungriest
from hunt_plan import java_set

# provisional: the stoop template gives no time. Seconds from its start, then from its last blow, until it gives up.
TIME = [30, 60]


def compile_stoop(root, mob):
    """The StoopDriver.Plan expression, the behaviours it runs and what of them it does not play; None without a stoop."""
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    profile = plan["profile"]
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}: {message}")

    def only(key, table, allowed):
        for field in sorted(table.keys() - set(allowed)):
            require(False, f"{key}.{field}", "not supported by the stoop")

    def positive(key, value):
        require(isinstance(value, (int, float)) and 0 < value < math.inf, key, "expected a positive number")
        return value

    def duration(key, seconds):
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, key, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    hunts = [n for n, b in behaviours.items() if b.get("template") == "stoop"]
    if not hunts:
        return None
    require(len(hunts) == 1, "behaviours", f"expected one stoop, found {' and '.join(hunts)}")
    name, hunt = hunts[0], behaviours[hunts[0]]
    key = f"behaviours.{name}"
    only(key, hunt, ["template", "starts", "sends", "dive", "finish", "start_within"])

    starts = hunt.get("starts", {})
    tests = starts.get("all", []) if set(starts) == {"all"} else []
    found = {k: v for t in tests for k, v in t.items()}
    require(set(found) == {"hunger_above", "prey_within"} and len(tests) == 2, f"{key}.starts",
            "expected all of hunger_above and prey_within")
    feeds = {n: b for n, b in behaviours.items() if b.get("template") == "feed"}
    # Of several feeds the one with the highest threshold comes first (#375): FlightRoutine.mayHunt has carrion first.
    require(not feeds or found["hunger_above"] < hungriest(feeds), f"{key}.starts.hunger_above",
            "expected less than its feed's, which comes first")
    within = positive(f"{key}.starts.prey_within", found["prey_within"])
    within = min(within, positive(f"{key}.start_within", hunt.get("start_within", within)))

    # It gets above its prey as it soars, and must see it from up there.
    soars = [b for b in behaviours.values() if b.get("template") == "soar"]
    gaits = [b["move"]["gait"] for b in soars]
    require(len(gaits) == 1, "behaviours", f"expected one soar beside a stoop, found {len(gaits)}")
    height = soars[0].get("height", 0)
    require(within > height, f"{key}.starts.prey_within", f"expected more than the {height} blocks it soars at, got {within}")
    glide = positive(f"profile.moves.fly.{gaits[0]}", profile["moves"].get("fly", {}).get(gaits[0], 0))
    only(f"{key}.dive", hunt["dive"], ["action"])
    dive = hunt["dive"]["action"]
    require("hit" in clips[dive].get("marks", {}), f"{key}.dive.action", f"{dive} has no hit mark for its strike to land at")
    # provisional: no plan gives a dive's speed. The real top speed in the air, which the gaits are scaled down from.
    speed = positive("profile.top.fly", profile.get("top", {}).get("fly", 0))
    over = "null"
    if "finish" in hunt:
        only(f"{key}.finish", hunt["finish"], ["action"])
        over = quote(hunt["finish"]["action"])

    def selectors(entries):
        return f"List.of({', '.join(f'new Selector({quote(k)}, {quote(v)})' for e in entries for k, v in e.items())})"

    deferred = []
    diets = []
    for i, entry in enumerate(plan["diet"]):
        if entry.get("takes") != "animal":
            continue
        if entry["how"] != "stoop":
            deferred.append(f"diet[{i}] (how = {entry['how']} waits)")
            continue
        for zone in entry["where"]:
            require(zone == "ground", f"diet[{i}].where", f"takes prey in {zone}, where a stoop cannot land yet")
        low, high = entry["mass"]
        diets.append(f'new Diet({low}, {high}, Map.of("ground", {speed}F), How.STOOP, {selectors(entry.get("never", []))}, '
                     f"{selectors(entry.get('prefers', []))}, {str(entry.get('own_species', False)).lower()})")
    require(diets, "diet", "no animals taken by stoop")

    meals = [n for n, b in behaviours.items() if b.get("template") == "eat_kill"]
    require(len(meals) == 1, "behaviours.eat_kill", f"expected one eat_kill, found {len(meals)}")
    eat_name, eat = meals[0], behaviours[meals[0]]
    eat_key = f"behaviours.{eat_name}"
    only(eat_key, eat, ["template", "starts", "sends", "eat", "hold", "returns"])
    require(eat.get("starts") == {"has_food": True}, f"{eat_key}.starts", "expected has_food")
    only(f"{eat_key}.eat", eat["eat"], ["action"])
    eaten = eat["eat"]["action"]
    require("loop" in clips[eaten], f"{eat_key}.eat.action", f"{eaten} needs a hold loop")

    for n, b in ((name, hunt), (eat_name, eat)):
        signal = b.get("sends", vocab.templates[b["template"]].get("sends", ""))
        # Its driver shows its kill as food (FoodSignal).
        if signal and (n, signal) != (eat_name, "food"):
            deferred.append(f"{n}.sends ({signal} is not sent)")
    if eat.get("returns", 0):
        deferred.append(f"{eat_name}.returns (it eats once and leaves its kill)")
    if profile.get("social", {}).get("form") in bc.GROUPED | {"pair"}:
        deferred.append("group hunting (each hunts for itself)")
    # Its prey's appeal runs: StoopDriver chooses by HuntRoutine.choose, which grades it (HuntRoutine.grade).

    hold = eat.get("hold", vocab.templates["eat_kill"]["numbers"]["hold"])
    # As from a wait, it follows its prey no further than it starts on it.
    routine = (f"new HuntRoutine(new Hunt({quote(name)}, {found['hunger_above']}, {within}, null, {quote(mob)}, "
               f"{java_set(bc.zones_of(profile, vocab))}, List.of({', '.join(diets)}), null, "
               f"new Chase(new Gait({quote(gaits[0])}, {glide}F), {within}), {quote(dive)}, false, "
               f"{duration(key, TIME)}), new Action({quote(eat_name)}, {quote(eaten)}, {duration(eat_key + '.hold', hold)}))")
    return f"new StoopDriver.Plan({routine}.weighs({profile['mass']}), {speed}F, {over})", {name, eat_name}, deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_stoop(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled:
        print(f"STOOP = {compiled[0]}\nDeferred: {', '.join(compiled[2])}.")
    else:
        print(f"{mob}: no hunt from the air.")


if __name__ == "__main__":
    main()
