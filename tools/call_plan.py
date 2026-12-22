"""A swimmer's `call` for SwimRoutine (#385): the ground compiler's Call, the forms that make it and the signal that
starts it. Used by tools/swim_plan.py; the Java is a SwimCalls.Own."""
import json

import behaviour_check as bc
import ground_time
from ground_plan import LOUD


def compile_call(plan, vocab, name, b):
    """(the Java SwimCalls.Own, the parts of its starts that wait). Raises ValueError, as "field: why", for a call that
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
    minutes, heard, waits = 0, None, []
    for way in rest[0]["any"] if set(rest[0]) == {"any"} else rest:
        if set(way) == {"now_and_then"}:
            minutes = way["now_and_then"]
        elif way == {"signal": "threat"}:
            heard = "threat"
            waits.append(f"{name}.starts.signal threat (nothing sends it yet)")
        else:
            keys = [k for t in way.get("all", [way]) for k in t]
            waits.append(f"{name}.starts.{' and '.join(keys)}"
                         + (" (nothing tracks its urge)" if "urge_above" in keys else ""))
    require(minutes > 0 or heard, "starts", "expected now_and_then or a signal it hears")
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
            f"Set.of({', '.join(f'SignalDelivery.Channel.{c.upper()}' for c in channels)}), {reach}, Map.of({reactions}))), "
            f"Set.of({', '.join(map(quote, sorted(forms)))}), {quote(heard) if heard else 'null'})")
    return java, waits
