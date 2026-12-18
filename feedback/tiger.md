# Feedback: tiger

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (one long session, its context summarised twice)
- Rounds: concept 1 (plus a set of answered questions), model 1, texture 8 (+1 ramp question), animated 0, variants 0

## What worked well

- #253 swim: one cycle 1.2 -> 0.63 s with the four-leg paddle and its swing kept took the swim from 0.90 to 1.71 blocks/s (plan 1.7); `joints` stayed at main's values. The contributor took it at the first look.
- `measure <id> --pose <name>` and its "lowest point" line: every ground fault in the action poses
  (sit −9.5, up −4.7, feeding −2.9, side −0.6 texels) was found and fixed in numbers before the
  contributor saw an animation. The animation stage went through without a note.
- `measure --animation <name>` on a loop section (split, seam jump, seam kink) made the loop
  sections of pounce, eat_ground, sleep, rub and scratch quick to verify.
- `gait.walk` with `body_motion`: the lateral-sequence walk and the rotary gallop measured slide
  ≤ 0.08 and sink ≤ 0.05 texel on the first try, and they stayed that clean on both forms.
- Rules in model space for the texture (`sheet.shade` with a rule per texel): once the stripe rule
  measured "around the body from the spine", one formula painted the stripes over the back and
  down both flanks, and the forms and coats needed only the model's measures passed in.
- `Timeline(planted=...)` for rub, roar and scratch: the feet stay put without hand work.
- Update 1: swing 24 -> 30, duty 0.30 -> 0.25 and cycle 0.5 -> 0.28 s took the run from 3.19 to 8.51 blocks/s (#253, plan 8.5), body motion unchanged.
- The Variants tab with a form and a coat in two dropdowns: one hand-over covered 3 models × 3
  coats.

## What did not work

- The texture took 8 notes, all on the flank stripes: bands that did not run round the body
  (note 3), one stripe stepping a row (6), an unfinished end at the belly (7), too straight (8), and
  bands two texels thick where the curve met the gap pattern (9, 11). A stripe that is one texel wide
  on a box body is a sampling problem: each fix to the curve moved the aliasing somewhere else.
- A build with 15 animations took about 3 minutes, and `joints` over all clips more than 5, so
  every pose fix was slow ([tiger-build-takes-three-minutes.md](tiger-build-takes-three-minutes.md)).
- `joints` has no `--model`, so the forms could not be checked with it; my first loop over the forms
  printed nothing because the argument error went into a grep
  ([tiger-joints-has-no-model-option.md](tiger-joints-has-no-model-option.md)).
- Update 1: `gait.walk` warns that the cub's legs overlap by 3.3 texels, but it compares extremes that never come together. Frame by frame it is 0.95 texel (1.06 before).
- At claim time there were no ideas to claim: the idea Action runs had been cancelled
  ([tiger-idea-action-runs-cancelled.md](tiger-idea-action-runs-cancelled.md)).
- A question asked on a wrong premise (the card's size, which includes the tail) could not be taken
  back from the page; I removed it from `review/questions.json` by hand
  ([tiger-no-way-to-take-back-a-question.md](tiger-no-way-to-take-back-a-question.md)).
- I got the swim's signs wrong at first (head −12, body −3: nose and front down) and caught it only
  in the preview; the sign table in the vocabulary was right, and I had not read it again.

## Tips and tricks

- For stripes on a box body, paint a band where `(t / gap) % 1 < 1.05 * stretch / gap`, with
  `stretch` the derivative of any curve added to `t`. The band stays one texel wide however the
  spacing changes, with no holes and no double rows. Keep the curve at zero across the back
  (`min(down / 2, 1)`) so no band steps at the back's edges.
- Make every stripe one flat step of the dark ramp (`1 + (p.ny > 0.5)`) and let the coat vary
  around it: noise on the stripes pushes a face over 7 colours.
- For forms, keep the adult's poses and wrap each in `P(pose)`. It scales the texel moves by the
  form's leg length and maps `about=` hip points to the form's own pivots. Scale the texel amounts
  outside poses by hand too (`heave`, the leap's height, positions in `curve`), and leave a part
  that keeps the adult's size (the cub's head) unscaled.
- Before handing a form over, build the adult with animations stubbed out and diff it against the
  approved file: cubes, pivots, UV offsets and each face's texels. The approved adult then stays
  byte-identical (it did here, apart from the new coat part).
- Run a lying-down pose through `measure --pose`: a roll onto the side or a sit turns the hanging
  tail and the upper legs into the ground. `ground=True` then lifts the whole body, which looks like
  hovering. Lift the tail or droop the legs instead.
- A cub with the adult's head on a short body puts its forepaws in the head's path; set the
  forelegs a texel further back and lift the head a texel where a pose already lifts it.
- To find a slow build, time each animation function on the built model in a scratch script. The
  walk, the run and every planted timeline took 12 to 19 s each; the rest took under 2.
- Update 1: on the cub a shorter duty lowers the leg overlap: at swing 30 it is 1.44 texels with duty 0.28 and 0.95 with 0.25, because the forelegs have left the ground before the hind legs reach forward.

## Problems found

- Update 1: the longer swing opens the gap between head and forelegs, which only touch at rest, from 0.53 to 0.78 texel. The leg tops dip 1.41 texels into the chest (was 1.29).
- `joints` cannot load a form's model (no `--model`), while `measure` and `preview` can.
- `measure --model <form> --pose <name>` poses a form with build.py's `POSES` as written, not as
  the form's build scales them, so its numbers are for a pose the form never plays.
- A `pkill -f "assets.py joints tiger"` in the same shell line as a heredoc that mentioned those
  words killed its own shell: my fault, not the tool's, but worth knowing when stopping a background
  run.
- `preview --camera` writes every model and coat to the same file name
  (`camera_<yaw>_<pitch>_<zoom>.png`), so rendering several variants in a row overwrites them unless
  each is copied away.
