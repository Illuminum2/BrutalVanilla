# roll_up

An action: rolling into a closed ball of armour against a threat, held
shut with now and then a peek, then unrolling
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-11.

## What the animal does

From the references and general knowledge: only the three-banded
armadillos (Tolypeutes) close fully. The shell is two rigid shields with
movable bands between; the bands flex, the shields come down round the
belly, and the head shield and the tail shield fit side by side into the
gap. The legs fold inside. After a while the ball opens a crack and the
snout shows before it unrolls and walks off.

## Shape

The three-banded armadillo's 4.8 s:

1. **Way in**, 0 to 0.5 s (ease `in`, the tail 0.05 s late): the legs
   draw up and in inside the bands (`pos(0, 2.5, +-2)`), the body drops
   half a texel onto the ground, the shoulder and hip shields tip their
   lower edges in by 10 degrees about their top hinges (25 and 15 read as too much) (`-x` front,
   `+x` back), the head draws back under the shoulder shield with its
   snout tucked (`rot(-25) + pos(0, 0.5, 3)`), so its plated top closes the
   front, the tail tucks down and in 95 degrees, the ears lie flat on the
   skull (85 degrees back in all) so they stay under the shield.
2. **The hold**, the loop section 0.7 to 2.7 s: shut and still.
3. **Way out**, 2.8 to 4.6 s: first the peek (by 3.2 s, held to 3.8):
   the head comes forward a texel and up to -15 degrees and the shoulder
   shield opens to -4; then it unrolls (ease `out`, slower than the way
   in).

```toml
[play]
roll_up = { loop = [0.7, 2.7], claims = ["body", "shell_front", "shell_rear", "head", "tail", "ear_right", "ear_left", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

- A box shell cannot close into a sphere. Turning the shields 75 to 90
  degrees about their top hinges folds them up into the bands, not round
  the belly; it reads as the shell collapsing. A small tip (25 degrees)
  that closes the underside, with the head and tail as the front and
  back plugs, reads as shut.
- Draw the head back in; do not turn it far. Turned 90 degrees down
  about its own pivot, the head swung out forward and down through the
  unrolling (the owner: "kind of cursed"); about the shield's hinge it
  went 1 to 2 texels into the ground. Check every pose with
  `measure <id> --pose <name>` (lowest point) and the unrolling frames.
- `joints` reports the legs and shields going 1.3 to 1.5 texels into the
  bands: intended, they are inside the shell.

## What went wrong before

- **The head swung out** (three-banded armadillo, 2026-12): a 90 degree
  turn of the head for the ball read as cursed while unrolling; drawn
  back 3 texels with a 25 degree tuck instead.
- **The peek in the hold** (three-banded armadillo, 2026-12): the owner
  wanted the hold shut and still; the peek is the start of the way out.
- **Shields tipped too far** (three-banded armadillo, 2026-12): 25, then
  15 degrees read as too much; 10 is right on a 6-texel shell.

## Examples

None the owner has called good yet. The three-banded armadillo's
(`mobs/three_banded_armadillo/build.py`, `roll_up`).
