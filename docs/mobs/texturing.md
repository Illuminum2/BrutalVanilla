# Texturing in model space

A box-UV sheet is the animal cut into rectangles. Rules written per
rectangle have to put the animal back together by hand: which way is up
on this face, where the neighbouring box starts, which side is the mirror
of which. Write the rule on the animal instead: `Sheet.shade` gives it
every texel's place on the model, and the sheet follows.

```python
import numpy as np
from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")                          # dark to light, 0 .. 6
sheet = Sheet(model.read())                     # model: the built brutalvanilla.build.Model
sheet.shade(FUR, break_up(lambda p: 1 + p.y / 5))   # lighter with height, never flat
model.add_texture("bear", sheet.image)
```

## What a rule gets

`rule(p)` gets the texels as parallel numpy arrays and returns a ramp
index per texel (or one number for all). Indices are rounded down and
clamped to the ramp; `np.nan` leaves a texel as it is, so a rule can paint
only some texels. `cubes=` and `faces=` (a name or a list) limit what the
rule sees.

| Field | Is |
|---|---|
| `p.x`, `p.y`, `p.z` | the texel's centre in model space, in texels, on the axes of [building](building.md): x the mob's right, y up with the feet at 0, z back; in the rest pose, rotated parts included |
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

## Three examples

Shading by height, tops lighter, one shade darker within a texel of a
joint:

```python
sheet.shade(FUR, lambda p: 1 + p.y / 5 + (p.ny > 0.5) - (p.ny < -0.5) - (p.joint < 1))
```

Stripes that wrap from the flanks over the back and around the legs: a
band coordinate along the body that bends down the legs, wobbled by
noise. The coat is painted everywhere, then the stripes over it from a
second ramp, limited by `where`:

```python
def stripe(p):
    t = p.z + 0.5 * abs(p.x) + 0.9 * np.maximum(9 - p.y, 0) + 2.5 * p.noise(5)
    return (t / 5) % 1 < 0.3

sheet.shade(ORANGE, lambda p: 3 + (p.ny > 0.5) - (p.joint < 1))
sheet.shade(DARK, lambda p: 1 - (p.joint < 1), where=stripe)
```

Clumped spots from 3D noise, a darker core in each:

```python
spot = lambda p: p.noise(2.5, seed=9)
sheet.shade(DARK, lambda p: np.where(spot(p) > 0.66, 1 + (spot(p) < 0.72), np.nan))
```

## Never flat: break_up

A rule as written gives bands of one step each, flat inside, with
straight borders. Wrap the coat's rule in `break_up` and it is painted
the vanilla way ([style guide](../../style/style-guide.md#textures)):

```python
sheet.shade(FUR, break_up(coat))
```

The value is shifted by clumped noise (`shift`, default 1.5 steps across,
in clumps `scale` 3 texels wide), then dithered, so a border between two
steps is broken and a fractional value mixes both (3.3 is step 4 on 30% of
its texels); `speckle` (6%) of single texels go a step lighter or darker.
A flat 3 so keeps step 3 on about two thirds of its texels, with 2 and 4
in small clumps. Values beyond the ramp still clamp to its ends, flat:
keep the rule's values inside the ramp where the area should vary.
Smooth materials (a beak, a shell) take a smaller `shift` and `speckle`.

**Which sides match.** Fur is not mirror-identical, so `break_up`,
`noise` and `grain` differ between the two flanks by default. Give
`mirror=True` only for what is symmetric on the animal (a facial
marking); eyes go on with `feature(..., mirror=True)`.

Rules compose as plain Python: write `body(p)` and `legs(p)` and pick
with `np.where(np.char.find(p.cube, "leg") >= 0, legs(p), body(p))`. Where
a rule needs to know the face (the top rows of every box), `p.fy` and
`p.fw` are there.

## Features from a template

The face, a marking, the claws: write them as a small grid in the
notation `ascii` prints, one cell per texel, a ramp's letter and the
index in it, `..` to leave the texel alone:

```python
EYE = """
    c1 c1
    c0 b2
"""
sheet.feature("skull", "north", EYE, {"b": FUR, "c": DARK}, at=(1, 2), mirror=True)
```

`at` is the template's top-left texel on the face. `mirror=True` paints
it again at its mirror image across the mob's middle: the other half of a
face that straddles the middle (the skull's front), or the twin's face
for a cube on one side (`ear_right` to `ear_left`). Printing the face
with `python tools/assets.py ascii <id> --cube skull --face north` shows
the same cells back. `pixel(cube, face, x, y, colour)` still sets one
texel, and `paint`, `fill` and `strokes` still work on one face's grid.

## Hidden texels

Texels inside another cube, or against its face, never show (the top of
a leg inside the body, the back of the head against the chest).
`sheet.hidden()` maps each cube to how many of its texels are hidden;
`p.hidden` marks them in a rule. `pixel()` and `feature()` add a line to
`sheet.warnings` when they set a hidden texel: print it after painting,
an eye there is in the wrong place. Two coplanar faces looking the same
way both count as visible: they flicker in the game, and `check` fails on
them; fix the model.

## Transparent texels

`sheet.clear(cubes=..., faces=..., where=...)` makes the selected texels
transparent, as `shade` selects them. A ragged lower edge on a fur plane,
different on each side of the mob:

```python
up = lambda p: p.fh - 1 - p.fy                  # 0 on the plane's lowest row
gap = lambda p, seed: p.noise(0.7, seed)
sheet.clear(cubes=["fringe_right", "fringe_left"],
            where=lambda p: (up(p) == 0) & (gap(p, 7) < 0.4) | (up(p) == 1) & (gap(p, 8) < 0.25))
```

Use `noise` here, not `grain`: noise depends on the position only, so
both sides of a plane get the same holes; `grain` also depends on which
way the face looks.

Transparent texels count neither as colours nor in the flatness figures.

## Faces in one plane

A leg flush with the body's side and sunk a texel into it has its top row
in the same plane as the body's side. The game draws both, and where
their colours differ they flicker. End `texture.py` with

```python
sheet.match_flush()
```

which gives both faces the colours of the box that comes first in the
model (the body, if it is added before the legs). `check` refuses a
textured model that still differs there.

## Looking at the result cheaply

- `python tools/assets.py ascii <id> --cube <cube> --face <face>` prints
  one face as ramp indices: check a feature or a shade without a picture.
  Its line per face gives the texels seen, the largest one-colour patch
  and square, and the colours; `--stats` prints only those lines, for the
  whole mob:

  ```text
  11 colours in the texture
  rump up: 156 texels seen: largest one-colour patch 138 (88%), square 8x8; 3 colours
  ```

  The square is the measure of a flat area (single dots do not split a
  patch, but they do split a square); `check` warns at 6×6.
- After a change to the model only, `python tools/assets.py build <id>
  --compare` says per cube how much of the texture stayed as it was.
- `python tools/assets.py preview <id>` and the small sheet
  `preview/turnaround.png` show how the rules read at a distance; open a
  single view only for a specific question.
- In a script, `sheet.shades(cube, face, ramp)` reads a face back as
  indices, and `sheet.texels` is the whole field for numbers (how many
  texels a rule turns dark, say).
