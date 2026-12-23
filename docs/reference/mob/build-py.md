# `build.py`: the model script

Every call of the model library, for `mobs/<id>/build.py`. The conventions
(axes, whole texels, side words) and how to work with it are in
[building](../../mobs/building.md).
Code: `tools/brutalvanilla/build.py`; the file is written by
`tools/brutalvanilla/bbwrite.py`.

The script defines `build()` and returns a `Model`. Everything it cannot do
right raises `BuildError` with the fix in the message.

## Minimal script

```python
from brutalvanilla.build import Box, Model, Part, mirror


def build(form=None):
    mob = Model("piggy")
    body = mob.add(Part("body", pivot=(0, 8, 0)))
    torso = body.add(Box("torso", (8, 6, 12))).at((-4, 5, -6))
    head = body.add(Part("head", pivot=(0, 9, -6)))
    skull = head.add(Box("skull", (6, 6, 5))).attach(torso, "front", align=["top"], inset=1)
    for name, end in (("front", "front"), ("hind", "back")):
        leg = Part(f"{name}_leg_right")
        box = leg.add(Box(f"{name}_leg_right", (2, 6, 2))).attach(torso, "bottom", align=["right", end], inset=1)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))
    return mob
```

## Words and axes

| Side word | Axis | |
|---|---|---|
| `left`, `right` | x | right is + |
| `bottom`, `top` | y | top is + |
| `front`, `back` | z | back is + |

Rotations in degrees: +x tips the top backwards, +y turns the right side
forwards, +z lifts the right side. Names match `[a-z][a-z0-9]*(_[a-z0-9]+)*`
and are never `root`.

## `Model`

| Call | Does |
|---|---|
| `Model(name, texture_size=None)` | The mob; `name` is the id, also in a form's model. `texture_size=(w, h)` fixes the sheet; without it the smallest power-of-two width from 16 that fits, no higher than wide |
| `.add(part)` | Adds a top-level `Part` and returns it. A `Box` always sits in a part |
| `.part(name)` | The part of that name; `KeyError` if there is none |
| `.boxes()` | Every box, in outliner order |
| `.animation(name, length, loop="loop")` | A new [`Animation`](#animation) |
| `.layout()` | `({box: (u, v)}, (width, height))`: each box's place on the texture |
| `.add_texture(name, image)` | Embeds a painted sheet (a Pillow image or PNG bytes) of the layout's size. The first one is the one the cubes use |
| `.read()` | The model in memory, as read from a file: for `texture.Sheet`, checks and renders |
| `.data()` | The `.bbmodel` as a dict |
| `.save(path)` | Writes the `.bbmodel`; the same script writes the same bytes |

A part needs a pivot and every box a place before `read`, `data` or `save`.
Each box gets its own rectangle, a mirrored twin too, so the two sides can be
painted differently.

## `Part`

| Call | Does |
|---|---|
| `Part(name, pivot=None, rotation=(0, 0, 0))` | A group: what turns as one. `part.pivot = (x, y, z)` may be set later |
| `.add(box_or_part)` | Adds a child and returns it. A box or part is added once, and names are unique in the model |
| `.parts()`, `.boxes()` | The part and all parts below it; all boxes in it and below it |
| `.attach(target, face, align=(), inset=0, offset=None)` | Moves the whole part, pivots included, so that its bounding box sits against `face` of the box `target`; the rules of `Box.attach` |

## `Box`

| Call | Does |
|---|---|
| `Box(name, (w, h, d))` | A cube of whole texels, x y z. One size 0 makes a plane |
| `.at((x, y, z))` | Absolute: its lowest corner (left, bottom, front). Returns the box |
| `.attach(target, face, align=(), inset=0, offset=None)` | Against `face` of `target`, outside it. Across the face it is centred, or flush with each side word in `align` (one per axis); centring an odd difference is refused. `inset` pushes it in, a negative one leaves a gap; `offset={"left": 1}` moves it afterwards |
| `.point(*faces, offset=None)` | A point on the box for a pivot: `point("top")` is the top face's middle, `point("top", "back")` its back edge's. It must fall on whole texels |
| `.from_`, `.to`, `.size` | The two corners and the size |

## `mirror`

`mirror(part)` returns the twin of a part on the other side; add it yourself.
Every part and box name in it must end in `_right` or `_left` and is swapped,
x is reflected, and a rest rotation `(rx, ry, rz)` becomes `(rx, -ry, -rz)`.

## `Animation`

`model.animation(name, length, loop)` is saved as `animation.<model>.<name>`;
`length` is in seconds and `loop` one of `loop`, `once`, `hold`.

| Call | Does |
|---|---|
| `.key(part, channel, time, (x, y, z), interpolation="linear")` | One keyframe: `channel` is `rotation`, `position` or `scale`, `interpolation` `linear` or `catmullrom`, `time` within 0 to the length and given once per channel |

A channel that never leaves rest is not written. Write walks, poses and
formulas with [`gait`](gait.md), [`Pose` and `Timeline`](poses-and-timelines.md)
and [`curve`](formulas.md) instead of single keys.

## How the script is run

`run_script(path, **params)` imports the script and its sibling modules
(`texture.py`) fresh, calls `build(**params)` and wants a `Model` back.
`build <id>` calls it without parameters, `build <id> --form female` with
`form="female"` ([forms](forms-and-coats.md#forms)); a parameter `build()` does
not take is refused.
