# Which part breathes when the trunk is three parts

- Area: animation
- Mob: striped_skunk, moving to layered animations
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

docs/mobs/animating.md (Ambients) and the vocabulary say `breathe` is "the body's own scale". The skunk's
trunk is three parts for its U bend: `body` (the rump, carrying the hind legs and tail), `waist` and
`chest`. The rump is the hips, so scaling `body` would breathe with the pelvis. The old `idle`
breathed with the `waist`, so I kept that: `own_scale(anim, "waist", ...)`, and the play data's
anchor became `waist`. Nothing in the guide or `check` says whether an anchor other than `body` is
fine; I decided by the animal (the ribs are between rump and chest).

## What would help

One line under Ambients: "where the trunk is several parts, breathe with the one that holds the
ribs (a waist or chest), not the hips; that part becomes the anchor". The rig table "By rig" could
say the same for a quadruped with a split trunk.
