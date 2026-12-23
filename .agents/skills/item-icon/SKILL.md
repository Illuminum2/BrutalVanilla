---
name: item-icon
description: The icon stage of an item in this repository - choose or make the colour ramps, give each material a role, draw the 16x16 sprite in items/<id>/icon.py as text, build every member of the family from the one drawing and refine it with the contributor's notes on texels. Use when an item's card says stage = "icon", or when changing an item's sprite. Not for a mob's texture.
---

# Item icon

The icon is the item: a 16×16 sprite, drawn once and built for every
member of the family. Its result is `items/<id>/icon.py`, the card's
`palettes`, `[roles]` and each member's ramps, and the built files in
`game/` and `preview/`. The process around it is in
[the workflow](../../../docs/items/workflow.md).

## Read first

- `items/<id>/concept.md` and the card.
- [The `icon.py` reference](../../../docs/reference/item/icon-py.md): the
  `Sprite` calls, legend and overlays, with an example.
- For a cut of meat: [meat](../../../docs/items/meat.md) and
  [its ramps](../../../docs/items/meat-ramps.md).
- The [style guide](../../../style/style-guide.md), section Textures,
  and [the palettes](../../../style/palettes/README.md).

## 1. Ramps and roles

A role is a material of the item: `handle`, `blade`, `binding`. Two to
four roles is usual.

- Give each role a ramp from `style/palettes/`. Use an existing ramp
  where one fits the material.
- A new ramp is built the vanilla way (the style guide's palette rule:
  about 4 to 8 shades, darker shades shifting cool, lighter ones warm)
  and needs the contributor's agreement first: ask on the page with the
  ramp's colours. Add it to `style/palettes/` and its table.
- For a family, give each member its swaps in `[members]`: `bone_knife =
  { blade = "bone" }`. With `[axes]`, each value gives its swaps
  instead, and a ramp that depends on two axes (this animal's cooked
  flesh) is named once in the one value and taken with `"@<name>"` in
  the other: `bison = { flesh = "meat_bison_raw", cooked =
  "meat_bison_cooked" }`, `cooked = { flesh = "@cooked" }`
  ([families along axes](../../../docs/reference/item/item-toml.md#families-along-axes)).
  Ramps of one role should have the same number of
  shades; where they do not, a step lands at the same place between
  darkest and lightest
  ([icons](../../../docs/items/icons.md)), so check the built member.
- List every ramp in `palettes`.

## 2. Draw

Write `icon.py`: the drawing as 16 lines of 16 characters and a legend
from character to `(role, step)`.

- Lay the item out as its vanilla neighbours lie: a tool or weapon from
  the lower left (the grip) to the upper right (the working end).
- Light comes from the top left: the lighter steps on the upper and left
  edges of a shape, the darker on the lower and right.
- Use three to five steps of a role's ramp. `check` warns above 12
  colours in a sprite.
- The style guide's "no outlines" was written for a mob's skin and it
  has no rule for a sprite's rim yet. Before the first hand-over, ask
  the contributor on the page (one `--question`) whether the sprite gets
  a darker rim like its vanilla neighbours, and draw what they answer.
- What only the members with one axis value have (grill lines on the
  cooked, a zebra's stripes) is an overlay named after that value, not
  a folder of its own ([overlays](../../../docs/reference/item/icon-py.md#overlays)).
- Never copy or trace a vanilla sprite; draw the item's own shape.

## 3. Build and check

```sh
python tools/assets.py build <id>     # the sprites, the game files, preview/icons.png
python tools/assets.py check <id>
```

Look at `preview/icons.png` once: every member in the family's grid
(first axis down, last across, so raw stands next to cooked), each with
its id, axis values and ramps as swatches, and the vanilla neighbours
below as named placeholders. Check each member, not only the first: a
swap can lose the contrast the first one had. A `check` warning that two
sprites are close means a reviewer cannot tell them apart in a slot:
move one's ramps apart, or ask the contributor whether it is wanted. The
reviewer sees the same grid on the Icon tab, and may open a set across
folders there (`source: bison`) to compare an animal's cuts.

## 4. Hand over and refine

Hand the stage over on the page (`notes <id> --ask "..."`) and wait
(`notes <id> --wait`). The contributor writes notes on texels of a
member; `notes` names them as `(x, y)`, x from the left and y from the
top, the same as a row and a column of the drawing: row `y`, character
`x`.

For each note: change the drawing (or that member's ramp), build, and
answer with what changed as texels and steps (`notes <id> --resolve <n>
--reply "(13, 3): blade step 3 to 2"`). A change to the drawing changes
every member; say so when the note was on one member only. Then wait
again
([your turn ends only in `notes --wait`](../../../items/AGENTS.md#your-turn-ends-only-in-notes---wait)).

On the approval, commit and push. If the item has the part `held`, set
`stage = "held"` and go on with the `item-held` skill. If the icon is
its last stage, the approval is Ship: go on with
[ship](../../../docs/items/workflow.md#ship).

## Done when

- every member builds from `icon.py` and `check <id>` is clean;
- every ramp is in `palettes`, every role in `[roles]`;
- the contributor approved the icon.
