# Feedback: beaver

- Agent: Claude Code, Claude Opus 5.5 (the owner's change requests; the first version was made in an earlier session)
- Sessions: at least 2
- Rounds: 3 notes answered before the first Ship; for the change requests 1 question, answered "Yes, ship it", and no notes

## What worked well

- The warnings of `check` listed every missing animation, the old name `gnaw` and the old variant, so they worked as the checklist.
- `measure --pose` found the teeth 1 texel and the tail 0.41 texel below the ground before the contributor saw them.
- `gait.walk` warned that the front and hind legs met in the run at a swing of 10 degrees; 9.5 cleared it.
- A git worktree let the beaver be changed while another mob had uncommitted work in the main folder.

## What did not work

- In a new checkout the first `notes --wait` handed over the old approvals and Ship and ended with "commit and push the update now". The new animations had not been looked at. docs/workflow.md explains that these events are history, but the tool's last line says the opposite.
- `status` said "Ship pressed and not shipped yet", although the owner had asked for changes.
- `notes --wait` kept saying "commit and push the update now" while a question about shipping was still unanswered.
- Nothing on the page records that the contributor accepts changes made after Ship when they write no note; a question had to stand in for it.

## Tips and tricks

- For an animal with short legs, lower the body by the leg height minus 1 and raise the legs by the same amount, 0.3 texel inwards: it lies on its belly with the legs hidden and no flicker.
- `own_scale` and a timeline both key the position of the legs. For breathing in a pose with moved legs, add a small scale to the body on the timeline.
- A question with "Yes, ship it" and "No, I will write notes" gives a clear answer after a change request.

## Problems found

- `joints` still marks the neck in `fell` (gap 0.57 texel), the same joint in `eat_held` (0.56), and the head and legs in the sleep pose. The contributor was told about the first and the last and chose to ship.
- `measure` checks foot sliding for `walk` only, not for `run` and `trot`.
