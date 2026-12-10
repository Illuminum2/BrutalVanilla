"""The saiga antelope (the main model: the adult male).

Size: real head and body 1.0-1.4 m, shoulder 0.61-0.81 m (Wikipedia). Card 1.3 x 0.75 x 0.4 blocks
-> about 21 long (head and body, without the tail), 12 high at the back, 6 wide texels. Smaller than
the ibex in life (shoulder about 0.9 m; our ibex is 17 high at the back), so lower here too.

Part list (texels, w x h x l):
  body              chest 6x6x6, rump 6x5x6 (a deeper chest, the back level at y 12)
    neck            4x5x5, short and thick, carried forward with the head low
      head          skull 4x5x4
        nose        4x3x2, the swollen nose in front of the skull, hanging a little
        horn_right/left   2 boxes each: base 1x3x1, tip 1x3x1 overlapping it by 1 (a lyre: out and back, then the tip in)
        jaw         2x1x2 under the nose, for chewing; the nostrils on its underside
        ear_right/left    2x2x1 each, at the top corners of the skull
    front_leg_right/left  2x8x2 each
    hind_leg_right/left   2x9x2 each
    tail            2x3x1, short, hanging
  17 boxes (the ibex has 25, 10 of them horns).

Proportion sheet (against the body length 12 = chest 6 + rump 6):
  head 6 long (skull 4 + nose 2) = 0.5; vanilla heads are large against the body (cow 8/18 = 0.44)
  leg 6 visible under the chest, 7 under the rump = 0.5 to 0.58 (the real leg is about half the shoulder height); slimmer than the ibex (3x3): 2x2
  back y 12 (0.75 block); skull top y 15, nose y 10..13: the head carried low, about at back height
  head and body z -14..7 = 21 texels = 1.31 blocks (real up to 1.4 m)

Signature features: the swollen hanging nose (a box and a part of its own), the pale lyre horns,
the slim legs under a barrel body.

Face (front of the skull, 4 wide x 5 high, and the nose in front of it; top row first;
H horn base, E eye on the skull's side, N nose, J jaw):
  H . . H     y 14   horn bases at x 1 and -2 (one texel each), z -10
  E . . E     y 13   eyes on the skull's sides at y 13, z -10 (the skull's front two texels)
  N N N N     y 12   nose 4 wide, y 10..13, 2 long in front of the skull
  N N N N     y 11
  N N N N     y 10
  . J J .     y 9    jaw 2 wide under the nose; the nostrils on its underside's front row, x -1 and 0
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

BACK = 12            # top of the body, texels
CHEST = (6, 6, 6)    # w x h x l
RUMP = (6, 5, 6)
FRONT_LEG = (2, 8, 2)
HIND_LEG = (2, 9, 2)
NOSE = (4, 3, 2)     # w x h x l; note 2: smaller than the first 4x4x3
# The horn: base and tip, and their rest angles (pitch back, roll out); the female and young leave it out.
HORN_BASE, HORN_TIP = (1, 3, 1), (1, 3, 1)
HORN_TILT, HORN_SPREAD, TIP_BEND = 12, 10, -24


def build(form=None):
    """The main model (the adult male). Forms come after the animation stage."""
    mob = Model("saiga_antelope")

    body = mob.add(Part("body", pivot=(0, 9, 1)))
    chest = body.add(Box("chest", CHEST)).at((-3, BACK - CHEST[1], -5))
    body.add(Box("rump", RUMP)).at((-3, BACK - RUMP[1], 1))

    neck = body.add(Part("neck", pivot=(0, 10, -5)))
    neck.add(Box("neck", (4, 5, 5))).at((-2, 8, -9))

    head = neck.add(Part("head", pivot=(0, 12, -8)))
    skull = head.add(Box("skull", (4, 5, 4))).at((-2, 10, -12))

    nose = head.add(Part("nose", pivot=(0, 13, -12)))
    nose.add(Box("nose", NOSE)).at((-2, 13 - NOSE[1], -12 - NOSE[2]))

    jaw = head.add(Part("jaw", pivot=(0, 13 - NOSE[1], -12)))
    jaw.add(Box("jaw", (2, 1, 2))).at((-1, 12 - NOSE[1], -14))


    if form is None:
        horn = head.add(Part("horn_right", pivot=(1, 15, -10), rotation=(HORN_TILT, 0, -HORN_SPREAD)))
        horn.add(Box("horn_base_right", HORN_BASE)).at((1, 15, -10))
        tip = horn.add(Part("horn_tip_right", pivot=(1, 18, -10), rotation=(TIP_BEND, 0, 2 * HORN_SPREAD)))
        tip.add(Box("horn_tip_right", HORN_TIP)).at((1, 17, -10))   # 1 texel into the base
        head.add(mirror(horn))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).at((2, 13, -9))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides, one texel in from its ends; the tops sunk 2 texels into the body.
    for name, size, z in (("front_leg", FRONT_LEG, -4), ("hind_leg", HIND_LEG, 4)):
        leg = Part(f"{name}_right", pivot=(2, size[1], z + 1))
        leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, BACK, 7)))
    tail.add(Box("tail", (2, 3, 1))).at((-1, BACK - 3, 7))

    name = "saiga_antelope" if form is None else f"saiga_antelope_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
