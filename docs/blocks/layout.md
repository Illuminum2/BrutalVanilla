# A block's folder

A block lives in `blocks/<id>/`, beside `mobs/` and `items/`. The pipeline is
new: the owner opens it for real work; until then `fir_log` and `fir_needles`
are its samples.

```
blocks/<id>/
  block.toml        the card
  concept.md        what the block is and how it should read in the world
  texture.py        draws the textures: build() returns {key: Sprite}
  game/             written by the build: textures, blockstate, block model, item model
  views/            written by the review page: the built views (git-ignored)
  review/notes.json the review's notes (the rest of review/ is git-ignored)
  refs/             reference images (git-ignored)
```

## The card

```toml
id = "fir_log"
name = "Fir log"
what = "The trunk of the subalpine fir: grey bark in narrow plates, pale end grain"
model = "cube_column"            # the model kind, below
stage = "texture"                # concept, texture or placed
palettes = ["fir_bark", "fir_wood"]
neighbours = ["spruce_log", "stone"]   # vanilla blocks to see it beside (optional)
tint = "619961"                  # optional: the game multiplies the texture with it
authors = ["..."]
tools = "texture.py with a coding agent"

[roles]                          # each colour role and the ramp it takes its colours from
bark = "fir_bark"
wood = "fir_wood"
```

| `model` | Textures (`build()` keys) | Game parent | Built views |
|---|---|---|---|
| `cube_all` | `all` | `block/cube_all` | block, wall, floor, 3×3×3 |
| `cube_column` | `side`, `end` | `block/cube_column` (with `axis`) | block, column, wall, floor, 3×3×3 |
| `cube` | `up`, `down`, `north`, `south`, `east`, `west` | `block/cube` | block, wall, floor, 3×3×3 |
| `leaves` | `all` (cut-out: unpainted texels are gaps) | `block/leaves` | block, leaf cluster, wall, 3×3×3 |
| `layer` | `all` | `block/carpet` | block, floor |
| `cross` | `all` (cut-out) | `block/cross` (`tinted_cross` with a tint) | block, floor |

With `neighbours`, a further view puts the block beside those vanilla blocks.

Every texel is a step of the ramp of its role (`Sprite.put(x, y, role, step)`),
so every colour comes from the card's ramps, as for items. Textures are 16×16.

## Commands

```sh
python tools/assets.py build fir_log     # run texture.py, write game/
python tools/assets.py check fir_log     # the card, the textures, the game files
python tools/assets.py review fir_log    # the review page
```

## The review page

Three tabs: **Concept** (the card, the colour roles, what each part of the
texture sheet is, concept.md), **Texture** (the block in 3D, turned by dragging
or by the turn buttons, with the same note, select, paint and erase tools as
an item's sprite on its faces; the Texture sheet toggle shows every texture
flat instead, with the same sketch; beside it the texture tiled three by
three; drawn on a 2D canvas, so it needs no WebGL; a cross shows the sheet
only) and **Placed**
(the chosen built view; the view picker is in the header, and any other view
can be shown beside it, with the 3D sketch tools where the browser has WebGL;
without it the placed tab shows the server's render and says so). The placed tab opens as soon as the textures are
built, so the block can be judged in place while its texture is in work.

## Vanilla textures

Vanilla textures are never committed. The page reads the neighbours from a
local Minecraft client jar at run time through `vanilla.py`, for the version
pinned in `game/gradle.properties`: `$BRUTALVANILLA_MINECRAFT_JAR`, else that
version's jar in Loom's Gradle cache or the launcher's `versions/`. They are
kept in the ignored `.cache/vanilla/<version>/`. Without a jar the neighbours show a magenta and
black checker and the concept tab says "Vanilla jar not found".
