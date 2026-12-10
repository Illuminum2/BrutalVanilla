# sniff

A gesture: the nose lifts and works the air in two or three quick nods
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-10.

## What the animal does

Scavengers and carnivores test the wind many times an hour without
stopping what they do: the nose comes up a little and twitches (general
knowledge).

## Shape

The hyena's, 1.2 s, head only:

```python
anim = mob.animation("sniff", 1.2, "once")
curve(anim, "head", "rotation", x=between(6 + wave(2, 0.2), 0.0, 1.2, fade=0.35))
```

- The nose up 6 degrees (+x lifts it on the head), three nods of 2
  degrees at 0.2 s each, faded in and out so it starts and ends at rest.
- `every = [6, 20]` in `[play]`.
- The badger dips the nose to the ground instead (`-9 + wave(2.5, 0.2)`);
  which way follows where the animal smells.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet.
