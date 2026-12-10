# A build with 15 animations takes about three minutes

- Area: tooling (`build`, `gait.walk`, `Timeline(planted=...)`)
- Mob: tiger, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: moderate (every pose fix costs a 3-minute build; two commands ran past the 2-minute
  shell timeout and had to be waited for in the background)

## What happened

Once the actions were in, `build tiger` went from seconds to 2:55. I timed each animation
function on the built model:

| clip | seconds |
|---|---|
| walk (`gait.walk` with `body_motion`) | 18.9 |
| run (`gait.walk`, gallop table, `body_motion`) | 15.1 |
| roar (`Timeline(planted=LEGS)`) | 16.5 |
| rub (`Timeline(planted=LEGS)`) | 16.3 |
| scratch (`Timeline(planted=HIND_LEGS)`) | 12.0 |
| sleep (`Timeline(ground=True)`, 17 s) | 4.9 |
| stalk | 4.1 |
| everything else | under 1.5 each |

Painting the texture twice and writing the file add the rest. `joints --animation` over all
15 clips took longer than five minutes. Changing one pose means rebuilding all of them.

## What would help

- `build <id> --only <animation>` (or a cache of each clip's keys keyed by its source and the
  geometry), so a pose change rebuilds one clip.
- Planted legs solved at the keyed times plus a coarser grid, or a faster solver: a 2.6-s roar
  with two poses should not cost as much as a walk.
- `joints <id> --animation a,b,c` in one run, reading the model once.
