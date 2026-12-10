# Timeline.add on "scale" adds to 1, curve() sets it: the guide's breathing example doubles a part

- Area: animation
- Mob: striped_skunk, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

docs/mobs/animating.md shows breathing as
`curve(idle, "body", "scale", x=1.015 + wave(0.015, 2), ...)`. Inside a
`Timeline` I wrote the same formula with `t.add("waist", "scale", x=1.01 + wave(0.01, 2), ...)`.
`add` layers the formula on top of the pose's scale, so the waist was scaled to about 2.01 and
the front feet, hanging from it, stood 4 texels below the ground. Nothing warned; I found it only
in `measure --animation idle`'s foot heights (-4.02 from frame 0).

## What would help

- One sentence in docs/mobs/animating.md under `.add`: "on scale, the formula is an offset from the
  pose's scale (0.01 + wave(...), not 1.01 + wave(...))", next to the breathing example.
- Or `Timeline.write()` warning when a scale channel's value stays above 1.5 or below 0.5.
- Separately, a box leg turned about its top centre dips a corner below the ground by up to
  `sqrt(L^2 + c^2) - L` (0.16 texel on a 3-texel leg at about 18 degrees). Stamps and scratches
  hit it; `lift` in mobs/striped_skunk/build.py raises the foot through the swing. A `lift=` option on
  `twitch` for leg channels, or a note in the guide, would save working it out.
