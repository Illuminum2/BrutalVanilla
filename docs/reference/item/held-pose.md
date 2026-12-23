# Held poses

What `held` in an item's card does: which of the game's three hand poses the
item takes, in the game and on the review page.
Code: `tools/brutalvanilla/held.py`; the field in
`tools/brutalvanilla/items.py` (`HELD`, `game_json`, `write_held`).

| `held` | Parent model in the game | For |
|---|---|---|
| `generated` | `minecraft:item/generated` | Food and materials, held flat |
| `handheld` | `minecraft:item/handheld` | Tools and weapons, held at the handle |
| `handheld_rod` | `minecraft:item/handheld_rod` | Rods, turned the other way |

`parts` contains `held` exactly when the card has `held`. An item without it
gets the parent `generated`.

The poses are the game's own third-person right-hand transforms
(`DISPLAY`): rotation in degrees, translation in sixteenths of a block, scale.

| `held` | Rotation | Translation | Scale |
|---|---|---|---|
| `generated` | 0, 0, 0 | 0, 3, 1 | 0.55 |
| `handheld` | 0, -90, 55 | 0, 4, 0.5 | 0.85 |
| `handheld_rod` | 0, 90, 55 | 0, 4, 2.5 | 0.85 |

`review <id>` writes each member's held view, `held/<member>.bbmodel`: the sprite
one texel thick in a grey arm, for the page's **Held** tab only, not committed. The game
draws the item from its [generated files](../../items/layout.md#an-item-folder).
There is nothing to draw for this part: a wrong look is a wrong `held`, or a
sprite whose handle is not at the bottom left.
