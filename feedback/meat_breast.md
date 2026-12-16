# Feedback: meat_breast

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0 (approved as handed over), icon 1 (the ramp and rim questions), then Ship

## What worked well

- `claim` did the branch, draft pull request, issue label and assignee in one go and printed the next step.
- The meat guide's table gave each animal's mid shade and kind, so the raw ramps could be built straight away; `cook` gave a usable starting point for the cooked ramps.
- `check`'s dE warning caught that cooked capercaillie and cooked ostrich were too close (dE 9.1) before the reviewer saw them.
- `--questions-file` let me ask the ramp approval and the rim question in one pop-up.
- The `@cooked` axis reference kept the card short: each animal names its cooked ramp once.

## What did not work

- `notes --resolve` printed a `mobs/` path for the item's change diff ([meat_breast-resolve-mobs-path.md](meat_breast-resolve-mobs-path.md)).
- `cook`'s proposals came out about 0.08 darker in lightness than the guide's cooked middle shades for both birds; I lightened them by hand. The guide says to adjust by hand, but a hint of the target (e.g. `--mid` from the table) would save a step.

## Tips and tricks

- Write the shading as a small script first (rim step where the right, lower or lower-right neighbour is empty, next step one texel further in, lit step on the upper and left edges), then paste the text into `icon.py` and hand-place the highlights. That gives a clean shadow-side rim in one pass.
- A role that only some members have (the capercaillie's skin) works as an overlay named after the source value; the ostrich simply never draws it, so no `false` swap is needed.
- With `meat_browning` as a role (`crust`) the cooked overlay can add browning texels in every animal's colour scheme without a new ramp.
- Two cooked ramps of similar birds need about 0.1 lightness between their middle shades to pass the dE 10 check.

## Problems found

- `tools/brutalvanilla/review.py:1037` hard-codes `mobs/` in the shown diff path (above).
