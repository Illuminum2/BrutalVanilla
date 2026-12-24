"""Compile the checked plan of an animal that lives on the wing into the inputs of the kit's FlitDriver (#449).

    python3 tools/flit_plan.py common_pipistrelle

Such a plan wanders in a profile.moves.fly gait and does not soar (flight_plan.py has the soaring birds). Shows the
Java expressions for new FlitDriver.Plan(routine, rest, fly, threats, ground, young) and what is still deferred. `home` names the place whose
mark it hangs at.
"""
import json
import math
import sys

import behaviour_check as bc
from air_threats_plan import compile_threats
from ground_plan import rest_tests
from recovery_plan import compile_recovery
from young_plan import compile_flying_young

# The driver plays this by name when it leaves the ground (FlitDriver.TAKE_OFF).
LEAVE = "take_off"


def compile_flit(root, mob):
    """The Java expressions by name and what the plan has that FlitDriver does not play."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    flies = plan["profile"].get("moves", {}).get("fly", {})
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{key}: {message}")

    def only(name, table, allowed):
        for field in sorted(table.keys() - set(allowed)):
            require(False, f"{name}.{field}", "not supported by the flit routine")

    def tests_of(name, b):
        """The tests of an all, each once; empty for any other starts."""
        starts = b.get("starts", {})
        tests = starts["all"] if set(starts) == {"all"} else []
        merged = {k: v for test in tests for k, v in test.items()}
        return merged if len(merged) == sum(map(len, tests)) else {}

    def pair(value):
        return value if isinstance(value, list) else [value, value]

    def duration(key, seconds):
        low, high = pair(seconds)
        require(0.05 <= low <= high <= 86400, key, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    def positive(key, value):
        require(isinstance(value, (int, float)) and 0 < value < math.inf, key, "expected a positive number")
        return value

    require(not any(b.get("template") == "soar" for b in behaviours.values()), "soar",
            "a soaring bird compiles with flight_plan.py")

    flits = [n for n, b in behaviours.items() if b.get("template") == "wander" and flies.get(b["move"]["gait"], 0) > 0]
    require(len(flits) == 1, "wander.move.gait", f"expected one wander on a profile.moves.fly gait, found {len(flits)}")
    flit_name, flit = flits[0], behaviours[flits[0]]
    only(flit_name, flit, ["template", "starts", "move", "range"])
    require(tests_of(flit_name, flit) == {"idle": True, "in_zone": "air"}, f"{flit_name}.starts",
            "expected idle in_zone air")
    gait = flit["move"]["gait"]
    radius = positive(f"{flit_name}.range", flit.get("range", vocab.templates["wander"]["numbers"]["range"]))

    # Feeding on the wing has no clip, so no feed template: steps in the flying gait, state feeding (owner, #375).
    hawks = [n for n, b in behaviours.items() if "steps" in b and b.get("state") == "feeding"]
    require(len(hawks) == 1, "steps", f"expected one steps behaviour with state feeding, found {len(hawks)}")
    hawk_name, hawk = hawks[0], behaviours[hawks[0]]
    only(hawk_name, hawk, ["steps", "state", "starts"])
    step = hawk["steps"][0]
    require(len(hawk["steps"]) == 1 and set(step) == {"gait", "until"} and step["gait"] == gait
            and set(step["until"]) == {"time"}, f"{hawk_name}.steps", f"expected one step in {gait} until a time")
    tests = tests_of(hawk_name, hawk)
    require(set(tests) == {"hunger_above", "in_zone"} and tests["in_zone"] == "air", f"{hawk_name}.starts",
            "expected hunger_above in_zone air")
    hungry = tests["hunger_above"]

    rests = [n for n, b in behaviours.items() if b.get("template") == "rest"]
    require(len(rests) == 1, "rest", f"expected one rest, found {len(rests)}")
    rest_name, rest = rests[0], behaviours[rests[0]]
    only(rest_name, rest, ["template", "starts", "lie", "hold", "wake", "wake_above", "at"])
    require("at" in rest, f"{rest_name}.at", "expected the place it hangs at")
    home = rest["at"]
    zone = vocab.places[home]["zone"]
    require(zone in bc.zones_of(plan["profile"], vocab), f"{rest_name}.at", f"{home} is in {zone}, not one of its zones")
    starts = rest.get("starts", {})
    tests = rest_tests(starts) or {}
    require(tests and "all" not in starts and "tired_in_time" not in tests, f"{rest_name}.starts",
            "expected tired_above, or any of it and day or night")
    window = f"Gate.is(Phase.{tests['time_is'].upper()})" if "time_is" in tests else "Gate.ANY.not()"
    clip = rest["lie"]["action"]
    require("loop" in clips[clip], f"{rest_name}.lie.action", f"{clip} needs a hold loop")
    hold = duration(f"{rest_name}.hold", rest.get("hold", vocab.templates["rest"]["numbers"]["hold"]))

    ups = [n for n, b in behaviours.items() if b.get("template") == "fly_to" and tests_of(n, b).get("in_zone") == "ground"]
    require(len(ups) == 1, "fly_to", f"expected one fly_to that starts in_zone ground, found {len(ups)}")
    up_name, up = ups[0], behaviours[ups[0]]
    only(up_name, up, ["template", "starts", "leave", "move", "distance"])
    tests = tests_of(up_name, up)
    require(set(tests) == {"in_zone", "now_and_then"}, f"{up_name}.starts", "expected now_and_then in_zone ground")
    require(up["move"] == {"gait": gait}, f"{up_name}.move", f"expected its {gait} gait")
    require(up.get("leave", {}).get("action", LEAVE) == LEAVE, f"{up_name}.leave.action", f"the driver plays {LEAVE}")
    low, high = (positive(f"{up_name}.distance", d)
                 for d in pair(up.get("distance", vocab.templates["fly_to"]["numbers"]["distance"])))

    # What it does on the ground is optional: one that cannot run stays deferred by its name.
    played, crawl, come_down = set(), "null", "null"
    walks = plan["profile"]["moves"].get("ground", {})
    for name, b in behaviours.items():
        gait_on = b.get("move", {}).get("gait")
        if (b.get("template") == "wander" and walks.get(gait_on, 0) > 0
                and tests_of(name, b) == {"idle": True, "in_zone": "ground"}):
            only(name, b, ["template", "starts", "move", "range"])
            reach = positive(f"{name}.range", b.get("range", vocab.templates["wander"]["numbers"]["range"]))
            crawl = f"new FlitGround.Crawl({quote(name)}, {reach}, {walks[gait_on]}F)"
            played.add(name)
        found = tests_of(name, b)
        if b.get("template") == "fly_to" and set(found) == {"tired_above", "place_beyond"}:
            only(name, b, ["template", "starts", "move", "arrive", "distance"])
            far = found["place_beyond"]
            require(far.get("place") == home, f"{name}.starts.place_beyond", f"expected its {home}")
            require(b.get("move") == {"gait": gait}, f"{name}.move", f"expected its {gait} gait")
            require(b.get("arrive", {}).get("action") == "land", f"{name}.arrive.action", "the driver plays land")
            least, most = (positive(f"{name}.distance", d)
                           for d in pair(b.get("distance", vocab.templates["fly_to"]["numbers"]["distance"])))
            come_down = (f"new FlitGround.ComeDown({quote(name)}, {found['tired_above']}, "
                         f"{positive(name + '.starts.place_beyond.blocks', far.get('blocks'))}, {least}, {most})")
            played.add(name)
    on_ground = f"new FlitGround({crawl}, {come_down})" if played else "null"

    threats, answered, waiting = compile_threats(root, plan, behaviours)
    used = {flit_name, hawk_name, rest_name, up_name} | answered | played
    deferred = [n for n in behaviours if n not in used] + waiting
    young, no_young = compile_flying_young(plan, vocab, gait, flies[gait])
    deferred += no_young
    recovery, no_recovery = compile_recovery(behaviours)
    if no_recovery:
        deferred.append(f"recovery after a hit ({no_recovery})")
    hurry = str(rest.get("wake", "release") == "hurry").lower()
    return {
        "routine": (f"new FlitRoutine(new Flit({quote(flit_name)}, {radius}), "
                    f"new Hawk({quote(hawk_name)}, {hungry}, "
                    f"{duration(hawk_name + '.steps.until.time', step['until']['time'])}), "
                    f"new Rest(new Action({quote(rest_name)}, {quote(clip)}, {hold}), "
                    f"{(rest_tests(starts))['tired_above']}, {quote(home)}, {hurry}, {recovery}), "
                    f"new Airborne({quote(up_name)}, {positive(up_name + '.starts.now_and_then', tests['now_and_then'])}, "
                    f"{low}, {high}))"),
        "rest": window,
        "fly": f"new Gait({quote(gait)}, {flies[gait]}F)",
        "home": home,
        "threats": threats,
        "ground": on_ground,
        "young": young,
    }, deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        parts, deferred = compile_flit(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    for name, value in parts.items():
        print(f"{name}: {value}")
    print(f"Deferred: {', '.join(deferred) or 'nothing'}.")


if __name__ == "__main__":
    main()
