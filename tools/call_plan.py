"""Compile a ground call for GroundCalls (#385): now and then, at a drive (company, urge) or during an alert.

Used by ground_plan.py; `python3 tools/ground_plan.py donkey` shows what compiles and what is deferred.
compile_swim_call is the swimmers' (tools/swim_plan.py): the same Call for a SwimCalls.Own.
"""
import json
import math

import behaviour_check as bc
import ground_season
import ground_time
from rut_plan import state_waits

LOUD = {"quiet": 8, "normal": 16, "loud": 32, "far": 64}
# The starts that make a call due on their own; sex_is and form_is only say who may make it.
DRIVES = ("now_and_then", "urge_above", "company_above")


def compile_call(plan, vocab, behaviours, name, b, java_sends):
    """Its Java Calls, each with whether it needs the plan's alert, and what of it waits. One that comes both
    on its own and at an alarm is two calls. Raises ValueError with the key after `behaviours.<name>.` for one that
    cannot run."""
    quote = json.dumps

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"behaviours.{name}.{field}: {message}")

    for table, allowed, prefix in ((b, ["template", "starts", "call", "sends", "state"], ""),
                                   (b["call"], ["action", "gait", "gesture"], "call.")):
        for field in sorted(table.keys() - set(allowed)):
            require(False, prefix + field, "not supported by the solitary ground routine")
    gate, rest = ground_season.split(b.get("starts", {}), plan.get("seasons", {}))
    when, rest = ground_time.split(rest)
    waits, drives, forms, on_alarm = state_waits(name, b), {}, None, False
    if "gait" in b["call"]:
        waits.append(f"{name}.call.gait (it stands to call)")
    gesture = "gesture" in b["call"]
    alert, rest = at_alert(behaviours, rest, require, gesture)
    # A gesture is only played over what answers a threat.
    require(alert or not gesture, "call.gesture", "only a call during an alert plays a gesture")
    # The alert does not ask the clock.
    require(not (alert and when), "starts", "a call during an alert cannot wait for a time of day")
    if set(rest) == {"any"}:
        # Of several ways to start, those that can be told run; the others are named.
        for way in rest["any"]:
            if set(way) in ({"now_and_then"}, {"company_above"}):
                drives.update(way)
            elif way == {"signal": "alarm"} and not (when or gate) and any(
                    o.get("template") == "alert" for o in behaviours.values()):
                on_alarm = True
            else:
                waits += [f"{name}.starts.{k} (only now_and_then or company_above starts it)" for k in way]
    else:
        for test in rest.get("all", [rest]) if rest else []:
            for k, v in test.items():
                require(k in (*DRIVES, "sex_is", "form_is") and k not in drives, "starts",
                        "expected now_and_then, urge_above or company_above, with season, time_is and sex_is")
                if k in DRIVES:
                    drives[k] = v
                else:
                    found = bc.forms_of_sex(plan["profile"], v) if k == "sex_is" else {v}
                    require(found, "starts.sex_is", f"no form is {v}")
                    forms = found if forms is None else forms & found
    require(drives or alert, "starts", "expected now_and_then, urge_above or company_above, with season, time_is and sex_is")
    minutes = drives.get("now_and_then", 0)
    require("now_and_then" not in drives or 0 < minutes < math.inf, "starts.now_and_then", "expected a positive number")
    if "company_above" in drives:
        # Without a group to stay with, it is never away from it.
        require(any(o.get("template") == "follow_group" for o in behaviours.values())
                and plan["profile"]["social"]["form"] != "alone", "starts.company_above", "needs a follow_group")
    clip, sends = b["call"]["gesture" if gesture else "action"], b.get("sends", "")
    require(not sends or sends in vocab.signals, "sends", "expected a signal")
    # The sound the plan gives this clip and signal, else any it gives the signal, else the signal's own range.
    sounds = [(s.get("clip") == clip, s.get("loud", vocab.sounds[kind]["loud"])) for kind, s in plan.get("sounds", {}).items()
              if s.get("signal", vocab.sounds[kind].get("signal")) == sends]
    told = "Sends.NOTHING"      # a sound for the player only
    if sends:
        told = java_sends(sends, LOUD[max(sounds, key=lambda s: s[0])[1]] if sounds else vocab.signals[sends]["range"])
    java = f"new Call({quote(name)}, {quote(clip)}, {minutes}, {ground_time.java(when)}, {told})"
    if gate or forms is not None or set(drives) - {"now_and_then"}:
        java += (f".only(new Only({ground_season.java(gate)}, "
                 f"Set.of({', '.join(quote(f) for f in sorted(forms or ()))}), "
                 f"{drives.get('urge_above', -1)}, {drives.get('company_above', 1)}))")
    if alert:
        return [(f"{java}.at({alert}){'.asGesture()' if gesture else ''}", True)], waits
    if on_alarm:
        # Only the alarm makes this one: no threat is within 0 blocks.
        return [(java, False), (f"new Call({quote(name)}, {quote(clip)}, 0, Gate.ANY, {told})"
                                ".at(new AtAlert(0, null, true, false))", True)], waits
    return [(java, False)], waits


def compile_swim_call(plan, vocab, name, b):
    """(the Java SwimCalls.Own, what of it waits). Raises ValueError, as "field: why", for a call that
    cannot run at all."""
    def require(ok, field, why):
        if not ok:
            raise ValueError(f"{field}: {why}")

    require(set(b) <= {"template", "starts", "call", "sends", "state"}, "starts", "a key the swim routine does not play")
    require(set(b.get("call", {})) == {"action"}, "call", "expected a clip of its own")
    clip, sends = b["call"]["action"], b.get("sends", "")
    require(sends in vocab.signals, "sends", "expected a signal")
    when, tests = ground_time.split(b.get("starts", {}))
    forms, rest = set(), []
    for test in tests["all"] if set(tests) == {"all"} else [tests]:
        if set(test) == {"sex_is"}:
            forms = bc.forms_of_sex(plan["profile"], test["sex_is"])
            require(forms, "starts.sex_is", f"no form is {test['sex_is']}")
        elif test != {"idle": True}:    # a swimmer calls only when free anyway
            rest.append(test)
    # One test or one choice of them: of an `all` none may be dropped, of an `any` the ones it can tell run.
    require(len(rest) == 1, "starts", "expected one of now_and_then or a signal, alone or with idle and sex_is")
    minutes, heard, waits, only = 0, None, state_waits(name, b), ""
    for way in rest[0]["any"] if set(rest[0]) == {"any"} else rest:
        if set(way) == {"now_and_then"}:
            minutes = way["now_and_then"]
        elif way == {"signal": "threat"}:
            heard = "threat"
        elif sorted(k for t in way.get("all", []) for k in t) == ["season", "urge_above"]:
            gate, urge = ground_season.split(way, plan.get("seasons", {}))
            require(0 <= urge["urge_above"] < 1, "starts.urge_above", "expected 0 to below 1")
            only = f".only(new GroundCalls.Only({ground_season.java(gate)}, Set.of(), {urge['urge_above']}, 1))"
        else:
            keys = [k for t in way.get("all", [way]) for k in t]
            waits.append(f"{name}.starts.{' and '.join(keys)}"
                         + (" (an urge needs its season)" if "urge_above" in keys else ""))
    require(minutes > 0 or heard or only, "starts", "expected now_and_then, an urge in its season or a signal it hears")
    # GroundCalls.Only would hold back the call now and then as well.
    require(not (minutes and only), "starts", "an urge has its own pace")
    # The sound the plan gives this clip and signal, else any it gives the signal, else the signal's own range.
    sounds = [(s.get("clip") == clip, s.get("loud", vocab.sounds[kind]["loud"])) for kind, s in plan.get("sounds", {}).items()
              if s.get("signal", vocab.sounds[kind].get("signal")) == sends]
    signal = vocab.signals[sends]
    reach = LOUD[max(sounds, key=lambda s: s[0])[1]] if sounds else signal["range"]
    channels = signal["channel"] if isinstance(signal["channel"], list) else [signal["channel"]]
    quote = json.dumps
    reactions = ", ".join(f"SignalDelivery.Relation.{k.upper()}, {quote(v)}" for k, v in sorted(signal["reactions"].items()))
    java = (f"new SwimCalls.Own(new GroundCalls.Call({quote(name)}, {quote(clip)}, {minutes}, {ground_time.java(when)}, "
            f"new GroundCalls.Sends({quote(sends)}, "
            f"Set.of({', '.join(f'SignalDelivery.Channel.{c.upper()}' for c in channels)}), {reach}, Map.of({reactions}))){only}, "
            f"Set.of({', '.join(map(quote, sorted(forms)))}), {quote(heard) if heard else 'null'})")
    return java, waits


def at_alert(behaviours, rest, require, gesture):
    """The Java AtAlert of a call made while it answers a threat and the starts left, or None and `rest` unchanged."""
    tests = rest.get("all", [rest]) if rest else []
    merged = {k: v for test in tests for k, v in test.items()}
    if set(merged) <= {"in_zone", "any"} and "any" in merged:
        ways = {k: v for way in merged["any"] for k, v in way.items()}
        if set(ways) not in ({"threat_within", "signal"}, {"threat_within", "group_state"}):
            return None, rest
        require(ways.get("signal", "alarm") == "alarm", "starts.signal", "only an alarm starts a call")
        require(merged.get("in_zone", "water") == "water", "starts.in_zone", "only water can be told")
        group = ""
        if "group_state" in ways:
            require(ways["group_state"] == "fleeing", "starts.group_state", "only fleeing can be told")
            # By then it runs with its group, over which only a gesture plays.
            require(gesture, "starts.group_state", "only a gesture calls while the group flees")
            # The routine sees its group's flights only for a flee that starts with them.
            require(any({"group_state": "fleeing"} in o.get("starts", {}).get("any", [])
                        for o in behaviours.values() if o.get("template") == "flee"),
                    "starts.group_state", "needs a flee that starts with its group")
            group = ".orWithGroup()"
        water = "true" if "in_zone" in merged else "false"
        return f"new AtAlert({ways['threat_within']}, null, {str('signal' in ways).lower()}, {water}){group}", {}
    if set(merged) != {"threat_within", "after"}:
        return None, rest
    require(not gesture, "starts.after", "a gesture does not wait for the freeze")
    after = behaviours.get(merged["after"], {})
    require(after.get("template") == "alert", "starts.after", "expected the plan's alert")
    # The kit cannot play it over the alert's own action.
    require("watch" not in after, "starts.after", f"{merged['after']} plays an action while it watches")
    # The freeze of the alert's hold ends; the response itself lasts until the threat is gone.
    hold = after.get("hold")
    require(isinstance(hold, list) and len(hold) == 2 and 0 < hold[0] <= hold[1], "starts.after",
            f"{merged['after']} has no hold that could end")
    duration = f"new Duration({round(hold[0] * 20)}, {round(hold[1] * 20)})"
    return f"new AtAlert({merged['threat_within']}, {duration}, false, false)", {}


def imports(calls):
    """The imports the written calls need."""
    names = ["GroundCalls.Call", "GroundCalls.Sends", "SignalDelivery.Channel", "SignalDelivery.Relation"]
    names += [f"GroundCalls.{n}" for n in ("Only", "AtAlert") if f"new {n}(" in calls]
    return "".join(f"import brutalvanilla.kit.{n};\n" for n in names)
