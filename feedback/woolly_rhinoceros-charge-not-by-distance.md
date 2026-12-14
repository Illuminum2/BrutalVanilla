# `charge` is a gait on legs but not played by distance, so its feet cannot be checked

- Area: tooling
- Mob: woolly_rhinoceros, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The woolly rhinoceros got a `charge` clip of its own (the contributor's
choice): the gallop of its `run`, keyed with `gait.walk`, the head held
low. In `style/animations.toml`, `walk`, `trot` and `run` have
`by_distance = true`; `charge` (`play = "gait"`) has not. So the game
plays the charge by time, and its feet slide unless the mob's speed
happens to match the stride. `measure --animation charge` prints only
"slide ... is measured for walk, trot and run only, which the game plays
by distance", so the clip's foot contacts cannot be checked either.

The vocabulary is not mine to change from a mob branch (AGENTS.md:
only a new name's table).

## What would help

`by_distance = true` on `[charge]` (and on any legged gait: `stalk`),
so that the play data reads its stride and `measure` checks its feet
like the run's.
