"""The Alpine ibex (the main model: the male).

Size: card 1.4 x 1.0 x 0.5 blocks -> about 22 long, 16 high at the back, 8 wide texels.
The head and the horns stand above the back.

Part list (texels, w x h x l):
  body              chest 8x10x8, rump 8x8x6
    neck            base 6x6x6 (thick, as the male's), throat 4x4x5 above it
      head          skull 6x6x5, muzzle 4x3x3
        jaw         4x1x3 under the muzzle, for chewing
          beard     plane 0x3x2 hanging under the jaw
        horn_right/left  5 boxes each in steps: 2x4x3, 2x3x3, 2x2x4, 2x2x3, tip 1x2x2
        ear_right/left   3x2x1 each, sideways under the horns
    front_leg_right/left  3x9x3 each
    hind_leg_right/left   3x9x3 each
    tail            2x3x1
  25 boxes, 10 of them the horns, the signature feature.

Proportion sheet (against the body length 14 = chest 8 + rump 6):
  head 8 long (skull + muzzle) = 0.57; vanilla heads are large against the body
  leg 7 visible under the chest, 8 under the rump = 0.5 to 0.57; cow 12/18 = 0.67: sturdier
  chest top 17, rump top 16: a low shoulder; skull y 18..24: the head carried above the back
  horns: top y 31, back end z 1, the middle of the body (z -6..8)

Signature features: the two long stepped horns, the thick neck, the short sturdy legs.

Face (front of the skull, 6 wide x 6 high, top row first; H horn base behind, E eye, M muzzle, J jaw):
  H H . . H H   y 23   horn bases at x 1..3 and -3..-1
  . . . . . .   y 22
  E M M M M E   y 21   eyes at x 2 and -3 (columns 5 and 0); muzzle 4 wide, y 19..21, 3 long
  . M M M M .   y 20
  . M M M M .   y 19   nostrils on the muzzle's front at y 20
  . J J J J .   y 18
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("ibex")

    body = mob.add(Part("body", pivot=(0, 12, 1)))
    body.add(Box("chest", (8, 10, 8))).at((-4, 7, -6))
    body.add(Box("rump", (8, 8, 6))).at((-4, 8, 2))

    neck = body.add(Part("neck", pivot=(0, 14, -4)))
    neck.add(Box("neck", (6, 6, 6))).at((-3, 12, -9))
    neck.add(Box("throat", (4, 4, 5))).at((-2, 17, -9))

    head = neck.add(Part("head", pivot=(0, 20, -7)))
    head.add(Box("skull", (6, 6, 5))).at((-3, 18, -11))
    head.add(Box("muzzle", (4, 3, 3))).at((-2, 19, -14))
    jaw = head.add(Part("jaw", pivot=(0, 19, -11)))
    jaw.add(Box("jaw", (4, 1, 3))).at((-2, 18, -14))
    beard = jaw.add(Part("beard", pivot=(0, 18, -12)))
    beard.add(Box("beard", (0, 3, 2))).at((0, 15, -13))

    horn = head.add(Part("horn_right", pivot=(2, 24, -9), rotation=(0, 0, -12)))
    # Steps of the curve, from the skull up and back; they touch without overlapping.
    for i, (size, corner) in enumerate((
        ((2, 4, 3), (1, 23, -11)),
        ((2, 3, 3), (1, 27, -10)),
        ((2, 2, 4), (1, 29, -7)),
        ((2, 2, 3), (1, 28, -3)),
        ((1, 2, 2), (2, 26, -1)),
    ), 1):
        horn.add(Box(f"horn_{i}_right", size)).at(corner)
    head.add(mirror(horn))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).at((3, 20, -8))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides and one texel in from its ends; 3 wide and deep, so the pivot
    # sits half a texel off the middle to stay on whole texels.
    for name, z in (("front_leg", -5), ("hind_leg", 4)):
        leg = Part(f"{name}_right", pivot=(2, 9, z + 1))
        leg.add(Box(f"{name}_right", (3, 9, 3))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 16, 8)))
    tail.add(Box("tail", (2, 3, 1))).at((-1, 13, 8))

    mob.add_texture("ibex", texture.paint(mob))
    mob.add_texture("ibex_blink", texture.paint(mob, blink=True))
    return mob
