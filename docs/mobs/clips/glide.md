# glide

A gait: flight on held wings ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: gulls glide along the shore on stiff wings held in a shallow M, the arm a little up and the hand down and back, with small corrections and slow banking.

From memory and references: broad-winged soarers (eagles, vultures,
storks) hold the wings spread with a slight upward bend and the
primaries apart, bank slowly into wide circles, steer with the tail, and
flap only now and then. Smaller birds glide between bursts of flapping.

## Shape

The spread pose, held: a slight upward bend, the body level and a few degrees
nose down, the legs back. Only the hands and fingers give a few degrees, both
sides alike. No beat, no bank and no steering of the tail: the game banks the
bird, steers with [trim_turn](trim_turn.md), and shows a beat by mixing
in [fly](fly.md). What every clip of a flight keeps to: [flight](../../behaviour/working/flight.md#the-clips-of-a-flight).

```toml
[play]
glide = { claims = ["body", "wing_right", "wing_left"] }
```

- At 0 s every part should be exactly in the pose `fly` starts from.
- The longer the loop, the calmer: 4 to 6 s.

## What went wrong before

- **Beats and banks of its own** (golden eagle, griffon vulture, herring gull):
  they ran against the flight the game showed, and the bird leaned without
  turning. Removed on 2026-12-24.

## Examples

None called good by the owner yet.
