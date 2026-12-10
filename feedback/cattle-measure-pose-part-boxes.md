# `measure --pose` gives no part's box or lowest point but the legs'

- Area: tooling
- Mob: cattle, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

For the grazing pose the question was how low the muzzle comes: `measure cattle --pose grazing`
prints each leg's lowest point and the overlaps, but no box for the head, so the muzzle's height
had to be worked out by hand from the rotation (y 0.66) or read from a picture.

## What would help

In `measure --pose`, the box of every part in the pose (as `measure` prints them at rest), or at
least the lowest point of each part, so "does the muzzle reach the grass" is a number.
