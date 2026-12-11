# trot

A gait: the one between walk and run, diagonal pairs of legs together
([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-10.

## What the animal does

From general knowledge of dogs and wolves, not measured: a two-beat
gait, the left hind and right fore foot landing together, then the
other pair, each foot down a little under half the cycle. It is the
long-distance gait of canids, horses and deer; the back and the head
stay level, much steadier than in the walk. Bears do not trot.

## Shape

Keyed by `gait.walk` with `gait.TROT`, which begins with the left hind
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

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The dire wolf's
(`mobs/dire_wolf/build.py`, `trot`): slide 0.04, sink 0.05 texel at
most, no warning; the same numbers on its pup at 0.65 of the size.
