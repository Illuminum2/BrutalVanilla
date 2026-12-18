# Feedback: striped_skunk

This note covers the owner's pass of 4 Dec 2026 (a texture rework of the tail after the 3D
gallery) and the move to layered animations of 6 Dec 2026 (lines marked "Animations, 6 Dec"); the
mob's first sessions shipped without a feedback note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 for the texture pass; 1 for the animations (run autonomously, no review page)
- Rounds: texture 7 (one question with three layouts, then six notes on the stripes and on texels
  that flicker where boxes overlap); animations 0 (nobody on the page; checked with `measure`,
  `joints`, `check` and `preview` alone)

## What worked well

- Gait update: duty 0.3 -> 0.25, swing 24 -> 26 and cycle 0.4 -> 0.24 s took the run from 1.78 to 3.86 blocks/s (#253, plan 3.9); stride 0.71 -> 0.93 blocks; slide 0.04, sink 0.05 texel at most; body motion unchanged.
- `ascii --cube <c> --face <f>` was enough to see what read as odd on the tail without opening
  pictures: the white streaks sat on different columns on each section (edges, then middle, then a
  lopsided 3x2 patch), and their counts went straight into the page message.
- Asking with `--question` and three options, recommended one marked, settled the layout in one
  round; the owner picked another option and then refined it with notes, which is what the page is
  for.
- Painted texels in the owner's sketches (`notes` printing cube, face and u, v with the ramp step)
  made notes 19 to 22 exact to carry out: each named the texel and the colour it should match.
- `build --compare` confirmed after each change that only the tail (or the waist) cubes changed.
- Animations, 6 Dec: the badger, moved the same day on `origin/mob/badger`, was the best
  "mob like yours": its commit message and `feedback/badger-clip-notes.md` showed the shape of the
  whole move. The marmot's half-bound and breath scaled to the skunk and were clean in `measure` at
  the first build.
- Animations, 6 Dec: `measure --animation <name>` printing the loop seam's jump and kink caught the
  one bad seam (warn) at once.

## What did not work

- Trying three layouts before asking: `preview --camera --model` refuses a model in `options/`
  and any extra model in the mob's folder, so each option had to be copied over the main model to
  render it, which the running page showed live
  ([striped_skunk-preview-model-options.md](striped_skunk-preview-model-options.md)).
- A `--question` cannot carry pictures, so the three layouts were described in words only; the
  two-options view takes exactly two models.
- I fixed the overlap flicker in pieces: four notes (19 to 22) each found another overlapping texel
  (side rows, then exact shades, then tail_mid's north corners, then the waist's north corners).
  One pass over every face that becomes visible when a part bends would have saved three rounds.
- Animations, 6 Dec: which trunk part breathes on a mob whose trunk is three parts is not said
  anywhere ([striped_skunk-breathe-on-a-split-trunk.md](striped_skunk-breathe-on-a-split-trunk.md)).
- Animations, 6 Dec: `preview --pose` takes no `--camera`, so the curled sleep pose could only be
  looked at from an angle once it was inside a timed clip
  ([striped_skunk-preview-pose-no-camera.md](striped_skunk-preview-pose-no-camera.md)).
- Animations, 6 Dec: getting a box tail to lie over the body took three tries of pitch on three
  sections; I reasoned in each section's angle relative to its parent and got the direction wrong
  twice. Summing the sections' pitch from "pointing straight back" is what worked.

## Tips and tricks

- Gait update: on these short legs the shorter duty and two more degrees of swing kept the feet clean, so the stride grew by a third before the cycle had to shrink.
- Where two boxes of a chain overlap (tail sections, waist and chest), the overlapping texels of
  both show in turn as the parts move. Give both the same colour, and paint them flat (one shade
  per face direction) because `break_up` noise differs between the two boxes. The faces turned
  towards the box before (north faces) show their top row as the chain bends: give that row the
  colour of the markings next to it.
- A marking on a box tail reads best in whole texels: a face row (`p.fy == 0`) or a column
  (`abs(p.x) > 1`) per section, not noise thresholds, which land on different texels per box.
- Animations, 6 Dec: put a loop section's ends in a still moment of every formula, not on the first
  frame of a twitch: the warn's seam at a stamp's start had a kink of 899 degrees per second, 0.03 s
  earlier (both legs still) 16.
- Animations, 6 Dec: a loop section whose formulas' periods do not divide (spray: 1.0 and 0.15 s)
  is fixed by changing the slower period to a multiple of the faster one (0.9 s) and holding the
  pose a little longer, not by touching the poses.
- Animations, 6 Dec: a head turned far round on a turned chest sinks into the chest's side; a
  position offset pulling it forward out of the chest (`pos(0, 0, -0.8)` in the curled pose) took
  the penetration from 1.42 texels to 0.

## Problems found

- `preview --camera --model` (like `measure --model`, see
  `golden_eagle-measure-model-only-in-mob-folder.md`) only takes the main model or a form, not the
  models the two-options step builds in `options/`.
- Animations, 6 Dec: the vocabulary's `sniff` lifts the nose, but both mobs that made it (badger,
  skunk) are ground foragers whose sniff dips it; the brief asked for the skunk's "from the idle",
  which dipped.
- Animations, 6 Dec: the spray's existing CHECKs in `joints` (skull 1.24 texels into the chest,
  front leg 1.0 into the waist, at the full U bend) were there before this pass and are unchanged.
