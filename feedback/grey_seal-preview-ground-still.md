# The review page plays a gait in place, so a body surge reads as a fault

- Area: review page
- Mob: grey_seal, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The grey seal's galumph keeps the planted belly and flippers exactly on
the ground: seen from the mob, which the game moves steadily, the whole
body moves back with the ground while planted and lunges forward after
(5 texels in the run). The review page plays the clip in place without
moving the ground, so the contributor saw the body "moving forwards and
then back again" and asked for it to stay still (note 11). In the game
it would read as the seal stopping and lunging, as real seals do.

## What would help

An option on the Animation tab to play a gait over a ground that moves
back at the clip's stride (the play data has it), so the contacts and
any surge look as they will in the game; and a line in
docs/animating.md on surges that large.
