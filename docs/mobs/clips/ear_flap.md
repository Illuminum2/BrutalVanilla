# ear_flap

A gesture: both large ears fan slowly forward and fall back together, to
cool ([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-09.

## What the animal does

From what is known of elephants, not measured: an African elephant
fans its ears to lose heat, both together, forward from the shoulder
and back, more often the hotter it is; the ears are thin plates full of
blood vessels. Spread wide and held still they are a threat instead
(`warn`), not this gesture.

## Shape

One clip, both ears, 1.6 s (the african_bush_elephant's):

```python
anim = mob.animation("ear_flap", 1.6, "once")
for ear, sign in (("ear_right", 1), ("ear_left", -1)):
    curve(anim, ear, "rotation", y=sign * (twitch(0.05, 45, length=0.75) + twitch(0.85, 30, length=0.7)))
```

- Two fans in one clip, the second smaller: out 45 degrees and back,
  then 30. Yaw about the ear's front edge (its pivot), so the back edge
  swings out from the shoulder.
- `every = [3, 10]` in the card's `[play]`.
- Both ears in one clip, unlike `ear_flick`: the real animal moves them
  together. `warn` claims the ears, so no flap plays over the spread.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
