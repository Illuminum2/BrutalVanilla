# Feedback: skunk

This note covers only the owner's pass of 4 Dec 2026 (a texture rework of the tail after the 3D
gallery); the mob's first sessions shipped without a feedback note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 for this pass
- Rounds: texture 7 (one question with three layouts, then six notes on the stripes and on texels
  that flicker where boxes overlap)

## What worked well

- `ascii --cube <c> --face <f>` was enough to see what read as odd on the tail without opening
  pictures: the white streaks sat on different columns on each section (edges, then middle, then a
  lopsided 3x2 patch), and their counts went straight into the page message.
- Asking with `--question` and three options, recommended one marked, settled the layout in one
  round; the owner picked another option and then refined it with notes, which is what the page is
  for.
- Painted texels in the owner's sketches (`notes` printing cube, face and u, v with the ramp step)
  made notes 19 to 22 exact to carry out: each named the texel and the colour it should match.
- `build --compare` confirmed after each change that only the tail (or the waist) cubes changed.

## What did not work

- Trying three layouts before asking: `preview --camera --model` refuses a model in `options/`
  and any extra model in the mob's folder, so each option had to be copied over the main model to
  render it, which the running page showed live
  ([skunk-preview-model-options.md](skunk-preview-model-options.md)).
- A `--question` cannot carry pictures, so the three layouts were described in words only; the
  two-options view takes exactly two models.
- I fixed the overlap flicker in pieces: four notes (19 to 22) each found another overlapping texel
  (side rows, then exact shades, then tail_mid's north corners, then the waist's north corners).
  One pass over every face that becomes visible when a part bends would have saved three rounds.

## Tips and tricks

- Where two boxes of a chain overlap (tail sections, waist and chest), the overlapping texels of
  both show in turn as the parts move. Give both the same colour, and paint them flat (one shade
  per face direction) because `break_up` noise differs between the two boxes. The faces turned
  towards the box before (north faces) show their top row as the chain bends: give that row the
  colour of the markings next to it.
- A marking on a box tail reads best in whole texels: a face row (`p.fy == 0`) or a column
  (`abs(p.x) > 1`) per section, not noise thresholds, which land on different texels per box.

## Problems found

- `preview --camera --model` (like `measure --model`, see
  `golden_eagle-measure-model-only-in-mob-folder.md`) only takes the main model or a form, not the
  models the two-options step builds in `options/`.
