# The bird rig wants take_off and land from a flightless bird

- Area: rig
- Mob: common_ostrich, stage concept
- Agent: Claude Code, Opus 5.5
- Cost: minor

## What happened

`rigs/bird.toml` lists `wanted = ["take_off", "land", "sleep"]`, and its
comment already allows `fly` to be "flapping while falling for birds that
cannot fly". For an ostrich, `take_off` and `land` have no meaning, but
`check` warns that they "will be required". The concept leaves them out
and lives with the two warnings.

## What would help

A rig flag for flightless birds (for example `flightless = true` in the
card, or `wanted_unless_flightless`), so `check` neither wants nor will
require `take_off` and `land` for ostriches, emus or penguins.
