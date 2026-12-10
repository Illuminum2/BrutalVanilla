# `match_flush` paints a hidden filler in its neighbour's colours, which then show in motion

- Area: texture, animation (tooling)
- Mob: domestic_sheep, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround (notes 7 to 9)

## What happened

A hidden wool filler (`wool_scruff`) was added in the chest, as "clips and gaps" in
docs/mobs/animating.md says. Its top face lay in the plane of the bare neck's top face (both
y 16, both facing up, overlapping 4 x 2 texels), all of it buried at rest. `sheet.match_flush()`
gave the filler the neck's skin colours there, without a word. In the graze, the filler turns
away from the neck and that strip shows as a brown-beige patch on the white wool; the reviewer
found it by zooming in. Earlier rounds on the same spot: the filler's hidden faces were
darkened by the `p.joint < 1` occlusion rule, which reads as a dark cut once the neck moves.

## What would help

- `match_flush` could skip, or report, pairs where both faces are hidden at rest: they cannot
  flicker at rest, and in motion the copy is wrong.
- `joints --animation` could list the texels that come into view (its "exposed" figure) with
  their colours against the faces around them, so a skin-coloured strip on wool is found before
  the reviewer finds it.
- A line in texturing.md: paint texels hidden at rest (`p.hidden`) like the surface around them,
  without the joint occlusion, since a filler shows only those.
