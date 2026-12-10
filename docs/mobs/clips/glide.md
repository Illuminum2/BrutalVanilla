# glide

A gait: flight on held wings, soaring or gliding
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory and references: broad-winged soarers (eagles, vultures,
storks) hold the wings spread with a slight upward bend and the
primaries apart, bank slowly into wide circles, steer with the tail, and
flap only now and then. Smaller birds glide between bursts of flapping.

## Shape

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

None the owner has called good yet. The golden eagle's and the griffon
vulture's (`build.py`, `glide`).
