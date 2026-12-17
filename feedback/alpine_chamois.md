# Feedback: alpine_chamois

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (a question on eat_ground), model 0, texture 0, animated 0, variants 0

## What worked well

- Starting from the closest merged mob's script (`mobs/alpine_ibex/build.py`): the chamois has
  nearly the same clip list, so the poses, timelines and `[play]` table carried over and only
  needed the new body's numbers.
- `measure --pose` with "lowest y" per leg and "texels deeper than at rest" turned each pose fix
  into one or two numeric tries (grazing neck -80 -> -115 with the neck 2 texels forward).
- `measure --animation` printing the loop section's seam jump and kink caught a graze loop whose
  tug period did not divide the section (0.5 s into 3.6 s) before anyone played it.
- `check`'s colour count warning (20 > 16) with a per-ramp count of the used shades made the
  texture's ramp ranges easy to narrow.
- Run re-time (#253): swing 28 -> 30, duty 0.30 -> 0.28, heave 0.3 -> 0.25 and cycle 0.45 -> 0.225 s took the run from 3.59 to 8.19 blocks/s (plan 8.2).

## What did not work

- The idea file was missing although issue #113 was free: the "idea from issue" runs had all
  been cancelled, so `next` showed nothing ([problem file](alpine_chamois-idea-action-cancelled.md)).
- `measure --pose` imports `POSES` without calling `build()`, so a form whose poses differ (scaled
  for the kid) cannot be measured with `--model <id>_young.bbmodel --pose`; I could only check the
  kid's poses through `joints --animation`.
- `preview --camera` writes the same file name for every `--model`, so a second render overwrites
  the first; comparing a form and a coat needs a copy in between.
- `--model` wants the bare file name; a path (`mobs/<id>/<id>_young.bbmodel`) is refused with
  "is not a model file name", which reads like the file is wrong.
- Run re-time (#253): `gait.walk` warns that fore and hind legs overlap by 0.3 texel (2.4 on the kid), but it compares extremes that never come together. Frame by frame the adult keeps 2.8 texels clear and the kid touches by 0.13, as before (0.11).

## Tips and tricks

- For a form at another size, keep the body in a dict per form and make the poses in a function of
  the hip points and a scale (leg length against the adult's); position offsets and the leap height
  scale with it, rotations stay. Call it once at import with the adult's values so
  `measure --pose` still finds `POSES`.
- A goat-antelope with an upright neck needs the neck turned far past 90 degrees to graze
  (-115 here, the head +35) and moved forward out of the forelegs.
- With 2x2 legs on a 6-wide body, legs flush with the sides at x 1..3 keep 2 texels between them;
  the kid keeps the adult's width for that reason.
- Four ramps reused (bear_fur, badger_white, panda_brown, skunk_black) cover summer, winter and the
  kid without a new ramp: winter swaps the coat to panda_brown and the dark parts to skunk_black.
- Run re-time (#253): the kid shares the swing and sets its limit. At swing 34 its legs overlap by 0.5 texel, at 30 no more than before.

## Problems found

- The "idea from issue" workflow's concurrency group is global with `cancel-in-progress: false`,
  yet three runs for one issue (opened and two labels in the same second) all ended cancelled;
  pending runs in one group are replaced by the newest, so same-second events can drop the idea.
- `docs/clips/alert.md` still says "Draft" and "from memory"; the bison, rhinoceros, red deer and
  now chamois alerts all exist without a reviewed example.
