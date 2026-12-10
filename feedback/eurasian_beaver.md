# Feedback: eurasian_beaver

- Agent: Claude Code, Claude Opus 5.5 (the owner's change requests; the first version was made in an earlier session)
- Sessions: at least 3 (the third moved the animations to layers, 2026-12-06, without a reviewer on the page)
- Rounds: 3 notes answered before the first Ship; for the change requests 1 question, answered "Yes, ship it", and no notes

## What worked well

- The warnings of `check` listed every missing animation, the old name `gnaw` and the old variant, so they worked as the checklist.
- `measure --pose` found the teeth 1 texel and the tail 0.41 texel below the ground before the contributor saw them.
- `gait.walk` warned that the front and hind legs met in the run at a swing of 10 degrees; 9.5 cleared it.
- A git worktree let the beaver be changed while another mob had uncommitted work in the main folder.
- Layers pass: `check`'s five warnings were the checklist again, and `measure --animation <name>` printing the seam of each loop section made the three loop sections quick to close.
- Layers pass: `preview --camera ... --standing` showed the gestures and the fell's tilts without the page.
- Layers pass: the moved marmot on its branch was the nearest example for breathe and the sleep as one action.

## What did not work

- In a new checkout the first `notes --wait` handed over the old approvals and Ship and ended with "commit and push the update now". The new animations had not been looked at. docs/mobs/workflow.md explains that these events are history, but the tool's last line says the opposite.
- `status` said "Ship pressed and not shipped yet", although the owner had asked for changes.
- `notes --wait` kept saying "commit and push the update now" while a question about shipping was still unanswered.
- Nothing on the page records that the contributor accepts changes made after Ship when they write no note; a question had to stand in for it.
- Layers pass: the default timeline tolerance (0.5 degree) is wider than the loop seam check (0.2); all three loop sections were refused until `tolerance={"rotation": 0.1}` ([problem](eurasian_beaver-loop-seam-tolerance.md)).
- Layers pass: the ear flick's example sign tipped the beaver's upright ear forward ([problem](eurasian_beaver-ear-flick-sign.md)).
- Layers pass: the hurry stretch could not both start near the curled pose and leave out the look round ([problem](eurasian_beaver-hurry-after-uncurling.md)).
- Layers pass: a card length of exactly 1.0 block falls between the small and the medium row of the ambients table ([problem](eurasian_beaver-ambient-row-boundary.md)).
- Layers pass: `preview --model :dark` is refused; the coat is `beaver.bbmodel:dark` ([problem](eurasian_beaver-preview-coat-argument.md)).

## Tips and tricks

- For an animal with short legs, lower the body by the leg height minus 1 and raise the legs by the same amount, 0.3 texel inwards: it lies on its belly with the legs hidden and no flicker.
- `own_scale` and a timeline both key the position of the legs. For breathing in a pose with moved legs, add a small scale to the body on the timeline.
- A question with "Yes, ship it" and "No, I will write notes" gives a clear answer after a change request.
- Layers pass: put a loop section's seam where only continuous formulas run, a whole number of their periods apart: in a pause between bursts (eat_held), or inside a burst at the same phase (fell). An old clip that tilts one way once and the other way twice has no such pair; make the last burst match the first.
- Layers pass: when moving three sleep clips into one, shift every formula's phase with them: a `wave` of period 0.8 moved by 9.2 s turns over unless given phase 0.5.
- Layers pass: check an ear flick's direction from the side (`preview --camera 270,0 --animation ear_flick_right --time 0.1`) before taking a sign.

## Problems found

- `joints` still marks the neck in `fell` (gap 0.57 texel), the same joint in `eat_held` (0.56), and the head and legs in the sleep pose. The contributor was told about the first and the last and chose to ship.
- `measure` checks foot sliding for `walk` only, not for `run` and `trot`. (Layers pass: it measures `run` now too.)
- Layers pass: nothing checks where a hurry stretch starts against the loop's pose, so a 38-degree crossfade passes silently.
- Layers pass: `docs/mobs/animating.md#gestures` and `docs/mobs/clips/ear_flick.md` give the flick back as pitch -18, which on an upright ear is forward by `docs/vocabulary.md`.
