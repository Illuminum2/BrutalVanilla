# eat_ground

An action: biting, tearing at or swallowing food on the ground
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

Differs by animal; take it from `behaviour.md`:

- Bear (brown, polar): holds the food down between the forepaws and
  tears at it with backward jerks of the head, chewing between (head
  nods; no jaw part).
- Cat (general knowledge): crouched over the food, the front low, the
  head down at it; a cat chews with its side teeth, so the head tilts to
  one side to shear, and now and then to the other.

## Shape

**The bears'**, 4.4 s: down to the eating pose by 0.8 s, hold to 3.6 s
with the loop section `[1.05, 3.45]` (three tears,
`6 * max(0, sin(2 * pi * (s - 0.4) / 0.8)) ** 3` up and `wave(5, 0.8)`
sideways), up again by 4.3 s. `Timeline(..., ground=True)` keeps the paws
on the ground.

- The brown bear: the front 3 degrees down about the hind hips,
  forepaws forward, the head down about 40 degrees and forward.
- The polar bear: the front 10 degrees down about the hind hips, the
  forepaws 24 forward; the neck (a part carrying the head) 14 degrees
  down, the head 20 more on it.

**The domestic cat's** 4.4 s, its feet planted (`Timeline(planted=LEGS)`):
down to the food by 0.6 s, the loop section 0.9 to 2.5 s, up again by
4.3 s.

- The pose: the body 1.5 k texels down and pitched 6 degrees down about
  the hind hips, the legs `pos(0, 1.5 k, 0)` drawn up into it, the head
  pitched down (`rot(-45)`) and moved down and forward.
- Chewing: the head's pitch `wave(4, 0.4, -0.25) + 4` (a bite each
  0.4 s) and its roll `wave(14, 1.6)` (the tilt to one side, then the
  other), both inside `between(..., 0.7, 3.5, fade=0.2)`.
- Claim only the head (the bear: the neck and the head): the ambients go
  on on the ears and tail.

## What went wrong before

- **A form's head angle** (domestic cat kitten, 2026-12): the adult's
  -45 degrees put the kitten's muzzle 1.3 texels into the ground; -25
  puts it on the ground. Keep the angle per form.
- **The neck leaving the chest** (polar bear, note 18): a neck box in
  the head swings out of the chest when the head goes down and forward.
  A narrower neck (6 instead of 10, so it passes between the forelegs),
  bent 10 degrees down with the head, and less forward travel (2.5
  instead of 3.5 texels) cut the neck surface showing from 146 to 59
  square texels.
- **Fillers rejected** (polar bear, notes 20 to 24): a filler turning
  less than the neck rose above the neck's top line, and two pieces read
  as two necks. What worked: one neck box as its own part on the body,
  carrying the head, pivoted where its top leaves the chest's front (its
  back end swings down into the chest, no gap); the head turns further
  on it (neck 14, head 20 more), and the front of the body dips 10
  degrees about the hips with the forepaws 24 forward. Neck surface
  newly showing 146 -> 18 square texels. Every other clip's head keys
  moved to the neck, so they move as before.

## Examples

None the owner has called good yet: the brown bear's (`mobs/bear`), the
polar bear's (`mobs/polar_bear/build.py`, `eat_ground`) and the domestic
cat's (`mobs/domestic_cat/build.py`, `eat_ground`).
