# trot

A gait: between walk and run, for hurrying, mostly on long-legged hoofed
animals ([vocabulary](../../../style/animations.toml),
[the gait changes with speed](../animating.md#the-gait-changes-with-speed)).
Draft, 2026-12-10.

## What the animal does

From memory, not yet checked against footage: the diagonal legs move as
pairs (left hind with right fore, then right hind with left fore), each
foot down a little under half the cycle, so there are two short moments
with no foot down. The body bounces twice per cycle; the head is held
steadier than in the walk, the tail often lifted a little. Antelopes,
deer and horses trot; bears and camels do not (they pace).

## Shape

Keyed by `gait.walk` with the diagonal pairs, beginning with the left
hind foot like every gait of the mob. The addax's:

```python
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
anim = mob.animation("trot", 0.7, "loop")
gait.walk(mob, anim, TROT, swing=20, body=gait.body_motion(heave=0.3, roll=0.5))
half = 0.35
curve(anim, "neck", "rotation", x=2 + wave(-1.5, half, -0.05))     # against the bounce: the head stays level
curve(anim, "tail", "rotation", x=-15 + wave(5, half, -0.25))
```

- Duty 0.45; swing 20 on legs of 10 and 11 texels gives a stride of
  1.07 blocks, about 1.5 blocks per second at 0.7 s: between the
  walk's 0.67 and the gallop's 3.6.
- The bounce comes twice per cycle, so the head's and tail's formulas
  run at half the cycle's length.
- Slide 0.03, sink 0.02 texel, no warning, with heave 0.3 and roll 0.5.

## What went wrong before

Nothing yet.
