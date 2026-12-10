# Item layout and formats

What an item's folder holds, and the formats the tools rely on. Change a
format here first, then the tools. The repository's folders are in
[the repository layout](../layout.md). This guide holds for items and
blocks only.

**The pipeline is being built.** The tools so far build and check an
item's icon and how it is held (`build`, `check`), show it on the
review page (`review`, `notes`) and carry it from an idea to a pull
request (`next`, `claim`, `status`, `ship`: [the workflow](workflow.md)).
The stages have no skills yet and the placed stage does not exist, so
make an item only when the owner asks for it.

## An item folder

```
items/<id>/
  item.toml           the item card (below)
  idea.md             the backlog entry the item was claimed from
  concept.md          what the item is, what it does and how it should look; written in the concept stage
  icon.py             the script that draws the sprite ([icons](icons.md)); absent for a sprite painted by hand
  game/               the game's files, written by `build`, as they lie under assets/brutalvanilla/ in a pack
    items/<item>.json           the item's definition: which model it shows
    models/item/<item>.json     the model: the sprite, and how it is held
    textures/item/<item>.png    the sprite, 16×16
  preview/icons.png   the sprites of all members side by side, enlarged, written by `build`
  held/<item>.bbmodel the sprite in a hand, for the review page's Held tab; written by `review` (never committed)
  review/notes.json   the reviewer's notes and approvals from the review page (committed)
  review/, refs/      the rest of the review page's files and the reference images (never committed)
```

`<id>` is `snake_case`. A folder makes one item, `<id>`, or a family of
items that share one drawing (a knife in flint and in bone): then
`<item>` is each name in the card's `[members]`. An item id is made by
one folder only, and no item folder has the id of a mob.

## The item card (`item.toml`)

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

## Stages

An item goes through the concept and then its `parts`, in this order:

| Stage | What is made | Skipped when |
|---|---|---|
| `concept` | `concept.md`, the card's `what`, `parts`, `neighbours` | never |
| `placed` | the block as it stands in the world, with its states | the item cannot be placed. **Not open yet**: `check` refuses it in `parts` |
| `icon` | the 16×16 sprite of the inventory, for every member | the item is a plain block, whose icon is the block itself |
| `held` | how the item sits in the hand | the item is held like any flat item |

The placed stage comes before the icon because a block's icon and its
held form are normally the block's own model.

**Held.** So far an item is held as its sprite, one texel thick, in one
of the game's three poses: `handheld` (tools and weapons, gripped at the
lower left), `handheld_rod` (rods, held out in front) and `generated`
(everything else, held flat). Without the part `held` an item is
`generated`. A model of its own in the hand is not built yet.

## The review page

`python tools/assets.py review <id>` starts the page for an item as it
does for a mob, and `notes <id>` reads, answers and waits for the
reviewer's notes. Its tabs are the item's stages:

- **Concept:** the card's facts, the references and `concept.md`,
  whose headings take notes.
- **Icon:** the chosen member's sprite large, texel by texel, and every
  member in an inventory slot at the game's size and twice that. A click
  on a texel writes a note on it (Shift+click adds texels); `notes`
  names them as `(x, y)`, x from the left and y from the top, as
  `icon.py` counts them.
- **Held:** the sprite one texel thick in a right arm, to turn and zoom,
  with another member beside it if wanted. The pose is the game's own
  for the card's `held`, seen from outside (third person): the holding
  arm raised, the hand's offset, and the pose's turn, shift and scale.
  The arm is a grey box and not part of the item. A click writes a note
  on a point of the model; its cubes are named `t_<x>_<y>` after the
  texel they come from. First person, the ground, a frame and the left
  hand are not shown yet.

## Rules the checker enforces

`python tools/assets.py check <id>` (`--all` checks every mob and item):

- the card has every field above with the right type, its `id` is the
  folder's, and every ramp in `[roles]` and `[members]` is in
  `palettes`;
- `held` is given exactly when `parts` has `held`, and `stage` is a
  stage this item has;
- `concept.md` is there and not empty, once the card has left the
  concept stage;
- from the icon stage on, every member has its three game files; a
  sprite is 16×16, every texel fully there or fully empty, and every
  colour is from one of the card's ramps;
- with an `icon.py`, the sprites are exactly what it builds, and the
  game files and `preview/icons.png` are current (`build <id>` writes
  them all);
- `game/` holds nothing that belongs to no member.

It warns when a sprite has more than 12 colours.
