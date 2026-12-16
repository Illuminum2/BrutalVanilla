# Nothing in the pipeline says how a rideable mob's saddle layer is made

- Area: concept
- Mob: domestic_pig, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The idea says the pig "must still be saddled and ridden as in vanilla:
the saddle is a layer of its own over the body". No guide, rig or
vocabulary mentions a saddle, an overlay or a second layer
(`grep -i "saddle\|overlay"` over `docs/`, `style/` and `rigs/` finds
nothing). So the concept can only note that the body keeps a plain top
for it; it is not clear whether the saddle is a second texture on the
same boxes (as in vanilla), its own group of slightly larger boxes, or
the game's job alone, nor which stage makes it.

## What would help

A short section in `docs/mobs/layout.md` or `building.md` on equipment
layers (saddle, and later armour or a chest): how they are built, named
and checked, and in which stage.
