# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A chicken (from memory): two or three backward scrapes with one foot,
then the other, a step back, and quick pecks at the scraped spot with the
head up between them; over and over while it feeds.

## Shape

The chicken's (`mobs/chicken/build.py`, `eat_ground`), 5.0 s, loop
section 0.4 to 4.4 s, claims `head`, `leg_right`, `leg_left`:

- 0 to 0.4 s: into a look pose, the body tipped 8 degrees nose down with
  the legs turned back by the same so they stay upright, the head down 18.
- 0.6 to 2.4 s: each foot scrapes twice: forward and up (22 degrees on the
  look pose's leg angle, lifted 0.8 texel, ease out), then back along the
  ground (-24, 0.2 texel up, ease in), 0.2 s each.
- 2.8 to 4.0 s: the body tips forward as far as a peck needs (the least
  tilt that brings the beak within 0.4 texel of the ground, computed from
  the form's own beak and pivots, so the rooster and the chick fit), two
  pecks of 0.6 s: `-30 * sin(pi * c / 0.6) ** 2` on the head's pitch.
- back to the look pose at 4.4 s, to rest at 5.0 s.

## What went wrong before

Nothing yet.

## Examples

None yet.
