# Feedback: wild_boar

- Agent: Claude Code, Claude Opus 5.5 (update 1; the first version was shipped without a feedback note)
- Sessions: update 1: 3 (one built the animations, one fixed the lying poses and shipped, one moved the clips to layers and made the forms and coats without the review page, on the owner's brief)
- Rounds: update 1: one question answered on the page (the charge's tail), no further notes, shipped after the second session's handover; the third session ran unattended, with no rounds on the page

## What worked well

- Update 1: `joints <id> --animation <name>` named the clips in the lying poses (the skull in a front leg by 1.5 texels, the head in the chest by 1.4) with the time and the point, so each was one changed pose.
- Update 1: `measure --frames 140` shows the feet between the keyframes; standing feet stay within 0.1 texel of the ground.
- Update 1: one `--question` with two options settled whether to touch an approved motion, and the answer came while other work was running.
- Update 1, layers: `check`'s warnings listed every step of the move (old names, loop modes, the play file, `idle`, each old variant's new place) and went quiet one by one.
- Update 1, layers: `measure --animation` prints the loop seam's jump; with the fit tightened to 0.1 degree and 0.01 texel all three seams stayed under 0.07 degree.
- Update 1, layers: the texture painter refused the first old form, a tusk tip in front of the eye ("skull north (1, 1) is hidden inside another cube"), which saved a look at a picture.

## What did not work

- Update 1: `build` takes about 100 seconds and `check` longer, since the planted feet of ten animations are solved every time, and `measure --pose` builds the whole mob too ([heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)). It set the pace of every small pose change.
- Update 1: a changed animation makes both old variants stale, so `check` fails until `build --variant` ran for each.
- Update 1, layers: the sleep's hurry stretch cannot start close to the loop's pose when the waking lifts the head 24 degrees off the ground ([wild_boar-hurry-start-after-waking.md](wild_boar-hurry-start-after-waking.md)).
- Update 1, layers: a coat part that extends the ridge was held still by the charge's `own_scale` on the ridge ([wild_boar-coat-part-under-own-scale.md](wild_boar-coat-part-under-own-scale.md)).
- Update 1, layers: `joints` has no `--model`, so checking the form meant a scratch copy of the checkout with the form's file as the main model.

## Tips and tricks

- Update 1: a one-box leg has no knee. When the animal lies down, let the body rest on the folded legs (body 1 texel higher, legs 1 texel lower) so less of them disappears in the belly. While it rolls onto its side the lower legs still go up to 3 texels into the body.
- Update 1: fix a clip that `fall_asleep`, `sleep` and `wake_up` share in their common pose, not in one animation: the joins then stay exact.
- Update 1: lying on the side, draw the lower front leg back and put the upper one forward; the other way round the head lies on the lower leg.
- Update 1, layers: to merge three lying clips into one action with a helper of your own, shift the old loop's formulas into the action and fade its breath in and out (`between`) just outside the loop section, so both ends are at full size and a whole number of breaths apart.
- Update 1, layers: an attack that pitched the body can usually give that pitch to the head and still read; then it plays over the run. Check the form with the largest chest: the boar's old form needed the toss 0.6 texel further forward.
- Update 1, layers: a form that only grows upwards (a taller chest, longer tusks) keeps every pivot, so the animations fit it with no change; measure it anyway with `--model`.

## Problems found

- Update 1: the approved `charge` held the tail level while its card said "tail up"; nothing compares a pose with the card's line. Now raised, as the contributor chose.
- Update 1: `joints` marks the head as having a gap of 2 texels to the front legs, which it only touches at rest; that is no open joint.
- Update 1, layers: `measure` reports a 68 degrees per second kink at the graze's seam, which is the shove's own ease (it happens at every shove), not a seam fault; nothing tells the two apart.
- Update 1, layers: no merged mob has a `sniff` yet (the Gestures table calls its numbers a first guess), so the wild boar's 6-degree lift with 2-degree nods is unjudged.
