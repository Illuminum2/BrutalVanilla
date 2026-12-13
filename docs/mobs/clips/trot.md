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

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet.
