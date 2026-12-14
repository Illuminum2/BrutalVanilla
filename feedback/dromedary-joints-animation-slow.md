# `joints --animation` takes minutes on long clips

- Area: tooling
- Mob: dromedary, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`joints dromedary --animation kneel` (10.4 s, 596 poses) and `--animation
sleep` (18 s, 912 poses) took about two minutes each on this machine, so
the agent's 2-minute command limit moved the loop over six clips into
the background, and the contributor waited meanwhile. Even
`joints dromedary` at rest plus one short clip ran over two minutes
once. Most of the CHECK lines were pairs that never meet outside the
body (the neck and the front legs, both inside the chest).

## What would help

An option to sample fewer poses per second (`--rate 5`) for a first
pass, or to check only the joints whose parts the clip keys; and leave
out pairs of cubes that are both inside a third cube.
