# Swimmers

How an animal of the water runs: `SwimDriver`, its breath, rest ashore, threats, pastimes and calls.

## Zones, food and wandering

A swimmer (#448) has its own tick, `SwimDriver`, beside the ground
routine. It tells `SwimRoutine` the zone the animal is in, the food at
its feet, whether water of its `stay_in` zones lies within its wander's
`range`, whether its rest's time of day holds (#447's `Gate`) and, when
rest is due, where its rest place on land (`at`) lies in that range. It
swims to its wander targets at its `profile.moves.swim` speed and keeps
afloat at the depth its [body](#how-deep-it-floats) lies at. Out of its zones it walks
back to the nearest water in reach (16 blocks). With none there it walks on
12 blocks and looks again from there (`Choice.SEEK`): towards the water it
last was in, and once that is not there either, six stretches took it no nearer
(a wall it finds no way round), or it never was in any (a
summoned or reloaded one: the place is not saved), in a widening spiral. After
a stretch that got it nowhere it takes another way. One that rests, waits
ashore for a hunter to leave or is on a lead stays, and so does one that does not walk on land
at all (a fish, a whale): it says there is none, and only a flight moves it on
([Threats](#threats)). `SeeksWaterGameTest` covers it.
Hungry with none of its food under it, it swims to the nearest within
that range at its own level, and leaves food it cannot get to for 30
seconds.

Its targets lie only where water leads straight there: water behind a wall is
none. Whatever still stops it on the way to anything, after 3 seconds without
getting on (`heldUp`) it leaves that target and for 30 seconds does not set out
that way from there (`SwimWallGameTest`). Its ways to land, back to the water
and to a breath look to that themselves, and a player with its food leads it on.

It swims there at its `profile.cruise`, and at its `moves.swim` without one; only its flight, its charge and its hunt
are at `moves.swim`. A young one or one left behind by its group follows at up to twice its cruise. A wander's `pause`
([from, to] in seconds) lets it float still that long after each stretch; one that dives does so only at the
surface, where a stretch ends there or it has its breath back.

## How deep it floats

How deep an animal lies in the water is measured on its model, not on its
collision box, whose lower part may be legs. `tools/body_heights.py` takes
the mean pose of the `swim` clip, or the rest pose without one, and finds
the largest cube of the body and the frontmost part of the head, where the
nostrils are (not a skull that begins just behind it). The water comes to
where the nostrils and the top of the back stay a pixel out; where the head
hangs low (the turtle, the platypus), half the body is under. A bird floats
high, with a third of its body under. `tools/lab_species.py` writes the
height above the feet into the species (`BodyShape.floating`), and
`SwimDriver.draught` scales it to a young one and never lets the eyes go
under. The young of a land animal float by their own model, which may have
longer legs or a lower head. Swimmers, ground animals that cross water and one that waits for a
catch afloat all use it (`FloatingGameTest`).

A land animal also raises its head as it swims, because at rest many carry
the nose lower than the back (the bison, the boar). `body_heights.head_raise`
finds for each form the fewest degrees that hold the muzzle four pixels out,
or its upper half and one pixel of a small one, up to 40. The renderer turns
the `head` by them (`FormModel.headRaise`), eased in and out, while the animal
floats at the surface, and lets it look up but not down. A clip that takes the
head outweighs it. An animal of the water swims as its clip has it. An
elephant's trunk is not lifted; its mouth is out without that.

## How it feeds off the bed

Food on the bed counts in the block above it, but a mouth reaches it at a
height of its own. `tools/body_heights.py` measures how low the head comes
over the loop of the clip its `feed` plays, `tools/lab_species.py` writes it
into the species (`BodyShape.grubbing`), and `SwimDriver` holds the feet
where that mouth, scaled to a young one, is a pixel inside the bed. An
animal whose head comes no lower than its feet lies on the bed. As it
settles to feed, the last steps down stay at the game's minimum movement
of 0.003 blocks per tick until less than that remains. Otherwise the game
can stop a hatchling while its beak is still above the food. In open
water with no bed within a block (an otter among fish) it eats where it
came to its food; one that snaps in a clip with no loop has no such height
(`SwimFoodGameTest`).

## Diving and breath

A plan with a `surface` dives: it wanders below the surface too
and finds food down to 8 blocks under it. Below its `air_below`, or far down
as soon as its breath only just lasts the way up (and across to open water
where something is over it), it comes up, whatever it does, and stays until
it has all its breath back, which takes a quarter of the dive. Meanwhile, once it
has blown and while its plan has nothing else for it to do there, it swims on slowly at the surface. How long a
breath lasts follows from the plan's `profile.dive`, a real feeding dive in
seconds, by the `[dive]` rule of `style/profile.toml`: up to 40 s as it is,
longer ones compressed, so in the game a platypus stays down 35 s, an otter
30 s, a grey seal or orca 90 s, a turtle 96 s, a walrus 103 s and a
crocodile 118 s. What it holds below `air_below` comes on top as its reserve
(`tools/lab_species.py`, `BodyShape.breathing`, `AnimatedMob.getMaxAirSupply`;
`BreathGameTest`). Without a `dive` it has the game's own 15 s. It drowns as
any animal does, once all of it is gone. Under ice, a ledge or a waterfall it swims
to the nearest open water within 16 blocks, first where its body has room, and
leaves a place it does not get on to for 2 seconds (provisional) for another one.
It looks up to the surface beside what is over it, however far above that lies,
and finds its way round an edge that hangs down. With no open water in reach it goes up
through falling water that has air on top, such as a layer left in still water
where the ground gave way; else it swims about and looks again, so it never waits
where it cannot breathe (`SwimAirGameTest`). The look round is spread over up to half a second
([lying by the water](ground-and-water.md#lying-by-the-water)).
With `surface = false` it is a fish: it
swims at any depth with its whole body under water and needs no air. A meal it breaks off for that has fed it
for its share. A feed whose clip has no loop (the orca's and the great
white shark's `attack`) is played again for each bite; one that carries
it out of its food ends the meal the same way. Neither plan has a rest,
so they never sleep. The northern pike's `wait_and_strike` on a source is
a feed too: its `wait` is held for the `hold` among the fish and ended by
its `strike`, whatever `strike_within` says.

## Sleep in the water

One that dives and whose rest names no place on land (the green sea turtle)
sleeps on the floor: it goes straight down and lies down once it is there,
under a ledge too, also where that is deeper than it roams. Low on breath it wakes, comes up, and goes down again as
long as its rest is due. Where the floor lies more than 16 blocks under it,
it sleeps afloat, as one that does not dive does.

## Rest ashore

To sleep at a bank, den or burrow it swims towards the place, climbs out
where the shore stops it, walks on at its ground `walk` and sleeps there
(a burrow or den is only its entrance); rested, it returns. It goes
straight, and on land walks round what stops it, both ways. Water it gets to but not into, as a
stream narrower than itself, it leaves for other water. When it does not
get on for 5 seconds on its way there, it leaves that place alone for 30
seconds and takes another one. A place may lie one block above the water: it
gets up such a bank, also with a kill or to one. When something
in the water stops it as it wanders, follows, or swims to its food or to a hurt
animal, it first looks for a way round (`WaterWay`, up to 24 blocks off), a
diver also over or under; not on its way ashore, in a flight or in a chase. A rest
that only asks to be out of the water (the walrus) takes the nearest
ground with room for its body. Its `change_mode` into the `ground` plays
at the shore while the body goes up and over the edge, and starts at that
behaviour's own `tired_above`; until it is tired enough to sleep it waits
on land. A hit wakes a sleeping swimmer by its `wake`, and it then keeps
to its alert's recovery as a ground animal does (`HitRecovery`): asleep on
land, it goes back into the water.

One with threats takes a place by the water, within a block of its own length, so that it slides in at once, and turns
its head to the land before it lies down. Asleep there it lifts its head in turns, 4 to 8 s after every 8 to 20
(`HeadTurns`), in the clip of a pastime ashore that holds every part its sleep does (the seal's basking), and sees and
minds what it would awake. One with no such pastime sleeps on: the walrus's scratching is done on its feet, and would
lift the sleeper off the ground. Nowhere does an animal [lie over the water](ground-and-water.md#lying-by-the-water).
Woken there it does not get up first but slides in: at once with its head up, else after 9 ticks, in which it comes to
itself (`ROUSES`, provisional). What wakes it keeps its head up: before, a look that ended in that very tick had it doze
off again beside the hunter.

## Threats

What counts as a threat is [as on the ground](hunting.md#stalking-and-being-seen):
a hunter that could take the swimmer counts only as it stalks, charges or, one
on the ground, is seen about calm, not by its type. An alert and a flee `into` the water
run together (`SwimThreats`), or wait together with the keys they wait
for. A `warn` and a `defend` follow [the ground routine's choice](threats.md#warn-and-defend). The
display plays on land, or in the water for one that never walks (the great
white shark); the charge goes at its `move` gait, a walrus's in the water at
its wander's. One that never walks leaves off a threat out of the water.
Within the alert's `threat_within` the swimmer stops and faces the
threat until it has been gone for `threat_gone`; the alert's `watch` clip
plays on land only, but in the water for one without a gait on land (the
orca's `spyhop`). An alert that also ends after a `time` starts again only
once the threat was gone for `threat_gone`. A plan without an alert (the
pike) only flees. Within the flee's `threat_within`, or within `hurt` of
a hit, it goes to the nearest water at its `move` gait and then swims from
point to point away from the threat, at its `then` gait or without one at
its wander's, for the flee's `distance` or `time`.

With the threat within 4 blocks and no swim that takes it 4 blocks farther off,
one whose `move` gait walks leaves over the best bank (`Shore`) and runs on over
land; water the threat is nearer to is no refuge then, whether the threat is in
it or has climbed out behind it. With no bank either it is
cornered for 3 seconds and defends itself if its plan's `defend` holds, else it
stays: the ground routine's rule ([Warn and defend](threats.md#warn-and-defend),
`CorneredSwimmerGameTest`).

On land with no water in reach, while it still looks for some, or from a hunter
that takes nothing on land, one whose `move` gait walks runs from the
threat over land instead, finding its way as a ground animal does
(`GroundFlee`), and turns to water as soon as some is in reach. It looks for a way at most once a second. A
threat or an alarm wakes a sleeper by its rest's `wake_above`, as on the
ground, while its threat responses run. With a `group_state` of `fleeing`
(the grey seal) it also flees what another of its species in sight fled
first-hand, from where that was last seen (`HerdEscape`, #381).

One ashore stays there while a hunter that takes nothing on land and that it
answered is still in the water within its senses, though that is no threat
there: until it is hungry enough to hunt (with no hunt, its feed's
`hunger_above`), the hunter has gone, or
something drives it in (`HauledOutGameTest`). One that never walks goes back in.

## Depth of the zones

Zones follow style/places.toml: `shallows` where the water is no deeper
than the animal is tall, `deep` more than 8 blocks below the surface
(a provisional number), otherwise `water`. One whose plan does not name `deep`
swims up from there to the upper water, wherever it was put in (the northern pike). A wading bird (the heron and the
gull, whose plans name `shallows`) has a stricter measure, `Wading`: its
belly stays dry, at the height `tools/body_heights.py` takes from the model.
A whole block of water is then too deep for a heron, and only the thin end of
flowing water is not; from the bank's edge it
[fishes as from the shallows](carrion-and-fishing.md#wait-and-strike). To a water hunter, prey in a hop
with water right under it is still in that water, unless it flies
(`HoppingPreyGameTest`).

## Groups, pastimes and nesting

A `surface` with a `breathe` clip (the orca's) plays it once, up there. A
`follow_group` runs as on the ground, before any other choice: in the
water at the wander's speed, after members in the water. One that goes
ashore also walks after its group at its ground `walk` (the walrus, beyond
a provisional 12 of the 16 blocks it sees); with none in sight it stays. Its pastimes follow the ground
routine's rule (`GroundPastimes`) in place of an idle wander: the
platypus chews after a meal, the orca breaches now and then, the grey seal
basks by day. In the water it comes up first, as those clips play at the
surface. One with a place on land (the platypus digs at a `bank`) takes it
there, if its rest takes it ashore too; otherwise it waits by name. One with
an `urge_above` (the green sea turtle's `nest`) needs no such rest: its urge
fills over half a day in its season, as the rut's, and then comes before rest
and food. The female swims to a `bank` in reach at night, walks up at her
ground `walk` (she looks for the beach from the surface, however deep she is), digs for the hold and goes back; only then is the urge gone.
She lays no eggs. Her urge is saved with her. One that
is `not` in the zone `water` (the walrus's `scratch`) may start once as it
gets up on land, before it heads back. A clip with no loop plays once,
whatever its `hold`.

## Walk on the bank

A second wander that starts `idle` and `not in_zone water` (the otter's
`walk_bank`) runs on land, such as after a rest or a meal at the bank: each time
it would head back to the water with no hunger, it walks to a spot within the
wander's `range` of its `home` as often as it goes back (even odds, provisional).
Nothing takes it ashore for that walk alone.

## Calls

A `call` (`SwimCalls`, `tools/call_plan.py`) runs with the ground's pacing and signals: `now_and_then` in place of an
idle wander (the orca's tail slap), or at once in answer to its own kind, to the signal that starts it (`threat`, which
a swimmer's `warn` sends its own kind within 12 blocks as its display begins)
or to the signal it sends (`courting`, not answered back). `sex_is` keeps it to those forms. In the
water it comes up first; a threat, its breath, food and rest come before it. A `noise` reaches every animal in range,
whose own plan says what it makes of it, never its own kind. A `cross_water` with its wander's gait and no `starts` is
covered by the driver itself: in the water it swims, and a way ashore or a charge at a threat climbs out.
One that waits for a season and an `urge_above` (the bull walrus's `bellow` in the rut) is due while its urge is above that,
at most once a minute as on the ground; an answer needs neither. Deferred: any other `change_mode`.

## In the lab

The green sea
turtle, grey seal, Eurasian otter, platypus, walrus, orca, great white shark and northern pike run it in the lab.
Their food is marked
by wool on the floor of a pool, as water washes a carpet away: lime for
seagrass, light blue for water catch, magenta for shellfish, green for
water plants and black for insects. The capybara and the moose, whose ground
routine feeds in water, have a `water-feed` scene of their own. `water_catch` counts in all the water above it, as fish swim, the
others only in the block above the floor, so an animal dives for them.

## What a look round costs

No animal reads more than 2500 blocks in a tick (`PlaceCostGameTest`). A swimmer looks for water, a bank, a place to lie
and food nearest first, about 300 blocks a tick (`PlaceSearch`). It waits for the first three, up to half a second. A look
for food reads the water down to the bed and takes seconds where there is none, so after three seconds it wanders on meanwhile and turns to
the food as it finds some. On land in flight it runs from the danger while it looks.
