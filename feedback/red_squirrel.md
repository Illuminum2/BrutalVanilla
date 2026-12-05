# Feedback: red_squirrel

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 for update 1 (one built the animations, one corrected and shipped them); the first version was shipped without a feedback note
- Rounds: update 1: one question answered (the run's feet), no other notes

## What worked well

- Update 1: one shared pose (`CURLED`) for the end of `fall_asleep`, all of `sleep` and the start of `wake_up`. The whole sleep pose could be replaced late by changing that pose, and the joins stayed exact (0.0 difference).
- Update 1: a `--question` with two options settled whether an approved motion may be changed, in one answer.
- Update 1: `gait.walk`'s result lines showed at once which amount made the run's feet sink, without building the model.

## What did not work

- Update 1: one `build` takes over a minute and `check` about five with nine animations and two variants while other work runs on the machine (the same as [heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)).
- Update 1: the first sleep pose passed every number (feet on the ground, no gaps) and was still wrong: an upright lump with the ears sticking out of the ball. Only a picture from the side and one from the front showed it.
- Update 1: a refused push was reported as someone else's update ([red_squirrel-update-push-error-misread.md](red_squirrel-update-push-error-misread.md)).

## Tips and tricks

- Update 1: try sleep poses in a throwaway script that calls `render.camera_view(model, id, yaw, pitch, offsets=pose.offsets(model))` for a few poses in one sheet. It takes seconds, a build takes minutes.
- Update 1: for a tail folded over the back, let the body lie flat first and move the tail's base about a texel forward; the tail then reaches over the head without raising the body.
- Update 1: parts of the same width that fold onto each other share their side planes. A scale of 1.03 to 1.06 across, in that pose only, keeps them apart.
- Update 1: in a bound with short legs, `heave` is what pushes the swinging front feet into the ground. 0.1 with `lift=1.3` gave 0.08 texel of sink, 0.3 with `lift=1` gave 0.65.
- Update 1: `notes --wait --timeout` is in minutes.

## Problems found

- Update 1: `gait.walk` gives no warning for a sink above its own aim of 0.15 texel; the run was approved with 0.65.
- Update 1: `measure --animation run` measures no slide or sink against the `[run]` table, only the walk's.
- Update 1: in the approved `idle`, the stamping front foot goes 0.16 texel into the ground for a moment; left as it was.
