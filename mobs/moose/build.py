"""The moose (the main model: the bull).

Size: card 2.7 x 2.1 x 0.9 blocks -> about 43 long, 34 high at the hump, 14 wide texels.
The antlers stand above the hump and out past the body.

Part list (texels, w x h x l):
  body              chest 14x13x14, hump 10x2x11 + 6x1x7, rump 12x10x13 + 8x1x9 on it, flank 10x2x6
    neck            10x9x10
      bell          plane 0x7x3 and knot 2x2x2, the throat flap, under the neck
      head          skull 8x7x6, muzzle 6x5x5, bridge 4x1x5, nose 6x6x2, 2 nostrils 1x3x2
        jaw         4x1x5 under the muzzle, lip 4x1x2
        ear_right/left     4x3x1 each, sideways behind the antler beams
        antler_right/left  beam 5x2x2
          palm_right/left  10 boxes: root, three steps, 6 uneven tines; tilted 35 degrees out
          brow_right/left  5 boxes: stem, palm, 3 tines; points forward, tilted 15 degrees out
    front_leg_right/left   4x19x4, shoulder 5x8x6, hoof 4x2x1 each
    hind_leg_right/left    4x21x4, thigh 5x8x6, hoof 4x2x1 each
    tail            2x4x1
  32 of the boxes are the antlers, the signature feature (note 2).

Proportion sheet (against the body length 27 = chest 14 + rump 13):
  head 13 long (skull + muzzle + nose) = 0.48; a moose's head is long
  leg 18 visible under the chest, 20 under the rump = 0.67 to 0.74; cow 12/18 = 0.67
  hump top 34, rump top 31: the hump stands 3 higher
  antlers about 31 wide = 1.96 blocks

Signature features: long legs, shoulder hump, drooping nose with throat flap, broad antlers.

Face (front of the skull, 8 wide x 7 high, top row first; E eye, M muzzle, J jaw):
  . . . . . . . .   y 32   antler beams beside, y 31..33
  E E . . . . E E   y 31   eyes 2 x 2 at x 2..4 and -4..-2 (note 3)
  E E . . . . E E   y 30
  . M M M M M M .   y 29   muzzle 6 wide, y 25..30, 5 long
  . M M M M M M .   ...
  . M M M M M M .   y 26   the nose hangs down to y 23, nostrils on its front at y 26
  (jaw 4 wide, y 24)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("moose")

    body = mob.add(Part("body", pivot=(0, 24, 0)))
    chest = body.add(Box("chest", (14, 13, 14))).at((-7, 18, -13))
    body.add(Box("hump", (10, 2, 11))).at((-5, 31, -12))
    body.add(Box("hump_top", (6, 1, 7))).at((-3, 33, -10))
    rump = body.add(Box("rump", (12, 10, 13))).at((-6, 20, 1))
    body.add(Box("rump_top", (8, 1, 9))).at((-4, 30, 3))
    body.add(Box("flank", (10, 2, 6))).at((-5, 18, 1))

    neck = body.add(Part("neck", pivot=(0, 26, -12)))
    neck.add(Box("neck", (10, 9, 10))).at((-5, 21, -20))

    head = neck.add(Part("head", pivot=(0, 29, -17)))
    head.add(Box("skull", (8, 7, 6))).at((-4, 26, -22))
    head.add(Box("muzzle", (6, 5, 5))).at((-3, 25, -27))
    head.add(Box("nose", (6, 6, 2))).at((-3, 23, -29))
    head.add(Box("nose_bridge", (4, 1, 5))).at((-2, 30, -27))
    head.add(Box("nostril_right", (1, 3, 2))).at((3, 24, -29))
    head.add(Box("nostril_left", (1, 3, 2))).at((-4, 24, -29))
    jaw = head.add(Part("jaw", pivot=(0, 25, -22)))
    jaw.add(Box("jaw", (4, 1, 5))).at((-2, 24, -27))
    jaw.add(Box("lip", (4, 1, 2))).at((-2, 23, -27))
    bell = neck.add(Part("bell", pivot=(0, 21, -18)))
    bell.add(Box("bell", (0, 7, 3))).at((0, 14, -20))
    bell.add(Box("bell_knot", (2, 2, 2))).at((-1, 19, -19))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (4, 3, 1))).at((4, 30, -18))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))
    head.add(mirror(head.add(antler())))

    for name, hip, end, height in (("front_leg", chest, "front", 19), ("hind_leg", rump, "back", 21)):
        leg = Part(f"{name}_right")
        inward = {"back": 2} if end == "front" else {"front": 2}
        box = leg.add(Box(f"{name}_right", (4, height, 4))).attach(hip, "bottom", align=["right", end], inset=1,
                                                                   offset={**inward, "left": 1})
        leg.pivot = box.point("top")
        if name == "front_leg":
            leg.add(Box("shoulder_right", (5, 8, 6))).at((3, 15, -12))
            leg.add(Box("front_hoof_right", (4, 2, 1))).at((2, 0, -12))
        else:
            leg.add(Box("thigh_right", (5, 8, 6))).at((2, 16, 7))
            leg.add(Box("hind_hoof_right", (4, 2, 1))).at((1, 0, 7))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 30, 14)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, 26, 14))

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def antler():
    """The right antler: a beam out of the skull, the main palm (stepped outline, uneven tines) and the
    smaller brow palm pointing forward."""
    part = Part("antler_right", pivot=(4, 32, -19))
    part.add(Box("beam_right", (5, 2, 2))).at((4, 31, -20))
    palm = part.add(Part("palm_right", pivot=(8, 32, -19), rotation=(0, 0, -35)))
    for name, size, corner in (
        ("palm_root", (1, 4, 4), (7, 32, -20)),    # inner side, makes the base 2 thick
        ("palm_low", (1, 3, 9), (8, 32, -21)),
        ("palm_mid", (1, 3, 13), (8, 35, -22)),
        ("palm_top", (1, 2, 12), (8, 38, -20)),
        ("tine_1", (1, 3, 1), (8, 38, -22)),
        ("tine_2", (1, 3, 1), (8, 40, -19)),
        ("tine_3", (1, 4, 1), (8, 40, -16)),
        ("tine_4", (1, 4, 1), (8, 40, -13)),
        ("tine_5", (1, 3, 1), (8, 40, -10)),
        ("tine_6", (1, 1, 3), (8, 36, -9)),        # points back
    ):
        palm.add(Box(f"{name}_right", size)).at(corner)
    brow = part.add(Part("brow_right", pivot=(8, 32, -20), rotation=(0, 0, -15)))
    for name, size, corner in (
        ("brow_stem", (1, 2, 2), (8, 32, -22)),
        ("brow_palm", (1, 3, 3), (8, 32, -25)),
        ("brow_tine_1", (1, 1, 3), (8, 32, -28)),
        ("brow_tine_2", (1, 1, 2), (8, 34, -27)),
        ("brow_tine_3", (1, 2, 1), (8, 35, -24)),
    ):
        brow.add(Box(f"{name}_right", size)).at(corner)
    return part
