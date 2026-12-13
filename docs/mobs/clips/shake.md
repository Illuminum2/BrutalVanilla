# shake

An action: shaking the head or the whole body
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from
the grey wolf (first mob with this name in its card).

## What the animal does

A wet dog or wolf: the twist starts at the head, runs back through the
shoulders to the hips and the tail, about 4 to 6 twists a second, the ears
flapping; the feet stay put. From memory.

A wet mammal shakes from the head back to the tail, each part twisting
side to side a little after the one in front, the feet planted, dying
away in about a second (general knowledge of dogs and bears).

## Shape

- 1.6 s, no loop section. A short stance (ears a little back), then
  rolls on top: head `wave(22, 0.16)`, body `wave(7, 0.16, -0.15)` a little
  later, tail yaw `wave(25, 0.16, -0.3)` last, each faded in and out with
  `between`, the ears' roll opposite to each other.
- All four feet `planted`: the body's roll is solved under the legs.
- Claims the head, the ears and the tail.

The polar bear's, 1.8 s: a short crouch (0.2 s), then from 0.3 s each
part rolls `wave(amount, 0.22)` about z, faded out over 1.3 s, starting
later the further back: head 14 degrees at 0, body 6 at 0.06 s, ears 18
at 0.1, fringes 14 at 0.2, tail 12 at 0.22. The same helper ends the
sleep's way out (the brown bear's and the polar bear's).

## What went wrong before

Nothing yet.

## Examples

None approved yet.
