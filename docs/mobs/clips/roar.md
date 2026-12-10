# roar

An action: neck stretched forward, jaw open, bellowing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from
the lion.

## What the animal does

From memory, not checked against footage: a lion roars standing or
lying, the head lowered a little and pushed forward, the belly pumping;
the roar is a series of grunts, the mouth opening wide on each, getting
shorter towards the end.

## Shape

The lion's (`mobs/lion/build.py`, `roar`), 3.6 s, legs planted:

1. **Way in**, 0 to 0.42 s: the head 12 degrees down and 0.8 texel
   forward, the jaw a little open, ears back 12, the body 0.3 texel down.
   Every lagged part arrives by 0.48, before the loop.
2. **Hold** (the loop section, 0.5 to 3.0 s): five grunts of 0.5 s, all
   formulas of that period: the jaw `-12 + wave(-12, 0.5)` (0 to 24
   degrees open), the head nodding with it 3 degrees, the body's scale x
   pumping 2 %, the mane 2 degrees later.
3. **Way out**, to 3.5 s: jaw shut, head up.

```toml
[play]
roar = { loop = [0.5, 3.0], claims = ["head", "jaw"] }
```

- The jaw must be a part visible at rest (a box or a plane under the
  muzzle), so nothing pops out of the face when it opens.
- Claim the head: the game's look-turn would otherwise turn it away
  mid-roar.

## What went wrong before

- **A fade that ends at the loop's edge kinks the seam** (lion): with
  `between(f, 0.5, 3.0, fade=0.1)` the jaw sped up 63 degrees per second
  across the seam. Start the formula 0.1 s before the loop and end it
  0.1 s after (`between(f, 0.4, 3.1)`), so it is at full strength at
  both ends: kink 8 degrees per second.
- **The jaw as a box looked like a beard** (lion, note 9): the
  contributor asked for a flat plane under the muzzle (4x3, the inside of
  the mouth painted dark on its upper side). It opens as well as the box.

## Examples

None the owner has called good yet.
