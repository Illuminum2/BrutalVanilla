# fin_flick

A gesture: a side fin flicks out and back
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A fish or a whale moves one pectoral alone, to steer or hold its place;
a whale's large flipper lifts slowly compared with a fish's fin.

## Shape

One clip per side, the fin's own rotation only:

```python
for side, sign in (("right", 1), ("left", -1)):
    anim = mob.animation(f"fin_flick_{side}", 0.8, "once")
    curve(anim, f"fin_{side}", "rotation", z=twitch(0.05, 25 * sign, length=0.7))
```

The pike's: out 25 degrees in 0.5 s, `every = [4, 12]`. The orca's:
lifted 25 degrees over 0.8 s (a 14-texel flipper moves slower),
`every = [6, 16]`.

## What went wrong before

Nothing recorded yet.

## Examples

None called good by the owner yet.
