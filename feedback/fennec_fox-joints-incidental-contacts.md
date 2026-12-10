# `joints --animation` flags parts that only touch at rest by chance as gaps

- Area: tooling
- Mob: fennec_fox, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`joints fennec_fox --animation run` printed `CHECK` for `hind_leg_right - tail_tip: gap 1.07`,
`tail_tip - body/loin: gap 1` and `front_leg_left - body/loin: gap 0.63`. None is a joint: the hanging tail's
brush happens to touch the hind legs and the loin at rest, and the front leg's back face is flush with the start
of the loin (its joint is with the chest). Every gait, the pounce, the dig and the sleep showed the same lines,
so the real joints had to be picked out by hand. `joints --animation sleep` also took over 100 s on 12 cubes.

## What would help

Count as a joint only a pair whose parts are parent and child (or the pivot lies in the overlap), or mark the
others "contact at rest, not a joint" without `CHECK`. Unsure how the tool tells them apart today.
