# hang

An action: under a branch, sinking from it to hang back down by the claws,
hanging (the loop section) and drawing itself up again
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, reshaped 2026-12-24, from the
brown-throated sloth alone.

## What the animal does

From the sloth's references and general knowledge: a three-toed sloth
spends most of its life hanging back down under a branch by the claws of
all four limbs, the body slack below them. It turns its head far round to
look (up to about 270 degrees in life); everything is slow.

## Shape

Flat, as [climb](climb.md): the game turns the mob so that its ground is the
underside of the branch ([on the bark](../../behaviour/working/climbers.md#on-the-bark)).
The clip never rolls the body over. Up in the clip is down in the game. The
sloth's, 14.4 s, every part claimed:

1. **Sinking**, 0.2 to 3.2 s: from the climb's flat pose the slack body moves
   4 texels off the branch, its front further (pitch 20 degrees). The claws
   stay at y 0 all along.
2. **Hanging**, the loop section 3.4 to 11.4 s: the head turns to one
   side and back to the other, starting and ending still:
   `65 * sin(2 pi u) * sin(pi u)` with `u` the share of the loop.
3. **Drawing up**, 11.6 to 14.2 s: the same way back.

- The limbs' angles follow from the height of their joint over the ground and
  their length (`_grip` in the sloth's `build.py`), so the claws hold at every
  key and in all three forms. A hind leg too short to reach slides out of the
  fur.
- `curve(..., tolerance=0.05)`: with a coarser one the claws leave the branch
  between the keys, and the seam of the long loop section shows.
- A loop section that starts while a formula moves must start with zero
  speed, or the seam kinks: a `between(wave(...), fade=0.01)` gave a
  kink of 3490 degrees per second; the product of two sines has none.

## What went wrong before

The first clip rolled the body over itself and lifted it to the block above
(claws at y 16). In game the animal had to come through open air on its belly
to a place under the branch, and flipped over there.

## Examples

None the owner has called good yet.
