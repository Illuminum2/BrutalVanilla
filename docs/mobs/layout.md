# Mob layout and formats

What a mob's folder holds, and the formats the tools and the reviewers
rely on. Change a format here first, then the tools. The repository's
folders are in [the repository layout](../layout.md).

## A mob folder

```
mobs/<id>/
  mob.toml            the mob card (below)
  idea.md             the backlog entry the mob was claimed from
  concept.png         the owner's concept image, moved from backlog/concepts/ by claim, if there was one
  behaviour.md        what the mob does and the animations it needs; written in the concept stage
  build.py            the script that builds the model ([building](building.md)); absent for a hand-made model
  texture.py          the script that paints the texture, called by build.py
  <id>.bbmodel        the model: geometry, embedded textures, animations
  <id>_<form>.bbmodel  one per form in the card's [forms] (coats are textures in every model)
  <id>.play.json      what the game needs to play the clips; written by `build` and `play` (below)
  ORIGIN.md           only if something in the folder is not your own work: source, author, licence
  preview/            turnaround images made by `python tools/assets.py preview` (committed)
  review/notes.json   the reviewer's notes, approvals and Ship from the review page (committed)
  review/shots/       the views saved with notes, for before and after (never committed)
  review/attachments/ images the reviewer attached to notes; may be other people's work (never committed)
  review/de.json      German for the texts the review page shows, if the contributor reads German (never committed)
  review/messages.json  the agent's messages shown on the review page (`notes --ask`), in the contributor's language (never committed)
  review/waiting      touched while `notes --wait` listens, so the page shows the agent is waiting (never committed)
  review/handling.json  what the last `notes --wait` handed the agent, for the page's status card (never committed)
  review/choice.json  the two options the agent offers (`notes --options`) until answered (never committed)
  review/questions.json  the agent's open questions (`notes --question`, `--questions-file`) until answered (never committed)
  review/server.json  the running review page's port, for `review <id> --stop` (never committed)
  options/            the models of two options for the reviewer to choose from (never committed)
  refs/               reference images for the review page, with refs/sources.json (never committed)
```

`<id>` is `snake_case` and is the model's name everywhere.

### Names

A mob is one species, and it carries that species' full common name, the
one the literature uses, not the short everyday word: "Eurasian lynx",
not "Lynx"; "Brown bear", not "Bear"; "White rhinoceros", not
"Rhinoceros". The short word is usually a whole group (lynx is four
species), and the full name leaves room for the next one (a bobcat, a
woolly rhinoceros) without renaming the first.

- `name` is the common name in sentence case ("Red deer"), `id` the same
  words in `snake_case` (`red_deer`), and `real_animal` the common name
  with the Latin one ("Red deer (Cervus elaphus)").
- A place in the name is fine where it is part of the real name
  ("European badger", "Nile crocodile", "Alpine ibex").
- Where the literature has several common names, take the one that says
  most about the animal and is used most; the owner decides a tie.
- A creature of the modpack with no real animal (the goblin) has the name
  the owner gives it.

## The mob card (`mob.toml`)

`id`, `rig`, `tier`, `size`, `stage`, `palettes` and the tables `[approved] [animations] [play] [hit] [planned] [forms] [coats]`: [The mob card (`mob.toml`)](../reference/mob/mob-toml.md).

### The play table

The card's `[play]`: what the game needs for a clip beyond its keys (`loop`, `claims`, `marks`, `every`, `travel`, `hurry`, `height`, `hit`): [The play table](../reference/mob/play-table.md).

### The play-data file

The generated `<id>.play.json`, field by field: [The play-data file](../reference/mob/play-json.md).

### Forms and coats

A mob looks different in two ways, each a table of the card with names
from the [variant vocabulary](../../style/variants.toml) and, per line, how
this mob looks with it:

- **`[forms]`: sex and age, where they show.** `female` (no antlers, a
  smaller body, another plumage), `old` (longer or worn horns, a grey
  face), `old_female`, `young` (the young animal's own proportions and
  colours); `male` and `old_male` for a mob whose main model is
  the female. The main model is the adult of the main sex. A form is a
  model of its own, `<id>_<form>.bbmodel`, built by the same `build.py`
  with `build(form=...)` ([building](../reference/mob/forms-and-coats.md#forms)); its texture is
  named `<id>_<form>`. It has the rig's parts and exactly the main
  model's animations, but its own boxes and pivots: a body of its own.
- **`[coats]`: colour.** Colour morphs (`dark`, `pale`), seasons
  (`winter`, `autumn`), the colour of a place (`snow`, `highland`), a
  young bird's plumage at full size (`juvenile`). A coat is not a model
  but a texture in every model, the main one and each form's:
  `<id>_<coat>` and `<id>_<form>_<coat>`, with `_blink` beside each
  where the model blinks ([building](../reference/mob/forms-and-coats.md#coats)). A coat that
  adds small parts (ear tufts for winter) has them in every model as
  groups named `coat_<coat>_<part>`; the game and the review page show
  them only with that coat. The card's line says where or when the coat
  is seen.

Forms and coats are made after the main mob is approved
([the variants step](workflow.md#the-variants-step)). `check` checks each
form that exists by the same model rules as the main model, against
`build(form=...)` for a scripted mob; once one model has a coat's
texture, every model must have every coat. A name not in the vocabulary
is refused: a form is one of its closed list, a coat no mob had yet is
added to the vocabulary in the mob's pull request. `ship` refuses while a
form is not built or a model lacks a coat.

**A variant or a mob of its own?** The name decides. If the animal is
still called by the mob's name, it is a form or a coat of that mob: a
hind is a red deer, a Kodiak bear is a brown bear, a black panther is a
leopard. If it has a species name of its own, it is a mob of its own,
with its own idea, card and pull request, however alike the two look: a
woolly rhinoceros is not a white rhinoceros, a bobcat is not a Eurasian
lynx. Subspecies and the animals of one place keep the species' name, so
they are coats (`coastal`, `highland`, `snow`); where their body differs
too, the coat carries what small parts it can and the game may scale it.
Its `build.py` may start from a copy of a close relative's.

**Which forms and coats a mob needs** is settled in the concept stage,
from the real animal, by going through every line of this list; none is
skipped because the idea did not mention it:

| Ask | If yes |
|---|---|
| Do the sexes look different at a few blocks (antlers, horns, tusks, a mane, another plumage, a clearly lighter or smaller body)? | The form `female` (or `male` where the main model is the female). A difference in size alone is not a form: the game scales |
| Does an old animal look different (longer or worn horns, heavier antlers, a grey face, scars)? | The form `old`; `old_female` only where age shows on her as much |
| Does the coat change with the season (a grey winter coat, fat in autumn)? | A season coat |
| Do animals of one place come in clearly different colours (blond to near-black bears, dark squirrels)? | A morph coat |
| Does it look different where it lives elsewhere (paler in snow, shaggier on cold hills, larger at the coast)? | A place coat |
| Does a full-sized young animal look different (a young eagle's white patches)? | The coat `juvenile` |
| Is there a young animal a player would meet (a calf, cub, kit, piglet, chick out of the nest)? | The form `young`, for most mobs: its own proportions, no horns, antlers, tusks or mane, and its own colours where it has them (a piglet's stripes, a fawn's spots). Left out only where the young looks like a small adult in every part (the game scales the adult) or is never seen (fish fry, a chick that stays in the nest) |

The answers go into `behaviour.md` under `## Forms and coats`, one line
per question: what the real animal shows, and whether it is made, with
the reason where it is not. What is wanted goes into the card's
`[forms]` and `[coats]`; the contributor decides which of those to make.

**Not for now.** Conditions such as mud or wet fur; the vocabulary keeps
them under `[later]`.

**The old `[variants]`.** Cards from before forms and coats have
`[variants]`, one model `<id>_<variant>.bbmodel` each, checked like a
form, with a warning where a rig part's boxes or pivot differ. `check`
warns about each line with where it goes now (`cow` is the form
`female`, `autumn_fat` the coat `autumn`, `calf` is not made for now:
the line leaves the card, the built file may stay). Build an old variant
with `build <id> --variant <name>` until the card is changed.

## Stages

A mob moves through four stages, in order, in one pull request. The steps,
the files each stage adds and the review loop are in
[the workflow](workflow.md#2-the-stages). `check` expects:

| Stage | `check` expects |
|---|---|
| `concept` | the card; nothing else yet |
| `model` | also `behaviour.md` and `<id>.bbmodel` |
| `texture` | also a texture named `<id>`, and `palettes` not empty |
| `animated` | also every animation of the rig and of `[animations]` in the model |

## Rig types (`rigs/<rig>.toml`)

`parts`, `optional_parts`, `animations`, `wanted`, `wanted_one_of`: [Rig types (`rigs/<rig>.toml`)](../reference/mob/rigs-toml.md).

## Model rules the checker enforces

A model that breaks one of these cannot be taken into the game:

- Blockbench format **Modded Entity**, box UV on every cube, whole-number UV offsets.
- Cubes only (no meshes). Sizes and rest positions on whole texels; a flat
  part is a cube of zero thickness.
- Every cube sits in a group; feet stand on y = 0.
- Where two cubes have faces in one plane, looking the same way and
  overlapping, both are painted alike there, or they flicker (z-fighting).
- Animation names are `animation.<id>.<name>`; keyframes use linear or
  catmull-rom interpolation only; no Molang, no effect keyframes; an
  animation only moves parts that exist.
- An action or a gesture starts and ends exactly in the rest pose (unless
  the vocabulary names another clip it starts from or ends in); whole
  turns count as the same pose. An ambient loops; walk, trot and run key
  no scale (breathing is the ambient `breathe`). A gesture
  plays once, is at most 2 seconds long, and its clip of one side moves
  no part of the other. A loop section closes
  ([the play table](../reference/mob/play-table.md)).
- Textures are embedded PNGs, one texel per model unit, named `<id>` and
  `<id>_<suffix>`: `<id>_blink`, a form's `<id>_<form>`, a coat's
  `<id>_<coat>` ([forms and coats](#forms-and-coats)).
- Every texture colour comes from the ramps the card lists.
