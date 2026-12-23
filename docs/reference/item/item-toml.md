# The item card (`item.toml`)

Every field and table of an item's card, families included, and what `check`
refuses.
Code: `CARD_FIELDS`, `OPTIONAL_FIELDS`, `check_card` and `check_axes` in
`tools/brutalvanilla/items.py`.

```toml
id = "knife"
name = "Knife"
what = "A short blade for cutting meat and hide"   # plain words: what it is and what it is for
neighbours = ["iron_sword", "shears"]   # vanilla items it must look right next to
palettes = ["stick_wood", "flint", "bone"]   # every ramp the sprites use
parts = ["icon", "held"]     # what the item has, of: placed | icon | held
held = "handheld"            # with the part held: handheld | handheld_rod | generated
stage = "icon"               # the stage being worked on: concept, or one of the parts
authors = ["..."]
tools = "icon.py with a coding agent"   # how it was made

[approved]                   # optional: the owner's approval, one date per part
icon = 2026-12-11

[roles]                      # the materials the sprite is drawn in: role = its ramp
handle = "stick_wood"
blade = "flint"

[members]                    # optional: a family; each member is an item id with the ramps it swaps
flint_knife = {}
bone_knife = { blade = "bone" }
```

## The fields

| Field | Value |
|---|---|
| `id` | The folder's name; not a mob's id |
| `name`, `what`, `tools` | Text |
| `neighbours`, `palettes`, `authors` | Lists; every ramp a role uses is in `palettes` |
| `parts` | `icon`, `held`; `placed` is **not built** |
| `stage` | `concept` or one of `parts` |
| `held` | Only with the part `held`: `handheld`, `handheld_rod`, `generated` ([held poses](held-pose.md)) |
| `ids`, `mob_axis` | Only with `[axes]`; `ids` is then required |
| `[approved]`, `[roles]` | Dates per part; role to ramp |
| `[members]` | Member id to the roles it swaps, or |
| `[axes.<axis>]`, `[combinations]` | [Families along axes](#families-along-axes) |

What else `check` refuses is in
[the layout guide](../../items/layout.md#rules-the-checker-enforces).

## Families along axes

When the members differ in more than one way (a cut of meat per animal,
each raw and cooked), the card names the ways, its **axes**, instead of
listing the members. The members are the combinations of one value of
each axis. A card has `[members]` or `[axes]`, not both.

```toml
ids = "{state}_{source}_steak"   # a member's id: each {axis} is its value's word
mob_axis = "source"              # optional: this axis's values are mob ids

[roles]
flesh = "meat_beef_raw"          # the ramps the drawing counts its steps in
fat = "meat_fat_cream"

[axes.source]                    # the first axis: the animal
cattle = { flesh = "meat_beef_raw", cooked = "meat_beef_cooked" }
red_deer = { flesh = "meat_venison_raw", fat = "meat_fat_white", cooked = "meat_venison_cooked", word = "venison" }

[axes.state]
raw = { word = "" }              # an empty word drops out of the id
cooked = { flesh = "@cooked" }   # the ramp `cooked` of the member's source

[combinations]                   # optional: by one value of each axis, in axis order
cattle.raw = "beef"              # a combination's own item id (a vanilla id)
cattle.cooked = "cooked_beef"
```

This card makes `beef`, `cooked_beef`, `venison_steak` and
`cooked_venison_steak`.

- **A value** is a table. A key that is a role of `[roles]` swaps that
  role's ramp. `word` is the value's word in member ids (its name
  without it; `""` leaves it out). Any other key names a ramp that a
  value of another axis takes with `"@<key>"`: so an animal gives its
  raw and its cooked ramp once, and `cooked` takes "this animal's
  cooked ramp" for every animal.
- **The ramps of a member** are `[roles]`, then the swaps of its values
  in axis order; where two axes swap one role, the later axis wins.
- **The id** follows `ids`: each `{<axis>}` is the value's word, and
  doubled or outer underscores close up. `[combinations]` gives a
  combination its own id (`cattle.raw = "beef"`), or leaves it out
  with `false` (an animal without this cut).
- **The members' order** is the axes' order, the first axis outermost:
  `beef`, `cooked_beef`, `venison_steak`, `cooked_venison_steak`.
- **A value means the same in every folder.** `source = "bison"` in
  `meat_steak` and in `pelt` is the same bison: the tools find every
  member with a value across `items/*/` (`items.members_with(root,
  "source", "bison")`). Name an axis and its values alike in every
  folder that shares them.
- **`mob_axis`** links an axis's values to mobs: each value must be a
  mob's id, a mob in `mobs/` or an idea in `backlog/`.
- **An overlay** of `icon.py`, named after a value, is drawn on top for
  every member with that value ([overlays](icon-py.md#overlays)).
- The ramps an axis names live once in `style/palettes/` and are listed
  in `palettes` like every other ramp.
