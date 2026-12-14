# croak

A gesture: a frog's or toad's call, the throat or vocal sacs swelling a
few times ([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-10, from the
common frog alone.

## What the animal does

General knowledge, not checked against references here: the common frog
calls quietly in spring, a soft purring grunt, mostly while floating in
the pond. Its paired vocal sacs sit inside the throat, so the throat
swells only a little. Frogs with outer vocal sacs (the marsh frog, the
tree frog) blow up a bubble at each corner of the mouth; that would be
parts of their own.

## Shape

1.6 s, from rest to rest, on the head and the throat. The common frog's
throat is the jaw's underside (no box of its own), so the swell is the
jaw's own scale:

```python
anim = mob.animation("croak", 1.6, "once")
curve(anim, "head", "rotation", x=between(lambda s: 5.0, 0.0, 1.6, fade=0.25))   # the nose up 5 degrees
swell = lambda s: 0.25 - 0.25 * np.cos(2 * np.pi * (s - 0.25) / 0.4)            # three swells of 0.4 s
own_scale(anim, "jaw", y=lambda s: 1 + between(swell, 0.25, 1.45, fade=0.1)(s))
```

- `between` is 0 outside its window, so a scale is `1 + between(...)`:
  `own_scale` of 0 divides by zero.
- A gesture, not an action, so that it plays over sitting and floating
  alike; every `[10, 40]`.
- Unlike the other gestures it keys a scale (of the throat, never of the
  body or a leg): the swelling is the call.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The common frog's is in
`mobs/common_frog/build.py`.
