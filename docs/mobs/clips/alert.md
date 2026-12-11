# alert

An action: freezing at a noise, then relaxing
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-06.

## What the animal does

From memory, not yet checked against references: the head comes up
fast, both ears swing forward, the animal stands still and listens, and
then goes back to what it did or runs. A rhinoceros snorts once or
twice; its tail curls up.

## Shape

1. **Way in**, 0.35 to 0.5 s, ease `out` or a small `overshoot`: the
   head up, ears forward a moment before it, the tail after it.
2. **Still**, the loop section: the held pose, at least 1 s. The breath
   goes on under it, since the body is free.
3. **Way out**, 0.5 to 0.7 s: relaxing.

```toml
[play]
alert = { loop = [1.95, 2.95], claims = ["tail", "ear_right", "ear_left"] }
```

- **No turn of the head.** The game turns the head towards the noise
  ([what the game moves itself](../animating.md#what-the-game-moves-itself));
  a yaw keyed here points one fixed way and adds to that. Leave the head
  unclaimed for the same reason.
- What happens once (a snort, a stamp) goes outside the loop section,
  never into it: before it, or in the way out where the animal does it
  on leaving (the red squirrel stamps after coming down). Repeated every
  half second it reads as a tic.

## What went wrong before

- **A keyed turn "towards the noise"** (rhinoceros, 2026-12): its alert
  yawed the head 12 degrees, always to the same side. Taken out.
- **A still of half a second** (bison 0.8 s, rhinoceros 0.5 s after a
  way in of 2.3 s; 2026-12): the old advice was a short stretch. A still
  hold is at least 1 s, and the way in only as long as the head coming
  up and the snorts need.
- **The rabbit's thump** (European rabbit, 2026-12-11): both hind feet
  drum, not one; twice, 0.27 s apart, before the still hold, each a lift
  of 0.7 texel and 8 degrees over 0.18 s. A crouch that lowers the body
  must raise the legs by as much, or the feet sink.

## Examples

None the owner has called good yet. The bison's (2 s, the loop 0.45 to
1.5 s) and the rhinoceros's (3.95 s, two snorts before the loop, the
loop 1.95 to 2.95 s).
