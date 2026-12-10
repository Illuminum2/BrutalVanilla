# groom

An action: cleaning the fur, licking a forepaw and wiping it over the
face and ears (the loop section)
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: sitting, the cat lifts a forepaw to its mouth,
licks it several times in quick short strokes, then wipes it from the
ear down over the cheek with the head turned into the paw; lick, wipe,
lick, wipe. Felids groom sitting; the other kinds (the flank, a hind
leg) need a lying pose.

## Shape

The domestic cat's 6.4 s, from the sitting pose
([sit](sit.md)):

1. Sit down, 0 to 0.8 s.
2. **Lick**, 1.3 to 2.6 s: the right forepaw up in front of the mouth
   (`rot(65, 0, 10)`), the head down to it (`rot(-20, 10, 0)` plus half
   a texel down); the licks are the head nodding down at the paw,
   `wave(-5, 0.3, -0.25) - 5` on its pitch.
3. **Wipe**, 3.0 s: the paw up over the cheek (`rot(100, 0, -10)`),
   the head turned and rolled into it (`rot(-15, 30, -20)`), the ear on
   that side pressed down.
4. Lick again 3.4 to 4.9 s; the loop section is 1.4 to 4.9 s.
5. Back to sitting at 5.3 s, standing at 6.2 s.

Claim everything the sitting pose moves, plus the head and the ear the
paw wipes over.

## What went wrong before

- **The wiping paw inside the skull** (domestic cat, 2026-12): at the
  wipe the paw lies 1.6 texels inside the skull's side. That is the paw
  pressed on the cheek; from outside it reads as touching. Measure it
  with `joints` and keep it under the skull's half width.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `groom`).
