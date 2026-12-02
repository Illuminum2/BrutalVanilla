"""The Eurasian beaver (the main model).

Size: card 1.0 x 0.45 x 0.45 blocks -> about 16 long, 7 high, 7 wide texels.
The width is 8 because pivots on the middle line need an even width.

Part list (texels, w x h x l):
  body              torso 8x4x8, back 6x2x6 on it (the rounded back)
    head            skull 6x4x4, snout 4x2x1, teeth flat 2x1x0 under its front edge (note 3)
      ear_right/left  2x2x1 each, half sunk, one texel out at the sides
    front_leg_right/left  2x3x2 each
    hind_leg_right/left   2x3x4 each (long hind feet)
    tail            flat box 6x1x6, resting 15 degrees down
  12 boxes, one of them flat. (A rounder version with 18 boxes was tried for note 1 and taken back for note 2.)

Proportion sheet (against the body length 8):
  head 5 long (skull + snout) = 0.62; vanilla fox about 0.55, heads are large
  head width 6 = 0.75 of the body's 8
  leg 3 high, 2 of them visible = 0.25 of the body length: low on the ground
  back top 8, head top 7: the head is carried below the back, as in the photos
  tail 6 wide = 0.75 of the body's width, 5 of its 6 texels free

Signature features: broad flat tail, rounded back, light front teeth.

Face (front of the skull, 6 wide x 4 high, top row first; S snout, E eye):
  . . . . . .   y 6
  E . . . . E   y 5   eyes at x -3 and +2 (columns 0 and 5), 4 apart
  . S S S S .   y 4   snout 4 wide, rows y 3..4, 1 long
  . S S S S .   y 3
      T T       y 2   teeth 2 wide, flat, under the snout
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("beaver")

    body = mob.add(Part("body", pivot=(0, 5, 0)))
    torso = body.add(Box("torso", (8, 4, 8))).at((-4, 2, -4))
    body.add(Box("back", (6, 2, 6))).at((-3, 6, -3))

    head = body.add(Part("head", pivot=(0, 5, -3)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (6, 4, 4))).at((-3, 3, -7))
    snout = head.add(Box("snout", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("teeth", (2, 1, 0))).attach(snout, "bottom", align=["front"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], inset=1,
                                                          offset={"right": 1, "front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, length, end, offset in (("front_leg", 2, "front", {"back": 1}), ("hind_leg", 4, "back", {})):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (2, 3, length))).attach(torso, "bottom", align=["right", end], inset=1,
                                                                   offset=offset)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 4, 4), rotation=(15, 0, 0)))   # hangs towards the ground
    tail.add(Box("tail", (6, 1, 6))).at((-3, 3, 3))
    mob.add_texture("beaver", texture.paint(mob))
    mob.add_texture("beaver_blink", texture.paint(mob, blink=True))
    return mob
