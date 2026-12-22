"""Compile the solitary ground routines of a checked plan for the game kit.

    python3 tools/ground_plan.py bison [output.java]

With no output path, show the playable subset and what is still deferred.
"""
import json
import math
import sys
from pathlib import Path

import behaviour_check as bc
import ground_season
import ground_time

THREAT = ("alert", "warn", "defend", "flee")
# The zones a ground gait walks in (style/places.toml); the routine waits out water and never climbs, digs or flies.
WALKED = {"ground", "cliff"}
# Where it may rest: in the lab it sleeps visibly at a marked burrow or den entrance, for the burrow zone (owner, #375).
# At a roost it starts on it and sleeps off the ground, in the perch zone (owner, #375); it never flies there.
RESTED = WALKED | {"burrow", "perch"}
FLEE_KEYS = {"template", "starts", "move", "distance", "time", "sends"}
FLEE_STARTS = {"threat_within", "hurt", "group_state"}
# Blocks a sound of each loud class carries its signal (style/sounds.toml).
LOUD = {"quiet": 8, "normal": 16, "loud": 32, "far": 64}
# A feed, or a second rest or wander, that waits for one of these is deferred while a basic one runs (owner, #375).
GATES = {"season", "time_is", "after"}
# Blocks from its parent at which a young one goes after it, and at which it is back with it. Provisional: the plans
# say whom the young follow, not how closely.
YOUNG_BEYOND, YOUNG_KEEP = 6, 3


def feed_gates(starts, source):
    """What only a feed may wait for (owner, #385 and #375): a place nearby, or water or shallows; on carrion, also
    now_and_then, which a feed on anything else runs."""
    out = ({"now_and_then", "place_within"} if source == "carrion" else {"place_within"}) & set(tests_in(starts))
    return out | {"in_zone"} if any({"in_zone": z} in starts.get("all", [starts]) for z in ("water", "shallows")) else out


def tests_in(condition):
    """Every test name in a condition, through any, all and not."""
    for k, v in condition.items():
        if k in ("any", "all"):
            for c in v:
                yield from tests_in(c)
        elif k == "not":
            yield from tests_in(v)
        else:
            yield k


def rest_tests(starts):
    """The tests of a basic rest's starts: tired_above, with a day or night it also needs (all) or that is enough by
    itself (any); beside tired_above, any may also hold a second one for a day or night (tired_in_time). None if it
    needs anything else."""
    either = set(starts) == {"any"}
    timed = [t for t in starts["any"] if set(t) == {"all"}] if either else []
    if timed:
        always = [t for t in starts["any"] if t not in timed]
        inner = rest_tests(timed[0])
        if len(timed) == len(always) == 1 and set(always[0]) == {"tired_above"} and inner and "time_is" in inner:
            return {**always[0], "time_is": inner["time_is"], "tired_in_time": inner["tired_above"]}
        return None
    if "all" in starts and set(starts) != {"all"}:
        return None
    tests = starts["any"] if either else starts.get("all", [starts])
    found = {k: v for t in tests for k, v in t.items()}
    basic = ("tired_above" in found and set(found) <= {"tired_above", "time_is"}
             and found.get("time_is", "night") in ("day", "night") and len(found) == sum(map(len, tests))
             and (not either or len(tests) == len(found) == 2))
    return found if basic else None


def flee_blockers(behaviours):
    """Why the solitary flight cannot run a plan's threat responses, each naming its key; none if it can."""
    flees = [n for n, b in behaviours.items() if b.get("template") == "flee"]
    if not flees:
        return []
    out = [f"only one flee runs, not {' and '.join(flees)}"] if len(flees) > 1 else []
    for name in flees:
        b = behaviours[name]
        out += [f"{name}.{key}" for key in sorted(b.keys() - FLEE_KEYS)]
        starts = b.get("starts", {})
        tests = starts.get("any", [starts]) if set(starts) <= {"any"} else [starts]
        out += [f"{name}.starts.{key}" for key in sorted({k for t in tests for k in t} - FLEE_STARTS)]
    templates = {b.get("template") for b in behaviours.values()}
    # The format does not say whether such an animal stands its ground or runs.
    out += [f"{kind} beside flee" for kind in ("warn", "defend") if kind in templates]
    if "alert" not in templates:
        out.append("flee without an alert")
    return out


def response_blockers(behaviours):
    """The keys of alert, warn and defend the routine cannot run: other condition tests or shapes, and bluffing."""
    known = {"alert": {"starts": {"threat_within", "signal"}, "ends": {"threat_gone", "threat_within"}},
             "warn": {"starts": {"threat_within"}},
             "defend": {"starts": {"threat_stays", "hurt"}, "ends": {"beyond"}}}
    out = []
    for name, b in behaviours.items():
        for field, allowed in known.get(b.get("template"), {}).items():
            condition = b.get(field, {})
            tests = condition.get("any", [condition]) if set(condition) <= {"any"} else [condition]
            found = {k for t in tests for k in t} - allowed
            if any(t.get("signal", "alarm") != "alarm" for t in tests):
                found.add("signal")
            out += [f"{name}.{field}.{key}" for key in sorted(found)]
        if b.get("template") == "defend" and b.get("bluff", 0):
            out.append(f"{name}.bluff")
    return out


def compile_plan(root, mob):
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    routines, deferred, gated = {}, [], {}
    any_season = False       # whether a feed runs in every season: a plan needs one, as the season may be unknown
    # The pastimes, compiled once every behaviour they may follow is known, and the names of those that run.
    pastimes, ran = [], set()
    quote = json.dumps
    behaviours = bc.merged_behaviours(plan, vocab)
    # Threat responses run together or not at all: a flee the routine cannot run defers the alert that hands over to it.
    # A call at a threat only adds its sound, so it is deferred on its own.
    threats = {n for n, b in behaviours.items() if b.get("template") in THREAT or b.get("template") != "call" and any(
        vocab.conditions.get(t, {}).get("group") == "threat" for t in tests_in(b.get("starts", {})))}
    waits = sorted({behaviours[n].get("template", n) for n in threats} - set(THREAT)) + flee_blockers(behaviours)
    waits += response_blockers(behaviours)
    run_threats = not waits
    threat = {}

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}.{field}: {message}")

    def only(table, allowed, prefix=""):
        for field in sorted(table.keys() - set(allowed)):
            require(False, prefix + field, "not supported by the solitary ground routine")

    def duration(field):
        seconds = b.get(field, defaults[field])
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, field, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    def action(slot, field, extra=()):
        only(b[slot], ["action", *extra], slot + ".")
        clip = b[slot]["action"]
        require("loop" in clips[clip], slot + ".action", f"{clip} needs a hold loop")
        return f"new Action({quote(name)}, {quote(clip)}, {duration(field)})"

    def any_of(condition, allowed, field):
        tests = condition.get("any") if set(condition) == {"any"} else [condition]
        merged = {}
        for test in tests:
            require(isinstance(test, dict) and len(test) == 1 and set(test) <= set(allowed)
                    and not set(test) & set(merged), field, f"expected any of {', '.join(allowed)}")
            merged.update(test)
        return merged

    def positive(value, field):
        require(isinstance(value, (int, float)) and 0 < value < math.inf, field, "expected a positive number")
        return value

    # Its moves' zones and profile.zones: a source or place outside them could never be reached.
    reach = bc.zones_of(plan["profile"], vocab)

    def java_set(names):
        return f"Set.of({', '.join(map(quote, sorted(names)))})"

    def food(source):
        """What GroundFood decides from: the source with its zones, and the plan's diet entry for it."""
        entries = [d for d in plan["diet"] if d.get("source") == source]
        require(len(entries) == 1, "source", f"{source} needs one [[diet]] entry, not {len(entries)}")
        where, own = set(vocab.sources[source]["where"]), entries[0].get("where")
        require(own is None or set(own) <= where, "source", f"its diet takes {source} where the source never is")
        zones = set(own or where)
        require(zones & WALKED, "source", f"{source} only in {', '.join(sorted(zones))}, where the ground routine never goes")
        require(zones & WALKED & reach, "source", f"{source} only in {', '.join(sorted(zones))}, none of them its zones")
        return (f"new GroundFood.Source({quote(source)}, {java_set(where)}), new GroundFood(List.of("
                f"new GroundFood.Diet({quote(source)}, {java_set(own) if own else 'null'})))")

    def rest_place(place, field="at", own_zone=True):
        zone = vocab.places[place]["zone"]
        require(zone in RESTED, field, f"{place} is in {zone}, where the ground routine never goes")
        require(zone in reach or not own_zone, field, f"{place} is in {zone}, not one of its zones (profile.zones)")
        return f"new GroundRestPlace({quote(place)}, {quote(zone)})"

    def call():
        """A call now and then, at its times of day, with the reach of the sound that carries its signal (#385)."""
        only(b, ["template", "starts", "call", "sends", "state"])
        only(b["call"], ["action", "gait"], "call.")    # a gesture over another action: the kit cannot play one yet
        when, tests = ground_time.split(b.get("starts", {}))
        either = set(tests) == {"any"}
        # Of several ways to start, those that can be told run; the others are named.
        ways = tests["any"] if either else [tests]
        minutes = next((t["now_and_then"] for t in ways if set(t) == {"now_and_then"}), None)
        require(minutes, "starts", "expected now_and_then, alone or with time_is")
        positive(minutes, "starts.now_and_then")
        waits = [f"{name}.starts.{k} (only now_and_then starts it)" for t in ways for k in t if k != "now_and_then"]
        clip, sends = b["call"]["action"], b.get("sends", "")
        require(sends in vocab.signals, "sends", "expected a signal")
        # The sound the plan gives this clip and signal, else any it gives the signal, else the signal's own range.
        sounds = [(s.get("clip") == clip, s.get("loud", vocab.sounds[kind]["loud"])) for kind, s in plan.get("sounds", {}).items()
                  if s.get("signal", vocab.sounds[kind].get("signal")) == sends]
        signal = vocab.signals[sends]
        reach = LOUD[max(sounds, key=lambda s: s[0])[1]] if sounds else signal["range"]
        channels = signal["channel"] if isinstance(signal["channel"], list) else [signal["channel"]]
        reactions = ", ".join(f"Relation.{k.upper()}, {quote(v)}" for k, v in sorted(signal["reactions"].items()))
        return (f"new Call({quote(name)}, {quote(clip)}, {minutes}, {ground_time.java(when)}, new Sends({quote(sends)}, "
                f"Set.of({', '.join(f'Channel.{c.upper()}' for c in channels)}), {reach}, Map.of({reactions})))"), waits

    def defer_home():
        if "home" in b:
            deferred.append(f"{name}.home (going back to its {b['home']} waits; wander only keeps near its spawn point)")

    # One home per animal, its walking wander's: a feed naming another place would keep a range round the wrong one.
    wander_homes = {b.get("home") for b in behaviours.values() if b.get("template") == "wander"
                    and (not b.get("stay_in") or set(b["stay_in"]) & WALKED)}

    def speed(gait, field):
        value = plan["profile"]["moves"].get("ground", {}).get(gait, 0)
        require(math.isfinite(value) and value > 0, field, f"{gait} needs a positive profile.moves.ground speed")
        return f"{value}F"

    def pastime(name, b, ran):
        """A GroundPlan.Pastime: its action, pacing, conditions (GroundPastimes) and place. A condition the routine
        cannot judge, or an after on a behaviour that does not run, refuses it by key."""
        only(b, ["template", "starts", "act", "hold", "at"])
        paced = []

        def cond(c, field="starts"):
            if set(c) in ({"any"}, {"all"}):
                kind = next(iter(c))
                require(c[kind], field, f"{kind} needs a test")
                return f"new GroundPastimes.{kind.title()}(List.of({', '.join(cond(t, field) for t in c[kind])}))"
            require(len(c) == 1, field, "expected one test, or any or all")
            test, value = next(iter(c.items()))
            field = f"{field}.{test}"
            if test == "idle":
                return "new GroundPastimes.Idle()"
            if test == "now_and_then":
                require(not paced, field, "only one now_and_then runs in a pastime")
                paced.append(positive(value, field))
                return "new GroundPastimes.Paced()"
            if test == "time_is":
                return f"new GroundPastimes.Time({ground_time.java(ground_time.gate_of({value}))})"
            if test in ("hunger_below", "tired_above"):
                return f"new GroundPastimes.{test.title().replace('_', '')}({value})"
            if test == "after":
                require(value in ran, field, f"{value} does not run, so it never just ended")
                return f"new GroundPastimes.After({quote(value)})"
            if test == "place_within":
                return f"new GroundPastimes.Near({quote(value['place'])}, {positive(value['blocks'], field)})"
            require(False, field, "not supported by the solitary ground routine")

        starts = cond(b.get("starts", {}))
        place = rest_place(b["at"]) if "at" in b else "GroundRestPlace.ANYWHERE"
        return f"new Pastime({action('act', 'hold')}, {paced[0] if paced else 0}, {starts}, {place})"

    for name, b in behaviours.items():
        key = f"behaviours.{name}"
        kind = b.get("template")
        if kind in THREAT and run_threats:
            require(kind not in threat, "template", f"only one {kind} supported")
            defaults = vocab.templates[kind]["numbers"]
            starts = b.get("starts", {})
            common = ["template", "starts"]
            if kind == "alert":
                only(b, common + ["watch", "ends", "sends", "hold"])
                if "hold" in b:
                    # The template gives every alert a hold, but the format does not say what it means beside ends.
                    duration("hold")
                    deferred.append(f"{name}.hold (ends.threat_gone decides)")
                tests = any_of(starts, ["threat_within", "signal"], "starts")
                require(tests.get("signal", "alarm") == "alarm", "starts.signal", "only alarm is heard")
                within = positive(tests.get("threat_within"), "starts.threat_within")
                ends = any_of(b.get("ends", {}), ["threat_gone", "threat_within"], "ends")
                gone = positive(ends.get("threat_gone"), "ends.threat_gone")
                # A threat closing in hands over to the flee, which starts at its own distance (owner, #351).
                handover = "threat_within" not in ends or any(o.get("template") == "flee" for o in behaviours.values())
                require(handover, "ends.threat_within", "hands over to a flee, and the plan has none")
                sends = b.get("sends", vocab.templates[kind]["sends"])
                require(sends in ("alarm", ""), "sends", "only alarm can be sent")
                clip = None
                if "watch" in b:
                    only(b["watch"], ["action"], "watch.")
                    clip = b["watch"]["action"]
                    require("loop" in clips[clip], "watch.action", f"{clip} needs a hold loop")
                threat[kind] = (f"new Alert({quote(name)}, {quote(clip) if clip else 'null'}, {within}, "
                                f"{str('signal' in tests).lower()}, {str(sends == 'alarm').lower()}, {round(gone * 20)})")
            elif kind == "warn":
                only(b, common + ["display", "hold"])
                within = positive(any_of(starts, ["threat_within"], "starts").get("threat_within"), "starts.threat_within")
                require("action" in b["display"], "display", "only an action display is supported")
                threat[kind] = f"new Warn({action('display', 'hold')}, {within})"
            elif kind == "flee":
                tests = any_of(starts, ["threat_within", "hurt", "group_state"], "starts")
                shown = tests.get("group_state")
                require(shown in (None, "fleeing"), "starts.group_state", "only a fleeing group is seen")
                sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
                group = f", {quote(shown)}, {sight}" if shown else ""
                only(b["move"], ["gait"], "move.")
                gait = b["move"]["gait"]
                within = positive(tests["threat_within"], "starts.threat_within") if "threat_within" in tests else 0
                # The game forgets who hit a mob after 5 s.
                require(tests.get("hurt", 0) <= 5, "starts.hurt", "at most 5 s: the game forgets the attacker then")
                hurt = round(positive(tests["hurt"], "starts.hurt") * 20) if "hurt" in tests else 0
                distance = positive(b.get("distance", defaults["distance"]), "distance")
                # Else a flight would end where it starts, and start again at once.
                require(distance > within, "distance", f"must exceed starts.threat_within ({within})")
                sends = b.get("sends", "")
                require(sends in ("alarm", ""), "sends", "only alarm can be sent")
                threat[kind] = (f"new Flee(new GroundFlee.Plan({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, "
                                f"{within}, {hurt}, {distance}, {duration('time')}), {str(sends == 'alarm').lower()}{group})")
            else:
                only(b, common + ["move", "strike", "ends", "give_up_beyond", "bluff"])
                tests = any_of(starts, ["threat_stays", "hurt"], "starts")
                ends = any_of(b.get("ends", {"beyond": b.get("give_up_beyond", defaults["give_up_beyond"])}),
                              ["beyond"], "ends")
                only(b["move"], ["gait"], "move.")
                only(b["strike"], ["action"], "strike.")
                strike = b["strike"]["action"]
                require(clips[strike].get("play") == "action", "strike.action", f"{strike} is not an action")
                stays = round(positive(tests["threat_stays"], "starts.threat_stays") * 20) if "threat_stays" in tests else "Integer.MAX_VALUE"
                # The game forgets who hit a mob after 5 s.
                require(tests.get("hurt", 0) <= 5, "starts.hurt", "at most 5 s: the game forgets the attacker then")
                hurt = round(positive(tests["hurt"], "starts.hurt") * 20) if "hurt" in tests else 0
                threat[kind] = (f"new Defend({quote(name)}, {quote(strike)}, {speed(b['move']['gait'], 'move.gait')}, "
                                f"{stays}, {hurt}, {positive(ends.get('beyond'), 'ends.beyond')})")
            continue
        if kind == "follow_group" and plan["profile"].get("social", {}).get("form") == "alone":
            # A plan that lives alone but inherits follow_group from its archetype has no group to follow (#327).
            deferred.append(f"{name} (social.form is alone)")
            continue
        if kind == "hibernate":
            try:
                only(b, ["template", "starts", "hold", "at", "state"])
                require("winter" not in routines, "template", "only one hibernate supported")
                when, left = ground_season.split(b.get("starts", {}), plan.get("seasons", {}))
                require(when and not left, "starts", "expected a season")
                # Written after the loop, as without a hold it lies as in its rest.
                # The bear dens but lists no burrow zone, as that would let it follow prey into one: its at is enough.
                routines["winter"] = (name, b.get("hold", {}).get("action"), rest_place(b["at"], own_zone=False),
                                      ground_season.java(when))
                deferred.append(f"{name}.at (sleeps visibly at the entrance of a {b['at']}; going inside waits)")
            except ValueError as error:
                why = str(error)
                deferred.append(f"{name} ({why.split(f'{key}.', 1)[1] if f'{key}.' in why else why})")
            continue
        if kind == "call" and name not in threats and "threat_within" not in tests_in(b.get("starts", {})):
            try:
                value, waits_for = call()
                routines.setdefault("calls", []).append(value)
                deferred += waits_for
            except ValueError as error:
                why = str(error)
                deferred.append(f"{name} ({why.split(f'{key}.', 1)[1] if f'{key}.' in why else why})")
            continue
        if kind not in ("wander", "feed", "rest", "pastime", "follow_group"):
            deferred.append(name)
            continue
        starts = b.get("starts", {})
        second = kind in ("rest", "wander") and sum(o.get("template") == kind for o in behaviours.values()) > 1
        when = season = None
        if kind == "feed" and b["source"] != "carrion" and "season" in tests_in(starts):
            try:
                season, rest = ground_season.split(starts, plan.get("seasons", {}))
                food(b["source"])
                starts = rest
            except ValueError:
                season = None       # it cannot run here, so its season stays a gate that defers it
        # The one wander it can walk: one kept to zones it never walks (the hippo's day_in_water) does not count.
        walks = lambda o: not o.get("stay_in") or bool(set(o["stay_in"]) & WALKED)
        basic_wander = kind == "wander" and walks(b) and sum(
            o.get("template") == "wander" and walks(o) for o in behaviours.values()) == 1
        if (kind == "feed" or basic_wander) and "time_is" in tests_in(starts):
            # #447: its hours become its own gate instead of deferring it (#474). A rest keeps rest_tests.
            try:
                when, starts = ground_time.split(starts)
            except ValueError as error:
                require(False, *str(error).split(": ", 1))
        gate = f", {ground_time.java(when)}" if when else ""
        gates = GATES & set(tests_in(starts)) if kind == "feed" or second else set()
        gates = sorted(gates | feed_gates(starts, b.get("source")) if kind == "feed" else gates)
        # The day or night of a basic rest runs, so it is no gate.
        if gates and not (kind == "rest" and rest_tests(starts)):
            gated.setdefault(kind, f"{key}.starts.{gates[0]}")
            runs = "only plain hunger feeds run" if kind == "feed" else f"only the basic {kind} runs"
            deferred.append(f"{name} (starts.{gates[0]}: {runs})")
            continue
        stay = set(b.get("stay_in", []))
        if second and kind == "wander" and stay and not stay & WALKED:
            # Like the capybara's water feed (owner, #375): a second wander kept to zones it never walks waits by name.
            deferred.append(f"{name} (stay_in {', '.join(sorted(stay))}: the ground routine never goes there)")
            continue
        require(kind == "feed" or kind not in routines, "template", f"only one {kind} supported")
        defaults = vocab.templates[kind]["numbers"]
        common = ["template", "starts"]
        if kind == "wander":
            only(b, common + ["move", "home", "range"])
            only(b["move"], ["gait"], "move.")
            # Out of a zone it never goes into, it always is: "not in a tree" is idle on the ground.
            never = [t for t in starts.get("all", []) if set(t) == {"not"} and set(t["not"]) == {"in_zone"}
                     and t["not"]["in_zone"] not in RESTED]
            require({"all": [{"idle": True}, *never]} == starts or starts == {"idle": True}, "starts", "expected idle")
            gait = b["move"]["gait"]
            radius = b.get("range", defaults["range"])
            require(isinstance(radius, (int, float)) and 0 < radius < math.inf, "range", "expected a positive radius")
            walk = f"{quote(gait)}, {speed(gait, 'move.gait')}"
            home = ""
            if "home" in b:
                home = f"{gate or ', Gate.ANY'}, {rest_place(b['home'], 'home')}"
            value = f"new Wander({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, {radius}{home or gate})"
        elif kind == "feed" and b["source"] == "carrion":
            # #450: it walks in its move gait to a carcass it senses and eats it there (GroundPlan.Carrion, #487).
            only(b, common + ["source", "feed", "move", "hold"])
            require("carrion" not in routines, "source", "only one carrion feed supported")
            food("carrion")
            tests = {k: v for t in starts.get("all", [starts]) for k, v in t.items()}
            require(set(starts) <= {"all", "hunger_above"} and "hunger_above" in tests
                    and set(tests) <= {"hunger_above", "carcass_within"}, "starts",
                    "expected hunger_above, alone or with carcass_within (all)")
            within = float(positive(tests["carcass_within"], "starts.carcass_within")) if "carcass_within" in tests else None
            only(b.get("move", {}), ["gait"], "move.")
            gait = b.get("move", {}).get("gait")
            # Without a gait it could only eat a carcass where it stands; no walk speed is made up for it.
            require(gait or within is None, "move.gait", "carcass_within needs a gait to walk to the carcass in")
            zones = next(d for d in plan["diet"] if d.get("source") == "carrion").get("where") or vocab.sources["carrion"]["where"]
            value = (f"new Carrion({action('feed', 'hold')}, new PredatorFeed.CarrionFeed({quote(name)}, "
                     f"{tests['hunger_above']}, {within if within is not None else 'null'}, {java_set(zones)}), "
                     f"{speed(gait, 'move.gait') if gait else '0F'})")
            defer_home()
        elif kind == "feed":
            only(b, common + ["source", "feed", "move", "hold", "home", "range"])
            eaten = food(b["source"])
            minutes = 0
            if "now_and_then" in tests_in(starts):
                tests = {k: v for t in starts.get("all", []) for k, v in t.items()}
                if (set(starts) != {"all"} or len(starts["all"]) != 2
                        or set(tests) != {"hunger_above", "now_and_then"}):
                    # An occasional feed is extra, like a pastime: the plain one still runs.
                    deferred.append(f"{name} (starts: expected hunger_above and now_and_then)")
                    continue
                minutes = positive(tests["now_and_then"], "starts.now_and_then")
                starts = {"hunger_above": tests["hunger_above"]}
            require(set(starts) == {"hunger_above"}, "starts", "expected hunger_above")
            only(b.get("move", {}), ["gait"], "move.")
            gait = b.get("move", {}).get("gait", b["feed"].get("gait"))
            if gait:
                require(b["feed"].get("gait", gait) == gait, "move.gait", "conflicts with feed.gait")
                require(gait in clips[b["feed"]["action"]].get("with", []), "move.gait", "not allowed while feeding")
            step = speed(gait, "move.gait") if gait else "0F"
            kept = f"{gate or ', Gate.ANY'}, {positive(b['range'], 'range')}" if "range" in b else gate
            if minutes or season:
                kept = f"{kept or ', Gate.ANY'}{'' if 'range' in b else ', 0'}, {minutes}"
            if season:
                kept += f", {ground_season.java(season)}"
                gated.setdefault("feed", f"{key}.starts.season")
            any_season |= not season
            value = f"new Feed({action('feed', 'hold', ['gait'])}, {starts['hunger_above']}, {step}, {eaten}{kept})"
            if "home" in b and b["home"] not in wander_homes:
                defer_home()
        elif kind == "rest":
            only(b, common + ["lie", "hold", "wake", "wake_above", "at"])
            place = rest_place(b["at"]) if "at" in b else "GroundRestPlace.ANYWHERE"
            if "at" in b and vocab.places[b["at"]]["zone"] == "burrow":
                deferred.append(f"{name}.at (sleeps visibly at the entrance of a {b['at']}; going inside waits)")
            conditions = rest_tests(starts)
            require(conditions, "starts", "expected tired_above, alone or with (all) or instead of (any) day or night")
            time = conditions.get("time_is", "any").upper()
            # Without wake_above only a hit wakes it (fear 1).
            hurry = str(b.get("wake", "release") == "hurry").lower()
            either = "true, " if "any" in starts else ""
            if "tired_in_time" in conditions:
                either += f"{conditions['tired_in_time']}, "
            value = (f"new Rest({action('lie', 'hold')}, {conditions['tired_above']}, Time.{time}, {either}"
                     f"{hurry}, {b.get('wake_above', 1.0)}, {place})")
        elif kind == "follow_group":
            only(b, common + ["move", "hurry", "keep_within"])
            only(b["move"], ["gait"], "move.")
            only(b.get("hurry", {}), ["gait"], "hurry.")
            require(set(starts) == {"group_beyond"}, "starts", "expected group_beyond")
            beyond = positive(starts["group_beyond"], "starts.group_beyond")
            keep = positive(b.get("keep_within", defaults["keep_within"]), "keep_within")
            # Stopping further out than it starts would start it again at once.
            require(keep <= beyond, "keep_within", f"must not exceed starts.group_beyond ({beyond})")
            sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
            require(beyond < sight, "starts.group_beyond", f"must be within its sight ({sight}), or it never sees its group")
            gait = b["move"]["gait"]
            hurry = b.get("hurry", {}).get("gait")
            if hurry:
                speed(hurry, "hurry.gait")
            value = (f"new Follow({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, "
                     f"{quote(hurry) if hurry else 'null'}, {beyond}, {keep}, {sight})")
        else:
            pastimes.append((name, b, starts))
            continue
        if kind == "feed" and b["source"] == "carrion":
            routines["carrion"] = value
        elif kind == "feed":
            # In plan order, which breaks ties between equal thresholds (GroundPlan.feedFor).
            routines.setdefault(kind, []).append(value)
            ran.add(name)
        else:
            routines[kind] = value
            ran.add(name)

    compiled = []
    for name, b, starts in pastimes:
        key = f"behaviours.{name}"
        defaults = vocab.templates["pastime"]["numbers"]
        try:
            compiled.append(pastime(name, b, ran))
            ran.add(name)
        except ValueError as error:
            # A pastime is optional: one that cannot run is named, and does not hold back feeding and rest.
            deferred.append(f"{name} ({str(error).split(f'{key}.', 1)[1]})")
    if compiled:
        routines["pastime"] = f"List.of({', '.join(compiled)})"

    for kind in ("wander", "feed", "rest"):
        if kind == "feed" and "carrion" in routines:
            continue    # carrion may be its only feed (#487), as the hyena's until it hunts
        if kind in gated and (kind not in routines or kind == "feed" and not any_season):
            basic = "plain hunger feed" if kind == "feed" else f"basic {kind}"
            raise ValueError(f"mobs/{mob}/behaviour.toml {gated[kind]}: no {basic} runs while it waits")
        if kind not in routines:
            raise ValueError(f"mobs/{mob}/behaviour.toml: missing {kind} routine")
    young = plan["profile"]["young"]
    care = young.get("care", "follow")
    if care == "carried":
        deferred.append("young.care (carried: riding on its parent waits)")
    sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
    follow = f'new Follow("follow_parent", {walk}, null, {YOUNG_BEYOND}, {YOUNG_KEEP}, {sight})' if care == "follow" else "null"
    routines["young"] = f"new Young({(young['mass'] / plan['profile']['mass']) ** (1 / 3):.3f}, {follow})"
    routines["feed"] = f"List.of({', '.join(routines.get('feed', []))})"
    if "winter" in routines:
        name, clip, place, when = routines["winter"]
        # As its rest, it is seen at the entrance (owner, #375), so it lies in the same action.
        clip = clip or next(b["lie"]["action"] for b in behaviours.values() if b.get("template") == "rest")
        routines["winter"] = f"new Hibernate(new Action({quote(name)}, {quote(clip)}, new Duration(1, 1)), {place}, {when})"
    if "calls" in routines:
        routines["calls"] = f"List.of({', '.join(routines['calls'])})"
    if threat:
        key = "behaviours"
        require("alert" in threat, "alert", "warn and defend need an alert")
        routines["threats"] = f"new Threats({', '.join(threat.get(kind, 'null') for kind in THREAT)})"
    elif threats:
        deferred.append(f"threat responses (wait for {', '.join(waits)})")
        alerts = [n for n, b in behaviours.items() if b.get("template") == "alert"]
        if len(alerts) == 1:
            # Woken by a hit, it rests again only after its alert's threat_gone, although the responses wait (#385, #477).
            key = f"behaviours.{alerts[0]}"
            alert = behaviours[alerts[0]]
            try:
                within = positive(any_of(alert.get("starts", {}), ["threat_within", "signal"], "starts")
                                  .get("threat_within"), "starts.threat_within")
                # Its other end, a threat closing in, hands over to the waiting flee; only threat_gone lets it rest.
                gone = positive(any_of(alert.get("ends", {}), ["threat_gone", "threat_within"], "ends")
                                .get("threat_gone"), "ends.threat_gone")
                routines["recovery"] = f"new Recovery({within}, {round(gone * 20)})"
            except ValueError as error:
                deferred.append(f"recovery after a hit ({str(error).split('behaviours.', 1)[1]})")
    return routines, deferred


def main():
    if len(sys.argv) not in (2, 3):
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        routines, deferred = compile_plan(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    print(f"{mob}: {', '.join(routines)}. Deferred: {', '.join(deferred)}.")
    if len(sys.argv) > 2:
        write_plan(Path(sys.argv[2]), mob, routines)


def write_plan(out, mob, routines):
    out.parent.mkdir(parents=True, exist_ok=True)
    args = ",\n\t\t\t".join(routines.get(k, "null") for k in ("wander", "feed", "rest", "-", "threats", "follow_group")
                                # GroundPlan takes them last, in this order, each only when present or a later one is.
                                + (("recovery", "carrion", "calls") if "calls" in routines else
                                   ("recovery", "carrion") if "carrion" in routines else
                                   ("recovery",) if "recovery" in routines else ()))
    young = f"\n\t\t\t.with({routines['young']})" if "young" in routines else ""
    # The pastimes, a list, come after the plan.
    wither = f"\n\t\t\t.withPastimes({routines['pastime']})" if "pastime" in routines else ""
    winter = f"\n\t\t\t.with({routines['winter']})" if "winter" in routines else ""
    scavenger = "import brutalvanilla.kit.PredatorFeed;\n" if "carrion" in routines else ""
    caller = ("import brutalvanilla.kit.GroundCalls.Call;\nimport brutalvanilla.kit.GroundCalls.Sends;\n"
              "import brutalvanilla.kit.SignalDelivery.Channel;\nimport brutalvanilla.kit.SignalDelivery.Relation;\n"
              if "calls" in routines else "")
    out.write_text(f"""// Generated by tools/ground_plan.py from mobs/{mob}/behaviour.toml.
package brutalvanilla.lab.gen;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPastimes;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.*;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundRestPlace;
{scavenger}{caller}import java.util.List;
{"import java.util.Map;" + chr(10) if caller else ""}import java.util.Set;

public final class {out.stem} {{
\tpublic static final GroundPlan PLAN = new GroundPlan(
\t\t\t{args}){young}{wither}{winter};
}}
""", encoding="utf-8")


if __name__ == "__main__":
    main()
