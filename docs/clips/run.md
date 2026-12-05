# run

A gait: the fastest on land, a gallop, bound or sprint, for chasing and
fleeing alike ([vocabulary](../../style/animations.toml),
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

## What went wrong before

- **Pitch in a gallop sinks the fore feet** (bison, 2026-12): with
  `pitch=1.5, heave=0.4` a forefoot sank 0.99 texel and two legs left
  their sockets; one degree of pitch alone sank it 0.7. `heave=0.25`
  alone: 0.10, no warning. The mountain bear the same: `heave=0.3` alone
  kept every foot under 0.15.
- **Too much of everything** (ibex, 2026-12): swing 27, pitch 3, heave
  0.4 gave warnings; 21, 2 and 0.3 are clean, slide 0.03 texel.
- **A table of the walk with a longer stride** reads as a fast walk.
  Write the gallop's table.

## Examples

None the owner has called good yet. The bison's and the ibex's
(`mobs/<id>/build.py`, `run`) are clean in `measure`.

Went wrong on the rhinoceros (2026-12): its gallop began with the right
hind foot, the walk and the trot with the left one, and nothing warns
about it. Mirroring the table (swap `_left` and `_right`) keeps every
figure in `measure` and makes the gaits agree in the fade.

The rhinoceros keeps `pitch=0.6` with `heave=0.25` on short pillar legs:
sink 0.05, slide 0.10, no warning. A little pitch is not always too
much; measure it.
