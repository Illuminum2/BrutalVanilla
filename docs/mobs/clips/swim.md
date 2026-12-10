# swim

A gait: moving through water
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10; the
pike and the beaver have their own in their build scripts.

## What the animal does

- **Beavers** paddle with the hind feet in turn, the front paws tucked.
- **Sloths** swim a slow front crawl with the long arms, the head held
  up, the hind legs trailing.

## Shape

A float pose held for the loop (the body a little nose up and lifted by
a texel, the head up), with the stroke as formulas: on the sloth each arm
`x = 8 + wave(22, 2.4, phase)` and a yaw a quarter period later, the
two arms half a cycle apart; the hind legs `wave(8, ...)`, the body
rolling 3 degrees with the strokes.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet.
