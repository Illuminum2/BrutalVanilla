# Feedback: lion

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), model 0, texture 4, animated 1, variants 4, and one request in the conversation after Ship (the beard tuft)

## What worked well

- `claim` doing the branch, card, draft pull request and issue labels in
  one go, and its "next:" line saying what to do in the same turn.
- The questions on the page (`--questions-file`): the contributor
  settled coats, the hunt and the sleep pose in one card in under three
  minutes.
- `gait.walk` with `body_motion`: the lateral-sequence walk came out at
  slide 0.01, sink 0.01 texel on the first try, and the same clip fitted
  the cub's shorter legs without a change (slide 0.10 at most in its run).
- Update 1: swing 24 -> 30 and cycle 0.5 -> 0.28 s at the same duty took the run from 3.85 to 8.53 blocks/s (#253, plan 8.5), body motion unchanged.
- `check`'s seam and hurry messages named the part and the degrees, so
  each fix was one edit.
- `joints --animation` found the mane swinging into the chest in
  `eat_ground` with numbers I could tune against (2.47 -> 0.26 texel).
- The lynx's build.py as a template for a cat: poses and timelines
  carried over with positions scaled by leg length.

## What did not work

- Answering a note made at a clip's last frame (back at rest) needs
  `--force`, as does a note on the main model when the fix is in a coat
  ([lion-resolve-refuses-rest-frame](lion-resolve-refuses-rest-frame.md)).
- `joints` has no `--model`, so the forms' actions could not be checked
  for gaps; I relied on the forms sharing the male's rotations
  (already reported in alpine_ibex-joints-no-variants.md).
- Note 9 said "bear" for "beard"; a question with three readings settled
  it in one round. Worth doing at once for any note that names a part the
  mob does not have.
- Building three forms meant turning every module-level pose into a
  function of the form's measures after the animations were approved. Had
  the poses been written as `make_poses(g)` from the start, the variants
  step would have been half the work.

## Tips and tricks

- Write the measures as a dict per form and the poses as
  `make_poses(g)` from the model stage on: hips from the leg boxes,
  positions times the leg-length ratio `k`, rotations unchanged.
- A formula in a loop section: start its `between` 0.1 s before the loop
  and end it 0.1 s after, and give lagged parts lags that arrive before
  the loop starts; otherwise the seam kinks (roar jaw 63 -> 8 degrees
  per second).
- Painting a texture for several forms: set positions such as the pale
  flank patches relative to the chest's underside (read the boxes from
  the model in `paint`), not at absolute heights: the cub's body was
  painted pale all over until then.
- A coat on a shorter ramp: write the rules for the main ramp and stretch
  them (`index * (len - 1) / 6`), with a lower floor per coat so a white
  coat never reaches its grey shades.
- A head part with a big mane box: the mane hangs below the skull, so a
  head lowered 40 degrees swings it back into the forelegs; turn the mane
  forward about 12 degrees against the head in that pose.
- Update 1: the lion's gallop sinks its feet at a short duty, unlike the tiger's: swing 30 sank 0.14 texel at duty 0.30, 0.19 at 0.28 and 0.31 at 0.25. Duty 0.30 was kept.

## Problems found

- Update 1: the leg tops dip 1.61 texels into the rump (was 1.53); mane and chest are as before.
- `notes --render` printed only the notes' summary and wrote
  `preview/work/note_4.png` without saying so; I found the file by
  listing the folder.
- `preview --camera` with a negative pitch writes `..._m31_...` in the
  file name while the command was given `-31`; the name it prints is the
  one to open, the obvious guess fails.
- `preview --model X --camera ...` writes the same file name for every
  model, so rendering two forms one after the other overwrites the first.
