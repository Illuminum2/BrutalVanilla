# A plane's up and down faces run opposite ways in `p.fx`

- Area: texturing guide
- Mob: griffon_vulture, stage texture
- Agent: Claude Code, Claude Opus 5.5
- Cost: one round (note 4)

## What happened

The wing's finger feathers are one plane (4 x 0 x 7) with the separate
fingers cleared by `sheet.clear(where=...)`, each finger's length counted
in `p.fx` from the hand. On the `up` face `fx` 0 is at the hand, on the
`down` face it is at the tip, so the underside cleared the texels next to
the hand: the shorter fingers floated a texel off the wing. `ascii` shows
both faces with column 0 on the left, so the text looked right; only a
render showed it, and the reviewer caught it.

## What would help

Say in texturing.md, under flat parts, which way `fx` and `fy` run on
each face of a plane, or give rules a coordinate along the plane that is
the same on both faces (as `p.x, p.y, p.z` are, but in the box's own
frame, for rotated parts).
