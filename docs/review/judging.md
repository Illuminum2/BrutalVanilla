# What each stage is judged on

The checklist for concept, model, texture and animation.

**Concept**

- **Behaviour:** `behaviour.md` says what the mob does in plain words, and
  every animation in the card follows from it; the set matches the tier.
- **Gait:** the walk's gait is the real animal's, with its speeds.

**Model**

- **Silhouette:** the animal is recognisable from far away, from the side
  and from the front.
- **Proportions and size:** right next to the vanilla neighbours on the
  card, and matching the card's size.
- **Detail:** as few boxes as the mob needs, no more detailed than its
  neighbours; whole texels; rotations only where the anatomy rests at an
  angle.
- **Rig:** every part the [rig](../../rigs/README.md) requires, under its
  names; pivots at the real joints, so the parts will turn naturally.

**Texture**

- **Palette:** every colour from the ramps on the card; a new ramp follows
  the [palette rule](../../style/style-guide.md#textures).
- **Shading:** like vanilla: low noise, soft contrast, light from the top
  left, no outlines, no pure black.
- **From far away:** the markings and the face still read at a distance.
- **Blink:** `<id>_blink` differs only in the eye texels, where the mob
  blinks.

**Animated**

- **Motion:** against footage of the real animal, following the
  [believable motion](../../style/style-guide.md#animation) rules: linked
  parts, passive parts late and smaller, nothing popping out of a surface.
- **Loops:** loops run without a jump at the seam.
- **The walk:** leg swing and stride fit the mob's speed; no sliding feet.
