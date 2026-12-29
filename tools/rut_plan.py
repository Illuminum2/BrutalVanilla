"""Compile the rut fight of a checked plan, its `interact` behaviour and [[interaction]], for RutDriver; with a
second `interact` behaviour on that interaction started now_and_then, its bout in play (the ibex's play_spar).

    python3 tools/rut_plan.py bison

Shows the Java RutDriver.Plan and what of the behaviour is still deferred. Its names need the kit's RutDriver,
RutEncounter, RutEncounter.* and GroundPlan.Duration, and java.util's List and Set.
"""
import json
import sys

import behaviour_check as bc
import ground_season

# Ticks one step may take before the fight is given up (RutEncounter.Plan.limitTicks). Provisional: no plan has a value.
# A minute lets the slowest walk here, 0.5 blocks a second by each, close from 32 blocks or back off to 16.
STEP_LIMIT = 60 * 20
# Which kind of slot each test can end; RutEncounter has no Until for the other tests of style/conditions.toml.
UNTIL = {"action_done": {"action"}, "within": {"gait"}, "beyond": {"gait"}, "moved": {"gait"}, "time": {"action", "gait"}}


def state_waits(name, table):
    """What is deferred of a behaviour or interaction that names the public state others see."""
    return [f"{name}.state (nothing shows a public state yet)"] if "state" in table else []


def compile_rut(root, mob):
    """The Java RutDriver.Plan and what is deferred, or None for a plan without an interact behaviour."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    vocab = bc.Vocab(root)
    fights = {n: b for n, b in bc.merged_behaviours(plan, vocab).items() if b.get("template") == "interact"}
    if not fights:
        return None
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}: {message}")

    def only(key, table, allowed):
        for field in sorted(table.keys() - set(allowed)):
            require(False, f"{key}.{field}", "not supported by the rut fight")

    def tests_of(starts):
        tests = starts["all"] if set(starts) == {"all"} else [starts]
        return {k: v for test in tests for k, v in test.items()}, sum(map(len, tests))

    # A bout in play (the ibex's play_spar): the same interaction all year, started now_and_then, with no urge.
    plays = {n: b for n, b in fights.items() if "now_and_then" in tests_of(b.get("starts", {}))[0]}
    ruts = {n: b for n, b in fights.items() if n not in plays}
    require(len(ruts) == 1 and len(plays) <= 1, "behaviours",
            f"expected one interact behaviour, and at most one more started now_and_then, found {', '.join(fights)}")
    name, fight = next(iter(ruts.items()))
    key = f"behaviours.{name}"
    only(key, fight, ["template", "interaction", "state", "starts"])
    try:
        gate, rest = ground_season.split(fight.get("starts", {}), plan.get("seasons", {}))
    except ValueError as error:
        raise ValueError(f"mobs/{mob}/behaviour.toml {key}.{error}") from None
    require(gate, f"{key}.starts", "expected a season")
    tests = rest["all"] if set(rest) == {"all"} else [rest]
    starts = {k: v for test in tests for k, v in test.items()}
    require(set(starts) == {"sex_is", "urge_above"} and len(starts) == sum(map(len, tests)), f"{key}.starts",
            "expected (all) a season, sex_is and urge_above")

    index, inter = next((i, x) for i, x in enumerate(plan["interaction"]) if x["name"] == fight["interaction"])
    key = f"interaction[{index}]"
    other = inter["other"]
    only(f"{key}.other", other, ["same_species", "sex", "mass_within"])
    for field in ("same_species", "sex"):
        require(field in other, f"{key}.other.{field}", "missing")
    require(other["same_species"] is True, f"{key}.other.same_species", "expected true: both play this mob's clips")

    # Without mass_within a rival of any mass will do (the capercaillie's lek): a whole of the heavier one's mass.
    mass_within = other.get("mass_within", 1.0)

    def forms(at, sex):
        found = bc.forms_of_sex(plan["profile"], sex)
        require(found, at, f"no form is {sex}")
        return found

    fighters = forms(f"behaviours.{name}.starts.sex_is", starts["sex_is"])
    rivals = forms(f"{key}.other.sex", other["sex"])
    # The other must pass the same starts to join.
    require(fighters & rivals, f"{key}.other.sex", f"no {other['sex']} passes the starts, sex_is {starts['sex_is']}")

    def java_set(names):
        return f"Set.of({', '.join(map(quote, sorted(names)))})"

    def step(at, table):
        roles = sorted(table.keys() - {"until"})
        require(len(roles) == 1, at, "expected one role")
        slot, until = table[roles[0]], table.get("until", {})
        kind = next(iter(slot))
        require(len(slot) == 1 and kind in ("action", "gait"), f"{at}.{roles[0]}", "expected one action or gait alone")
        require(len(until) == 1, f"{at}.until", "expected one test")
        test, value = next(iter(until.items()))
        require(kind in UNTIL.get(test, ()), f"{at}.until.{test}", f"cannot end this {kind}")
        if test == "action_done":
            ends = "ActionDone()"
        elif test == "time":
            low, high = value if isinstance(value, list) else (value, value)
            require(0.05 <= low <= high < STEP_LIMIT / 20, f"{at}.until.time",
                    f"expected one tick to less than the {STEP_LIMIT // 20} s a step may take")
            ends = f"Time(new Duration({round(low * 20)}, {round(high * 20)}))"
        else:
            ends = f"{test.capitalize()}({value})"
        return (f"new Step(Role.{roles[0].upper()}, new Slot({str(kind == 'action').lower()}, {quote(slot[kind])}), "
                f"new Until.{ends})")

    play = ""
    for play_name, bout in plays.items():
        at = f"behaviours.{play_name}"
        only(at, bout, ["template", "interaction", "state", "starts"])
        require(bout["interaction"] == fight["interaction"], f"{at}.interaction", f"expected {fight['interaction']}, "
                f"as {name}'s: a bout in play runs its fight's interaction")
        tests, count = tests_of(bout.get("starts", {}))
        require(set(tests) == {"sex_is", "now_and_then"} and count == 2, f"{at}.starts",
                "expected (all) sex_is and now_and_then")
        require(tests["sex_is"] == starts["sex_is"], f"{at}.starts.sex_is", f"expected {starts['sex_is']}, as {name}'s")
        minutes = tests["now_and_then"]
        require(isinstance(minutes, (int, float)) and minutes > 0, f"{at}.starts.now_and_then", "expected minutes above 0")
        play = f", new RutDriver.Play({quote(play_name)}, {minutes})"
    require(inter["steps"], f"{key}.steps", "expected at least one")
    steps = ", ".join(step(f"{key}.steps[{i}]", s) for i, s in enumerate(inter["steps"]))
    deferred = [d for at, table in ((name, fight), *plays.items(), (key, inter)) for d in state_waits(at, table)]
    sight = vocab.profile["sight"][plan["profile"]["senses"]["sight"]]["range"]
    return (f"new RutDriver.Plan({quote(name)}, {sight}, new RutEncounter.Plan("
            f"new Starts({java_set(gate)}, {java_set(fighters)}, {starts['urge_above']}), "
            f"new Other(true, {java_set(rivals)}, {mass_within}), List.of({steps}), {STEP_LIMIT}){play})", deferred)


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        result = compile_rut(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if result is None:
        raise SystemExit(f"{mob} has no interact behaviour.")
    print(f"RUT = {result[0]}\nDeferred: {', '.join(result[1]) or 'nothing'}.")


if __name__ == "__main__":
    main()
