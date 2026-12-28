---
name: item-concept
description: The concept stage of an item in this repository - write concept.md from the idea, settle the card (what it is, its vanilla neighbours, its parts, how it is held, the members of its family) and gather reference images. Use right after claiming an item, in the same turn and without asking, or whenever an item's card says stage = "concept". Not for mobs.
---

# Item concept

The concept decides what the sprite must show before a texel is drawn.
Its result is a short `items/<id>/concept.md`, a settled card and
reference images in `items/<id>/refs/`. The process around it is in
[the workflow](../../../docs/items/workflow.md).

## Start at once

This stage starts by itself right after `claim`, in the same turn: start
the review page in the background (`python tools/assets.py review
<id>`), write its address and the item's basics
([telling the contributor](../../../items/AGENTS.md#telling-the-contributor)),
and go on below.

## Read first

- `items/<id>/idea.md` and `items/<id>/item.toml`.
- [The item card](../../../docs/reference/item/item-toml.md): every field.
- [The layout](../../../docs/items/layout.md): the files and the stages.
- The [style guide](../../../style/style-guide.md), section Textures.

## concept.md

About 150 words, in these sections:

1. `## What it is`: what the item is and does in the game, in two or
   three sentences. Only what the idea leaves open or says unclearly.
2. `## Look`: what the sprite must show to be told apart at 16×16: its
   outline, which way it points (a tool's grip at the lower left, its
   working end at the upper right, as the game's tools lie), its
   materials, and the one or two features that make it this item and
   not a vanilla neighbour.
3. `## Family`, only for a family: what the members share (the drawing)
   and what differs between them (which materials change).

The review page shows the file in full and its headings take notes, so
keep it short.

## The card

- `what`: one plain sentence.
- `neighbours`: the vanilla items it lies next to in an inventory and
  must look right beside, most similar first.
- `parts`: `icon` and, when it is held in a way of its own, `held`. A
  tool, weapon or rod has `held`; an item held flat like any other needs
  only `icon`.
- `held`, with the part `held`: `handheld` for tools and weapons,
  `handheld_rod` for rods held out in front, `generated` for flat
  ([held](../../../docs/items/layout.md#stages)).
- For a family, its members: `[members]`, each member's item id as
  `<id> = {}`, when they differ in one way (a knife in flint and bone).
  When they differ in more than one (one member per animal, each raw
  and cooked), give `[axes]` instead: each axis with its values as
  `<value> = {}`, the rule `ids`, the combinations that do not exist
  (`false`) or have an id of their own (a vanilla id) in
  `[combinations]`, and `mob_axis` where an axis's values are mob ids
  ([families along axes](../../../docs/reference/item/item-toml.md#families-along-axes)).
  Name an axis and its values as other item folders do (`source`, the
  mob's id). The ramps come in the icon stage.

Leave `palettes` and `[roles]` to the icon stage. If the idea asks for
something the pipeline does not have (a block that is placed, a model of
its own in the hand), say so in a question on the page and make what the
pipeline has.

## Reference images

If the item is a real thing, gather a few views into `items/<id>/refs/`,
starting from the idea's links: `python tools/assets.py refs <id>
--search "..."` and `--add "File:<title>" --name <name> --note "..."`
for Wikimedia Commons, which may be used without asking; any other site
needs the contributor's OK first. Never a vanilla texture: the
contributor may add screenshots of the neighbours themselves. The files
are ignored by Git.

## Ask

Hand the stage over on the page in the page's language: `python
tools/assets.py notes <id> --ask "..."`. Ask on the page too
(`--question`), never in the conversation. Then run `notes <id> --wait`
in the foreground and keep doing so: act on each note, resolve it
(`notes <id> --resolve <n> --reply "..."`), and wait again, until the
approval comes
([your turn ends only in `notes --wait`](../../../items/AGENTS.md#your-turn-ends-only-in-notes---wait)).

On the approval, commit and push the concept, set the card's stage to
the item's next one (`icon`), and go on with the `item-icon` skill.

## Done when

- `concept.md` has What it is and Look (and Family for a family), in
  about 150 words;
- the card's `what`, `neighbours`, `parts`, `held` and members are
  settled;
- the contributor approved, and `python tools/assets.py check <id>` is
  clean.
