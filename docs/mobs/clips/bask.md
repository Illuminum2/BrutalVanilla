# bask

An action: settling into the pose held for hours in the sun, holding
it, leaving it ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

- **Crocodile**: flat on the belly, legs spread, the mouth held open.
- **Seals** on a rock: the "banana" pose, on one side with head and hind
  flippers raised (general knowledge).

## Shape

The grey seal's, 11 s: rolls onto its right side about the chest's lower
right edge (`rot(0, 0, -70, about=(6, 0, -2))`) in 2.4 s with the neck,
head, hips and hind flippers following by 0.3 to 0.5 s; on its side the
seal's left is up, so the banana's lift is a yaw: neck `rot(-8, 24, 0)`,
head `rot(0, 12, 0)`, hips `rot(0, -12, 0)`, hind flippers
`rot(0, -18, 0)`. The hold 3.0 to 8.6 s breathes (`scale` x
`0.01 + wave(0.01, 4.0)`), nods 2 degrees and curls the hind flippers;
then back onto the belly (the hurry stretch 8.6 to 11.0 s).
`Timeline(..., ground=True)`; claim every part.

## What went wrong before

- grey_seal: a 28-degree neck yaw pushed the neck 1.05 texels into the
  chest; 24 kept it under one.

## Examples

None approved by the owner yet.
