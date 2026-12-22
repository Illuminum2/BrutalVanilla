"""Compile the behaviours a plan writes as its own `steps` for the kit's PlanSteps (#385).

    python3 tools/steps_plan.py goblin

Shows the Java expression, a list with one PlanSteps.Plan for each behaviour it runs, and what is deferred by key.
"""
import json
import math
import sys

import behaviour_check as bc
import ground_season

# What a step behaviour's starts may test; season is taken by ground_season.
STARTS = {"hunger_below", "now_and_then", "threat_within", "group_beyond"}


def tests_of(condition):
    """The tests of a condition that needs them all; an `any` or `not` inside stays a test of that name."""
    for key, value in condition.items():
        if key == "all":
            for part in value:
                yield from tests_of(part)
        else:
            yield key, value


def compile_steps(root, mob):
    """The List.of(PlanSteps.Plan) Java expression, empty if none runs, and what is deferred; None without `steps`."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    behaviours = bc.merged_behaviours(plan, bc.Vocab(root))
    speeds = plan["profile"].get("moves", {}).get("ground", {})
    quote = json.dumps
    compiled, deferred = [], []

    def positive(value):
        return isinstance(value, (int, float)) and not isinstance(value, bool) and 0 < value < math.inf

    def one(name, b):
        """The Java for one behaviour; ValueError names the key that cannot run."""
        def require(ok, key, message):
            if not ok:
                raise ValueError(f"{name}.{key}: {message}")

        for field in sorted(b.keys() - {"steps", "state", "starts"}):
            require(False, field, "not supported for steps")
        require(len(b["steps"]) == 1, "steps", "only one step runs")
        require("state" in b and isinstance(b["state"], str), "state", "expected one state")

        try:
            seasons, starts = ground_season.split(b.get("starts", {}), plan.get("seasons", {}))
        except ValueError as error:
            raise ValueError(f"{name}.{error}") from None
        found = {}
        for key, value in tests_of(starts):
            require(key in STARTS, f"starts.{key}", "nothing senses it for steps")
            require(key not in found and positive(value), f"starts.{key}", "expected one positive number")
            found[key] = value

        step = b["steps"][0]
        until = step.get("until", {})
        if set(step) == {"action", "until"}:
            require(until == {"action_done": True}, "steps.until", "an action runs until action_done")
            java_step = f"PlanSteps.Step.action({quote(step['action'])})"
        else:
            require(set(step) == {"gait", "until"}, "steps", "expected an action or a gait, with until")
            gait = step["gait"]
            require(positive(speeds.get(gait)), "steps.gait", f"{gait} needs a positive profile.moves.ground speed")
            ends = {}
            for part in until["any"] if set(until) == {"any"} else [until]:
                for key, value in part.items():
                    require(key in ("time", "threat_within") and key not in ends, f"steps.until.{key}",
                            "a gait runs until a time or threat_within")
                    ends[key] = value
            # The only target such a walk has.
            require(positive(ends.get("threat_within")) and "threat_within" in found, "steps.until",
                    "a gait needs a threat: threat_within in starts and in until")
            time = "null"
            if "time" in ends:
                low, high = ends["time"] if isinstance(ends["time"], list) else (ends["time"], ends["time"])
                require(0.05 <= low <= high <= 86400, "steps.until.time", "expected one tick to one day in seconds")
                time = f"new GroundPlan.Duration({round(low * 20)}, {round(high * 20)})"
            java_step = (f"PlanSteps.Step.approach({quote(gait)}, {speeds[gait]}F, {time}, "
                         f"{ends['threat_within']})")

        none = "Double.POSITIVE_INFINITY"
        return (f"new PlanSteps.Plan({quote(name)}, {quote(b['state'])}, {found.get('hunger_below', none)}, "
                f"{found.get('now_and_then', 0)}, {ground_season.java(seasons)}, {found.get('threat_within', none)}, "
                f"{found.get('group_beyond', 0)}, {java_step})")

    for name, b in behaviours.items():
        if "steps" in b:
            try:
                compiled.append(one(name, b))
            except ValueError as error:
                deferred.append(str(error))
    if not compiled and not deferred:
        return None
    return f"List.of({', '.join(compiled)})", deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_steps(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled is None:
        raise SystemExit(f"{mob} has no steps behaviour.")
    print(compiled[0])
    if compiled[1]:
        print(f"Deferred: {'; '.join(compiled[1])}.")


if __name__ == "__main__":
    main()
