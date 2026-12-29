"""A second wander kept to water, the hippo's day_in_water and the gull's float, as ground_plan.py compiles it (#385).

It swims to land as the plan's cross_water does (GroundWaterWander); a plan without one swims there in this wander's gait.
"""
import json

import ground_time

IN_WATER = {"in_zone": "water"}


def stays(b):
    """Whether this wander is kept to water, with or without its shallows."""
    zones = set(b.get("stay_in", []))
    return "water" in zones and zones <= {"water", "shallows"}


def floats(name, b, plan):
    """Whether this is a water wander that runs, whose crossing keeps the animal afloat."""
    if b.get("template") != "wander" or not stays(b):
        return False
    try:
        java(name, b, plan, 1)
    except ValueError:
        return False
    return True


def java(name, b, plan, default_range):
    """The Java GroundWaterWander.Plan and the Crossing for a plan without its own; ValueError with "<key>: <why>" for one that cannot run."""
    extra = sorted(b.keys() - {"template", "starts", "move", "stay_in", "range"})
    if extra or set(b.get("move", {})) != {"gait"}:
        raise ValueError(f"{extra[0] if extra else 'move'}: not supported by a water wander")
    gait = b["move"]["gait"]
    speed = plan["profile"].get("moves", {}).get("swim", {}).get(gait, 0)
    if not speed > 0:
        raise ValueError(f"move.gait: {gait} has no profile.moves.swim speed")
    radius = b.get("range", default_range)
    if not 0 < radius < float("inf"):
        raise ValueError("range: expected a positive radius")
    gate, rest = ground_time.split(b.get("starts", {}))
    tests = rest.get("all", [rest])
    # One that starts in water does not go there for it.
    goes = IN_WATER not in tests
    if [t for t in tests if t != IN_WATER] != [{"idle": True}]:
        raise ValueError("starts: expected idle, alone or with in_zone water or a time of day")
    swim = f"new Crossing({json.dumps(name)}, {json.dumps(gait)}, {speed}F)"
    return (swim, f"new brutalvanilla.kit.GroundWaterWander.Plan({json.dumps(name)}, {json.dumps(gait)}, {speed}F, {radius}, "
            f"{ground_time.java(gate)}{'' if goes else ', false'})")
