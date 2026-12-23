# What each stage reads and writes

The files that go in and come out per command, for mobs, items and objects.
Code: `tools/brutalvanilla/{cli,build,play,items,preview,review}.py`,
`tools/bb2java.py`, `game/objects/`.

## Mobs

| Step | Reads | Writes |
|---|---|---|
| `claim` | `backlog/<id>.md` | `mobs/<id>/mob.toml`, `idea.md` (moved); branch and draft pull request |
| `build` | `build.py`, `texture.py`, `mob.toml`, `style/palettes/`, other mobs' scripts it imports | `<id>.bbmodel`, `<id>.play.json`; forms: `<id>_<form>.bbmodel` |
| `play` | `<id>.bbmodel`, `mob.toml`, `style/animations.toml` | `<id>.play.json` |
| `preview` | `<id>.bbmodel` | `preview/turnaround.png`, `preview/anim_<clip>_<frames>.png`; `preview/work/` (not committed) |
| `review`, `notes` | The folder | `review/notes.json`; the rest of `review/` is not committed |
| `check` | The folder, `rigs/`, `style/` | Nothing. With `source = "script"` it runs `build.py` again and compares |
| `behaviour_check.py` | `behaviour.toml`, `mob.toml`, `<id>.play.json` of every mob, `style/` | Nothing |
| `bb2java.py` | `<id>.bbmodel`, `<id>.play.json` | `<Name>Model`, `<Name>Animations`, `<Name>Play` |
| `lab_species.py` | The same, and `behaviour.toml` | Those classes, `<Name>Routine`, textures |

`build` also writes the play data, so `play` alone is needed only after a change to
the card.

## Items

| Step | Reads | Writes |
|---|---|---|
| `claim` | `backlog/items/<id>.md` | `items/<id>/item.toml`, `idea.md`; branch and draft pull request |
| `build` | `icon.py`, `item.toml`, `style/palettes/` | `game/{items,models,textures}/...`, `preview/icons.png` |
| `build --set` | Every item folder with that value | `preview/work/set_<axis>_<value>.png` |
| `review` | The folder | `review/notes.json`, `held/<member>.bbmodel` (not committed) |
| `check` | The folder, `style/`, `mobs/` and `backlog/` for ids | Nothing; draws the sprites again and compares |

A mod copies `game/` to `assets/brutalvanilla/`.

## Trees and boulders

| Step | Reads | Writes |
|---|---|---|
| `Generator.generate` | A definition, seed, age, stand, form, condition | Blocks, branches, foliage and attachments in memory |
| `:objects:reviewJar` | `game/objects/src/` | `game/objects/build/libs/objects-0.1.0-review.jar` |
| `objects_review.py` | The jar, definitions | A page on 127.0.0.1:8790 |
| `objects_collage.py` | The jar | One image: ages down, seeds across |

There is no committed model: a mod places what the generator returns
([request process](../reference/objects/protocol.md)).
