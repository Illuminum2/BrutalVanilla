# trot

A gait: diagonal pairs of legs together, between the walk and the run
([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-09, from the red deer and the reindeer.

## What the animal does

General knowledge: deer, horses and most hoofed animals trot on
diagonal pairs; the body bobs twice a cycle, the head nods less than in
the walk and is carried a little higher. Caribou and reindeer trot for
hours on their migrations, so the trot is their travelling gait.

From memory, not yet checked against footage: the diagonal legs move as
pairs (left hind with right fore, then right hind with left fore), each
foot down a little under half the cycle, so there are two short moments
with no foot down. The body bounces twice per cycle; the head is held
steadier than in the walk, the tail often lifted a little. Antelopes,
deer and horses trot; bears and camels do not (they pace).

From memory, not yet checked against references: diagonal pairs land
together, the left hind with the right fore, then the right hind with
the left fore. The back stays level; the body bobs once for each pair.
Cattle trot heavily and briefly: to hurry after the herd, or for a
few strides when hurt or startled before they break into a gallop.

Diagonal pairs land together: dogs, wolves, foxes, horses and deer at
middle speed. Wolves trot for hours (their travel gait) with the back level
and the head steady, a little below the back. Bears and cats seldom trot.

From memory, not checked against footage: diagonal pairs land together
(left hind with right fore), with a short moment in the air between the
pairs at speed. Antelopes and deer trot with the head carried lower than
in the walk.

Dire wolf (2026-12): From general knowledge of dogs and wolves, not measured: a two-beat
gait, the left hind and right fore foot landing together, then the
other pair, each foot down a little under half the cycle. It is the
long-distance gait of canids, horses and deer; the back and the head
stay level, much steadier than in the walk. Bears do not trot.

## Shape

```python
anim = mob.animation("trot", 0.6, "loop")
gait.walk(mob, anim, gait.TROT, swing=22, lift=1.5, body=gait.body_motion(pitch=0.6, heave=0.2))
curve(anim, "neck", "rotation", x=6 + wave(1.5, 0.3, -0.1))    # carried a little higher
curve(anim, "head", "rotation", x=-3 + wave(1.5, 0.3, -0.2))
```

| Mob | Length | Swing | Stride, speed | Slide |
|---|---|---|---|---|
| Red deer (legs 15 and 18 to the pivot) | 0.7 s | 22 | 1.89 blocks, 2.7 blocks/s | 0.07 texel |
| Reindeer (legs 13 and 14 to the pivot) | 0.6 s | 22 | 1.49 blocks, 2.5 blocks/s | 0.06 texel |

- `gait.TROT` starts with the left hind and right fore down at 0, as the
  walk's table starts with the left hind, so the game can fade between
  them.
- Nods and bobs at half the cycle (two a cycle), the ears and tail late.

Keyed by `gait.walk` with the diagonal pairs, beginning with the left
hind foot like every gait of the mob. The addax's:

```python
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
anim = mob.animation("trot", 0.7, "loop")
gait.walk(mob, anim, TROT, swing=20, body=gait.body_motion(heave=0.3, roll=0.5))
half = 0.35
curve(anim, "neck", "rotation", x=2 + wave(-1.5, half, -0.05))     # against the bounce: the head stays level
curve(anim, "tail", "rotation", x=-15 + wave(5, half, -0.25))
```

- Duty 0.45; swing 20 on legs of 10 and 11 texels gives a stride of
  1.07 blocks, about 1.5 blocks per second at 0.7 s: between the
  walk's 0.67 and the gallop's 3.6.
- The bounce comes twice per cycle, so the head's and tail's formulas
  run at half the cycle's length.
- Slide 0.03, sink 0.02 texel, no warning, with heave 0.3 and roll 0.5.

Keyed by `gait.walk` with a table of its own, the left hind foot first.
The cattle's, 0.7 s:

```python
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
gait.walk(mob, anim, TROT, swing=16, body=gait.body_motion(pitch=1.0, heave=0.3 * k))
curve(anim, "tail", "rotation", x=-8 + wave(4, 0.35, -0.2))     # held a little out, backwards only
```

- Duty 0.45: below a half, so there is a short moment with no foot down
  between the pairs.
- Same swing as the walk. The gait reads by its pairs, not by a
  bigger stride.
- Posture as a constant offset, for example tail and ears a little
  back. It fades with the gait.

- `gait.walk(mob, anim, gait.TROT, swing=26, body=gait.body_motion(heave=0.3, roll=0.5))`
  on the wolf's 8-texel legs: duty 0.45, a short float; slide 0.04, sink 0.03.
- Cycle 0.6 s; the head held 4 degrees down with a nod of 1 at each
  footfall, ears a little back, the tail low and swinging.

Keyed by `gait.walk` with a table that begins with the left hind foot,
like the walk and the gallop:

```python
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
anim = mob.animation("trot", 0.6, "loop")
gait.walk(mob, anim, TROT, swing=24, body=gait.body_motion(heave=0.25, pitch=0.4))
curve(anim, "neck", "rotation", x=-10 + wave(2, 0.3, -0.1))     # head low, two nods a cycle
curve(anim, "nose", "rotation", x=wave(6, 0.3, -0.35))          # loose parts bounce late
```

- Duty 0.45: below a half, so each pair has a moment in the air.
- The rocking is twice a cycle, once per diagonal pair: formulas on head,
  nose, ears and tail have half the cycle's period.
- The posture (head low, ears half back) is a constant offset in the clip.

Dire wolf (2026-12): Keyed by `gait.walk` with `gait.TROT`, which begins with the left hind
foot like `WALK`. The dire wolf's:

```python
anim = mob.animation("trot", 0.6, "loop")
gait.walk(mob, anim, gait.TROT, swing=24, body=gait.body_motion(heave=0.2, roll=0.6))
curve(anim, "head", "rotation", x=-10 + wave(-1, 0.3, -0.05))   # carried low and still
curve(anim, "tail", "rotation", x=-25 + wave(3, 0.3, -0.25), y=wave(4, 0.6, -0.25))
```

- Swing 24 on legs 7 and 8 texels long, a little more than the walk's
  20: stride 0.94 blocks per 0.6 s (1.6 blocks per second, between the
  walk's 0.54 and the lope's 3.0).
- Little body motion: heave 0.2 and roll 0.6. The steadiness is the
  look of the trot.
- The posture (head low, tail out, ears a little back) is a constant
  offset; the head's nod at twice the cycle is a degree at most.

### Domestic pig

From general knowledge, not measured: dogs, horses, deer and pigs trot
on diagonal pairs (left hind with right fore), each pair landing
together, with a short moment of suspension at a brisk trot. A farm pig
trots in short bursts when it hurries to food, its upright ears flapping
with every step.

Keyed by `gait.walk` with a table that starts with the left hind foot,
as every gait of the mob, so the fade from the walk keeps the legs in
step:

```python
PIG_TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
anim = mob.animation("trot", 0.5, "loop")
gait.walk(mob, anim, PIG_TROT, swing=24, body=gait.body_motion(pitch=1.0, heave=0.5))
```

- Duty about 0.45 per foot; the pig's cycle 0.5 s, swing 24 degrees
  (walk 18): stride 0.73 blocks against the walk's 0.38.
- The bounce is the body's `heave` at twice the cycle's rate; ears and
  tail ride on it at that rate (`wave(..., 0.25, phase)`), a later
  phase for the ears so they flap after the body.
- The posture of hurrying (tail a little up) is a constant offset.

## What went wrong before


- **Legs of one side meeting** (saiga antelope, 2026-12): in a trot the
  fore and hind foot of one side swing towards each other at the same
  moment, so the overlap the tool warns about really happens: 1.13 texels
  with 2x2 legs 6 apart at swing 24. Set them 8 apart (flush with the
  body's ends).

A gait: the two-beat gait between walk and run, for hurrying
([vocabulary](../../../style/animations.toml)). Draft, 2026-12, from the
mule.

## What the animal does

Hoofed animals with long legs trot on diagonal pairs (left hind with
right fore), with a short float between the beats (memory). The head
stays nearly still; it nods in the walk and the gallop, not in the trot.

## Shape

Keyed like the walk with `gait.walk` and its own table, never the
walk's with a longer stride, starting with the left hind as the walk
and the run do:

```python
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.0, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.5, 0.42)}
result = gait.walk(mob, anim, TROT, swing=22, lift=3, body=gait.body_motion(heave=0.5, roll=0.5))
```

Duty 0.42 gives the float. The mule: 0.7 s a cycle, knees folding 60
and hocks 45 degrees in the air only (zero while the foot is down, so
it cannot slide); slide at most 0.14, sink 0.04 texel. Ears, mane and
tail bounce on each beat (a wave of half the cycle, late).

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.

None approved yet.

Dire wolf (2026-12): None the owner has called good yet. The dire wolf's
(`mobs/dire_wolf/build.py`, `trot`): slide 0.04, sink 0.05 texel at
most, no warning; the same numbers on its pup at 0.65 of the size.
