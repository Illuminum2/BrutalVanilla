# trot

A gait: between the walk and the run, for hurrying; optional, mostly
for long-legged hoofed animals ([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-10.

## What the animal does

From memory, not checked against footage: diagonal pairs land together
(left hind with right fore), with a short moment in the air between the
pairs at speed. Antelopes and deer trot with the head carried lower than
in the walk.

## Shape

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

## What went wrong before

- **Legs of one side meeting** (saiga antelope, 2026-12): in a trot the
  fore and hind foot of one side swing towards each other at the same
  moment, so the overlap the tool warns about really happens: 1.13 texels
  with 2x2 legs 6 apart at swing 24. Set them 8 apart (flush with the
  body's ends).

## Examples

None the owner has called good yet. The saiga antelope's
(`mobs/saiga_antelope/build.py`, `trot`): slide 0.05, sink 0.04 texel.
