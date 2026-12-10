"""The spotted hyena's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (reused, no new one): marmot_fur (8 shades, 0 dark .. 7 light) for the sandy grey-buff coat,
lynx_dark (4) for the spots, the dark muzzle and face, the ear rims, the feet's toes, the black tail
brush and the eyes. Light from the top left; tops lighter, bottoms and backs darker; one shade darker
where boxes meet; clumped noise everywhere, different on the two flanks. Round dark-brown spots on
the neck, flanks, rump and legs, fewer along the back, none on the belly and the face; the short mane
along the top of the neck and shoulders a little darker; the face darkening towards the black muzzle.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("marmot_fur")
DARK = ramp("lynx_dark")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left"]
TAIL_PIVOT = (12, 8)   # y, z of the tail's pivot: the brush is what lies more than 2.5 from it

# The skull's front, from the face grid in build.py: one dark eye texel at column 1 (and 4 by the
# mirror), row 1 (y 10); a darker texel of fur under it, the face darkening down to the muzzle.
EYE = """
    d0
    f3
"""
LID = """
    f3
    f3
"""
# The muzzle's front, 4 x 3: the black nose across the top, the dark lips, the mouth line.
NOSE = """
    d1 d0 d0 d1
    d2 d1 d1 d2
    d1 d0 d0 d1
"""
# The ear's front (2 x 3, row 0 at the top): the dark rim round the paler inner ear.
EAR_INNER = """
    d2 d2
    d3 f6
    f4 f5
"""


def coat(p):
    """The sandy coat: orientation, height, joints, a soft mottling."""
    base = 4.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.3                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 9) / 8                            # lighter along the back, darker towards the feet
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base -= ((p.cube == "neck") | ((p.cube == "chest") & (p.z < -3))) & (p.ny > 0.5)   # the darker mane, a step
    base += 0.8 * (p.noise(5.0, seed=3) - 0.5)       # broad clouds about a step apart
    return base


def face(p):
    """The head: the coat, darkening from the eyes down to the muzzle."""
    return coat(p) - np.clip((11 - p.y) * 0.6, 0, 2.5) * (p.nz < -0.5) - (p.y < 8) * 0.8


def spots(p):
    """Round dark spots on the neck, flanks, rump and legs; fewer along the back, none on the belly."""
    where = np.isin(p.cube, ["chest", "rump", "neck"] + LEGS) & (p.ny > -0.5) & (p.y > 1)
    threshold = 0.66 + (p.ny > 0.5) * 0.1            # fewer on the top
    return where & (p.noise(1.3, seed=9) > threshold)


def brush(p):
    return np.hypot(p.y - TAIL_PIVOT[0], p.z - TAIL_PIVOT[1]) > 2.5


def toes(p):
    """The dark toes: the bottom row of each foot's front, at its two outer texels."""
    return np.isin(p.cube, LEGS) & (p.nz < -0.5) & (p.y < 1) & (p.fx != 1)


def paint(model, blink=False, coat_name=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, lambda p: np.clip(break_up(coat, shift=1.0)(p), 2, 7))
    sheet.shade(FUR, lambda p: np.clip(break_up(face, shift=0.8, speckle=0.0)(p), 1, 6), cubes="skull")
    sheet.shade(DARK, break_up(lambda p: 1.8 + (p.ny > 0.5) * 0.8, shift=0.6, speckle=0.0), cubes="muzzle")
    sheet.shade(DARK, break_up(lambda p: 2.2 + (p.y - 10) * 0.3, shift=0.5, speckle=0.0), where=spots)
    sheet.shade(DARK, break_up(1.2, shift=0.6, speckle=0.0), cubes="tail", where=brush)
    sheet.shade(DARK, 2, where=toes)   # a flat step: small marks
    sheet.shade(DARK, break_up(2.0, shift=0.6, speckle=0.0), cubes=EARS, faces=["up", "east", "west", "south"])
    sheet.feature("ear_right", "north", EAR_INNER, {"d": DARK, "f": FUR}, mirror=True)
    sheet.feature("skull", "north", LID if blink else EYE, {"d": DARK, "f": FUR}, at=(1, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
