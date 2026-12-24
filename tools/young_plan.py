"""The young's part of a plan for the drivers in the air and in the crowns (#385)."""
import json

from ground_plan import YOUNG_BEYOND, YOUNG_KEEP, other_parent, unread_stand

WAITS = {"follow": "following a parent in the crowns waits", "carried": "riding on its parent waits"}


def compile_young(plan):
    """The young's size as a share of the grown one's, by the rule of ground_plan.py, and what of their care waits."""
    young = plan["profile"]["young"]
    care = young.get("care", "follow")
    return (f"{(young['mass'] / plan['profile']['mass']) ** (1 / 3):.3f}",
            ([f"young.care ({care}: {WAITS[care]})"] if care in WAITS else []) + unread_stand(young))


def compile_carrier(plan):
    """The Java string of the form that carries the young, null for young that ride on nobody."""
    young = plan["profile"]["young"]
    return json.dumps(young["follows"]) if young.get("care") == "carried" else "null"


def compile_flying_young(plan, vocab, gait, speed):
    """The Java GroundPlan.Young of a flier's young, which follow their parent through the air in this gait by the rule of
    ground_plan.py, and what of their care waits. One still has its parent as far off as it sees or hears it, the further
    of the two: a bat goes by ear, and at its sight of 16 blocks it lost its parent for good."""
    scale, waits = compile_young(plan)
    young = plan["profile"]["young"]
    follow = "null"
    if young.get("care", "follow") == "follow":
        senses = plan["profile"]["senses"]
        reach = max(vocab.profile[sense][senses[sense]]["range"] for sense in ("sight", "hearing"))
        follow = (f'new GroundPlan.Follow("follow_parent", {json.dumps(gait)}, {speed}F, null, {YOUNG_BEYOND}, '
                  f'{YOUNG_KEEP}, {reach})')
        waits = other_parent(young) + unread_stand(young)
    return f"new GroundPlan.Young({scale}, {follow})", waits
