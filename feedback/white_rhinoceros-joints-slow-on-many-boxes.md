# `joints --sweep` takes over three minutes on a detailed model

- Area: tooling
- Mob: white_rhinoceros, stage model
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

## Later (2026-12-06, the move to the layered animations)

With 25 boxes it is the keys that cost now. `joints --animation` poses
the model at every key time; a timeline fitted tightly so that its loop
section closes (`tolerance={"rotation": 0.15, "position": 0.01}`) has
about a thousand of them. `wallow` (9.6 s, 1,146 poses) took over three
minutes and `sleep` (19.4 s, 802 poses) over a minute, against 9 s for
`warn` (137 poses). Sampling at 20 per second alone, or key times only where a
pose of the timeline is reached, would do.

Seen again for woolly_rhinoceros (25 boxes): `joints --animation graze`
(7.6 s) took 1 min 50 s; `sleep` (18.9 s) over 5 minutes; all eight
clips one after another passed the 10-minute limit of a foreground
command and had to be run in parts.
