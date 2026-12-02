"""The European bison (the main model).

Size: card 2.6 x 1.8 x 1.0 blocks -> about 42 long, 29 high, 16 wide texels.

Part list (texels, w x h x l):
  body              chest 16x14x16, hump 14x4x12 on its front, rump 14x11x15
    head            skull 10x10x8, muzzle 8x6x3, horns 2x2x2 + tip 1x2x1 each side (boxes of the head)
      ear_right/left  3x2x1 each, below the horns
      beard         plane 6x4 hanging under the skull
    shag            plane 14x6 hanging back from the hump's top back edge at 45 degrees, over the back
    shag_right/left planes 0x5x12 hanging from the hump's side top edges, splayed out 20 degrees
    mane            plane 14x5 hanging from the chest's lower front edge, in front of the legs
    front_leg_right/left  6x12x6 each
    hind_leg_right/left   4x13x6 each
    tail            2x10x2 with a tuft plane 4x5 across its end
  20 boxes.

Proportion sheet (against the body length 31 = chest 16 + rump 15):
  head 11 long (skull + muzzle) = 0.35; vanilla cow 6/18 = 0.33, a bison's head is heavier
  leg 11 visible under the chest = 0.35; cow 12/18 = 0.67: the bison is all body
  hump top 29 above the ground, rump top 23: the hump stands 6 higher
  head top 23, its bottom 2 above the chest's (11): below the hump, as in the side references (note 3)
  chest 16 wide, rump 14: the small, smooth rear

Signature features: the shoulder hump, the low heavy head with short upcurved
horns, the shaggy front (mane, beard) against the small rear.

Face (front of the skull, 10 wide x 10 high, top row first; M muzzle, E eye, H horn base beside):
  H . . . . . . . . . H   y 22   horns stick out sideways at y 20..22
    . . . . . . . . . .   y 21   forehead curls
    E . . . . . . . . E   y 20   eyes at x -5 and +4 (columns 0 and 9), at the skull's front corners
    . M M M M M M M M .   y 18   muzzle 8 wide, centred, rows y 13..18, 3 long; nostrils on its front at y 16
    . M M M M M M M M .   ...
    . M M M M M M M M .   y 13
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("bison")

    body = mob.add(Part("body", pivot=(0, 18, -2)))
    chest = body.add(Box("chest", (16, 14, 16))).at((-8, 11, -16))
    body.add(Box("hump", (14, 4, 12))).at((-7, 25, -15))
    rump = body.add(Box("rump", (14, 11, 15))).at((-7, 12, -1))

    head = body.add(Part("head", pivot=(0, 20, -15)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (10, 10, 8))).at((-5, 13, -23))
    head.add(Box("muzzle", (8, 6, 3))).attach(skull, "front", align=["bottom"])
    for side, sign in (("right", 1), ("left", -1)):
        x = 5 if sign > 0 else -7
        head.add(Box(f"horn_{side}", (2, 2, 2))).at((x, 20, -21))
        head.add(Box(f"horn_tip_{side}", (1, 2, 1))).at((x + (1 if sign > 0 else 0), 22, -21))
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).at((5, 17, -19))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))
    beard = head.add(Part("beard"))
    beard_plane = beard.add(Box("beard", (6, 4, 0))).at((-3, 9, -20))
    beard.pivot = beard_plane.point("top")

    # Hair hanging back from the hump's top edge over the back, for tufts in the texture (note 1)
    shag = body.add(Part("shag", rotation=(-45, 0, 0)))
    shag_plane = shag.add(Box("shag", (14, 6, 0))).at((-7, 23, -3))   # 6 -> 8 long (note 10), 8 -> 6 (notes 12, 13)
    shag.pivot = shag_plane.point("top")
    # Fluffier (note 10): hair hanging from the hump's side top edges, splayed out a little
    side = body.add(Part("shag_right", rotation=(0, 0, 20)))
    side_plane = side.add(Box("shag_right", (0, 5, 12))).at((7, 24, -15))
    side.pivot = side_plane.point("top")
    body.add(mirror(side))

    mane = body.add(Part("mane"))
    mane_plane = mane.add(Box("mane", (14, 5, 0))).at((-7, 6, -16))
    mane.pivot = mane_plane.point("top")

    for name, hip, end, size in (("front_leg", chest, "front", (6, 12, 6)), ("hind_leg", rump, "back", (4, 13, 6))):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", size)).attach(hip, "bottom", align=["right", end], inset=1,
                                                         offset={**inward, "left": 1})
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", (2, 10, 2))).at((-1, 10, 14))
    # The tuft: one hair plane across the tail's end, not a block (notes 2 and 4)
    tail.add(Box("tail_tuft", (4, 5, 0))).at((-2, 6, 15))
    tail.pivot = tail_box.point("top", "front")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
