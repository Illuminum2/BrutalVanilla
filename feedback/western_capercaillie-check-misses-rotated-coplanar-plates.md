# check misses coplanar plates that overlap at different yaw angles

- Area: tooling
- Mob: western_capercaillie, stage animated (a change to the shipped model)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The tail fan is four flat plates (6 x 0 x 9) yawed -34/-11/+11/+34 degrees
inside one pitched parent, so all four lie in one plane. They overlap
heavily: the two inner plates are inside a neighbour on all 54 of their
texels, the outer ones on 37 of 54. In the game that z-fights, and on the
review page one plate hides the others' texture (the reviewer saw "all dots
on the last feather"). `check` reported only one texel at the root, and
only after the fan was tilted.

`modelspace.flush_pairs` pairs texels whose centres coincide (rounded to a
quarter texel), so two rotated grids in one plane almost never pair, and
`check_flush` stays quiet.

## What would help

A check for two faces in one plane, looking the same way, whose rectangles
overlap by area (not by texel centres). The fix in the model is to
stack such plates a fraction of a texel apart or spread them; a hint in
building.md's "flat parts at an angle" section would help too.
