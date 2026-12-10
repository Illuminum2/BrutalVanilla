# eat_ground

An action: biting, tearing at or swallowing food on the ground, for
meat-eaters and omnivores ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-10, from the lion.

## What the animal does

From memory: a big cat crouches over the kill, the head down at it,
tearing with short tugs and shearing with the side teeth, the head
tilted.

## Shape

The lion's (`mobs/lion/build.py`, `eat_ground`), 4.8 s, all legs planted:

1. **Way in**, to 0.7 s: `feeding`, the body 2 texels down and 6 degrees
   nose down about the hind hips, the head 40 degrees down and 2 texels
   forward, the legs drawn up 2 texels.
2. **Hold** (loop 1.0 to 3.8 s, two head twists of 1.4 s): small tugs,
   head `x 2.5 + wave(2.5, 0.7)`, `y wave(1.5, 0.7)`, `z wave(3, 1.4)`,
   the jaw chewing `wave(5, 0.35) - 5`.
3. **Way out**, to 4.6 s.

## What went wrong before

- **Too much head motion** (lion, note 7): tugs of 6, 4 and 8 degrees
  "shake his head that much it looks weird". About 2.5, 1.5 and 3 read as
  tearing.
- **A mane hung from the head swings into the chest and legs** (lion,
  note 6): with the head 45 degrees down, the 12-high mane box went 2.5
  texels into the forelegs and chest. Turn the mane part forward against
  the head's tilt (12 degrees; 30 opened a 3-texel gap) and reach the
  head out (2 texels): penetration under 0.3, gaps under 0.2.

## Examples

None the owner has called good yet.
