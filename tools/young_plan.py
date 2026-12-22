"""The young's part of a plan for the drivers in the air and in the crowns (#385)."""
import json

WAITS = {"follow": "following a parent in the air waits", "carried": "riding on its parent waits"}


def compile_young(plan):
    """The young's size as a share of the grown one's, by the rule of ground_plan.py, and what of their care waits."""
    young = plan["profile"]["young"]
    care = young.get("care", "follow")
    return (f"{(young['mass'] / plan['profile']['mass']) ** (1 / 3):.3f}",
            [f"young.care ({care}: {WAITS[care]})"] if care in WAITS else [])


def compile_carrier(plan):
    """The Java string of the form that carries the young, null for young that ride on nobody."""
    young = plan["profile"]["young"]
    return json.dumps(young["follows"]) if young.get("care") == "carried" else "null"
