# Feedback: reindeer

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (a question set), model 5 (one of them a question), texture 2 (one a question), animated 3, variants 0

## What worked well

- Starting from a merged mob of the same build: the red deer's `build.py` (neck lean, head tilt,
  antler table of 1-texel tines in nested parts, the walk/trot/run/graze/sleep timelines) carried
  over almost unchanged; only the poses' numbers needed retuning for shorter legs and neck.
- `--questions-file` in the concept stage: three decisions (eat_ground vs graze + dig, a trot,
  extra forms and coats) answered in one round, with the objection to `eat_ground` in the
  question's text.
- `measure <id> --pose <name>` for the sleep poses: lowest point, feet below the ground and boxes
  pushed through each other gave the numbers to fix lying and kneeling without pictures.
- `measure --animation` for the gaits: slide and sink per leg settled the walk, trot and run in
  one pass (slide at most 0.10 texel).
- `joints --animation` listed the thigh box swinging through the rump's side before I looked, but I
  read it as an internal contact; the reviewer then saw it (see below).
- The git-diff check of the main `.bbmodel` after the variants (from the bison's lessons): a
  per-key JSON comparison showed only the textures list grew, so the approved model stayed.

Update 1: `behaviour_check.py speeds` gave the target (run 5.28 -> 9.14 blocks/s, factor 1.7 -> 1.0); the existing gallop was already transverse, so swing 26 -> 30 and duty 0.30 -> 0.28 at a 0.355 s cycle was enough, feet slide 0.17 and sink 0.09 at most on all three forms, and the contributor shipped at the first hand-over.

## What did not work

- Commons rate-limited every `refs --add` after a few searches
  ([white_rhinoceros-refs-no-retry-on-429](white_rhinoceros-refs-no-retry-on-429.md), a line added).
- `notes --wait` returned at once while a note and its question were open
  ([western_capercaillie-wait-returns-while-question-open](western_capercaillie-wait-returns-while-question-open.md), a line added).
- `preview --pose` takes no camera, and `measure --pose` says nothing about the muzzle's height,
  which is what a graze pose is about
  ([striped_skunk-preview-pose-no-camera](striped_skunk-preview-pose-no-camera.md), a line added).
- The clip notes must be written to `docs/clips`, which AGENTS.md forbids
  ([reindeer-clip-notes-outside-mob-folder](reindeer-clip-notes-outside-mob-folder.md)).
- Four rounds on the brow "shovel" tine: I built the real animal's flattened brow tine as a
  1x6x3 plate; the reviewer found it odd on the nose, then too big, then still too big. Asking
  after the third round settled it (a plain tine). A first plate that small would not have read as
  a shovel at all, so on a mob this size the feature may simply not survive the blocky style.

Update 1: rebuilding with today's tools also rewrote `sleep` and `dig` (keyframes resampled, at most 0.08 degrees apart) and re-encoded the textures (same pixels); a per-pose comparison against `git show HEAD:` was needed to tell this from a real change.

## Tips and tricks

- A short neck on long legs: let the neck sink into the chest as it tips in the graze pose
  (`rot(-80) + pos(0, -4, -1)`), so the muzzle reaches the ground without spreading the legs.
  Written into `docs/clips/graze.md`.
- Forms of different length on the same legs: keep the belly height and the leg lengths the same
  in every form (the calf's legs are the bull's), so the lying poses' body drop fits all; compute
  the hind hip per form in `build()` and pass it to the kneel pose (`about=`), and scale the leg fold
  for a shorter body, or the calf's folded fore and hind feet cross.
- A thigh or shoulder box that sticks out of the body's side swings through the flank in every
  gait; with an 8-wide body, legs 2 wide and 1 texel in from the side, and a deeper hind column
  (2x15x4) instead of a thigh box, gave the haunch's look with no visible clipping and 2 boxes fewer.
- On the review page, a texel-template eye or nose must fit the form's smaller face: the calf
  needed its own 4-wide nose and the eye one column further forward (`at=(3, 1)`).

Update 1: the stride follows from swing and duty (span = stride x duty), so one trial build with the new swing and duty gives the stride, and the cycle is stride / plan speed; replace every hard-coded cycle length in the clip's `wave()` calls with the one constant.

## Problems found

- `joints --animation` reports `neck - front_leg` penetration above 1 texel (CHECK) in walk, run,
  graze and dig, though both boxes' meeting point is buried inside the chest; a contact between two
  hidden ends could be left out, or marked as hidden, so the CHECK lines point at what shows.
- `measure --animation dig` reports a large seam kink (446 degrees per second) at a loop section
  that ends on a stroke's reversal; it is the motion itself, but the tool cannot tell. A note in
  `docs/animating.md` that a loop on a reversal shows a kink by design would save a round of
  doubt.

Update 1: the forelegs touch the neck 1.09 texels at the run's furthest reach (`joints` CHECK); the approved run already did 1.05, so nothing new.
