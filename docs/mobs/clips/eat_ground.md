# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

Differs by animal; take it from `behaviour.md`:

- Bear (brown, polar): holds the food down between the forepaws and
  tears at it with backward jerks of the head, chewing between (head
  nods; no jaw part).
- Cat (general knowledge): crouched over the food, the front low, the
  head down at it; a cat chews with its side teeth, so the head tilts to
  one side to shear, and now and then to the other.

General knowledge: an otter carries a large fish to the bank, pins it with the front paws and
eats it head first, chewing with the head turned to the side (the back teeth). A badger snuffles
along the ground and bites at what it finds.

- **Walrus**: roots in the sea floor for clams, the snout down, sweeping
  side to side, the whiskers feeling; the clams are sucked out (Wikipedia).
  On land this reads as rooting in the ground.
- A bear or badger digs and licks up; a boar roots with the snout.

- **Big cats** lie down to feed, sphinx-like, the forepaws round the
  carcass to hold it; they tear with tugs of the head up and back, the
  head tilted to shear with the side teeth (carnassials), the jaw working;
  they get up when done (general knowledge; grazers stand and crop
  instead: see [graze](graze.md)).

- **Crocodile**: bites and swallows with the head tossed back.
- **Seals**: swallow small fish whole; a bigger one is grabbed, shaken
  and tossed up to be swallowed head first (general knowledge).

A chicken (from memory): two or three backward scrapes with one foot,
then the other, a step back, and quick pecks at the scraped spot with the
head up between them; over and over while it feeds.

General knowledge: a gull snatches a scrap with a quick peck, tugs and shakes it, then throws the head up to gulp it down whole.

From general knowledge: a meat-eater or omnivore lowers the front and
the head to the food, bites, tugs it up and back with a twist of the
head, and chews; it lifts the head to swallow at the end.

Carnivores at a kill: the front lowered, the head down at it, tearing tugs
up and back with a twist of the head to shear with the side teeth.

From memory: a raptor stands on its prey and tears with the beak, tug,
tug, pull up and back; a vulture has no prey under its feet and thrusts
its long bare neck deep into the carcass instead, the wings half open
against the others; a carnivore on four legs tears with the head low
and the forelegs braced. All swallow with the head raised, in jerks.

From memory: a big cat crouches over the kill, the head down at it,
tearing with short tugs and shearing with the side teeth, the head
tilted.

A frog (common frog, general knowledge): it turns to the prey, the head
dips a little, the mouth opens, and the tongue flips out and back in a
fraction of a second. Then it gulps, often blinking its eyes down to
help swallow.

From memory: cats crouch over the kill and tear with tugs up and back,
the head tilted to shear with the side teeth.

From memory of big cats: it lies on its belly over the kill like a
sphinx, the forepaws round it, and tears with tugs up and back, the head
tilted to shear with the side teeth.

Dire wolf (2026-12): From general knowledge of wolves and cats: the animal stands braced over
the food, the front lowered, the head down; it bites, then tears with a
tug of the head back and up, often twisted to shear with the side teeth.

## Shape

**The bears'**, 4.4 s: down to the eating pose by 0.8 s, hold to 3.6 s
with the loop section `[1.05, 3.45]` (three tears,
`6 * max(0, sin(2 * pi * (s - 0.4) / 0.8)) ** 3` up and `wave(5, 0.8)`
sideways), up again by 4.3 s. `Timeline(..., ground=True)` keeps the paws
on the ground.

- The brown bear: the front 12 degrees down about the hind hips, the
  forepaws 12 forward; the head 20 degrees down about its top back edge,
  half a texel forward (update 4; before: 3, 8 and 40 about a pivot low
  in the skull, 2.5 forward, which opened a notch, below).
- The polar bear: the front 10 degrees down about the hind hips, the
  forepaws 24 forward; the neck (a part carrying the head) 14 degrees
  down, the head 20 more on it.

**The domestic cat's** 4.4 s, its feet planted (`Timeline(planted=LEGS)`):
down to the food by 0.6 s, the loop section 0.9 to 2.5 s, up again by
4.3 s.

- The pose: the body 1.5 k texels down and pitched 6 degrees down about
  the hind hips, the legs `pos(0, 1.5 k, 0)` drawn up into it, the head
  pitched down (`rot(-45)`) and moved down and forward.
- Chewing: the head's pitch `wave(4, 0.4, -0.25) + 4` (a bite each
  0.4 s) and its roll `wave(14, 1.6)` (the tilt to one side, then the
  other), both inside `between(..., 0.7, 3.5, fade=0.2)`.
- Claim only the head (the bear: the neck and the head): the ambients go
  on on the ears and tail.

The otter's 3.6 s, only head and tail keyed (the paws stay planted, so nothing slides):

1. **Way in**, 0 to 0.5 s: the muzzle down, `head=rot(-28) + pos(0, -0.3, -0.3)`.
2. **Hold**, 0.7 to 2.9 s: a bite and a tug, `between(wave(-5, 0.6, 0.25) - 5, 0.7, 1.5,
   fade=0.15)`, then chewing nods `between(wave(3, 0.3), 1.6, 2.9, fade=0.25)` with the head
   rolled 16 and turned -8 degrees to the side (`between(16, 1.5, 2.9, fade=0.3)`).
3. **Way out** to 3.4 s, still to 3.6.

```toml
[play]
eat_ground = { loop = [0.7, 2.9], claims = ["head"] }
```

`Timeline(..., tolerance={"rotation": 0.05, "position": 0.01})` closes the loop section; the
seam kink is 10 degrees per second.

1. **Way in**, about 1 s: the head down (walrus 14 degrees, with an
   offset of 1.5 texels forward and 0.5 down so the neck stays out of the
   chest).
2. **The loop section**: one sweep of the snout to each side (6 degrees
   over 1.8 s) with the chin working six times in it (2 degrees, 0.3 s).
   Ends a whole sweep apart, so the seam has a jump of 0.06 degrees.
3. **Way out**, about 1 s.

```toml
[play]
eat_ground = { loop = [1.2, 3.0], claims = ["head", "jaw"] }
```

The tiger's, 6.0 s, `Timeline(ground=True)`:

1. **Lying down**, 0 to 1.3 s: `FEEDING`, the lying pose (body 7 down,
   forelegs out 90 degrees) with the head down 15 and forward.
2. **Tearing**, the loop section 1.8 to 3.8 s, two rounds:
   ```python
   head x = between(wave(7, 1.0, -0.25) + 7, 1.6, 4.6, fade=0.2)   # tug up and back
   head z = between(wave(10, 2.0), 1.6, 4.6, fade=0.2)             # tilt to shear
   jaw x  = between(wave(-8, 0.5) - 8, 1.6, 4.6, fade=0.2)         # chewing
   ```
3. **Getting up**, 4.6 to 5.8 s, back to rest.

The grey seal's, 3.8 s: down to the food in 0.6 s (the way in); the hold
0.6 to 3.0 s grabs (jaw open 18 degrees, the upper head lifting 8), shakes
twice (`head` yaw `wave(14, 0.4)` from 1.0 to 1.8 s), tosses up (neck
14, head 22, jaw open 22) and swallows, back down; then up to rest.
`[play]` `eat_ground = { loop = [0.6, 3.0], claims = ["neck", "head", "jaw"] }`.

- Measure the reach with `measure --pose`: the grey seal's first try sank
  the head 5.6 texels into the ground; neck -11 and head -6 degrees put
  it on the ground (0.1 below).

The chicken's (`mobs/chicken/build.py`, `eat_ground`), 5.0 s, loop
section 0.4 to 4.4 s, claims `head`, `leg_right`, `leg_left`:

- 0 to 0.4 s: into a look pose, the body tipped 8 degrees nose down with
  the legs turned back by the same so they stay upright, the head down 18.
- 0.6 to 2.4 s: each foot scrapes twice: forward and up (22 degrees on the
  look pose's leg angle, lifted 0.8 texel, ease out), then back along the
  ground (-24, 0.2 texel up, ease in), 0.2 s each.
- 2.8 to 4.0 s: the body tips forward as far as a peck needs (the least
  tilt that brings the beak within 0.4 texel of the ground, computed from
  the form's own beak and pivots, so the rooster and the chick fit), two
  pecks of 0.6 s: `-30 * sin(pi * c / 0.6) ** 2` on the head's pitch.
- back to the look pose at 4.4 s, to rest at 5.0 s.

Peck at 0.25 s, two tugs (TUG, PECK every 0.3 s) as the loop section 0.25 to 1.45 s, then GULP with head jerks and back to rest.

- Key the tugs without `lag`: a lagged tail is still moving at the loop's start and the seam does not close (`check`: tail 1.7 degrees).
- A hold of one tug (0.6 s) is too short: `check` wants at least 1 s and a third of the longer way.
- Fit the peck's body angle to the legs per form (gull adult -46, chick -28) so the bill reaches the ground and not through it.

1. **Way in**, 0.5 to 0.6 s: the front low (`body=rot(-10,
   about=HIND_HIPS)` and a little down), the head about 45 degrees
   down; `Timeline(..., planted=LEGS)` keeps all four feet on their
   spot.
2. **Hold**, the loop section: tugs `x=wave(6, 0.5, -0.25) + 6` and a
   twist `z=wave(7 to 8, 1.0)`, faded in and out with `between`; at
   least two seconds, a whole number of the periods.
3. **Way out**, 0.5 s: the head comes up.

```toml
[play]
eat_ground = { loop = [0.75, 2.75], claims = ["head"] }
```

- Way in 0.6 s: the body 1.5 texels down and nose down 6 degrees about the
  hind hips, the head 45 down, all feet `planted`.
- Hold 2 s: four tugs, head pitch `wave(6, 0.5, -0.25) + 6`, yaw
  `wave(5, 0.5)`, roll `wave(8, 1.0)`. Claims the head.
- Way out 0.6 s.

1. **Way in**, about 0.5 s: tipped forward, the head (or neck) down.
2. **The hold**, the loop section: two rounds of bite with small tugs
   (a `wave(8, 0.24)` on the head's pitch) and a pull up and back, one
   every 1.2 s, from the bottom of a bite to the bottom of the next.
3. **Way out**: the head up to swallow in jerks (a fast `wave` on the
   neck or head), then rest.

```toml
[play]
eat_ground = { loop = [0.72, 3.12], claims = ["neck", "head"] }
```

- With a neck part, the reach is the neck's: slide it out of the body
  along its own line (a position offset) as well as tipping it, so the
  head reaches the ground without tipping the body far.

The lion's (`mobs/lion/build.py`, `eat_ground`), 4.8 s, all legs planted:

1. **Way in**, to 0.7 s: `feeding`, the body 2 texels down and 6 degrees
   nose down about the hind hips, the head 40 degrees down and 2 texels
   forward, the legs drawn up 2 texels.
2. **Hold** (loop 1.0 to 3.8 s, two head twists of 1.4 s): small tugs,
   head `x 2.5 + wave(2.5, 0.7)`, `y wave(1.5, 0.7)`, `z wave(3, 1.4)`,
   the jaw chewing `wave(5, 0.35) - 5`.
3. **Way out**, to 4.6 s.

The frog's, 1.2 s, played through once (no loop section):

- 0 to 0.25 s: the jaw drops 35 degrees at the front, the head dips 6.
- 0.32 s: the tongue rises a texel into the open mouth, still inside.
- 0.40 s: out, scaled 4 times along its length from its root, and turned
  up 30 degrees against the open jaw and the dipped head, so it shoots
  out nearly level.
- 0.52 s: back in; the jaw shuts by 0.62 s.
- 0.7 to 1.15 s: the gulp, the jaw's scale y up by 0.35 and back.

Claims head, jaw and tongue.

The lynx's, 4 s: into the crouch by 0.6 s, the loop section 1.0 to 3.0 s
with tugs (`wave(6, 0.5)` pitch, `wave(5, 0.5)` yaw, `wave(8, 1.0)` roll
on the head), back to rest by 3.9 s. The legs planted.

The sabre-toothed tiger's, 6.0 s (after the tiger's in PR #124):

1. **Lie down**, to 1.3 s: the body down onto the ground, forelegs
   straight forward, hind legs folded forward along the flanks.
2. **Tearing**, the loop section 1.8 to 3.8 s: head pitch
   `between(wave(7, 1.0, -0.25) + 7, 1.6, 4.6, fade=0.2)`, roll
   `wave(10, 2.0)`, the jaw `wave(-10, 0.5) - 10`.
3. **Get up**, 4.6 to 5.8 s.

```toml
[play]
eat_ground = { loop = [1.8, 3.8], claims = ["body", "head", "jaw", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

Dire wolf (2026-12): The dire wolf's, 3.6 s, legs planted: the body tipped 6 degrees nose
down about the hind hips, the head down 58 with a position offset down
and forward (`rot(-58) + pos(0, -2.2, -2.6)`; without the offset it
sank 1.3 texels into the chest). The hold 0.7 to 2.7 s is two tugs.

```python
tug = lambda period, amount: lambda t: amount * (1 - np.cos(2 * np.pi * (t - 0.7) / period)) / 2
t.add("head", "rotation", x=between(tug(1.0, 12), 0.7, 2.7, fade=0.05), z=between(wave(6, 1.0, -0.7), 0.7, 2.7, fade=0.2))
t.add("jaw", "rotation", x=between(tug(0.5, -14), 0.7, 2.7, fade=0.05))
```

- A `1 - cos` shape starts and ends each tug with no offset and no
  speed, so the loop section's seam is smooth.

## What went wrong before

- **A notch between neck and body** (brown bear, 2026-12, seen in the
  game lab, #385): the head turned 40 degrees about a pivot low in the
  skull and slid 2.5 texels forward, so its back's top edge stood 4.2
  texels out of the chest. `joints` said gap 0, as the bottom edge still
  touched; only its exposed area (139 square texels) told. Turn the head
  about its top back edge (`rot(-20, about=(0, 17, -11))`), so that edge
  stays in the chest, and get the reach from the body's dip: exposed 11,
  no notch, the mouth as low as before. Pulling the head back without
  the dip put the skull 2.9 texels into the forelegs.
- **A form's head angle** (domestic cat kitten, 2026-12): the adult's
  -45 degrees put the kitten's muzzle 1.3 texels into the ground; -25
  puts it on the ground. Keep the angle per form.
- **The neck leaving the chest** (polar bear, note 18): a neck box in
  the head swings out of the chest when the head goes down and forward.
  A narrower neck (6 instead of 10, so it passes between the forelegs),
  bent 10 degrees down with the head, and less forward travel (2.5
  instead of 3.5 texels) cut the neck surface showing from 146 to 59
  square texels.
- **Fillers rejected** (polar bear, notes 20 to 24): a filler turning
  less than the neck rose above the neck's top line, and two pieces read
  as two necks. What worked: one neck box as its own part on the body,
  carrying the head, pivoted where its top leaves the chest's front (its
  back end swings down into the chest, no gap); the head turns further
  on it (neck 14, head 20 more), and the front of the body dips 10
  degrees about the hips with the forepaws 24 forward. Neck surface
  newly showing 146 -> 18 square texels. Every other clip's head keys
  moved to the neck, so they move as before.

Nothing yet.

- **A sweep too wide pushes the neck through the chest** (walrus, 2026-12):
  a yaw sweep of 12 degrees with the head down was a new penetration in
  `joints`; 6 degrees and the forward offset cleared it.
- **The tusks go into the ground** while rooting (walrus): about 1 texel
  at the tips. Kept on purpose, as digging into the sediment.

- tiger: with the head down 34 degrees the skull went 2.9 texels below
  the ground (`measure --pose feeding`); a lying animal's head needs far
  less pitch than a standing one's: 15 degrees and 1.5 texels up.
- tiger: the head rests on the outstretched forepaws, 3 texels deep at
  most; accepted as the paws round the kill.

- Gull: first peck put the bill 0.6 texel into the ground; found with `measure --pose peck` (lowest point).

Nothing yet from a reviewer.

- **Too much head motion** (lion, note 7): tugs of 6, 4 and 8 degrees
  "shake his head that much it looks weird". About 2.5, 1.5 and 3 read as
  tearing.
- **A mane hung from the head swings into the chest and legs** (lion,
  note 6): with the head 45 degrees down, the 12-high mane box went 2.5
  texels into the forelegs and chest. Turn the mane part forward against
  the head's tilt (12 degrees; 30 opened a 3-texel gap) and reach the
  head out (2 texels): penetration under 0.3, gaps under 0.2.

- The tongue followed the open jaw and the dipped head down, 43 degrees,
  and stuck into the ground (common frog, note 17). Turn it up against
  them.
- A tongue that leaves a closed mouth pops out of the jaw's face. Open
  the jaw first and lift the tongue into the opening before it extends.

- **The head down into the forelegs** (ocelot, 2026-12): with short legs
  and a head 42 degrees down, `joints --animation eat_ground` showed the
  head 1.2 texels into both forelegs. Moved the head 1.9 texels forward
  in the pose instead of 0.4.

- **The head in the forepaws** (sabre-toothed tiger): forelegs laid
  forward stand as high as they are deep, so a head carried low sinks
  into them. Lift the head by the paws' height (4 texels on 4-deep
  legs) and spread the forepaws a texel when long teeth hang between
  them; check `joints --animation eat_ground` for "apart at rest".
- **The cub's head at the adult's lift** floated off the chest: in a
  form with a scaled pose, give the lying head one fixed height of its
  own instead of the adult's lift scaled or added to.

Dire wolf (2026-12): - **A faded sine at the seam** (dire wolf, 2026-12): the head's
  `wave(7, 1.0) + 7` faded in and out at the hold's ends kinked the seam
  by 19.6 degrees per second; the `1 - cos` tug brought it to 7.4.
- **Lowering the chest draws the front legs in** (dire wolf): the body
  tipped 9 degrees about the hind hips pushed the planted front legs
  2.4 texels into the chest; 4 degrees and a longer reach of the head
  keep them under a texel.
- **The head in the chest during the tugs** (dire wolf, note 10): with
  the head 1.6 forward the tug back and the twist put the back of the
  skull 0.6 texel into the chest (1.6 with the rest overlap). The head
  2.6 forward (0.07) and the body 6 degrees down, which the contributor
  asked for; the front legs' tops then go 1.36 into the chest, hidden
  inside it.
- **The lowered head looks cut off** (dire wolf, note 11): with the head
  2.6 forward its flat back showed with nothing behind it. A neck filler
  of its own (6x6x5, hidden in the chest's front, pivot at its back top
  middle), `neck=rot(-36) + pos(0, -0.2, -1.4)` in the feeding pose,
  fills it: neck to head gap 0, new penetration 0.96 at most.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `eat_ground`).

None approved by the owner yet.

None called good by the owner yet.

None approved yet.
None the owner has called good yet: the brown bear's (`mobs/bear`), the
polar bear's (`mobs/polar_bear/build.py`, `eat_ground`) and the domestic
cat's (`mobs/domestic_cat/build.py`, `eat_ground`).

The lynx's and the ocelot's (2026-12), neither called good by the owner
yet.

Dire wolf (2026-12): None the owner has called good yet. The lynx's (`mobs/eurasian_lynx`)
crouches; the dire wolf's (`mobs/dire_wolf/build.py`) stands braced.
