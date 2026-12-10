# stalk

A gait: the slow, low creep towards prey
([vocabulary](../../style/animations.toml)). **Draft**: written from one
mob (tiger, 2026-12).

## What the animal does

- **Big cats** stalk with the body lowered, the shoulders up and the head
  low and forward in line with the back, eyes fixed; short placed steps in
  the walk's footfalls, slower; ears forward; the tail low and still but
  for the twitching tip; they freeze when the prey looks up (general
  knowledge; the freeze is the game's: it stops the gait).

## Shape

The tiger's, 2.0 s, the walk's footfall table with a smaller swing:

```python
gait.walk(mob, anim, TIGER_WALK, swing=12,
          body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3))
curve(anim, "head", "position", y=-1.5, z=-0.5)
curve(anim, "head", "rotation", x=-4 + wave(-0.4, 1.0, -0.05))
curve(anim, "ear_right", "rotation", x=-8)       # forward (and the left)
curve(anim, "tail", "rotation", x=12)            # low
curve(anim, "tail_tip", "rotation", y=wave(8, 1.0) + wave(4, 0.5, 0.2))   # only the tip
```

- A constant `heave` below 0 lowers the whole body and the gait tool
  keeps the feet on the ground under it.
- Two periods on the tip (1.0 and 0.5 s) keep the twitch from ticking.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet.
