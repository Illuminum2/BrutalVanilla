# eat_ground

An action: biting and tearing at food on the ground, for meat-eaters
and omnivores ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

From general knowledge of wolves and cats: the animal stands braced over
the food, the front lowered, the head down; it bites, then tears with a
tug of the head back and up, often twisted to shear with the side teeth.

## Shape

The dire wolf's, 3.6 s, legs planted: the body tipped 4 degrees nose
down about the hind hips, the head down 58 with a position offset down
and forward (`rot(-58) + pos(0, -2.4, -1.6)`; without the offset it
sank 1.3 texels into the chest). The hold 0.7 to 2.7 s is two tugs.

```python
tug = lambda period, amount: lambda t: amount * (1 - np.cos(2 * np.pi * (t - 0.7) / period)) / 2
t.add("head", "rotation", x=between(tug(1.0, 12), 0.7, 2.7, fade=0.05), z=between(wave(6, 1.0, -0.7), 0.7, 2.7, fade=0.2))
t.add("jaw", "rotation", x=between(tug(0.5, -14), 0.7, 2.7, fade=0.05))
```

- A `1 - cos` shape starts and ends each tug with no offset and no
  speed, so the loop section's seam is smooth.

## What went wrong before

- **A faded sine at the seam** (dire wolf, 2026-12): the head's
  `wave(7, 1.0) + 7` faded in and out at the hold's ends kinked the seam
  by 19.6 degrees per second; the `1 - cos` tug brought it to 7.4.
- **Lowering the chest draws the front legs in** (dire wolf): the body
  tipped 9 degrees about the hind hips pushed the planted front legs
  2.4 texels into the chest; 4 degrees and a longer reach of the head
  keep them under a texel.

## Examples

None the owner has called good yet. The lynx's (`mobs/eurasian_lynx`)
crouches; the dire wolf's (`mobs/dire_wolf/build.py`) stands braced.
