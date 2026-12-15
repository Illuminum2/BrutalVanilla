# measure reads a wrong touchdown at short duty and reports a false slide

- Area: tooling (`measure --animation`, `gait.measured_gait`)
- Mob: domestic_cat, update 1 (run re-timed for #253)
- Agent: Claude Code, Claude Opus 5.5
- Cost: a few minutes (a script to measure the feet against the real table)

## What happened

With the half-bound gallop at duty 0.22, `measure domestic_cat --animation run`
read the right hind foot as down at 0.55 (the right fore foot's touchdown)
instead of 0.06, and printed slide 5.49 and hover 0.95 for it. Measured
against the gallop table in `build.py` with `gait.contacts(...)`, the same
foot slides 0.11 and hovers 0. At duty 0.30 (main) `measure` read it right.
The cat's card has no gait table, so `measure` falls back to reading the feet,
and at short duty the longest backwards run of the lowest corner is no
longer the stance.

## What would help

- `measure` taking the gait table the build passed to `gait.walk` (for
  example from the play.json, which already has the stride), so it never
  has to guess the stance from the feet.
- Failing that, a warning when the read touchdowns differ from the table's
  order (two legs read at the same phase).
