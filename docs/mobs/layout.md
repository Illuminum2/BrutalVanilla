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

```toml
id = "brown_bear"
name = "Brown bear"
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
run = "Heavy gallop, head low"
breathe = "The barrel swells, one breath in two seconds"
sway = "The head drifts to each side and nods"
rear = "Rising on the hind legs before an attack"
graze = "Head down to the grass, chewing (the loop), up again"
ear_flick = "An ear flicks back"

[play]                       # optional: how the game plays them (the play table, below)
graze = { loop = [1.6, 4.0] }
rear = { claims = ["ear_right", "ear_left"] }
ear_flick = { every = [3, 10] }

[planned]                    # optional: animations wanted later, name = what it is for; not needed in the model
dig = "Digging for roots with the front paws"

[forms]                      # optional: sex and age where they show, names from style/variants.toml
old = "Grey muzzle, scarred, a patchier coat"

[coats]                      # optional: colours, names from style/variants.toml; what differs, where or when
dark = "Near-black brown; dense spruce forests"
winter = "Thicker and greyer; winter"
```

`claim` writes the first card from the backlog entry
([workflow](workflow.md#1-claim-the-next-idea)).

**`size` and `[hit]`.** `size` is the mob's real size standing; the game
makes its collision box from it. A long mob may add an optional `[hit]` table
of at most two hit parts (the head clear of the ground, the rump); without
it, the game derives them from the size. How to measure them and what
`check` refuses: [hitboxes](hitboxes.md).

**`source`.** Without the field, a mob with a `build.py` counts as
`script`. For `script`, `check` builds the model from `build.py` and
reports any difference from the committed `<id>.bbmodel`, so the two
always match. If the model was edited by hand in Blockbench, it no longer
matches its script: set `source = "blockbench"`, and from then on the
`.bbmodel` is the source and `build.py` is no longer compared (delete it,
or keep it as a record of where the model started).

**`[walk]`.** A table of an older card (`stride`, blocks walked per cycle,
and `length`, seconds), also as `[trot]` and `[run]`. Not needed: the play
data reads each gait's stride from its keys
([the play-data file](#the-play-data-file)). A card that still has one is
checked against the clip: `check` reports a `length` that differs from
the animation's and warns about a `stride` more than 1 % off the one read
from the feet. Leave the tables out of a new card, and remove them when
you update a mob's animations.

**Animation names.** Every name in `[animations]` and `[planned]` comes
from the [animation vocabulary](../../style/animations.toml), with what it
means there; the card's line says how this mob does it. `check` refuses a
name that is not in it, and warns about an old name the vocabulary lists
under another one's `replaces` (`takeoff` is `take_off`). A gesture with
a left and a right is one name in the card; its clips in the model are
`<name>_right` and `<name>_left`. `check` warns when a base or gait does
not loop or an action loops (a mob from before the layers). A motion no mob
had yet is added to the vocabulary in the mob's pull request
([animating](animating.md#the-vocabulary)).

### The play table

The game plays a mob's clips in layers
([animating](animating.md#how-the-game-plays-a-clip)), and `[play]` says
what it needs for that beyond the keys. One line per animation that needs
any, `name = { key = value, ... }`, the name from `[animations]`:

| Key | For | Means |
|---|---|---|
| `loop = [start, end]` | an action | The loop section (the hold), in seconds: the game plays the way in (0 to `start`) once, repeats the hold while it holds the action, then plays the way out (`end` to the animation's end). The hold carries everything the action is about, the ways in and out only get there and back; content decides its length, with no upper limit ([animating](animating.md#actions-and-loop-sections)). `0 < start < end <` the animation's length, and the pose is the same at both ends |
| `claims = ["part", ...]` | an action or a gait | On an action: parts the action alone moves while it plays; gaits, gestures and ambients go quiet on them. Nothing is claimed unless you say so. On a gait: parts that carry the mob besides its legs (a bird's wings in `fly`, a fish's fins in `swim`), added to the generated ones ([animating](animating.md#what-a-gait-claims)). A gesture's claims are generated |
| `marks = { hit = 0.5 }` | any | Named moments in seconds for the game: when a hit lands, when a sound plays |
| `every = [shortest, longest]` | a gesture | Seconds between two of the gesture, at random in that range; the game may change it. Left out for a gesture only the game starts (a whistle) |
| `travel = { forward = 1.0, from = 0.2, to = 0.5 }` | an action | The game moves the mob `forward` blocks between `from` and `to` seconds; the clip itself stays in place (a lunge). Only on an action that plays over a gait (its `with` is not empty): the gait moves the feet meanwhile |
| `hurry = { from = 12.8, to = 16.6, least = 1.2 }` | an action with a loop section | The stretch the game plays, faster, when it must end the action soon (a threat while asleep; a hit cuts the action instead): `from` and `to` in seconds, at the loop section's end or after it, and the shortest time in seconds it may take. A lying action names the getting up alone, without the waking and the shake. Without it the game hurries the whole way out ([animating](animating.md#hurrying-an-action)) |
| `height = 1.4` | an action | The body's height in blocks while the action holds (lying, wallowing), below the card's standing height. The game lowers the mob's box when the hold starts and raises it again when the action leaves the hold, as soon as there is room to stand. Width and length stay as standing |
| `hit = { head = { bottom = 0.05, top = 1.0 } }` | an action with a loop section | Where a part of the card's `[hit]` lies while the action holds (the head lowered to graze): any of its keys, the others as `[hit]` has them. The game moves the part when the hold starts and back when the action leaves the hold. The part is checked as `[hit]` is, against `height` if the action has one, and is not lowered with the box ([hitboxes](hitboxes.md#head-down)) |

`base`, from before the claims, is ignored with a warning. `check`
refuses a key on the wrong kind of clip, a claimed part the model
lacks, a mark, a travel or a hurry stretch after the animation's end, a travel on an action with an
empty `with`, a `height` not below the card's standing height, a hurry without a loop section or starting inside it, a hurry stretch whose end is more than
5 degrees, 0.5 texel or 0.02 of scale off rest on any part (the game fades the action out over its last
0.15 s, which hides that much, not a lying body), and a loop section whose two ends
differ by more than 0.2 degree, 0.02 texel or 0.002 of scale on any part.
It warns about a loop section under 1 s, or shorter than a third of the
longer of the way in and the way out.
`measure <id> --animation <name>` prints the split (way in, hold, way
out) and the seam: the jump, and the kink (the change of speed across
it), which is yours to judge by eye.

### The play-data file

`mobs/<id>/<id>.play.json` carries the clips' data to the game side, so
nothing is typed twice there: per clip its kind, length, the parts it
moves, what it claims, a gait's stride, and what `[play]` says, plus
the card's `size`. `build <id>` writes it
with the model; after a change to the card alone, `python tools/assets.py
play <id>` writes it again. It is generated: never edit it. `check`
refuses one that no longer matches the card, the vocabulary and the
model, and warns about a mob from before it that has none.

```json
{
  "format": 3,
  "id": "bear",
  "size": { "length": 2.0, "height": 1.4, "width": 0.9 },
  "clips": {
    "walk": { "play": "gait", "length": 1.0, "loops": true, "parts": ["body", "head", "..."],
              "claims": ["body", "front_leg_left", "..."], "stride": 0.62 },
    "breathe": { "play": "ambient", "length": 4.0, "loops": true, "parts": ["body", "head"], "anchor": "body" },
    "graze": { "play": "action", "length": 6.0, "loops": false, "parts": ["head"], "claims": [],
               "loop": [1.6, 4.0], "with": ["walk"] },
    "sleep": { "play": "action", "length": 12.0, "loops": false, "parts": ["body", "..."], "claims": ["body", "..."],
               "loop": [3.0, 9.0], "with": [], "height": 0.9 },
    "ear_flick_right": { "of": "ear_flick", "play": "gesture", "length": 0.4, "loops": false,
                         "parts": ["ear_right"], "claims": ["ear_right"], "anchor": "ear_right", "every": [3, 10] }
  }
}
```

- `parts`: the parts with a key that leaves rest. The builder writes no
  channel that never leaves rest.
- `claims`: a gait's are generated: every leg (the outermost part with
  `leg` in its name and the parts inside it) and every part between a leg
  and the root, plus what `[play]` adds for that gait. An action's come
  from `[play]`, a gesture's are its `parts`; an ambient claims nothing.
- `stride`: blocks per cycle of a gait played by distance, read from the
  keys: while a foot is down its lowest corner moves back under the body
  as fast as the ground goes by (`gait.read_stride`). Its natural speed is
  `stride / length` blocks per second.
- `with`: on every action, the gaits whose claims it does not move: the
  mob may walk on while it plays (a graze that keys only the head). A
  preen that moves a wing has `walk` here, not `fly`.
- `anchor`: on a gesture or an ambient, its root-most part (the one the
  others hang from, else the first in the outliner); when a gait or an
  action claims it, the whole adder goes quiet.
- `of` is the vocabulary's name where the clip's differs (one side of a
  gesture); `from` and `to` appear where the vocabulary names them;
  `loop`, `marks`, `every`, `travel`, `hurry` and `height` as `[play]` says;
  `hit` with each part whole, its keys from `[hit]` where `[play]` leaves them out.
- `size`: the card's standing size, which the game sizes the mob's box
  and hit parts from.
- `hit`: the card's `[hit]` as it is, only when the card has one
  ([hitboxes](hitboxes.md)).

**`[planned]`.** Animations the idea wants that are not made in this
pull request (the tier is the least a mob gets; a first version may ship
the first few). `check` validates the names and that none is also in
`[animations]`; when one is made, move it to `[animations]`.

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
  with `build(form=...)` ([building](building.md#forms)); its texture is
  named `<id>_<form>`. It has the rig's parts and exactly the main
  model's animations, but its own boxes and pivots: a body of its own.
- **`[coats]`: colour.** Colour morphs (`dark`, `pale`), seasons
  (`winter`, `autumn`), the colour of a place (`snow`, `highland`), a
  young bird's plumage at full size (`juvenile`). A coat is not a model
  but a texture in every model, the main one and each form's:
  `<id>_<coat>` and `<id>_<form>_<coat>`, with `_blink` beside each
  where the model blinks ([building](building.md#coats)). A coat that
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

A rig type fixes the names the game code attaches to. A mob of that rig has
every required part and animation under exactly these names; it may add its
own (a tail, ears, a `rear` animation). Part names are unique within a
model, `snake_case`, and never `root`.

```toml
name = "quadruped"
description = "Four legs, body, head"
parts = ["body", "head", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
optional_parts = ["tail", "ear_right", "ear_left"]
animations = ["walk", "breathe"]
wanted = ["run", "sleep"]
wanted_one_of = [["graze", "browse", "eat_held", "eat_ground"]]
```

`animations` are required: `check` fails without them. `wanted` are the
animations every mob of the rig should have, and `wanted_one_of` lists of
which it should have at least one (a way to eat); `check` warns about
them until the merged mobs have them, then they move into `animations`.
A mob from before the ambients meets `breathe` with its `idle`, with a
warning ([animating](animating.md#the-vocabulary)).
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
- An action or a gesture starts and ends exactly in the rest pose (unless
  the vocabulary names another clip it starts from or ends in); whole
  turns count as the same pose. An ambient loops; walk, trot and run key
  no scale (breathing is the ambient `breathe`). A gesture
  plays once, is at most 2 seconds long, and its clip of one side moves
  no part of the other. A loop section closes
  ([the play table](#the-play-table)).
- Textures are embedded PNGs, one texel per model unit, named `<id>` and
  `<id>_<suffix>`: `<id>_blink`, a form's `<id>_<form>`, a coat's
  `<id>_<coat>` ([forms and coats](#forms-and-coats)).
- Every texture colour comes from the ramps the card lists.
