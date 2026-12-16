# Feedback: goblin

- Agent: Claude Code, Claude Opus 5.5
- Sessions: update 2: 1; update 1: 3 (the first version was shipped without a feedback note); the third moved the animations to the layers and the black skin to a coat, working alone from the owner's brief
- Rounds: update 2: no notes; update 1: no notes; one question answered (the taunt's name), shipped after the second session's handover; the layers pass had no review page and no notes

## What worked well

- Update 2: one change to the run's swing, duty and length (48, 0.3, 0.34 s) reached 5.87 blocks/s at the first build; the #269 selector check, `measure --animation run`, `gait.contacts` and a `joints.report` diff against HEAD answered it in numbers, and the contributor shipped without notes.

- Update 1: `joints <id> --animation <name>` gave every arm that sank into the head or chest with its time and point, so each was fixed in one pose.
- Update 1: asking for the taunt's name with a `--question` (`warn` exists and means the same) cost the contributor one click and kept `style/animations.toml` unchanged.
- Update 1: `check`'s warnings were a complete checklist for the layers pass (old names, loop mode, play file, `idle`, `[variants]`, the face's colours); none was missed.
- Update 1: `measure --animation` printing each loop section's seam made the loop ends a matter of numbers; `preview --camera ... --over eat_held --standing` showed a gesture over a held action without the page.
- Update 1: building is fast now (about 2 s for the goblin, was over a minute), so trying a pose change and rerunning `joints` took a minute or two each.

## What did not work

- Update 2: `measure --model` accepts only the card's own models, so the old run's feet had to be measured with `gait.contacts` on a copy of HEAD's bbmodel.

- Update 1: building and checking is slow, over a minute with ten animations ([goblin-curve-fit-is-slow.md](goblin-curve-fit-is-slow.md)).
- Update 1: nothing in the tools says what a sitting or lying mob rests on. The first version sat propped up on its hands with its backside 1.3 texels in the air, and the lowest point of the whole mob was still exactly 0. `measure` prints foot heights only; the lowest point of every part would have shown it.
- Update 1: `joints` marks the club as a gap with `CHECK` (up to 10 texels) in every animation in which it is laid down on purpose.
- Update 1: the goblin's legs hang from the root, so its gaits claimed only the legs and the eating with the club on the ground could have played over walking; the guide says to add no gait claims ([goblin-biped-body-not-claimed-by-gaits.md](goblin-biped-body-not-claimed-by-gaits.md)).
- Update 1: the old wake-up stretched between sitting up and standing, so no single hurry span was the getting up alone; I reordered it ([goblin-hurry-needs-getting-up-in-one-piece.md](goblin-hurry-needs-getting-up-in-one-piece.md)).
- Update 1: a loop section's ends on a peak of a motion read as a large seam kink though the loop is continuous ([goblin-seam-kink-at-a-peak.md](goblin-seam-kink-at-a-peak.md)).

## Tips and tricks

- Update 2: the run's body sway had its wave periods written as numbers (0.3, 0.6 s); tie them to the clip length so a new length keeps one sway per stride.

- Update 1: check sitting and lying poses part by part: the part that should carry the weight must be at 0, not just any part.
- Update 1: to lie down without a slide, hold the edge the body rests on still from one sample to the next and take the place where it ends as the sleep pose's place (`grounded()` in `mobs/goblin/build.py`). A lying position blended in directly slides by several texels.
- Update 1: a goblin that rolls over must draw in the arm and knees on that side first, or it is lifted over them. A pose halfway over does that.
- Update 1: an arm box that turns about its inner edge swings into the head when raised. Moving it out and down by 2 to 3 texels in that pose keeps it clear, and it still touches the torso.
- Update 1: to tune one animation, build a throwaway copy of the model with the other animations replaced by empty functions; it takes seconds.
- Update 1: to close a loop section's seam exactly, make its two ends key times on the sampling grid (`hold()` stops at those times on a timeline; a forced key for a hand-fitted channel): the jump is then 0 at any fit tolerance.
- Update 1: a gap at the shoulder halfway through a big arm move closes with an in-between pose: the halfway blend (`a.blend(b, 0.5)`) with the arm held a little in, reached with ease `in` and left with ease `out`.
- Update 1: to join an old three-clip sleep, keep its poses and times and only move the parts of the way out around the getting up; the joins are then the old clips' own end poses.

## Problems found

- Update 2: `behaviour_check` warns that warn and eat_held have no mark sound; both were there before and are not part of this update.

- Update 1: the card still has the old `[variants]` table; that is #61, not part of this update.
- Update 1: `check` warns that the face (skull north) has 8 colours, one over the limit. The texture is the approved one and was not touched. (Fixed in the layers pass: two texels from shade 5 to 4.)
- Update 1: the vocabulary's biped row of Ambients asks for the body's depth in the breath, which pushes a belly through a flush plane in front of it under `own_scale`; the breath had to be written out by hand.
