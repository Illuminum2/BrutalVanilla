# The hurry stretch cannot start near the loop's pose when waking changes the pose

- Area: animation
- Mob: eurasian_beaver, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The beaver's old `wake_up` uncurls (head and tail turn back from the curled pose) and then looks round while
still lying, before it gets up. `docs/mobs/animating.md#hurrying-an-action` wants the stretch to be the getting up
alone, "its start is close to the loop's poses", and `docs/mobs/clips/sleep.md` says no look round before it. Both
cannot hold here: a stretch from the curled pose would include the look round; a stretch from after it starts
38 degrees of head yaw away from the loop's pose. I kept the old order and started the stretch after the look
round (11.0 to 12.2 s), so a hurried beaver snaps its head straight in the 0.1 s crossfade. Nothing checks the
start, so this passes silently.

## What would help

Say in the guide which to give up when they conflict (the order of the way out, or the small crossfade), or
let `hurry` name a pose the game crossfades through. `measure` could print the distance between the loop's
pose and the stretch's start.
