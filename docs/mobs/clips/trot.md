# trot

A gait: between walk and run, for hurrying, on diagonal pairs
([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-10, from the domestic pig.

## What the animal does

From general knowledge, not measured: dogs, horses, deer and pigs trot
on diagonal pairs (left hind with right fore), each pair landing
together, with a short moment of suspension at a brisk trot. A farm pig
trots in short bursts when it hurries to food, its upright ears flapping
with every step.

## Shape

Keyed by `gait.walk` with a table that starts with the left hind foot,
as every gait of the mob, so the fade from the walk keeps the legs in
step:

```python
PIG_TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
anim = mob.animation("trot", 0.5, "loop")
gait.walk(mob, anim, PIG_TROT, swing=24, body=gait.body_motion(pitch=1.0, heave=0.5))
```

- Duty about 0.45 per foot; the pig's cycle 0.5 s, swing 24 degrees
  (walk 18): stride 0.73 blocks against the walk's 0.38.
- The bounce is the body's `heave` at twice the cycle's rate; ears and
  tail ride on it at that rate (`wave(..., 0.25, phase)`), a later
  phase for the ears so they flap after the body.
- The posture of hurrying (tail a little up) is a constant offset.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The domestic pig's is the figures
above: slide 0.04 texel, sink 0.04 per `measure`.
