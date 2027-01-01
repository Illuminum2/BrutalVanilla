"""The goblin's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: goblin_skin (7 shades, 0 dark .. 6 light) for the skin, goblin_eye
(3 shades) for the eyes and teeth, bear_fur (7 browns) for the loincloth
and the club. Light from the top left; tops lighter, bottoms and backs
darker; darker towards the feet; one shade darker where boxes meet;
clumped noise, different on the two sides. The skull front keeps to the
skin's five darker shades, so that with the two eye colours of the face it
uses 7 colours (check warns above 7).
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("goblin_skin")
SKIN_BLACK = ramp("goblin_skin_black")   # the black coat: same rules, 6 shades
FACE_LIGHTEST = 4                        # the lightest skin shade on the skull front
EYE = ramp("goblin_eye")
BROWN = ramp("bear_fur")

# Skull front, 8 x 7, from the model stage's face grid (left half; mirrored).
# s: skin, e: eye. Brow row 1, eyes row 2 (yellow outside, dark pupil inside).
FACE = """
    .. .. .. ..
    .. s2 s1 ..
    .. e1 s0 ..
"""
FACE_BLINK = """
    .. .. .. ..
    .. s2 s1 ..
    .. s2 s2 ..
"""
# The wide mouth on row 5, columns 1-6, a tooth at columns 2 and 5.
MOUTH = """
    s0 e2 s0 s0
"""
# The right ear from the front, its tip on the left: "." cut away, o skin, i the inner ear (front only), a step darker.
EAR = """
    o o o o o o o
    . o o i i i o
    . . . o i i o
    . . . . . o o
"""
EAR_MAP = np.array([row.split() for row in EAR.split("\n") if row.strip()])

EARS = ("ear_right", "ear_left")
CLOTHED = ("loincloth",)
WOODEN = ("club_shaft", "club_end")


def is_(p, names):
    return np.isin(p.cube, list(names))


def skin(p):
    """The skin everywhere: orientation, height, joints."""
    base = 3.2
    base += (p.ny > 0.5) * 0.6                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.5               # sides
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 10) / 10                          # lighter up, darker towards the feet
    base += is_(p, ["belly"]) * 0.8                  # the lighter belly
    base -= (p.joint < 1) * 1.0                      # occlusion where boxes meet
    return base


def ear(p):
    """The letter of EAR at each texel of an ear, its tip outwards on both sides and seen from behind."""
    column = np.where((p.nz < 0) == (p.cube == "ear_right"), p.fx, p.fw - 1 - p.fx)
    return EAR_MAP[p.fy.astype(int) % len(EAR_MAP), column.astype(int) % EAR_MAP.shape[1]]


def ears(p):
    """Plain skin, the inner ear and the back a step darker: noise would break up their small outline."""
    return 3 - ((p.nz > 0) | (ear(p) == "i"))


def belt(p):
    """The lowest row round the torso and the belly, which the loincloth hangs from."""
    return (np.abs(p.ny) < 0.5) & (p.fy == p.fh - 1)


def cloth(p):
    return 2.5 - (p.nz > 0.5) * 1.0 - (p.joint < 1) * 1.0 + (p.fy == 0) * 0.5


def wood(p):
    end = is_(p, ["club_end"])
    return 3.0 + end * 0.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nz) > 0.5) * 0.5


def paint(model, blink=False, coat=None):
    """Paint the main texture (coat "black": the black skin); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    skin_ramp = SKIN_BLACK if coat == "black" else SKIN
    fit = (len(skin_ramp) - 1) / (len(SKIN) - 1)     # the rules are written for the 7-shade ramp
    darker = 0.8 if coat == "black" else 0          # the black goblin a step darker still (note 18)
    sheet.shade(skin_ramp, break_up(lambda p: skin(p) * fit - darker, shift=1.0, speckle=0.05))
    face = sheet.shades("skull", "north", skin_ramp)
    sheet.paint("skull", "north", np.minimum(face, FACE_LIGHTEST), skin_ramp)
    sheet.shade(BROWN, break_up(cloth, shift=1.0, speckle=0.04), cubes=list(CLOTHED))
    sheet.shade(BROWN, lambda p: cloth(p) - 0.5, cubes=["torso", "belly"], where=belt)
    sheet.shade(BROWN, break_up(wood, shift=1.0, speckle=0.06), cubes=list(WOODEN))
    ramps = {"s": skin_ramp, "e": EYE}
    sheet.feature("skull", "north", FACE_BLINK if blink else FACE, ramps, at=(0, 0), mirror=True)
    sheet.feature("skull", "north", MOUTH, ramps, at=(0, 5), mirror=True)
    sheet.shade(skin_ramp, lambda p: ears(p) * fit - darker + 0.5, cubes=list(EARS))
    sheet.clear(cubes=list(EARS), where=lambda p: ear(p) == ".")
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
