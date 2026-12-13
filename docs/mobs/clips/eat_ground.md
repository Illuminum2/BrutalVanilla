# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: crouched over the food, the front low, the
head down at it; a cat chews with its side teeth, so the head tilts to
one side to shear, and now and then to the other.

General knowledge: an otter carries a large fish to the bank, pins it with the front paws and
eats it head first, chewing with the head turned to the side (the back teeth). A badger snuffles
along the ground and bites at what it finds.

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

The otter's 3.6 s, only head and tail keyed (the paws stay planted, so nothing slides):

1. **Way in**, 0 to 0.5 s: the muzzle down, `head=rot(-28) + pos(0, -0.3, -0.3)`.
2. **Hold**, 0.7 to 2.9 s: a bite and a tug, `between(wave(-5, 0.6, 0.25) - 5, 0.7, 1.5,
   fade=0.15)`, then chewing nods `between(wave(3, 0.3), 1.6, 2.9, fade=0.25)` with the head
   rolled 16 and turned -8 degrees to the side (`between(16, 1.5, 2.9, fade=0.3)`).
3. **Way out** to 3.4 s, still to 3.6.

```toml
[play]
eat_ground = { loop = [0.7, 2.9], claims = ["head"] }
```

`Timeline(..., tolerance={"rotation": 0.05, "position": 0.01})` closes the loop section; the
seam kink is 10 degrees per second.

## What went wrong before

- **A form's head angle** (domestic cat kitten, 2026-12): the adult's
  -45 degrees put the kitten's muzzle 1.3 texels into the ground; -25
  puts it on the ground. Keep the angle per form.

Nothing yet.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `eat_ground`).
