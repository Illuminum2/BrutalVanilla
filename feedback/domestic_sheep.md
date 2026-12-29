# Feedback: domestic_sheep

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (one context compaction during the animation stage)
- Rounds: concept 2 (three questions, one note), model 1 (a size question), texture 2, animated 4, variants 0

## What worked well

- `measure --animation` for gaits and actions: the walk's touchdowns and
  slide (0.01) were right the first time from `gait.walk` with `gait.WALK`,
  and the same command per form (`--model domestic_sheep_young.bbmodel`)
  showed that the lamb floated 0.3 texel asleep before anyone saw it.
- The loop seam lines of `measure` (graze 0.04 degrees, sleep 0.0014 of
  scale) made the `[play]` loop sections a matter of numbers.
- `--questions-file` at the concept stage: three questions at once (dark
  coat, tail, ram) settled the forms and coats in one round.
- The clip notes: graze.md's neck filler and sleep.md's `ground=True`
  advice were used as written.
- `build --form` with `fit(mob)` deriving the poses from the built model:
  the animations needed no copy per form.

Update 1: the #269 selector check, `measure --animation run --model <form>.bbmodel` and a `joints.report` diff against HEAD answered the whole update in numbers; the contributor shipped without notes.

Update 2: splitting each leg at the wool sleeve's lower edge into leg and shin let the knees and hocks bend without moving the sleeves; `measure --animation sleep` (hooves within 0.05 texel in every frame, all three forms) answered the update in numbers, and the contributor shipped without notes.

Update 3: `geometry.cube_matrices` with `pose_offsets` gave the legs' reach past the wool over the whole lying part of `sleep` for all three forms in one short script (2.0 texels in front and 1.8 behind before, none after), so the fix was two constants and no trial and error.

## What did not work

- A wool layer is not described anywhere in the guides: what the game
  hides when shorn, how it is tinted, how to texture and breathe it. I
  worked it out from the idea and wrote [domestic_sheep-no-wool-layer.md](domestic_sheep-no-wool-layer.md).
- The neck gap while grazing took four notes (#6 to #9). The cause of the
  last one, `match_flush` copying the bare neck's skin onto the wool
  filler's coplanar top, was invisible at rest and in `check`
  ([domestic_sheep-match-flush-on-hidden-faces.md](domestic_sheep-match-flush-on-hidden-faces.md)).
- `joints --sweep` printed only its header through the CLI
  ([domestic_sheep-sweep-prints-nothing.md](domestic_sheep-sweep-prints-nothing.md)).
- Forms could not be run through `joints`, and `measure --pose` uses the
  main model's poses on a form
  ([domestic_sheep-forms-unchecked-by-joints.md](domestic_sheep-forms-unchecked-by-joints.md)).
- Commons returned 429 several times in a row while gathering references
  (added to the existing white_rhinoceros-refs-no-retry-on-429.md).
- `joints` without `--animation` on a mob with a 15 s sleep ran past the
  2-minute shell limit; per animation it is fast.

Update 1: nothing blocked. The cattle's gallop numbers (swing 34, duty 0.28) carried over; only the clip length was set from stride / plan speed (0.3 s for 6.9 blocks/s). Today's tools resample the graze and sleep eases slightly differently (same values, key times shifted about 0.01 s) and re-encode the textures (same pixels), so those show in the bbmodel diff without a change to them.

Update 2: the review page sat unopened for a while, and German was selected after the handover, so the 21 card texts needed `review/de.json` before the page read fully in German. `missing_german` in `tools/brutalvanilla/review.py` lists them all; the `--ask` warning shows only five.

Update 3: the knees and hocks came through the short wool since update 2 and nobody noticed, because the long winter coat hides them; look at a lying pose without the winter coat too.

## Tips and tricks

- Wool as a layer of `wool_*` parts over bare `torso`, `neck`, legs:
  paint the wool with a near-neutral ramp (the game tints it) and the
  skin under it fully, since it shows when shorn.
- `own_scale` on a body with a wool part fails ("already has scale
  keys"): scale the body once and give each child part the inverse
  scale plus `(1/a - 1) * arm` as position, so only the barrel breathes.
- A filler for a bending neck in a fleece: its own part turning by about
  three quarters of the neck's angle; paint its hidden texels as the
  fleece around them (no joint darkening), and keep its faces out of the
  plane of every other cube, or `match_flush` gives it their colours.
- Write the poses as `poses(hips, drop, turn)` and a `fit(mob)` that reads
  the built model (`mob.part("hind_leg_right").pivot`, which parts exist):
  forms then share every animation.
- Horns as four 2-texel boxes per side, each overlapping the one before
  with no shared face plane, read as a spiral at 16 blocks.
- Use `--size 420x360` and `--camera=YAW,PITCH` for quick stills.

Update 1: `joints.report` returns its lines and prints nothing, so a script must print them; the 14 run CHECK lines on the ewe (9 on the lamb) are the approved run's, none deeper.

Update 2: let the shin reach one texel up into the leg so the bent joint shows no gap, and fit each form's lying pose to its own span and sleeves (the bare-legged lamb lies lower).

Update 3: move the folded legs' pivots inwards along the body as it sinks instead of changing their angles: the hooves stay on the ground and the timing stays as approved. A tenth of a texel sideways keeps them off the torso's side faces.

## Problems found

- `joints --sweep` prints nothing through the CLI (see its file).
- `match_flush` writes onto hidden faces, so a texel that shows only in
  a pose can take a neighbour's colours (see its file).
- `joints` has no `--model`; `measure --pose` ignores a form's own poses
  (see its file).
- `preview --camera` error "bad camera: not enough values to unpack" for
  a one-number `--size`, which names neither option.

Update 1: `behaviour_check` still warns that alert and graze have no mark sound; both were there before and are not part of this update.

Update 2: none found in the sleep change; the gradle build needs Java 25 and a `python3` on PATH on this Windows machine.

Update 3: neither `check` nor `joints` reports a leg that reaches past the body's wool in a lying pose. On a shorn sheep the legs still reach 0.8 texels past the torso (3.0 before).
