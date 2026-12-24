"""The young's part of a plan for the drivers in the air and in the crowns (#385)."""
import json

from ground_plan import YOUNG_BEYOND, YOUNG_KEEP, other_parent, unread_stand, young_java

WAITS = {"follow": "following a parent in the crowns waits", "carried": "riding on its parent waits"}


def compile_young(plan, follow="null"):
    """The Java GroundPlan.Young of the plan's young by the rules of ground_plan.py, and what of their defence waits."""
    young = plan["profile"]["young"]
    return young_java(young, (young["mass"] / plan["profile"]["mass"]) ** (1 / 3), follow, "GroundPlan.Young")


def care_waits(plan):
    """What of the care for the young waits for a driver that has no way to follow a parent or ride on it."""
    care = plan["profile"]["young"].get("care", "follow")
    return [f"young.care ({care}: {WAITS[care]})"] if care in WAITS else []


def compile_carrier(plan):
    """The Java string of the form that carries the young, null for young that ride on nobody."""
    young = plan["profile"]["young"]
    return json.dumps(young["follows"]) if young.get("care") == "carried" else "null"


def compile_flying_young(plan, vocab, gait, speed):
    """The Java GroundPlan.Young of a flier's young, which follow their parent through the air in this gait by the rule of
    ground_plan.py, and what of their care waits. One still has its parent as far off as it sees or hears it, the further
    of the two: a bat goes by ear, and at its sight of 16 blocks it lost its parent for good."""
    young = plan["profile"]["young"]
    follow, waits = "null", care_waits(plan)
    if young.get("care", "follow") == "follow":
        senses = plan["profile"]["senses"]
        reach = max(vocab.profile[sense][senses[sense]]["range"] for sense in ("sight", "hearing"))
        follow = (f'new GroundPlan.Follow("follow_parent", {json.dumps(gait)}, {speed}F, null, {YOUNG_BEYOND}, '
                  f'{YOUNG_KEEP}, {reach})')
        waits = other_parent(young)
    return compile_young(plan, follow)[0], waits + unread_stand(young)
