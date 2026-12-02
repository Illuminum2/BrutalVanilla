"""The Nile crocodile (the main model).

Size: card 3.0 x 0.6 x 0.9 blocks -> about 48 long, 10 high, 14 wide texels.
It stands in the high walk: belly 3 texels off the ground.

Part list (texels, w x h x l):
  body              torso 10x5x16, back 8x1x14 on it, scutes_right/left planes 0x1x14
    head            skull 8x3x7 (5 in front of the torso), snout 6x2x7, nostrils 4x1x2,
                    eye_right/left 2x1x3, upper teeth: two side planes 0x1x7, front plane 6x1
      jaw           jaw_back 8x2x6 (1 inside the torso), jaw_front 4x2x6, lower teeth: two side planes 0x1x6, front plane 4x1
    front_leg_right/left  4x5x4 each
    hind_leg_right/left   4x6x4 each
    tail            6x5x7, crest planes 0x1x7 right and left
      tail_mid      4x4x7, crest plane 0x2x6
        tail_tip    2x3x9, crest plane 0x2x8
  17 boxes and 11 planes. A signature mob: the jaws and the tail take most of them.

Proportion sheet (against the body length 16):
  head 12 long in front of the torso = 0.75; long for a vanilla head, as the wedge is the signature
  skull width 8 = 0.8 of the body's 10
  tail 20 long behind the torso = 1.25: "as long as the body" and a little more
  leg 5 and 6 high, 3 visible below the belly = 0.19: low on the ground
  back top 9 (scutes 10), head top 7 (eyes 8): the head is carried below the back

Signature features: flat wedge head with teeth, two rows of back scutes, long deep tail.

Face (front, 8 wide, top row first; E eye bump, N nostrils, S snout, T teeth, J jaw):
  E E . . . . E E   y 7   eye bumps on the skull's outer edges, 4 apart
  # # N N N N # #   y 6   skull 8 wide; nostrils 4 wide on the snout's tip
  # S S S S S S #   y 5   snout 6 wide, 7 long
  # S S S S S S #   y 4
  # T T T T T T #   y 3   upper teeth hang outside the narrower jaw
  # # J J J J # #   y 2   jaw 4 wide in front, 8 at the cheeks
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("crocodile")

    body = mob.add(Part("body", pivot=(0, 6, 0)))
    torso = body.add(Box("torso", (10, 5, 16))).at((-5, 3, -8))
    body.add(Box("back", (8, 1, 14))).at((-4, 8, -7))
    body.add(Box("scutes_right", (0, 1, 14))).at((2, 9, -7))
    body.add(Box("scutes_left", (0, 1, 14))).at((-2, 9, -7))

    head = body.add(Part("head", pivot=(0, 6, -7)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (8, 3, 7))).at((-4, 4, -13))
    snout = head.add(Box("snout", (6, 2, 7))).attach(skull, "front", align=["bottom"])
    head.add(Box("nostrils", (4, 1, 2))).attach(snout, "top", align=["front"])
    head.add(Box("eye_right", (2, 1, 3))).attach(skull, "top", align=["right", "front"], offset={"back": 1})
    head.add(Box("eye_left", (2, 1, 3))).attach(skull, "top", align=["left", "front"], offset={"back": 1})
    head.add(Box("upper_teeth_right", (0, 1, 7))).at((3, 3, -20))
    head.add(Box("upper_teeth_left", (0, 1, 7))).at((-3, 3, -20))
    head.add(Box("upper_teeth_front", (6, 1, 0))).at((-3, 3, -20))

    jaw = head.add(Part("jaw", pivot=(0, 4, -8)))     # the jaw joint, at the back of the skull
    jaw.add(Box("jaw_back", (8, 2, 6))).at((-4, 2, -13))
    jaw.add(Box("jaw_front", (4, 2, 6))).at((-2, 2, -19))
    # Inside the snout while the mouth is shut, as the real lower teeth sit in the upper jaw.
    jaw.add(Box("lower_teeth_right", (0, 1, 6))).at((2, 4, -19))
    jaw.add(Box("lower_teeth_left", (0, 1, 6))).at((-2, 4, -19))
    jaw.add(Box("lower_teeth_front", (4, 1, 0))).at((-2, 4, -19))

    for name, height, z in (("front_leg", 5, -7), ("hind_leg", 6, 3)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (4, height, 4))).at((3, 0, z))   # 2 texels outside the torso
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    # Each tail part starts a texel inside the one before it and sits a little lower.
    tail = body.add(Part("tail", pivot=(0, 6, 8)))
    tail.add(Box("tail", (6, 5, 7))).at((-3, 4, 7))
    tail.add(Box("tail_crest_right", (0, 1, 7))).at((2, 9, 7))
    tail.add(Box("tail_crest_left", (0, 1, 7))).at((-2, 9, 7))
    mid = tail.add(Part("tail_mid", pivot=(0, 5, 14)))
    mid.add(Box("tail_mid", (4, 4, 7))).at((-2, 3, 13))
    mid.add(Box("tail_mid_crest", (0, 2, 6))).at((0, 7, 14))
    tip = mid.add(Part("tail_tip", pivot=(0, 4, 20)))
    tip.add(Box("tail_tip", (2, 3, 9))).at((-1, 2, 19))
    tip.add(Box("tail_tip_crest", (0, 2, 8))).at((0, 5, 20))

    mob.add_texture("crocodile", texture.paint(mob))
    mob.add_texture("crocodile_blink", texture.paint(mob, blink=True))
    return mob
