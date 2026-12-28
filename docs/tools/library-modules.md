# Library modules

What each module of the asset library does and which others it uses.
Code: `tools/brutalvanilla/`; the entry is `cli.py`.

```text
assets.py -> cli -> reviewcmd -> review (server)        look and answer
                 -> check, items, drops                 refuse
                 -> build -> texture, animate, gait     make
                 -> workflow                            issues and pull requests
all of them -> bbmodel, geometry, modelspace            read a model
```

## Read a model

| Module | Does |
|---|---|
| `bbmodel` | Reads a `.bbmodel` into plain objects: `load`, `parse`, `look`, `coat_of` |
| `bbwrite` | Writes one, with the same ids for the same names, so a rebuild changes nothing |
| `geometry` | Faces of a box, group transforms, keyframe sampling |
| `modelspace` | Every texel's place in the model, noise by that place, flush box pairs |

## Make

| Module | Does | Reference |
|---|---|---|
| `build` | What a `build.py` imports: `Model`, `Part`, `Box`, `Animation` | [build.py](../reference/mob/build-py.md) |
| `texture` | `Sheet`, ramps, shade rules, templates | [texture.py](../reference/mob/texture-py.md) |
| `animate`, `gait`, `climb` | Poses, timelines and formulas; walks; climbs | [poses](../reference/mob/poses-and-timelines.md), [gait](../reference/mob/gait.md), [climb](../mobs/clips/climb.md#made-with-the-library) |
| `play` | The card's `[play]` table and the play-data file | [play.json](../reference/mob/play-json.md) |
| `sprite`, `items` | `icon.py`'s sprites; an item's card, build and checks | [icon.py](../reference/item/icon-py.md) |
| `held`, `meat`, `drops` | The held view; cooked ramps; the drop table | [held poses](../reference/item/held-pose.md) |

## Check and measure

| Module | Does |
|---|---|
| `check` | Every rule on a mob folder; a `Report` of `path: what. fix` lines |
| `joints` | Gaps, penetration and bare faces where parts meet |
| `measure` | Sizes, ratios, feet, loop seams |

## Draw

| Module | Does |
|---|---|
| `render` | The software renderer: `VIEWS`, `single_view`, the sheets |
| `preview` | Writes an image only when its pixels changed; the `preview/work/` folder |
| `camera` | The camera shared by the review page and `preview --camera` |
| `sheets`, `font`, `sketch` | Item contact sheets; captions; the reviewer's sketched voxels and texels |

## Talk to the reviewer and GitHub

| Module | Does |
|---|---|
| `review` | The [review server](review-server.md) and `notes.json` |
| `reviewcmd` | `review`, `notes` and `measure` on the command line |
| `workflow` | `next`, `claim`, `update`, `status`, `ship`, by `git` and `gh` |
| `issueidea` | Turns an issue form into `backlog/<id>.md`; run by a GitHub Action |
| `refs` | Searches and downloads from Wikimedia Commons |
