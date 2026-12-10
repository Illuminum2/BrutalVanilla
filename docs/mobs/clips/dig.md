# dig

An action: scraping or scooping the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

- **Sea turtles** nest in two phases: the front flippers sweep out a
  body pit, then the hind flippers scoop the egg chamber, one after the
  other, and finally push sand back (memory, Commons photos).

## Shape

The green sea turtle's, 7.2 s, poses on a timeline:

1. **Way in**, 0 to 1.6 s: one sweep of the front flippers (yaw 30
   forward, 15 back), the body tipping 4 degrees nose down.
2. **Scooping**, the loop section, 1.6 to 4.0 s: hind right then hind
   left, each `rot(-25, -20, 10)` (lifted, turned in, rolled) and back,
   0.6 s each way.
3. **Way out**, 4.0 to 7.2 s: one more scoop, both hind flippers push
   sand back together, rest.

`dig = { loop = [1.6, 4.0], claims = ["body", "front_leg_right", ...] }`

## What went wrong before

Nothing yet.

## Examples

None yet.
