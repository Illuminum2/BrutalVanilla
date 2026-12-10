# A mob exactly 1 block long falls between two rows of the ambients table

- Area: animation
- Mob: eurasian_beaver, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The ambients table in `docs/mobs/animating.md#ambients` has "Small, under 1 block" (no sway) and "Medium, 1 to 2
blocks" (sway). The beaver's card says `length = 1.0`, so it is medium by the letter, but it is a low, small
animal (7 texels high), closer to the marmot than to a deer. Whether it gets a sway hangs on that boundary.
I took the medium row, since the old idle had a slow drift of the head and the brief said to keep what is
there.

## What would help

Name the rows by the kind of animal as well as by length (a placid, slow animal sways; a nervous one holds
still and jerks), or say which row a mob on the boundary takes.
