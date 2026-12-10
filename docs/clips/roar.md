# roar

An action: a loud call, the mouth wide
([vocabulary](../../style/animations.toml)). **Draft**: written from one
mob (tiger, 2026-12).

## What the animal does

- **Big cats** take a breath with the head up a little, then roar with
  the head pushed forward and down, the mouth wide, the ears flattened,
  the body heaving the sound out in pulses; the roar lasts 1 to 2 s
  (general knowledge).

## Shape

The tiger's, 2.6 s, `Timeline(planted=LEGS)`:

1. **Breath in**, 0 to 0.4 s: `INHALE`, the head up 6 and back, the body
   0.4 back.
2. **The roar**, 0.65 to 1.75 s: `ROARING`, the jaw open 38 degrees, the
   head down 6 and forward, the ears back 26; two heaves:
   `head x = between(wave(2, 0.55), 0.7, 1.75, fade=0.1)` and the body's
   z `wave(-0.3, 0.55, 0.1)`.
3. **Settling**, to rest by 2.4 s, the ears 0.08 s late.

## What went wrong before

- tiger: a body offset downwards in the poses (y −0.2, +0.3) sank the
  feet into the ground; move the body only along z and plant the legs.

## Examples

None the owner has called good yet.
