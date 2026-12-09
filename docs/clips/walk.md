# walk

The normal gait ([vocabulary](../../style/animations.toml)). Draft, 2026-12-09, from the otter alone;
how the walk is keyed is in [animating](../animating.md#the-walk).

## What the animal does

General knowledge: most four-legged animals walk in a lateral sequence (a hind foot, then the
fore foot of the same side), each foot down about 60 to 70 % of the cycle. Mustelids (otter,
badger) walk this way with the back slightly humped and the head low.

## Shape

- `gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(roll=1, pitch=0.6, heave=0.1,
  surge=0.15))`, 1 s loop: the otter's 2-texel legs (3 tall, 1 in the torso). Slide 0.01 texel,
  sink 0.02, no warning; the stride is only 0.17 blocks a cycle on legs this short.
- Head `x=wave(1.5, 0.5, -0.1), y=wave(2, 1.0, 0.5)`; tail `x=wave(2, 0.5, -0.25),
  y=wave(7, 1.0, -0.2)`, a second tail part a further 0.1 period late.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The otter's (`mobs/eurasian_otter/build.py`, `walk`).
