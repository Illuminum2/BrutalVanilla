# sniff

A gesture: the nose lifts and works the air, a short lift of the head and
two or three quick small nods
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-11, from the
European rabbit alone.

## What the animal does

General knowledge, not checked against footage here: a rabbit, hare or
other small grazer that catches a scent raises the nose a little and
works it, the head bobbing in small quick nods, then lowers it again
without stopping what it does. The constant nose twitch of a rabbit is
smaller than a texel and is not modelled.

## Shape

One clip of about 1 s on the head alone:

```python
anim = mob.animation("sniff", 1.0, "once")
lift = lambda s: 6 * np.sin(np.pi * np.clip((s - 0.05) / 0.9, 0, 1))      # up 6 degrees and back, rest to rest
curve(anim, "head", "rotation", x=lambda s: lift(s) + between(wave(2, 0.2), 0.25, 0.8, fade=0.08)(s))
```

- On a head that reaches forward from its pivot, +x lifts the nose.
- The nods (2 degrees, 0.2 s) sit inside the lift with their own fade,
  so the clip starts and ends exactly at rest.
- `every = [6, 20]` in the card's `[play]`.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The European rabbit's
(`mobs/european_rabbit/build.py`, `gestures`).
