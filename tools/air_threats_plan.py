"""A flier's threat responses for the kit's FlightThreats (#449): its flee, and its alert where the plan has one."""
import json
import math

import behaviour_check as bc


def compile_threats(root, plan, behaviours):
    """The Java FlightThreats.Plan, the behaviours it runs and what is deferred; "null" where the flee cannot run."""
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
    flee = (f"new FlightThreats.Flee({json.dumps(name)}, {flies[gait]}F, {within}, {str(heavier).lower()}, "
            f"{round(hurt * 20)}, {low}, {high}, new Duration({round(short * 20)}, {round(long * 20)}), "
            f"{str('arrive' in b).lower()})")
    value = (f"new FlightThreats.Plan({plan['profile']['mass']}, {vocab.profile['player']['mass']}, {flee}, {alert})")
    return value, used, deferred
