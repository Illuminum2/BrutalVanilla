# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A bear holds the food down between the forepaws and tears at it with
backward jerks of the head, chewing between (head nods; no jaw part).

## Shape

The brown bear's and the polar bear's, 4.4 s: down to the eating pose by
0.8 s (the front 3 degrees down about the hind hips, forepaws forward,
the head down about 32 to 40 degrees and forward), hold to 3.6 s with
the loop section `[1.05, 3.45]` (three tears,
`6 * max(0, sin(2 * pi * (s - 0.4) / 0.8)) ** 3` up and `wave(5, 0.8)`
sideways), up again by 4.3 s. `Timeline(..., ground=True)` keeps the paws
on the ground.

## What went wrong before

- polar_bear (note 18): a neck box in the head swings out of the chest
  when the head goes down and forward. The reviewer saw too much neck.
  A narrower neck (6 instead of 10, so it passes between the forelegs),
  bent 10 degrees down with the head, and less forward travel (2.5 instead
  of 3.5 texels) cut the neck surface showing from 146 to 59 square
  texels.
- polar_bear (notes 20 to 24): fillers did not satisfy the reviewer: one
  turning less than the neck rose above the neck's top line, and two
  pieces read as two necks. What worked: one neck box as its own part on
  the body, carrying the head, pivoted where its top leaves the chest's
  front (its back end swings down into the chest, no gap); the head turns
  further on it (neck 14, head 20 more), and the front of the body dips
  10 degrees about the hips with the forepaws 24 forward. Neck surface
  newly showing 146 -> 18 square texels. Every other clip's head keys
  moved to the neck, so they move as before.

## Examples

None the owner has called good yet: `mobs/bear`, `mobs/polar_bear`.
