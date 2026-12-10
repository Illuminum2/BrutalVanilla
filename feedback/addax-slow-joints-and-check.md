# joints --animation sleep and check with a form each take over two minutes

- Area: tooling
- Mob: addax, animation stage and variants step
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`joints addax --animation sleep` (17.4 s clip, 965 poses, 19 cubes) ran
for more than two minutes; the shell's default 120 s timeout moved it
to the background. `check addax` with one form and one coat (four
textures in each of two models) also passed 120 s.

## What would help

Say in the animation skill that `joints` on a long action and `check`
with forms take minutes, so the agent runs them in the background or
with a longer timeout from the start; or sample a long action's hold
less densely (the hold repeats the same poses).
