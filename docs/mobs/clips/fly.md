# fly

A gait: flapping flight ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-10.

## What the animal does

Large birds beat slowly and deeply (golden eagle about 3 a second);
small bats 10 to 15 a second (Wikipedia, Bat flight), too fast to read
at 20 frames a second.

## Shape

- A loop of whole beats; at 0 s every part in the pose `take_off` ends
  in and `land` starts from (the spread pose), so they join.
- Downstroke and upstroke as one sine on the wing's roll; the hand bends
  on the upstroke only; the body rises with each downstroke (0.4 texel on
  a 3-high bat body). Feet at the root get the body's rise too.
- Erratic flight (bats): two body-roll waves of different period plus a
  slow yaw, each minus its value at 0 so the clip starts in the spread pose.

## What went wrong before

- None yet.

## Examples

- Golden eagle (`mobs/golden_eagle/`): 0.6 s beats, the hand folding on
  the upstroke. Pipistrelle: 0.25 s beats, slowed from the real 0.07 s.
