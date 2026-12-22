"""Compile a checked plan's lone hunt from the water into the kit's WaterHuntDriver.Plan (#450, #448).

    python3 tools/water_hunt_plan.py crocodile

A swimmer's hunt: its chase moves in a profile.moves.swim gait, and it takes prey in its water zones as well as in the
shallows and on the ground (the orca's and great white shark's also in the deep). What it is to hunt (HuntRoutine) is hunt_plan.py's; this adds the water: the zones its
diet takes prey in by its swim speed, and a roll of its kill in water before it eats (the crocodile's death_roll).
A wait_and_strike without a source (the pike's) lurks beside its prey and swallows it: no eat_kill.
Shows the Java expression and what is still deferred. The names it uses are those of HuntRoutine (all its records),
WaterHuntDriver, FoodSignal, GroundCalls and SignalDelivery (qualified), FlightDriver.Gait and GroundPlan's Action and
Duration.
"""
import json
import math
import sys

import behaviour_check as bc
from hunt_plan import HOWS, WAITS, compile_carry, hunts_in, java_set


def compile_water_hunt(root, mob):
    """The WaterHuntDriver.Plan expression and what of the plan's hunting it does not play; None for a plan whose hunt
    does not swim (hunt_plan.py's) or that has none."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    profile = plan["profile"]
    swim = profile.get("moves", {}).get("swim", {})
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}: {message}")

    def only(key, table, allowed):
        for field in sorted(table.keys() - set(allowed)):
            require(False, f"{key}.{field}", "not supported by the water hunt")

    def positive(key, value):
        require(isinstance(value, (int, float)) and 0 < value < math.inf, key, "expected a positive number")
        return value

    def duration(key, seconds):
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, key, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    hunts = hunts_in(behaviours)
    if not hunts:
        return None
    require(len(hunts) == 1, "behaviours", f"expected one hunt, found {' and '.join(hunts)}")
    name, hunt = hunts[0], behaviours[hunts[0]]
    key = f"behaviours.{name}"
    waits = hunt["template"] == WAITS
    run = "approach" if waits else "move"
    if hunt["template"] not in ("chase", WAITS) or swim.get(hunt.get(run, {}).get("gait"), 0) <= 0:
        return None
    defaults = vocab.templates[hunt["template"]]["numbers"]
    only(key, hunt, {"template", "starts", "sends", run} | ({"wait", "strike", "strike_within", "hold"} if waits
                     else {"finish", "start_within", "chase_max", "time", "together"}))
    only(f"{key}.{run}", hunt[run], ["gait"])
    gait = hunt[run]["gait"]

    starts = hunt.get("starts", {})
    tests = starts.get("all", []) if set(starts) == {"all"} else []
    found = {k: v for t in tests for k, v in t.items()}
    require(set(found) == {"hunger_above", "prey_within"} and len(tests) == 2, f"{key}.starts",
            "expected all of hunger_above and prey_within")
    within = positive(f"{key}.starts.prey_within", found["prey_within"])
    within = min(within, positive(f"{key}.start_within", hunt.get("start_within", within)))

    slot = "strike" if waits else "finish"
    finish = hunt[slot]
    only(f"{key}.{slot}", finish, ["action", "gait"])
    clip = finish["action"]
    require("hit" in clips[clip].get("marks", {}), f"{key}.{slot}.action", f"{clip} has no hit mark for its strike to land at")
    stalk = "null"
    if waits:
        only(f"{key}.wait", hunt["wait"], ["action"])
        lurk = hunt["wait"]["action"]
        require("loop" in clips[lurk], f"{key}.wait.action", f"{lurk} needs a hold loop")
        close = positive(f"{key}.strike_within", hunt.get("strike_within", defaults["strike_within"]))
        stalk = f"new Stalk(new Gait({quote(gait)}, {swim[gait]}F), {quote(lurk)}, {close})"
    if "gait" in finish:
        require(finish["gait"] == gait and finish["gait"] in clips[clip].get("with", []), f"{key}.{slot}.gait",
                f"expected its move gait, allowed by {clip}")

    zones = bc.zones_of(profile, vocab)
    speeds = bc.top_speeds(profile)

    def selectors(entries):
        return f"List.of({', '.join(f'new Selector({quote(k)}, {quote(v)})' for e in entries for k, v in e.items())})"

    deferred = []
    diets = []
    for i, entry in enumerate(plan["diet"]):
        if entry.get("takes") != "animal":
            continue
        if entry["how"] not in ({"strike"} if waits else HOWS):
            deferred.append(f"diet[{i}] (how = {entry['how']} waits)")
            continue
        where = {}
        for zone in sorted(entry["where"]):
            mode = bc.zone_mode(zone, vocab)
            require(mode in ("swim", "ground"), f"diet[{i}].where", f"takes prey in {zone}, where a water hunt never goes")
            # As the food web has it: an ambusher that swims lunges at what stands in the shallows.
            lunge = speeds.get("swim", 0) if zone == "shallows" and entry["how"] == "ambush" else 0
            where[zone] = max(speeds.get(mode, 0), lunge)
        low, high = entry["mass"]
        diets.append(f"new Diet({low}, {high}, Map.of({', '.join(f'{quote(z)}, {s}F' for z, s in where.items())}), "
                     f"How.{entry['how'].upper()}, {selectors(entry.get('never', []))}, {selectors(entry.get('prefers', []))}, "
                     f"{str(entry.get('own_species', False)).lower()})")
    require(diets, "diet", f"no animals taken by {'strike' if waits else ', '.join(sorted(HOWS))}")

    # A roll of its kill: one step that plays to its end, with food, in some zones, once (the crocodile's death_roll).
    rolls = [n for n, b in behaviours.items() if "steps" in b and b.get("state") == "feeding"
             and any(t.get("has_food") for t in b.get("starts", {}).get("all", []))]
    require(len(rolls) <= 1, "behaviours", f"expected at most one roll of its kill, found {' and '.join(rolls)}")
    roll, roll_zones = "null", set()
    if rolls:
        roll_name, step_plan = rolls[0], behaviours[rolls[0]]
        roll_key = f"behaviours.{roll_name}"
        only(roll_key, step_plan, ["steps", "state", "starts"])
        steps = step_plan["steps"]
        require(len(steps) == 1 and set(steps[0]) == {"action", "until"} and steps[0]["until"] == {"action_done": True},
                f"{roll_key}.steps", "expected one action played to its end")
        rolled = steps[0]["action"]
        require("loop" not in clips[rolled], f"{roll_key}.steps", f"{rolled} must play once, not hold")
        tests = step_plan["starts"].get("all", []) if set(step_plan["starts"]) == {"all"} else []
        roll_zones = {t["in_zone"] for t in tests if set(t) == {"in_zone"}}
        require(roll_zones and len(tests) == 2 + len(roll_zones) and {"has_food": True} in tests
                and {"not": {"after": roll_name}} in tests, f"{roll_key}.starts",
                f"expected all of has_food, in_zone and not after {roll_name}")
        roll = f"new WaterHuntDriver.Roll({quote(roll_name)}, {quote(rolled)}, {java_set(roll_zones)})"

    meals = [n for n, b in behaviours.items() if b.get("template") == "eat_kill"]
    # A strike from a wait swallows its prey where it is: no meal at a carcass.
    sent = [(name, hunt, vocab.templates[hunt["template"]])]
    eat, eaten_by = {}, "null"
    if waits:
        require(not meals and not rolls, "behaviours.eat_kill", "expected none: its strike swallows its prey")
    else:
        require(len(meals) == 1, "behaviours.eat_kill", f"expected one eat_kill, found {len(meals)}")
        eat_name, eat = meals[0], behaviours[meals[0]]
        eat_key = f"behaviours.{eat_name}"
        only(eat_key, eat, ["template", "starts", "sends", "eat", "hold", "returns"])
        if rolls:
            # After the roll, or straight away where it does not roll.
            unrolled = [{"has_food": True}, *({"not": {"in_zone": z}} for z in sorted(roll_zones))]
            require(eat.get("starts") == {"any": [{"after": roll_name}, {"all": unrolled}]}
                    or eat.get("starts") == {"any": [{"all": unrolled}, {"after": roll_name}]}, f"{eat_key}.starts",
                    f"expected any of after {roll_name} and has_food where it does not roll")
        else:
            require(eat.get("starts") == {"has_food": True}, f"{eat_key}.starts", "expected has_food")
        only(f"{eat_key}.eat", eat["eat"], ["action", "gait"])
        eaten = eat["eat"]["action"]
        # It holds still at its kill, so a gait only says the clip is allowed in the water.
        require(eat["eat"].get("gait") in (None, *clips[eaten].get("with", [])), f"{eat_key}.eat.gait",
                f"not allowed by {eaten}")
        # A clip without a loop is a bite, which WaterHuntDriver repeats, as SwimDriver a feed's.
        templates = vocab.templates["eat_kill"]
        sent.append((eat_name, eat, templates))
        eaten_by = (f"new Action({quote(eat_name)}, {quote(eaten)}, "
                    f"{duration(eat_key + '.hold', eat.get('hold', templates['numbers']['hold']))})")
    for n, b, template in sent:
        signal = b.get("sends", template.get("sends", ""))
        if signal and not (signal == "noise" and b is hunt) and not (signal == "food" and b is eat):
            deferred.append(f"{n}.sends ({signal} is not sent)")
    returns = eat.get("returns", 0)
    require(isinstance(returns, int) and returns >= 0, "behaviours.eat_kill.returns", "expected a whole number of returns")
    group = hunt.get("together", False)
    if group:
        deferred.append("group hunting roles, sides and a smallest group (no plan names one)")
    elif profile.get("social", {}).get("form") in bc.GROUPED | {"pair"}:
        deferred.append("group hunting (each hunts for itself)")
    comes = ""
    if eat and any(d.get("source") == "carrion" for d in plan["diet"]):
        # Another's kill in the water draws it, as one on land draws those that walk (ground_plan.py).
        food = vocab.signals["food"]
        channels = food["channel"] if isinstance(food["channel"], list) else [food["channel"]]

        def reactions(table):
            return f"Map.of({', '.join(f'SignalDelivery.Relation.{k.upper()}, {quote(v)}' for k, v in sorted(table.items()))})"

        comes = (f'.with(new FoodSignal.Comes(new GroundCalls.Sends("food", '
                 f"Set.of({', '.join(f'SignalDelivery.Channel.{c.upper()}' for c in channels)}), {food['range']}, "
                 f"{reactions(food['reactions'])}), {reactions(plan.get('reactions', {}).get('food', {}))}))")
    carry = ""
    for n, b in behaviours.items():
        if b.get("template") == "carry":
            only(f"behaviours.{n}", b, ["template", "starts", "sends", "move", "to"])
            only(f"behaviours.{n}.move", b["move"], ["gait"])
            require(not carry, f"behaviours.{n}", "expected one carry")
            swims = b["move"]["gait"]
            require(swim.get(swims, 0) > 0, f"behaviours.{n}.move.gait", f"{swims} has no speed in profile.moves.swim")
            require("threat_within" not in str(b["starts"]), f"behaviours.{n}.starts", "a swimmer does not look for a threat first")
            carry = f", {compile_carry(n, b, f'new Gait({quote(swims)}, {swim[swims]}F)', vocab, zones, require, positive)}"
            deferred.append("the carried kill is not drawn on the client (no picture of prey in its mouth)")
        elif b.get("template") == "dig_out":
            deferred.append(f"{n} (dig_out)")

    ground = profile.get("moves", {}).get("ground", {})
    walk = ground.get("walk", min(ground.values(), default=0))
    chase = (f"new Chase(new Gait({quote(gait)}, {swim[gait]}F), "
             f"{within if waits else positive(key + '.chase_max', hunt.get('chase_max', defaults['chase_max']))})")
    # From a wait it follows no further than it starts on prey, and its hold is how long it lurks.
    time = hunt.get("hold", defaults["hold"]) if waits else hunt.get("time", defaults["time"])
    kill = f"{carry or ', null'}, {returns}" if carry or returns else ""
    routine = (f"new HuntRoutine(new Hunt({quote(name)}, {found['hunger_above']}, {within}, null, {quote(mob)}, "
               f"{java_set(zones)}, List.of({', '.join(diets)}), {stalk}, {chase}, {quote(clip)}, "
               f"{str('gait' in finish).lower()}, {duration(key + '.time', time)}{', true' if group else ''}), {eaten_by}{kill})")
    if hunt.get("sends", vocab.templates[hunt["template"]].get("sends", "")) == "noise":
        routine += ".heard()"
    routine += f".weighs({profile['mass']})"
    gills = ", true" if "fish" in profile.get("kinds", []) else ""
    return f"new WaterHuntDriver.Plan({routine}, {roll}, {walk}F{gills}){comes}", deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_water_hunt(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled:
        print(f"WATER_HUNT = {compiled[0]}\nDeferred: {', '.join(compiled[1])}.")
    else:
        print(f"{mob}: no hunt from the water.")


if __name__ == "__main__":
    main()
