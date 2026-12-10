# hang

An action: reaching up to a branch, swinging under it to hang back down,
hanging (the loop section) and climbing back
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the
brown-throated sloth alone.

## What the animal does

From the sloth's references and general knowledge: a three-toed sloth
spends most of its life hanging back down under a branch by the claws of
all four limbs, the body slack below them. It turns its head far round to
look (up to about 270 degrees in life); everything is slow.

## Shape

The sloth's, 14.4 s, every part claimed:

1. **Reach**, 0 to 1.2 s: both arms up (`rot(70, ±10, 0)` on limbs that lie
   forward at rest), the head lifting.
2. **Swing under**, to 3.0 s: the body rolled 180 degrees about the
   torso's middle (`rot(0, 0, 180, about=CENTRE)`) and lifted until the
   claws reach y 16, the underside of the block above; every limb turned
   to point up (front `rot(-80, ...)`, hind `rot(80, ...)`).
3. **Hanging**, the loop section 3.4 to 11.4 s: the head turns to one
   side and back to the other, starting and ending still:
   `65 * sin(2 pi u) * sin(pi u)` with `u` the share of the loop.
4. **Back**, to 14.4 s: through the reach pose to rest.

- The game puts the mob under the branch; the clip only lifts it by its
  own height (the claws at y 16).
- A loop section that starts while a formula moves must start with zero
  speed, or the seam kinks: a `between(wave(...), fade=0.01)` gave a
  kink of 3490 degrees per second; the product of two sines has none.
- `Timeline(..., tolerance={"rotation": 0.15})`: at the default 0.5 the
  head's seam jump was 0.48 degrees, over `check`'s 0.2.

## What went wrong before

Nothing yet beyond the seam above.

## Examples

None the owner has called good yet.
