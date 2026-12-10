# sniff

A gesture: the nose lifts and works the air
([vocabulary](../../../style/animations.toml), [gestures](../animating.md#gestures)).
Draft, 2026-12-10.

## What the animal does

From memory: pigs and boars lift the snout a little and work it in two
or three quick small nods, often while standing near something new (a
player); the head comes back down after it.

## Shape

One clip of 1 s, head only, rest to rest:

```python
lift = Curve(lambda t: 8 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)    # up 8 degrees and down again
curve(anim, "head", "rotation", x=lift + between(wave(2, 0.25), 0.2, 0.8, fade=0.1))
```

The wild boar lifts 6 degrees, the domestic pig 8. `every = [6, 20]` in
`[play]`.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
