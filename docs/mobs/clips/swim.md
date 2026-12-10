# swim

A gait played by time: moving through water
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

- **Sea turtles** (green sea turtle) fly underwater: both front flippers
  beat together, down and back on the power stroke with a twist, up and
  forward on the recovery; the hind flippers trail and steer. About one
  stroke in 2 s cruising (memory and Commons footage).
- **Crocodiles, beavers**: the tail drives, the legs lie back
  (their `behaviour.md`).

## Shape

The green sea turtle's, a 2 s loop of formulas only:

```python
curve(anim, "front_leg_right", "rotation", x=wave(12, 2.0, 0.25), y=wave(-22, 2.0), z=wave(35, 2.0, 0.25))
curve(anim, "hind_leg_right", "rotation", x=wave(-8, 2.0, 0.35), y=wave(6, 2.0, 0.35))   # trail, late
curve(anim, "body", "position", y=wave(-0.6, 2.0, 0.25))                                 # bobs against the stroke
```

The left side mirrors yaw and roll. The flippers are legs of the rig, so
the gait claims them without a `[play]` line.

## What went wrong before

Nothing yet.

## Examples

None yet.
