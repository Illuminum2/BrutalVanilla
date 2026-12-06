# A held loop section fails the seam check at the default fit

- Area: tooling
- Mob: bear, stage animated (update 1)
- Agent: Claude Code (Claude Opus)
- Cost: minor

## What happened

`rear`'s loop section lies in a plain `hold` (the pose still, a sniff burst faded in and out
inside it), yet `check bear` refused it: "the loop section 1.25 to 2.45 s of 'rear' does not
close: 'head' rotation by 0.253 degrees between its two ends". The same for `eat_ground`
(0.316) and `rub` (0.299). The timeline fits keys within 0.5 degree by default, the seam
check allows 0.2, so two ends of the same intended pose can be fitted 0.3 apart.
`Timeline(..., tolerance={"rotation": 0.1, "position": 0.01})` closes them (jumps now
0.07, 0.009 and 0.097 degrees). The bison's `wallow` does the same; the guide does not say so.

## What would help

A sentence in *Actions and loop sections* (animating.md): a timeline with a loop section
needs a fit tolerance under the seam limit. Or `Timeline` could take the loop section and fit
its two ends to the same values itself.
