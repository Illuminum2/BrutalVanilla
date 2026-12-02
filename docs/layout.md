# Repository layout and formats

What lives where, and the formats the tools and the reviewers rely on.
Change a format here first, then the tools.

```
README.md  CONTRIBUTING.md  LICENSE
AGENTS.md  CLAUDE.md          guide for coding agents (CLAUDE.md imports AGENTS.md)
.agents/skills/               one skill per stage: mob-concept, mob-model, mob-texture, mob-animation;
                              mob-continue and mob-update
.claude/skills/               the same skills, copied for Claude Code (setup.md)
.github/                      CI (workflows/) and the issue forms (ISSUE_TEMPLATE/)
docs/                         this file, setup, the workflow, building, review
style/style-guide.md          the look every asset must match
style/palettes/<material>.hex colour ramps, one RRGGBB per line, dark to light
rigs/<rig>.toml               rig types: required part and animation names
backlog/<id>.md               mob ideas nobody has started; written from a Mob (owner) issue
backlog/concepts/<id>.png     the owner's concept image of an idea, if there is one
feedback/<id>.md              the agent's feedback note on the whole mob, written right before ship (feedback/README.md)
feedback/<id>-<slug>.md       an agent's problem with the workflow, tools or definitions, written when it happens
mobs/<id>/                    one folder per mob
structures/<id>/              one folder per structure
tools/                        Python tools (python tools/assets.py --help), the review page, Blockbench launcher
```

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
  <id>_<variant>.bbmodel   one per variant in the card's [variants]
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

## The mob card (`mob.toml`)

```toml
id = "bear"
name = "Bear"
rig = "quadruped"            # a file in rigs/
tier = "common"              # ambient | common | signature (style guide, Animation)
real_animal = "Brown bear (Ursus arctos)"
habitat = "Cool forests and mountain slopes"   # plain words only
size = { length = 2.0, height = 1.4, width = 0.9 }   # blocks, standing
neighbours = ["polar_bear", "cow"]   # vanilla mobs it must look right next to
palettes = ["bear_fur", "bear_muzzle"]   # may be empty until the texture stage
stage = "animated"           # the stage being worked on: concept | model | texture | animated
source = "script"            # optional: script (build.py makes the model) | blockbench (edited by hand)
authors = ["..."]
tools = "build.py with a coding agent; texture scripted"   # how it was made

[approved]                   # optional: the owner's approval, one date per stage
model = 2026-11-08
texture = 2026-11-08
animated = 2026-11-14

[animations]                 # name = what it is for, names from style/animations.toml
walk = "Ambling four-beat walk"
idle = "Standing still"
run = "Heavy gallop, head low"
rear = "Rising on the hind legs before an attack"

[planned]                    # optional: animations wanted later, name = what it is for; not needed in the model
dig = "Digging for roots with the front paws"

[variants]                   # optional: name = what differs
grizzly = "Paler, grizzled tips on the back; mountain slopes"

[walk]                       # optional: what the game side needs to play the walk
stride = 0.62                # blocks walked per cycle, from the walk tool's result
length = 1.0                 # seconds: the walk animation's length

[run]                        # the same for trot and run, when the mob has them
stride = 1.1
length = 0.6
```

`claim` writes the first card from the backlog entry
([workflow](workflow.md#1-claim-the-next-idea)).

**`source`.** Without the field, a mob with a `build.py` counts as
`script`. For `script`, `check` builds the model from `build.py` and
reports any difference from the committed `<id>.bbmodel`, so the two
always match. If the model was edited by hand in Blockbench, it no longer
matches its script: set `source = "blockbench"`, and from then on the
`.bbmodel` is the source and `build.py` is no longer compared (delete it,
or keep it as a record of where the model started).

**`[walk]`.** Written by hand from the first lines of `gait.walk`'s
result ([animating](animating.md#the-walk)). The game plays
`length / stride` seconds of the walk per block walked, so the mob's model
class needs both. `check` reports a `length` that differs from the walk
animation's, and `measure --animation walk` uses `stride` for the foot
contacts. `[trot]` and `[run]` are the same for those gaits, which the
game plays by distance too; `check` warns when the mob has the animation
but not its table.

**Animation names.** Every name in `[animations]` and `[planned]` comes
from the [animation vocabulary](../style/animations.toml), with what it
means there; the card's line says how this mob does it. `check` refuses a
name that is not in it, and warns about an old name the vocabulary lists
under another one's `replaces` (`takeoff` is `take_off`). A motion no mob
had yet is added to the vocabulary in the mob's pull request
([animating](animating.md#the-vocabulary)).

**`[planned]`.** Animations the idea wants that are not made in this
pull request (the tier is the least a mob gets; a first version may ship
the first few). `check` validates the names and that none is also in
`[animations]`; when one is made, move it to `[animations]`.

**Variants.** A variant (more tufted fur, a paler coat for cold places) is
its own model, `<id>_<variant>.bbmodel`, built by the same `build.py` with
a parameter ([building](building.md#variants)) after the main mob is
approved ([the variants step](workflow.md#the-variants-step)); its
texture is named `<id>_<variant>`, its animations keep the main model's
names. `check` checks each variant of the card that exists by the same
model rules as the main model, against `build(variant=...)` for a scripted
mob, with the rig's parts and exactly the main model's animations. A rig
part whose own boxes or pivot differ from the main model's is a warning:
a variant changes the texture and small parts of their own (tufts); a
different body is a separate mob idea. `ship` refuses while a variant of
the card is not built.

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

A rig type fixes the names the game code attaches to. A mob of that rig has
every required part and animation under exactly these names; it may add its
own (a tail, ears, a `rear` animation). Part names are unique within a
model, `snake_case`, and never `root`.

```toml
name = "quadruped"
description = "Four legs, body, head"
parts = ["body", "head", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
optional_parts = ["tail", "ear_right", "ear_left"]
animations = ["walk", "idle"]
wanted = ["run", "fall_asleep", "sleep", "wake_up"]
wanted_one_of = [["graze", "eat_held", "eat_ground"]]
```

`animations` are required: `check` fails without them. `wanted` are the
animations every mob of the rig should have, and `wanted_one_of` lists of
which it should have at least one (a way to eat); `check` warns about
them until the merged mobs have them, then they move into `animations`.
Left and right are the mob's own left and right.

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
- Textures are embedded PNGs, one texel per model unit, named `<id>` and
  `<id>_<variant>` (`<id>_blink`).
- Every texture colour comes from the ramps the card lists.
