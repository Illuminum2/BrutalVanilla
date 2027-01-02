# Fliers

How a soaring bird and a flitting animal run: `FlightDriver`, `FlitDriver`, the stoop, threats in the air.
How they move through the air is in [flight](flight.md): the drivers here only say where to.

## Soaring

A soaring bird (#449) has its own tick too, `FlightDriver`. It tells
`FlightRoutine` whether the bird is in the air, on the ground or at its
rest place, its drives, whether its soar, rest and `fly_to` times of day
hold (#447's `Gate`), and the distance to the nearest carcass. A
`fly_to` that also starts `now_and_then` (the golden eagle's) counts as
due once in that many minutes on average while the bird is away from its
rest place, and stays due until it stands there. In the air
the flight model carries it. To soar it climbs in circles to its soar's `height`
and goes on circling there at its soar gait's speed. A place it cannot
land at, or a carcass it came down short of, as on a roof over it, it leaves
alone for a while. It is given its rest
place, as finding one is deferred. A bird that starts there rests there,
and one elsewhere flies there first. A flier saved in the air flies on after
the load and chooses afresh, with its home searched round the ground under it;
a ground bird comes straight down and lands.

To come down where any ground will do, as a parrot out of its tree, a bird takes
ground within 16 blocks with a free line down that it glides to with the least
turning, else ground further off by a way over the crowns. If it misses its
way in, it takes other ground in sight rather than fly round among the trees.

## Watching from a perch

A bird whose plan has a `watch` (the raptor archetype: eagle and vulture)
sits by day on a high perch with a view (`PerchWatch`): always while it is
not hungry enough to soar, and hungry in turns with it. Each while of
soaring is followed by a turn of the watch's `hold`, counted while it is
down. It looks for the perch once in a turn, from where it is
([how](flight.md#perches)), and sits at its rest place where nothing stands
out. There it turns its head every few seconds and plays its pastime.
Carrion, a due rest and its stoop take it off as they do from the air, so it
hunts from its perch: `StoopDriver` takes off, and a perch high over the
prey saves it the climb. `WatchGameTest` shows it on a crag.

### Water over its head

A bird with a flight plan does not live in water, but may get into some. As soon as it is under water, or on its feet or
afloat in water too deep to stand in with its head out, it breaks off whatever it does and gets out first
(`OutOfWater`): it floats up and swims ashore as a ground animal does (`GroundCrossing`), at one block a second or its
walk if that is faster. If it has reached no bank after 20 seconds, it takes off from the surface: it leaps and runs on
over the water until its wings carry it. It chooses again once it is 3 blocks up. Where it cannot fly up, as under a low
roof, it swims on after 15 seconds and tries again.

It goes to no perch, rest place, carcass or place beside one where the water is that deep, nor right above it. The depth
is measured from the bottom to the surface against its eyes, so a vulture stands in half a block of water and not in a
whole one. One that started out in a pool or over it has its rest place there: the first dry ground it stands on becomes its rest place instead. Nor does it walk through such water:
it takes off to what lies behind, and while it is hemmed in it looks for another way.

## Carrion from the air

Hungry, a soaring bird also comes
down to a kill its hunter has left (`eat_kill.returns`, #450) within its feed's
`carcass_within`, in the zones of its carrion diet; once the hunter is back at
it, the bird leaves it (`LeftKillGameTest`). A body that no hunter keeps any
more, the hunter dead or gone, it finds as it finds other carrion, through
its site. To a kill another is still at it
comes by [the `food` signal](carrion-and-fishing.md#the-food-signal), as a ground animal does. What it eats from
draws others by the same signal, and a heavier one drives it off. Birds of its
own kind, which it has a `squabble` with, share a carcass and leave it to each
other only by that (`FlierSignalsGameTest`). A bird pushed out of reach
breaks off its bite immediately. It has to come back and finish a meal
before its hunger clears (`YoungFliersGameTest`). On the last bite it
checks that the meal is still there (`FlierSignalsGameTest`).
The signal reaches 16 blocks in
sight, so it draws a bird on the ground, on its ledge or low over the kill, not
one that soars at the vulture's 40.

Tired above its `fly_to`'s `tired_above` it flies home, and the same tiredness
keeps it there until it has slept, however hungry it is: only a carcass in
reach draws it off, and only while that comes before its rest.

## Compiler and lab

`tools/flight_plan.py` compiles a
soaring plan (the griffon vulture and the golden eagle) to a
`FlightDriver.Plan` and `write_plan` writes it as a class's `PLAN`; its
`home()` is the place its `fly_to` goes to. The golden eagle and griffon
vulture run it in the lab. Their home is the nearest `ledge` mark within
16 blocks and 8 up or down when the routine starts, else where they stand.
A `carrion` carpet is their carcass, seen at most 24 blocks across.

## Stoop

A soaring bird with a `stoop` (the golden eagle) hunts from the air
(`StoopDriver`, #385). With prey its diet takes within its `prey_within`
and in a clear line, a hunt takes the place of soaring; a due rest and
carrion in reach come first. It gets about 20 blocks above the prey,
circles there while no line down is clear, wide enough for its body and
flat enough to turn into, and dives with folded wings,
following prey that runs, up to the last 0.35 seconds: then its feet are out and
it no longer turns, so prey that jinks late gets away. It aims at where the prey will be when it gets there, up on
the step that this climbs. Prey that looks its way with its head up (within 100 degrees to each side) sees the dive
from 32 blocks, dark against the sky; any other, and all with their heads down, hears it within 4. It
turns to flee in that tick (`rushedBy`). It runs once the eagle is within its plan's `threat_within`, where a
stooping hunter counts as at 0.65 of its distance (`GroundRoutine.countsAt`), as it comes faster than one on its feet.
Prey that runs from under the dive is chased on over the ground for the last 4 blocks (`SKIMS`). The eagle strikes
when its feet reach the prey, 0.45 blocks out of its body (`REACH`, which decides how often prey gets away). It
breaks a dive off when the prey is gone, gets where its diet does not take
it (water, a burrow, a tree), is under cover or too fast, or when something is in
its way, and then pulls out and climbs away. Within 1.5 blocks of its prey that ends it only after half a second, and
no dive lasts over 5 seconds. So it does after a hit that did not
kill, to stoop again. It gives the prey up for 30 seconds when its time is up (30 to 60
seconds since it began or last hit) or when the prey is as far as its
`prey_within` from where the hunt began. It lands on its kill as on a
carcass, plays its `finish` (`mantle`) once and eats by its `eat_kill`. It
leaves the kill when it flies from a threat, when its rest is due, or when
it cannot get to it or it lies in water. The kill is saved with it, and is
shown as `food` and left to a heavier comer. The dive's speed (the plan's
`profile.top.fly`), height and time are provisional, as no plan gives them.
`tools/stoop_plan.py` compiles it. `StoopGameTest` shows it on a marmot.

## Threats in the air

A flier of either kind answers threats by air (`FlightThreats`), over
whatever it was doing. With an alert, it watches a threat within its
`threat_within` from its perch or the ground until none was sensed for its
`threat_gone`. Within its flee's `threat_within`, or after a `hurt`, it
takes off, flies away until the threat is as far as a draw from its
`distance` (or its `time` is up), lands where the plan has an `arrive` and
no water is below, and goes on with its routine. A place high over it, such as a
cliff's top, which it would have to circle up to before the threat, it takes only for want of another. In the air it only turns away. An alert that
starts on an `alarm` (the bat's) watches at a neighbour's too, or when one
that `GroundRoutine.hears` minds is hurt, for its `threat_gone`; in the air
that changes nothing. For a minute after its flight, also one that something else broke off, it keeps off its rest place, any perch and any carcass within its
flee's `threat_within` of where the threat was, or of where it was itself when something hit it from farther off
(`FlightThreats.shuns`), as a beaten hunter keeps off where it was wounded. It takes another perch or sits where it came
down. The minute ends sooner once it sees that place from 64 blocks or nearer and no threat is within twice that
distance of it. A sleeper senses and hears nothing; a hit wakes it. `threat_heavier` compares kilograms: the plan's
for itself and the player's; other animals' is the ground routine's, their
plan's or else an estimate from their box (a vanilla wolf is about 35 kg, so
the raptors flee it). `tools/air_threats_plan.py` compiles it.
A `warn` at food is its guard (`FlightThreats.Guard`): the eagle's at its
own kill (`has_food`), the vulture's at a carcass (`carcass_within`). It
plays the display for its `hold`, once while the threat stays that near,
which warns an animal as a ground animal's `warn` does ([giving way](hunting.md#giving-way-to-a-warning)),
and then watches as its alert does. It displays only at what counts as a
threat to it, not yet at an animal that merely comes for its food. The owner's rule for several responses
holds: the more specific start runs, and on a tie it flees. So the eagle
mantles at a threat no heavier than itself and flies from a heavier one.
The vultures' `squabble` (`Squabble`, fought by a `RutDriver`) is between two
of a kind within `carcass_within` of a carcass, both hungry enough: the
heavier displays (`warn`), then the lighter walks off (3 blocks), breaking off
its meal. It happens at most once per encounter, one time the two are at the
same carcass (provisionally: until one takes off or has no carcass within
8 blocks). The owner's rule (#385): the heavier starts; two of the very same
weight squabble only by a small chance, rolled once per encounter
(`Squabble.CHANCE`, provisionally 0.2), and then one picked at random starts.

## At the rest place

Idle on its rest place a soaring bird now and then plays its plan's
pastime (`PerchPastime`: the eagle's `preen`, the vulture's `bask` at dawn
and by day), about once a minute (provisional, no plan gives it). The bat
also follows `FlitGround`: idle on the ground it crawls within its crawl's
`range` of where it set out, and worn out (`come_down`'s `tired_above`)
farther than its `place_beyond` from its roost it flies down and lands.

A hit wakes a resting flier of either kind by its rest's `wake`, and it
then keeps to its alert's recovery as a swimmer does (`HitRecovery`),
feeding and flying meanwhile. A plan without an alert only wakes, and its
compiler names the recovery as deferred.

Otherwise a sleeping flier senses nothing, unless its rest has a
`wake_above`: then a threat so near that `1 - distance /` the alert's
`threat_within` passes it gets it up, and it does not rest while one stays
that near. Only the pipistrelle has one: 0.8 of 20, so within 4 blocks.

## Flitting

An animal that lives on the wing without soaring, the common pipistrelle
(#449), has `FlitDriver` with `FlitRoutine`. In the air it flits between
points 2 to 6 blocks up (provisional, no plan gives a height) within its
wander's `range` of its roost. Hungry, it does the same as its
`hawk_insects`, plain `steps` with the state `feeding`, and its hunger
falls evenly meanwhile. It flies on the flight model at full effort and jinks:
every 5 to 13 ticks it picks a new way up to 65 degrees aside of its point and a
little above or below it, so it never flies straight for a second and rolls from
one steep turn into the next (estimates, tuned on films). A point counts as
reached from 2 blocks off. Within 8 blocks of its roost it stops jinking and lines
up with it. The last 2.5 blocks to its roost, and the way round to one it cannot
see, it is led straight along, off its wings. Tired or at its rest's time of day it flies to
its roost, hangs there just below the ceiling and lets go into flight. The
ceiling is the underside of the block above its roost's block, or of a top
slab in that block; one that starts below it, as a fresh spawn does, draws up
to it within a few ticks. With nothing overhead it hangs at the bottom of its
roost's block, or on what covers that, such as a carpet. Its
rest's `wake` is `hurry`: hit as it hangs, it drops at once; a rest that ends
of itself lets go at its clip's own pace. On
the ground only its `fly_to` that starts there runs, towards its roost if it is
tired. A point it stops coming nearer to for 2 seconds is dropped, its roost only
after 6, as it may have to turn about first. Near its roost it comes in from a side
with a free way, so it can get under a ceiling; with no such way, or blocked more
than 12 blocks off, it looks for a way through the cave (below). With none it flits on
for 8 seconds and tries from elsewhere, and after four such tries leaves its roost
alone for a minute. In water it takes off
at once, a threat to watch or not. It is given its roost and keeps it over a
save and load; one that is gone by then gives way to another marked near where
it was loaded. `tools/flit_plan.py` compiles the plan and names what is deferred.
The common pipistrelle runs it in the lab, with the nearest `roost` mark as
its roost, found as a bird's ledge is.

### Out of a cave and home

Blocked under a roof, `AirWay` looks for its way out: from where it is through the free
air, block by block, to the nearest one under the open sky. The way home is the same
search from its roost, to the open sky or, if it is under a roof itself, to where it is.
It keeps no way: one that was placed in a cave leaves it as one that flew in does. It
hovers while it looks, then is led along the way, cutting corners it can see past. To the
mouth from outside it climbs over what is between and comes down from above.

A search reads 1000 blocks a tick and 20 000 in all at most, each once, none in chunks
that are not loaded, and only a flight that got stuck for 2 seconds starts one. A hall of
11 by 6 by 23 blocks cost about 3000 blocks in 3 ticks; ten bats in it each look for
themselves. After a miss, or a way it got stuck on, the next search waits 1 minute, then 2,
4 and at most 8; a way flown to its end starts that over. Until then it is shut in: it hawks between places the search came to and
hangs at its roost while it has nothing to do, but as anywhere not after a hit until no threat was sensed for a while,
nor with a threat so near that it would wake. The numbers are provisional.

A threat in sight does not end its search or its flight along the way: that is how it flees. Under a roof it first
flies straight off as anywhere; once it is hemmed in there, it looks for its way out, and shut in it picks of a
few places in there one far from the threat, and rather not past it. With the threat in the middle of a small cave it
still comes near it at times.

Only whole free blocks count as free, so it does not find a way past a slab, a carpet or an
open door, nor one longer than the cap lets it look.
