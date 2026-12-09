"""The walrus (the main model: an adult bull).

Size: card 3.0 x 1.2 x 1.4 blocks -> 48 long, 19 high, 22 wide texels. A Pacific bull is 2.2 to 3.5 m
long and 800 to 1700 kg; the white rhinoceros next to it is 3.45 blocks long and 1.25 wide in our model
and heavier in life, so the walrus stays a little shorter and, with its splayed fore flippers, a little wider.
At rest it lies propped on its fore flippers, the belly 3 texels off the ground.

Part list (texels, w x h x l):
  body              chest 18x14x17 (the bull's heavy front half)
    head            neck 14x11x5 (2 inside the chest), skull 10x9x5, muzzle 10x6x3 (the whisker pad)
      jaw           jaw 8x3x5: the chin, filling the underside of the head from the whisker pad back to the neck
      tusk_right/left   tusk 2x9x2 each, hanging from the muzzle, the tips swept 10 degrees back at rest
    front_leg_right/left  leg 4x9x5 and front_flipper 5x1x9 lying on the ground, pointing forward
    body_rear       rump 16x12x14, hips 12x8x8: the hindquarters, turning at the waist
      hind_leg_right/left   leg 4x5x4
        hind_flipper_right/left   flipper 4x1x8, turned forward under the rump on land
  17 boxes (the rhinoceros has 25, the crocodile 29).

Proportion sheet (against the body length 37, chest front to hips end):
  head 10 long in front of the chest (neck, skull, muzzle) = 0.27; skull 10 wide = 0.56 of the chest's 18
  chest 18 wide, rump 16, hips 12: the body tapers to the back as the real one does
  legs: 3 texels of the fore leg show below the belly; the flippers carry the look, not the legs
  tusks 9 long, 8 of them below the muzzle; the head's top at 19, two texels above the chest

Signature features: the two long white tusks, the broad whisker pad, the thick neck and heavy front half.

Face (front, the muzzle and skull 10 wide, the neck 14 behind; top row first; E eye on the skull's
side, M muzzle, T tusk, J jaw):
  . . # # # # # # # # # # . .   y 18   skull 10 wide (y 10..19), neck 2 wider on each side behind it
  . . E # # # # # # # # E . .   y 16   eyes on the side faces, 2 texels below the top, 1 from the front
  . . M M M M M M M M M M . .   y 13   whisker pad 10 wide, 6 high
  . . M M M M M M M M M M . .   y 9
  . . . M T T M M T T M . . .   y 8    tusks 2 wide, x 2..4 and -4..-2, 4 apart (the jaw between)
  . . . . T T J J T T . . . .   y 7    the chin's lowest row, 8 wide behind the tusks, a texel below the pad
  . . . . T T . . T T . . . .   y 1    tusk tips, a texel above the ground
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures a form changes (female: shorter, thinner tusks; young: none).
TUSK = {"length": 9, "width": 2, "tilt": -10}


def front_leg():
    """The right fore flipper: a short arm and the flat hand lying on the ground, pointing forward."""
    leg = Part("front_leg_right", pivot=(9, 10, -9))
    leg.add(Box("front_leg_right", (4, 9, 5))).at((7, 1, -11))
    leg.add(Box("front_flipper_right", (5, 1, 9))).at((6, 0, -15))
    return leg


def hind_leg():
    """The right hind leg: a short shank in the hips and the flipper turned forward under the rump."""
    leg = Part("hind_leg_right", pivot=(7, 6, 17))
    leg.add(Box("hind_leg_right", (4, 5, 4))).at((5, 1, 15))
    flipper = leg.add(Part("hind_flipper_right", pivot=(7, 1, 17), rotation=(0, -15, 0)))
    flipper.add(Box("hind_flipper_right", (4, 1, 8))).at((5, 0, 10))
    return leg


def tusk(tusk_size):
    """The right tusk, from inside the muzzle down to a texel above the ground, tipped back."""
    length, width, tilt = tusk_size["length"], tusk_size["width"], tusk_size["tilt"]
    part = Part("tusk_right", pivot=(3, 9, -24), rotation=(tilt, 0, 0))
    part.add(Box("tusk_right", (width, length, 2))).at((2, 10 - length, -25))
    return part


def build(form=None):
    mob = Model("walrus")

    body = mob.add(Part("body", pivot=(0, 10, 0)))
    body.add(Box("chest", (18, 14, 17))).at((-9, 3, -16))

    head = body.add(Part("head", pivot=(0, 13, -16)))
    head.add(Box("neck", (14, 11, 5))).at((-7, 6, -19))
    head.add(Box("skull", (10, 9, 5))).at((-5, 10, -23))
    head.add(Box("muzzle", (10, 6, 3))).at((-5, 8, -26))
    # The chin: from the back of the whisker pad to a texel inside the neck, under the skull; it opens
    # about its back edge.
    jaw = head.add(Part("jaw", pivot=(0, 9, -19)))
    jaw.add(Box("jaw", (8, 3, 5))).at((-4, 7, -23))
    right_tusk = head.add(tusk(TUSK))
    head.add(mirror(right_tusk))

    right = body.add(front_leg())
    body.add(mirror(right))

    rear = body.add(Part("body_rear", pivot=(0, 10, 1)))
    rear.add(Box("rump", (16, 12, 14))).at((-8, 3, 0))
    rear.add(Box("hips", (12, 8, 8))).at((-6, 3, 13))
    right = rear.add(hind_leg())
    rear.add(mirror(right))

    mob.add_texture("walrus", texture.paint(mob))
    mob.add_texture("walrus_blink", texture.paint(mob, blink=True))
    return mob
