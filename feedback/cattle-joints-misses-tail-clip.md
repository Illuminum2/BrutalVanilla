# `joints --animation` did not report the tail going into the body

- Area: tooling
- Mob: cattle, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: one review round

## What happened

The tail is a 2x12x1 box hanging flush against the barrel's back face (overlap 0 at rest). In
the walk it pitched -3..+3 degrees, so its lower end went about 0.6 texel into the barrel. The
reviewer saw it ("the tail clips a bit much on movement"); `joints cattle --animation walk`
listed only the neck joints and nothing for tail - barrel, not even under the CHECK limit.

## What would help

Report a joint whose cubes only touch at rest (overlap 0) when they come to overlap, as the
neck joints are; or warn in `docs/mobs/animating.md` that a part flush against a face must only
swing away from it.
