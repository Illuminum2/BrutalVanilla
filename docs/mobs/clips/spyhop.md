# spyhop

An action: rising upright in the water with the head out to look around,
then sinking back ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

A whale or dolphin hangs vertically, head out to the eyes or the
flippers, turns slowly to look, and sinks back without a splash. From
the orca's references (`front_spyhop`) and memory.

## Shape

The orca's, 6.6 s:

1. **Way in**, to 1.4 s: the body pitches 78 degrees nose up and rises
   22 texels; the pectorals spread 20 degrees; the fluke lags 0.2 s.
2. **Hold**, the loop section `[1.6, 4.8]`: the head turns about its long
   axis, now upright (rotation z, 14 degrees each way over 3.2 s), the
   pectorals scull with it at half that period.
3. **Way out**, to 6.3 s: sinking back.

The head turn is keyed and the action claims the head, since the look is
its point ([what the game moves itself](../animating.md#what-the-game-moves-itself)).
With the body upright, a turn about the head's own z is a turn about the
vertical. The loop section needed a tighter fit
(`Timeline(..., tolerance={"rotation": 0.1})`) to close within 0.2 degree.

## What went wrong before

Nothing recorded yet.

## Examples

None called good by the owner yet.
