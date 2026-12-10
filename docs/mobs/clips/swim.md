# swim

A gait: moving through water ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: a gull or duck floats high and level on the water and paddles with the feet in turn under the body; the body bobs a little with each push, the tail is held up.

## Shape

A loop of formulas, no gait tool (swim is played by time):

```python
length = 0.9
curve(anim, "body", "rotation", x=-PERCH + 3 + wave(1.5, length / 2))   # levelled from the perch
curve(anim, "body", "position", y=wave(0.15, length / 2))
curve(anim, "head", "rotation", x=PERCH - 3 - wave(1.5, length / 2))   # held level
curve(anim, "tail", "rotation", x=-8 + wave(2, length / 2, 0.2))
curve(anim, "leg_right", "rotation", x=-10 + wave(28, length))
curve(anim, "leg_left", "rotation", x=-10 + wave(28, length, 0.5))
```

- Claim the body in `[play]` (`swim = { claims = ["body"] }`) when the swim levels it.

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet.
