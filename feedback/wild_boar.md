# Feedback: wild_boar

- Agent: Claude Code, Claude Opus 5.5 (update 1; the first version was shipped without a feedback note)
- Sessions: update 1: 2 (one built the animations, one fixed the lying poses and shipped)
- Rounds: update 1: one question answered on the page (the charge's tail), no further notes, shipped after the second session's handover

## What worked well

- Update 1: `joints <id> --animation <name>` named the clips in the lying poses (the skull in a front leg by 1.5 texels, the head in the chest by 1.4) with the time and the point, so each was one changed pose.
- Update 1: `measure --frames 140` shows the feet between the keyframes; standing feet stay within 0.1 texel of the ground.
- Update 1: one `--question` with two options settled whether to touch an approved motion, and the answer came while other work was running.

## What did not work

- Update 1: `build` takes about 100 seconds and `check` longer, since the planted feet of ten animations are solved every time, and `measure --pose` builds the whole mob too ([heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)). It set the pace of every small pose change.
- Update 1: a changed animation makes both old variants stale, so `check` fails until `build --variant` ran for each.

## Tips and tricks

- Update 1: a one-box leg has no knee. When the animal lies down, let the body rest on the folded legs (body 1 texel higher, legs 1 texel lower) so less of them disappears in the belly. While it rolls onto its side the lower legs still go up to 3 texels into the body.
- Update 1: fix a clip that `fall_asleep`, `sleep` and `wake_up` share in their common pose, not in one animation: the joins then stay exact.
- Update 1: lying on the side, draw the lower front leg back and put the upper one forward; the other way round the head lies on the lower leg.

## Problems found

- Update 1: the approved `charge` held the tail level while its card said "tail up"; nothing compares a pose with the card's line. Now raised, as the contributor chose.
- Update 1: `joints` marks the head as having a gap of 2 texels to the front legs, which it only touches at rest; that is no open joint.
