"""Compile a pastime's starts into the kit's GroundPastimes conditions, for ground_plan.py and swim_plan.py."""
import json
import math

import behaviour_check as bc
import ground_time


def condition(starts, ran, require, sight=None, swims=False, profile=None, prey=False, left_out=None):
    """(the Java condition, its now_and_then in minutes or 0). `ran` names the behaviours that run, for `after`;
    `require(ok, field, message)` refuses by key what the runtime cannot judge. `sight`: the
    blocks it sees its group in, None where the driver does not watch the group. `swims`: a swimmer's, whose driver
    tells land from water. `profile`: the plan's, for sex_is and form_is, None where the driver does not know its
    animal's form. `prey`: a hunt runs that senses prey, for `not prey_within`. `left_out`: a list that takes each
    behaviour an `any` waits for `after` that does not run, where another of its tests can still hold; None refuses it."""
    paced = []

    def positive(value, field):
        require(isinstance(value, (int, float)) and 0 < value < math.inf, field, "expected a positive number")
        return value

    def cond(c, field="starts"):
        if set(c) in ({"any"}, {"all"}):
            kind = next(iter(c))
            require(c[kind], field, f"{kind} needs a test")
            tests = c[kind]
            never = [t for t in tests if set(t) == {"after"} and t["after"] not in ran]
            if kind == "any" and left_out is not None and len(never) < len(tests):
                left_out.extend(t["after"] for t in never)
                tests = [t for t in tests if t not in never]
            return f"new GroundPastimes.{kind.title()}(List.of({', '.join(cond(t, field) for t in tests)}))"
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
        if test in ("hunger_above", "hunger_below", "tired_above"):
            return f"new GroundPastimes.{test.title().replace('_', '')}({value})"
        if test == "after":
            require(value in ran, field, f"{value} does not run, so it never just ended")
            return f"new GroundPastimes.After({json.dumps(value)})"
        if test == "place_within":
            return f"new GroundPastimes.Near({json.dumps(value['place'])}, {positive(value['blocks'], field)})"
        if test == "not" and value == {"in_zone": "water"} and swims:
            return "new GroundPastimes.OnLand()"
        if test == "not" and set(value) == {"prey_within"} and prey:
            return f"new GroundPastimes.NoPrey({positive(value['prey_within'], field)})"
        if test in ("sex_is", "form_is") and profile:
            # Both are a set of the forms it may be: "main", a card form or "young" (AnimatedMob.form()).
            known = {"main", "young"} | set(profile.get("forms", {}))
            forms = bc.forms_of_sex(profile, value) if test == "sex_is" else {value} & known
            require(forms, field, f"no form is {value}")
            return f"new GroundPastimes.FormIs(Set.of({', '.join(json.dumps(f) for f in sorted(forms))}))"
        if test == "none_running" and sight:
            return f"new GroundPastimes.NoneRunning({json.dumps(value)}, {sight})"
        if test == "group_state" and value == "feeding" and sight:
            return f"new GroundPastimes.GroupFeeds({sight})"
        require(False, field, "not supported by the solitary ground routine")

    java = cond(starts)
    return java, paced[0] if paced else 0
