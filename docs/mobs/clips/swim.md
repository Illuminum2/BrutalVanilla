# swim

A gait: moving through water ([vocabulary](../../../style/animations.toml),
[what a gait claims](../animating.md#what-a-gait-claims)). Draft, 2026-12-11.

## What the animal does

Which limbs drive differs by animal (general knowledge and Wikipedia):

- **Beaver**: the hind feet paddle in turn, the front paws tucked to the
  chest; the tail steers.
- **Platypus**: the front feet row in turn, alternate strokes; the hind
  feet trail back and splayed and, with the flat tail, steer. Eyes and
  ears are shut under water (a texture matter, not a key).
- **Crocodile**: the tail drives, the legs lie back against the body.

## Shape

Played by time, not distance: a loop whose limbs stroke on formulas over
a held pose. The platypus's, 0.8 s:

```python
SWIMMING = TRAIL | PADDLE | PADDLE.mirrored()     # hind feet rot(-70, 0, 20), tail level, paddles splayed out 35
curve(anim, "front_leg_right", "rotation", x=-10 + wave(40, 0.8), z=35 + wave(8, 0.8, 0.25))
curve(anim, "front_leg_left", "rotation", x=-10 + wave(40, 0.8, 0.5), z=-35 + wave(-8, 0.8, 0.75))
curve(anim, "body", "rotation", y=wave(2, 0.8, 0.25))          # a little yaw with each stroke
curve(anim, "tail", "rotation", x=-15 + wave(3, 0.8, -0.1), y=wave(6, 0.8, 0.1))
```

- Claims: legs are claimed by the gait anyway; add the tail only where it
  drives (beaver, crocodile), not where it only steers (platypus).
- The splay (z) of a paddle that rows makes the stroke read from above;
  a stroke in pitch alone hides under the body on a low mob.

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet. The beaver's (`mobs/eurasian_beaver/build.py`),
hind feet; the platypus's (`mobs/platypus/build.py`), front feet.
