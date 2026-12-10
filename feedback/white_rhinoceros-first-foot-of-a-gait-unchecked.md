# Nothing checks that every gait begins with the same foot

- Area: tooling (`check`), animating guide
- Mob: white_rhinoceros, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: minor

## What happened

`docs/mobs/animating.md` asks that every gait's cycle begin with the same
foot landing, because the game keeps the place in the cycle when it
fades from one gait to the next. The rhinoceros's walk and trot began
with the left hind foot, its gallop with the right one. `check` and
`measure` were clean; I found it by reading the three tables side by
side.

## What would help

`check` comparing the "down at" figures `measure` already reads from
the keys: warn when the foot that lands at 0 differs between `walk`,
`trot` and `run`.
