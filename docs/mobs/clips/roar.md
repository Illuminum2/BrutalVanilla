# roar

An action: a loud call with the mouth open
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

A roaring animal raises the head and stretches the neck, opens the mouth
and calls in pulses (a red deer's roar, a lion's, a bull walrus's bellow).
The walrus bull also makes knocks and bell-like sounds under water, with
its throat pouches; the clip is the bellow in air (Wikipedia, from memory
for the pulses).

## Shape

1. **Way in**, about 0.6 s, ease `out`: the head up (walrus 26 degrees),
   the body a little up in front, the jaw open (16 degrees).
2. **The loop section**: the pulses of the call, each a further opening
   of the jaw (4 degrees) and a small push of the head (2), 0.6 s each;
   three pulses, `loop = [1.0, 2.8]`.
3. **Way out**, about 0.6 s.

Claim the head and the jaw: their pose is the point.

## Examples

None the owner has called good yet. The walrus's (`mobs/walrus/build.py`, `roar`).
