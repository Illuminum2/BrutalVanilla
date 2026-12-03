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

## What would help

An option to sweep only one part (`--part head`), since a change usually
touches one joint, and a line of progress per part.
