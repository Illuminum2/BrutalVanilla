"""The young's part of a plan whose driver gives them their size only: the fliers and the climber (#385)."""

WAITS = {"follow": "following a parent in the air waits", "carried": "riding on its parent waits"}


def compile_young(plan):
    """The young's size as a share of the grown one's, by the rule of ground_plan.py, and what of their care waits."""
    young = plan["profile"]["young"]
    care = young.get("care", "follow")
    return (f"{(young['mass'] / plan['profile']['mass']) ** (1 / 3):.3f}",
            [f"young.care ({care}: {WAITS[care]})"] if care in WAITS else [])
