# eat_ground

An action: eating something on the ground, here a carnivore at its kill
([vocabulary](../../style/animations.toml)). **Draft**: written from one
mob (tiger, 2026-12).

## What the animal does

- **Big cats** lie down to feed, sphinx-like, the forepaws round the
  carcass to hold it; they tear with tugs of the head up and back, the
  head tilted to shear with the side teeth (carnassials), the jaw working;
  they get up when done (general knowledge; grazers stand and crop
  instead: see [graze](graze.md)).

## Shape

The tiger's, 6.0 s, `Timeline(ground=True)`:

1. **Lying down**, 0 to 1.3 s: `FEEDING`, the lying pose (body 7 down,
   forelegs out 90 degrees) with the head down 15 and forward.
2. **Tearing**, the loop section 1.8 to 3.8 s, two rounds:
   ```python
   head x = between(wave(7, 1.0, -0.25) + 7, 1.6, 4.6, fade=0.2)   # tug up and back
   head z = between(wave(10, 2.0), 1.6, 4.6, fade=0.2)             # tilt to shear
   jaw x  = between(wave(-8, 0.5) - 8, 1.6, 4.6, fade=0.2)         # chewing
   ```
3. **Getting up**, 4.6 to 5.8 s, back to rest.

## What went wrong before

- tiger: with the head down 34 degrees the skull went 2.9 texels below
  the ground (`measure --pose feeding`); a lying animal's head needs far
  less pitch than a standing one's: 15 degrees and 1.5 texels up.
- tiger: the head rests on the outstretched forepaws, 3 texels deep at
  most; accepted as the paws round the kill.

## Examples

None the owner has called good yet.
