# sniff

A gesture: the nose lifts and works the air
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-10, from one mob
(woolly mammoth).

## What the animal does

From memory: an elephant smelling the air raises its trunk forward and up
into an S, the tip turned towards the wind and twitching; the head lifts a
little. Animals without a trunk lift the head and give two or three quick
small nods.

## Shape

One clip of 2 s, from rest to rest:

```python
anim = mob.animation("sniff", 2.0, "once")
for part, angle in (("trunk_1", 55), ("trunk_2", 35), ("trunk_3", -40)):
    curve(anim, part, "rotation", x=twitch(0.05, angle, length=1.8))
curve(anim, "trunk_4", "rotation", x=twitch(0.05, 30, length=1.8), z=between(wave(8, 0.25), 0.6, 1.3, fade=0.1))
curve(anim, "head", "rotation", x=twitch(0.1, 6, length=1.7))
```

- The S: root and second segment forward and up, the third back, the tip
  forward again.
- The tip's twitching is about z (side to side), so it does not fight the
  x of the lift: one channel, one source.
- `every = [6, 16]`.
