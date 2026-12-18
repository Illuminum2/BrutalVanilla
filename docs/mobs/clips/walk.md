# walk

The normal gait, played by distance walked
([vocabulary](../../../style/animations.toml),
[the walk](../animating.md)). Draft, 2026-12-10.

## What the animal does

General knowledge: most four-legged animals walk in a lateral sequence,
left hind, left fore, right hind, right fore, a quarter cycle apart,
three feet down most of the time. Cats place each hind foot into the
fore foot's print and keep the head steady and level; the shoulder
blades roll under the skin.

Most four-legged animals walk in a lateral sequence; birds walk with the
two legs half a cycle apart, both feet down at each change (general
knowledge). A bird's leg bends backwards at the ankle: the shank folds
back as the foot lifts and swings out straight before it lands.

General knowledge: most four-legged animals walk in a lateral sequence (a hind foot, then the
fore foot of the same side), each foot down about 60 to 70 % of the cycle. Mustelids (otter,
badger) walk this way with the back slightly humped and the head low.

Most quadrupeds walk lateral-sequence: each hind foot is followed by the
fore foot of the same side, with a duty factor of 0.6 to 0.8 (three feet
down most of the time). Pinnipeds that walk on all fours (the walrus, sea
lions) do the same, with the hind flippers turned forward under the body
and the belly close to the ground; the heavy body rolls over the planted
side (Wikipedia, walrus and sea lion articles; the rest from memory).

- **Big cats** walk in a lateral sequence (hind foot, then the fore foot
  of the same side), duty factor about 0.65, the hind foot landing close
  behind where the fore foot was. The shoulder blades roll up and down
  with each fore step, the body sinks onto each fore foot, the head hangs
  low and level and nods little, the tail hangs low and swings slowly, a
  beat behind the hips (references: Wikimedia Commons walking tiger
  sequences; general knowledge; the 0.65 is an estimate).

Most four-legged animals walk in a lateral sequence, which `gait.walk`
keys from a swing angle ([the walk](../animating.md#the-walk)). Seals
(and, from memory, sea lions out of the water, walruses, caterpillars)
have no leg that stands: they move on the belly. A phocid seal on land
galumphs: the belly and the fore flippers lie planted while the hips are
drawn up under an arched back, then the chest is thrown up and forward
and the fore flippers reach for the next plant; the hind flippers are
held up off the ground (grey seal, general knowledge and refs).

- **Most quadrupeds** walk in lateral sequence: a hind foot, then the
  forefoot of the same side (`gait.WALK`).
- **The hippopotamus** keeps diagonal couplets at every speed: each hind
  foot lands just before the opposite forefoot, and its run is a trot
  (Wikipedia "Common hippopotamus": "hippos trot ... limb movement does
  not change with speed"). Its table: hind left 0, fore right 0.08, hind
  right 0.5, fore left 0.58, duty 0.7.

- **Giraffes** walk lateral-sequence with a short lag between the hind
  and the front foot of one side (touchdowns 0, 0.12, 0.5, 0.62), so it
  looks like a pace; duty factor about 0.7. The long neck pumps forward
  as each front foot lifts and back as it lands, twice a cycle.

From references (cattle walking, Wikimedia Commons) and memory: a
lateral sequence walk. Left hind, left fore, right hind, right fore, a
quarter of a cycle apart, with two or three feet on the ground at every
moment. A heavy grazer rolls a little from side to side and nods its
head twice per cycle, once for each fore foot landing.

- Birds walking (chicken, pigeon, from memory): the head holds still in
  the air while the body moves under it, then snaps forward as the next
  foot lands; a forward thrust, not an up-and-down nod.

Most hoofed animals walk in a lateral-sequence four-beat walk: hind
left, fore left, hind right, fore right, a quarter cycle apart, with
each foot down about 0.6 to 0.7 of the cycle (`gait.WALK`). The head
nods once per forefoot, the body rolls a little onto each foot.

General knowledge: birds walk with the feet half a cycle apart and both down briefly at each step. Many (pigeons, herons, chickens) bob the head; gulls do not, they roll a little over the planted foot.

Most quadrupeds walk lateral sequence (hind foot, then the fore foot of the
same side), each foot down about 65 % of the cycle.

Most four-legged animals walk with a lateral sequence: use `gait.walk`.
A frog hops even at its slowest: all four feet land together, it sits
most of the cycle, and pushes off together.

- **Sea turtles on land** (green sea turtle): a symmetrical haul, all
  four flippers planted together while the body heaves past them, then
  all reach forward together. Loggerheads alternate diagonally instead
  (memory).

## Shape

`gait.walk` with the table of the real footfalls; the body's motion
small:

```python
CAT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65),
            "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}   # (phase, duty), as the card's legs
gait.walk(mob, anim, CAT_WALK, swing=22,
          body=gait.body_motion(roll=1.0, pitch=0.5, heave=0.15 * k, surge=0.15 * k, sway=0.1 * k))
```

- The domestic cat's 1.0 s cycle on legs 5 texels long: stride 0.37
  blocks, no warning. Its kitten, the same clip on 3-texel legs: 0.22
  blocks a cycle.
- Scale every texel amount by the form's size (`k`, the leg's length
  against the adult's), so one function keys every form.
- The head counters the body: a degree or two of yaw and roll, half a
  degree of pitch.
- A tail held up sways slowly with the cycle, each section later than
  the one before (phase -0.2, -0.25, -0.3).
- **A pace-like walk** (dromedary, 2026-12): the fore foot of a side 0.12
  of a cycle after the hind foot, duty 0.65; `swing=18, lift=2`,
  `body_motion(roll=2.5, heave=0.2, surge=0.2, sway=0.2)` on legs 24
  texels long: 1.44 blocks a 1.3 s cycle, slide under 0.07 texel. The
  front knees fold 16 degrees only while the foot is in the air.

`gait.walk` with the animal's table and a swing; for a bird with the shank
in a part of its own (`foot_right`), fold it in the swing only:

```python
WALK_GAIT = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
gait.walk(mob, anim, WALK_GAIT, swing=20, body=gait.body_motion(roll=1.5, heave=0.2, surge=0.2, sway=0.15))
# -30 * sin(pi * u) ** 2 on foot_<side> rotation x while u, the share of the swing, runs 0..1; 0 while down
```

- `gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(roll=1, pitch=0.6, heave=0.1,
  surge=0.15))`, 1 s loop: the otter's 2-texel legs (3 tall, 1 in the torso). Slide 0.01 texel,
  sink 0.02, no warning; the stride is only 0.17 blocks a cycle on legs this short.
- Head `x=wave(1.5, 0.5, -0.1), y=wave(2, 1.0, 0.5)`; tail `x=wave(2, 0.5, -0.25),
  y=wave(7, 1.0, -0.2)`, a second tail part a further 0.1 period late.

```python
WALK = {"hind_left": (0.0, 0.75), "fore_left": (0.25, 0.75),
        "hind_right": (0.5, 0.75), "fore_right": (0.75, 0.75)}
result = gait.walk(mob, anim, WALK, swing=14,
                   body=gait.body_motion(roll=1.2, heave=0.3, surge=0.3, sway=0.15))
gait.follow(anim, "head", "body", lag=0.06, scale=(-4, 0, 0), source_channel="position", source_axis="y")
```

- Short, thick legs want a small swing: 14 degrees on 9-texel fore legs
  (the walrus, 0.9 s cycle).
- The body's roll is limited by the hind legs' splay: legs under a wide
  body tip outward with the roll.

The tiger's, 1.2 s, stride 0.55 blocks:

```python
TIGER_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65),
              "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
gait.walk(mob, anim, TIGER_WALK, swing=18,
          body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3, sway=0.2))
curve(anim, "head", "rotation", x=wave(1.5, 0.6, -0.12), y=wave(2.5, 1.2, -0.1), z=wave(-1.0, 1.2, -0.05))
tail_follow(anim, 1.2, x=(2, 3, 4), y=(6, 8, 10), phase=-0.2)   # each segment 0.08 to 0.1 later
```

- The roll is what reads as a cat's shoulder walk; keep the head's nod
  smaller than a hoofed animal's (1.5 against the bison's 4 degrees).
- A three-segment tail swinging with a growing lag per segment reads as
  a curve running down it.

For a legged mob: `gait.walk` with the animal's table, as
[animating](../animating.md#the-walk) says.

For a body-contact gait (the grey seal): `gait.walk` cannot be used (it
needs legs standing on y = 0). Key the clip from poses sampled through
the cycle (`Timeline` with 48 poses, `ease="linear"`), each computed so
that:

- while planted, every planted part moves back, in the mob's frame,
  exactly as fast as the ground (`stride * u` in texels);
- while not planted, everything moves forward, never back: a lunge
  eased in and out by at most `1 - (1 - duty)` of its mean speed, and a
  fore flipper's return swing finished before the lunge slows down;
- the fore flippers keep their angle to the ground and their tip on it
  against the chest's rocking (turn them back by the chest's pitch, slide
  their pivot against the shoulder's rise);
- the hips turn about the hind flippers' root, with that root held on
  its line against the chest's rocking, and the hind flippers turned
  back by the hips' angle, so they ride the planted pelvis exactly.

The grey seal's numbers: walk 6.5 texels a cycle of 0.8 s, planted 0.6
of it; run 10 texels in 0.55 s, planted 0.5. The arch (2 texels at the
loin's front) and the chest's rise (1.5 to 2.5 texels, 7 to 10 degrees
nose up) are one wave inside the heave, overlapping (the walk: still to 0.25, arch
0.25 to 0.8, rise 0.55 to 1.0); the neck turns
back by 0.8 of the chest's pitch and nods 3 to 4 degrees a little after
it.

The hippopotamus's, 1.2 s: `swing=15` on 12-texel pillar legs,
`body=gait.body_motion(roll=1.8, pitch=0.6, heave=0.3, surge=0.3)`; the
head nods 2.5 degrees after each forefoot, the tail swings 8 degrees
late. `measure`: slide 0.02 to 0.03, sink 0.01 to 0.02 texel.

- reticulated_giraffe: 1.6 s, swing 16, lift 2, body roll 1.5, pitch 0.5,
  heave and surge 0.3; neck `wave(3, 0.8, -0.05)`, upper neck
  `wave(1.5, 0.8, -0.12)`, head the opposite `wave(-2, 0.8, -0.12)` so it
  stays steadier than the neck; ears and tail late. `measure`: slide at
  most 0.08 texel, sink 0.01.
- Legs split at a knee (a shin part) need no keys of their own in the
  walk: `gait.walk` keys the upper part and the shin follows straight.

Keyed by `gait.walk`, the left hind foot first. The cattle's:

```python
WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
gait.walk(mob, anim, WALK, swing=16, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * k, surge=0.3 * k))
curve(anim, "head", "rotation", x=wave(4, 0.5, -0.1), y=wave(2, 1.0, -0.05))   # nod twice, sway once
curve(anim, "tail", "rotation", x=-4 + wave(3, 0.5, -0.25))                     # backwards only: see below
```

- Duty about 0.68, swing 16 degrees on legs 11 texels long.
- `k` is the model's leg length over the main model's. Scale heave and
  surge by it, so a form with shorter legs (a calf) bobs as much for
  its size.
- The nod runs at twice the cycle's rate, a little behind the body.

- Chicken (`mobs/chicken/build.py`): `gait.walk` with
  `{"left": (0.0, 0.65), "right": (0.5, 0.65)}`, 0.8 s, swing 24 on
  legs 4 long, `body_motion(roll=2, pitch=1, heave=0.25, surge=0.2)`:
  slide 0.02, sink 0.01 texel. The head bob is a sawtooth on the head's
  position z, period half the cycle: the head drifts back 1 texel over
  75 % of each step and snaps forward in the last 25 %, ending as the
  foot lands; a small `wave(2, 0.4, 0.05)` nod on top.

```python
anim = mob.animation("walk", 0.8, "loop")
gait.walk(mob, anim, gait.WALK, swing=20,
          body=gait.body_motion(roll=1.0, pitch=0.6, heave=0.2, surge=0.2))
anim.add("head", "rotation", x=wave(2.5, 0.4, -0.1))     # a nod per forefoot, a little late
anim.add("tail", "rotation", z=wave(5, 0.8, -0.25))      # swings once per cycle, late
```

| Mob | Cycle | Swing | Body | Stride | Feet (`measure`) |
|---|---|---|---|---|---|
| Domestic sheep (small steps, 8-texel legs) | 0.8 s | 20 | roll 1, pitch 0.6, heave 0.2, surge 0.2 | 0.54 blocks | slide 0.01, sink 0.01 |

`gait.walk` with a two-leg table and a small body roll; the head counter-rolls to stay level:

```python
STRIDE = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
anim = mob.animation("walk", 0.8, "loop")
gait.walk(mob, anim, STRIDE, swing=22, body=gait.body_motion(roll=3, heave=0.2))
gait.follow(anim, "head", "body", lag=0.0, scale=(0, 0, -0.8))    # head level
gait.follow(anim, "tail", "body", lag=0.1, scale=(0, -1.2, 0.5))
```

- Legs at the root (as the golden eagle), so the body can tip in other clips while the legs stand.
- Short bird legs (3 texels) take 20 to 25 degrees of swing; slide stayed at 0.02 texel.
- The same keys fit a form with shorter legs (the gull chick, legs 2): `gait.walk` reads the legs from the model.

- Grey wolf, 8-texel legs 2x3: `gait.WALK`, swing 22,
  `body_motion(roll=1.0, pitch=0.7, heave=0.25, surge=0.2, sway=0.1)`;
  slide 0.02, sink 0.02. Head nod 1.5 at each fore footfall, tail yaw 8.

**A hop** (common frog): `gait.walk` needs legs that hang straight
down, one box each, so a hop is a timeline:

- Cycle 0.6 s, duty 0.6, stride 8 texels (0.5 blocks).
- While it sits, the body slides back linearly by stride x duty / 2 each
  way, so the planted feet move back exactly as fast as the ground goes
  by; `read_stride` reads 0.5 back and `measure` shows slide 0.
- In the air the body travels forward again. Its height is a formula on
  top: `height * sin(pi * clip((t - off) / air, 0, 1))`, 2.5 texels.
- Nose up 6 degrees at the push, down as it comes in; arms forward for
  the landing.

`run` is the same with a longer stride and higher arc (`run.md`).

`gait.walk` needs legs that hang straight down. Flat flippers lying on
the sand (a sea turtle's) are keyed with `curve` from a solved path
instead (`mobs/green_sea_turtle/build.py`, `_front`, `_hind`):

- While planted, the standing point of the flipper goes straight back
  at the ground's speed; the yaw that points the flipper at it and a
  slide along its own length are solved from that line. Make the
  flipper reach 3 to 4 texels into the belly so the slide never opens
  a gap.
- Droop the planted flipper 1.5 degrees tip down (and the hind ones
  1.5 degrees outward), lifting the pivot to match, so the tip corner is
  clearly the lowest point: with a flat box all bottom corners tie, and
  `measure` then follows a different corner on each side (left and
  right slides of 0.7 and 1.9 texels from the same keys).
- When the tip rolls up to reach forward, lift the pivot by the inside
  length times the sine of the roll, or the end inside the belly sinks
  below the ground.
- Result on the turtle: stride 0.23 blocks per 2 s, slide 0.5 (front)
  and 0.8 (hind) texels, sink 0.33.

- **Sprawled walk** (platypus, 2026-12-11): legs out at the sides, a lateral sequence with duty 0.7; the body yaws like a lizard's (`body_motion(roll=1.5, yaw=3, heave=0.1, sway=0.15)`, swing 22 on 2-texel legs, cycle 0.8 s), the head follows the body's yaw at -0.7 so the bill keeps pointing ahead, the tail at +1.5 with a 0.1 s lag. Slide 0.01, sink 0.01 texel.

### Domestic pig

Most quadrupeds walk a lateral sequence (hind foot, then the fore foot
of the same side), each foot down more than half the cycle. Vanilla
trots every quadruped instead; keep the real gait.

The wild boar's and the domestic pig's, heavy and short-legged:

```python
PIG_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
anim = mob.animation("walk", 1.0, "loop")
gait.walk(mob, anim, PIG_WALK, swing=18, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1))     # the nod after each front footfall
```

- Swing 18 to 20 degrees on short, thick legs; duty 0.6 (boar) to 0.65
  (pig). Ears and tail follow at twice the cycle's rate with a later
  phase.

## What went wrong before

Nothing recorded yet.
- **A slow hop as the walk** (European rabbit, 2026-12-11): a rabbit's normal
  gait is a hop, both hind feet together, the fore feet a tenth of a cycle
  apart, each foot down more than half the cycle
  (`hind 0.0/0.6, fore 0.45 and 0.55/0.55`), swing 20, a 0.7 s hop.
  Pitch and heave as a `wave` of the cycle's length, as in a bound:
  slide 0.03, sink 0.05 texel at most, stride 0.31 blocks on legs 3 and
  4 texels long.

- **A shank fold read as a foot still down** (common ostrich, 2026-12):
  `measure` counts a foot as down while its lowest corner moves backwards;
  a fold shaped `sin(pi u)` swung the toes back faster than the leg carried
  them forward, and `measure` read slide 1.8 texels and duty 0.69. Shaped
  `sin(pi u) ** 2` (starting slowly) the slide is 0.05 at 30 degrees in the
  walk and 0.11 at 75 in the run.

Nothing yet.

- **Roll 2 splayed the hind legs** (walrus, 2026-12): `gait.walk` warned
  of a hind leg splay of 5.7 texels. Roll 1.2 removed the warning; slide
  0.03 to 0.08, sink at most 0.10.

- tiger: `measure` gave slide 0.02 and sink 0.01 texel at swing 18;
  the forelegs push 1.1 texels into the chest at full swing (`joints`), an
  overlap the owner accepted as the shoulder.
- tiger: a form with shorter legs (the cub) keeps the same footfalls and
  swing; scale the body motion's heave, surge and sway (texels) by its
  legs' length against the adult's, never the angles.

- grey_seal: the play data reads the stride from every part named
  `*leg*`, the hind flippers too, by the median. An eased slide, or a
  flipper swinging forward and back, made the flippers drift backwards
  in the air before landing: `measure` read a touchdown at 0.83 instead
  of 0 and a stride 20 % off.
- grey_seal: the hips sliding into the chest by the stride (an
  inchworm's compression) read as "folding looks broken"; a 2.7 Hz run
  as "too fast and jittery"; a head swinging 12 degrees as flinging.
  The whole body hitching forward as one, about 1.8 heaves a second at
  a run, fixed it.
- grey_seal: the arch only in the planted half and the lunge only in
  the other read as "two separate motions"; overlapping them as one
  wave fixed it. Spread over the whole cycle, though, the wave read as a
  "continuous circular motion" with no slow-downs: a slow galumph rests
  between heaves. The walk lies still for 0.25 of its cycle after each
  touchdown, the run for 0.1.

- **A neck box touching the front legs inside the chest** (hippopotamus,
  2026-12): `joints` reported the neck and the forelegs cracking and
  clipping (1.25 to 2.1 texels) in walk, swim and graze, all inside the
  chest. Ending the neck's back 2 texels inside the chest, clear of the
  legs, removed the false joint.

- **A tail flush with the rump** (cattle, 2026-12; the reviewer: "the
  tail clips a bit much on movement"). The tail hangs against the
  barrel's back face. A swing about z or forward about x drove it
  0.5 to 1 texel into the barrel at every step. Neither `measure` nor
  `joints` named it, because the boxes touch at rest. Now the tail
  only pitches backwards (`x` from -7 to -1).

- A hind foot that hangs from its heel behind the hip drives its toes
  into the ground when the hip turns forward-down (2 texels on the frog).
  In a short hop keep the foot level, the heel turned by minus the hip's
  angle, and stretch only part-way.

- **Flat flippers in `gait.walk`** (green sea turtle, 2026-12): not
  possible; see Shape.

- **A folded wing's pitch only twisted it** (common pipistrelle, update 1
  for #253, 2026-12): the crawl's wrists were keyed as rotation x of the
  folded arm wing. Blockbench turns x first, about the wing's own span, so
  with the wing folded down that twists it about its front edge and the
  wrist (the front bottom corner, under the shoulder) never moves: it slid
  the whole stance (0.51 texel), and `measure` does not see it, because a
  wing is no leg. A yaw (rotation y) would carry the wrist but swings the
  4-long plate like a pendulum, its back corner 0.69 texel into the ground
  at 10 degrees. The fix: keep the twist for the look and move the wing
  along the flank by position z, 0.75 of the stride over the stance
  (slide 0.03). Check a part that stands on the ground but is not a leg
  with `gait.contacts(model, "walk", {part: (touchdown, duty)}, stride)` and
  follow the real contact point, not the lowest corner, which jumps between
  the ends of a long edge.
- **A walk too short for its speed** (eurasian beaver, 2026-12-15,
  #268): swing 10 kept the legs apart but gave a stride of 0.11 blocks,
  4.7 cycles/s at the plan's 0.5 blocks/s. Swing 18 in 0.4 s: stride
  0.20, natural speed 0.49, 2.5 cycles/s; the hind foot brushes the
  lifting fore foot by 0.28 texel (`joints`), slide 0.02, sink 0.01.
  Set each gait's length to its stride over the plan's speed.

- **A hock read as a knee bent the wrong way** (mule, 2026-12): on a
  hind leg of two plain columns jointed at the hock (y 8), the hock
  flexing hoof-forward in the swing (+25 degrees) looked like a knee
  bending backwards to the reviewer. It is right for every hoofed
  animal (the stifle, the forward-bending joint, sits up in the flank).
  Say so in the hand-over before the reviewer asks.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `walk`).

None approved by the owner yet.

None called good by the owner yet.

None approved yet.

- **Timed to the plan's speed** (badger, 2026-12-15, #266): the walk's
  length is its stride over `behaviour.toml`'s walking speed (0.19 / 0.5 =
  0.38 s), so the page plays it as the game does at that speed, and the
  game picks walk or run by the clips' natural speeds (stride / length).
  Swing 18 -> 24 degrees on 2-texel legs: 3.6 -> 2.6 steps a second at 0.5
  blocks/s; slide 0.04, sink 0.01 texel.
