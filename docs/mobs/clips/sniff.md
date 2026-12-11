# sniff

A gesture: the nose lifts and works the air
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-10.

## What the animal does

From general knowledge: a dog or wolf lifts its nose a little and takes
several quick short sniffs, the head bobbing slightly with each; a
badger dips the nose to the ground instead.

## Shape

The head alone, rest to rest. The dire wolf's, 1.2 s:

```python
anim = mob.animation("sniff", 1.2, "once")
curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2, fade=0.35))
```

- The nose up 7 degrees with small nods of 2 at 5 per second; the badger
  takes the nose down 9 instead (`-9 + wave(2.5, 0.2)` over 1.4 s).
- `every = [6, 20]`.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet: the badger's and the dire wolf's.
