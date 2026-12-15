# Feedback: domestic_cat

- Agent: Claude Code, Claude Opus 5.5, as a subagent briefed by an orchestrator
- Sessions: 1 (its context was summarised once, in the variants step)
- Rounds: concept 1, model 0, texture 18, animated 9 (5 of them on the kitten and coats)

## What worked well

- `pose_report` and `geometry.posed_quads` from a small throwaway script: searching
  a pose's two or three angles (sitting, the curl, the kitten's sit) against the
  lowest point of each box found poses in one run that would have taken several
  review rounds by eye.
- `Timeline(ground=True)` and `planted=`: sit, sleep, eat_ground, attack and rub
  needed no hand-keyed leg corrections.
- The review page's questions (`--question` with options and a recommendation):
  the blue-eye and kitten-eye choices were each settled in one round.
- Keying every animation from the form's own measures (`k`, the leg's length
  against the adult's) made the kitten's thirteen animations work with two
  angle overrides.
- Comparing the old and new texture pixel by pixel after refactoring texture.py
  for forms caught three texels that changed silently (the tail tip rule).
- Update 1: `behaviour_check.py speeds` gave the target (run 2.21 -> 7.77 blocks/s, factor 3.6 -> 1.0); one scripted sweep of swing (24-36) and duty (0.30-0.22) over both forms gave each stride, and the cycle followed as stride / plan speed (34 degrees, 0.22, 0.215 s). The contributor shipped at the first hand-over.

## What did not work

- The 1-wide sectioned tail took three rounds (notes 20 and 22): whole-texel
  pivots leave a gap or an overlap at every bend, and `joints` reports gap 0 for
  an open wedge ([problem file](domestic_cat-thin-tail-joints.md)).
- `joints --sweep` printed nothing for this mob
  ([problem file](domestic_cat-joints-sweep-empty.md)).
- Options for the contributor cannot be previewed by the agent, and only two at a
  time ([problem file](domestic_cat-options-preview.md)).
- The sleep clip shipped to the animated approval with the whole cat lifted 2.5
  texels during the loaf, because the hanging tail went into the ground and
  `ground=True` lifted everything; nothing warned. Found only when checking the
  kitten's poses.
- `preview --model` takes a bare file name (`domestic_cat_young.bbmodel:grey`),
  not a path; the error says only "is not a model file name".
- The grey coat read "as if covered in something" after Ship: `lynx_fur_grey` is
  blue in its dark steps and warm beige in its light ones, so a third of the
  texels were warm among cool ones. Its row in `style/palettes/README.md` says
  so ("hue 220° (cool) to 40° (warm)"); I had picked it by name without reading
  the row. Read the hue range before reusing a ramp for a plain coat.
- texture.py written for one form used absolute coordinates (the back's height,
  the tail's root); the kitten needed a refactor to read them from the boxes.
  Writing them relative from the start would have saved it.
- Update 1: `measure --animation run` misread the right hind foot's touchdown at duty 0.22 and printed a false slide of 5.49 texels ([problem file](domestic_cat-measure-misreads-short-duty.md)). Also, rebuilding main's own build.py with today's tools already changes the PNG bytes (same pixels) and a few groom/sleep keys by under 0.3 degrees, so a diff of the bbmodel is not only the update's change.

## Tips and tricks

- For a cat: a two-box body (chest, rump as its child) sits by pitching the chest
  about the front shoulders and bending the rump back so its end rests on the
  ground; 40 and -15 degrees on the adult, 35 and -15 on the kitten.
- A curled sleep on box bodies: the rump's yaw plus the head turned the other way,
  the tail wrapping on the head's side, from a loaf with the legs tucked inside.
- A cat's ear flick is a swivel about the ear's upright axis (30 degrees), not a
  tip back.
- Keep per-form angles (sit, feeding head) in the form's size table, so poses()
  stays one function for every form.
- Make texture rules read a Frame of the form's boxes (belly, back, tail root, eye
  row, face) and pick face, nose and ear templates by the box's size.
- `Coat` as data (ground ramp, stripes or none, pale area, patches with a mask
  function) made seven coats a table of eight lines.
- For a plain coat, measure the warm and cool texel counts and the lightness
  spread against another coat before showing it; a plain grey needs a ramp of one
  hue and less mottling (`clouds` 0.4 here).
- In a loop of shell commands that run Python, give each `</dev/null`, or the
  first one swallows the loop's input.
- Update 1: make the run's swing a constant (`RUN_SWING`) and sweep it with the duty from a script that loads build.py, sets the constants and calls `run()` on `body(FORMS[form])`: the `gait.walk` result's stride and overlap warnings for every pair and form in one run. Measure the feet with `gait.contacts(bbmodel.load(...), 'run', table, stride)` and the real table, not `measure`'s read one.

## Problems found

- `joints` names "gap 0" when two boxes still touch at one edge while a wedge
  opens on the other side (in the thin-tail problem file).
- `ground=True` lifts the whole mob when any box goes below the ground, a tail
  included, without a warning; `measure` shows it only as feet above 0. A warning
  when the lift comes from a part that is not a leg would catch it.
- The kitten's tail touches the hind legs at rest, so `joints` lists
  `hind_leg - tail` pairs as joints with gaps up to 1.2 texels in walk and sleep,
  though they are no joint.
- Update 1: the kitten's left hind leg-tail pair (no joint, they touch at rest) shows a gap of 0.51 texel in the run, one over the CHECK limit (0.32 on main); the adult has no CHECK. Playing the run in the game at 7.9 blocks/s (4.7 bounds a second) is left for the owner's lab.
