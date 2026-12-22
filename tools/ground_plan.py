"""Compile the solitary ground routines of a checked plan for the game kit.

    python3 tools/ground_plan.py bison [output.java]

With no output path, show the playable subset and what is still deferred.
"""
import json
import math
import sys
from pathlib import Path

import behaviour_check as bc
import ground_time
import threat_start

THREAT = ("alert", "warn", "defend", "flee")
# The zones a ground gait walks in (style/places.toml); the routine waits out water and never climbs, digs or flies.
WALKED = {"ground", "cliff"}
# Where it may rest: in the lab it sleeps visibly at a marked burrow or den entrance, for the burrow zone (owner, #375).
# At a roost it starts on it and sleeps off the ground, in the perch zone (owner, #375); it never flies there.
RESTED = WALKED | {"burrow", "perch"}
FLEE_KEYS = {"template", "starts", "move", "distance", "time", "sends"}
# A feed, or a second rest or wander, that waits for one of these is deferred while a basic one runs (owner, #375).
GATES = {"season", "time_is", "after"}


def feed_gates(starts):
    """What only a feed may wait for (owner, #385 and #375): now_and_then, or being in the water; no other zone."""
    out = {"now_and_then"} & set(tests_in(starts))
    return out | {"in_zone"} if {"in_zone": "water"} in starts.get("all", [starts]) else out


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
    itself (any); None if it needs anything else."""
    either = set(starts) == {"any"}
    if "all" in starts and set(starts) != {"all"}:
        return None
    tests = starts["any"] if either else starts.get("all", [starts])
    found = {k: v for t in tests for k, v in t.items()}
    basic = ("tired_above" in found and set(found) <= {"tired_above", "time_is"}
             and found.get("time_is", "night") in ("day", "night") and len(found) == sum(map(len, tests))
             and (not either or len(tests) == len(found) == 2))
    return found if basic else None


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


def threat_blockers(behaviours):
    """Why the routine cannot run a plan's threat responses, each naming its key; none if it can."""
    flees = [n for n, b in behaviours.items() if b.get("template") == "flee"]
    out = [f"at most two flees run, not {' and '.join(flees)}"] if len(flees) > 2 else []
    for name in flees:
        out += [f"{name}.{key}" for key in sorted(behaviours[name].keys() - FLEE_KEYS)]
    for name, b in behaviours.items():
        if b.get("template") in threat_start.PLAIN or threat_steps(b):
            own, group, unknown, _ = threat_start.split(b.get("starts", {}))
            unknown |= {"after"} & {k for tests in own for k, v, _ in tests
                                    if k == "after" and behaviours[v].get("template") != "alert"}
            unknown |= {"group_state"} if group and threat_steps(b) else set()
            out += [f"{name}.starts.{key}" for key in sorted(unknown)]
    if flees and not any(b.get("template") == "alert" for b in behaviours.values()):
        out.append("flee without an alert")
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
    quote = json.dumps
    behaviours = bc.merged_behaviours(plan, vocab)
    # Threat responses run together or not at all: a flee the routine cannot run defers the alert that hands over to it.
    # A call at a threat only adds its sound, so it is deferred on its own.
    threats = {n for n, b in behaviours.items() if b.get("template") in THREAT or b.get("template") != "call" and any(
        vocab.conditions.get(t, {}).get("group") == "threat" for t in tests_in(b.get("starts", {})))}
    waits = sorted({behaviours[n].get("template", n) for n in threats if not threat_steps(behaviours[n])} - set(THREAT)) + threat_blockers(behaviours)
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

    def rest_place(place):
        zone = vocab.places[place]["zone"]
        require(zone in RESTED, "at", f"{place} is in {zone}, where the ground routine never goes")
        require(zone in reach, "at", f"{place} is in {zone}, not one of its zones (profile.zones)")
        return f"new GroundRestPlace({quote(place)}, {quote(zone)})"

    def defer_home():
        if "home" in b:
            deferred.append(f"{name}.home (going back to its {b['home']} waits; wander only keeps near its spawn point)")

    def speed(gait, field):
        value = plan["profile"]["moves"].get("ground", {}).get(gait, 0)
        require(math.isfinite(value) and value > 0, field, f"{gait} needs a positive profile.moves.ground speed")
        return f"{value}F"

    def threat_starts(kind, reach):
        """A warn's, defend's or flee's starts: what it tests itself, the ThreatStart the kit's default does not cover
        (else None), and the group_state that starts it. `reach`: the blocks a start without a distance or hit has."""
        own, group, _, unheard = threat_start.split(starts)
        deferred.extend(f"{name}.starts.{signal} (nothing sends it yet)" for signal in unheard)
        wrong = threat_start.check(own)
        require(not wrong, *(f"starts.{wrong}".split(": ", 1) if wrong else ("", "")))
        require(own, "starts", "nothing the routine senses starts it")
        custom = None if threat_start.is_plain(kind, own) else threat_start.java(own, plan["profile"]["mass"])
        return own, custom, group, threat_start.largest(own, "threat_within", reach), round(threat_start.largest(own, "hurt") * 20)

    watched = [threat_start.largest(threat_start.split(b.get("starts", {}))[0], "threat_within")
               for b in behaviours.values() if b.get("template") == "alert"]
    for name, b in behaviours.items():
        key = f"behaviours.{name}"
        kind = b.get("template")
        steps = threat_steps(b)
        if steps and name in threats and run_threats:
            kind, clip, rest = steps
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
                only(b, common + ["display", "hold", "sends"])
                _, custom, group, within, _ = threat_starts(kind, *watched)
                require(not group, "starts.group_state", "only a flee starts with its group")
                require("action" in b["display"], "display", "only an action display is supported")
                threat[kind] = f"new Warn({action('display', 'hold')}, {within}{f', {custom}' if custom else ''})"
            elif kind == "flee":
                _, custom, shown, within, hurt = threat_starts(kind, *watched)
                sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
                group = f", {quote(shown)}, {sight}" if shown else ", null, 0" if custom else ""
                only(b["move"], ["gait"], "move.")
                gait = b["move"]["gait"]
                distance = positive(b.get("distance", defaults["distance"]), "distance")
                # Else a flight would end where it starts, and start again at once.
                require(distance >= within, "distance", f"must not be less than starts.threat_within ({within})")
                sends = b.get("sends", "")
                require(sends in ("alarm", ""), "sends", "only alarm can be sent")
                threat.setdefault(kind, []).append((plan["profile"]["moves"]["ground"].get(gait, 0), shown, (
                    f"new Flee(new GroundFlee.Plan({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, "
                    f"{within}, {hurt}, {distance}, {duration('time')}), {str(sends == 'alarm').lower()}{group}"
                    f"{f', {custom}' if custom else ''})")))
            else:
                only(b, common + ["move", "strike", "ends", "give_up_beyond", "bluff"])
                bluff = b.get("bluff", 0)
                own, custom, group, _, hurt = threat_starts(kind, 0)
                require(not group, "starts.group_state", "only a flee starts with its group")
                ends = any_of(b.get("ends", {"beyond": b.get("give_up_beyond", defaults["give_up_beyond"])}),
                              ["beyond"], "ends")
                beyond = positive(ends.get("beyond"), "ends.beyond")
                only(b["move"], ["gait"], "move.")
                only(b["strike"], ["action", "gait"], "strike.")
                strike = b["strike"]["action"]
                require(clips[strike].get("play") == "action", "strike.action", f"{strike} is not an action")
                if "gait" in b["strike"]:
                    deferred.append(f"{name}.strike.gait (it stops to strike)")
                charge = f"{quote(name)}, {quote(strike)}, {speed(b['move']['gait'], 'move.gait')}"
                if custom:
                    threat[kind] = f"new Defend({charge}, {hurt}, {beyond}, {bluff}, {custom})"
                else:
                    found = {k: v for tests in own for k, v, _ in tests}
                    stays = round(found["threat_stays"] * 20) if "threat_stays" in found else "Integer.MAX_VALUE"
                    threat[kind] = f"new Defend({charge}, {stays}, {hurt}, {beyond}{f', {bluff}' if bluff else ''})"
            continue
        if kind == "follow_group" and plan["profile"].get("social", {}).get("form") == "alone":
            # A plan that lives alone but inherits follow_group from its archetype has no group to follow (#327).
            deferred.append(f"{name} (social.form is alone)")
            continue
        if kind not in ("wander", "feed", "rest", "pastime", "follow_group"):
            deferred.append(name)
            continue
        starts = b.get("starts", {})
        second = kind in ("rest", "wander") and sum(o.get("template") == kind for o in behaviours.values()) > 1
        when = None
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
        gates = sorted(gates | feed_gates(starts) if kind == "feed" else gates)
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
            value = f"new Wander({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, {radius}{gate})"
            defer_home()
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
            require(set(starts) == {"hunger_above"}, "starts", "expected hunger_above")
            only(b.get("move", {}), ["gait"], "move.")
            gait = b.get("move", {}).get("gait", b["feed"].get("gait"))
            if gait:
                require(b["feed"].get("gait", gait) == gait, "move.gait", "conflicts with feed.gait")
                require(gait in clips[b["feed"]["action"]].get("with", []), "move.gait", "not allowed while feeding")
            step = speed(gait, "move.gait") if gait else "0F"
            value = f"new Feed({action('feed', 'hold', ['gait'])}, {starts['hunger_above']}, {step}, {eaten}{gate})"
            defer_home()
            if "range" in b:
                blocks = positive(b["range"], "range")
                deferred.append(f"{name}.range (feeds where it stands; keeping within {blocks} blocks of home waits)")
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
            try:
                only(b, common + ["act", "hold"])
                tests = starts.get("all", [])
                require(set(starts) == {"all"} and len(tests) == 2 and {"idle": True} in tests,
                        "starts", "expected idle and now_and_then")
                minutes = next((t["now_and_then"] for t in tests if set(t) == {"now_and_then"}), 0)
                require(minutes > 0 and math.isfinite(minutes), "starts.now_and_then", "expected positive minutes")
                value = f"new Pastime({action('act', 'hold')}, {minutes})"
            except ValueError as error:
                # A pastime is optional: one that cannot run is named, and does not hold back feeding and rest.
                deferred.append(f"{name} ({str(error).split(f'{key}.', 1)[1]})")
                continue
        if kind == "feed" and b["source"] == "carrion":
            routines["carrion"] = value
        elif kind == "feed":
            # In plan order, which breaks ties between equal thresholds (GroundPlan.feedFor).
            routines.setdefault(kind, []).append(value)
        else:
            routines[kind] = value

    for kind in ("wander", "feed", "rest"):
        if kind == "feed" and "carrion" in routines:
            continue    # carrion may be its only feed (#487), as the hyena's until it hunts
        if kind not in routines and kind in gated:
            basic = "plain hunger feed" if kind == "feed" else f"basic {kind}"
            raise ValueError(f"mobs/{mob}/behaviour.toml {gated[kind]}: no {basic} runs while it waits")
        if kind not in routines:
            raise ValueError(f"mobs/{mob}/behaviour.toml: missing {kind} routine")
    routines["feed"] = f"List.of({', '.join(routines.get('feed', []))})"
    if threat:
        key = "behaviours"
        require("alert" in threat, "alert", "warn and defend need an alert")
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
    args = ",\n\t\t\t".join(routines.get(k, "null") for k in ("wander", "feed", "rest", "pastime", "threats", "follow_group")
                                # GroundPlan takes them last, in this order, each only when present or a later one is.
                                + (("recovery", "carrion") if "carrion" in routines else
                                   ("recovery",) if "recovery" in routines else ()))
    scavenger = "import brutalvanilla.kit.PredatorFeed;\n" if "carrion" in routines else ""
    starts = "import brutalvanilla.kit.ThreatStart;\n" if "ThreatStart" in args else ""
    out.write_text(f"""// Generated by tools/ground_plan.py from mobs/{mob}/behaviour.toml.
package brutalvanilla.lab.gen;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.*;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundRestPlace;
{scavenger}{starts}import java.util.List;
import java.util.Set;

public final class {out.stem} {{
\tpublic static final GroundPlan PLAN = new GroundPlan(
\t\t\t{args});
}}
""", encoding="utf-8")


if __name__ == "__main__":
    main()
