"""The goblin's texture, painted by rules in model space (docs/texturing.md).

Ramps: goblin_skin (7 shades, 0 dark .. 6 light) for the skin, goblin_eye
(3 shades) for the eyes and teeth, bear_fur (7 browns) for the loincloth
and the club. Light from the top left; tops lighter, bottoms and backs
darker; darker towards the feet; one shade darker where boxes meet;
clumped noise, different on the two sides. The skull front uses 8 colours
(check warns above 7): 6 skin shades plus the two eye colours of the face.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("goblin_skin")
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
# Ears' front faces: the inner ear a step darker.
EAR = """
    .. .. .. .. ..
    .. s2 s2 s2 ..
    .. .. s2 s2 ..
    .. .. .. .. ..
"""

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


def cloth(p):
    return 2.5 - (p.nz > 0.5) * 1.0 - (p.joint < 1) * 1.0 + (p.fy == 0) * 0.5


def wood(p):
    end = is_(p, ["club_end"])
    return 3.0 + end * 0.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nz) > 0.5) * 0.5


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(SKIN, break_up(skin, shift=1.0, speckle=0.05))
    sheet.shade(BROWN, break_up(cloth, shift=1.0, speckle=0.04), cubes=list(CLOTHED))
    sheet.shade(BROWN, break_up(wood, shift=1.0, speckle=0.06), cubes=list(WOODEN))
    ramps = {"s": SKIN, "e": EYE}
    sheet.feature("skull", "north", FACE_BLINK if blink else FACE, ramps, at=(0, 0), mirror=True)
    sheet.feature("skull", "north", MOUTH, ramps, at=(0, 5), mirror=True)
    sheet.feature("ear_right", "north", EAR, ramps, mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
