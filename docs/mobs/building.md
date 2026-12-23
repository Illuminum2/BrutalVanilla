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

Every call of `build.py` with its arguments and refusals: [`build.py`: the model script](../reference/mob/build-py.md#model).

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
([the card](../reference/mob/mob-toml.md)).

## Forms

`build(form=...)`, one `<id>_<form>.bbmodel` each: [Forms and coats in the scripts](../reference/mob/forms-and-coats.md#forms).

## Coats

A texture per coat in every model, and parts in `coat_<coat>_<part>` groups: [Forms and coats in the scripts](../reference/mob/forms-and-coats.md#coats).

## Old variants

`build(variant=...)` for a card that still has `[variants]`: [Forms and coats in the scripts](../reference/mob/forms-and-coats.md#old-variants).
