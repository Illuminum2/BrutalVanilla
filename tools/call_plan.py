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


def compile_call(plan, vocab, behaviours, name, b):
    """The Java Call, the starts it leaves waiting and whether it needs the plan's alert. Raises ValueError with the key
    after `behaviours.<name>.` for one that cannot run."""
    quote = json.dumps

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"behaviours.{name}.{field}: {message}")

    for table, allowed, prefix in ((b, ["template", "starts", "call", "sends", "state"], ""),
                                   (b["call"], ["action", "gait"], "call.")):    # a gesture: the kit cannot play one yet
        for field in sorted(table.keys() - set(allowed)):
            require(False, prefix + field, "not supported by the solitary ground routine")
    gate, rest = ground_season.split(b.get("starts", {}), plan.get("seasons", {}))
    when, rest = ground_time.split(rest)
    waits, drives, forms = [], {}, None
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
    require(drives, "starts", "expected now_and_then, urge_above or company_above, with season, time_is and sex_is")
    minutes = drives.get("now_and_then", 0)
    require("now_and_then" not in drives or 0 < minutes < math.inf, "starts.now_and_then", "expected a positive number")
    if "company_above" in drives:
        # Without a group to stay with, it is never away from it.
        require(any(o.get("template") == "follow_group" for o in behaviours.values())
                and plan["profile"]["social"]["form"] != "alone", "starts.company_above", "needs a follow_group")
    clip, sends = b["call"]["action"], b.get("sends", "")
    require(sends in vocab.signals, "sends", "expected a signal")
    # The sound the plan gives this clip and signal, else any it gives the signal, else the signal's own range.
    sounds = [(s.get("clip") == clip, s.get("loud", vocab.sounds[kind]["loud"])) for kind, s in plan.get("sounds", {}).items()
              if s.get("signal", vocab.sounds[kind].get("signal")) == sends]
    signal = vocab.signals[sends]
    reach = LOUD[max(sounds, key=lambda s: s[0])[1]] if sounds else signal["range"]
    channels = signal["channel"] if isinstance(signal["channel"], list) else [signal["channel"]]
    reactions = ", ".join(f"Relation.{k.upper()}, {quote(v)}" for k, v in sorted(signal["reactions"].items()))
    java = (f"new Call({quote(name)}, {quote(clip)}, {minutes}, {ground_time.java(when)}, new Sends({quote(sends)}, "
            f"Set.of({', '.join(f'Channel.{c.upper()}' for c in channels)}), {reach}, Map.of({reactions})))")
    if gate or forms is not None or set(drives) - {"now_and_then"}:
        java += (f".only(new Only({ground_season.java(gate)}, "
                 f"Set.of({', '.join(quote(f) for f in sorted(forms or ()))}), "
                 f"{drives.get('urge_above', -1)}, {drives.get('company_above', 1)}))")
    return java, waits, False


def imports(calls):
    """The imports the written calls need."""
    names = ["GroundCalls.Call", "GroundCalls.Sends", "SignalDelivery.Channel", "SignalDelivery.Relation"]
    names += [f"GroundCalls.{n}" for n in ("Only",) if f"new {n}(" in calls]
    return "".join(f"import brutalvanilla.kit.{n};\n" for n in names)
