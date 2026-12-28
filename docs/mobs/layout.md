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

`[forms]` for sex and age, `[coats]` for colour, and how to decide which a mob needs. [Forms and coats of a mob](layout/forms-and-coats.md#forms-and-coats).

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

Format, cubes, UVs, names, keys and textures. [Model rules](layout/model-rules.md#model-rules-the-checker-enforces).
