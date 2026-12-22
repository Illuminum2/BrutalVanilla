"""Compile a ground call for GroundCalls (#385): now and then, at a drive (company, urge) or during an alert.

Used by ground_plan.py; `python3 tools/ground_plan.py donkey` shows what compiles and what is deferred.
"""
import json
import math

import behaviour_check as bc
import ground_season
import ground_time

LOUD = {"quiet": 8, "normal": 16, "loud": 32, "far": 64}
# The starts that make a call due on their own; sex_is and form_is only say who may make it.
DRIVES = ("now_and_then", "urge_above", "company_above")


def compile_call(plan, vocab, behaviours, name, b, java_sends):
    """The Java Call, the starts it leaves waiting and whether it needs the plan's alert. Raises ValueError with the key
    after `behaviours.<name>.` for one that cannot run."""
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
    waits, drives, forms = [], {}, None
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
    require(sends in vocab.signals, "sends", "expected a signal")
    # The sound the plan gives this clip and signal, else any it gives the signal, else the signal's own range.
    sounds = [(s.get("clip") == clip, s.get("loud", vocab.sounds[kind]["loud"])) for kind, s in plan.get("sounds", {}).items()
              if s.get("signal", vocab.sounds[kind].get("signal")) == sends]
    reach = LOUD[max(sounds, key=lambda s: s[0])[1]] if sounds else vocab.signals[sends]["range"]
    java = f"new Call({quote(name)}, {quote(clip)}, {minutes}, {ground_time.java(when)}, {java_sends(sends, reach)})"
    if gate or forms is not None or set(drives) - {"now_and_then"}:
        java += (f".only(new Only({ground_season.java(gate)}, "
                 f"Set.of({', '.join(quote(f) for f in sorted(forms or ()))}), "
                 f"{drives.get('urge_above', -1)}, {drives.get('company_above', 1)}))")
    return java + (f".at({alert})" if alert else "") + (".asGesture()" if gesture else ""), waits, bool(alert)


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
