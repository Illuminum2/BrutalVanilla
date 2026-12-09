# No tool says how high a part that is not a leg is above the ground in a pose

- Area: tooling
- Mob: western_capercaillie, stage animated (graze)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

`graze` is "head down to plants on the ground"; to make the beak reach the ground and not go
through it, I needed the beak's lowest point in the peck pose. `measure --pose peck` gives each
leg's lowest point and the whole model's, and `joints` gives gaps and penetrations, but nothing
gives the lowest (or highest) point of one named cube or part. I wrote a throwaway script over
`geometry.posed_quads` that prints the lowest y of every cube in a pose or at an animation time
(the beak went 3.77 -> 1.57 -> 0.35 texel over three tries).

The same question comes up for a chin in a sleep pose (the brief warns that `ground=True` lifts the
mob silently when one ends under the ground) and a tail on the ground.

## What would help

`measure --pose <name>` (and `measure --animation <name>`) printing the lowest point of every part,
not only of the legs, with "below the ground" marked; or a `--part <name>` option for one part.
