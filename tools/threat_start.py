"""Compile a threat response's starts into the kit's ThreatStart (#385).

    python3 tools/threat_start.py common_ostrich

Shows each threat response's Java expression, or the test it waits for.
"""
import json
import math
import sys

import behaviour_check as bc

# The tests ThreatStart has: its factory, and what the argument becomes. threat_heavier compares with the mob's own mass.
TESTS = {
    "threat_within": ("within", lambda v, mass: v),
    "hurt": ("hurt", lambda v, mass: round(v * 20)),
    "threat_stays": ("stays", lambda v, mass: round(v * 20)),
    "threat_heavier": ("heavier", lambda v, mass: mass),
    "threat_aerial": ("aerial", lambda v, mass: ""),
    "with_young": ("withYoung", lambda v, mass: ""),
    "fear_above": ("fearAbove", lambda v, mass: v),
    "group_beyond": ("groupBeyond", lambda v, mass: v),
    "after": ("alerted", lambda v, mass: ""),    # only after its alert; ground_plan.threat_blockers refuses any other
    "signal": ("distress", lambda v, mass: ""),  # only distress is sent for it (split)
    "in_zone": ("inWater", lambda v, mass: ""),  # water only, which the game shows; any other zone waits (split)
    "place_within": ("near", lambda v, mass: f"{json.dumps(v['place'])}, {v['blocks']}"),
}
# Tests the kit has only as another one's negation.
NEGATIONS = {"place_beyond": "place_within"}
# What starts such a response today without a ThreatStart: any of these alone.
PLAIN = {"warn": {"threat_within"}, "flee": {"threat_within", "hurt"}, "defend": {"threat_stays", "hurt"}}


def reactions(plan, hears_noise, starts_flee, looks=False):
    """The Java arguments an Alert ends with for the plan's own [reactions.alarm] and [reactions.noise] ("" when it has
    none), and what of them does not run. `hears_noise`: its alert starts on noise; `starts_flee`: its flee on any alarm;
    `looks`: the routine can glance at its group instead of watching (the ground routine only)."""
    own, deferred = plan.get("reactions", {}), []
    noise, runs = "LOOKS" if hears_noise else "IGNORED", "ANYBODY" if starts_flee else "NOBODY"
    alone = plan["profile"]["social"]["form"] == "alone"
    for relation, reaction in own.get("alarm", {}).items():
        # Any other of its species counts as its group for now (#327), so kin need no flight of their own beside it.
        if reaction == "flee" and (relation == "group" and not alone
                                   or relation == "kin" and own["alarm"].get("group") == "flee"):
            runs = "ANYBODY" if starts_flee else "GROUP"
        elif looks and reaction == "look" and not starts_flee and (
                relation == "group" and not alone or relation == "kin" and own["alarm"].get("group") == "look"):
            runs = "GROUP_LOOKS"
        else:
            deferred.append(f"reactions.alarm.{relation} {reaction}")
    for relation, reaction in own.get("noise", {}).items():
        if reaction == "alert" and relation in ("other", "it_can_take_me"):
            # A plan's own reaction to `other` holds for whoever makes the noise.
            noise = "ALARMS" if relation == "other" or noise == "ALARMS" else "THREAT_ALARMS"
        else:
            deferred.append(f"reactions.noise.{relation} {reaction}")
    if (noise, runs) == ("IGNORED", "NOBODY"):
        return "", deferred
    return f", GroundPlan.Noise.{noise}, GroundPlan.AlarmFlight.{runs}", deferred


def alternatives(condition):
    """The condition as any of lists of (test, value, negated), each list all of it."""
    out = [[]]
    for key, value in condition.items():
        if key == "any":
            parts = [a for c in value for a in alternatives(c)]
        elif key == "all":
            parts = [[]]
            for c in value:
                parts = [a + b for a in parts for b in alternatives(c)]
        elif key == "not":
            inner = alternatives(value)
            # not (a or b) is all of the negations; not (a and b) any of them.
            parts = [[]]
            for tests in inner:
                parts = [a + [(k, v, not n)] for a in parts for k, v, n in tests]
        else:
            parts = [[(NEGATIONS.get(key, key), value, key in NEGATIONS)]]
        out = [a + b for a in out for b in parts]
    return out


def split(starts):
    """(alternatives it can test, the group_state that starts it or None, tests it has no source for,
    names of alternatives left out because nothing sends their signal)."""
    own, group, unknown, unheard = [], None, set(), []
    for tests in alternatives(starts):
        names = {k for k, _, _ in tests}
        # Of the zones only water is known, which the game shows: any other in_zone waits.
        untested = names - set(TESTS) | {k for k, v, _ in tests if k == "in_zone" and v != "water"}
        if tests == [("group_state", "fleeing", False)]:
            group = "fleeing"
        elif lost := [f"{k} {v}" for k, v, _ in tests if k == "signal" and v != "distress"]:
            # Nothing sends any other for it to hear yet: such an alternative never holds, so it is left out by name.
            unheard += lost
        elif untested:
            unknown |= untested
        else:
            own.append(tests)
    return own, group, unknown, unheard


def is_plain(kind, own):
    """Whether the kit's own default says the same, so no ThreatStart is written."""
    found = [k for tests in own for k, _, n in tests if len(tests) == 1 and not n]
    return len(found) == len(own) == len(set(found)) and set(found) <= PLAIN.get(kind, set())


def largest(own, test, without=0):
    """The largest value of a test in any alternative; `without` for one that has neither a distance, a hit nor a signal."""
    found = [v for tests in own for k, v, n in tests if k == test and not n]
    if any(not {k for k, _, n in tests if not n} & {"threat_within", "hurt", "signal"} for tests in own):
        found.append(without)
    return max(found, default=0)


def java(own, mass):
    def test(key, value, negated):
        factory, argument = TESTS[key]
        text = f"ThreatStart.{factory}({argument(value, mass)})"
        # `threat_heavier = false` is its negation too.
        return f"ThreatStart.not({text})" if negated != (value is False) else text

    return f"ThreatStart.any({', '.join('ThreatStart.all(' + ', '.join(test(*t) for t in tests) + ')' for tests in own)})"


def check(own):
    """What is wrong with a number, or None."""
    for tests in own:
        for key, value, _ in tests:
            number = value["blocks"] if isinstance(value, dict) else value
            if not isinstance(number, (bool, str)) and not 0 < number < math.inf:
                return f"{key}: expected a positive number"
            # The game forgets who hit a mob after 5 s.
            if key == "hurt" and value > 5:
                return "hurt: at most 5 s: the game forgets the attacker then"
    return None


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    plan = bc.load_toml(bc.ROOT / "mobs" / sys.argv[1] / "behaviour.toml")
    for name, b in bc.merged_behaviours(plan, bc.Vocab(bc.ROOT)).items():
        if b.get("template") in PLAIN:
            own, group, unknown, unheard = split(b.get("starts", {}))
            print(f"{name}: {java(own, plan['profile']['mass'])}" + (f", group_state {group}" if group else "")
                  + (f", waits for {', '.join(sorted(unknown))}" if unknown else "")
                  + (f", left out: {', '.join(unheard)}" if unheard else ""))


if __name__ == "__main__":
    main()
