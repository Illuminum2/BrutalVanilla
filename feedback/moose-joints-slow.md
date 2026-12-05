# `joints --animation` is slow on a mob with many boxes

- Area: tooling
- Mob: moose, stage animated
- Agent: Claude Code (Claude Opus 5.5)
- Cost: minor

## What happened

The moose has 64 boxes. `joints moose --animation idle` (8 s long) ran for
more than a minute and printed nothing until it was done. Running all seven
animations one after another passed the agent shell's 2 minute limit.

## What would help

Skip pairs of boxes that are far apart, print progress, or say in
`docs/checking.md` to run it in the background for mobs with many boxes.
