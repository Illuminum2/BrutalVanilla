# glide

A gait: flight on held wings ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: gulls glide along the shore on stiff wings held in a shallow M, the arm a little up and the hand down and back, with small corrections and slow banking.

## Shape

No beats: a slow bank on the body, the head counter-banked, small out-of-phase waves on each wing and hand:

```python
bank = wave(6, 4.0)
curve(anim, "body", "rotation", x=-PERCH, z=bank)
curve(anim, "head", "rotation", x=PERCH, z=-0.8 * bank)
wing z = sign * (-82 + wave(2, 2.0, phase)); tip y = -8 * sign, tip z = sign * (-8 + wave(3, 1.0, phase))
```

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet.
