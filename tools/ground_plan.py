"""Compile the solitary ground routines of a checked plan for the game kit.

    python3 tools/ground_plan.py bison [output.java]

With no output path, show the playable subset and what is still deferred.
"""
import json
import math
import sys
from pathlib import Path

import air_escape_plan
import behaviour_check as bc
import body_heights
import call_plan
import ground_season
import ground_time
import pastime_plan
import mode_plan
import rut_plan
import steps_plan
import threat_start
import water_wander_plan
from ground_climb import compile_ground_climb
from strike_plan import compile_strike

THREAT = ("alert", "warn", "defend", "flee")
# The zones a ground gait walks in (style/places.toml); the routine waits out water and never climbs, digs or flies.
WALKED = {"ground", "cliff"}
# Where it may rest: in the lab it sleeps visibly at a marked burrow or den entrance, for the burrow zone (owner, #375).
# At a roost it starts on it and sleeps off the ground, in the perch zone (owner, #375); it never flies there.
RESTED = WALKED | {"burrow", "perch"}
FLEE_KEYS = {"template", "starts", "move", "distance", "time", "sends"}
REFUGE_KEYS = {"to", "into", "stay", "leave", "arrive"}
# The zones of style/places.toml a ground animal walks into; the others need swimming, climbing or flight.
WALKED_ZONES = {"ground", "burrow", "cliff"}
# Blocks a sound of each loud class carries its signal (style/sounds.toml).
# A feed, or a second rest or wander, that waits for one of these is deferred while a basic one runs (owner, #375).
GATES = {"season", "time_is", "after"}
# Blocks from its parent at which a young one goes after it, and at which it is back with it. Provisional: the plans
# say whom the young follow, not how closely.
YOUNG_BEYOND, YOUNG_KEEP = 6, 3


# `bold` of animals that always run (docs/behaviour/plan-format/numbers-and-checker.md).
ALWAYS_RUNS = 0.1


def young_stand(young):
    """When a young one warns or defends, the constant of GroundPlan.Young.Stand, and what of its `bold` waits. A plan that
    says nothing of its defence says there is none."""
    bold = young.get("bold", 0)
    waits = ([f"young.bold ({bold}: only {ALWAYS_RUNS} and less, one that always runs, is read)"]
             if bold > ALWAYS_RUNS else [])
    defence = young.get("defence", [])
    if not defence or "bold" in young and not waits:
        return "NEVER", waits
    return "WITH_GROUP" if defence == ["group"] else "AS_GROWN", waits


def young_java(young, scale, follow, record):
    """The Java Young, in the short form where it never warns or defends or takes the main form for its parent, and what
    waits."""
    stand, waits = young_stand(young)
    last = f", {record}.Stand.{stand}" if stand != "NEVER" else ""
    form = young.get("follows", "main")
    after = f'.after("{form}")' if form != "main" and follow != "null" else ""
    water = "".join(f", {json.dumps(zone)}" for zone in sorted(young.get("stay_in", [])))[2:]
    return f"new {record}({scale:.3f}, {follow}{last}){after}{f'.in(Set.of({water}))' if water else ''}", waits


def unread_stand(young):
    """What waits of a young flier's `defence` and `bold`: FlightThreats reads neither."""
    return [f"young.{key} (no flier reads it)" for key in ("defence", "bold")
            if key in young]


# GroundPlan.Follow.HURRY_BEYOND: blocks from its group beyond which an animal hurries back (owner).
HURRY_BEYOND = 20


def hurry_waits(name, b):
    """What is deferred of a follow_group that would hurry in another gait than it moves in."""
    return [f"{name}.hurry (it follows in its move gait only)"] if b.get("hurry", b["move"]) != b["move"] else []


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


def nap_tests(starts):
    """The tests of a second rest's starts, a nap: time_is day or night and hunger_below (all). None if it differs."""
    tests = starts.get("all", [])
    found = {k: v for t in tests for k, v in t.items()}
    nap = set(starts) == {"all"} and len(tests) == 2 and set(found) == {"time_is", "hunger_below"}
    return found if nap and found["time_is"] in ("day", "night") else None


def refuge_zone(flee, places):
    """The zone a flee's refuge is in, None without a refuge or when `to` and `into` do not fit."""
    zone = places[flee["to"]]["zone"] if "to" in flee else flee.get("into")
    return zone if flee.get("into", zone) == zone else None


def threat_steps(b):
    """A threat response written as steps that the routine can run, as (kind, clip, rest); None for any other:
    ("hide", clip, seconds): one action until the threat has gone (the armadillo's ball);
    ("leap", clip, (gait, blocks)): an action to its end, then a run that far (the saiga's spring)."""
    steps = b.get("steps", [])
    if [set(s) for s in steps] == [{"action", "until"}] and set(steps[0]["until"]) == {"threat_gone"} \
            and b.get("state") == "hiding":
        return "hide", steps[0]["action"], steps[0]["until"]["threat_gone"]
    if [set(s) for s in steps] == [{"action", "until"}, {"gait", "until"}] and b.get("state") == "fleeing" \
            and steps[0]["until"] == {"action_done": True} and set(steps[1]["until"]) == {"moved"}:
        return "leap", steps[0]["action"], (steps[1]["gait"], steps[1]["until"]["moved"])
    return None


def listen_steps(b):
    """A pastime written as steps: one action held for a time or until prey comes near (the sand cat's listen). None for
    any other behaviour."""
    steps = b.get("steps", [])
    if b.keys() - {"steps", "state", "starts"} or [set(s) for s in steps] != [{"action", "until"}]:
        return None
    until = steps[0]["until"]
    ends = until["any"] if set(until) == {"any"} else [until]
    if sorted(key for end in ends for key in end) != ["prey_within", "time"]:
        return None
    merged = {key: value for end in ends for key, value in end.items()}
    return {"template": "pastime", "starts": b.get("starts", {}), "act": {"action": steps[0]["action"]},
            "hold": merged["time"], "until_prey": merged["prey_within"]}


def threat_blockers(behaviours, places, air=()):
    """Why the routine cannot run a plan's threat responses, each naming its key; none if it can.
    air: the behaviours that run by air (tools/air_escape_plan.py), not on foot."""
    templates = {b.get("template") for b in behaviours.values()}
    escapes = {n for n in air if "now_and_then" not in tests_in(behaviours[n].get("starts", {}))
               and behaviours[n].get("template") != "soar"}
    flees = [n for n, b in behaviours.items() if b.get("template") == "flee" and n not in air]
    # Water is a refuge only for an animal that swims across it: into a pool, never at its marked places.
    swims = [b.get("move") for b in behaviours.values() if b.get("template") == "cross_water"]
    swum = {"water"} if swims else set()
    out = [f"at most two flees run, not {' and '.join(flees)}"] if len(flees) > 2 else []
    for name in flees:
        b = behaviours[name]
        keys = FLEE_KEYS | REFUGE_KEYS if refuge_zone(b, places) in WALKED_ZONES | swum else FLEE_KEYS
        # In the water it swims as it crosses any, so only that gait can come `then`.
        keys = keys | {"then"} if b.get("into") == "water" and b.get("then") in swims else keys
        out += [f"{name}.{key}" for key in sorted(b.keys() - keys)]
    # shortcut: the kit has one refuge for all of an animal's flights; one each when a plan needs it.
    second = len(flees) > 1 or escapes or any((threat_steps(b) or [""])[0] == "leap" for b in behaviours.values())
    if second and any(REFUGE_KEYS & behaviours[n].keys() for n in flees):
        out.append("a refuge beside a second flight")
    # A flight by air starts before the others are weighed against each other (ThreatStart.strength).
    out += [f"{kind} beside a flight by air" for kind in ("warn", "defend") if escapes and kind in templates]
    for name, b in behaviours.items():
        if name not in air and (b.get("template") in threat_start.PLAIN or threat_steps(b)):
            own, group, unknown, _ = threat_start.split(b.get("starts", {}))
            unknown |= {"after"} & {k for tests in own for k, v, _ in tests
                                    if k == "after" and behaviours[v].get("template") != "alert"}
            unknown |= {"group_state"} if group and b.get("template") != "flee" else set()   # only a flee starts with its group
            out += [f"{name}.starts.{key}" for key in sorted(unknown)]
    if escapes and "alert" not in templates:
        out.append("a flight by air without an alert")
    return out


def response_blockers(behaviours):
    """The keys of an alert's starts and ends and a defend's ends the routine cannot run; threat_start.py has the rest."""
    known = {"alert": {"starts": {"threat_within", "signal"}, "ends": {"threat_gone", "threat_within"}},
             "defend": {"ends": {"beyond", "group_beyond"}}}
    out = []
    for name, b in behaviours.items():
        for field, allowed in known.get(b.get("template"), {}).items():
            condition = b.get(field, {})
            tests = condition.get("any", [condition]) if set(condition) <= {"any"} else [condition]
            found = {k for t in tests for k in t} - allowed
            if any(t.get("signal", "alarm") not in ("alarm", "noise") for t in tests):
                found.add("signal")
            out += [f"{name}.{field}.{key}" for key in sorted(found)]
    return out


def hungriest(behaviours):
    """The highest hunger_above any of these behaviours starts at; 0 without one."""
    return max((t["hunger_above"] for b in behaviours.values()
                for t in [b["starts"], *b["starts"].get("all", [])] if "hunger_above" in t), default=0)


def compile_plan(root, mob):
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    routines, gated = {}, {}
    chained = []        # feeds that follow right after another behaviour (GroundPlan.Then), resolved once all are compiled
    seasonal = []       # further wanders, each walked while its season is open (GroundPlan.withWanders)
    stroll = None       # (gait, speed) of its basic wander
    at_alert = []            # the calls made during its alert, which need the threat responses
    any_season = False       # whether a feed runs in every season: a plan needs one, as the season may be unknown
    # The pastimes, compiled once every behaviour they may follow is known, and the names of those that run.
    pastimes, ran = [], set()
    quote = json.dumps
    # A climb it runs is taken out here, with the flee to its tree, so the rest is an animal of the ground (GroundClimb).
    climb, behaviours, deferred = compile_ground_climb(plan, vocab, bc.merged_behaviours(plan, vocab))
    # Threat responses run together or not at all: a flee the routine cannot run defers the alert that hands over to it.
    # A call at a threat only adds its sound, so it is deferred on its own; a carry's threat is its hunt's to check.
    threats = {n for n, b in behaviours.items() if b.get("template") in THREAT or b.get("template") not in ("call", "carry") and any(
        vocab.conditions.get(t, {}).get("group") == "threat" for t in tests_in(b.get("starts", {})))}
    flights = air_escape_plan.flights(plan, behaviours, vocab.templates, clips)
    air = []
    # The behaviours of its own steps (#385), all or none: one that goes to a threat needs the responses that sense it.
    steps, own_steps = "", set()
    if any("steps" in b and not threat_steps(b) for b in behaviours.values()):
        steps, unrun = steps_plan.compile_steps(root, mob)
        own_steps = {n for n, b in behaviours.items() if "steps" in b} - {why.split(".")[0] for why in unrun}
    waits = (sorted({behaviours[n].get("template", n) for n in threats - flights.keys() - own_steps if not threat_steps(behaviours[n])}
                    - set(THREAT)) + threat_blockers(behaviours, vocab.places, flights))
    waits += response_blockers(behaviours)
    run_threats = not waits
    if own_steps & threats and not run_threats:
        own_steps = set()
    if own_steps:
        routines["steps"] = steps
        ran |= own_steps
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
        # A pastime's clip with no loop plays once (the moose's shake).
        require("loop" in clips[clip] or slot == "act", slot + ".action", f"{clip} needs a hold loop")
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
        if not (not zones & WALKED and "shallows" in zones & reach):    # it wades in for it, standing on the bottom
            require(zones & WALKED, "source", f"{source} only in {', '.join(sorted(zones))}, where the ground routine never goes")
            require(zones & WALKED & reach, "source", f"{source} only in {', '.join(sorted(zones))}, none of them its zones")
        return (f"new GroundFood.Source({quote(source)}, {java_set(where)}), new GroundFood(List.of("
                f"new GroundFood.Diet({quote(source)}, {java_set(own) if own else 'null'})))")

    def rest_place(place, field="at", own_zone=True):
        zone = vocab.places[place]["zone"]
        require(zone in RESTED, field, f"{place} is in {zone}, where the ground routine never goes")
        require(zone in reach or not own_zone, field, f"{place} is in {zone}, not one of its zones (profile.zones)")
        return f"new GroundRestPlace({quote(place)}, {quote(zone)})"

    def java_reactions(table):
        return "Map.of(" + ", ".join(f"Relation.{k.upper()}, {quote(v)}" for k, v in sorted(table.items())) + ")"

    def java_sends(name, reach):
        """A signal of style/signals.toml, as far as the sound that carries it or its own range."""
        signal = vocab.signals[name]
        channels = signal["channel"] if isinstance(signal["channel"], list) else [signal["channel"]]
        return (f"new Sends({quote(name)}, Set.of({', '.join(f'Channel.{c.upper()}' for c in channels)}), {reach}, "
                f"{java_reactions(signal['reactions'])})")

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
        """A GroundPlan.Pastime, or a sentry, which is one with a watch for its act: its action, pacing, conditions (GroundPastimes) and place. A condition the routine
        cannot judge, or an after on a behaviour that does not run, refuses it by key."""
        act = "watch" if b["template"] == "sentry" else "act"
        only(b, ["template", "starts", act, "hold", "at", "until_prey"])
        sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
        never = []
        starts, minutes = pastime_plan.condition(b.get("starts", {}), ran, require, sight, profile=plan["profile"],
                                                  prey="hunt" in routines, left_out=never)
        until = ""
        if "until_prey" in b:
            require("hunt" in routines, "steps.until.prey_within", "needs a hunt that runs, which senses its prey")
            until = f", {positive(b['until_prey'], 'steps.until.prey_within')}"
        place = rest_place(b["at"]) if "at" in b else "GroundRestPlace.ANYWHERE"
        value = f"new Pastime({action(act, 'hold')}, {minutes}, {starts}, {place}{until})" + (".watching()" if act == "watch" else "")
        deferred.extend(f"{name}.starts.after ({other} does not run, so it never just ended)" for other in never)
        return value

    def threat_starts(kind, reach):
        """A warn's, defend's or flee's starts: what it tests itself, the ThreatStart the kit's default does not cover
        (else None), and the group_state that starts it. `reach`: the blocks a start without a distance or hit has."""
        own, group, _, unheard = threat_start.split(starts)
        deferred.extend(f"{name}.starts.{signal} (nothing sends it yet)" for signal in unheard
                        if (kind, signal) != ("flee", "signal alarm"))    # its alert hears it (threat_start.reactions)
        wrong = threat_start.check(own)
        require(not wrong, *(f"starts.{wrong}".split(": ", 1) if wrong else ("", "")))
        require(own, "starts", "nothing the routine senses starts it")
        custom = None if threat_start.is_plain(kind, own) else threat_start.java(own, plan["profile"]["mass"])
        return own, custom, group, threat_start.largest(own, "threat_within", reach), round(threat_start.largest(own, "hurt") * 20)

    watched = [threat_start.largest(threat_start.split(b.get("starts", {}))[0], "threat_within")
               for b in behaviours.values() if b.get("template") == "alert"]
    if not watched:    # without an alert it senses as far as the furthest of its other responses
        watched = [max((threat_start.largest(threat_start.split(b.get("starts", {}))[0], "threat_within")
                        for b in behaviours.values() if b.get("template") in threat_start.PLAIN), default=0)]
    for name, b in behaviours.items():
        key = f"behaviours.{name}"
        kind = b.get("template")
        if name in flights and (run_threats or name not in threats):
            air.append(flights[name])
            continue
        if name in own_steps:
            continue
        if listen := listen_steps(b):
            pastimes.append((name, listen, listen["starts"]))
            continue
        response = threat_steps(b)
        if response and name in threats and run_threats:
            kind, clip, rest = response
            starts = b.get("starts", {})
            only(b, ["steps", "state", "starts", "sends"])
            own, _, _, within, hurt = threat_starts(kind, *watched)
            custom = threat_start.java(own, plan["profile"]["mass"])
            require(b.get("sends", "") in ("alarm", ""), "sends", "only alarm can be sent")
            if kind == "hide":
                require(kind not in threat, "steps", "only one such response supported")
                require("loop" in clips[clip], "steps.action", f"{clip} needs a hold loop")
                require(not b.get("sends"), "sends", "a hiding animal sends nothing")
                threat[kind] = f"new Hide({quote(name)}, {quote(clip)}, {round(positive(rest, 'steps.until') * 20)}, {custom})"
            else:
                gait, blocks = rest
                # It runs its blocks as the time they take, away from a threat that cannot be that much further off sooner.
                ticks = math.ceil(positive(blocks, "steps.until") / float(speed(gait, "steps.gait")[:-1]) * 20)
                threat.setdefault("leap", []).append(
                    f"new Flee(new GroundFlee.Plan({quote(name)}, {quote(gait)}, {speed(gait, 'steps.gait')}, {within}, "
                    f"{hurt}, {within + blocks}, new Duration({ticks}, {ticks})), {str(b.get('sends') == 'alarm').lower()}, "
                    f"null, 0, {custom}, {quote(clip)})")
            continue
        if kind in THREAT and run_threats:
            require(kind not in threat or kind == "flee", "template", f"only one {kind} supported")
            defaults = vocab.templates[kind]["numbers"]
            starts = b.get("starts", {})
            common = ["template", "starts"]
            if kind == "alert":
                only(b, common + ["watch", "gather", "ends", "sends", "hold"])
                if "hold" in b:
                    # The template gives every alert a hold, but the format does not say what it means beside ends.
                    duration("hold")
                    deferred.append(f"{name}.hold (ends.threat_gone decides)")
                noise = {"signal": "noise"} in starts.get("any", [])
                tests = any_of({"any": [t for t in starts["any"] if t != {"signal": "noise"}]} if noise else starts,
                               ["threat_within", "signal"], "starts")
                require(tests.get("signal", "alarm") == "alarm", "starts.signal", "only alarm and noise are heard")
                within = positive(tests.get("threat_within"), "starts.threat_within")
                ends = any_of(b.get("ends", {}), ["threat_gone", "threat_within"], "ends")
                gone = positive(ends.get("threat_gone"), "ends.threat_gone")
                # A threat closing in hands over to the flee, which starts at its own distance (owner, #351).
                handover = "threat_within" not in ends or any(o.get("template") == "flee" for o in behaviours.values())
                require(handover, "ends.threat_within", "hands over to a flee, and the plan has none")
                sends = b.get("sends", vocab.templates[kind]["sends"])
                require(sends in ("alarm", ""), "sends", "only alarm can be sent")
                clip = None
                if "gather" in b:
                    only(b["gather"], ["gait"], "gather.")
                    require(plan["profile"]["social"]["form"] != "alone", "gather", "it has no herd")
                if "watch" in b:
                    only(b["watch"], ["action"], "watch.")
                    clip = b["watch"]["action"]
                    require("loop" in clips[clip], "watch.action", f"{clip} needs a hold loop")
                # An alarm in its flee's own starts is any alarm it hears (the rabbit's).
                flees = any({"signal": "alarm"} in b.get("starts", {}).get("any", []) for b in behaviours.values()
                            if b.get("template") == "flee")
                own, waiting = threat_start.reactions(plan, noise, flees, looks=True)
                deferred.extend(waiting)
                gathers = f".gathering({speed(b['gather']['gait'], 'gather.gait')})" if "gather" in b else ""
                threat[kind] = (f"new Alert({quote(name)}, {quote(clip) if clip else 'null'}, {within}, "
                                f"{str('signal' in tests).lower()}, {str(sends == 'alarm').lower()}, {round(gone * 20)}{own}){gathers}")
            elif kind == "warn":
                only(b, common + ["display", "hold", "sends"])
                _, custom, _, within, _ = threat_starts(kind, *watched)
                require("action" in b["display"], "display", "only an action display is supported")
                clip = b["display"]["action"]
                # A display without a hold loop (the tiger's roar) warns once it has played out.
                shown = action("display", "hold") if "loop" in clips[clip] else (
                    f"new Action({quote(name)}, {quote(clip)}, new Duration(1, 1))")
                threat[kind] = f"new Warn({shown}, {within}{f', {custom}' if custom else ''})"
            elif kind == "flee":
                _, custom, shown, within, hurt = threat_starts(kind, *watched)
                sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
                group = f", {quote(shown)}, {sight}" if shown else ", null, 0" if custom else ""
                only(b["move"], ["gait"], "move.")
                gait = b["move"]["gait"]
                distance = b.get("distance", defaults["distance"])
                # Of a [least, most] range it runs to the most (the chicken's [5, 12]); stopping nearer would restart it.
                distance = positive(distance[1] if isinstance(distance, list) else distance, "distance")
                # Else a flight would end where it starts, and start again at once.
                require(distance >= within, "distance", f"must not be less than starts.threat_within ({within})")
                sends = b.get("sends", "")
                require(sends in ("alarm", ""), "sends", "only alarm can be sent")
                refuge, zone = "", refuge_zone(b, vocab.places)
                if zone:
                    for slot in b.keys() & {"leave", "arrive"}:
                        only(b[slot], ["action"], slot + ".")
                    leave = quote(b["leave"]["action"]) if "leave" in b else "null"
                    arrive = f", {quote(b['arrive']['action'])}" if "arrive" in b else ""
                    refuge = (f".to(new GroundRefuge.Plan({quote(b['to']) if 'to' in b else 'null'}, {quote(zone)}, "
                              f"{duration('stay')}, {leave}{arrive}))")
                threat.setdefault(kind, []).append((plan["profile"]["moves"]["ground"].get(gait, 0), shown, (
                    f"new Flee(new GroundFlee.Plan({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, "
                    f"{within}, {hurt}, {distance}, {duration('time')}), {str(sends == 'alarm').lower()}{group}"
                    f"{f', {custom}' if custom else ''}){refuge}")))
            else:
                only(b, common + ["move", "strike", "ends", "give_up_beyond", "bluff", "behind", "harmless", "sweep"])
                bluff = b.get("bluff", 0)
                own, custom, _, _, hurt = threat_starts(kind, 0)
                ends = any_of(b.get("ends", {"beyond": b.get("give_up_beyond", defaults["give_up_beyond"])}),
                              ["beyond", "group_beyond"], "ends")
                beyond = positive(ends.get("beyond"), "ends.beyond")
                alone = positive(ends["group_beyond"], "ends.group_beyond") if "group_beyond" in ends else None
                if alone:
                    custom = custom or threat_start.java(own, plan["profile"]["mass"])
                only(b["move"], ["gait"], "move.")
                only(b["strike"], ["action", "gait"], "strike.")
                strike = b["strike"]["action"]
                require(clips[strike].get("play") == "action", "strike.action", f"{strike} is not an action")
                way = ".hindFirst()" if b.get("behind") else ""
                require(not (way and "gait" in b["strike"]), "strike.gait", "a blow behind it is not struck on the run")
                if gait := b["strike"].get("gait"):
                    # It strikes in its charge if the clip plays over that gait and says when it hits.
                    if (gait == b["move"]["gait"] and gait in clips[strike].get("with", [])
                            and "hit" in clips[strike].get("marks", {})):
                        way = ".onTheRun()"
                    else:
                        deferred.append(f"{name}.strike.gait (it stops to strike)")
                if b.get("sweep"):
                    hit = clips[strike].get("marks", {}).get("hit")
                    require(not b.get("behind") and hit and not clips[strike].get("travel"), "sweep",
                            "requires a forward strike with a hit mark and no clip travel")
                    poses = body_heights.strike_sweep(folder, strike, hit)
                    require("main" in poses, "sweep", "no horns or tusks on the head at the hit mark")
                    forms = []
                    for form, samples in poses.items():
                        tips = [f"new Tip({', '.join(f'{v:.5f}F' for v in pose)})" for pose in samples]
                        forms.append(f"{quote(form)}, new Sweep({', '.join(tips)})")
                    way += f".sweeping({quote(b['move']['gait'])}, java.util.Map.of({', '.join(forms)}))"
                charge = f"{quote(name)}, {quote(strike)}, {speed(b['move']['gait'], 'move.gait')}"
                if custom:
                    threat[kind] = f"new Defend({charge}, {hurt}, {beyond}, {bluff}, {custom}{f', {alone}' if alone else ''}){way}"
                else:
                    found = {k: v for tests in own for k, v, _ in tests}
                    stays = round(found["threat_stays"] * 20) if "threat_stays" in found else "Integer.MAX_VALUE"
                    threat[kind] = f"new Defend({charge}, {stays}, {hurt}, {beyond}{f', {bluff}' if bluff else ''}){way}"
            continue
        if kind == "follow_group" and plan["profile"].get("social", {}).get("form") == "alone":
            # A plan that lives alone but inherits follow_group from its archetype has no group to follow (#327).
            deferred.append(f"{name} (social.form is alone)")
            continue
        if kind == "cross_water":
            # Its swim speed is the plan's for that gait in the water; a gait with none cannot swim.
            gait = b.get("move", {}).get("gait")
            swim = plan["profile"].get("moves", {}).get("swim", {}).get(gait, 0)
            if "crossing" in routines:
                deferred.append(f"{name} (only one cross_water runs)")
            elif not swim > 0:
                deferred.append(f"{name} (move.gait {gait} has no profile.moves.swim speed)")
            elif b.get("starts", {}) not in ({}, {"path_through": "water"}) or b.keys() - {"template", "starts", "move"}:
                deferred.append(f"{name} (expected only move.gait, and starts path_through water)")
            else:
                routines["crossing"] = f"new Crossing({quote(name)}, {quote(gait)}, {swim}F)"
                ran.add(name)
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
                deferred += rut_plan.state_waits(name, b)
            except ValueError as error:
                why = str(error)
                deferred.append(f"{name} ({why.split(f'{key}.', 1)[1] if f'{key}.' in why else why})")
            continue
        if kind == "call":
            try:
                made, waits_for = call_plan.compile_call(plan, vocab, behaviours, name, b, java_sends)
                at_alert += [(name, value) for value, during_alert in made if during_alert]
                routines.setdefault("calls", []).extend(value for value, _ in made)
                deferred += waits_for
            except ValueError as error:
                why = str(error)
                deferred.append(f"{name} ({why.split(f'behaviours.{name}.', 1)[1] if f'behaviours.{name}.' in why else why})")
            continue
        if kind == "interact":
            interacts = [n for n, o in behaviours.items() if o.get("template") == "interact"]
            if name != interacts[0]:
                continue                # one compile covers its fight and its bout in play (the ibex's play_spar)
            try:
                fight, waits_for = rut_plan.compile_rut(root, mob)
                mass = {"main": plan["profile"]["mass"]} | {f: t.get("mass", plan["profile"]["mass"])
                                                            for f, t in plan["profile"].get("forms", {}).items()}
                masses = ", ".join(f"{quote(f)}, {float(kg)}" for f, kg in sorted(mass.items()))
                routines["rut"] = f"new Rut({fight}, Map.of({masses}))"
                deferred += waits_for
            except ValueError as error:
                deferred += [f"{n} ({str(error).split('behaviour.toml ', 1)[-1]})" for n in interacts]
            continue
        if kind == "change_mode":
            # All of a plan's change_mode compile together, at the first: a leap into a zone and a shake after the water.
            if "modes" not in routines and not any(d.endswith("(change_mode)") for d in deferred):
                compiled = mode_plan.compile_modes(root, mob)
                if compiled:
                    routines["modes"] = compiled[0]
                deferred += compiled[1] if compiled else [f"{n} (change_mode)" for n, o in behaviours.items()
                                                          if o.get("template") == "change_mode"]
            continue
        if kind == "surface" and any(o.get("template") == "cross_water" for o in behaviours.values()):
            deferred.append(f"{name} (it swims afloat with its head out, so it never runs low on air)")
            continue
        if kind not in ("wander", "feed", "rest", "pastime", "sentry", "follow_group"):
            deferred.append(name)
            continue
        starts = b.get("starts", {})
        second = kind in ("rest", "wander") and sum(o.get("template") == kind for o in behaviours.values()) > 1
        if kind == "wander" and second and water_wander_plan.stays(b):
            require("water" not in routines, "template", "only one water wander supported")
            try:
                routines["water"] = water_wander_plan.java(name, b, plan, vocab.templates[kind]["numbers"]["range"])
                ran.add(name)
            except ValueError as error:
                deferred.append(f"{name} ({error})")
            continue
        when = season = None
        nap = nap_tests(starts) if kind == "rest" and second else None
        walk_too = second and kind == "wander"
        if (kind == "feed" and b["source"] != "carrion" or walk_too) and "season" in tests_in(starts):
            try:
                season, rest = ground_season.split(starts, plan.get("seasons", {}))
                if kind == "feed":
                    food(b["source"])
                elif rest != {"idle": True}:
                    raise ValueError("it waits for more than its season")
                starts = rest
            except ValueError:
                season = None       # it cannot run here, so its season stays a gate that defers it
        near = after = ""
        afloat = False
        if kind == "feed" and b["source"] != "carrion" and set(starts) == {"after"}:
            after, starts = starts["after"], {}
        tests = {k: v for t in starts.get("all", []) for k, v in t.items()}
        if (kind == "feed" and b["source"] != "carrion" and len(starts.get("all", [])) == 2
                and set(tests) == {"hunger_above", "place_within"}):
            # It feeds only with such a place near (GroundPlan.Feed.near).
            place = tests["place_within"]
            rest_place(place["place"], "starts.place_within")
            near = f".near({quote(place['place'])}, {positive(place['blocks'], 'starts.place_within')})"
            starts = {"hunger_above": tests["hunger_above"]}
        if (kind == "feed" and b["source"] != "carrion" and len(starts.get("all", [])) == 2
                and set(tests) == {"hunger_above", "in_zone"} and tests["in_zone"] in ("water", "shallows")
                and any(o.get("template") == "cross_water" or water_wander_plan.floats(n, o, plan)
                        for n, o in behaviours.items())):
            # It eats it floating, where its crossing keeps it afloat (GroundPlan.Feed.afloat).
            afloat, starts = True, {"hunger_above": tests["hunger_above"]}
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
        if gates and not (kind == "rest" and (rest_tests(starts) or nap)):
            gated.setdefault(kind, f"{key}.starts.{gates[0]}")
            runs = "only plain hunger feeds run" if kind == "feed" else f"only the basic {kind} runs"
            deferred.append(f"{name} (starts.{gates[0]}: {runs})")
            continue
        stay = set(b.get("stay_in", []))
        if second and kind == "wander" and stay and not stay & WALKED:
            # Like the capybara's water feed (owner, #375): a second wander kept to zones it never walks waits by name.
            deferred.append(f"{name} (stay_in {', '.join(sorted(stay))}: the ground routine never goes there)")
            continue
        slot = "nap" if nap else kind
        require(kind == "feed" or season or slot not in routines, "template", f"only one {kind} supported")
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
            if not season:
                stroll = gait, speed(gait, "move.gait").removesuffix("F")
            if season:
                require(not home, "home", "a seasonal wander keeps to where it set out")
                seasonal.append(f"new Wander({quote(name)}, {walk}, {radius}, Gate.ANY, GroundRestPlace.ANYWHERE, "
                                f"{ground_season.java(season)})")
                gated.setdefault("wander", f"{key}.starts.season")
                ran.add(name)
                continue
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
                     f"{speed(gait, 'move.gait') if gait else '0F'})"
                     # An animal at its kill sends food, which draws those that eat carrion (#385).
                     f".with(new FoodSignal.Comes({java_sends('food', vocab.signals['food']['range'])}, "
                     f"{java_reactions(plan.get('reactions', {}).get('food', {}))}))")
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
            require(after or set(starts) == {"hunger_above"}, "starts", "expected hunger_above")
            only(b.get("move", {}), ["gait"], "move.")
            gait = b.get("move", {}).get("gait", b["feed"].get("gait"))
            if gait:
                require(b["feed"].get("gait", gait) == gait, "move.gait", "conflicts with feed.gait")
                require(gait in clips[b["feed"]["action"]].get("with", []), "move.gait", "not allowed while feeding")
            if afloat and gait:
                # Held still in the water, so its gait needs a swim speed and it steps nowhere.
                require(plan["profile"]["moves"].get("swim", {}).get(gait, 0) > 0, "feed.gait",
                        "expected a gait of profile.moves.swim")
            step = speed(gait, "move.gait") if gait and not afloat else "0F"
            kept = f"{gate or ', Gate.ANY'}, {positive(b['range'], 'range')}" if "range" in b else gate
            if minutes or season:
                kept = f"{kept or ', Gate.ANY'}{'' if 'range' in b else ', 0'}, {minutes}"
            if season:
                kept += f", {ground_season.java(season)}"
                gated.setdefault("feed", f"{key}.starts.season")
            if near:
                gated.setdefault("feed", f"{key}.starts.place_within")
            if afloat:
                gated.setdefault("feed", f"{key}.starts.in_zone")
            any_season |= not (season or near or after or afloat)
            hunger = -1 if after else starts["hunger_above"]
            value = f"new Feed({action('feed', 'hold', ['gait'])}, {hunger}, {step}, {eaten}{kept}){near}{'.floating()' if afloat else ''}"
            if "home" in b and b["home"] not in wander_homes:
                defer_home()
        elif kind == "rest":
            only(b, common + ["lie", "hold", "wake", "wake_above", "at", "or_ground"])
            require("at" in b or "or_ground" not in b, "or_ground", "needs the place it goes to first (at)")
            place = rest_place(b["at"]) if "at" in b else "GroundRestPlace.ANYWHERE"
            if b.get("or_ground"):
                place += ".orGround()"
            if "at" in b and vocab.places[b["at"]]["zone"] == "burrow":
                deferred.append(f"{name}.at (sleeps visibly at the entrance of a {b['at']}; going inside waits)")
            conditions = nap or rest_tests(starts)
            require(conditions, "starts", "expected tired_above, alone or with (all) or instead of (any) day or night")
            time = conditions.get("time_is", "any").upper()
            # Without wake_above only a hit wakes it (fear 1).
            hurry = str(b.get("wake", "release") == "hurry").lower()
            either = "true, " if "any" in starts else ""
            if "tired_in_time" in conditions:
                either += f"{conditions['tired_in_time']}, "
            # A nap asks no tiredness: its time alone opens it, so it needs "tired above 1 or at its time".
            tired, either = (1.0, "true, ") if nap else (conditions["tired_above"], either)
            value = (f"new Rest({action('lie', 'hold')}, {tired}, Time.{time}, {either}"
                     f"{hurry}, {b.get('wake_above', 1.0)}, {place})")
            if nap:
                routines["nap"] = f".napping({value}, {positive(nap['hunger_below'], 'starts.hunger_below')})"
                ran.add(name)
                continue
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
                hurry = f"new Hurry({quote(hurry)}, {speed(hurry, 'hurry.gait')})"
                # A call to its group reaches further than sight, so a species that calls it may still hurry.
                called = any(c.get("template") == "call" and c.get("sends") == "contact" for c in behaviours.values())
                if sight <= HURRY_BEYOND and not called and hurry_waits(name, b):
                    deferred.append(f"{name}.hurry (from {HURRY_BEYOND} blocks, and it sees its group to {sight})")
            value = (f"new Follow({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, "
                     f"{hurry or 'null'}, {beyond}, {keep}, {sight})")
        else:
            pastimes.append((name, b, starts))
            continue
        if after:
            gated.setdefault("feed", f"{key}.starts.after")
            chained.append((name, after, value))
        elif kind == "feed" and b["source"] == "carrion":
            routines["carrion"] = value
        elif kind == "feed":
            # In plan order, which breaks ties between equal thresholds (GroundPlan.feedFor).
            routines.setdefault(kind, []).append(value)
            ran.add(name)
        else:
            routines[kind] = value
            ran.add(name)

    follows = []
    for name, after, value in chained:
        # Only an action that ends is followed; a pastime is compiled later, so none is followed yet.
        if after in ran and behaviours[after].get("template", "feed") in ("feed", "rest"):
            follows.append(f"new Then({quote(after)}, {value})")
            ran.add(name)
        else:
            deferred.append(f"{name} (starts.after: {after} is no feed or rest that runs)")
    if follows:
        routines["chained"] = f"List.of({', '.join(follows)})"

    why = ""
    from hunt_plan import compile_hunt, hunts_in      # it imports this module
    try:
        hunt = compile_hunt(root, mob)
    except ValueError as error:
        hunt, why = None, f", and its hunt does not run: {error}"
    # Of several feeds the one with the highest threshold comes first (#375), and the routine asks its hunt first.
    hunts = {n: behaviours[n] for n in hunts_in(behaviours)}
    if hunt and hungriest(hunts) <= hungriest({n: b for n, b in behaviours.items() if b.get("template") == "feed"}):
        hunt = None
    if hunt:
        routines["hunt"], unplayed = hunt
        runs = hunts.keys() | {n for n, b in behaviours.items() if b.get("template") in ("eat_kill", "carry")}
        ran |= runs
        # What the hunt's compiler leaves out it names itself, a carry it cannot run too.
        deferred = [d for d in deferred if d not in runs] + unplayed

    from dig_plan import compile_dig      # it imports hunt_plan, which imports this module
    try:
        dig = compile_dig(root, mob)
    except ValueError as error:
        dig = None
        deferred = [d for d in deferred if d != "dig_out"] + [f"dig_out ({str(error).split('behaviour.toml ', 1)[-1]})"]
    if dig:
        # Its dig and the meal at the kill run beside its feeds (#450); a hunter's hunt goes first.
        routines["dig"], unplayed = dig
        runs = {n for n, b in behaviours.items() if b.get("template") in ("dig_out", "eat_kill")}
        ran |= runs
        # The hunt's compiler names a dig diet as waiting; the dig plays it now.
        deferred = [d for d in deferred if d not in runs and d.split(" (", 1)[0] not in runs
                    and not d.endswith("(how = dig waits)")] + unplayed

    compiled = []
    for name, b, starts in pastimes:
        key = f"behaviours.{name}"
        defaults = vocab.templates[b["template"]]["numbers"]
        try:
            compiled.append(pastime(name, b, ran))
            ran.add(name)
            deferred = [d for d in deferred if d != f"{name} (steps)"]    # the hunt's compiler names it as waiting
        except ValueError as error:
            # A pastime is optional: one that cannot run is named, and does not hold back feeding and rest.
            deferred.append(f"{name} ({str(error).split(f'{key}.', 1)[1]})")
    if compiled:
        routines["pastime"] = f"List.of({', '.join(compiled)})"

    fishes = next((n for n, b in behaviours.items() if b.get("template") == "wait_and_strike" and "source" in b), None)
    if fishes:
        try:
            strike = compile_strike(root, mob, stroll)
            # Beside other feeds it is asked before them, so it must start at a higher hunger (#375).
            if "feed" in routines and hungriest({fishes: behaviours[fishes]}) <= hungriest(
                    {n: b for n, b in behaviours.items() if b.get("template") == "feed"}):
                raise ValueError(f"behaviours.{fishes}.starts.hunger_above: must be above its other feeds'")
        except ValueError as error:
            if "feed" not in routines:
                raise
            strike = None
            deferred = [f"{d} ({str(error).split(f'behaviours.{fishes}.', 1)[-1]})" if d == fishes else d
                        for d in deferred]
        if strike:
            routines["strike"] = strike[0]
            deferred.remove(fishes)

    for kind in ("wander", "feed", "rest"):
        if kind == "feed" and kind not in routines and "strike" in routines:
            # Fishing is its only feed (the heron, #450). It takes the feed's place in the plan.
            routines.setdefault("recovery", "null")
            continue
        if kind == "feed" and ("carrion" in routines or "hunt" in routines):
            continue    # carrion may be its only feed (#487), as the hyena's until it hunts, or live prey (#450)
        if kind in gated and (kind not in routines or kind == "feed" and not any_season):
            basic = "plain hunger feed" if kind == "feed" else f"basic {kind}"
            raise ValueError(f"mobs/{mob}/behaviour.toml {gated[kind]}: no {basic} runs while it waits")
        if kind not in routines:
            raise ValueError(f"mobs/{mob}/behaviour.toml: missing {kind} routine{why if kind == 'feed' else ''}")
    if seasonal:
        routines["wanders"] = f"List.of({', '.join(seasonal)})"
    if air:
        routines["air"] = f"List.of({', '.join(air)})"
    tempt = plan.get("owner", {}).get("tempt")
    if tempt:
        routines["tempt"] = f"List.of({', '.join(map(quote, tempt))})"
    tame = plan.get("owner", {}).get("tame", {})
    if tame.get("by", "never") != "never":
        sit = plan["owner"].get("commands", {}).get("sit", {}).get("action")
        # Only a fed one follows: a mount has no command to stay, and one that trusts does not follow.
        greet = plan["owner"].get("greet", {}).get("action")
        shoulder = plan["owner"].get("shoulder", {}).get("action")
        routines["owner"] = (f"new Owner({str(tame['by'] == 'feed').lower()}, {quote(sit) if sit else 'null'}, "
                             f"{quote(greet) if greet else 'null'}, {quote(shoulder) if shoulder else 'null'}, "
                             f"{str(plan['owner'].get('defends_owner', False)).lower()})")
    young = plan["profile"]["young"]
    care = young.get("care", "follow")
    if care == "carried":
        deferred.append("young.care (carried: riding on its parent waits)")
    sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
    follow = f'new Follow("follow_parent", {walk}, null, {YOUNG_BEYOND}, {YOUNG_KEEP}, {sight})' if care == "follow" else "null"
    require("stay_in" not in young or "crossing" in routines, "profile.young.stay_in",
            "expected a cross_water, whose gait the young swim in")
    routines["young"], unread = young_java(young, (young["mass"] / plan["profile"]["mass"]) ** (1 / 3), follow, "Young")
    deferred += unread
    if "feed" in routines:
        routines["feed"] = f"List.of({', '.join(routines['feed'])})"
    else:
        routines["feed"] = routines.pop("strike", "List.of()")
    if "nap" in routines:
        routines["rest"] += routines.pop("nap")
    if "water" in routines:
        swim, wander = routines.pop("water")
        routines["crossing"] = f"{routines.get('crossing', swim)}.wandering({wander})"
    if "winter" in routines:
        name, clip, place, when = routines["winter"]
        # As its rest, it is seen at the entrance (owner, #375), so it lies in the same action.
        clip = clip or next(b["lie"]["action"] for b in behaviours.values() if b.get("template") == "rest")
        routines["winter"] = f"new Hibernate(new Action({quote(name)}, {quote(clip)}, new Duration(1, 1)), {place}, {when})"
    if threat:
        key = "behaviours"
        # The slower flee first: the faster one runs instead of it when both hold (owner, #385).
        flees = sorted(threat.pop("flee", []), key=lambda f: f[0])
        require(len(flees) < 2 or flees[0][0] < flees[1][0] and not flees[1][1], "flee",
                "of two flees one must be faster, and only the slower starts with its group")
        leaps = threat.pop("leap", [])
        require(len(flees) + len(leaps) < 3 and len(leaps) < 2 and (flees or not leaps), "steps",
                "a leap runs instead of the plan's one flee")
        threat.update(zip(("flee", "bolt"), [java for _, _, java in flees] + leaps))
        last = ("bolt", "hide") if "hide" in threat else ("bolt",) if "bolt" in threat else ()
        routines["threats"] = f"new Threats({', '.join(threat.get(k, 'null') for k in THREAT + last)})"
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
    if at_alert and "threats" not in routines:
        deferred += [f"{call} (waits for the threat responses)" for call, _ in at_alert]
        routines["calls"] = [c for c in routines["calls"] if c not in {java for _, java in at_alert}]
    if routines.get("calls"):
        routines["calls"] = f"List.of({', '.join(routines['calls'])})"
    else:
        routines.pop("calls", None)
    if climb:
        routines["climb"] = climb
    if "movement" in plan:
        leap = plan["movement"].get("leap")
        if leap and not climb:
            raise ValueError(f"{folder}/behaviour.toml movement.leap: needs a compiled ground climb")
        crossing = (f"new GroundMovement.Leap({leap['span']}, {leap['rise']}, {leap['ticks']})"
                    if leap else "null")
        feeds = plan["movement"].get("ground_feeds", [])
        if feeds:
            measured = body_heights.eating(mob, feeds)
            for clip in feeds:
                key = f"{folder}/behaviour.toml movement.ground_feeds"
                if not any(n in ran and b.get("feed", {}).get("action") == clip for n, b in behaviours.items()):
                    raise ValueError(f"{key}: {clip!r} needs a compiled ground feed")
                if clip not in measured or measured[clip][0].height > 0.15 or measured[clip][0].ahead <= 0:
                    raise ValueError(f"{key}: {clip!r} needs a measured mouth within 0.15 blocks of the ground ahead")
        ground = f", {java_set(feeds)}" if feeds else ""
        routines["wander"] += f".withMovement(new GroundMovement({crossing}{ground}))"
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


def write_plan(out, mob, routines, package="brutalvanilla.lab.gen"):
    out.parent.mkdir(parents=True, exist_ok=True)
    args = ",\n\t\t\t".join(routines.get(k, "List.of()" if k == "calls" else "null") for k in ("wander", "feed", "rest", "-", "threats", "follow_group")
                                # GroundPlan takes them last, in this order, each only when present or a later one is.
                                + (("recovery", "carrion", "calls", "hunt") if "hunt" in routines else
                                   ("recovery", "carrion", "calls") if "calls" in routines else
                                   ("recovery", "carrion") if "carrion" in routines else
                                   ("recovery",) if "recovery" in routines else ()))
    young = f"\n\t\t\t.with({routines['young']})" if "young" in routines else ""
    # The pastimes, a list, come after the plan.
    migrates = f"\n\t\t\t.withWanders({routines['wanders']})" if "wanders" in routines else ""
    then = f"\n\t\t\t.withChained({routines['chained']})" if "chained" in routines else ""
    wither = f"\n\t\t\t.withPastimes({routines['pastime']})" if "pastime" in routines else ""
    winter = f"\n\t\t\t.with({routines['winter']})" if "winter" in routines else ""
    crossing = f"\n\t\t\t.withCrossing({routines['crossing']})" if "crossing" in routines else ""
    rut = f"\n\t\t\t.with({routines['rut']})" if "rut" in routines else ""
    modes = f"\n\t\t\t.with({routines['modes']})" if "modes" in routines else ""
    dig = f"\n\t\t\t.with({routines['dig']})" if "dig" in routines else ""
    fishing = f"\n\t\t\t.with({routines['strike']})" if "strike" in routines else ""
    tempt = f"\n\t\t\t.tempting({routines['tempt']})" if "tempt" in routines else ""
    owner = f"\n\t\t\t.owned({routines['owner']})" if "owner" in routines else ""
    rival = ("import brutalvanilla.kit.RutDriver;\nimport brutalvanilla.kit.RutEncounter;\n"
             "import brutalvanilla.kit.RutEncounter.Other;\nimport brutalvanilla.kit.RutEncounter.Role;\n"
             "import brutalvanilla.kit.RutEncounter.Slot;\nimport brutalvanilla.kit.RutEncounter.Starts;\n"
             "import brutalvanilla.kit.RutEncounter.Step;\nimport brutalvanilla.kit.RutEncounter.Until;\n" if rut else "")
    flying = f"\n\t\t\t.flying({routines['air']})" if "air" in routines else ""
    escape = "import brutalvanilla.kit.AirEscape;\n" if "air" in routines else ""
    scavenger = "import brutalvanilla.kit.FoodSignal;\nimport brutalvanilla.kit.PredatorFeed;\n" if "carrion" in routines else ""
    climbs = f"\n\t\t\t.with({routines['climb']})" if "climb" in routines else ""
    own = f"\n\t\t\t.stepping({routines['steps']})" if "steps" in routines else ""
    caller = call_plan.imports(routines.get("calls", "")) if "calls" in routines or scavenger else ""
    starts = "import brutalvanilla.kit.ThreatStart;\n" if "ThreatStart" in args else ""
    starts = ("import brutalvanilla.kit.StrikeFeed;\n" if "StrikeFeed" in args + fishing else "") + starts
    hunter = "".join(f"import brutalvanilla.kit.{name};\n" for name in sorted(
        ({"FlightDriver.Gait", "HuntRoutine", "HuntRoutine.*"} if "hunt" in routines else set())
        | ({"DigOut", "FlightDriver.Gait", "HuntRoutine"} if "dig" in routines else set())))
    out.write_text(f"""// Generated by tools/ground_plan.py from mobs/{mob}/behaviour.toml.
package {package};

{escape}{"import brutalvanilla.kit.ChangeMode;" + chr(10) if modes else ""}{'import brutalvanilla.kit.GroundClimb;' + chr(10) if climbs else ''}import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundFood;
{"import brutalvanilla.kit.GroundMovement;" + chr(10) if ".withMovement(" in args else ""}import brutalvanilla.kit.GroundPastimes;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.*;
import brutalvanilla.kit.GroundRefuge;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundRestPlace;
{'import brutalvanilla.kit.PlanSteps;' + chr(10) if own else ''}{rival}{hunter}{scavenger}{caller}{starts}import java.util.List;
{"import java.util.Map;" + chr(10) if caller or rut or "hunt" in routines else ""}import java.util.Set;

public final class {out.stem} {{
\tpublic static final GroundPlan PLAN = new GroundPlan(
\t\t\t{args}){young}{wither}{migrates}{then}{climbs}{winter}{crossing}{rut}{modes}{flying}{own}{dig}{fishing}{tempt}{owner};
}}
""", encoding="utf-8")


if __name__ == "__main__":
    main()
