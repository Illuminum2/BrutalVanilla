# Item layout and formats

What an item's folder holds, and the formats the tools rely on. Change a
format here first, then the tools. The repository's folders are in
[the repository layout](../layout.md). This guide holds for items and
blocks only.

**The pipeline is being built.** The tools so far build and check an
item's icon and how it is held (`build`, `check`), show it on the
review page (`review`, `notes`) and carry it from an idea to a pull
request (`next`, `claim`, `status`, `ship`: [the workflow](workflow.md)).
The placed stage does not exist yet, and the pipeline is not open: make
an item only when the owner asks for it.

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
  preview/icons.png   the members' sprites enlarged in the family's grid, each captioned, written by `build`
  preview/work/       sets across folders, written by `build <id> --set` (never committed)
  held/<item>.bbmodel the sprite in a hand, for the review page's Held tab; written by `review` (never committed)
  review/notes.json   the reviewer's notes and approvals from the review page (committed)
  review/, refs/      the rest of the review page's files and the reference images (never committed)
```

`<id>` is `snake_case`. A folder makes one item, `<id>`, or a family of
items that share one drawing (a knife in flint and in bone): then
`<item>` is each member, listed in the card's `[members]` or made from
its `[axes]` ([families along axes](../reference/item/item-toml.md#families-along-axes)). An item id
is made by one folder only, and no item folder has the id of a mob.

## The item card (`item.toml`)

`id`, `what`, `parts`, `held`, `stage`, `palettes` and the tables `[approved] [roles] [members]`: [The item card (`item.toml`)](../reference/item/item-toml.md).

### Families along axes

`ids`, `mob_axis`, `[axes.<axis>]`, `@` swaps and `[combinations]`: [The item card (`item.toml`)](../reference/item/item-toml.md#families-along-axes).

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
  `icon.py` counts them. Beside it:
  - **Captions.** Every slot says which member it shows: its id, its
    value on each axis, and its ramp per role as a row of swatches with
    the ramp's name, so the flesh colour stands next to the sprite. A
    plain family's member has its id and ramps.
  - **The grid.** The slots lie in a table by two axes, one down and one
    across, picked under **Down** and **Across** (by default the first
    axis down and the last across: animal down, raw and cooked across).
    A combination the card leaves out is an empty cell; with a third
    axis, a cell holds that axis's members side by side. A family with
    one axis lies in one row, a plain family is one cell.
  - **Vanilla.** A last row holds the card's `neighbours` as named
    placeholders, each with the swatches of the ramp of the same name in
    `style/palettes/` (the vanilla meats' anchors: `beef`,
    `cooked_beef` ...), "no ramp" where there is none. Vanilla's own
    sprites are not shown: the repository never holds them.
  - **A set across folders.** **Set** (or `review <id> --set
    <axis>=<value>`, which opens the page there; without `<id>`, the
    page of the first folder that has the value) shows every member with
    one axis value from every item folder, folder by folder, each folder
    as its grid of those members with the same captions: all the
    bison's cuts and its pelt. The page is still this item's: only its
    own members take a click and notes, and a note goes to this item's
    `review/notes.json`; another folder's member is shown only, and a
    note on it is written on that item's own page (`review <its id>`).
    The page shows the other folders' sprites as they are built.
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
  folder's, and every ramp in `[roles]`, `[members]` and `[axes]` is in
  `palettes`;
- with `[axes]`: no `[members]`; `ids` given, naming only axes; axis
  and value names `snake_case`, and no value name on two axes; each
  key of a value a role, `word`, or a ramp another axis takes with
  `@`; every `@` finds exactly one ramp among the member's other
  values (a miss names the member's axis values); `[combinations]`
  keyed by real values; every member's id `snake_case` and made by one
  combination only; each value of `mob_axis` a mob or a backlog idea.
  `ids`, `mob_axis` and `[combinations]` are refused without `[axes]`;
- `held` is given exactly when `parts` has `held`, and `stage` is a
  stage this item has;
- `concept.md` is there and not empty, once the card has left the
  concept stage;
- from the icon stage on, every member (every combination of the axes
  that is not left out) has its three game files; a sprite is 16×16, every texel fully there or fully empty, and every
  colour is from one of the card's ramps;
- with an `icon.py`, the sprites are exactly what it builds, and the
  game files and `preview/icons.png` are current (`build <id>` writes
  them all);
- `game/` holds nothing that belongs to no member.

It warns when a sprite has more than 12 colours, and when two sprites
are **close**: two members of the family, or a member and a member of
another folder with the same value on an axis (a bison steak and a
bison pelt). The measure is the mean CIE76 colour difference (dE, in
CIELAB) per texel over the texels drawn in either sprite, each sprite
laid on the slot grey `#8b8b8b`, so a texel only one has counts as its
distance from the grey; under 10 warns (`items.CLOSE`). For scale: dE
2.3 is about the smallest difference seen side by side, and vanilla
beef's middle shade is about dE 20 from the bison's. The number is a
target to tune. `check --all` names a pair once, and also checks
the [drops table](drops.md#the-checks) against the mobs and the
families.

## Contact sheets

`build <id>` writes `preview/icons.png`: the members' sprites eight
times enlarged in the grid of the review page's Icon tab (default axes),
each with its caption in the pixel font (id, a line per axis, a line per
role with the ramp's swatches), the vanilla neighbours as placeholders
in a last row. `check` keeps it current, so it changes with the card,
the sprites and the ramps.

`build <id> --set <axis>=<value>` also writes
`preview/work/set_<axis>_<value>.png`: the set across folders, folder by
folder, as the review page shows it, from the sprites as built. It is
not committed: it shows other folders' sprites and would go stale with
them.
