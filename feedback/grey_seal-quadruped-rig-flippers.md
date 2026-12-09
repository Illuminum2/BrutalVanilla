# The quadruped rig and the gait tool assume legs that stand, a seal has flippers

- Area: rig
- Mob: grey_seal, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The idea gives the grey seal `rig = "quadruped"`. A phocid seal has the
rig's four limbs, but none of them stands: it lies on its belly, the hind
flippers point backwards and never touch the ground on land, and it moves
by galumphing (the body humps, the fore flippers pull). `gait.walk`
needs legs that "hang straight down at rest and stand on y = 0", so the
walk and run must be keyed by hand and checked with `gait.contacts`, and
the belly's contacts have no place in a gait table. The part names
`front_leg_*` and `hind_leg_*` stand for flippers.

## What would help

A note in `rigs/README.md` or `docs/animating.md` on body-contact gaits
(seals, sea lions, walrus, and later snakes or caterpillars): whether to
use the quadruped rig with hand-keyed walks, or a `pinniped` rig with
flipper part names and a galumph helper in `gait`. The walrus
(`mob/walrus`) has the same body plan.
