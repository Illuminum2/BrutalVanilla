"""A second wander kept to water and shallows, the hippo's day_in_water, as ground_plan.py compiles it (#385).

It swims as the plan's cross_water does, so it needs one (GroundWaterWander).
"""
import json

import ground_time

STAYS = {"water", "shallows"}


def java(name, b, plan, default_range):
    """The Java GroundWaterWander.Plan; ValueError with "<key>: <why>" for one that cannot run."""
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
    if rest not in ({"idle": True}, {"all": [{"idle": True}]}):
        raise ValueError("starts: expected idle, alone or with a time of day")
    return (f"new brutalvanilla.kit.GroundWaterWander.Plan({json.dumps(name)}, {json.dumps(gait)}, {speed}F, {radius}, "
            f"{ground_time.java(gate)})")
