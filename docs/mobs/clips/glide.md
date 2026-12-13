# glide

A gait: flight on held wings ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: gulls glide along the shore on stiff wings held in a shallow M, the arm a little up and the hand down and back, with small corrections and slow banking.

From memory and references: broad-winged soarers (eagles, vultures,
storks) hold the wings spread with a slight upward bend and the
primaries apart, bank slowly into wide circles, steer with the tail, and
flap only now and then. Smaller birds glide between bursts of flapping.

## Shape

No beats: a slow bank on the body, the head counter-banked, small out-of-phase waves on each wing and hand:

```python
bank = wave(6, 4.0)
curve(anim, "body", "rotation", x=-PERCH, z=bank)
curve(anim, "head", "rotation", x=PERCH, z=-0.8 * bank)
wing z = sign * (-82 + wave(2, 2.0, phase)); tip y = -8 * sign, tip z = sign * (-8 + wave(3, 1.0, phase))
```

A long loop: the body level and a few degrees nose down, the head
counter-rotated to stay level, a slow bank (`wave(8 to 10, length)`),
the tail twisting with it, the finger feathers flexing a few degrees,
and one or two slow beats faded in with `between`.

```toml
[play]
glide = { claims = ["body", "wing_right", "wing_left"] }
```

- At 0 s every part should be exactly in the pose `fly` and `land`
  start from, so the game can fade between them.
- The longer the loop, the calmer: the vulture's is 6 s with one beat,
  the eagle's 4 s with two.

## What went wrong before

Nothing yet.

## Examples

None called good by the owner yet.
