# flipper_scratch

A gesture: a fore limb scratches face, neck or belly in a few quick
strokes ([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-10.

## What the animal does

Resting seals scratch throat, chest and face with the claws of a fore
flipper many times an hour (general knowledge).

## Shape

One clip per side, 1.8 s: the flipper reaches forward (`rot(55, 0, 6)`
on the grey seal's 7-texel flipper) in 0.4 s with an `out` ease, three
strokes of 9 degrees (`wave(9, 0.3)`) faded in and out between 0.4 and
1.3 s, back to rest by 1.8 s; the head tilts towards it
(`rot(4, -8, -6)` for the right). `[play]` `every = [15, 45]`.

## What went wrong before

Nothing yet.

## Examples

None approved by the owner yet.
