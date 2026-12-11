# take_off

An action: from the ground into the air, ending in `fly` ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-11.

## What the animal does

From memory: a crouch, a spring off the legs with the wings raised high,
a hard first downbeat while the feet are still down, then one or two
quick beats with the legs trailing. A light bird is airborne in under a
second; a heavy one takes longer and runs.

## Shape

Poses on a timeline, the parrot's 0.9 s: `CROUCH` 0.15, `RAISED` (wings
high) 0.3, `PUSH` (first downbeat, body forward and up) 0.45, a beat up
and down 0.6 and 0.72, `fly`'s frame 0 at the end. The eagle's 1.6 s is
the same with heavier poses.

- The last key must be exactly `fly`'s first frame, with no lag on it
  (a lagged part arrives after the clip's end and the timeline refuses).

## What went wrong before

- None yet.

## Examples

None the owner has called good yet. Golden eagle, parrot.
