"""Compile the swimmer inputs of a checked plan for SwimRoutine (#472, input agreement on #448).

    python3 tools/swim_plan.py green_sea_turtle

A plan is a swimmer when its wander's gait is a profile.moves.swim gait. Shows the fields the shared generator
writes beside or instead of PLAN, and what is still deferred:

    public static final SwimRoutine SWIM = <SWIM>;
    public static final GroundTime.Gate SWIM_WINDOW = <SWIM_WINDOW>;
    public static final float SWIM_SPEED = <SWIM_SPEED>;
    public static final SwimThreats.Plan SWIM_THREATS = <SWIM_THREATS>;

A swimmer that hunts from the water has a fifth field with that hunt, from tools/water_hunt_plan.py; one whose only food
is what it kills (the crocodile) has no feed, and SWIM's feed is null:

    public static final WaterHuntDriver.Plan WATER_HUNT = <WATER_HUNT>;
"""
import json
import math
import sys

import behaviour_check as bc
import ground_season
import pastime_plan
import threat_start
from call_plan import compile_swim_call
from ground_plan import YOUNG_BEYOND, YOUNG_KEEP, hurry_waits, rest_tests, young_java
from hunt_plan import hunts_in
from recovery_plan import compile_recovery
from rut_plan import state_waits
from water_hunt_plan import compile_water_hunt

THREAT = ("alert", "warn", "defend", "flee")
FLEE_KEYS = {"template", "starts", "move", "then", "into", "distance", "time", "sends"}
RULES = {None: "TIRED_ONLY", "all": "TIRED_AND_WINDOW", "any": "TIRED_OR_WINDOW"}


def compile_threats(plan, vocab, clips, behaviours, stay_in, speed, wake_above):
    """The Java SwimThreats.Plan of the plan's threat responses, or "null"; what of them runs, and what is deferred.

    They run together or not at all, as on the ground: a plan with a response SwimThreats cannot run keeps them all.
    """
    names = {kind: [n for n, b in behaviours.items() if b.get("template") == kind] for kind in THREAT}
    # Without an alert it only flees (the pike).
    waits = [f"one {kind}, not {len(names[kind])}" for kind in THREAT
             if len(names[kind]) not in ((1,) if kind == "flee" else (0, 1))]
    if waits:
        return "null", set(), [f"threat responses (wait for {', '.join(waits)})"] if any(names.values()) else []
    alert_name, warn_name, defend_name, flee_name = (names[kind][0] if names[kind] else None for kind in THREAT)
    alert, warn, defend, flee = (behaviours.get(n, {}) for n in (alert_name, warn_name, defend_name, flee_name))
    deferred = []

    def tests_of(name, key):
        """The tests of an alert's any, or the one test; a test it cannot run is named in waits."""
        table = behaviours.get(name, {}).get(key, {})
        tests = table["any"] if set(table) == {"any"} else [table]
        found = {}
        for test in tests:
            if test == {"signal": "noise"}:
                continue    # hears_noise, beside its other starts (any)
            if name and (len(test) != 1 or set(test) & set(found)):
                waits.append(f"{name}.{key}")
            else:
                found.update(test)
        return found

    hears_noise = {"signal": "noise"} in alert.get("starts", {}).get("any", [])
    sees, ends = tests_of(alert_name, "starts"), tests_of(alert_name, "ends")
    # The alert's other end, a threat closing in, hands over to the flee, which starts by its own distance.
    for name, key, found, allowed, needed in (
            (alert_name, "starts", sees, {"threat_within", "signal"}, alert_name and "threat_within"),
            (alert_name, "ends", ends, {"threat_gone", "threat_within", "time"}, alert_name and "threat_gone")):
        waits += [f"{name}.{key}.{test}" for test in sorted(set(found) - allowed)]
        if needed and needed not in found:
            waits.append(f"{name}.{key}.{needed}")

    def starts_of(name):
        """A warn's, defend's or flee's starts for a ThreatStart, and the group_state beside them."""
        own, group, unknown, unheard = threat_start.split(behaviours.get(name, {}).get("starts", {}))
        # It does not look how far its group or a place is, nor for what ran before, nor hears its group's distress.
        unknown |= {k for tests in own for k, _, _ in tests} & {"group_beyond", "after", "signal", "place_within"}
        waits.extend(f"{name}.starts.{test}" for test in sorted(unknown))
        if wrong := threat_start.check(own):
            waits.append(f"{name}.starts.{wrong}")
        deferred.extend(f"{name}.starts.{signal} (nothing sends it yet)" for signal in unheard)
        if name and not (own or group):
            waits.append(f"{name}.starts")
        return own, group

    runs, group_state = starts_of(flee_name)
    warns, warn_group = starts_of(warn_name)
    stays, defend_group = starts_of(defend_name)
    moves, templates = plan["profile"]["moves"], vocab.templates
    walks = "ground" in moves
    within = threat_start.largest(runs, "threat_within", sees.get("threat_within", 0))
    for name, b, allowed in ((alert_name, alert, {"template", "starts", "ends", "watch", "sends", "hold"}),
                             (warn_name, warn, {"template", "starts", "display", "hold"}),
                             (defend_name, defend, {"template", "starts", "move", "strike", "ends", "give_up_beyond"}),
                             (flee_name, flee, FLEE_KEYS)):
        waits += [f"{name}.{key}" for key in sorted(b.keys() - allowed)]
    gait, then = flee.get("move", {}).get("gait"), flee.get("then", {}).get("gait")
    # One that never walks moves off in the water at once.
    run = moves["ground"].get(gait, 0) if walks else 0
    then = then or (None if walks else gait)
    # Without a gait for the water it goes on in its wander's.
    swim = moves["swim"].get(then, 0) if then else speed
    numbers = templates["flee"]["numbers"]
    distance, time = flee.get("distance", numbers["distance"]), flee.get("time", numbers["time"])
    low, high = time if isinstance(time, list) else (time, time)
    sends = {flee_name: flee.get("sends", "")}
    if alert_name:
        sends[alert_name] = alert.get("sends", templates["alert"]["sends"])
    charge = defend.get("move", {}).get("gait")
    lunge = (speed if walks else moves["swim"].get(charge, 0)) if defend_name else 0
    beyond = defend.get("ends", {"beyond": defend.get("give_up_beyond", templates["defend"]["numbers"]["give_up_beyond"])})
    for ok, key in ((sees.get("signal", "alarm") == "alarm", f"{alert_name}.starts.signal"),
                    (flee.get("into") in stay_in, f"{flee_name}.into"), (run > 0 or not walks, f"{flee_name}.move.gait"),
                    (swim > 0, f"{flee_name}.then.gait"),
                    # Else a flight would end where it starts.
                    (distance > within, f"{flee_name}.distance"),
                    (not warn_group, f"{warn_name}.starts.group_state"),
                    (not defend_group, f"{defend_name}.starts.group_state"),
                    (not warn_name or "loop" in clips.get(warn["display"].get("action"), {}), f"{warn_name}.display"),
                    (not defend_name or set(defend["strike"]) == {"action"}, f"{defend_name}.strike"),
                    (not defend_name or (moves["ground"].get(charge, 0) if walks else lunge) > 0, f"{defend_name}.move.gait"),
                    (not defend_name or set(beyond) == {"beyond"}, f"{defend_name}.ends"),
                    *((sent in ("alarm", ""), f"{name}.sends") for name, sent in sends.items())):
        if not ok:
            waits.append(key)
    if waits:
        return "null", set(), [f"threat responses (wait for {', '.join(waits)})"]
    if "hold" in alert:
        deferred.append(f"{alert_name}.hold (ends.threat_gone decides)")
    clip = alert.get("watch", {}).get("action")
    for name, slot, played in ((alert_name, "watch", clip), (warn_name, "display", warn_name)):
        if played and walks:
            deferred.append(f"{name}.{slot} in the water (plays on land only)")

    def java_bool(value):
        return str(value).lower()

    quote, mass = json.dumps, plan["profile"]["mass"]
    sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
    custom = "" if threat_start.is_plain("flee", runs) else f", {threat_start.java(runs, mass)}"
    group = f", {quote(group_state)}, {sight}" if group_state else ", null, 0" if custom else ""
    own, waiting = threat_start.reactions(plan, hears_noise, False)
    deferred += waiting
    watched = "null" if not alert_name else (
        f"new GroundPlan.Alert({quote(alert_name)}, {quote(clip) if clip else 'null'}, "
        f"{sees['threat_within']}, {java_bool('signal' in sees)}, {java_bool(sends[alert_name] == 'alarm')}, "
        f"{round(ends['threat_gone'] * 20)}{own})")
    bored = ""
    if "time" in ends:
        least, most = ends["time"] if isinstance(ends["time"], list) else (ends["time"], ends["time"])
        bored = f", new Duration({round(least * 20)}, {round(most * 20)})"
    stand = ""
    if warn_name or defend_name:
        hold = warn.get("hold", templates["warn"]["numbers"]["hold"])
        least, most = hold if isinstance(hold, list) else (hold, hold)
        shows = "null" if not warn_name else (
            f"new GroundPlan.Warn(new Action({quote(warn_name)}, {quote(warn['display']['action'])}, "
            f"new Duration({round(least * 20)}, {round(most * 20)})), "
            f"{threat_start.largest(warns, 'threat_within', sees.get('threat_within', 0))}, {threat_start.java(warns, mass)})")
        strikes = "null" if not defend_name else (
            f"new GroundPlan.Defend({quote(defend_name)}, {quote(defend['strike']['action'])}, "
            f"{moves['ground'][charge] if walks else 0}F, {round(threat_start.largest(stays, 'hurt') * 20)}, "
            f"{beyond['beyond']}, 0, {threat_start.java(stays, mass)})")
        stand = f"{bored or ', null'}, {shows}, {strikes}, {lunge}F"
    return (f"new SwimThreats.Plan({watched}, new SwimThreats.Flee({quote(flee_name)}, {run}F, {swim}F, "
            f"{within}, {round(threat_start.largest(runs, 'hurt') * 20)}, {distance}, "
            f"new Duration({round(low * 20)}, {round(high * 20)}), {java_bool(sends[flee_name] == 'alarm')}{group}{custom}), "
            f"{wake_above}{stand or bored})",
            {alert_name, warn_name, defend_name, flee_name} - {None}, deferred)


def compile_follow(plan, vocab, behaviours, speed, ashore):
    """The name and the Java GroundPlan.Follow of the plan's follow_group, or None and "null"; and why one waits."""
    names = [n for n, b in behaviours.items() if b.get("template") == "follow_group"]
    if len(names) != 1 or plan["profile"].get("social", {}).get("form") == "alone":
        return None, "null", []
    name, follow = names[0], behaviours[names[0]]
    beyond = follow.get("starts", {}).get("group_beyond", 0)
    keep = follow.get("keep_within", vocab.templates["follow_group"]["numbers"]["keep_within"])
    sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
    if set(follow.get("starts", {})) != {"group_beyond"} or not 0 < keep <= beyond < sight:
        return name, "null", [f"{name} (expected keep_within <= starts.group_beyond < its sight, {sight})"]
    # In the water it follows at twice its cruise, at most its wander's gait. One that goes ashore also walks after its group on land; without
    # that a gait for land waits with following there.
    walks = not ashore and follow["move"]["gait"] not in plan["profile"]["moves"]["swim"]
    gait = json.dumps(follow["move"]["gait"])
    return (name, f"new GroundPlan.Follow({json.dumps(name)}, {gait}, {speed}F, null, {beyond}, {keep}, {sight})",
            ([f"{name} on land (it follows in the water only)"] if walks else []) + hurry_waits(name, follow))


def compile_young(plan, vocab, gait, speed):
    """The Java GroundPlan.Young of the plan's young, as ground_plan.py's, following at the wander's gait; and what waits."""
    young = plan["profile"]["young"]
    care = young.get("care", "follow")
    sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
    follow = (f'new GroundPlan.Follow("follow_parent", {json.dumps(gait)}, {speed}F, null, {YOUNG_BEYOND}, {YOUNG_KEEP}, '
              f'{sight})' if care == "follow" else "null")
    java, waits = young_java(young, (young["mass"] / plan["profile"]["mass"]) ** (1 / 3), follow, "GroundPlan.Young")
    return java, waits + (["young.care (carried: riding on its parent waits)"] if care == "carried" else [])


def compile_urged(plan, name, b, action, at, zone, require):
    """The Java `.with(Urged)` of a pastime on land that a seasonal urge drives (the green sea turtle's nest): before its
    rest and food, so it needs no rest ashore."""
    require(at and zone == "ground", "at", "an urge takes it to a place on the ground only")
    walk = plan["profile"].get("moves", {}).get("ground", {}).get("walk", 0)
    require(walk > 0, "at", "going there needs a profile.moves.ground.walk")
    try:
        season, starts = ground_season.split(b["starts"], plan.get("seasons", {}))
    except ValueError as error:
        require(False, "starts", str(error).removeprefix("starts: "))
    require(season, "starts", "an urge needs its season")
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    urges = [t for t in tests if set(t) == {"urge_above"}]
    require(len(urges) == 1, "starts.urge_above", "expected one, alone or in all")
    rest = [t for t in tests if t not in urges]
    # Its own tests only: the driver starts it by its urge, not by what ran before or a rate of its own.
    when, minutes = pastime_plan.condition({"all": rest} if rest else {"idle": True}, set(), require, swims=True,
                                           profile=plan["profile"])
    require(not minutes, "starts.now_and_then", "an urge has its own pace")
    require("GroundPastimes.Near(" not in when, "starts.place_within", "a swimmer does not look for it")
    return (f".with(new SwimRoutine.Urged(new Pastime({action}, 0, {when}, new GroundRestPlace({json.dumps(at)}, "
            f"{json.dumps(zone)})), {ground_season.java(season)}, {urges[0]['urge_above']}, {walk}F))")


def compile_swim(root, mob):
    """The SWIM, SWIM_WINDOW, SWIM_SPEED and SWIM_THREATS Java expressions, with WATER_HUNT for a swimmer whose only food is
    its kill, and what the plan has that SwimRoutine does not play."""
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
        # A feed's clip without one is a bite, which SwimDriver repeats (owner's decision on #385, 2026-12-22); a
        # pastime's plays once (the orca's breach).
        require("loop" in clips[clip] or slot in ("feed", "act"), f"{name}.{slot}.action", f"{clip} needs a hold loop")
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
    only(wander_name, wander, ["template", "starts", "move", "stay_in", "range", "pause"])
    # SwimDriver has no wander gate: a time or other condition would be dropped silently.
    require(wander.get("starts", {"idle": True}) == {"idle": True}, f"{wander_name}.starts", "expected idle")
    gait = wander["move"]["gait"]
    stay_in = set(wander.get("stay_in", []))
    require(stay_in, f"{wander_name}.stay_in", "expected the zones it swims in")
    radius = wander.get("range", vocab.templates["wander"]["numbers"]["range"])
    require(isinstance(radius, (int, float)) and 0 < radius < math.inf, f"{wander_name}.range", "expected blocks > 0")

    top = swim[gait]
    cruise = round(vocab.game_speed(plan["profile"]["cruise"]["swim"], "swim"), 2) if "cruise" in plan["profile"] else top
    # What keeps up with its group or its parent hurries, but is not on a chase.
    keeps_up = min(top, round(2 * cruise, 2))
    pause = wander.get("pause", vocab.templates["wander"]["numbers"]["pause"])
    least, most = pause if isinstance(pause, list) else (pause, pause)
    require(0 <= least <= most < math.inf, f"{wander_name}.pause", "expected seconds")

    # A wait_and_strike on a source (the pike's) is a feed whose hold is the wait, ended by the strike.
    strikes = [n for n, b in behaviours.items() if b.get("template") == "wait_and_strike" and "source" in b]
    strikes = [] if any(b.get("template") == "feed" for b in behaviours.values()) else strikes
    slot, way, strike = "feed", "move", ""
    has_feed = bool(strikes) or any(b.get("template") == "feed" for b in behaviours.values())
    # A swimmer whose only food is what it kills (the crocodile) needs its hunt; beside a feed, one that cannot run waits.
    hunt, hunt_waits = None, []
    try:
        hunt = compile_water_hunt(root, mob)
    except ValueError as error:
        if not has_feed:
            raise
        hunt_waits = [f"the hunt from the water ({str(error).split(': ', 1)[1]})"]
    if len(strikes) == 1:
        slot, way, feed_name, feed = "wait", "approach", strikes[0], behaviours[strikes[0]]
        only(feed_name, feed, ["template", "starts", "approach", "wait", "strike", "strike_within", "source", "hold"])
        require("strike" in feed, f"{feed_name}.strike", "expected a clip of its own for the strike")
        strike = f", {quote(feed['strike']['action'])}"
    elif has_feed or hunt is None:
        feed_name, feed = one("feed")
        only(feed_name, feed, ["template", "starts", "feed", "move", "source", "hold"])
    else:
        feed_name, feed = None, {}
    fishes, eaten, starts = [], "null", {}
    if feed_name:
        require(feed.get(way, {"gait": gait}) == {"gait": gait}, f"{feed_name}.{way}", "expected its wander's gait")
        tests = feed.get("starts", {})
        tests = tests["all"] if set(tests) == {"all"} else [tests]
        # Fishing only with no prey near: without a hunt it senses none, so there is never any.
        fishes = [t for t in tests if set(t) == {"not"} and set(t["not"]) == {"prey_within"}]
        tests = [t for t in tests if t not in fishes]
        starts = {k: v for test in tests for k, v in test.items()}
        require("hunger_above" in starts and set(starts) <= {"hunger_above", "in_zone"}
                and len(starts) == sum(map(len, tests)),
                f"{feed_name}.starts", "expected hunger_above, alone or with (all) in_zone")
        feed_gait = feed[slot].get("gait")
        require(feed_gait is None or feed_gait in clips[feed[slot]["action"]].get("with", []),
                f"{feed_name}.{slot}.gait", "not allowed while feeding")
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

    # On land it is idle too, and wanders there before it goes back (the otter's walk_bank).
    strolls = {n: b for n, b in behaviours.items() if b.get("template") == "wander" and n != wander_name}
    stroll, stroll_waits = "", []
    for name, b in strolls.items():
        try:
            only(name, b, ["template", "starts", "move", "home", "range"])
            require(not stroll, name, "expected one wander on land")
            tests, walk = b.get("starts", {}).get("all", []), b["move"]["gait"]
            require(len(tests) == 2 and {"idle": True} in tests and {"not": {"in_zone": "water"}} in tests, f"{name}.starts",
                    "expected all of idle and not in_zone water")
            pace = plan["profile"]["moves"].get("ground", {}).get(walk, 0)
            require(pace > 0, f"{name}.move.gait", f"{walk} has no speed in profile.moves.ground")
            blocks = b.get("range", vocab.templates["wander"]["numbers"]["range"])
            require(isinstance(blocks, (int, float)) and 0 < blocks < math.inf, f"{name}.range", "expected blocks > 0")
            home = b.get("home")
            at_home = f"new GroundRestPlace({quote(home)}, {quote(vocab.places[home]['zone'])})" if home else "GroundRestPlace.ANYWHERE"
            stroll = f".strolling(new GroundPlan.Wander({quote(name)}, {quote(walk)}, {pace}F, {blocks}, GroundTime.Gate.ANY, {at_home}))"
        except ValueError as error:
            stroll_waits.append(f"{name} ({str(error).split(f'behaviours.{name}.', 1)[-1]})")
    rest_name, rest = one("rest") if any(b.get("template") == "rest" for b in behaviours.values()) else (None, {})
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
    require(conditions and "tired_in_time" not in conditions or not rest_name, f"{rest_name}.starts",
            "expected tired_above, alone or with (all) or instead of (any) day or night")
    time = conditions.get("time_is") if rest_name else None
    rule = RULES[next(iter(rest_starts)) if time else None]
    window = f"GroundTime.Gate.is(GroundTime.Phase.{time.upper()})" if time else "GroundTime.Gate.ANY"

    threats, answered, waiting = compile_threats(plan, vocab, clips, behaviours, stay_in, top,
                                                 # Without one only a hit wakes it (fear 1).
                                                 rest.get("wake_above", 1.0))
    # How long its breath lasts is profile.dive's (lab_species.breath); a plan without a surface stays afloat, one with `surface = false` is a fish.
    gills = plan["behaviours"].get("surface") is False
    dives = [(n, b) for n, b in behaviours.items() if b.get("template") == "surface"
             and set(b.get("starts", {})) == {"air_below"}]
    air = f", {dives[0][1]['starts']['air_below']}" if len(dives) == 1 else ", SwimRoutine.GILLS" if gills else ""
    breathe = dives[0][1].get("breathe", {}).get("action") if dives and air else None
    follow_name, follow, no_follow = compile_follow(plan, vocab, behaviours, keeps_up, ashore != "null")
    # In the water a pastime plays at the surface, on land at its place. Going ashore takes a rest that does.
    pastimes, idles, idle_waits, urged = [], set(), [], ""
    for name, b in behaviours.items():
        if b.get("template") != "pastime":
            continue
        try:
            only(name, b, ["template", "starts", "act", "hold", "at", "state"])
            at, zone = b.get("at"), vocab.places[b["at"]]["zone"] if "at" in b else None
            if "urge_above" in json.dumps(b.get("starts", {})):
                java = compile_urged(plan, name, b, action(name, b, "act"), at, zone,
                                     lambda ok, field, why, n=name: require(ok, f"{n}.{field}", why))
                require(not urged, f"{name}.starts.urge_above", "only one pastime runs by an urge")
                urged = java
                idle_waits += state_waits(name, b)
                idles.add(name)
                continue
            require(not at or ashore != "null", f"{name}.at", "its rest does not take it ashore")
            require(not at or at == place or zone == "ground", f"{name}.at", f"{at} is in {zone}, where it does not go")
            starts_when, minutes = pastime_plan.condition(b.get("starts", {}), {feed_name, rest_name} - {None},
                                                          lambda ok, field, why, n=name: require(ok, f"{n}.{field}", why),
                                                          swims=True)
            require("GroundPastimes.Near(" not in starts_when, f"{name}.starts.place_within", "a swimmer does not look for it")
            spot = f"new GroundRestPlace({quote(at)}, {quote(zone)})" if at else "GroundRestPlace.ANYWHERE"
            pastimes.append(f"new Pastime({action(name, b, 'act')}, {minutes}, {starts_when}, {spot})")
            idles.add(name)
            idle_waits += state_waits(name, b)
        except ValueError as error:
            idle_waits.append(f"{name} ({str(error).split(f'behaviours.{name}.', 1)[1]})")
    calls, called, call_waits = [], set(), []
    for name, b in behaviours.items():
        if b.get("template") != "call":
            continue
        try:
            java, waits = compile_swim_call(plan, vocab, name, b)
            calls.append(java)
            called.add(name)
            call_waits += waits
        except ValueError as error:
            call_waits.append(f"{name} ({error})")
    # Its cross_water is what the driver does anyway: in the water it swims, on its way ashore it climbs out.
    crosses = {n for n, b in behaviours.items() if b.get("template") == "cross_water"
               and set(b) <= {"template", "move"} and b.get("move") == {"gait": gait}}
    if breathe or follow != "null" or pastimes or calls:
        air = f"{air or ', 0'}, {quote(breathe) if breathe else 'null'}, {follow}"
    air += f", List.of({', '.join(pastimes)})" if pastimes or calls else ""
    air += f", List.of({', '.join(calls)})" if calls else ""
    played = {wander_name, feed_name, rest_name, haul_name, follow_name, *answered, *idles, *called, *crosses} | {n for n, _ in dives if air}
    if hunt is not None:
        hunted = [n for n, b in behaviours.items() if b.get("template") in ("eat_kill", "carry", "dig_out")
                  or "steps" in b and b.get("state") == "feeding"]
        played |= {*hunted, *hunts_in(behaviours)}
    deferred = [f"{n} ({b.get('template', n)})" for n, b in behaviours.items()
                if n not in played and n not in strolls and b.get("template") not in ("pastime", "call")]
    deferred += idle_waits + call_waits + stroll_waits
    deferred += waiting + no_follow + (hunt[1] if hunt else hunt_waits)
    tempt = plan.get("owner", {}).get("tempt")
    tempt = f".tempting(List.of({', '.join(map(quote, tempt))}))" if tempt else ""
    if len(dives) != 1 and not gills:
        deferred.append("diving (no surface to say when it comes up to breathe)")
    if place and place_zone == "burrow":
        deferred.append(f"{rest_name}.at (sleeps visibly at the entrance of its {place}; going inside waits)")
    if "wake_above" in rest and not answered:
        deferred.append(f"{rest_name}.wake_above (only a hit wakes it while its threat responses wait)")
    recovery, no_recovery = compile_recovery(behaviours)
    if no_recovery and rest_name:
        deferred.append(f"recovery after a hit ({no_recovery})")
    if "strike_within" in feed:
        deferred.append(f"{feed_name}.strike_within (it waits and strikes among its {source}, not beside it)")
    if fishes and not hunt:
        deferred.append(f"{feed_name}.starts.not prey_within (it senses no prey yet, so it always fishes)")
    if rest_name:
        lies = (f"new SwimRoutine.Rest({action(rest_name, rest, 'lie')}, {conditions['tired_above']}, "
                f"SwimRoutine.RestRule.{rule}, {ashore}, {str(rest.get('wake', 'release') == 'hurry').lower()}, {recovery})")
    else:
        lies = "SwimRoutine.Rest.NONE"
        deferred.append("resting (no rest in its plan)")
    if fishes and hunt:
        strike = f"{strike or ', null'}, {fishes[0]['not']['prey_within']}"
    fed = "null" if not feed_name else (f"new SwimRoutine.Feed({action(feed_name, feed, slot)}, {eaten}, "
                                        f"{starts['hunger_above']}{strike})")
    young, no_young = compile_young(plan, vocab, gait, keeps_up)
    deferred += no_young
    fields = {
        "SWIM": (f"new SwimRoutine({java_set(stay_in)}, {radius}, "
                 f"{fed}, "
                 f"{lies}{air}){stroll}{urged}.with({young}){tempt}"
                 + (f".pausing(new Duration({round(least * 20)}, {round(most * 20)}))" if most else "")),
        "SWIM_WINDOW": window,
        "SWIM_SPEED": f"{cruise}F",
        "SWIM_THREATS": threats,
    }
    if hunt:
        fields["WATER_HUNT"] = hunt[0]
    return fields, deferred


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
