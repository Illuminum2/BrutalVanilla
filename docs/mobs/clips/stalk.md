# stalk

A gait: creeping up on prey, low and slow
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory of big cats: the body sinks on bent legs, the head is held
low and forward in line with the back, the ears point forward, and each
foot is placed slowly; the cat may freeze mid-step. The tail lies low
and still.

## Shape

The sabre-toothed tiger's (after the tiger's in PR #124), 2.0 s a cycle,
keyed like the walk with the walk's footfall table:

```python
result = gait.walk(mob, anim, CAT_WALK, swing=11,
                   body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.4 * K()))
curve(anim, "head", "position", y=-1.5 * K(), z=-0.5 * K())
curve(anim, "head", "rotation", x=-4 + wave(-0.4, 1.0, -0.05))
```

- The lower body is a constant `heave` and `pitch` in `body_motion`, so
  the gait tool solves the legs under it; never a body key afterwards.
- A swing about two thirds of the walk's (11 against 16 degrees) and a
  cycle half again as long read as careful steps.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
