# "At vanilla rabbit's angle" cannot be drawn without seeing vanilla's rabbit

- Area: backlog idea
- Mob: meat_saddle (item), stage concept
- Agent: Claude Code (Claude Opus 5.5)
- Cost: several rounds or a workaround

## What happened

The idea and `docs/items/meat.md` ask for a drawing "at vanilla rabbit's
angle" and "close to vanilla's silhouette". The review page shows the
vanilla neighbours only as placeholders with their ramp, the guides
forbid a vanilla texture in `refs/`, and the Minecraft wiki needs the
contributor's OK. Nothing in the repository says what the pose is. I
guessed (legs at the lower left, bone ends, as mutton) and asked; the
contributor answered three of four questions with "like vanilla, look at
the Minecraft wiki". The pose was quite different: the back across the
top, a large leg at the lower right, a small one at the left, no bone.

`docs/items/meat.md` also lists `bone` among every cut's roles, which
does not fit this cut drawn like vanilla's.

## What would help

Either a sentence per vanilla meat in `docs/items/meat.md` describing its
pose and outline in words, or a line in `AGENTS.md` that the Minecraft
wiki may be looked at (not saved, not traced) for a neighbour's pose.
