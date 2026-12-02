# Bear

Issue: https://github.com/Illuminum2/BrutalVanilla/issues/1

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "bear"
name = "Bear"
rig = "quadruped"
tier = "common"
real_animal = "Brown bear (Ursus arctos)"
habitat = "Cool forests and mountain slopes"
size = { length = 2.1, height = 1.5, width = 0.9 }   # blocks, standing on four legs
neighbours = ["polar_bear", "cow"]

[variants]
forest = "The main one: dark brown, a modest ruff of fur under the neck; cool forests"
mountain = "Paler, grizzled tips on the back and shoulders, a pronounced shoulder hump and long overhanging fur on the neck and belly; high slopes and cold places"
coastal = "The largest and sleekest: short fur, no overhanging tufts, a heavier belly; river mouths and shores with fish"
```

## What it does

A heavy, slow animal that owns the ground it stands on. It should read as
a bear from far away by three things: the shoulder hump higher than the
rump, the low-carried head with a short snout, and thick straight legs.
Next to vanilla's polar bear it is a little shorter and stockier, and
warmer in colour.

Left alone it ambles, head low and swinging slightly from side to side,
stopping often to sniff the ground or to raise its head and scent the air.
The walk is a slow four-beat walk with little leg swing and visible weight:
the body dips a little onto each front foot. When it hurries (fleeing, or
charging) it uses the same gait faster; no separate gallop is needed yet.

Standing still it breathes visibly, turns its head now and then, and
flicks an ear. Its tail is a stub and barely moves.

When a player comes close it first warns: it rises on its hind legs to
full height, holds there for a moment looking at the player, and drops
back onto its front feet heavily. Only if the player stays does it attack,
with a swipe of one front paw from the four-legged stance. A bear with
cubs skips the warning. It also rises on its hind legs briefly, without
the threat, to look around.

It eats berries from bushes and fish from shallow water: head down to the
food, a few chewing nods. It sleeps lying on its belly with the head on
the front paws.

Animations wanted, in order of importance: walk, idle, rear (the warning),
attack (the paw swipe), eat, sniff (head raised, scenting), sleep. Cubs
are the same model scaled by the game, so the head must still read at
half size.

Fur detail: the overhanging fur (neck ruff, belly fringe, shoulder tufts)
is made of flat planes hanging from the edge they grow from, and differs
per variant as the table says. The ears are small and round, set wide
apart on top of the head.

## References

- <https://en.wikipedia.org/wiki/Brown_bear> (build, sizes, behaviour)
- <https://commons.wikimedia.org/wiki/Category:Ursus_arctos> (photos from
  the side and the front; pick ones with a free licence and record it)
- Footage of a brown bear walking in side view and of one standing up:
  search for it, and note the leg order and how long the feet stay down.
