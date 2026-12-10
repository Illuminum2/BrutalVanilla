# shake

An action: shaking the head or the whole body
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A wet mammal shakes from the head back to the tail, each part twisting
side to side a little after the one in front, the feet planted, dying
away in about a second (general knowledge of dogs and bears).

## Shape

The polar bear's, 1.8 s: a short crouch (0.2 s), then from 0.3 s each
part rolls `wave(amount, 0.22)` about z, faded out over 1.3 s, starting
later the further back: head 14 degrees at 0, body 6 at 0.06 s, ears 18
at 0.1, fringes 14 at 0.2, tail 12 at 0.22. The same helper ends the
sleep's way out (the brown bear's and the polar bear's).

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The polar bear's
(`mobs/polar_bear/build.py`, `shake`, `shaking()`).
