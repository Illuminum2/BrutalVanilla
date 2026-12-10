# own_scale counter-scales a child with a rest rotation along the wrong axis

- Area: tooling, guide (docs/mobs/animating.md#ambients)
- Mob: golden_eagle, update 1, animations moved to layers
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The eagle's wings hang from the body with the rest rotation (0, -90, 90), folded along the flank.
`own_scale(anim, "body", x=...)` writes the inverse scale on each child's own x, but for the wing
the body's x (its width) is the wing's local y: the inverse lands on the wing's length (3 % shorter
at each breath) while the body's widening stretches the wing's thickness. The docstring says
"exact for child parts without a rest rotation", but `docs/mobs/animating.md` presents `own_scale` as the
way to breathe, with no word on rotated children. The approved `preen` still uses it for its rouse
(the wings shorten by up to 6 % during the puff); I left that as approved.

For `breathe` I wrote the scale by hand: the body's width, the inverse on head and tail (both turned
about x only), and the wings left alone, so they ride out on the flanks with the body.

## What would help

`own_scale` could map the inverse through each child's rest rotation (for 90-degree rotations it is
a permutation of the axes), or at least warn when a child has a rest rotation that mixes the
scaled axes. The ambients section could mention wings folded by a rest rotation.
