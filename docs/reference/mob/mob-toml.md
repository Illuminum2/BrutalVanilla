# The mob card (`mob.toml`)

Every field and table of a mob's card, and what `check` refuses.
Code: `CARD_FIELDS`, `OPTIONAL_FIELDS`, `OPTIONAL_TABLES` and `check_card` in
`tools/brutalvanilla/check.py`; the first card is written by `claim`
(`tools/brutalvanilla/workflow.py`).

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
([workflow](../../mobs/workflow/claim.md#1-claim-the-next-idea)).

## The fields

| Field | Value |
|---|---|
| `id` | The folder's name |
| `name`, `real_animal`, `habitat` | Text; the habitat in plain words |
| `rig` | A file in `rigs/` ([rig types](rigs-toml.md)) |
| `tier` | `ambient`, `common` or `signature` |
| `size` | `{ length, height, width }` in blocks, each above 0 |
| `neighbours`, `palettes`, `authors` | Lists; `palettes` names files in `style/palettes/`, empty only before the texture stage |
| `stage` | `concept`, `model`, `texture` or `animated` |
| `tools` | How it was made |
| `source` | Optional: `script` or `blockbench` |
| `ecotype_of` | Optional: the id of the mob this one is a local form of |

Every other field is refused. All but the optional ones are required. The
tables: `[approved]`, `[animations]`, `[planned]`, [`[play]`](play-table.md),
`[hit]`, `[forms]`, `[coats]`; and the old `[variants]`, `[walk]`, `[trot]`,
`[run]`.

`check` also refuses a name in both `[planned]` and `[animations]`, one in both
`[forms]` and `[coats]`, a ramp without its file, and an approval that is not a
date.

## `size` and `[hit]`

`size` is the mob's real size standing; the game
makes its collision box from it. A long mob may add an optional `[hit]` table
of at most two hit parts (the head clear of the ground, the rump); without
it, the game derives them from the size. How to measure them and what
`check` refuses: [hitboxes](../../mobs/hitboxes.md).

## `source`

Without the field, a mob with a `build.py` counts as
`script`. For `script`, `check` builds the model from `build.py` and
reports any difference from the committed `<id>.bbmodel`, so the two
always match. If the model was edited by hand in Blockbench, it no longer
matches its script: set `source = "blockbench"`, and from then on the
`.bbmodel` is the source and `build.py` is no longer compared (delete it,
or keep it as a record of where the model started).

## `[walk]`, `[trot]`, `[run]` (old)

A table of an older card (`stride`, blocks walked per cycle,
and `length`, seconds), also as `[trot]` and `[run]`. Not needed: the play
data reads each gait's stride from its keys
([the play-data file](play-json.md)). A card that still has one is
checked against the clip: `check` reports a `length` that differs from
the animation's and warns about a `stride` more than 1 % off the one read
from the feet. Leave the tables out of a new card, and remove them when
you update a mob's animations.

## Animation names

Every name in `[animations]` and `[planned]` comes
from the [animation vocabulary](../../../style/animations.toml), with what it
means there; the card's line says how this mob does it. `check` refuses a
name that is not in it, and warns about an old name the vocabulary lists
under another one's `replaces` (`takeoff` is `take_off`). A gesture with
a left and a right is one name in the card; its clips in the model are
`<name>_right` and `<name>_left`. `check` warns when a base or gait does
not loop or an action loops (a mob from before the layers). A motion no mob
had yet is added to the vocabulary in the mob's pull request
([animating](../../mobs/animating/vocabulary.md#the-vocabulary)).

## `[planned]`

Animations the idea wants that are not made in this
pull request (the tier is the least a mob gets; a first version may ship
the first few). `check` validates the names and that none is also in
`[animations]`; when one is made, move it to `[animations]`.
