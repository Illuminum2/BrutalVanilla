# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

- **Crocodile**: bites and swallows with the head tossed back.
- **Seals**: swallow small fish whole; a bigger one is grabbed, shaken
  and tossed up to be swallowed head first (general knowledge).

## Shape

The grey seal's, 3.8 s: down to the food in 0.6 s (the way in); the hold
0.6 to 3.0 s grabs (jaw open 18 degrees, the upper head lifting 8), shakes
twice (`head` yaw `wave(14, 0.4)` from 1.0 to 1.8 s), tosses up (neck
14, head 22, jaw open 22) and swallows, back down; then up to rest.
`[play]` `eat_ground = { loop = [0.6, 3.0], claims = ["neck", "head", "jaw"] }`.

- Measure the reach with `measure --pose`: the grey seal's first try sank
  the head 5.6 texels into the ground; neck -11 and head -6 degrees put
  it on the ground (0.1 below).

## What went wrong before

Nothing yet.

## Examples

None approved by the owner yet.
