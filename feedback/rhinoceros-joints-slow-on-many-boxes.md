# `joints --sweep` takes over three minutes on a detailed model

- Area: tooling
- Mob: rhinoceros, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The contributor asked for "way more detail", so the model has 129 boxes.
`python tools/assets.py joints rhinoceros --sweep 40` took 3 min 12 s; it
prints nothing until it is done and ran past a two-minute command limit,
so it looked hung.

In the animation stage it is worse: with 62 boxes, `joints --animation
idle` and `--animation charge` did not finish in 280 s each, and
`build` takes about 50 s with six animations, as does `check`.

## What would help

An option to sweep only one part (`--part head`), since a change usually
touches one joint, and a line of progress per part.
