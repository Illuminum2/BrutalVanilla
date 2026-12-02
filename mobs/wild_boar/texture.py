"""The wild boar's texture, painted by rules in model space (docs/texturing.md).

Ramps: boar_bristle (7 shades, 0 dark .. 6 light) for the coat, boar_snout (5 shades)
for the snout's skin, boar_tusk (4 shades) for the tusks. Light from the top left;
tops lighter, bottoms and backs darker; darker towards the belly and the legs, the
lower legs nearly black as on the animal; one shade darker where boxes meet; clumped
noise for the bristles, different on the two sides. The ridge is darker with grizzled
tips and a ragged top edge of transparent texels.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

BRISTLE = ramp("boar_bristle")
SNOUT = ramp("boar_snout")
TUSK = ramp("boar_tusk")

# Skull front, from the model stage's grid: eyes at row 1 (y 9), columns 1 and 6.
EYE = """
    a0
"""
LID = """
    a3
"""
# Snout front, 4 x 4: the flat nose disc, two nostrils on the second row, darker lip below.
NOSE = """
    c3 c3 c3 c3
    c0 c2 c2 c0
    c2 c2 c2 c2
    c1 c1 c1 c1
"""
# Inner ear (front face of each ear, 2 x 3): darker towards the opening.
EAR = """
    a3 a2
    a1 a1
    a1 a2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def coat(p):
    """The bristles everywhere: orientation, height, joints."""
    base = 3.5
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4               # sides a little down
    base -= (p.nz > 0.5) * 1.0                       # backs
    base += (p.y - 10) / 8                           # lighter along the back, darker to the belly
    legs = is_(p, "leg")
    base -= legs * ((6 - p.y) / 6 * 1.5 + 0.3)       # legs darken downwards, the trotters nearly black
    base -= (p.joint < 1) & ~(legs & (p.y > 5))      # occlusion where boxes meet, not on the legs' top rows
    base += (p.noise(2.5, seed=3) > 0.8) * 1.0       # clumps of grizzled tips
    base += is_(p, "skull") * (p.ny < 0.5) * 0.3     # the face a touch paler than the flanks
    return base


def ridge(p):
    """The bristle ridge: darker than the back, its top row tipped lighter."""
    return 2.0 + (p.fy == 0) * 2.0


def tail(p):
    """A thin dark tail, its tassel at the end darkest."""
    up = p.fh - 1 - p.fy
    return 2.5 - (up <= 1) * 1.5


def snout(p):
    return 2.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)


def tusk(p):
    # Smooth ivory: no break_up, only top lighter and the root darker.
    return 2.0 + (p.ny > 0.5) - (p.y < 8) * 1.0


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BRISTLE, break_up(coat))
    sheet.shade(BRISTLE, break_up(ridge, shift=1.0), cubes="ridge")
    sheet.shade(BRISTLE, break_up(tail, shift=1.0), cubes="tail")
    sheet.shade(SNOUT, break_up(snout, shift=0.8, speckle=0.03), cubes="snout")
    sheet.shade(TUSK, tusk, cubes=["tusk_right", "tusk_left"])
    sheet.feature("snout", "north", NOSE, {"c": SNOUT})
    sheet.feature("skull", "north", LID if blink else EYE, {"a": BRISTLE}, at=(1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": BRISTLE}, mirror=True)
    sheet.clear(cubes="ridge", where=lambda p: (p.fy == 0) & (p.noise(0.7, seed=7) < 0.35))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
