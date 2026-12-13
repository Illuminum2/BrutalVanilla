# roar

An action: a loud call with the mouth open
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

A roaring animal raises the head and stretches the neck, opens the mouth
and calls in pulses (a red deer's roar, a lion's, a bull walrus's bellow).
The walrus bull also makes knocks and bell-like sounds under water, with
its throat pouches; the clip is the bellow in air (Wikipedia, from memory
for the pulses).

- **Big cats** take a breath with the head up a little, then roar with
  the head pushed forward and down, the mouth wide, the ears flattened,
  the body heaving the sound out in pulses; the roar lasts 1 to 2 s
  (general knowledge).

## Shape

1. **Way in**, about 0.6 s, ease `out`: the head up (walrus 26 degrees),
   the body a little up in front, the jaw open (16 degrees).
2. **The loop section**: the pulses of the call, each a further opening
   of the jaw (4 degrees) and a small push of the head (2), 0.6 s each;
   three pulses, `loop = [1.0, 2.8]`.
3. **Way out**, about 0.6 s.

Claim the head and the jaw: their pose is the point.

The tiger's, 2.6 s, `Timeline(planted=LEGS)`:

1. **Breath in**, 0 to 0.4 s: `INHALE`, the head up 6 and back, the body
   0.4 back.
2. **The roar**, 0.65 to 1.75 s: `ROARING`, the jaw open 38 degrees, the
   head down 6 and forward, the ears back 26; two heaves:
   `head x = between(wave(2, 0.55), 0.7, 1.75, fade=0.1)` and the body's
   z `wave(-0.3, 0.55, 0.1)`.
3. **Settling**, to rest by 2.4 s, the ears 0.08 s late.

## Examples

None the owner has called good yet. The walrus's (`mobs/walrus/build.py`, `roar`).

## What went wrong before

- tiger: a body offset downwards in the poses (y −0.2, +0.3) sank the
  feet into the ground; move the body only along z and plant the legs.
