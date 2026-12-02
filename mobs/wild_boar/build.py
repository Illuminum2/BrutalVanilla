"""The wild boar (the main model).

Size: card 1.5 x 0.95 x 0.6 blocks -> about 24 long, 15 high, 10 wide texels.

Part list (texels, w x h x l):
  body              chest 10x8x10, rump 8x7x8 (lower and narrower: small hindquarters)
    head            skull 8x7x5, snout 4x4x3, tusks 1x2x1 each on the snout's sides
      ear_right/left  planes 2x3 upright at the back of the skull
    ridge           plane 0x2x10, the bristle ridge standing on the chest
    front_leg_right/left  4x6x4 each, flush with the chest's sides
    hind_leg_right/left   2x6x4 each, thin, one texel in from the rump's sides
    tail            plane 2x4 hanging from the rump's back
  12 boxes.

Proportion sheet (against the body length 17 = chest 10 + rump 8 - 1 overlap):
  head 7 long out of the chest (skull 5 - 1 + snout 3) = 0.41; vanilla pig 8/16 = 0.5,
    longer here for the wedge, but lower and narrower so the body stays heavier
  leg 6 high = 0.35 of the body length (pig 6/16 = 0.38)
  chest top 13, ridge top 15, rump top 12: high shoulders, low rump
  head top 11, snout bottom 4: the head is carried low, below the back

Signature features: the big wedge head carried low with tusks, the high
bristle ridge over the shoulders, the small low rump on thin hind legs.

Face (front of the skull, 8 wide x 7 high, top row first; S snout, E eye, T tusk beside the snout):
  . . . . . . . .   y 10
  . . . . . . . .   y 9
  . E . . . . E .   y 9    eyes at x -3 and +2 (columns 1 and 6), above the snout's corners (note 3)
  . T S S S S T .   y 7    snout 4 wide, centred, rows y 4..7, 3 long; tusks y 7..8 beside it, 1 above the snout
  . T S S S S T .   y 6
  . . S S S S . .   y 5
  . . S S S S . .   y 4
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("wild_boar")

    body = mob.add(Part("body", pivot=(0, 9, 0)))
    chest = body.add(Box("chest", (10, 8, 10))).at((-5, 5, -8))
    rump = body.add(Box("rump", (8, 7, 8))).attach(chest, "back", align=["bottom"], inset=1)

    head = body.add(Part("head", pivot=(0, 10, -7)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (8, 7, 5))).attach(chest, "front", align=["bottom"], inset=1, offset={"bottom": 1})
    snout = head.add(Box("snout", (4, 4, 3))).attach(skull, "front", align=["bottom"])
    head.add(Box("tusk_right", (1, 2, 1))).attach(snout, "right", align=["top", "front"], offset={"back": 1, "top": 1})
    head.add(Box("tusk_left", (1, 2, 1))).attach(snout, "left", align=["top", "front"], offset={"back": 1, "top": 1})
    ear = head.add(Part("ear_right"))
    ear_plane = ear.add(Box("ear_right", (2, 3, 0))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_plane.point("bottom")
    head.add(mirror(ear))

    ridge = body.add(Part("ridge"))
    ridge_plane = ridge.add(Box("ridge", (0, 2, 10))).attach(chest, "top", align=["front"])
    ridge.pivot = ridge_plane.point("bottom")

    for name, hip, size, end, inward in (("front_leg", chest, (4, 6, 4), "front", {}),
                                         ("hind_leg", rump, (2, 6, 4), "back", {"left": 1})):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", size)).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(-12, 0, 0)))   # hangs a little off the rump, not flat on it
    tail_plane = tail.add(Box("tail", (2, 4, 0))).attach(rump, "back", align=["top"], offset={"bottom": 1})
    tail.pivot = tail_plane.point("top")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
