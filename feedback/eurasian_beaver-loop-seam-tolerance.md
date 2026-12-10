# A timeline's default tolerance is wider than the loop seam check

- Area: tooling
- Mob: eurasian_beaver, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

With `Timeline(anim)` at its default tolerance (0.5 degree), `check beaver` refused all three new loop
sections: "the loop section 2.4 to 3.6 s of 'eat_held' does not close: 'front_leg_right' rotation by 0.239
degrees", the same for `fell` (0.36, a planted hind leg) and `sleep` (0.589, the head). The poses and formulas
were the same at both ends; the keys were fitted only to 0.5 degree, and the seam limit is 0.2.
`Timeline(..., tolerance={"rotation": 0.1})` closed all three (jumps 0.012, 0.096 and 0.009 degrees). The
marmot met the same (`feedback/alpine_marmot-loop-seam-and-tolerance.md` on its branch).

## What would help

`Timeline.write()` could fit the loop section's two ends to the seam limit when the card has a loop for the
clip, or `docs/mobs/animating.md#actions-and-loop-sections` could say to pass the tolerance.
