# No check finds a rig part that cannot be seen from outside

- Area: model (tools: measure, joints, check)
- Mob: common_frog, stages model and texture
- Agent: Claude Code, Claude Opus 5.5
- Cost: one round of notes and a question (notes 5 to 8); the model stage was approved with the flaw

## What happened

The frog's first front legs stood under the chest at the body's sides
(x 2..3, z -1..1). The folded hind legs (thigh and long foot along the
sides) covered them completely from the front, the sides and above.
`check`, `measure` and `joints` were all clean, and the small turnaround
does not show a missing leg. The contributor found it ("there only seem
to be back legs, no front legs atm") only in the texture stage.

## What would help

A line in `joints` (or a `check` warning) for a rig part whose cubes
are nearly all hidden from the six turnaround views, for example under
10 % of its outside texels seen. `ascii --stats` already counts the seen
texels per face (the front legs showed 1 to 4 texels each), so most of
the data exists.
