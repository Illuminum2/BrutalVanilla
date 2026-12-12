# A family member cannot have a drawing of its own

- Area: tooling
- Mob: fang (item), stage concept
- Agent: Claude Code (Claude Opus 5.5)
- Cost: several rounds or a workaround

## What happened

The fang idea (`backlog/items/fang.md`, #216) lists `shark_tooth` ("a flat serrated triangle, so a
drawing of its own") and `sabre_tooth` ("a long flat sabre, so a drawing of its own") as members of
the family. `icon.py` returns one `Sprite` per folder; members differ only in ramps, and an overlay
(`docs/items/icons.md#overlays`) can add texels but never erase them. So a member whose outline is
narrower or different somewhere cannot be drawn. The only ways are to grow the shared drawing with an
overlay, to give both the plain fang's shape, or to move them to folders of their own, which the idea
did not plan. I asked the contributor on the page which way to go.

## What would help

Either let an overlay erase (a character in the legend meaning "empty"), or let `build()` return a
`{value: Sprite}` map, so that a value can replace the drawing for its members. Or, if a different
outline is always meant to be its own item, say so in the item idea form, so that ideas do not list
such members.
