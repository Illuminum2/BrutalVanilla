# Flat flippers do not fit `gait.walk`

`gait.walk` needs legs that hang straight down. A sea turtle's flippers
lie flat on the sand (1 texel high boxes, yawed at rest), so the walk had
to be keyed by hand with `curve` from a solved tip path. Two traps cost
several rebuilds:

- With a flat box every bottom corner is at y 0; `measure`'s contact
  (the lowest corner) then follows a different corner on each side, so
  the same mirrored keys gave slides of 0.7 and 1.9 texels.
- `read_stride` takes the median over all four legs, so hind flippers
  with a different travel than the front ones shift the stride.

What would help: `gait` support for flat, sideways limbs (a tip point to
keep planted instead of a sole), or a note in `animating.md` on keying
such a walk.
