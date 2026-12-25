"""Compile a soaring bird's checked plan into the inputs of the kit's FlightDriver (#473).

    python3 tools/flight_plan.py griffon_vulture

Shows the Java expressions for new FlightDriver.Plan(routine, times, soar, fly, walk, threats, pastime,
stoop, squabble, young) and what is still deferred. The
shared generator (#385) writes them with write_plan; `home` names the place whose mark the bird stands in.
"""
import json
import math
import re
import sys

import behaviour_check as bc
from air_threats_plan import compile_squabble, compile_threats
from recovery_plan import compile_recovery
from rut_plan import state_waits
from stoop_plan import compile_stoop
from young_plan import compile_flying_young

# The driver plays these by name round every flight (FlightClips).
LEAVE, ARRIVE = "take_off", "land"
# The compiled parts that are FlightDriver.Plan's arguments, in its order.
PARTS = ("routine", "times", "soar", "fly", "walk", "threats", "pastime", "stoop", "squabble", "young")


def compile_plan(root, mob):
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    moves = plan["profile"]["moves"]
    quote = json.dumps
    deferred = []
    key = "behaviours"

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}.{field}: {message}")

    def only(table, allowed, prefix=""):
        for field in sorted(table.keys() - set(allowed)):
            require(False, prefix + field, "not supported by the flight routine")

    def positive(value, field):
        require(isinstance(value, (int, float)) and 0 < value < math.inf, field, "expected a positive number")
        return value

    def duration(b, field, defaults):
        seconds = b.get(field, defaults[field])
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, field, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    def action(name, b, slot, field, defaults):
        only(b[slot], ["action"], slot + ".")
        clip = b[slot]["action"]
        require("loop" in clips[clip], slot + ".action", f"{clip} needs a hold loop")
        return f"new Action({quote(name)}, {quote(clip)}, {duration(b, field, defaults)})"

    def speed(zone, gait, field):
        value = moves.get(zone, {}).get(gait, 0)
        require(math.isfinite(value) and value > 0, field, f"{gait} needs a positive profile.moves.{zone} speed")
        return f"{value}F"

    def gate(phases):
        return f"Gate.of(List.of({', '.join(map(quote, phases))}))" if phases else "Gate.ANY.not()"

    def tests_of(starts, field):
        """The single-test conditions of an all or any (or one test), each test once."""
        tests = next(iter(starts.values())) if set(starts) in ({"all"}, {"any"}) else [starts]
        merged = {}
        for test in tests:
            require(isinstance(test, dict) and len(test) == 1 and not set(test) & set(merged), field,
                    "expected one test per entry")
            merged.update(test)
        return merged

    def one(template):
        names = [n for n, b in behaviours.items() if b.get("template") == template]
        if len(names) != 1:
            field = names[-1] if names else template
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{field}: expected one {template}, not {len(names)}")
        return names[0], behaviours[names[0]]

    if not any(b.get("template") == "soar" for b in behaviours.values()):
        raise ValueError(f"mobs/{mob}/behaviour.toml: no soar, not a flight plan")

    name, b = one("soar")
    soar_name = name
    key = f"behaviours.{name}"
    only(b, ["template", "starts", "move", "height", "time"])
    only(b["move"], ["gait"], "move.")
    starts = b.get("starts", {})
    tests = tests_of(starts, "starts")
    require(set(starts) <= {"all", "hunger_above"} and "hunger_above" in tests and set(tests) <= {"hunger_above", "time_is"},
            "starts", "expected hunger_above, with a time_is it also needs (all)")
    defaults = vocab.templates["soar"]["numbers"]
    soar_gait = b["move"]["gait"]
    soar = (f"new Soar({quote(name)}, {positive(b.get('height', defaults['height']), 'height')}, "
            f"{duration(b, 'time', defaults)}, {tests['hunger_above']})")
    soar_phase = tests.get("time_is")
    soar_time = gate([soar_phase]) if soar_phase else "Gate.ANY"
    soar_speed = f"new Gait({quote(soar_gait)}, {speed('fly', soar_gait, 'move.gait')})"

    name, b = one("fly_to")
    key = f"behaviours.{name}"
    fly_to = name
    only(b, ["template", "starts", "leave", "move", "arrive", "to"])
    only(b["move"], ["gait"], "move.")
    require("to" in b, "to", "expected the place it flies to; a flight a distance away is not supported")
    for slot, clip in (("leave", LEAVE), ("arrive", ARRIVE)):
        only(b.get(slot, {}), ["action"], slot + ".")
        require(b.get(slot, {}).get("action", clip) == clip, slot + ".action", f"the driver plays {clip}")
    home = b["to"]
    zone = vocab.places[home]["zone"]
    require(zone in bc.zones_of(plan["profile"], vocab), "to", f"{home} is in {zone}, not one of its zones")
    starts = b.get("starts", {})
    tests = tests_of(starts, "starts")
    require(set(starts) <= {"any", "tired_above"} and "tired_above" in tests
            and set(tests) <= {"tired_above", "time_is", "now_and_then"} and len(tests) <= 2,
            "starts", "expected tired_above, or any of it and a time_is or now_and_then")
    # now_and_then has no time of day: the driver draws its minutes itself (FlyTo's last argument).
    minutes = f", {positive(tests['now_and_then'], 'starts.now_and_then')}" if "now_and_then" in tests else ""
    fly_to_time = gate([tests["time_is"]] if "time_is" in tests else [])
    fly_gait = b["move"]["gait"]
    fly_to_value = f"new FlyTo({quote(name)}, {quote(home)}, {tests['tired_above']}{minutes})"
    fly_speed = f"new Gait({quote(fly_gait)}, {speed('fly', fly_gait, 'move.gait')})"

    # A watch from a high perch is optional: its turns alternate with the soar's, so it shares its time of day.
    watch, watched = "", set()
    if any(b.get("template") == "watch" for b in behaviours.values()):
        name, b = one("watch")
        key = f"behaviours.{name}"
        only(b, ["template", "starts", "within", "hold"])
        require(b.get("starts", {}) == ({"time_is": soar_phase} if soar_phase else {}), "starts",
                f"expected the time_is of {soar_name}")
        defaults = vocab.templates["watch"]["numbers"]
        within = positive(b.get("within", defaults["within"]), "within")
        watch = f", new Watch({quote(name)}, {round(within)}, {duration(b, 'hold', defaults)})"
        watched = {name}

    rests = [n for n, b in behaviours.items() if b.get("template") == "rest"]
    key = "behaviours"
    require(len(rests) == 1, rests[-1] if rests else "rest", f"expected one rest, not {len(rests)}")
    name, b = rests[0], behaviours[rests[0]]
    key = f"behaviours.{name}"
    only(b, ["template", "starts", "lie", "hold", "wake", "wake_above", "at"])
    require(b.get("at") == home, "at", f"expected {home}, where its {fly_to} flies")
    starts = b.get("starts", {})
    tests = tests_of(starts, "starts")
    require(set(starts) <= {"any", "tired_above"} and "tired_above" in tests
            and tests.get("time_is", "night") == "night" and set(tests) <= {"tired_above", "time_is"},
            "starts", "expected tired_above, or any of it and night")
    or_night = "time_is" in tests
    recovery, no_recovery = compile_recovery(behaviours)
    if no_recovery:
        deferred.append(f"recovery after a hit ({no_recovery})")
    hurry = str(b.get("wake", "release") == "hurry").lower()
    rest = (f"new Rest({action(name, b, 'lie', 'hold', vocab.templates['rest']['numbers'])}, "
            f"{tests['tired_above']}, {str(or_night).lower()}, {hurry}, {recovery})")
    rest_time = gate(["night"] if or_night else [])

    feeds = [n for n, b in behaviours.items() if b.get("template") == "feed" and b.get("source") == "carrion"]
    key = "behaviours"
    require(len(feeds) == 1, "feed.source", f"expected one carrion feed, not {len(feeds)}")
    name, b = feeds[0], behaviours[feeds[0]]
    key = f"behaviours.{name}"
    only(b, ["template", "starts", "source", "feed", "move", "hold", "sends"])
    only(b.get("move", {}), ["gait"], "move.")
    walk_gait = b.get("move", {}).get("gait", "walk")
    walk = speed("ground", walk_gait, "move.gait")
    # What it eats from shows itself to those that eat carrion as every animal's kill does (FoodSignal).
    if b.get("sends", "food") != "food":
        deferred.append(f"{name}.sends (a flier sends no {b['sends']} signal at its food)")
    starts = b.get("starts", {})
    tests = tests_of(starts, "starts")
    signal = tests.pop("any", None)
    if signal is not None:
        # The one optional any: a carcass within reach, or a signal that waits.
        alternatives = {k: v for t in signal for k, v in t.items()}
        require(len(alternatives) == len(signal) == 2 and set(alternatives) == {"carcass_within", "signal"},
                "starts", "expected carcass_within, or any of it and a signal")
        if (heard := alternatives.pop("signal")) != "food":
            deferred.append(f"{name}.starts.signal (a flier hears no {heard} signal; carcass_within starts it)")
        tests.update(alternatives)
    require(set(starts) <= {"all"} and set(tests) == {"hunger_above", "carcass_within"},
            "starts", "expected hunger_above and carcass_within")
    entry = next((d for d in plan.get("diet", []) if d.get("source") == "carrion"), {})
    zones = entry.get("where") or vocab.sources["carrion"]["where"]
    feed = (f"new Feed({action(name, b, 'feed', 'hold', vocab.templates['feed']['numbers'])}, {tests['hunger_above']}, "
            f"{positive(tests['carcass_within'], 'starts.carcass_within')}, "
            f"Set.of({', '.join(map(quote, sorted(zones)))}), {comes(plan, vocab)})")

    # A pastime on its perch is optional: one that cannot run is named.
    pastime, played = "null", set()
    pastimes = [n for n, b in behaviours.items() if b.get("template") == "pastime"]
    if len(pastimes) == 1:
        name, b = pastimes[0], behaviours[pastimes[0]]
        key = f"behaviours.{name}"
        only(b, ["template", "starts", "act", "hold"])
        starts = b.get("starts", {})
        tests = starts.get("all", [starts])
        times = [t for t in tests if t != {"idle": True}]
        if len(times) == 1 and set(times[0]) == {"any"}:
            times = times[0]["any"]
        require({"idle": True} in tests and all(set(t) == {"time_is"} for t in times), "starts",
                "expected idle, or all of it and time_is")
        phases = [t["time_is"] for t in times]
        pastime = (f"new PerchPastime.Plan({action(name, b, 'act', 'hold', vocab.templates['pastime']['numbers'])}, "
                   f"{gate(phases) if phases else 'Gate.ANY'})")
        played = {name}

    stoop, hunted = "null", set()
    try:
        if hunt := compile_stoop(root, mob):
            stoop, hunted, unplayed = hunt
            deferred += unplayed
    except ValueError as error:
        deferred.append(f"its hunt from the air ({error})")
    threats, answered, waiting = compile_threats(root, plan, behaviours, bool(hunted))
    deferred += waiting
    squabble, fought = "null", set()
    for n, b in behaviours.items():
        if b.get("template") == "interact":
            value = compile_squabble(plan, n, b)
            if value and squabble == "null":
                squabble, fought = value, {n}
                deferred += state_waits(n, b)
                for i, inter in enumerate(plan["interaction"]):
                    if inter["name"] == b["interaction"]:
                        deferred += state_waits(f"interaction[{i}]", inter)
            else:
                deferred.append(f"{n} (a flier only has a squabble at a carcass)")
    young, no_young = compile_flying_young(plan, vocab, soar_gait, moves["fly"][soar_gait])
    deferred += no_young
    used = {soar_name, fly_to, rests[0], feeds[0]} | answered | played | watched | hunted | fought
    deferred += [n for n in behaviours if n not in used and not any(d.startswith(f"{n} (") for d in deferred)]
    return {
        "routine": f"new FlightRoutine({soar}, {feed}, {fly_to_value}, {rest}{watch})",
        "times": f"new Times({soar_time}, {rest_time}, {fly_to_time})",
        "soar": soar_speed,
        "fly": fly_speed,
        "walk": walk,
        "home": home,
        "threats": threats,
        "pastime": pastime,
        "stoop": stoop,
        "squabble": squabble,
        "young": young,
    }, deferred


def comes(plan, vocab):
    """The Java FoodSignal.Comes of an eater of carrion: another's kill draws it by the signal's rule and its own."""
    food = vocab.signals["food"]
    channels = food["channel"] if isinstance(food["channel"], list) else [food["channel"]]

    def reactions(table):
        return f"Map.of({', '.join(f'SignalDelivery.Relation.{k.upper()}, {json.dumps(v)}' for k, v in sorted(table.items()))})"

    return (f"new FoodSignal.Comes(new GroundCalls.Sends(\"food\", "
            f"Set.of({', '.join(f'SignalDelivery.Channel.{c.upper()}' for c in channels)}), {food['range']}, "
            f"{reactions(food['reactions'])}), {reactions(plan.get('reactions', {}).get('food', {}))})")


# Where each name the expressions use comes from, imported only when used.
IMPORTS = {
    "FlightDriver": "brutalvanilla.kit.FlightDriver",
    "FlightThreats": "brutalvanilla.kit.FlightThreats",
    "Gait": "brutalvanilla.kit.FlightDriver.Gait",
    "Times": "brutalvanilla.kit.FlightDriver.Times",
    "FlightRoutine": "brutalvanilla.kit.FlightRoutine",
    "Feed": "brutalvanilla.kit.FlightRoutine.Feed",
    "FlyTo": "brutalvanilla.kit.FlightRoutine.FlyTo",
    "Rest": "brutalvanilla.kit.FlightRoutine.Rest",
    "Soar": "brutalvanilla.kit.FlightRoutine.Soar",
    "Watch": "brutalvanilla.kit.FlightRoutine.Watch",
    "FoodSignal": "brutalvanilla.kit.FoodSignal",
    "GroundCalls": "brutalvanilla.kit.GroundCalls",
    "SignalDelivery": "brutalvanilla.kit.SignalDelivery",
    "Action": "brutalvanilla.kit.GroundPlan.Action",
    "Duration": "brutalvanilla.kit.GroundPlan.Duration",
    "Gate": "brutalvanilla.kit.GroundTime.Gate",
    "GroundPlan": "brutalvanilla.kit.GroundPlan",
    "PerchPastime": "brutalvanilla.kit.PerchPastime",
    **{n: f"brutalvanilla.kit.HuntRoutine.{n}" for n in ("Chase", "Diet", "How", "Hunt", "Selector")},
    "HuntRoutine": "brutalvanilla.kit.HuntRoutine",
    "StoopDriver": "brutalvanilla.kit.StoopDriver",
    "Squabble": "brutalvanilla.kit.Squabble",
    "List": "java.util.List",
    "Map": "java.util.Map",
    "Set": "java.util.Set",
}


def write_plan(out, mob, parts, package="brutalvanilla.lab.gen"):
    """Writes the class whose PLAN the lab passes to new FlightDriver(plan, mob, home, carrion, prey, seed).
    The plan's home is its fly_to's place, so parts' home has to be that place."""
    to = re.search(r'new FlyTo\("[^"]*", "([^"]*)"', parts["routine"]).group(1)
    if parts["home"] != to:
        raise ValueError(f"mobs/{mob}/behaviour.toml: home {parts['home']}, but fly_to goes to {to}")
    args = ",\n\t\t\t".join(parts[k] for k in PARTS)
    used = sorted({"FlightDriver"} | {n for n in re.findall(r"\b[A-Z]\w*\b", re.sub(r'"[^"]*"', "", args))
                                      if n in IMPORTS}, key=IMPORTS.get)
    imports = "".join(f"import {IMPORTS[n]};\n" for n in used)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(f"""// Generated by tools/flight_plan.py from mobs/{mob}/behaviour.toml.
package {package};

{imports}
public final class {out.stem} {{
\tpublic static final FlightDriver.Plan PLAN = new FlightDriver.Plan(
\t\t\t{args});
}}
""", encoding="utf-8")


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        parts, deferred = compile_plan(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    for name, value in parts.items():
        print(f"{name}: {value}")
    print(f"Deferred: {', '.join(deferred)}.")


if __name__ == "__main__":
    main()
