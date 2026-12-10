# The gait tool has no hop: a frog's walk and run had to be timelines

- Area: animation (gait tool, skill mob-animation)
- Mob: common_frog, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: about an hour of working out a way round, no rounds with the contributor

## What happened

The skill says to key the walk with `gait.walk`. That needs legs hanging
straight down, one box each, so it cannot key a hop: a frog's legs are
folded and every foot leaves the ground at once. The frog's walk and run
are now timelines. While the frog sits, the body slides back under the
planted feet at stride × duty / 2 each way, exactly as fast as the ground
goes by. In the air it moves forward again, with a sine arc added as a
formula on the body's position y. `read_stride` and `measure` read this
correctly: strides 0.5 and 1.5, slide 0 and sink 0.

The first tries sank the hind feet up to 2 texels during the push. The
hind foot hangs from its heel, behind the hip, so turning the hip
forward-down drives the toes into the ground.

## What would help

- A `gait.hop(...)` (or a line in animating.md, The walk) for animals
  that hop or bound with all feet off the ground: frogs, toads,
  kangaroos, hares at speed. The sliding body above is the method.
- A sentence in the skill that `gait.walk` is for legs hanging straight
  down, and what to do otherwise.
