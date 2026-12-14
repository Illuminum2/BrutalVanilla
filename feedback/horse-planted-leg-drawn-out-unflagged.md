# A planted leg was drawn out of the body, and nothing flagged it

- Area: tooling
- Mob: horse, animated (found in the variants step)
- Agent: Claude Code, Claude Opus 5.5
- Cost: one note, after the stage was approved

## What happened

`rear` used `Timeline(planted=("hind_leg_right", "hind_leg_left"))` for the rearing, and the
same timeline went on into a buck, where the body pitches -14 degrees about the front hips and
lifts the rump about 4.4 texels. `planted` holds for the whole clip, so the solver kept the hind
soles on the ground by giving the legs a position offset. That pulled the 4 texels of leg that
sit inside the rump out below it. `joints --animation rear` printed it only as
`exposed 86.88 at 2.7 s` with gap 0 and no CHECK, `check` passed, and the stage was approved. The
contributor caught it later on the page ("his legs and body are disconnected"). The fix was to
drop `planted`: the poses already turn the hind legs back against the body's rearing about the
hip pivot, so the hooves stay within 0.1 texel of the ground anyway.
(Same root as `eurasian_lynx-planted-and-an-arc.md`: `planted` cannot be released for part of a clip.)

## What would help

- `Timeline.write()` warning when a planted leg's solved position goes over about 1 texel from
  rest: past that the leg is being stretched out of its parent, not tilted under it.
- Or a CHECK in `joints` when a joint that overlaps at rest exposes more than its contact area
  (here 86.88 exposed against a contact of 20).
- `planted` for a stretch of time, as the lynx note asks.
