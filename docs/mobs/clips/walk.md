# walk

A gait: the normal one, played by distance walked
([vocabulary](../../../style/animations.toml), [the walk](../animating.md#the-walk)).
Draft, 2026-12-10.

## What the animal does

Most quadrupeds walk a lateral sequence (hind foot, then the fore foot
of the same side), each foot down more than half the cycle. Vanilla
trots every quadruped instead; keep the real gait.

## Shape

The wild boar's and the domestic pig's, heavy and short-legged:

```python
PIG_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
anim = mob.animation("walk", 1.0, "loop")
gait.walk(mob, anim, PIG_WALK, swing=18, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1))     # the nod after each front footfall
```

- Swing 18 to 20 degrees on short, thick legs; duty 0.6 (boar) to 0.65
  (pig). Ears and tail follow at twice the cycle's rate with a later
  phase.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
