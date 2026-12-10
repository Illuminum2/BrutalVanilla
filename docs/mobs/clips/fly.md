# fly

A gait: flapping flight ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: a herring gull beats about three times a second, easy and even, the hand folding down and back on the upstroke; legs tucked back.

## Shape

Formulas on a beat angle, the golden eagle's with a faster beat:

```python
beat, length = 0.36, 0.72
stroke = lambda t: np.sin(angle(t) + 0.2 * np.sin(angle(t)))   # quicker downstroke
up = lambda t: (1 - np.cos(angle(t))) / 2                     # 0 at 0 s: so take_off and land join
wing z = s * (-82 - 30 * stroke(t)); wing y = s * (90 - 8 * up(t)); tip z = s * (-8 - 18 * up(t))
```

- Every term must be 0 at t = 0 where the glide pose has none: `90 - 8 * (1 - up)` left the wing 8 degrees off GLIDE and `check` warned on both `take_off` and `land`.

## What went wrong before

- Gull: see the last line of Shape.

## Examples

None called good by the owner yet.
