# Feedback: red_squirrel

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 3 for update 1 (one built the animations, one corrected and shipped them, one moved them to the layered clips and the variants to coats, run without a reviewer); the first version was shipped without a feedback note
- Rounds: update 1: one question answered (the run's feet), no other notes

## What worked well

- Update 1: duty 0.3 -> 0.25, swing 26 -> 32 and cycle 0.4 -> 0.2 s took the run from 1.47 to 4.34 blocks/s (#253, plan 4.3); stride 0.59 -> 0.87 blocks, 5 bounds a second; body motion unchanged.
- Update 1: one shared pose (`CURLED`) for the end of `fall_asleep`, all of `sleep` and the start of `wake_up`. The whole sleep pose could be replaced late by changing that pose, and the joins stayed exact (0.0 difference).
- Update 1: a `--question` with two options settled whether an approved motion may be changed, in one answer.
- Update 1: `gait.walk`'s result lines showed at once which amount made the run's feet sink, without building the model.
- Update 1: `check`'s warnings were a complete checklist for the move to layers and coats; with them gone the card, the clips and the play file agreed.
- Update 1: one shared pose per far position paid off again: joining fall_asleep, sleep and wake_up into one `sleep` was a matter of offsetting times, and putting the way out at 9.0 s (a whole number of every period) kept the old formulas' phases without touching them.
- Update 1: `bbmodel.look` plus `render.turnaround` compared the new coats with the old variant models pixel for pixel (0 pixels differ) in a few seconds.
- #253 climb: the sloth's stance slide (#296) fitted as it was: a 2.7-texel slide at five strides a second gives 1.70 blocks/s on every paw, with no leg-body `joints` CHECK; the contributor took it at the first look.

## What did not work

- Update 1: one `build` takes over a minute and `check` about five with nine animations and two variants while other work runs on the machine (the same as [heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)).
- Update 1: the first sleep pose passed every number (feet on the ground, no gaps) and was still wrong: an upright lump with the ears sticking out of the ball. Only a picture from the side and one from the front showed it.
- Update 1: a refused push was reported as someone else's update ([red_squirrel-update-push-error-misread.md](red_squirrel-update-push-error-misread.md)).
- Update 1: the brief asks for the animations and the coats as two parts in that order, but both live in the same `build()`; the animation commit needed a temporary state with the old variant code put back and the variant models rebuilt.
- Update 1: the squirrel's tail flick is no sideways swish, yet `tail_swish` is the gesture it had to become ([red_squirrel-tail-flick-is-no-swish.md](red_squirrel-tail-flick-is-no-swish.md)).
- Update 1: a climb whose legs grip in place has no speed to write into `behaviour.md` ([red_squirrel-climb-speed-without-stride.md](red_squirrel-climb-speed-without-stride.md)).
- #253 climb: the body's roll moved the gripping paws, so it was dropped.

## Tips and tricks

- Update 1: sweep duty and swing first, then set the cycle to stride / plan speed. Duty 0.22 with swing 36 still kept the feet clean (slide 0.09, sink 0.05) on these legs.
- Update 1: try sleep poses in a throwaway script that calls `render.camera_view(model, id, yaw, pitch, offsets=pose.offsets(model))` for a few poses in one sheet. It takes seconds, a build takes minutes.
- Update 1: for a tail folded over the back, let the body lie flat first and move the tail's base about a texel forward; the tail then reaches over the head without raising the body.
- Update 1: parts of the same width that fold onto each other share their side planes. A scale of 1.03 to 1.06 across, in that pose only, keeps them apart.
- Update 1: in a bound with short legs, `heave` is what pushes the swinging front feet into the ground. 0.1 with `lift=1.3` gave 0.08 texel of sink, 0.3 with `lift=1` gave 0.65.
- Update 1: `notes --wait --timeout` is in minutes.
- Update 1: a stamp of a box leg swung back sinks its toe by `L cos + c sin - L`; a position lift of about 0.8 texel as a half sine over the stamp keeps it on the ground. Look with `measure --frames 300`, not the default 8 ([red_squirrel-measure-frames-hide-a-stamp.md](red_squirrel-measure-frames-hide-a-stamp.md)).
- Update 1: a coat's part can sit inside the part it belongs to (`coat_winter_tuft_right` inside `ear_right`): it follows the ear's flick, and `own_scale` on the body leaves it alone, since only the body's direct children are held still.
- Update 1: in `texture.py`, a parameter named `coat` (as the building guide's example has it) hides a painter function named `coat`; rename the function.

## Problems found

- Update 1: `gait.walk` gives no warning for a sink above its own aim of 0.15 texel; the run was approved with 0.65.
- Update 1: `measure --animation run` measures no slide or sink against the `[run]` table, only the walk's.
- Update 1: in the approved `idle`, the stamping front foot goes 0.16 texel into the ground for a moment; left as it was.
- Update 1: `joints --animation sleep` shows CHECK lines that the approved sleep poses had before the move (hind legs 1.6 texel apart under the ball, the ears 1.2 texel into the folded tail tip, the head 1.5 texel into the front legs 0.4 s into waking); left as they were.
- #253 climb: still no tool measures a climb's speed (`speeds` keeps showing `-`); checked with the throwaway script described in [the sloth's problem file](brown_throated_sloth-climb-speed-unmeasured.md). The legs part from each other a little more than on main (hind legs 1.66 vs 1.09 texel), left as it is.
