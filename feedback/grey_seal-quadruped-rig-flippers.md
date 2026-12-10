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

In the animation stage: the play data reads a gait's stride from every
part with `leg` in its name, the hind flippers too, though they never
touch the ground. It came out right only by making the galumph exact
in the mob's frame: the chest (with the fore flippers) and the pelvis
(with the hind flippers) each move back exactly as fast as the ground
while planted, and forward at a steady speed while not. An eased
forward slide, or a fore flipper swinging forward and back, makes the
flippers drift backwards in the air before they land; `measure` then
reads a touchdown at 0.83 instead of 0, and a stride 20 % off. A way
to name which parts carry the mob (the belly here) and which legs to
read the stride from would help body-contact gaits.
