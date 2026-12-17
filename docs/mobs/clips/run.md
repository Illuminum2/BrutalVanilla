# run

A gait: the fastest on land, a gallop, bound or sprint, for chasing and
fleeing alike ([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references: a gallop is four
beats with a moment in the air, the hind feet landing one after the
other, then the fore feet. Heavy animals (bison, bear) keep the back
nearly level and rock little; light ones (ibex, deer) stretch and
gather. It is never the walk's footfalls played faster.

## Shape

Keyed by `gait.walk` with a table of its own, beginning with the left
hind foot like every gait of the mob. The bison's:

```python
GALLOP = {"hind_left": (0.0, 0.35), "hind_right": (0.1, 0.35), "fore_left": (0.45, 0.35), "fore_right": (0.55, 0.35)}
anim = mob.animation("run", 0.6, "loop")
gait.walk(mob, anim, GALLOP, swing=18, body=gait.body_motion(heave=0.25))
```

- Duty about 0.35 per foot, the pair of hind feet a tenth of the cycle
  apart, the fore feet a little under half a cycle after them.
- Swing 18 degrees on the bison, 21 on the ibex; the bison's cycle is
  0.6 s.
- **The body gets heave only on a heavy, short-legged mob.** The rocking
  goes onto head and hair as formulas at twice the cycle's rate:
  the bison's head `-8 + wave(-5, 0.3, -0.05)`, tail held up, ears back,
  beard and mane streaming with later phases.
- The posture of running (head low, tail up, ears back) is a constant
  offset in the clip. It fades with the gait.
- No scale: breathing is `breathe`.
- **A bound or half-bound** (marmot, 2026-12; small, short-legged
  animals: marmot, squirrel, hare, weasel). Both hind feet land together
  and push off, a moment in the air, then the fore feet, together (a
  bound) or a tenth of a cycle apart (a half-bound):

  ```python
  HALF_BOUND = {"hind_left": (0.0, 0.3), "hind_right": (0.0, 0.3), "fore_left": (0.45, 0.3), "fore_right": (0.55, 0.3)}
  RUN = 0.4
  gait.walk(mob, anim, HALF_BOUND, swing=22,
            body=gait.body_motion(pitch=wave(2.5, RUN, 0.05), heave=wave(0.3, RUN, -0.125)))
  curve(anim, "head", "rotation", x=-6 + wave(-2.5, RUN, 0.0))      # low, and level against the body's pitch
  ```

  A bound rocks once a cycle, not twice: a number for `pitch` or `heave`
  is phased for a walk (twice a cycle, from the fore footfalls), so give
  both as a `wave` of the cycle's length. Phases that fit the table
  above: pitch 0.05 (the nose highest at 0.2 of the cycle, while the
  hind feet push; lowest at 0.7, on the fore feet), heave -0.125 (the
  body highest at 0.375, in the air between). The marmot: slide 0.04,
  sink 0.04 texel at most, no warning, stride 0.5 blocks on legs 2 and 3
  texels long.
- **The pace** (dromedary, 2026-12): `gait.PACE` (same-side pairs
  together, duty 0.45) with `swing=24, lift=3, body_motion(roll=4,
  heave=0.3, sway=0.3)`, 0.75 s: 2.76 blocks a cycle, slide 0.08 texel.
  The camel's travelling gait; its gallop is only in `dash`.

Chicken (2026-12): a two-legged grounded run is the walk's alternation
with shorter contact, `{"left": (0.0, 0.45), "right": (0.5, 0.45)}`,
0.4 s, swing 32; the posture is a constant pitch given to `body_motion`
as a function (`pitch=lambda t: -8 + 1.5 * cos(4 pi t / 0.4)`), so the
legs are solved under the tipped body: slide 0.06, sink 0.02 texel.

- **A running trot** (platypus, 2026-12-11): `gait.TROT`, swing 24 on 2-texel legs, cycle 0.4 s, heave 0.15; slide 0.03, sink 0.02 texel.

## What went wrong before

- **Fore and hind legs of a side close together** (fennec, 2026-12): on
  a 7-texel body with the legs 3 texels apart, swing 24 and 22 warned of
  the legs overlapping (0.65 and 0.36 texel); 18 is clean, slide 0.01,
  sink 0.04 texel. The walk the same: 25 and 22 warned, 18 clean.

- **Pitch in a gallop sinks the fore feet** (bison, 2026-12): with
  `pitch=1.5, heave=0.4` a forefoot sank 0.99 texel and two legs left
  their sockets; one degree of pitch alone sank it 0.7. `heave=0.25`
  alone: 0.10, no warning. The mountain bear the same: `heave=0.3` alone
  kept every foot under 0.15.
- **Too much of everything** (ibex, 2026-12): swing 27, pitch 3, heave
  0.4 gave warnings; 21, 2 and 0.3 are clean, slide 0.03 texel.
- **A table of the walk with a longer stride** reads as a fast walk.
  Write the gallop's table.
- **Pitch is not always the fault** (marmot, 2026-12): on the bison a
  degree of pitch sank a forefoot 0.7 texel. That was pitch as a number,
  phased twice a cycle. As a `wave` once a cycle, timed to the bound,
  2.5 degrees sank the marmot's feet 0.04 at most.
- **Legs of one side overlapping** (marmot): at swing 26 the tool warned
  of fore and hind leg overlapping by 0.22 texel (the shorter fore legs
  swing 37 degrees then); 24 still warned once the body pitched, 22 is
  clean. On short legs set two texels apart, start near 22.
- **A cat's gallop** (domestic cat, 2026-12): a half-bound, the hind
  feet 0.06 apart and the fore feet 0.1 apart, duty 0.3, swing 24,
  `pitch=wave(2.5, RUN, 0.05)`, `heave=wave(0.3 * k, RUN, -0.125)` in
  a 0.4 s cycle: 2.2 blocks a second, no warning. The same clip keys the
  kitten on legs 3 texels long, no warning.
- **A bound with a long flight** (European rabbit, 2026-12-11): each foot
  down only 0.25 of a 0.4 s cycle, fore feet at 0.40 and 0.48, swing 28,
  lift 1.3: slide 0.06, sink 0.04 texel, 1.05 blocks a cycle. The fore
  legs swing up into a head that hangs low over them (1.4 texels in
  `joints`): hold the head level and draw it forward (`pos(0, 0.5,
  -0.4)`), not down; ears laid back 40, the tail up 30.

- **A gallop where the animal lurches** (walrus, 2026-12): the reviewer
  noted that walruses do not hurry with the fore flippers landing in turn,
  nor so evenly. Its run is now a half-bound, hind pair then fore pair
  each nearly together (`LURCH`), with body heave, pitch and yaw given as
  functions of time with a second harmonic, so the rise is fast and the
  sag slow; swing 9, slide 0.09, sink 0.13 at most. The loop is one
  stride, so the unevenness has to be inside the stride.
- tiger: a rotary gallop (hind left 0, hind right 0.1, fore right 0.45,
  fore left 0.57, duty 0.3, 0.5 s, swing 24) measured slide 0.08 and sink
  0.04; a form with shorter legs (the cub) keeps the angles and scales the
  heave by its legs' length. At the plan's 8.5 blocks/s (#253): duty 0.25,
  swing 30, 0.28 s, slide 0.12, sink 0.07.
- grey_seal (a body-contact galumph, no legs standing): see
  [walk](walk.md). The run is the walk's heave with a longer stride and
  a higher lunge, 1.8 heaves a second; 2.7 read as jittery.

- **Legs too close for a long swing** (saiga antelope, 2026-12): with
  2x2 legs 6 texels apart, swing 24 in the gallop and the trot gave
  "overlap by up to 1.1 texels" warnings (walk at 22: 0.42). Putting the
  legs flush with the body's ends (8 apart) cleared every warning at the
  same swings: slide 0.07, sink 0.04 at most. The warnings are only in
  `gait.walk`'s result lines, not in `build` or `measure`: print them.

- **Short legs** (capybara, 2026-12): on 4-texel legs the bison's
  gallop table at swing 22 with `heave=0.25` stays clean (slide 0.04,
  sink 0.10 texel); the stride is only 0.57 blocks a cycle, so the game
  plays it fast.

- **A short stride played far too fast** (eurasian beaver, 2026-12-15,
  #268): swing 9.5 on 3-texel legs gave a stride of 0.19 blocks, so the
  game galloped 9.1 cycles/s at the plan's 1.7 blocks/s and the walk and
  run speeds sat so close that the walk speed picked the run. Duty 0.3
  and swing 22 in 0.3 s: stride 0.53, natural speed 1.76, 3.2 cycles/s;
  slide 0.08, sink 0.09 texel, the legs of a side meet by 0.07 texel in
  `joints` although `gait.walk` warns of 0.9.

## Examples

None the owner has called good yet. The bison's and the ibex's
(`mobs/<id>/build.py`, `run`) are clean in `measure`.

Went wrong on the rhinoceros (2026-12): its gallop began with the right
hind foot, the walk and the trot with the left one, and nothing warns
about it. Mirroring the table (swap `_left` and `_right`) keeps every
figure in `measure` and makes the gaits agree in the fade.

The rhinoceros keeps `pitch=0.6` with `heave=0.25` on short pillar legs:
sink 0.05, slide 0.10, no warning. A little pitch is not always too
much; measure it. At the plan's speed (#253) both rhinoceroses run at duty
0.28, swing 28 (white) and 26 (woolly): slide 0.17, sink 0.11 at most; duty
0.25 sank a foot 0.21 to 0.29.

The dire wolf's lope (2026-12) is a rotary gallop: hind left, hind
right, fore right, fore left, round the body
(`{"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_right": (0.45, 0.3), "fore_left": (0.55, 0.3)}`),
swing 26, cycle 0.5 s, with the bound's once-a-cycle body motion
(`pitch=wave(2.0, 0.5, 0.05)`, `heave=wave(0.3, 0.5, -0.125)`): slide
0.06, sink 0.03 texel at most, no warning, on its pup too.
The common ostrich's (2026-12) is the first biped run: the walk's two
legs half a cycle apart at duty 0.35, swing 32, a 0.5 s cycle, `heave=0.4`
and `roll=1`; the shank folds back at the ankle in the swing (`foot_*`
rotation, up to 75 degrees, sin squared over the swing), slide 0.11,
sink 0.11. The young form's shorter legs got the heave and the fold
scaled by its hip height (0.41): with the full fold its toes dipped 0.84
texel.
The otter (2026-12-09), a mustelid half-bound on 2-texel legs: `{"hind_left": (0.0, 0.28),
"hind_right": (0.05, 0.28), "fore_left": (0.45, 0.25), "fore_right": (0.58, 0.25)}`, 0.45 s,
swing 26, `body_motion(pitch=wave(3, RUN, 0.05), heave=wave(0.3, RUN, -0.125))`: slide 0.04,
sink 0.04, no warning; the cub's shorter torso the same.
The hippopotamus's (2026-12) is a trot, not a gallop: the diagonals
together (0.02 apart), duty 0.42, swing 20, `heave=0.5, pitch=0.8`;
`measure`: slide 0.03 to 0.06, sink 0.02.
The domestic sheep's (2026-12) is a gallop on the `GALLOP` table, swing
24, heave 0.2, a cycle of 0.5 s: slide at most 0.05 and sink at most
0.09 texel on every form (ewe, ram, lamb), because the legs are the
same 8 texels long on all three.
A rotary gallop (lion, 2026-12): the hind feet a tenth of a cycle apart,
then the fore feet the other way round, each down 30 %:
`{"hind_left": (0.0, 0.3), "hind_right": (0.08, 0.3), "fore_right": (0.42, 0.3), "fore_left": (0.52, 0.3)}`,
0.5 s, swing 24, `heave=0.25` alone: slide 0.12, sink 0.08 at most, no
warning, on legs 10 and 11 long; the cub's (legs 7 and 8) the same
clip, slide 0.10. At the plan's 8.5 blocks/s (#253): swing 30, 0.28 s,
duty still 0.30, slide 0.22, sink 0.14; duty 0.25 sank a foot 0.31.
**A hop** (common frog, 2026-12): a leap of 1.5 blocks in 0.7 s, duty
0.45, an arc 4.5 texels high, nose up 18 degrees at the push, the hind
legs stretched straight back (hip -160) at a quarter of the flight and
folded again by three quarters. Keyed as a timeline like the frog's
walk ([walk](walk.md)), slide and sink 0.

**A lunge for stride on very short legs** (badger, 2026-12-15, #266): the
game turns the legs once per stride of distance, so at the plan's 5.8
blocks/s a 0.61-block bound cycled 9.5 times a second; the clip's length
only moves the gait selector (natural speed = stride / length), so set it
to stride / plan speed. On 2-texel legs a duty under 1/3 makes the
swing double back in the air, and `read_stride` then writes a wrong
stride (0.171 for 1.0). What worked: duty 0.3, `stride=1.0`, and the body
surging forward in each leap, `surge=wave(0.65, cycle / 2, -0.33)` with
`heave=0.15, pitch=wave(2, cycle, 0.1)`: 5.8 bounds a second, slide 0.11,
sink 0.04 texel, no warning. Tune the surge's phase in steps of 0.01 (the
pairs are 0.45 of a cycle apart, not 0.5): at -0.30 and -0.35 a foot sank
0.17 and 0.24. The hind claws dip 1.2 texels into the torso at touchdown.
