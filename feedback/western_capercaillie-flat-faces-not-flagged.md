# check does not flag a small face that is almost one shade

- Area: tooling
- Mob: western_capercaillie, stage animated (owner's pass)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The left wing's outer face (6 x 4 texels, the side players see) was 20 of 24
texels one brown shade (83%, largest square 3x3; 4x4 for a moment while the
white bars were being taken out). `check` stayed silent, because its
flat-texture warning only fires at a 6x6 square of one colour, which a face
only 4 texels high can never hold. The right wing's outer face, painted by the
same rule, was 38%: the difference came only from where the clumped noise fell
on each side. The owner found it by eye in the 3D view ("This wing is lacking a
bit of texture compared to the other one"). `ascii --stats` prints the numbers
per face, but nothing looks at them unless the agent goes face by face.

The owner asked for this to be written down: a tool that detects low-texture
regions (large blocks of exactly the same shade) automatically would help.

## What would help

- A `check` warning, relative to the face: a face of 16 or more seen texels
  whose largest one-colour patch covers more than about 60% of it (the share
  `ascii --stats` already prints), so small faces such as wings, legs and
  heads are covered too, not only the 6x6 squares of large faces.
- A warning when two mirrored cubes (`wing_right` / `wing_left`, `leg_*`)
  differ a lot in that share on their outer faces: one side is flat, the other
  is not, which is what the owner saw here.
- Possibly a `--flat` listing in `ascii` that sorts all faces by that share,
  worst first, so the agent can look at the few worst faces before showing.
