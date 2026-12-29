# Hunting in the water

How a crocodile, orca, shark, otter, seal or pike hunts: `WaterHuntDriver`.

## Chase and death roll

A hunter that takes its prey from the water, the crocodile, has the same
`HuntRoutine` run by `WaterHuntDriver` (#450, #448). Its chase moves in a
`profile.moves.swim` gait, and it starts a hunt only from the water. It swims
straight at prey that its diet takes in `water` or `shallows`, afloat at the
surface, unless its `how` is `pursuit`: the grey seal and the otter follow
their prey down to its depth (`DeepPreyGameTest`). A `death_roll`-shaped
behaviour (one step played to its end, with food, `in_zone`, `not after`
itself) becomes its `Roll`: over a kill in those zones it plays the clip once
and then eats; elsewhere it eats at once. It eats within
`PredatorFeed.AT_FOOD`, so a kill on a shelf or bank where its body cannot
float counts. One that cannot go on land (the orca, the great white shark)
eats a kill its last blow threw ashore or into the shallows from where it is
stopped, as far as that blow throws it (0.75 blocks past its strike,
provisional). On its way to its kill, and with it to a place, it swims round
what stops it (`WaterWay`), also a shelf with less water over it than it
floats in. It leaves a kill it cannot get to within 10 seconds, the way round
not counted. One whose zones do not take in `deep` (the crocodile, the seal,
the otter) goes down to a kill that sank, no deeper than it must to eat, so it
eats one close under the surface afloat and its meal is not broken off for
breath, and one that walks climbs out to a kill ashore.
`tools/water_hunt_plan.py` compiles it and returns None for a hunt that does
not swim.

## Prey at the edge

One that ambushes and whose diet takes in `shallows` (the crocodile) also takes what stands on the bank
(`WaterEdge`): prey on land with water within 2 blocks of it counts as in the shallows. It starts such a hunt only
from 4.5 blocks, a lunge, so prey that gets off the edge is no prey any more and it gives up.

Hungry, with an animal it would take in sight on land within 16 blocks, it wanders no more: it drifts at its cruise to
the water nearest to that animal, at most 8 blocks from it, and lies there still ("lies in wait at the bank"). It looks
again every 3 seconds. Its burst carries it over the edge and on at its chase's speed for a second, then it only walks.
While it is in the water, what it may take at the edge does not flee it, and sees its charge only once it is out, or at
once with its head up and within 100 degrees of it. It takes the burst in as slowly
as one with its head down does a rush (`AnimatedMob.rushedFromWater`). The burst is the strike: its jaws open as it
starts and it runs on until it is in reach. A bite that lands holds the prey, up
to 3 times its own weight, for 5 seconds, and each further bite holds it anew; meanwhile it pulls backwards to the
water, and the hunt's time stands still. A player it only bites. Knocked more than a block out of reach, the prey is free.
One with a roll drags a kill made on land backwards into the nearest water of the roll's zones, a block a second, and
rolls and eats it there; stuck for 5 seconds, or where the kill drifts off again, it eats it where it is. All
these figures are provisional.

A pursuer (the otter) and one that cannot leave the water (the orca) do none of this.

## Sharks and orcas

The great white shark's and orca's
`eat_kill` is their one-shot `attack`: a clip with no loop is eaten in bites,
each facing the kill, and it swims back between two where a bite's travel
carried it out of reach. One whose zones take in `deep` follows prey and kill
below the surface; a fish (`kinds`) loses no breath while it hunts, and the
orca breaks off a hunt or meal to breathe, in time for the way up. A pod of
orcas hunts by the wolves' `GroupHunt`: one joins the prey that a mate in sight
hunts, and all that were on it eat from the one kill (#385). One that was up
for air when the prey died gets no share. An orca returns
to its kill, but not to one too deep to reach on one breath, and leaves the
prey of a broken-off hunt for 30 seconds, as one it gave up. So strong prey far
down may outlast it. The orca's
`sends = "noise"` is heard round its chase.

## Carry a kill and return to it

The otter's and grey seal's finish
and meal are `eat_ground`, whose `hit` is where the muzzle first reaches the
food. A `carry` in a swim gait (the otter's) takes the kill straight through
the water to the nearest marked `to` place within the hunt's reach, up the shore
and on at its walk, and it eats there. On land it goes straight only over safe
ground (`StraightWay`), else by a path. Where it gets no further for 5 seconds
(provisional), as below a step too high to climb, it takes another place at
least 3 blocks from that one. With no such place, or after 30 seconds
(provisional) without getting there, it eats where it is. `returns` (crocodile,
great white shark) works as for a ground hunter, from the water. To a kill ashore
it walks as with one, and leaves it when lava or a drop lies between and no path
leads round. A kill on land is
shown as `food` and left to a heavier comer, a kill in the water only to
swimmers whose diet has carrion (the crocodile).

## Lurk

The pike's `wait_and_strike` without a `source` lurks: it glides
to within its `strike_within` of prey, holds its `wait` clip still and, once
that clip is in its loop and the prey is that near, strikes, following no
further. It swallows what it kills (no `eat_kill`), which ends all its hunger
(provisional). A miss gives the hunt up, as does the end of its `hold`.

## Compiler and lab

Beside a hunt, a feed's `not prey_within` runs: with prey that
near it does not start to fish, and no hunt starts during a fishing bout. The
crocodile has no `feed`, so `swim_plan.py` compiles its `SwimRoutine` with
none. A plan's hunt comes out as
`WATER_HUNT`. `SwimDriver` ticks the hunt before its own choices, after a
threat, its breath and a rest under way, which break a hunt off; while a
hunt or meal is under way the hunt owns the animal. The lab's prey are its
own mobs, by `PreyProfiles`: each in the form it has, so a calf is prey with
its own mass, speed and defence.
`CrocodileGameTest` shows it taking a zebra at the water's edge. Its silent
`alert` (within its flee's 8 blocks, 10 threat-free seconds) gives it the
swimmers' recovery after a hit.
