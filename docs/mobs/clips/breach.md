# breach

An action: a fast rise through the surface that carries the body clear
of the water, then a fall back on its side or back
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A whale or dolphin dives a little, then swims up hard and leaves the
water near upright, often twisting, and falls back on its side with a
splash. Orcas lift most of their body out. From the orca's references.

## Shape

The orca's, 3.6 s, the body's rise as pose offsets:

1. **Dip**, to 0.4 s: nose down 10 degrees, 6 texels lower.
2. **Launch**, to 0.85 s, ease `in`: 62 degrees nose up, 26 texels up,
   the pectorals out.
3. **Apex**, to 1.3 s, ease `out`: 55 degrees, rolled 35, 40 texels up.
4. **Fall**, to 1.85 s, ease `in`: rolled 85, 10 texels up.
5. **Splash**, to 2.1 s: on its side, 4 texels under.
6. **Back to rest** under water, to 3.5 s: rolls upright.

The air time fits a parabola (`T = sqrt(8 * HEIGHT / g)`, as in
[leap](leap.md)): 40 texels up in about a second, a little faster than
real gravity.

## What went wrong before

Nothing recorded yet.

## Examples

None called good by the owner yet.
