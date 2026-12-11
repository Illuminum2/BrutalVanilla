# surface

An action: a diving animal comes up to breathe, blows at the top and
rolls down again ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

A whale or dolphin rises nose first, the blowhole breaks the surface and
it blows, then it rolls forward over its back: the dorsal fin shows last,
the fluke stays under on a shallow dive. From the orca's references and
memory; orcas breathe several times like this, then dive longer.

## Shape

The orca's, 3.5 s, no loop section (a breath is one thing):

1. **Rise**, to 0.8 s: the body pitches 12 degrees nose up and comes up
   6 texels; tail and fluke follow late.
2. **Blow**, to 1.3 s: up 8 texels, the nose a little lower.
3. **Roll**, to 2.3 s: 14 degrees nose down, the tail arching up
   (tail -12, fluke -8), lagged 0.15 and 0.25 s.
4. **Back to rest**, to 3.2 s, the tail last.

The body's position is a pose offset (`pos(0, 6, 0)`), not travel.

## What went wrong before

Nothing recorded yet.

## Examples

None called good by the owner yet.
