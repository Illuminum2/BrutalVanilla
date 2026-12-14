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
`docs/mobs/checking.md` to run it in the background for mobs with many boxes.

Later pass (2026-12-06, 38 boxes): `joints moose --animation sleep` (18.7 s) took about 3
minutes and passed the 2 minute shell limit again; `joints` still has no `--model`, so the
forms were checked from copies of the repository with the form's model over the main one.

Again for cattle (2026-12-10, 18 boxes): `joints cattle --animation sleep` (18 s) together
with three other clips passed the 2 minute shell limit; sleep and graze alone took about 3
minutes. Even a mob with few boxes needs it in the background or with a long timeout.
