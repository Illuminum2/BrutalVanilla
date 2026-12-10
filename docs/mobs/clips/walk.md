# walk

The normal gait, played by distance
([vocabulary](../../../style/animations.toml)). Most walks come from
`gait.walk` ([animating](../animating.md#the-walk)); this note holds what
the tool does not cover. Draft, 2026-12-10.

## What the animal does

- **Sea turtles on land** (green sea turtle): a symmetrical haul, all
  four flippers planted together while the body heaves past them, then
  all reach forward together. Loggerheads alternate diagonally instead
  (memory).

## Shape

`gait.walk` needs legs that hang straight down. Flat flippers lying on
the sand (a sea turtle's) are keyed with `curve` from a solved path
instead (`mobs/green_sea_turtle/build.py`, `_front`, `_hind`):

- While planted, the standing point of the flipper goes straight back
  at the ground's speed; the yaw that points the flipper at it and a
  slide along its own length are solved from that line. Make the
  flipper reach 3 to 4 texels into the belly so the slide never opens
  a gap.
- Droop the planted flipper 1.5 degrees tip down (and the hind ones
  1.5 degrees outward), lifting the pivot to match, so the tip corner is
  clearly the lowest point: with a flat box all bottom corners tie, and
  `measure` then follows a different corner on each side (left and
  right slides of 0.7 and 1.9 texels from the same keys).
- When the tip rolls up to reach forward, lift the pivot by the inside
  length times the sine of the roll, or the end inside the belly sinks
  below the ground.
- Result on the turtle: stride 0.23 blocks per 2 s, slide 0.5 (front)
  and 0.8 (hind) texels, sink 0.33.

## What went wrong before

- **Flat flippers in `gait.walk`** (green sea turtle, 2026-12): not
  possible; see Shape.

## Examples

None yet.
