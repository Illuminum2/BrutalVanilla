# roar

An action: a loud call with the mouth wide open
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory of big cats: a breath in with the head a little up, then the
call with the jaw wide and the ears back while the flanks push the air
out in a few heaves; the head lowers through the call in a tiger, lifts
in the sabre-toothed tiger as made here.

## Shape

The sabre-toothed tiger's, 2.6 s, feet planted:

1. **Inhale**, to 0.4 s: head up 4 degrees, body back 0.4.
2. **The call**, 0.65 to 1.75 s: jaw open 50 degrees, ears back 22; the
   head nods `between(wave(2, 0.55), 0.7, 1.75, fade=0.1)` and the body
   heaves forward and back with the same period.
3. **Close and settle**, to 2.4 s, the ears 0.08 s late.

```toml
[play]
roar = { claims = ["head", "jaw", "ear_right", "ear_left"] }
```

## What went wrong before

- A jaw that opens wide shows its top face and the muzzle's underside,
  hidden at rest (sabre-toothed tiger): paint them as the inside of the
  mouth (dark), or they show in the coat's colour.

## Examples

None the owner has called good yet.
