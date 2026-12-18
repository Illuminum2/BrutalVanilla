# Feedback: grey_wolf

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 2 (forms and coats questions), model 0, texture 0, animated 0, variants 0

## What worked well

- Gait update: duty 0.3 -> 0.25, swing 30 -> 32 and cycle 0.45 -> 0.26 s took the run from 3.88 to 8.56 blocks/s (#253, plan 8.5); stride 1.75 -> 2.23 blocks; slide 0.16, sink 0.08 texel at most; body motion unchanged.
- Starting from the lynx (same size class, same rig, owner's blocky rework) gave working numbers for
  breathing, sway, ear flicks, the bite, eating and the sleep timeline at once; the "start from a mob
  like yours" advice saved most of the animation stage.
- `measure --animation` contact tables made the gaits quick to settle: walk and trot came out under
  0.05 texel of slide and sink on the first build; the gallop's one sinking forefoot (0.71) showed
  up as one number and was fixed by halving the body pitch.
- `measure --pose` and `joints --animation` found every clip (tail into the ground when sitting,
  head into the chest when howling, hind legs into the chest while lying) before the contributor saw it.
- `build --compare` confirmed the forms refactor left the approved main texture untouched (11 of 11 cubes).

## What did not work

- Claiming from the worktree with the main checkout's tool (`../../tools/assets.py claim`) made the
  branch in the main checkout and left the worktree detached; the review page then could not find
  the mob ([grey_wolf-claim-main-checkout](grey_wolf-claim-main-checkout.md)).
- Only one question can be open on the page at a time; the second `--question` was refused, so the
  forms and coats questions took two rounds where `--questions-file` would have taken one. The
  refusal message could point to `--questions-file`.
- `measure --pose` and `preview --pose` use the module-level `POSES`, which are the main model's;
  for a form with another body they report parts under the ground that the form's own animation
  does not have. There is no way to measure a form's own poses.

## Tips and tricks

- Gait update: the stride scales about with sin(swing) / duty, so the new cycle can be worked out from the old natural speed before building: one build was enough.
- Write the build from a `MEASURES` table per form from the start (chest, rump, head, muzzle, ear,
  leg, tail) and derive every pivot and pose point (hips, body drop, head pivot, tail pivot) from
  it; poses become a function `poses(front_hips, hind_hips, drop, ...)`. Adding forms then needs
  no change to the animations.
- In `texture.py`, read the model's layout once with a probe rule that returns `np.nan`
  (`sheet.shade(FUR, probe)`) and store it; the other rules then use relative heights (body
  underside, rump top, head front) and work on every form.
- Coats on ramps of different lengths: write the rules on a 7-step scale and multiply by
  `(len(ramp) - 1) / 6`; the main coat stays byte-identical.
- A 3-wide tail cannot be centred on a 6-wide rump (half texels); a 2-wide, 3-deep tail reads bushy
  from the side and still turns about its middle.
- Two 3-wide hind legs do not fit under a 6-wide rump; 2-wide, 3-deep legs fit and read as a
  wolf's slim legs from the front.

## Problems found

- `measure --pose` ignores `--model` for the pose's numbers (see above): the pose dict is the main
  model's, so a form is measured in the main model's pose.
- The skills' "Done when" for the animation stage asks for a clip note per animation made; `walk`
  and `trot` had none although every mob makes a walk. I wrote short drafts.
