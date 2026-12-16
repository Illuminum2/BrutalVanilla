# read_stride picks the wrong run at a short gallop duty

- Area: tooling
- Mob: eurasian_lynx, update 1 (#253 run re-time)
- Agent: Claude Code, Claude Opus 5.5
- Cost: medium

## What happened

The domestic cat's and sand cat's recipe for #253 (gallop table with duty
0.22, `swing=34`) gave the lynx a play.json stride of 0.115 blocks instead
of about 2.1. `gait.read_stride` takes, per leg, the longest run of frames
in which the lowest corner moves back; on the lynx's 7-texel column legs
at duty 0.22 three of the four legs had a longer backward run outside the
stance (0.10 to 0.12 blocks), so the median was wrong and
`behaviour_check.py speeds` reported 0.45 blocks/s. At duty 0.25 all four
legs agree (2.07 to 2.08 blocks at swing 34, 1.84 at swing 30).

## What would help

Let `play.py` take the stride from the gait table `gait.walk` was keyed
with (its result knows touchdown and duty) instead of reading it back, or
make `read_stride` warn when the legs' strides differ by more than
`play.STRIDE_SPREAD`.
