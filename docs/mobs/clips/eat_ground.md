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
- polar_bear (note 20): still too much. A hidden filler as a part of its
  own (`nape`, 4 wide, inside the chest, neck and skull at rest, pivot at
  the chest's front) tilting -26 degrees with the head's -32 fills the
  opening between chest and neck; the neck's exposed surface out of the
  chest 59 -> 35 square texels, and what shows is the filler's fur.
- polar_bear (notes 21, 22): the reviewer saw that filler stick up above
  the neck: any filler that turns less than the neck rises above the
  neck's top line once the neck drops. Fixed as the sheep's wool_scruff:
  the filler at the neck's slope, its top a texel under the neck's, pivot
  below and behind the neck's; and most of the lowering moved into the
  body (front 10 degrees down about the hips, forepaws 24 forward), so the
  head turns only 22 against the chest. Filler top showing 0; neck newly
  showing 51 -> 31 square texels; leg tops 3.5 texels into the chest
  (hidden). Lower the front with the body first; a head that drops a long
  way against a still chest always opens the neck.

## Examples

None the owner has called good yet: `mobs/bear`, `mobs/polar_bear`.
