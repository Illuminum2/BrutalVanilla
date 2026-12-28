# `texture.py`: painting the sheet

Every call and rule field of the texture library, for `mobs/<id>/texture.py`.
How to paint well with it is in [texturing](../../mobs/texturing.md).
Code: `tools/brutalvanilla/texture.py`; the rule's field
`tools/brutalvanilla/modelspace.py`.

## Minimal script

```python
from brutalvanilla.texture import Sheet, break_up, ramp


def paint(mob):
    fur = ramp("bear_fur")                      # style/palettes/bear_fur.hex, dark to light
    sheet = Sheet(mob.read())                   # mob: the built brutalvanilla.build.Model
    sheet.shade(fur, break_up(lambda p: 1 + p.y / 4 + (p.ny > 0.5) - (p.joint < 1)))
    sheet.feature("skull", "north", "a0", {"a": fur}, at=(1, 2), mirror=True)     # both eyes
    sheet.match_flush()
    return sheet.image                          # for mob.add_texture("piggy", ...)
```

## What a rule gets

`rule(p)` gets the texels as parallel numpy arrays and returns a ramp
index per texel (or one number for all). Indices are rounded down and
clamped to the ramp; `np.nan` leaves a texel as it is, so a rule can paint
only some texels. `cubes=` and `faces=` (a name or a list) limit what the
rule sees.

| Field | Is |
|---|---|
| `p.x`, `p.y`, `p.z` | the texel's centre in model space, in texels, on the axes of [building](../../mobs/building.md): x the mob's right, y up with the feet at 0, z back; in the rest pose, rotated parts included |
| `p.normal` (`p.nx`, `p.ny`, `p.nz`) | the face's outward normal; `p.ny > 0.5` is a top, `p.ny < -0.5` a bottom |
| `p.cube`, `p.part`, `p.face` | the cube's name, its parts from the root (`body/head`), the face (`north` ... `down`) |
| `p.fx`, `p.fy`, `p.fw`, `p.fh` | the texel on its face (row 0 at the top) and the face's size, as `ascii` prints it |
| `p.hidden` | another cube covers this texel in the rest pose |
| `p.joint` | distance along the face to the nearest joint, where another cube meets this face; `inf` if none |
| `p.noise(scale, seed)` | smooth noise in [0, 1) in 3D: clumps about `scale` texels across that run on around edges and from box to box |
| `p.grain(seed)` | a random value in [0, 1) per texel, keyed by its place on the model, not the sheet |

Positions are exact: a mirrored twin's texels sit at exactly `-x`, so a
rule that uses `abs(p.x)` (or none of x) paints both sides alike, and
`noise` and `grain` sample at `|x|` when given `mirror=True`. To place
something on one side, use the sign: a scar on the left flank is
`np.where((p.x < 0) & (abs(p.z - 2) < 1), 1, np.nan)`. Since only the
position counts, the result does not change when boxes move on the sheet.

`p[mask]` is the same field for the texels of a boolean mask.

## `Sheet`

| Call | Does |
|---|---|
| `Sheet(model)` | An empty sheet for a read model (`model.read()`); `Sheet.for_mob(id)` takes the committed `.bbmodel` |
| `.shade(colours, rule, cubes=None, faces=None, where=None)` | Paints from a rule. `cubes` and `faces` (a name or a list) limit it; `where` is a rule returning True for the texels to paint |
| `.clear(where=None, cubes=None, faces=None)` | Makes the selected texels transparent |
| `.feature(cube, face, template, ramps, at=(0, 0), mirror=False)` | Paints a small grid; see [templates](#templates) |
| `.fill(cube, colours, base, faces=ALL, seed=0, noise=0.0)` | One step per face: the top one lighter, the bottom one darker, a side's top row lighter and bottom row darker; `noise` is the share of texels moved a step |
| `.paint(cube, face, grid, colours)` | A face from a grid of ramp indices, rows top to bottom, of the face's size |
| `.shades(cube, face, colours)` | A face read back as indices; -1 where a texel is not in the ramp |
| `.pixel(cube, face, x, y, colour)` | One texel, from the face's top left |
| `.match_flush()` | Gives two faces in one plane the colours of the box that comes first in the model; call it last. Returns how many texels changed |
| `.hidden()` | Cube to number of its texels another cube covers |
| `.cube(name)`, `.faces(cube)` | The cube (`size`, `from_`, `to`); its faces as `{face: (u0, v0, u1, v1)}` |
| `.texels`, `.pixels`, `.image` | The whole rule field; the RGBA array `(height, width, 4)`; the Pillow image |
| `.warnings` | Lines from `pixel` and `feature` that painted a hidden texel; print them |
| `.save(path)` | A PNG of its own, for a mob without `build.py` |

Faces are `north` (front), `east`, `south`, `west`, `up`, `down`.

## Ramps, noise and strokes

| Call | Does |
|---|---|
| `ramp(name)` | The colours of `style/palettes/<name>.hex`, dark to light; `read_ramp(path)` for another file |
| `break_up(rule, shift=1.5, scale=3.0, speckle=0.06, seed=0, mirror=False)` | A rule that breaks up another rule (or a number): clumped noise, dither, single speckles |
| `strokes(grid, key, share=0.55, light=None, lighten=0.25, lo=0, hi=255)` | Clumped strokes in place on a grid of indices, one per 4 by 4 cell in `share` of the cells; `key` fixes the pattern |
| `texel_noise(*key)` | A fixed value in [0, 1) per integer key |

## Templates

A template is a grid as `ascii` prints it: cells separated by spaces, a ramp's
letter and the index in it (`c0`), `..` for a texel left alone. `ramps` maps the
letters. `at` is its top-left texel on the face; `mirror=True` paints it again
at the mirror image across the mob's middle: the other half of the same face, or
the twin cube's face.

## Reading a sheet back

| Call | Does |
|---|---|
| `ascii_face(sheet, cube, face, ramps)` | The face as text; `..` transparent, `??` in none of the ramps |
| `face_stats(sheet)` | Per face: texels seen, largest one-colour patch and square, colours |
| `colour_count(pixels)` | Colours the opaque texels use |
| `compare(old, new)` | Per cube, how much of the first texture stayed the same between two models |

On the command line these are `ascii`, `ascii --stats` and `build --compare`
([command line](../command-line.md)).
