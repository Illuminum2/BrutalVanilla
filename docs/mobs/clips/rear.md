# rear

An action: rising on the hind legs, to warn or to look around, and dropping
back ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A bear stands up on its hind legs to see and scent over cover; the
forelegs hang, the nose works the air; it drops back heavily.

## Shape

The brown bear's and the polar bear's, 4.3 s:

1. crouch, 0 to 0.3 s (head down, ears back);
2. rise to the reared pose by 1.0 s, ease `in_out`: the body turns 55 to
   60 degrees about the hind hips (`rot(angle, about=HIND_HIPS)`), the
   hind legs turn back by the same angle so they stay upright, planted;
3. hold to 3.65 s, the loop section `[1.25, 3.65]`, with two bursts of
   sniffs (`wave(2.5, 0.25)` on the head) 1.2 s apart so the loop closes;
4. drop back by 4.1 s, ease `in`.

## What went wrong before

- polar_bear: with a neck box in the head, the brown bear's head
  counter-turn (`-angle + 10`) swung the skull 2.6 texels into the chest;
  `-angle + 30` and the head 1.5 texels out (nose up, scenting) cleared it.

## Examples

None the owner has called good yet: `mobs/bear`, `mobs/polar_bear`.
