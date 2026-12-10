# swim

A gait: moving through water ([vocabulary](../../style/animations.toml),
[what a gait claims](../animating.md#what-a-gait-claims)). Draft,
2026-12-10.

## What the animal does

- **Crocodile**, **beaver**: the tail sweeps, the legs lie back.
- **Seals** (phocids): the hips and hind flippers sweep side to side,
  the flippers later and wider; the fore flippers lie against the body
  and only steer (general knowledge).

## Shape

The grey seal's, a loop of 1.2 s:

```python
curve(anim, "body", "rotation", y=wave(3, 1.2, 0.5))           # the chest against the sweep
curve(anim, "neck", "rotation", y=wave(2, 1.2, 0.0))           # holds the head steady
curve(anim, "hips", "rotation", y=wave(12, 1.2, 0.0))
curve(anim, "hind_leg_right", "rotation", x=-8, y=wave(18, 1.2, -0.12))   # and the left alike
curve(anim, "front_leg_right", "rotation", x=-50)              # back against the body
```

`[play]` adds what drives it to the claims:
`swim = { claims = ["hips", "hind_leg_right", "hind_leg_left"] }`.

## What went wrong before

Nothing yet.

## Examples

None approved by the owner yet.
