# Ground, water and changing mode

Which ground a walk may use, how running tires an animal, how a ground animal crosses water, and `change_mode`.

## Walkable ground

In the lab a walk keeps to grass at the animal's own height. Only one that
stands off the grass, as on a roost, may step one block down to it. A mod
whose land has slopes says in its `GroundSite` which ground is `walkable` and
how many blocks up or down a walk may lead (`strollHeight`). A stroll tries
`walkable` ground six times and then six times whatever else `carries` it, as
planks or bricks, so that one in a village goes on. Food and places
are then found twice as far up and down as that. Its animals then
walk up as readily as down, and take a drop they could not climb back only
once nothing else is left for a while. One driven beyond its range walks back
towards it.

## Lying by the water

The game moves an animal by a box as wide as it is, so a long one could stand on the edge with half of itself over the
water. Where a place to rest is chosen, and once more as an animal lies down or a grazer lowers its head on land, all of its length
must have dry ground under it, but for 0.3 blocks at each end (`LyingPlace`). It turns on the spot to the nearest of
eight ways that has it, or goes to another place; a ground animal with neither stays up and looks again. It costs at most about 100
blocks a place, and nothing between two choices. A swimmer coming ashore stops up to 0.3 blocks from the place it chose,
so that place must have those 0.3 blocks to spare on all sides. It takes the nearest
`bank` block that holds it. With none it takes dry ground behind a `bank` block, as far inland as its body reaches from
the water, then the nearest `bank` block of any size. With no `bank` in reach it swims on.

A whole colony may look for places at the same moment, so a search for a place (to lie, to rest, a home, food on the
ground or beside it, cover for a kill, a bank for a catch, and a diver's open water to breathe in) goes nearest first,
ends at the first good one and is spread over the ticks: about 300 blocks a tick and animal, a likely one counting for
20 (`PlaceSearch`, carried on by `PlaceSearches`; provisional). The animal goes on with what it does meanwhile and
chooses as the search ends. One that is hungry strolls slowly until then, after half a second at most, its head low,
so that it sees no stalker, and turns to its food in mid-walk; the search keeps the place it began at, and the food
found is only checked again. One with a kill or a catch stands by it for a second at most, then eats where it is if it
knows of no better place. Several feeds are looked for side by side and share the tick, and it chooses as the last of
them ends. With nothing in 16 blocks one search takes a second on level ground and two and a half on hills, times the
number of feeds looked for. After one in vain it looks for that no more for the site's `searchPause`, then anew.
`PlaceCostGameTest` has thirty animals look at once and fails when one of them reads more
than 2500 blocks in a tick, those its collisions read among them; with `BV_COST=1` it also prints times. The game's own
path searches count apart: an animal starts one a think on its way to a place, and one that finds no way reads up to
17,000 blocks (mostly 1 to 2 ms on the build PC, 6.5 ms once).

## Running tires

An animal on the ground has a strength that a run spends, as a bird has for
its wings ([flight](flight.md)): `burst` is the seconds from rested to spent
at its top speed, `stamina` the share of that speed it holds after
(`Endurance`, kept by `Exertion`). The last quarter of its strength takes
the speed down with it, never below `stamina`. At any slower pace it gets
strength back, the more the slower it goes: standing, all of it in five
bursts.

A run up a slope is slower and spends more, and down one a little faster (`SlopePace`): over the last 4 blocks it went,
a slope of one in one takes a fifth of the speed of an animal of 10 kg and more than a third of that of one of a tonne,
and 0.3 of that from one with the zone `cliff` in its plan (`AnimatedMob.sureFooted`), so an ibex gains on its hunter
uphill. The figures are provisional.

Off a step a fast animal flies on while it falls, and down a steep slope the ground falls away under it, so a gallop
came down 5 and more blocks lower where the ground falls three in two, and was hurt; one in one it takes unhurt.
And where it lands it still slides on, so a ledge a block wide under a rim did not hold it.
`Downhill` (`:anim`) knows both. In each tick, on the ground and in the air, it follows the game's own movement ahead for the
animal's whole body and gives the most of its pace after which it still comes to rest unhurt if it brakes from the next
tick on, over every step it goes down until then, each no deeper than its `SAFE_FALL_DISTANCE`. So it runs at full pace on level
ground, off a single step and down an ordinary slope, brakes on a steep one, creeps over the rim onto a narrow ledge and
stops on it, and stands before a drop too deep. It holds for whatever runs by the move control, prey and hunter, on a path or straight
on. Water counts by its surface, not its bed, and what lies less than half a block high, as a carpet or thin snow, by the
ground under it, as the game's own ways count it: a way three blocks down from a snowy rim is no deeper than one from a bare
rim. One whose plan
has a `drop` (`[profile.endurance]`, the chamois) lands unhurt from that many blocks and gains speed forward as it falls,
so it goes faster down a slope than its hunter. `Downhill` reckons with both.

One that flees does not halt at a step (`AimNavigation`). It jumps before it runs into one, as its hunter does
(`HuntWay`). And once it is over a point of its way, it goes on to the next, though that point lies a step below: the
game calls such a point not reached, and the animal turned back in the air.

A straight way (`Footway`) leads up no step from under something too low for the jump, as from under a crown onto a
bush. The game's own search looks for that room itself.

It counts what the animal covers, whatever moves it, and limits
`AnimatedMob.setSpeed`, so no driver knows of it: a hunter, a flight, a
charge and a race are all asked for at full speed and go as fast as the
animal still can. It leaves out water, air, trees and a mount under its
rider. It is not saved: a loaded animal is rested.

No plan needs figures. `tools/endurance.py` takes them from
`style/profile.toml` (`[endurance.*]`) by how it lives: one that hunts by
pursuit tires a little sooner than a hoofed animal but holds more of its speed
after, one that hunts only by ambush is spent in seconds, and all others tire a little
sooner than the hoofed. A heavy animal lasts longer than a light one. A plan where
this does not fit says its own ([`endurance`](../plan-format/profile-and-diet.md#profile)).

No two are alike: by its id one lasts up to 1.8 times as long as the middle
one of its kind, or as much shorter. The young have half, and a wounded
animal down to half. This decides a chase between equally fast animals; how
many succeed is in [hunting](hunting.md#ambush-pursuit-and-kill). All
figures are provisional, set by those counts.

## Cross water

A ground plan's `cross_water` (gait with a `profile.moves.swim` speed, `starts`
absent or `path_through = "water"`) lets that animal, and only that one, path
through water (#375): every walk may lead through it. While its body is in
water `GroundCrossing` carries it at that speed, afloat at the surface and up
the far bank, then it walks on to the goal it kept; `behaviour()` is the
crossing and `gait()` the swim gait meanwhile, and it starts no feed, rest or
pastime there. In water with no walk (pushed in) it swims to the nearest dry
land within 16 blocks that its body can get straight to, so not at a wall or a
trunk; blocked all round, to the nearest, and if it did not get over what stands there within
3 seconds, through the water round that to where it gets out (`WaterWay`, within 24 blocks); with none, to land it sees along 16 bearings up to 64
blocks off (provisional), else straight on. The wolf paddles in its trot,
provisional until it has a swim clip. A gait with no swim speed or a second
`cross_water` is deferred by name. In a flight it swims to the nearest land that
is no nearer to the threat and runs on from there, with none straight away from
the threat; one whose refuge is that water stays in it. Without a `cross_water` no walk leads through water,
but an animal that got into some swims to the nearest land the same way, in
its wander's gait (provisional). It gets up a bank one block above the water, also
one that waded in (the moose) and finds no walk out. The pad's
`CrossWaterGameTest` and `HighBankGameTest` cover it.

### Its breath under a cover

An animal that breathes and got its head under water with something over it
(ice, rock, a ledge) swims to the nearest open water before anything else, by
the same search as a swimmer ([diving and breath](swimmers.md#diving-and-breath),
`Breath`). It looks only while its eyes are under water, over several ticks,
and again after 5 seconds or once it got nowhere for 2; at the surface it looks for
nothing. On a way to land that is open all along, and in a flight, it goes on until its
breath only just lasts for the way up. With no open water in reach it swims on ahead and
looks again from there. Then it crosses to land as above. Afloat it does not get under a cover by
itself, as its head is above the water: only a push, a dive or water that freezes
puts it there. `UnderIceGameTest` covers it.

Nor does it go there for food: what lies in water with something solid on it is no food for an animal on a
ground plan (`GroundRoutine.food`), and no way of one that crosses water leads through such water
(`AimNavigation`). Swimmers dive for theirs under ice as before. `ShoreLidGameTest` covers it.

## Change mode

A ground plan's `change_mode` runs in the routine (`ChangeMode`, right
after the threats and a rut fight): one into a zone its path goes through
(`path_through`, the ibex and chamois onto a ledge) leaps there with its
`act` clip, and one into the `ground` `after` its `cross_water` (the polar
bear) shakes once it stands on dry ground. The walk goes on afterwards, and
any other `change_mode` is deferred by name (`tools/mode_plan.py`).
