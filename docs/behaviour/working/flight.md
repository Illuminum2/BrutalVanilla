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
| `Wings` | `:kit` | the one adapter to Minecraft: probes, moves the mob, sends |
| `FlightView`, `FlightPose` | `:anim` | the client's smooth picture of the flight |
| `FlightGaits` | `:anim` | weights and phase of the clips |

The first four hold no Minecraft class, so unit tests fly a bird for a minute
in a millisecond.

## Using it

A driver says where to and how, each tick, and never sets a velocity, a yaw or
a clip:

| `mob.wings()` | Does |
|---|---|
| `soar(place, area, speed)` | drifts about over a place at its height, on air that rises by day |
| `circle(centre, radius, speed, effort)` | climbs to a height round a place and circles there, by its own beats |
| `toward(to, speed, effort)` | flies there and past |
| `after(other, speed)` | follows another in the air, on the same rising air |
| `land(place, speed, effort)` | glides in, flares and touches down: `FLYING`, `LANDED` or `BLOCKED` |
| `dive(at, speed)` | folds its wings and stoops at a point, which the caller sets ahead of prey that runs |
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

`Wings` looks ahead every fifth tick: a height-map read for every block along the curve it
flies, and more only when something stands there. It climbs over what it can,
turns aside from what it cannot, gently if that clears it, and near a landing
with something in front of it comes in from a free side.

### Soaring

A soaring bird does not keep to one circle. `Roaming` gives it a patch of rising air
over the area, for 20 to 45 seconds, then another: it glides on there, a little
faster, and circles anew, round the way that turns it least. While it circles, the
patch slowly grows, narrows and lets it climb and sink, by at most 0.3 of its height
over the ground. The patches come from the
animal's own id, so they are the same after a look away; the motion between them is the
model's alone. Rising air blows only in a patch, by day, under open sky, and weakly
near the ground: there the bird beats until the air carries it.

### A dive

`dive` folds the wings and points the lift, sideways and up together, to where the path
has to bend: nose down there is little lift, and a bank alone would hardly turn it.
A `StoopDriver` starts one between 1.2 and 1.9 blocks across for each block down and at
most 15 degrees off its heading. From nearer the wings cannot tip the path over in time.

### Take-off and landing

From the ground a bird leaps and beats hard, and climbs away at the shallow
angle its power allows. From a height, `Wings` looks for the edge ahead and how far
down it goes beyond: with air enough to pull out in, the bird tips over the edge,
falls on still wings until it has its speed, and swings up or glides on. It lands by gliding down to just above the place, then opening wings and
tail (`flare`) until it hangs just over it. A landing that gets too fast or too
high is flown again; that is a go-round, not a failure.

Two birds that want the same place do not push each other off it: the later one sees
it taken from 24 blocks and lands within four blocks beside it. In the air birds do not
push one another at all, since a push is no part of the model.

## Data of a species

```toml
[profile.wings]
span = 2.04   # m, tip to tip
area = 0.6    # m2, both wings and the body between them
style = "soarer"   # or "flapper"
```

The mass is the plan's, the cruise the speed of its `fly` (or `glide`) move. The
rest follows in `Airframe.of`: glide ratio, stalling speed, beat rate and climbing
power. The game's cruise is slower than the real one, so the speeds are worked
out for the real bird and scaled together. Golden eagle: stalls at 5.1 blocks/s,
glides 17 to 1, beats at most 1.7 times a second, climbs up to 2.5 blocks/s.
Heron: 4.4, 19, 1.9 and 2.3.

The formulas are after Pennycuick (*Modelling the Flying Bird*, 2008; beat rates,
1990), Greenewalt (1962) for the share of flight muscle, and Pennycuick and
Rezende (1984) for its work. They were written from memory and are to be checked
against the papers. Values marked *estimate* in the code have no source.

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
gait that is missing leaves its share to `fly`.

Additions lie on top, each a `trim` clip, each optional:

| Trim | Holds, at full weight | Weight |
|---|---|---|
| `trim_turn_right`, `trim_turn_left` | tail and wing tips steering | turn rate / 80° a second |
| `trim_stall_right`, `trim_stall_left` | that wing dropped and twisted | `stall`, shared by the bank |
| `trim_strain` | wings at a steep angle to the air, tips bent up | `strain` |
| `trim_flare` | wings twisted back, tail fanned, legs forward | `flare` |
| `trim_push` | legs stretched behind | `push` |

Bank, pitch and heading turn the whole body and are never in a clip. What else a
source may use is in `FlightPose`: beat phase, rate and depth, climb, airspeed over
stalling speed, turn rate.

`take_off` and `land` hold only what the legs and the folding wings do: the push
before the mark `leave`, and what follows the mark `touch`. Between the two the gaits
play, as long as the flight takes. Folded to spread stays a clip, since it is too
large a turn to blend joint by joint.

### Rules for these clips

- Every gait starts from the same rest and moves the same joints.
- One loop is one beat. Phase 0 is the middle of the downstroke in each.
- A beat moves the wings and never lifts the body: the model does that. Up to half a
  texel of counter-movement is allowed.
- `glide` and `dive` hold still.
- A trim holds an offset, never a beat.
- The left side mirrors the right.

`tools/brutalvanilla/flight.py` holds the clips to this in `assets.py check`. It
samples the blends of `glide`, `fly` and `brake` over 24 phases and weights in
quarters: no joint may jump, the depth grows with the weight, left mirrors right, and
no wing passes through the body.

## Budget

| | Budget | Measured |
|---|---|---|
| Physics and pilot, per bird and tick | 1 µs | 0.20 µs for one bird, 0.24 for a hundred |
| Whole flight on the server, with probes, per bird and tick | 10 µs | 1.0 to 1.2 µs with a hundred eagles; 28 to 56 with a single one, before the JVM has compiled it |
| `FlightView` and weights, per bird and frame | 2 µs | 0.4 to 0.8 µs with a hundred eagles, 1.6 to 1.9 with one |
| Sent | 60 bytes a second | one long every 3 ticks |

Measured on the owner's Mac. Nothing is allocated in the physics.

## What it replaced

Soaring, escapes, following, stoops and flitting each moved the animal their own
way: straight up, level at a set height, straight down, at one speed, with the yaw
turned to the goal. Their drivers keep their decisions and call `Wings`. `OpenAir`,
which looked for open sky to rise through, is gone.
