# sit

An action: sitting down on the haunches with the front legs straight,
like a dog; held (the loop section), then standing up
([vocabulary](../../../style/animations.toml)). Not the sentry pose with
the forepaws at the chest, which is [lookout](lookout.md). Draft,
2026-12-10.

## What the animal does

A capybara (reference photo of a sitting group, and general knowledge)
lowers its rump to the ground with the hind legs folded forward under
it, keeps the front legs straight and vertical and sits for minutes;
dogs do the same. The front feet stay where they stood.

## Shape

1. **Way in**, about 1 s: the body pitches front up about the front
   legs' pivots, the front legs counter-rotate so they stay vertical,
   the hind legs fold forward under the belly; head and ears a little
   late.
2. **Sitting**, the loop section: its own slow breath on the body's
   scale (the action claims the body, so `breathe` is quiet) and a small
   nod. Two breaths of 2 s, 4 s.
3. **Way out**, about 1 s: the pose backwards.

```python
SHOULDERS = (0, 4, -3)                      # the front legs' pivots
SIT = Pose(body=rot(16, about=SHOULDERS),
           front_leg_right=rot(-16), front_leg_left=rot(-16),
           hind_leg_right=rot(70) + pos(0, 0.5, 0), hind_leg_left=rot(70) + pos(0, 0.5, 0),
           head=rot(-12))
t = Timeline(anim, planted=("front_leg_right", "front_leg_left"))
```

```toml
[play]
sit = { loop = [1.3, 5.3], claims = ["body", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

- **The front legs' length limits the angle.** With one-box front legs
  that stay vertical, the body can only pitch until the rump's lower
  back corner touches the ground: sin(angle) is about the leg's length
  over the distance from the shoulder pivot to that corner. On the
  capybara (legs 4, distance 11) that is 16 degrees; more sinks the
  rump or lifts the front feet. Measure the pose (`measure --pose sit`,
  "lowest point") and take the largest angle that keeps it at 0.
- Leave the head unclaimed: `sway` and the game's looking go on while it
  sits.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The capybara's
(`mobs/capybara/build.py`, `sit`).
