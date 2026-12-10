# Building a mob from a script

A mob's model can be written as a Python script, `mobs/<id>/build.py`,
instead of being clicked together in Blockbench. The script describes the
parts and boxes with a small library; the library writes the `.bbmodel`
(geometry, box UV, embedded textures, animations) that Blockbench opens as a
normal Modded Entity project. A leg is a function, the other side is
`mirror`, a row of things is a plain loop.

## The convention

- **Units are texels**, and every size, corner and pivot is a whole number.
  A call that is not refuses and says how to fix it.
- **Y is up and the feet stand on y = 0.** The mob faces front.
- **Sides are words**, the mob's own: `left`, `right`, `front`, `back`,
  `top`, `bottom`. You never need a sign to say where something goes.
- **Numbers are Blockbench's axes**, so they match what you see there: x
  grows towards the mob's right, y up, z towards its back.
- **Rotations** are degrees about those axes: +x tips a part's top
  backwards, +y turns its right side forwards, +z lifts its right side.
  Keyframe values use the same convention. In words these are pitch, yaw
  and roll ([turns](../vocabulary.md#turns-pitch-yaw-roll)).
- **Names** are `snake_case`, the side word last (`front_leg_right`,
  `ear_left`), unique, and never `root`. The rig's names are in
  [rigs/](../../rigs/README.md).

## The calls

| Call | Does |
|---|---|
| `Model(id)` | The mob. `texture_size=(w, h)` fixes the sheet; without it the size is computed |
| `Part(name, pivot=(x, y, z), rotation=(rx, ry, rz))` | A group: what turns as one. `part.pivot = ...` may be set later |
| `Box(name, (w, h, d))` | A cube. One size 0 makes a flat plane |
| `model.add(part)`, `part.add(box_or_part)` | Put it in; returns it |
| `box.at((x, y, z))` | Absolute: its left, bottom, front corner |
| `box.attach(other, face, align=[...], inset=0, offset={...})` | Against `face` of `other`, outside it; centred across the face, or flush with each side in `align`; `inset` pushes it in, `offset={"left": 1}` moves it |
| `part.attach(...)` | The same for a whole part, its pivot included |
| `box.point(face, ...)` | A point on the box (a face's middle, an edge's middle) for a pivot |
| `mirror(part)` | The other side's twin, names swapped (`_right` to `_left`); add it yourself |
| `model.animation(name, length, loop)` | `animation.<id>.<name>`; loop is `loop`, `once` or `hold` |
| `anim.key(part, channel, time, (x, y, z), interpolation)` | One keyframe; channel `rotation`, `position` or `scale`; `linear` or `catmullrom`. Write walks, poses and formulas with the tools in [animating](animating.md) instead |
| `model.read()` | The model in memory, for painting (`texture.Sheet`), checks and renders |
| `model.add_texture(name, image)` | Embed a painted sheet; the first one is the one the cubes use |
| `model.save(path)` | Write the `.bbmodel` |

Each box gets its own place on the texture, a mirrored twin too, so the two
sides can be painted differently. The texture layout is computed, the same
every time.

## Example

```python
from brutalvanilla.build import Box, Model, Part, mirror


def leg(name, size, hip, end):
    part = Part(name)
    box = part.add(Box(name, size)).attach(hip, "bottom", align=["right", end], inset=1, offset={"left": 1})
    part.pivot = box.point("top")
    return part


def build(form=None):
    mob = Model("badger")
    body = mob.add(Part("body", pivot=(0, 6, 0)))
    torso = body.add(Box("torso", (8, 6, 14))).at((-4, 4, -7))
    head = body.add(Part("head", pivot=(0, 8, -7)))
    skull = head.add(Box("skull", (6, 5, 5))).attach(torso, "front", align=["top"], inset=1)
    if form == "old":
        tuft = head.add(Part("tuft", rotation=(-30, 0, 0)))
        plane = tuft.add(Box("tuft", (4, 2, 0))).attach(skull, "top", align=["front"])
        tuft.pivot = plane.point("bottom")
    for name, end in (("front", "front"), ("hind", "back")):
        right = body.add(leg(f"{name}_leg_right", (2, 5, 4), torso, end))
        body.add(mirror(right))
    walk = mob.animation("walk", 1.0)
    for time, angle in ((0, 0), (0.25, 20), (0.5, 0), (0.75, -20), (1.0, 0)):
        walk.key("front_leg_right", "rotation", time, (angle, 0, 0), "catmullrom")
    return mob
```

The leg sits one texel in from the body's side (`offset`). A leg flush
with the body's side and sunk into it is fine too, as vanilla builds
them, but then the leg's top row and the body's side lie in one plane and
must be painted alike ([texturing](texturing.md)). Pivots are whole texels too,
so a part that turns about its middle (`point("top")`) needs an even
width and depth; `point()` says so when they are odd.

`build()` must return the model. It may take parameters with defaults, so
one script can make forms, each saved under its own name; the library
keeps nothing between calls. [mobs/bear/build.py](../../mobs/bear/build.py) is
a complete mob with its texture and three animations.

## Flat parts at an angle

A plane is a box with one size 0. It shows both its sides: the front face
and the back face each have their own rectangle on the texture, each painted
as seen from its own side. To angle a plane at rest, put it in a small part
of its own whose pivot is the edge it hangs from (`plane.point("bottom")`)
and give that part the rotation, as the tuft above.

## Running it

```sh
python tools/assets.py build <id>     # runs build(), writes mobs/<id>/<id>.bbmodel
python tools/assets.py check <id>     # also checks that the .bbmodel is what build.py makes
python tools/assets.py preview <id>
```

The check compares content (parts, cubes, texture pixels, keyframes), not
bytes. Running the same script twice writes the same bytes.

After changing a script, build, check and preview, and commit the script
and the `.bbmodel` together. A scripted mob's `.bbmodel` edited by hand in
Blockbench no longer matches the script, and the check says so; if the
hand edit is meant to stay, set `source = "blockbench"` in the card
([the card](layout.md#the-mob-card-mobtoml)).

## Forms

A form ([forms and coats](layout.md#forms-and-coats)) is the parameter
`form` of `build()`, `None` (the main model) by default; forms are made
after the main mob is approved
([the variants step](workflow.md#the-variants-step)). `build <id>` writes
the main model; `build <id> --form female` calls `build(form="female")`
and writes `<id>_female.bbmodel`.

Keep the form's `Model` named `<id>`, so its animations keep the main
model's names, and name its textures `<id>_<form>` (and
`<id>_<form>_blink`). A form has a body of its own: leave the antlers
out, make the horns longer, the head slimmer. The rig's parts keep their
names and the animations stay the same, written once for all forms;
where a form's pivots differ, key the animations from the parts' own
measures so they fit every form.

## Coats

A coat is a texture, not a model: every model `build()` makes, the main
one and each form's, gets one texture per coat of the card, after its own
ones, named `<model>_<coat>` (`bear_dark`, `bear_female_dark`) with
`_blink` beside it where the model blinks. Paint them with the same
painter and another ramp, so a coat is mostly a change of ramps:

```python
COATS = {None: "bear_fur", "dark": "bear_fur_dark", "winter": "bear_fur_grey"}


def build(form=None):
    mob = Model("bear")
    ...
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat, ramp in COATS.items():
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, ramp, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, ramp, coat=coat, blink=True))
    return mob
```

The first texture is the one the cubes use. Parts a coat adds (a winter
coat's ear tufts) are in every model, in groups named
`coat_<coat>_<part>` (`coat_winter_tuft_left`), painted in that coat's
texture; the game and the review page show them only with that coat,
and `preview` and `measure` leave them out. Preview and measure a form or
a coat with `--model <id>_female.bbmodel` or `--model bear.bbmodel:dark`
on `preview --camera` and `measure`.

## Old variants

A card from before forms and coats may still have `[variants]`: each is
the parameter `variant` of `build()` and `build <id> --variant <name>`
writes `<id>_<name>.bbmodel`, as a form. Change the card to forms and
coats when the mob is next updated (`check` says where each goes).
