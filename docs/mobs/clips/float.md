# float

An action: lying still and flat at the water's surface, legs spread,
often chewing food brought up from a dive (the loop section), then
tucking back into the swim ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-11.

## What the animal does

The platypus dives for about 35 s, then floats flat at the surface for
about 13 s (Wikipedia), grinding the food from its cheek pouches; the
feet spread out to the sides, the tail flat.

## Shape

The platypus's, 4.2 s:

1. **Way in**, 0.6 s: the feet spread (front `rot(15, 0, 60)`, hind
   `rot(-60, 0, 35)`), the tail level, the head up 4 degrees.
2. **Chewing**, the loop section 0.9 to 3.3 s: head nods
   `wave(1, 1.2)`, two in the section, barely seen; the tail drifts `wave(4, 2.4)`.
3. **Way out**, 0.5 s, back to rest (the swim takes over).

Claim every part: the pose is the point, and a gait's or a gesture's
keys would break the floating.

## What went wrong before

- Chewing nods of 3 degrees every 0.4 s read as the head shaking (platypus,
  owner's note); 2 degrees every 0.8 s was still too much: 1 degree every
  1.2 s.

## Examples

None called good by the owner yet. The platypus's (`mobs/platypus/build.py`).
