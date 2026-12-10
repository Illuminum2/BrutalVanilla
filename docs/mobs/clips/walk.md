# walk

A gait: the mob's slowest way of moving on land
([vocabulary](../../../style/animations.toml)). What holds for every gait
is in [animating](../animating.md#the-walk); this note adds what is
particular to some animals. Draft, 2026-12-10.

## What the animal does

- Birds walking (chicken, pigeon, from memory): the head holds still in
  the air while the body moves under it, then snaps forward as the next
  foot lands; a forward thrust, not an up-and-down nod.

## Shape

- Chicken (`mobs/chicken/build.py`): `gait.walk` with
  `{"left": (0.0, 0.65), "right": (0.5, 0.65)}`, 0.8 s, swing 24 on
  legs 4 long, `body_motion(roll=2, pitch=1, heave=0.25, surge=0.2)`:
  slide 0.02, sink 0.01 texel. The head bob is a sawtooth on the head's
  position z, period half the cycle: the head drifts back 1 texel over
  75 % of each step and snaps forward in the last 25 %, ending as the
  foot lands; a small `wave(2, 0.4, 0.05)` nod on top.

## What went wrong before

Nothing yet.

## Examples

None yet.
