# Building takes minutes with several planted or shaking timelines

- Area: tooling
- Mob: heron, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

With seven new one-shots `build heron` took about two minutes; every small
change to one animation keys all of them again. Timed one at a time:
`sleep` (8 s, one planted leg) 16 s, `eat_ground` (two planted legs) 17 s,
`preen` and `wake_up` with a fast shake 38 s and 51 s. To keep working I
built single animations in a throwaway script that replaced the other
animation functions with nothing. `check` builds again too, so it takes as long.

## What would help

`build <id> --animation <name>` that keys only that animation and takes the
others from the last `.bbmodel`, or a cache of fitted channels.
