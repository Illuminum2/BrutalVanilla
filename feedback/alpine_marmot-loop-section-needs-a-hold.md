# A loop section on poses needs a held moment the old clip may not have

- Area: animation
- Mob: alpine_marmot, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor

## What happened

The move asks to mark `lookout`'s standing watch as its loop section. The old
timeline went `at(0.5, UPRIGHT)` and straight on to `at(1.12, look left)`,
with no `hold` between: what looks like "upright, then a turn" is one long
blend that starts at 0.5 s. So no moment at the start of the watch has the
pose the watch ends in, and `loop = [0.8, 4.0]` failed with "'head' rotation
by 26.8 degrees between its two ends". The message and `measure --animation`
were clear; the fix was a `hold(until=0.7)` after the rearing, which changes
the clip a little (the first turn starts 0.2 s later and takes 0.42 s, not
0.62).

## What would help

A line under "Actions and loop sections" in `docs/mobs/animating.md`: both ends
of a loop section must lie inside a `hold` (an `at` right after an `at`
starts blending at once), and adding that hold to an old clip is a change
to list. The same line in the conversion notes, step 4.
