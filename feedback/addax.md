# Feedback: addax

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (a forms-and-coats question), model 3, texture 1, animated 0, variants 0

## What worked well

- Gait update (#253): duty 0.35 -> 0.25, swing 21 -> 24 and cycle 0.4 -> 0.333 s took the run from 3.61 to 6.91 blocks/s (plan 6.9); stride 1.44 -> 2.3 blocks, 3 strides a second; body motion unchanged.
- Building from the closest mob: the ibex's `build.py` and `texture.py`
  were a near-complete template for a horned bovid (gait tables, the
  graze and sleep timelines, the side-eye placement by position). The
  walk, trot and gallop came out clean on the first build (slide at most
  0.05, sink at most 0.12 texel) with the ibex's body-motion numbers.
- `measure` and `joints` numbers made every model note quick to answer:
  the three neck notes were each one change, measured and resolved
  without a second round.
- `ascii --cube skull` showed at once that the muzzle hides the middle
  of the skull's front, after the face template's warnings ("hidden
  inside another cube") stopped the build. Raising on hidden features is
  the right default.
- The contributor's attached photo (note 5) settled a colour question
  in one round that words alone would not have.

## What did not work

- The first problem files were written at the end, not when each
  problem happened; I note it so the owner knows they are from memory
  of this one session.
- The venv warnings in the worktree ([addax-worktree-venv-warnings.md](addax-worktree-venv-warnings.md)).
- `preview --camera` with `--model` overwrote one render with another
  ([addax-camera-preview-name-ignores-model.md](addax-camera-preview-name-ignores-model.md)).
- `joints --animation sleep` and `check` with a form ran past the
  shell's 2-minute timeout ([addax-slow-joints-and-check.md](addax-slow-joints-and-check.md)).
- Poses written as module constants (as the ibex does) had to be turned
  into a function of the form's measures for the calf, a refactor in the
  variants step. Writing them from the start as `poses(shape)` would
  have saved it.

## Tips and tricks

- Gait update (#253): swing 25 gave a 2.39-block stride but a hind foot sank 0.15 texel; 24 kept it at 0.13 (the calf 0.15).
- For a form with another body, keep one `SHAPES = {None: ..., "young":
  ...}` table of boxes and pivots, and compute the poses from it
  (hips from the hind leg, the lying drop from the belly's height, the
  leg offsets scaled by the leg's length). The calf's graze and sleep
  then needed only one number of its own (how far the neck drops).
- A face template on the skull's front must leave out what the muzzle
  covers; put markings that should show from the front on the muzzle's
  `up` and `north` faces instead, placed by `p.z` within the cube (front
  to back) rather than by row, so the face's UV orientation does not
  matter.
- A pale coat near the top of its ramp goes flat: values that clamp at
  the light end lose `break_up`'s variation. Keep the rule's maximum a
  half step below the last shade (here 3.5 of 4).
- A bovid's graze with a short neck tilted at rest: neck `rot(-80)` plus
  a small drop, head `rot(18)` back, body `rot(-9)` about the hind hips,
  feet planted, put the muzzle on the ground.

## Problems found

- The idea listed `eat_ground` for a grass eater; the vocabulary says
  `eat_ground` is for meat-eaters and omnivores, so the concept used
  `graze`. The idea sweep could check the eating name against the diet.
- `measure --pose` prints each leg's lowest point but not the head's or
  the muzzle's, so checking that a grazing muzzle reaches the ground
  took a picture.
