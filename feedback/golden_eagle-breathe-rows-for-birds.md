# The ambients' size rows misplace a large bird

- Area: guide (docs/mobs/animating.md#ambients)
- Mob: golden_eagle, update 1, animations moved to layers
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The breath's rows go by the card's length: the eagle (0.9 blocks) falls in the small row with the
marmot and squirrel (one breath in 0.8 to 1.2 s, 3 to 4 %), while the rig table says a bird
breathes "fast and small". A golden eagle of 4 to 5 kg is a large bird; resting large birds breathe
rather slowly (from memory, not checked: some 10 to 20 breaths a minute, 3 to 6 s each). The two
tables pull in different directions and the brief said to take the row. I took the small row's slow
end, one breath in 1.2 s and 0 to 3 % of the width (0.18 texel on the 6-wide torso).

## What would help

A bird row with its own numbers by body mass, or a note that the length rows are for mammals.
