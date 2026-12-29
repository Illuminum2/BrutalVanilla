"""Compile a checked plan's lone hunt on the ground into the kit's HuntRoutine, and what a mob is as prey (#450).

    python3 tools/hunt_plan.py eurasian_lynx

Shows the Java expression for HuntDriver (a chase that is hunted together is a group's, GroupHunt), what is still deferred, and the mob's prey profiles by form. The names it
uses are those of HuntRoutine (all its records, Carry too), FlightDriver.Gait and GroundPlan's Action and Duration.
"""
import json
import math
import sys

import behaviour_check as bc
from ground_plan import tests_in

HUNTS = {"stalk_and_pounce", "chase"}
HOWS = {"rush", "pursuit", "ambush"}
WAITS = "wait_and_strike"


def hunts_in(behaviours):
    """The names of its hunts on the ground: a wait_and_strike that names no source takes live prey (the heron's)."""
    return [n for n, b in behaviours.items()
            if b.get("template") in HUNTS or b.get("template") == WAITS and "source" not in b]


def java_set(names):
    return f"Set.of({', '.join(map(json.dumps, sorted(names)))})"


def compile_hunt(root, mob):
    """The HuntRoutine expression and what of the plan's hunting it does not play; None for a plan with no such hunt
    (a raptor's stoop is flight_plan.py's)."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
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
            require(False, f"{key}.{field}", "not supported by the hunt routine")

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
    stalks = hunt["template"] == "stalk_and_pounce"
    defaults = vocab.templates[hunt["template"]]["numbers"]
    # From a wait: prey this near is struck at once, and followed no further than it starts on it. Its finish is the meal.
    waits = hunt["template"] == WAITS
    run = "chase" if stalks else "approach" if waits else "move"
    only(key, hunt, {"template", "starts", "sends", "finish", run} | ({"wait", "strike", "hold"} if waits
                     else {"start_within", "chase_max", "time"})
         | ({"ends", "approach", "strike", "strike_within"} if stalks else set() if waits else {"together"}))
    require(run in hunt, f"{key}.{run}", "needs the gait it runs in")

    def gait_of(slot, where):
        gait_name = slot["gait"]
        speed = profile["moves"].get("ground", {}).get(gait_name, 0)
        require(speed > 0, f"{where}.gait", f"{gait_name} needs a positive profile.moves.ground speed")
        return f"new Gait({quote(gait_name)}, {speed}F)"

    def gait(slot):
        only(f"{key}.{slot}", hunt[slot], ["gait"])
        return gait_of(hunt[slot], f"{key}.{slot}")

    # Its starts: all of hunger_above and prey_within, and not group_beyond for one that needs its pack.
    starts = hunt.get("starts", {})
    tests = starts.get("all", []) if set(starts) == {"all"} else []
    pack = [t["not"]["group_beyond"] for t in tests if set(t) == {"not"} and set(t["not"]) == {"group_beyond"}]
    found = {k: v for t in tests for k, v in t.items() if k != "not"}
    require(set(found) == {"hunger_above", "prey_within"} and len(pack) <= 1 and len(tests) == 2 + len(pack),
            f"{key}.starts", "expected all of hunger_above and prey_within, with or without not group_beyond")
    hungry = found["hunger_above"]
    within = positive(f"{key}.starts.prey_within", found["prey_within"])
    # An authored start_within narrows prey_within; a template's default does not take back what starts allows.
    within = min(within, positive(f"{key}.start_within", hunt.get("start_within", within)))
    near = float(positive(f"{key}.starts.not.group_beyond", pack[0])) if pack else "null"

    deferred = []
    spotted = False
    time = hunt.get("hold", defaults["hold"]) if waits else hunt.get("time", defaults["time"])
    if waits:
        deferred.append(f"{name}.wait (its prey is within its strike already, so it strikes without waiting)")
    if "ends" in hunt:
        ends = hunt["ends"]
        tests = ends["any"] if set(ends) == {"any"} else [ends]
        found = {k: v for t in tests for k, v in t.items()}
        require(set(found) <= {"spotted", "time"} and len(found) == sum(map(len, tests)) == len(tests), f"{key}.ends",
                "expected any of spotted and time")
        time = found.get("time", time)
        spotted = found.get("spotted") is True

    # The way out of a wait is its strike when the plan names no other clip for it (strike_plan.py).
    finish = hunt.get("strike", hunt["wait"]) if waits else hunt["finish"]
    only(f"{key}.finish", finish, ["action", "gait"])
    clip = finish["action"]
    require("hit" in clips[clip].get("marks", {}), f"{key}.finish.action", f"{clip} has no hit mark for its strike to land at")
    if "gait" in finish:
        require(finish["gait"] == hunt[run]["gait"] and finish["gait"] in clips[clip].get("with", []),
                f"{key}.finish.gait", f"expected its {run} gait, allowed by {clip}")
    stalk = "null"
    if stalks:
        require("action" in hunt["strike"], f"{key}.strike", "expected an action")
        only(f"{key}.strike", hunt["strike"], ["action"])
        # Out of its prey's sight it walks, where that is faster than its approach.
        ground = profile["moves"]["ground"]
        unseen = ""
        if ground.get("walk", 0) > ground.get(hunt["approach"]["gait"], float("inf")):
            unseen = f"{'' if spotted else ', false'}, {gait_of({'gait': 'walk'}, key + '.approach')}"
        stalk = (f"new Stalk({gait('approach')}, {quote(hunt['strike']['action'])}, "
                 f"{positive(key + '.strike_within', hunt.get('strike_within', defaults['strike_within']))}"
                 f"{', true' if spotted else ''}{unseen})")

    zones = bc.zones_of(profile, vocab)
    follows = zones - {vocab.mode_zone.get(mode) for mode in profile.get("escape", [])}

    def selectors(entries):
        return f"List.of({', '.join(f'new Selector({quote(k)}, {quote(v)})' for e in entries for k, v in e.items())})"

    diets = []
    for i, entry in enumerate(plan["diet"]):
        if entry.get("takes") != "animal":
            continue
        if entry["how"] not in ({"strike"} if waits else HOWS):
            deferred.append(f"diet[{i}] (how = {entry['how']} waits)")
            continue
        where = {}
        for zone in sorted(entry["where"]):
            require(bc.zone_mode(zone, vocab) == "ground", f"diet[{i}].where", f"takes prey in {zone}, where a ground hunt never goes")
            speeds = bc.top_speeds(profile)
            # As the food web has it: an ambusher that swims lunges at what stands in the shallows.
            lunge = speeds.get("swim", 0) if zone == "shallows" and entry["how"] == "ambush" else 0
            where[zone] = max(speeds.get("ground", 0), lunge)
        low, high = entry["mass"]
        diets.append(f"new Diet({low}, {high}, Map.of({', '.join(f'{quote(z)}, {s}F' for z, s in where.items())}), "
                     f"How.{entry['how'].upper()}, {selectors(entry.get('never', []))}, {selectors(entry.get('prefers', []))}, "
                     f"{str(entry.get('own_species', False)).lower()})")
    require(diets, "diet", f"no animals taken by {'strike' if waits else ', '.join(sorted(HOWS))}")

    meals = {n: b for n, b in behaviours.items() if b.get("template") == "eat_kill"}
    if waits:
        meals = {name: {"starts": {"has_food": True}, "sends": "", "eat": hunt["finish"]}}
    require(len(meals) == 1, "behaviours.eat_kill", f"expected one eat_kill, found {len(meals)}")
    (eat_name, eat), = meals.items()
    eat_key = f"behaviours.{eat_name}"
    only(eat_key, eat, ["template", "starts", "sends", "eat", "hold", "returns"])
    require(eat.get("starts") == {"has_food": True}, f"{eat_key}.starts", "expected has_food")
    only(f"{eat_key}.eat", eat["eat"], ["action"])
    eaten = eat["eat"]["action"]
    require("loop" in clips[eaten], f"{eat_key}.eat.action", f"{eaten} needs a hold loop")
    templates = vocab.templates["eat_kill"]

    for n, b, template in ((name, hunt, vocab.templates[hunt["template"]]), (eat_name, eat, templates)):
        signal = b.get("sends", template.get("sends", ""))
        # HuntDriver makes the noise; GroundRoutine shows its kill to those that eat carrion.
        if signal and (n, signal) not in ((name, "noise"), (eat_name, "food")):
            deferred.append(f"{n}.sends ({signal} is not sent)")
    sends = hunt.get("sends", vocab.templates[hunt["template"]].get("sends", ""))
    returns = eat.get("returns", 0)
    require(isinstance(returns, int) and returns >= 0, f"{eat_key}.returns", "expected a whole number of returns")
    carry, carry_name = "null", None
    carries = [n for n, b in behaviours.items() if b.get("template") == "carry"]
    if carries:
        require(len(carries) == 1, "behaviours", f"expected one carry, found {' and '.join(carries)}")
        carry_name, carried = carries[0], behaviours[carries[0]]
        carry_key = f"behaviours.{carry_name}"
        only(carry_key, carried, ["template", "starts", "sends", "move", "to"])
        only(f"{carry_key}.move", carried["move"], ["gait"])
        if profile["moves"].get("ground", {}).get(carried["move"]["gait"], 0) <= 0:
            # An otter swims its catch to the bank: a swimmer's hunt is not this one's.
            deferred.append(f"{carry_name} (carry in the {carried['move']['gait']} gait, which it does not walk)")
            carry_name = None
        else:
            carry = compile_carry(carry_name, carried, gait_of(carried["move"], carry_key + ".move"), vocab, zones,
                                  require, positive)
    group = hunt.get("together", False)    # only a chase has it
    if group:
        deferred.append("group hunting roles, sides and a smallest group (no plan names one)")
    elif profile.get("social", {}).get("form") in bc.GROUPED | {"pair"}:
        deferred.append("group hunting (not together: each hunts for itself, the lion's pride_hunt wish needs roles)")
    for n, b in behaviours.items():
        conditions = [b.get("starts", {}), *(s.get("until", {}) for s in b.get("steps", []))]
        about = any(vocab.conditions[t]["group"] == "prey" for c in conditions for t in tests_in(c))
        if n not in (name, eat_name, carry_name) and b.get("template") != "feed" and (about or b.get("template") in ("carry", "dig_out")):
            deferred.append(f"{n} ({b.get('template', 'steps')})")

    chase = f"new Chase({gait(run)}, {within if waits else positive(key + '.chase_max', hunt.get('chase_max', defaults['chase_max']))})"
    return (f"new HuntRoutine(new Hunt({quote(name)}, {hungry}, {within}, {near}, {quote(mob)}, "
            f"{java_set(follows)}, List.of({', '.join(diets)}), {stalk}, {chase}, {quote(clip)}, "
            f"{str('gait' in finish).lower()}, {duration(key + '.time', time)}{', true' if group else ''}), "
            f"new Action({quote(eat_name)}, {quote(eaten)}, "
            f"{duration(eat_key + '.hold', eat.get('hold', templates['numbers']['hold']))})"
            f"{f', {carry}, {returns}' if carry_name or returns else ''})"
            f"{'.heard()' if sends == 'noise' else ''}.weighs({profile['mass']})"), deferred


def compile_carry(name, carried, gait, vocab, zones, require, positive):
    """The Java Carry of a carry behaviour in this gait (a Java Gait), also a swimmer's (water_hunt_plan.py)."""
    quote, key = json.dumps, f"behaviours.{name}"
    # Its starts: all of has_food, not at_place and, for a hunter that drags a kill off only when pressed, threat_within.
    tests = carried.get("starts", {}).get("all", [])
    found = {k: v for t in tests for k, v in t.items() if k != "not"}
    unless = [t["not"]["at_place"] for t in tests if set(t) == {"not"} and set(t["not"]) == {"at_place"}]
    require(set(carried.get("starts", {})) == {"all"} and len(tests) == len(found) + len(unless)
            and len(unless) == 1 and found.get("has_food") is True and set(found) <= {"has_food", "threat_within"},
            f"{key}.starts", "expected all of has_food and not at_place, with or without threat_within")
    threat = (float(positive(f"{key}.starts.threat_within", found["threat_within"])) if "threat_within" in found else "null")
    at = carried["to"]
    require(unless[0] == at, f"{key}.starts.not.at_place", f"waits until it is away from {unless[0]}, but it carries to {at}")
    zone = vocab.places[at]["zone"]
    require(zone in zones, key, f"{at} is in {zone}, not one of its zones")
    return f"new Carry({quote(name)}, {gait}, new GroundRestPlace({quote(at)}, {quote(zone)}), {threat})"


def prey_profiles(root, mob):
    """What a hunter's diet asks of this mob, by form ("main", its forms, "young"): HuntRoutine.Profile expressions."""
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    vocab = bc.Vocab(root)
    marked = {place: rule["zone"] for place, rule in vocab.places.items() if rule["zone"] != "ground"}
    used = {marked[b[key]] for b in bc.merged_behaviours(plan, vocab).values() for key in ("at", "to") if b.get(key) in marked}
    return {row.form: (f"new Profile({json.dumps(mob)}, {json.dumps(plan['archetype'])}, {row.mass}, {java_set(row.kinds)}, "
                       f"{java_set(row.defence)}, {row.speeds.get('ground', 0)}F, "
                       f"{java_set((row.zones & bc.REFUGE_ZONES) - row.escape)}, "
                       f"{round(bc.own_appeal(row, vocab), 4)}, {java_set(row.escape)}, {row.bold}, "
                       f"{java_set(row.zones & set(marked.values()) | used)})")
            for row in bc.rows_of(mob, plan, vocab)}


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_hunt(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled:
        print(f"HUNT = {compiled[0]}\nDeferred: {', '.join(compiled[1])}.")
    else:
        print(f"{mob}: no hunt on the ground.")
    for form, java in prey_profiles(bc.ROOT, mob).items():
        print(f"{form}: {java}")


if __name__ == "__main__":
    main()
