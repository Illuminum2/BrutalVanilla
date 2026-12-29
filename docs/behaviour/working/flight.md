# Flight

How everything that flies gets through the air: the model, how behaviour code
flies a bird, what is sent, and how clips are blended from it. What a flier
decides (when to soar, where to land, what to flee) is in [fliers](fliers.md).

```
behaviour code ──goal──> Wings ──> Pilot ──bank, load, power──> Flyer ──> the mob moves
                        (looks)   (steers)                    (physics)
                                                                  │ 8 bytes, every 3 ticks
FlightGaits <──FlightPose, each frame── FlightView <──FlightSignal┘
```

| Class | Module | Does |
|---|---|---|
| `Airframe` | `:anim` | a bird's numbers, from its mass, wings and cruise |
| `Flyer` | `:anim` | the physics of one step |
| `Pilot` | `:anim` | picks bank, load and power to reach a goal |
| `Roaming` | `:anim` | where a soaring bird circles next |
| `Envelope` | `:anim` | how fast, steep and tight a bird can fly |
| `Departure` | `:anim` | the first seconds of a flight: straight ahead, or winding up |
| `Outlook` | `:anim` | looks at the terrain ahead: over it, or through it |
| `Weave` | `:anim` | the way between trunks, crowns and rock |
| `Wings` | `:kit` | the one adapter to Minecraft: takes the calls, moves the mob, sends |
| `FlightView`, `FlightPose` | `:anim` | the client's smooth picture of the flight |
| `FlightGaits` | `:anim` | weights and phase of the clips |

The classes in `:anim` that fly hold no Minecraft class, so unit tests fly a bird for a
minute in a millisecond. `Wings` leaves its separate tasks to small classes of its package:

| Class | Does |
|---|---|
| `AirSpace` | reads the world round the bird: heights, free ways, which chunks tick |
| `Lookout` | asks `Outlook` what lies ahead, and turns away from the edge of the ticking chunks |
| `Approach` | the free side to land from |
| `TakeOff` | the leap, or the way over an edge |
| `Skid` | over the ground on its feet after a strike that kills |
| `FlightClips` | the names of the clips it plays round a flight |

## Using it

A driver says where to and how, each tick, and never sets a velocity, a yaw or
a clip:

| `mob.wings()` | Does |
|---|---|
| `takeOff()`, `flush()` | leaps into the air; the same in alarm, with hardly a crouch |
| `soar(place, speed)` | drifts about over a place at its height, on air that rises by day |
| `circle(centre, radius, speed, effort)` | climbs to a height round a place and circles there, by its own beats |
| `toward(to, speed, effort)` | flies there and past |
| `after(other, speed)` | follows another in the air, on the same rising air |
| `along(place, goes, turns, fastest)` | keeps a place by another in the air: goes with it, bends with it and closes the gap in 3 s, leaning no more than 30 degrees or 5 more than its curve takes |
| `land(place, speed, effort)` | glides in, flares and touches down: `FLYING`, `LANDED` or `BLOCKED` |
| `dive(at, speed)` | folds its wings and stoops at a point, which the caller sets ahead of prey that runs |
| `skid()` | runs out on its feet after a strike that kills |
| `coast()` | flies on with no goal |
| `stop()`, `letGo()` | ends the flight here; drops out of the air's hold |

`effort` runs from `CALM` (0.6) to `HARD` (1): how steeply it banks and how much
of its muscle it uses. A bird on the ground takes off by itself with the first
of these calls. `BLOCKED` means there is no way in; the caller chooses again.

## The model

`Flyer` is a point mass with a speed, a climb angle, a heading and a bank. Three
forces act: weight, lift across its path, and thrust less drag along it.

- **Energy.** Height and speed are one store. A step sets the speed from the
  energy itself, so no error in the step can add any: without beats or rising
  air it only falls. A dive buys speed, pulling up spends it.
- **Turns.** Only a bank turns it. Turn radius is `v² / (g · tan bank)`, and the
  lift a bank needs (`1 / cos bank`) costs drag, so a tight circle takes more
  beats than a wide one.
- **Stall.** Lift is limited by airspeed. Asked for more, still wings lose the
  air, the nose drops, and speed brings the lift back.
- **Beats** give thrust, and lift of their own at low speed. Their power is what
  the pilot finds missing: none on a descent, all of it on a climb out.
- **Roll, pitch and power** follow with a lag that grows with the wing span, so
  no angle can snap.

`Pilot` turns a goal into bank, load and power. It climbs in a curve or in
circles when the goal is steeper than it can climb, glides down early enough to
arrive, and circles down when it is too high. A `SOARER` lets its speed sag and
then gives a few firm beats; a `FLAPPER` beats steadily and no deeper than it
must. There is no random number in any of it.

Onto a circle it eases: from outside along a line that touches it, from inside on the
one arc that does, so it rolls in once and stays.

`Wings` looks ahead every fifth tick (see [Between trees and rock](#between-trees-and-rock)).
Near a landing with something in front of it, it comes in from a free side.
Chunks that do not tick are a wall to it: it turns away to stay four blocks short of them,
and picks no landing place nearer to them than that. Near that edge it flies the turn
ahead in its head every tick, with the roll it needs from its present bank and at its real
speed, and turns while it still gets round, to the side it leans to where both will do,
and keeps to that side in a corner where neither will. The
reckoning is on the safe side: by up to 8 blocks where it must roll to the other side first.
Where its goal lies behind it, it then goes on round to the side it turned away to until the goal is ahead,
also if that is the longer way: turning back the shorter way, it would come up against the edge again and
fly on along it, off from its goal. Out of the way of anything else it turns for a moment only, and then back the
shorter way: a small flier by its parent would else go the long way round at every wall.

Where something stands round its landing place, a bird that has circled down to it, or has
come too low, flies out to an open side first: three turning circles off, where nothing
stands under a glide of 0.3, the one most nearly ahead. If it finds no way in within its
time it gives up and comes down wherever it can; for a minute it does not try its ledge again.

A place between crowns or in a yard has no such side. A bird that has been near above one for 4 seconds, or would
give it up from close by, drops in (`DropIn`): down on hard beats at 3.5 blocks per second, straight or by a place in
a gap beside it and from there in under what is over it. It flies that way ahead in its head first, so it sets out
only where its body has room all the way. It tries 2 of its 34 ways a tick and remembers for this place which last
stretches are shut. With no way in it waits 1 second before it looks again, twice as long after each up to 8.

### Coming down with no place in mind

After a flight from a threat, with its ledge given up, or hemmed in, a bird comes down wherever it can reach the ground
(`Wings.comeDown`, `ComingDown`). It looks at 4 places a tick, only while it wants down, and takes the first that will do:

1. the ground 6 to 24 blocks ahead by its height, then to the sides and behind, if it sees the way there: it glides to it;
2. the ground 5 and 2.5 blocks off all round, and right below: it drops in (`DropIn`), if it has a way;
3. the ground ahead even if it sees no way there.

The place is dry and has room to stand, and is not at the foot of a cliff: on its long way down there it would land in
what lies before that, such as water. Under a roof the ground is the first block below its height. The first two are also
6 blocks from what it fled. If it finds no way in to a place it takes the next.

### Hemmed in

Under closed crowns or in a cave a big bird gets nowhere. It is hemmed in (`HemmedIn`) once it has flown for 10 seconds
and got no farther than a third of what it flies in them, and no way 16 blocks long and as wide as its wings leads out
under the open sky at a slope it climbs. It asks for that way at 8 headings, twice a second at most. It then comes down
unless it is still trying its first landing in a [feeding zone](threat-answers.md#short-flights). It checked a way over
the rim before taking off and may need to circle to climb out. If that landing proves blocked, it comes down as usual.
It takes off again only once there is a way out from where it stands, it has walked 16 blocks,
or two minutes have passed; until then it walks where a flight was due. From a threat it walks away too, breaking off its meal or pastime, but it takes to
its wings before one within 3 blocks, and when it is hurt.

On a tree or a rock it first gets down, as it would only land there again. It looks round it, up to 16 blocks away, for
dry ground 2 to 16 blocks below, takes the nearest it has a way to, and steps off the edge: it flutters down unhurt. At
other times its paths go down no more than 3 blocks. Low ground in fewer than 16 columns is a hole, and it stays out of
it.

This walking is that of birds with a flight plan; one that only takes wing to escape (`AirEscape`) comes down alike and
stays where it is.

### Between trees and rock

A look first reads the heights of up to 20 columns along the curve the bird flies. If nothing there
reaches up to its way, that is all, and it is so nearly always. Otherwise its span decides. From
1.3 blocks on it goes over a wood, unless it is under the crowns already or its goal is; a smaller
bird goes through, and over only what is no higher than itself. One that has come no nearer to its
goal for 16 looks, about 4 seconds, climbs over whatever stands there: so it gets out of a yard.

`Weave` finds the way through. It bends the bird's path ahead by 7 banks and some climbs for a second, goes on from
the best 4 with a second bend, as a slalom needs it, and looks 2.4 seconds ahead in all. The bank comes with
the roll the wings really have, so no way asks for more than the bird can fly. Along each way the body must have
room, 0.3 blocks more than its size. A wing tip in the leaves, as the wings lie at that bank, and a close pass only
cost: so a bird leans to slip through a gap. Of the free ways it takes the one that gets it nearest to its goal, and
stays with the last one unless another is clearly better. In the thick of a wood it flies slower,
down to a little over the speed at which its full beats still carry it (`Flyer.beatenStall`): slower than any glide,
so a heavy bird gets round too.

Where no way is free it brakes along the longest curve that is, down to a flutter, turns on the spot to
the side with the most room, a block and a half higher if need be, and flies off that way. Towards a goal higher
up it climbs while it flutters. So a trunk, a wall or a
step holds it for no more than a second or two.

### How high and how steep

| Rule | Value |
|---|---|
| Bank at most | 35° and 30° more by effort: 53° when calm, 65° at full effort |
| Bank while it winds up or down in circles | 22°, and no steeper while it is low and slow after a start |
| Straight ahead after a start | 2 s |
| Start of a `burster` | 50° up as far as its strength goes, until it has won 5 blocks, or a fifth of the way on a short hop; then as any other |
| Height for a way of some length | 0.12 of the way, 3 to 15 blocks over what lies between |
| Soaring circle's radius | `cruise² / (g · tan 27°)`: 20 blocks for the golden eagle; each patch 0.9 to 1.8 of it |
| Soaring height | the plan's `height` over the highest ground, tree or roof of its first circle |
| Turning in to land | 2.5 blocks over the place, so that it never has to climb back to it |

The constants stand at the top of the class whose task they belong to; all are estimates tuned on plotted
paths and films.

### Soaring

A soaring bird does not keep to one circle. `Roaming` gives it a patch of rising air
over the area, for 20 to 45 seconds, then another: it glides on there, a tenth
faster, and circles anew, round the way that turns it least. While it circles, the
patch slowly grows, narrows and lets it climb and sink, by at most 0.3 of its height
over the ground. The patches come from the
animal's own id, so they are the same after a look away; the motion between them is the
model's alone. Each spell of soaring has its area where the last one ended, but its middle no
farther than two common circles from the bird's rest place, so it ranges over the country
round that and comes back from a carcass farther off. It looks for a
carcass from the ground under it, so `carcass_within` counts across the country, not down from its height. A bird that has to wind up to its soaring height
finds rising air on the way. Otherwise it blows only in a patch, by day and not in rain, under open sky, and weakly
near the ground: there the bird beats until the air carries it.

### A dive

It starts only on a free line. `Pilot.divesFree` flies the dive ahead, with the time it takes to tip over, and asks
at each step whether the body has room there; if not, the hunter circles on until another line is free.

From which side it comes, `RunIn` decides: it asks for 8 sides whether the way in and the slant down to the prey
are free. Its circle takes the hunter past all of them, and it turns in at a free one: on a steep slope from the
valley or along the slope. Prey that it can come down on from no side, as between close trees, it does not begin to
hunt but looks again 5 seconds later; it gives up a hunt when all sides stay blocked for 5 seconds. Prey far above it
gives it half a second more for each block it has to climb.

`dive` folds the wings and points the lift, sideways and up together, to where the path
has to bend: nose down there is little lift, and a bank alone would hardly turn it.
A `StoopDriver` circles at 4 blocks across for each block of height over the prey and turns in once
its turn, leant over by no more than 35 degrees, brings it round to face the prey from 2.5. More than half
as high again as it should be, as over prey that lies below it, it comes down on a circle of 2 first. All of
this goes by where the dive will meet the prey, not by where the prey is: one that runs would
otherwise always lie too far off the line. The hunt ends when the prey is `chase.max` from where the
prey was at the start; how far out the bird circles does not count. It tips over from level wings,
and leans again, up to 42 degrees in the films, while it turns the path onto the prey. The golden
eagle's path runs down at 40 to 48 degrees and 15 blocks a second, measured in game. From nearer the
wings cannot tip the path over in time. Near the ground the wings open again to pull out. Two dives
in a row that miss end the hunt; passes that never became a dive do not count, the hunt's time
limits those.

After a strike that kills, `Wings.skid` takes it on: down to the ground at no more than 7
blocks a second, then over the ground on its feet to a stop within the clip's `stop` mark,
sooner short of a wall, an edge or water. The kill goes along under its feet. Where it
struck more than 3 blocks up or over water it flies on instead.

A bird that hunts while it soars must see its prey from up there: `tools/stoop_plan.py`
refuses a `prey_within` that is no larger than the soaring height.

### Take-off and landing

From the ground a bird leaps and beats hard, and climbs away at the shallow
angle its power allows. It uses all its strength only when the goal is not below it.
This climb away ends 6 blocks up at 1.2 times its stall speed, or at its cruise at any height; until then it hardly
banks, so a bird that never got out of it could not turn after one that circles.
A flushed bird springs up for the first 0.3 seconds. From a height, `Wings` looks for the edge ahead and how far
down it goes beyond: with air enough to pull out in, the bird tips over the edge,
falls on still wings until it has its speed, and swings up or glides on. It lands by gliding down to just above the place, then opening wings and
tail (`flare`) until it hangs just over it. A landing that gets too fast or too
high is flown again; that is a go-round, not a failure.

An animal with wings that falls without flying, pushed off a roof or with its flight
given up in the air, beats them against the fall (`AnimatedMob.flutterDown`): after 1.5 blocks it comes
down at about 2.3 blocks/s, as the game's own chicken does, and unhurt. It can
still take wing on the way down.

In flight a sweet berry bush neither pricks nor catches it (`AnimatedMob.hurtServer`,
`makeStuckInBlock`), as it does not the game's bee: a way through the air is clear where nothing
stops the body, and bushes do not. On the ground it is pricked like any animal.

Two birds that want the same place do not push each other off it: the later one sees
it taken from 24 blocks and lands within four blocks beside it. In the air birds do not
push one another at all, since a push is no part of the model.

## Data of a species

```toml
[profile.wings]
span = 2.04   # m, tip to tip
area = 0.6    # m2, both wings and the body between them
burst = 30     # seconds it can give full power, rested
stamina = 2.7  # the power it can hold after that, in times that of level flight
style = "soarer"   # or "flapper", "burster"
```

The mass is the plan's, the cruise the speed of its `fly` (or `glide`) move. The
rest follows in `Airframe.of`: glide ratio, stalling speed, beat rate and climbing
power. The game's cruise is slower than the real one, so the speeds are worked
out for the real bird and scaled together; the beats are never slowed to less than 0.55 of
their real rate, or a chicken, whose wings are made for five times its speed, would flap
like a heron. Golden eagle: stalls at 6.1 blocks/s,
glides 17 to 1, beats at most 2.1 times a second, climbs up to 2.2 blocks/s.
Heron: 4.9, 19, 2.1 and 2.1.

The formulas are after Pennycuick (*Modelling the Flying Bird*, 2008; beat rates,
1990), Greenewalt (1962) for the share of flight muscle, and Pennycuick and
Rezende (1984) for its work. They were written from memory and are to be checked
against the papers. Values marked *estimate* in the code have no source.

| Style | Beats | For |
|---|---|---|
| `flapper` | Steadily, only as strong as it needs | Heron, parrot, bat |
| `soarer` | A few firm ones, then a glide; rides rising air | Eagle, vulture, gull |
| `burster` | Up steeply from the ground on wings that sweep 1.4 times as far, then hard ones and a glide, at a speed at which it drags 1.8 times as much as in its flattest glide | Chicken, capercaillie |

### Strength

A bird has a reserve (`Flyer.strength`). Power above what it can hold draws on it, `burst`
seconds of full power empty it, and power below fills it again, so beats and glides in turn
come out at its lasting power. Spent, it has only that: with a `stamina` below 1 it comes down
however it beats, with one a little above 1 it keeps its height. The pilot plans no climb it has
no strength for. On its feet it is rested after ten times its burst.

| | Burst, s | Stamina | So it |
|---|---|---|---|
| Chicken | 3 | 0.15 | Flutters up a few blocks and has to come down |
| Capercaillie | 6 | 1.2 | Bursts up, then goes on low in bouts of beats and glides |
| Griffon vulture | 15 | 1.4 | Climbs hard on beats, soars instead |
| Gull, parrot | 20 | 3 | Fly for as long as they like |
| Eagle, heron, bat | 30 | 2.7, 3.5, 8 | The same, and climb on beats |

All of these are estimates.

The cruise comes from the real speed by the `fly` exponent in `style/profile.toml`. It is
0.75, above that of the other ways to move: a bird slowed as much as a runner would need
circles too small for its weight.

A bird is drawn from as far as 64 blocks for each metre of its span, so a soaring eagle does not
vanish overhead.

A hoverer needs no new system: beats that carry it at no airspeed are a larger
`beatLift`, and a goal to stay at is one more call beside `soar`.

## What is sent

One long of synched data, `FlightSignal`, every third tick while it flies: heading,
bank, climb, speed, power, strain, flare, tuck and stall, in 63 bits and a bit for
"flying". It is sent only when it changed. The position goes Minecraft's own way.

Between two signals `FlightView` runs every value along a curve with no jump in
it or in its rate, and works out the beat itself. A bird first seen in the air
starts in the middle of its flight, not from a take-off.

## The clips of a flight

On land the speed picks a gait. In the air the model weighs several: `FlightGaits`
is the `GaitSource` that `AnimPlayer.moveBy` takes in place of the speed bands. The
player asks a source for each clip's weight and time and knows nothing of flight;
walking keeps its bands and could take a source of its own later.

| Gait | What it is | Weight |
|---|---|---|
| `dive` | wings folded, a pose | `tuck` |
| `brake` | deep beats with body and legs hanging, tail spread | `flare`, of what is left |
| `fly` | the deepest beat; required | `beatDepth`, of what is left |
| `glide` | wings spread and still, a pose | the rest |

The weights add up to 1, so half `fly` and half `glide` is a beat half as deep. A
gait that is missing leaves its share to `fly`, without a warning.

Additions lie on top, each a `trim` clip, each optional:

| Trim | Holds, at full weight | Weight |
|---|---|---|
| `trim_turn_right`, `trim_turn_left` | tail twisted into the turn, head more level, inner hand drawn in | turn rate / 80° a second |
| `trim_stall_right`, `trim_stall_left` | that wing dropped, the body twisted after it | `stall`, shared by the bank |
| `trim_strain` | wings at a steep angle to the air, tips bent up | `strain` |
| `trim_flare` | the same for a bird without `brake`; both have the same weight, so a bird with `brake` needs none | `flare` |
| `trim_push` | legs still hanging from the push | `push` |

Bank, pitch and heading turn the whole body and are never in a clip. What else a
source may use is in `FlightPose`: beat phase, rate and depth, climb, airspeed over
stalling speed, turn rate.

`take_off` and `land` hold only what the legs and the folding wings do: the push
before the mark `leave`, and what follows the mark `touch`. Between the two the gaits
play, as long as the flight takes. Folded to spread stays a clip, since it is too
large a turn to blend joint by joint.

### Rules for these clips

- Every gait starts from the same rest and moves the same joints.
- `fly` and `brake` hold exactly one beat. Phase 0 is the middle of the downstroke in each.
- A beat moves the wings and never lifts the body: the model does that. Up to half a
  texel of counter-movement is allowed.
- `glide` and `dive` hold still.
- A trim holds an offset, never a beat.
- The left side mirrors the right.
- `take_off` ends and `land` starts in the first frame of `fly`, the wings in the middle of
  the downstroke, or the wings jump at the change.
- The feet are out of sight in `fly` and `glide`, turned back and drawn into the belly. A
  heron's trail straight behind the tail instead, and a chicken's hang.
- The body is held in one pose in `brake` too; only the wings beat.

`tools/brutalvanilla/wingbeat.py` has what the birds share. `Beat` is the course of one
beat, with a downstroke a little longer than the upstroke for a large bird. `strokes`
beats between two poses, `still` holds one. `SideWing` is the wing of a bird whose wing
rests folded along the flank and spreads to the side (eagle, vulture, gull, parrot):
stretched on the downstroke, drawn in on the upstroke, the hand late. `wing_trims` makes
the trims. A new bird needs its poses and a few numbers:

| Bird | Beat | Reads as |
|---|---|---|
| Golden eagle | 0.6 s | powerful, soars with raised wings and spread fingers |
| Griffon vulture | 0.7 s | heavy, soars broad and almost flat |
| Heron | 0.8 s | slow and deep on bowed wings, neck folded, legs trailing |
| Gull | 0.36 s | easy, the wrist always bent |
| Parrot | 0.25 s | fast and shallow, the long tail straight |
| Capercaillie | 0.3 s | whirring, glides on stiff, slightly bowed wings |
| Chicken | 0.16 s | flapping wide with the legs hanging |

The length is that of the clip alone; in the game the beat's rate is the flight's.

### The end of a stoop

`stoop` is the strike: from the dive the feet swing forward and the wings open, and the
prey is hit at the mark `hit`. `skid` follows when the feet meet the ground after a kill:
leaning back behind the feet, wings up and wide; at the mark `stop` the body tips over
them with a small hop. The mover brings the speed evenly to 0 at that mark.

`tools/brutalvanilla/flight.py` holds the clips to this in `assets.py check`. It
samples the blends of `glide`, `fly` and `brake` over 24 phases and weights in
quarters: no joint may jump, the depth grows with the weight, left mirrors right, and
no wing passes through the body.

## Budget

| | Budget | Measured |
|---|---|---|
| Physics and pilot, per bird and tick | 1 µs | 0.20 µs for one bird, 0.24 for a hundred |
| Whole flight on the server, with probes, per bird and tick | 10 µs | 1.1 µs with a hundred eagles in the open, 4.3 with a hundred parrots and bats in a wood (`FlightCostGameTest`, the second minute); 28 to 56 with a single one, before the JVM has compiled it |
| Looking out (`Outlook`, `Weave`), per bird and tick | 10 µs in a wood, 1 µs in the open | 1.4 to 6.2 µs in a wood, 0.3 to 0.9 in the open, in unit tests |
| `FlightView` and weights, per bird and frame | 2 µs | 0.4 to 0.8 µs with a hundred eagles, 1.6 to 1.9 with one |
| Sent | 60 bytes a second | one long every 3 ticks |

`Weave` reads each block of the world once a look, though its ways cross it many times: at most 690 blocks a tick for a
vulture that comes in under a roof (`PlaceCostGameTest`, which fails over 2500). There a bird's tick takes 15 µs in the
mean and up to 0.7 ms, on the build PC (Windows, Java 25).

Measured on an Apple M2 Pro but for that. The physics allocates nothing, but for one copy of the bird for each look ahead near the edge of
the ticking chunks and for each dive it flies ahead.

## Perches

`Perches` (`:anim`) finds a high place to watch from by the height map: every
fourth column within reach is scored by how far it stands out over the land 12
and 32 blocks round it, less a sixteenth of the distance. The six best, apart
from each other, are moved to the highest column near them and must bear the
bird, stand 3 blocks out and leave an open side of three neighbouring eighths
to go off by. The bird's own place counts 3 blocks more, so it stays unless
another is clearly better. It runs once a landing, never every tick, and takes 0.11 ms.
