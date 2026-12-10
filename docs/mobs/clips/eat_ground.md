# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: crouched over the food, the front low, the
head down at it; a cat chews with its side teeth, so the head tilts to
one side to shear, and now and then to the other.

## Shape

The domestic cat's 4.4 s, its feet planted (`Timeline(planted=LEGS)`):
down to the food by 0.6 s, the loop section 0.9 to 2.5 s, up again by
4.3 s.

- The pose: the body 1.5 k texels down and pitched 6 degrees down about
  the hind hips, the legs `pos(0, 1.5 k, 0)` drawn up into it, the head
  pitched down (`rot(-45)`) and moved down and forward.
- Chewing: the head's pitch `wave(4, 0.4, -0.25) + 4` (a bite each
  0.4 s) and its roll `wave(14, 1.6)` (the tilt to one side, then the
  other), both inside `between(..., 0.7, 3.5, fade=0.2)`.
- Claim only the head: the ambients go on on the ears and tail.

## What went wrong before

- **A form's head angle** (domestic cat kitten, 2026-12): the adult's
  -45 degrees put the kitten's muzzle 1.3 texels into the ground; -25
  puts it on the ground. Keep the angle per form.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `eat_ground`).
