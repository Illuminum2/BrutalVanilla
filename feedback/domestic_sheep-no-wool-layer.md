# No guide or rule for a shearable wool layer

- Area: concept, model, texture (guides); backlog idea
- Mob: domestic_sheep, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround (guessed)

## What happened

The idea says the sheep "must still be shorn and dyed as in vanilla: the
wool is a layer of its own over a shorn body, and the dye colours are the
game's tint on that layer". No guide says how to make such a layer:
`docs/mobs/building.md`, `layout.md`, `texturing.md` and the style guide
have nothing on an overlay group, its naming (`wool_*`?), whether it is a
second texture or a region of the one texture, how far it stands off the
body (vanilla inflates it), or what colour it must be painted so the
game's tint gives the dye colours (near-white and neutral grey ramps,
since a tint multiplies). `check` has no rule for it either, and the
review page cannot show the shorn body or a dyed wool. The coat `dark`
in the idea also collides with dyeing: in vanilla a naturally black or
brown sheep is the same tinted wool layer.

## What would help

A short section in `building.md` (and `texturing.md`) on an overlay
layer the game hides or tints: the group name the game looks for, a
second texture `<id>_wool` or not, the inflation, and the rule that it is
painted in neutral light greys. A review-page toggle for "shorn" and a
tint picker would let the contributor see both states.
