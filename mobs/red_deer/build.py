"""The red deer (the main model: the stag).

Size: card 2.0 x 1.4 x 0.7 blocks -> about 32 long (nose to tail), 22 high at the withers,
11 wide texels. Head, neck and antlers stand above the withers.

Part list (texels, w x h x l):
  body              chest 8x9x11, rump 8x8x10, withers 4x1x6
    neck            4x12x5, rests leaning forward 25 degrees, 3 texels out of the chest; mane 6x8x4 at the throat, its own part tilted 10 degrees further
      head          skull 6x5x6, muzzle 4x4x4; rests 15 degrees back, so the face is 10 degrees nose-down
        jaw         4x1x4 under the muzzle
        ear_right/left      plane 3x4x0 each, behind the antlers, splayed out
        antler_right/left   11 boxes of 1 texel thick: beam in three steps, brow, bez and trez
                            tines forward, a crown of three tines; tipped back and out
    front_leg_right/left   2x13x2, shoulder 3x6x4 each
    hind_leg_right/left    2x14x2, thigh 3x8x6 each
    tail            2x4x1
  22 of the boxes are the antlers, the signature feature.

Proportion sheet (against the body length 21 = chest 11 + rump 10):
  head 10 long (skull + muzzle) = 0.48; cow 6/18 = 0.33, moose 0.48: a deer's head is long
  leg 12 visible under the chest = 0.57; cow 12/18 = 0.67, but the deer's body is only 9 deep
  leg / withers height 12/22 = 0.55 (a real red deer about 0.58)
  body 8 wide and 9 deep against the cow's 12 and 10: slim
  withers 22, rump 21: the back falls a texel to the rump

Signature features: tall branching antlers, the long neck carried up, big ears, slim legs
(and the pale rump patch, a texture matter).

Face (front of the skull, 6 wide x 5 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 31   ears and antler beams above, at x 2..5 and -5..-2
  E . . . . E   y 30   eyes on the sides of the skull at y 29..30, z -13..-12
  E M M M M E   y 29   muzzle 4 wide (x -2..2), y 27..31, 4 long in front of the skull
  . M M M M .   y 28
  . M M M M .   y 27
  . J J J J .   y 26   jaw 4 wide under the muzzle
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -25   # the neck's top forward
MANE_TILT = -10   # the mane leans 10 degrees further forward than the neck (note 5)
HEAD_TILT = 15    # the head back against the neck: net 10 degrees nose-down


def build(variant=None):
    mob = Model("red_deer")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("chest", (8, 9, 11))).at((-4, 12, -10))
    body.add(Box("rump", (8, 8, 10))).at((-4, 13, 1))
    body.add(Box("withers", (4, 1, 6))).at((-2, 21, -9))

    neck = body.add(Part("neck", pivot=(0, 18, -9), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (4, 12, 5))).at((-2, 16, -13))
    mane = neck.add(Part("mane", pivot=(0, 16, -10), rotation=(MANE_TILT, 0, 0)))
    mane.add(Box("mane", (6, 8, 4))).at((-3, 15, -13))

    head = neck.add(Part("head", pivot=(0, 28, -10), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 5, 6))).at((-3, 27, -14))
    head.add(Box("muzzle", (4, 4, 4))).at((-2, 27, -18))
    jaw = head.add(Part("jaw", pivot=(0, 27, -14)))
    jaw.add(Box("jaw", (4, 1, 4))).at((-2, 26, -18))

    ear = head.add(Part("ear_right", rotation=(0, 0, -40)))
    ear_box = ear.add(Box("ear_right", (3, 4, 0))).at((2, 32, -9))
    ear.pivot = ear_box.point("left", "bottom")
    head.add(mirror(ear))
    head.add(mirror(head.add(antler())))

    for name, front, height in (("front_leg", -9, 13), ("hind_leg", 8, 14)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (2, height, 2))).at((2, 0, front))
        leg.pivot = box.point("top")
        if name == "front_leg":
            leg.add(Box("shoulder_right", (3, 6, 4))).at((2, 10, -10))
        else:
            leg.add(Box("thigh_right", (3, 8, 6))).at((2, 11, 5))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 20, 11)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, 16, 11))

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def antler():
    """The right antler, 1 texel thick: the beam rising in three steps that lean back, the brow,
    bez and trez tines pointing forward, and a crown of three tines on top; tipped back and out."""
    part = Part("antler_right", pivot=(2, 32, -11), rotation=(15, 0, -30))
    for name, size, corner in (
        ("beam_1", (1, 5, 1), (2, 32, -11)),
        ("beam_2", (1, 4, 1), (2, 37, -10)),
        ("beam_3", (1, 4, 1), (2, 41, -9)),
        ("brow", (1, 1, 4), (2, 33, -15)),
        ("brow_tip", (1, 1, 1), (2, 34, -15)),
        ("bez", (1, 1, 3), (2, 35, -13)),
        ("trez", (1, 1, 3), (2, 39, -12)),
        ("crown_1", (1, 3, 1), (2, 45, -9)),
        ("crown_2", (1, 1, 2), (2, 44, -11)),
        ("crown_2_tip", (1, 2, 1), (2, 45, -11)),
        ("crown_3", (1, 3, 1), (2, 44, -8)),
    ):
        part.add(Box(f"{name}_right", size)).at(corner)
    return part
