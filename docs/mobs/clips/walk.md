# walk

A gait: the normal gait, played by distance walked
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09. How
every walk is keyed and checked is in [animating](../animating.md#the-walk);
this note holds what is particular to some animals.

## What the animal does

- **Most quadrupeds** walk in lateral sequence: a hind foot, then the
  forefoot of the same side (`gait.WALK`).
- **The hippopotamus** keeps diagonal couplets at every speed: each hind
  foot lands just before the opposite forefoot, and its run is a trot
  (Wikipedia "Common hippopotamus": "hippos trot ... limb movement does
  not change with speed"). Its table: hind left 0, fore right 0.08, hind
  right 0.5, fore left 0.58, duty 0.7.

## Shape

The hippopotamus's, 1.2 s: `swing=15` on 12-texel pillar legs,
`body=gait.body_motion(roll=1.8, pitch=0.6, heave=0.3, surge=0.3)`; the
head nods 2.5 degrees after each forefoot, the tail swings 8 degrees
late. `measure`: slide 0.02 to 0.03, sink 0.01 to 0.02 texel.

## What went wrong before

- **A neck box touching the front legs inside the chest** (hippopotamus,
  2026-12): `joints` reported the neck and the forelegs cracking and
  clipping (1.25 to 2.1 texels) in walk, swim and graze, all inside the
  chest. Ending the neck's back 2 texels inside the chest, clear of the
  legs, removed the false joint.

## Examples

None the owner has called good yet. The rhinoceros's and the
hippopotamus's (`mobs/*/build.py`, `walk`).
