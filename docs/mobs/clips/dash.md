# dash

An action: a sudden burst forward, crouch, push off, one long bound,
landing into the gait ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-11.

## What the animal does

The game's dash under a rider (vanilla's camel dashes). Real camels do
not jump; they burst into a gallop when frightened. So the clip is one
galloping bound: a crouch on the hind legs, the push with the hind legs
stretched back and the front legs reaching, a short flight with the
legs gathered, the landing on the front legs.

## Shape

The dromedary's 1.6 s, five poses:

1. Crouch, 0 to 0.3 s (ease out): hind end down (`rot(5, about=FRONT_SHOULDERS)`),
   hind legs forward under the body with the hocks bent.
2. Push, to 0.5 s (ease in): body tips nose-down about the hips, hind
   legs back 30, front legs forward 40, the neck stretched.
3. Flight, to 0.75 s: body 2 texels up, legs gathered.
4. Reach, to 0.95 s: front legs forward to land, hind legs behind.
5. Back to rest, to 1.45 s, ease out; ears and tail 0.08 to 0.12 s late.

- The game moves the mob forward; the clip lifts the body only a little
  (2 texels), as a leap's note says for a hop.
- Check the crouch with `measure --pose crouch`: the hind feet sank 1.7
  texels at first; bending the hocks more and lifting the leg half a
  texel put them on the ground.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The dromedary's
(`mobs/dromedary/build.py`, `dash`).
