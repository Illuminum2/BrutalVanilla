# A "low, flat" animal built as a slab took two reworks

- Area: model
- Mob: platypus, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The idea calls the platypus "a flat low body", and the first model took
that literally: one torso box 6 wide by 3 high (the whole animal 8 x 4
texels in section with the sprawled feet), the proportion sheet even
saying "wider than life, for the flat low look". The owner found it far
too flat and asked for the beaver's shape. A first rework with a 1-high
back box still read flat; only the beaver's body at three quarters of
its scale (torso 6x3x6, back 4x2x5, skull 4x3x3: 6 high on 12.9 long,
height over length 0.47 against the beaver's 0.48) was approved.
Wide-set legs one texel outside the body on both pairs also made the
front view 8 wide on 5 high and added to the flat look.

## What would help

In `mob-model` step 1, next to the closest mobs: compare the body's
section (width over height, with the back box) and the overall height
over length with theirs, and say that "flat" or "low" in an idea means
low on the legs, not a thin slab; only parts such as a bill or a tail
are flat. A dome needs a back box 2 texels high at this scale.
