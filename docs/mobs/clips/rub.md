# rub

An action: rubbing against a tree or rock, the body working along it
(the loop section) ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-10.

## What the animal does

General knowledge, cats: a cat marks with the scent glands of its cheeks
and flanks. It pushes the side of its head against the object, turning
the cheek along it, then walks past leaning the flank on it, the tail
up with the tip curled; bears and bison rub the back or the neck
instead, standing up or leaning.

## Shape

The domestic cat's 4.7 s, its four feet planted (`Timeline(planted=LEGS)`):

1. **Cheek**, 0.5 s, held to 1.7 s: the head turned and rolled into the
   object (`rot(-5, 25, 25)`), the tail up (`TAIL_UP`); the rub is a
   `wave(6, 0.4)` on the head's roll and `wave(3, 0.4, 0.25)` on its
   pitch, 0.8 to 1.6 s.
2. **Lean**, 2.3 s, held to 2.8 s: the body rolled 8 degrees towards the
   object, the rump 4 more, the head along it.
3. **Cheek** again, 3.5 to 3.9 s; the loop section is 0.8 to 3.9 s.
4. Back to rest by 4.5 s.

Claim the head and the tail; the body and legs are the timeline's.

## What went wrong before

- **A lag past the clip's end** (domestic cat, 2026-12): as in
  [pounce](pounce.md), the tail tip's lag ran past the clip's end until
  the last pose moved earlier.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `rub`).
