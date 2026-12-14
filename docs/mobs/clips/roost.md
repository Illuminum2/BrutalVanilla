# roost

An action for bats: from flight up to a ceiling, hanging head down by
the feet asleep (the loop section), then letting go back into flight
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From the idea and general knowledge, not checked against footage: a bat
flies up under its roost, brakes with its wings, flips so its feet
reach the ceiling and grips; it hangs head down with the wings folded
and wrapped round the body. To leave it lets go, falls a short way head
first and opens its wings.

## Shape

Starts and ends in `fly`'s first pose (`from = to = "fly"`). The pipistrelle's
times for 9 s:

1. **Up and grip**, 0 to 0.9 s: wings brake forward (body pitched up 30),
   the body and the root-level feet swing head down about the hip
   (`rot(-110, about=HIP)`, a little past) and back to the hang
   (`rot(-90, about=HIP)`, feet `rot(-180, about=HIP)`), all lifted so the
   feet grip at the model's top.
2. **Settling**, to 2.1 s: wings wrap round the chest, head tucks.
3. **Asleep**, the loop section, 2.5 to 6.5 s: two breaths of 2 s,
   `wave(0.02, 2.0)` on the body's width, one ear twitch.
4. **Waking and letting go**, 7.0 to 9.0 s: head looks round, back to the
   plain hang, falls head first turning level, wings open.

## What went wrong before

- **The hang as land/sleep/take_off** (pipistrelle, 2026-12): actions must
  start and end at rest, and rest is the bat on the ground (the crawl
  needs it), so a `land` ending hanging was refused by `check`. One action
  from fly to fly holds the whole roost.
- **Wing through the torso while braking** (pipistrelle): a wing raised
  past level about a shoulder pivot below the torso's top edge cuts the
  torso; keep the braking wing at or below 60 degrees above its fold.

## Examples

None the owner has called good yet.
