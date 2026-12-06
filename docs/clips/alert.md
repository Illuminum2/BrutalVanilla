# alert

An action: freezing at a noise, then relaxing
([vocabulary](../../style/animations.toml)). Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: the head comes up
fast, both ears swing forward, the animal stands still and listens, and
then goes back to what it did or runs. A rhinoceros snorts once or
twice; its tail curls up.

## Shape

1. **Way in**, 0.35 to 0.5 s, ease `out` or a small `overshoot`: the
   head up, ears forward a moment before it, the tail after it.
2. **Still**, the loop section: a short stretch of the held pose
   (0.5 to 0.8 s). The breath goes on under it, since the body is free.
3. **Way out**, 0.5 to 0.7 s: relaxing.

```toml
[play]
alert = { loop = [2.3, 2.8], claims = ["tail", "ear_right", "ear_left"] }
```

- **No turn of the head.** The game turns the head towards the noise
  ([what the game moves itself](../animating.md#what-the-game-moves-itself));
  a yaw keyed here points one fixed way and adds to that. Leave the head
  unclaimed for the same reason.
- What happens once (a snort, a stamp) goes before the loop section, not
  into it: repeated every half second it reads as a tic.

## What went wrong before

- **A keyed turn "towards the noise"** (rhinoceros, 2026-12): its alert
  yawed the head 12 degrees, always to the same side. Taken out.

## Examples

None the owner has called good yet. The bison's (2 s, the loop 0.6 to
1.4 s) and the rhinoceros's (3.8 s with two snorts before the loop).
