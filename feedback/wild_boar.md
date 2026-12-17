# Feedback: wild_boar

- Agent: Claude Code, Claude Opus 5.5 (update 1; the first version was shipped without a feedback note); update 2: Claude Code, Claude Fable 5.2, as a subagent in a git worktree
- Sessions: update 1: 3 (one built the animations, one fixed the lying poses and shipped, one moved the clips to layers and made the forms and coats without the review page, on the owner's brief); update 2: 1 (the form female, unattended on the orchestrator's brief)
- Rounds: update 1: one question answered on the page (the charge's tail), no further notes, shipped after the second session's handover; the third session ran unattended, with no rounds on the page; update 2: no notes, one handover message (`--ask`), then Ship

## What worked well

- Gait update: duty 0.3 -> 0.25, swing 30 -> 32 and cycle 0.4 -> 0.24 s took the run from 3.39 to 7.23 blocks/s (#253, plan 7.3); stride 1.36 -> 1.74 blocks; slide 0.11, sink 0.06 texel at most; body motion unchanged; the charge keeps its own timing.
- Update 1: `joints <id> --animation <name>` named the clips in the lying poses (the skull in a front leg by 1.5 texels, the head in the chest by 1.4) with the time and the point, so each was one changed pose.
- Update 1: `measure --frames 140` shows the feet between the keyframes; standing feet stay within 0.1 texel of the ground.
- Update 1: one `--question` with two options settled whether to touch an approved motion, and the answer came while other work was running.
- Update 1, layers: `check`'s warnings listed every step of the move (old names, loop modes, the play file, `idle`, each old variant's new place) and went quiet one by one.
- Update 1, layers: `measure --animation` prints the loop seam's jump; with the fit tightened to 0.1 degree and 0.01 texel all three seams stayed under 0.07 degree.
- Update 1, layers: the texture painter refused the first old form, a tusk tip in front of the eye ("skull north (1, 1) is hidden inside another cube"), which saved a look at a picture.
- Update 2: `build` printed "unchanged" for the main model, the play file and the old form after `build.py` was restructured for the sow, which proved in one line that the approved models stayed byte-identical.
- Update 2: `measure --model wild_boar_female.bbmodel` and `--animation sleep` gave her sizes and the lying body's height (`position y -4.53` against the boar's `-3.9`) without a picture; `update` and `review` ran from a git worktree with no change.
- Update 2: the texture painter and `check` took the form with other boxes (a 6-wide face, a 3-high snout, no tusks) on the first build, all four coat textures included.

## What did not work

- Update 1: `build` takes about 100 seconds and `check` longer, since the planted feet of ten animations are solved every time, and `measure --pose` builds the whole mob too ([heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)). It set the pace of every small pose change.
- Update 1: a changed animation makes both old variants stale, so `check` fails until `build --variant` ran for each.
- Update 1, layers: the sleep's hurry stretch cannot start close to the loop's pose when the waking lifts the head 24 degrees off the ground ([wild_boar-hurry-start-after-waking.md](wild_boar-hurry-start-after-waking.md)).
- Update 1, layers: a coat part that extends the ridge was held still by the charge's `own_scale` on the ridge ([wild_boar-coat-part-under-own-scale.md](wild_boar-coat-part-under-own-scale.md)).
- Update 1, layers: `joints` has no `--model`, so checking the form meant a scratch copy of the checkout with the form's file as the main model.
- Update 2: `measure --model` and `preview --model` refuse a form's file until the card's `[forms]` has its line ("is not a model of mobs/wild_boar/"), so the card line must be written before the first look at the numbers; the message could say so.
- Update 2: the poses are module constants written for the boar's measures (`HIND_HIPS`, `pitch(hip=(6, 7))`, `SIDE`'s `pos(3, -4, 0)`), and [building](../docs/mobs/building.md#forms) only says to key from the parts' own measures. A form with other pivots would have meant rewriting them; the sow was shaped around it instead (shortened at the front only, hind hips kept).
- Update 2: `on_ground` lifts a body that sinks but never lowers one that floats: a narrower form lies a texel above the ground with the boar's SIDE pose, and neither `check` nor `measure` names it. It showed only in the arithmetic of the pose.
- Update 2: `preview` makes the committed turnaround for the main model only; a form has no sheet, so the pull request shows nothing of the sow.
- Update 2: the venv set up by docs/setup.md has no pytest, so the tests were not run locally.
- Update 2: from the orchestrator's report: the review page offers no approval or Ship while no agent waits with `notes --wait`, so an unattended run that must not block cannot be shipped from the page until an agent waits again.

## Tips and tricks

- Gait update: give the run its own `RUN` constant and tie every `wave` period in `run` to it, so a later retime is one number.
- Update 1: a one-box leg has no knee. When the animal lies down, let the body rest on the folded legs (body 1 texel higher, legs 1 texel lower) so less of them disappears in the belly. While it rolls onto its side the lower legs still go up to 3 texels into the body.
- Update 1: fix a clip that `fall_asleep`, `sleep` and `wake_up` share in their common pose, not in one animation: the joins then stay exact.
- Update 1: lying on the side, draw the lower front leg back and put the upper one forward; the other way round the head lies on the lower leg.
- Update 1, layers: to merge three lying clips into one action with a helper of your own, shift the old loop's formulas into the action and fade its breath in and out (`between`) just outside the loop section, so both ends are at full size and a whole number of breaths apart.
- Update 1, layers: an attack that pitched the body can usually give that pitch to the head and still read; then it plays over the run. Check the form with the largest chest: the boar's old form needed the toss 0.6 texel further forward.
- Update 1, layers: a form that only grows upwards (a taller chest, longer tusks) keeps every pivot, so the animations fit it with no change; measure it anyway with `--model`.
- Update 2: for a smaller form, keep the leg height and the pivots the poses are keyed about (here the hind hips) and take the length off the other end: gaits and rooting then fit unchanged, and only the lying poses need the flank's half-width (`lying` lowers the body by 5 minus the chest's half-width).
- Update 2: a narrower chest needs narrower front legs: the boar's 3-wide legs, one texel in from an 8-wide chest, meet in the middle.
- Update 2: write the form's eyes and nose as their own small grids rather than scaling the main face: on a 6-wide skull the eyes go to the edge columns (`at=(0, 1)`), and a 3-high snout drops the nose disc's pale top row.

## Problems found

- Update 1: the approved `charge` held the tail level while its card said "tail up"; nothing compares a pose with the card's line. Now raised, as the contributor chose.
- Update 1: `joints` marks the head as having a gap of 2 texels to the front legs, which it only touches at rest; that is no open joint.
- Update 1, layers: `measure` reports a 68 degrees per second kink at the graze's seam, which is the shove's own ease (it happens at every shove), not a seam fault; nothing tells the two apart.
- Update 1, layers: no merged mob has a `sniff` yet (the Gestures table calls its numbers a first guess), so the wild boar's 6-degree lift with 2-degree nods is unjudged.
- Update 2: asleep, the sow's flank rests about 0.47 texel above the ground (the boar's about 0.1): her snout touches first at the same head turn, and the lift that keeps the head out of the ground raises the whole body. No check reports a lying body that floats.
- Update 2: `check` passes a form whose `attack` tosses tusks she does not have; nothing ties a clip's card line to the parts a form lacks.
- Update 2: Wikipedia (en "Wild boar", de "Wildschwein") gives males as 5 to 10 % larger and the canines as protruding in adult males, but no length for a sow's canines and nothing on her withers; the brief's "heavy forequarter" rests on general knowledge, and the sow's width (0.8 of the boar's) is more than the sources give.
