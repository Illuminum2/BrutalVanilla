# walk

The gait at walking speed, keyed by `gait.walk` from the animal's real
footfalls ([vocabulary](../../../style/animations.toml),
[the walk](../animating.md#the-walk)). What holds for
every gait is in [animating](../animating.md); this note holds what is
particular to the walk. Draft, 2026-12-10, from one mob.

## What the animal does

Most hoofed animals walk in a lateral-sequence four-beat walk: hind
left, fore left, hind right, fore right, a quarter cycle apart, with
each foot down about 0.6 to 0.7 of the cycle (`gait.WALK`). The head
nods once per forefoot, the body rolls a little onto each foot.

## Shape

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

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The domestic sheep's
(`mobs/domestic_sheep/build.py`, 2026-12) is the row above; the same
keys fit its ram and lamb, whose legs are as long as the ewe's.
