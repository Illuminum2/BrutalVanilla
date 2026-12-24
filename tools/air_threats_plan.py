"""A flier's threat responses for the kit's FlightThreats (#449): its flee, its alert and its guard over food; and
its squabble with its own kind at a carcass, for the kit's Squabble."""
import json
import math

import behaviour_check as bc


def compile_guard(behaviours, vocab, kills):
    """The Java FlightThreats.Guard of the plan's warn at food (None without one), its name and what is deferred."""
    warns = [n for n, b in behaviours.items() if b.get("template") == "warn"]
    if not warns:
        return None, set(), []
    name, b = warns[0], behaviours[warns[0]]

    def refuse(why):
        return None, set(), [f"{name} ({why})"]

    if len(warns) > 1:
        return refuse(f"expected one warn, not {len(warns)}")
    extra = sorted(b.keys() - {"template", "starts", "display", "hold", "sends"})
    if extra or set(b["display"]) != {"action"}:
        return refuse(f"{(extra or ['display'])[0]}: not supported in a flier's warn")
    tests = b["starts"].get("all", [])
    found = {k: v for t in tests for k, v in t.items()}
    unless = found.pop("not", None)
    food = found.keys() - {"threat_within"}
    if (len(tests) != len(found) + (unless is not None) or unless not in (None, {"threat_heavier": True})
            or "threat_within" not in found or food not in ({"has_food"}, {"carcass_within"})):
        return refuse("starts: expected all of has_food or carcass_within, threat_within and not threat_heavier")
    if food == {"has_food"} and not kills:
        return refuse("has_food: it makes no kill")
    template = vocab.templates["warn"]
    hold = b.get("hold", template["numbers"]["hold"])
    short, long = hold if isinstance(hold, list) else (hold, hold)
    carcass = float(found["carcass_within"]) if food == {"carcass_within"} else "null"
    guard = (f"new FlightThreats.Guard(new Action({json.dumps(name)}, {json.dumps(b['display']['action'])}, "
             f"new Duration({round(short * 20)}, {round(long * 20)})), {found['threat_within']}, "
             f"{str(unless is not None).lower()}, {carcass})")
    sends = b.get("sends", template.get("sends", "threat"))
    return guard, {name}, [f"{name}.sends (a flier's display sends no {sends})"] if sends != "threat" else []


def compile_squabble(plan, name, b):
    """The Java Squabble.Plan of an interact at a carcass where the heavier displays and the lighter walks off, else
    None."""
    inter = next((i for i in plan["interaction"] if i["name"] == b.get("interaction")), {})
    found = {k: v for t in b.get("starts", {}).get("all", []) for k, v in t.items()}
    steps = inter.get("steps", [])
    if (inter.get("other") != {"same_species": True} or found.keys() != {"carcass_within", "group_state", "hunger_above"}
            or found["group_state"] != "feeding" or len(steps) != 2):
        return None
    show, go = steps
    if (show.keys() != {"heavier", "until"} or set(show["heavier"]) != {"action"} or show["until"] != {"action_done": True}
            or go.keys() != {"lighter", "until"} or set(go["lighter"]) != {"gait"} or set(go["until"]) != {"moved"}):
        return None
    return (f"new Squabble.Plan({json.dumps(name)}, {found['carcass_within']}, {found['hunger_above']}, "
            f"{json.dumps(show['heavier']['action'])}, {json.dumps(go['lighter']['gait'])}, {go['until']['moved']})")


def compile_threats(root, plan, behaviours, kills=False):
    """The Java FlightThreats.Plan, the behaviours it runs and what is deferred; "null" where the flee cannot run.
    kills: whether it makes kills of its own to guard."""
    wakes = next((a["wake_above"] for a in behaviours.values()
                  if a.get("template") == "rest" and "wake_above" in a), 1)
    vocab = bc.Vocab(root)
    flies = plan["profile"].get("moves", {}).get("fly", {})
    flees = [n for n, b in behaviours.items() if b.get("template") == "flee"]
    if len(flees) != 1:
        return "null", set(), []
    name, b = flees[0], behaviours[flees[0]]

    def positive(value):
        return type(value) in (int, float) and 0 < value < math.inf

    def refuse(why):
        return "null", set(), [f"threat responses ({name}.{why})"]

    extra = sorted(b.keys() - {"template", "starts", "leave", "move", "arrive", "distance", "time", "sends"})
    if extra:
        return refuse(f"{extra[0]}: not supported in the air")
    for slot, clip in (("leave", "take_off"), ("arrive", "land")):
        if slot in b and b[slot] != {"action": clip}:
            return refuse(f"{slot}: the kit plays {clip}")
    gait = b.get("move", {}).get("gait")
    if set(b.get("move", {})) != {"gait"} or not positive(flies.get(gait)):
        return refuse("move: expected a profile.moves.fly gait")

    within, heavier, hurt = 0, False, 0
    starts = b.get("starts", {})
    for test in starts["any"] if set(starts) == {"any"} else [starts]:
        if set(test) == {"hurt"} and positive(test["hurt"]):
            hurt = test["hurt"]
            continue
        near, extra = test, False
        if set(test) == {"all"}:
            rest = [t for t in test["all"] if t != {"threat_heavier": True}]
            near, extra = (rest[0], True) if len(rest) == len(test["all"]) - 1 == 1 else (test, False)
        if within or set(near) != {"threat_within"} or not positive(near["threat_within"]):
            return refuse("starts: expected threat_within (with threat_heavier) and hurt")
        within, heavier = near["threat_within"], extra

    numbers = vocab.templates["flee"]["numbers"]
    distance = b.get("distance", numbers["distance"])
    low, high = distance if isinstance(distance, list) else (distance, distance)
    time = b.get("time", numbers["time"])
    short, long = time if isinstance(time, list) else (time, time)
    if not (positive(low) and positive(high) and low <= high and positive(short) and short <= long):
        return refuse("distance or time: expected positive numbers")

    used, deferred, alert = {name}, [], "null"
    if b.get("sends"):
        deferred.append(f"{name}.sends (a flier warns nobody yet)")
    alerts = [n for n, a in behaviours.items() if a.get("template") == "alert"]
    if len(alerts) == 1:
        other, a = alerts[0], behaviours[alerts[0]]

        def tests(key):
            table = a.get(key, {})
            listed = table["any"] if set(table) == {"any"} else [table]
            return {k: v for t in listed for k, v in t.items()}

        begins, ends = tests("starts"), tests("ends")
        if positive(begins.get("threat_within")) and positive(ends.get("threat_gone")):
            used.add(other)
            hears = begins.get("signal") == "alarm"
            alert = (f"new GroundPlan.Alert({json.dumps(other)}, null, {begins['threat_within']}, {str(hears).lower()}, "
                     f"false, {round(ends['threat_gone'] * 20)})")
            if "signal" in begins and not hears:
                deferred.append(f"{other}.starts.signal ({begins['signal']}: a flier hears only an alarm)")
            if a.get("sends"):
                deferred.append(f"{other}.sends (a flier warns nobody yet)")
            if "watch" in a:
                deferred.append(f"{other}.watch (it only stands and faces the threat)")
    guard, guards, waits = compile_guard(behaviours, vocab, kills)
    flee = (f"new FlightThreats.Flee({json.dumps(name)}, {flies[gait]}F, {within}, {str(heavier).lower()}, "
            f"{round(hurt * 20)}, {low}, {high}, new Duration({round(short * 20)}, {round(long * 20)}), "
            f"{str('arrive' in b).lower()})")
    if wakes < 1 and alert == "null":
        deferred.append("sleep.wake_above (it has no alert whose threat_within tells how near)")
        wakes = 1
    rest = [guard or "null", str(wakes)] if wakes < 1 else [guard] if guard else []
    value = (f"new FlightThreats.Plan({', '.join([str(plan['profile']['mass']), str(vocab.profile['player']['mass']), flee, alert, *rest])})")
    return value, used | guards, deferred + waits
