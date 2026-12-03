# Feedback: goblin

- Agent: Claude Code, Claude Opus 5.5
- Sessions: update 1: 2 (the first version was shipped without a feedback note)
- Rounds: update 1: no notes; one question answered (the taunt's name), shipped after the second session's handover

## What worked well

- Update 1: `joints <id> --animation <name>` gave every arm that sank into the head or chest with its time and point, so each was fixed in one pose.
- Update 1: asking for the taunt's name with a `--question` (`warn` exists and means the same) cost the contributor one click and kept `style/animations.toml` unchanged.

## What did not work

- Update 1: building and checking is slow, over a minute with ten animations ([goblin-curve-fit-is-slow.md](goblin-curve-fit-is-slow.md)).
- Update 1: nothing in the tools says what a sitting or lying mob rests on. The first version sat propped up on its hands with its backside 1.3 texels in the air, and the lowest point of the whole mob was still exactly 0. `measure` prints foot heights only; the lowest point of every part would have shown it.
- Update 1: `joints` marks the club as a gap with `CHECK` (up to 10 texels) in every animation in which it is laid down on purpose.

## Tips and tricks

- Update 1: check sitting and lying poses part by part: the part that should carry the weight must be at 0, not just any part.
- Update 1: to lie down without a slide, hold the edge the body rests on still from one sample to the next and take the place where it ends as the sleep pose's place (`grounded()` in `mobs/goblin/build.py`). A lying position blended in directly slides by several texels.
- Update 1: a goblin that rolls over must draw in the arm and knees on that side first, or it is lifted over them. A pose halfway over does that.
- Update 1: an arm box that turns about its inner edge swings into the head when raised. Moving it out and down by 2 to 3 texels in that pose keeps it clear, and it still touches the torso.
- Update 1: to tune one animation, build a throwaway copy of the model with the other animations replaced by empty functions; it takes seconds.

## Problems found

- Update 1: the card still has the old `[variants]` table; that is #61, not part of this update.
- Update 1: `check` warns that the face (skull north) has 8 colours, one over the limit. The texture is the approved one and was not touched.
