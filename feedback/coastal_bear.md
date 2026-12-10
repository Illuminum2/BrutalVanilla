# Feedback: coastal_bear

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the first was interrupted while waiting on the concept questions; a fork of it finished the mob); a third, without the review page, moved the animations to the layered system on the owner's request
- Rounds: concept 1, model 0, texture 1, animated 0, variants 0

## What worked well

- `--questions-file` in the concept: four questions (fishing, forms, coats, main colour) were settled in one answer, before any box existed.
- Starting from the forest bear's and mountain bear's `build.py`: the poses, `Timeline(planted=...)`, the gallop table and the sleep set carried over with only the pivots and leg lengths changed.
- `gait.walk`'s result lines gave the `[walk]` and `[run]` tables directly; slide 0.02 and sink 0.01 texel on the first try with swing 13.
- `measure --pose <name>` per pose found every foreleg below the ground in the front-down poses (watch, pin, eat, stretch) before the contributor saw them.
- Running `joints --animation` for all eleven animations in parallel in the background took about as long as the longest one alone.
- Keeping to the owner's blocky rule (PR #72) from the first box: 12 boxes, detail painted; the model was approved without a note.
- Moving to layers (third session): the brief's start from the bear (`mobs/bear/build.py`, its card's `[play]` and its clip notes) gave the claims, the hit mark, the rear's loop section and the sleep's structure ready to copy; `check` named every old name and loop mode, and `play.json` came out of `build` with nothing typed twice.

## What did not work

- The owner's new rule was in an open pull request (#72), not on `main`; the contributor had to point to it. A rule that already applies would help on `main` (or a line in AGENTS.md that open `tools/*` pull requests may change the rules).
- `joints` flags a leg pushed further into its own body box (CHECK, up to 3.4 texels) the same way as a visible clip, although it is hidden inside the box; each CHECK had to be judged by its coordinates.
- With a head wider (10) than the gap between the forelegs (6), every head-down pose clips the skull's sides up to 2 texels into the legs for a moment; moving the head 3 texels forward only halved it.
- Moving to layers (third session): no way to check a loop section's kink for many candidate ends at once; I edited the card, ran `play` and `measure` per candidate in a shell loop. The kink varied from 1.7 to 15.9 degrees per second on the same chewing nods depending only on where the ends fell.
- The ear flick's sign: the guide's example, the bear's gesture and the old idle all flick the ear forward on a bear's ear ([coastal_bear-ear-flick-sign.md](coastal_bear-ear-flick-sign.md)).

## Tips and tricks

- A bear's one-box forelegs in a front-down pose: rotating the leg forward lowers its back-bottom corner (12 cos a + 4 sin a for a 12x8 leg), so instead keep the leg about upright in the world and slide it up into the chest with `pos(0, lift, 0)`: lift = 19 sin(dip) for the forelegs 19 texels in front of the hind hips (2 texels at 6 degrees).
- A fishing plunge reads with four poses: watch (front low, head -22, ears forward), gather (weight back, +4), leap (+18, forelegs 40-46 forward and splayed 8 degrees out past the head), pin (-7, paws ahead, head -40 and 3 texels forward).
- A dark coat with the same painter: squeeze the rule's value (`v * 0.45`) instead of subtracting, so the legs do not clamp flat at the ramp's dark end.
- After adding coats, `git diff --stat` on the main `.bbmodel` plus `preview` reporting "unchanged" confirms the main texture was not touched.
- Layers: build a merged sleep from the three old clips by offsetting the old wake-up by a constant (`ASLEEP`) so its poses and times read as before; move any look round that overlaps getting up out before it, so the hurry stretch is the getting up alone.
- Under `Timeline(ground=True)`, a breath as a rise of the body makes the folded legs follow it where they would sink; phase the breath so the loop section's ends lie at its top (`wave(0.15, 3, 0.25)` for ends at whole seconds of 3) and the seam kink drops from 0.28 to 0.11 texel per second.
- A wait with a head scan as a loop section: the scan's period must fit inside the fades of `between` (0.15 s each), plus the longest lag; lengthen the hold rather than change the scan.
- Check a gesture's sign by tracking one corner of the part with `geometry.posed_quads` at `rot(+a)` and `rot(-a)`; the top-most points' mean is misleading, since which points are top-most changes with the turn.

## Problems found

- `measure --pose` does not apply a Timeline's `planted` legs, so the hind feet of planted poses show 0.35 texel below the ground in stills although the animation keeps them on it; easy to chase for nothing.
- The first session's `notes --wait` loop was cut off with the session; the forked session found the review page still running and the questions still open, which worked, but `status` does not say whether open questions are waiting.
- `docs/mobs/animating.md` (*Gestures*) and `mobs/bear/build.py` (`gestures`) key the ear flick as `x=twitch(0.05, -18)`; on an ear standing on its back lower edge that tips it forward ([coastal_bear-ear-flick-sign.md](coastal_bear-ear-flick-sign.md)).
- The coastal bear's own pose comments do not all match their numbers: `WATCH` says "ears forward" with `rot(8)`, which tips them back. Left as approved.
