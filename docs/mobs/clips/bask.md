# bask

An action: settling into the pose held for hours in the sun, holding
it, leaving it ([vocabulary](../../../style/animations.toml)). Draft,
2026-12-10.

## What the animal does

- **Crocodile**: flat on the belly, legs spread, the mouth held open.
- **Seals** on a rock: the "banana" pose, on one side with head and hind
  flippers raised (general knowledge).

From references (Commons, griffon vultures on a ledge) and memory: a
vulture, cormorant or stork stands up a little and holds its wings open
wide to each side, the primaries spread, the tail fanned, for minutes,
to dry and warm the feathers. Reptiles lie flat with the mouth open.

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

1. **Way in**, about 1.4 s: the wings go up and out first (a raised
   pose: `wings(rot(0, 90, -20))` on the folded eagle-type wing), then
   spread wide; the hands and tail a little late.
2. **The hold**, the loop section: the spread pose with slow shifts of
   the wings, two waves of 3 degrees in 6 s, mirrored with a phase
   offset so they do not move as one.
3. **Way out**, about 1 s: back through the raised pose, then folded.

```toml
[play]
bask = { loop = [1.4, 7.4], claims = ["body", "tail", "wing_right", "wing_left"] }
```

## What went wrong before

- grey_seal: a 28-degree neck yaw pushed the neck 1.05 texels into the
  chest; 24 kept it under one.

- **Wings through the body** (griffon_vulture, 2026-12): from the spread
  pose straight to `UNFOLD` (opened 45 degrees from the flank) the
  wings passed 2.5 texels through the torso (`joints --animation`).
  Going through the raised pose on both ways brought it to the
  shoulder's own 1-texel overlap.

## Examples

None approved by the owner yet.
