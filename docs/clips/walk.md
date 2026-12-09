# walk

The gait at walking speed, keyed by `gait.walk`
([the walk](../animating.md#the-walk)). Draft, 2026-12-09: notes from the
reticulated giraffe only.

## What the animal does

- **Giraffes** walk lateral-sequence with a short lag between the hind
  and the front foot of one side (touchdowns 0, 0.12, 0.5, 0.62), so it
  looks like a pace; duty factor about 0.7. The long neck pumps forward
  as each front foot lifts and back as it lands, twice a cycle.

## Shape

- reticulated_giraffe: 1.6 s, swing 16, lift 2, body roll 1.5, pitch 0.5,
  heave and surge 0.3; neck `wave(3, 0.8, -0.05)`, upper neck
  `wave(1.5, 0.8, -0.12)`, head the opposite `wave(-2, 0.8, -0.12)` so it
  stays steadier than the neck; ears and tail late. `measure`: slide at
  most 0.08 texel, sink 0.01.
- Legs split at a knee (a shin part) need no keys of their own in the
  walk: `gait.walk` keys the upper part and the shin follows straight.

## What went wrong before

Nothing yet.

## Examples

None yet called good by the owner.
