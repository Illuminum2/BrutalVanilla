# Feedback: coastal_bear

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the first was interrupted while waiting on the concept questions; a fork of it finished the mob)
- Rounds: concept 1, model 0, texture 1, animated 0, variants 0

## What worked well

- `--questions-file` in the concept: four questions (fishing, forms, coats, main colour) were settled in one answer, before any box existed.
- Starting from the forest bear's and mountain bear's `build.py`: the poses, `Timeline(planted=...)`, the gallop table and the sleep set carried over with only the pivots and leg lengths changed.
- `gait.walk`'s result lines gave the `[walk]` and `[run]` tables directly; slide 0.02 and sink 0.01 texel on the first try with swing 13.
- `measure --pose <name>` per pose found every foreleg below the ground in the front-down poses (watch, pin, eat, stretch) before the contributor saw them.
- Running `joints --animation` for all eleven animations in parallel in the background took about as long as the longest one alone.
- Keeping to the owner's blocky rule (PR #72) from the first box: 12 boxes, detail painted; the model was approved without a note.

## What did not work

- The owner's new rule was in an open pull request (#72), not on `main`; the contributor had to point to it. A rule that already applies would help on `main` (or a line in AGENTS.md that open `tools/*` pull requests may change the rules).
- `joints` flags a leg pushed further into its own body box (CHECK, up to 3.4 texels) the same way as a visible clip, although it is hidden inside the box; each CHECK had to be judged by its coordinates.
- With a head wider (10) than the gap between the forelegs (6), every head-down pose clips the skull's sides up to 2 texels into the legs for a moment; moving the head 3 texels forward only halved it.

## Tips and tricks

- A bear's one-box forelegs in a front-down pose: rotating the leg forward lowers its back-bottom corner (12 cos a + 4 sin a for a 12x8 leg), so instead keep the leg about upright in the world and slide it up into the chest with `pos(0, lift, 0)`: lift = 19 sin(dip) for the forelegs 19 texels in front of the hind hips (2 texels at 6 degrees).
- A fishing plunge reads with four poses: watch (front low, head -22, ears forward), gather (weight back, +4), leap (+18, forelegs 40-46 forward and splayed 8 degrees out past the head), pin (-7, paws ahead, head -40 and 3 texels forward).
- A dark coat with the same painter: squeeze the rule's value (`v * 0.45`) instead of subtracting, so the legs do not clamp flat at the ramp's dark end.
- After adding coats, `git diff --stat` on the main `.bbmodel` plus `preview` reporting "unchanged" confirms the main texture was not touched.

## Problems found

- `measure --pose` does not apply a Timeline's `planted` legs, so the hind feet of planted poses show 0.35 texel below the ground in stills although the animation keeps them on it; easy to chase for nothing.
- The first session's `notes --wait` loop was cut off with the session; the forked session found the review page still running and the questions still open, which worked, but `status` does not say whether open questions are waiting.
