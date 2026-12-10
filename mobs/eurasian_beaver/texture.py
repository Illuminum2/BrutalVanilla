"""The beaver's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the coat, panda_brown for the tail, feet, nose and eyes,
bear_muzzle for the snout and the teeth.
Tops are lighter, undersides and joints darker. Nothing is one flat colour.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
MUZZLE = ramp("bear_muzzle")

# Skull front, 6 x 4, from the face grid in build.py: eyes on row 1 (y 5), outer columns.
EYE = """
    b0
"""
EYE_SHUT = """
    a1
"""
# Snout front, 4 x 2: the nose in the middle of the top row.
NOSE = """
    .. b0 b0 ..
    .. b1 b1 ..
"""
# Two teeth: the left one a shade lighter, so they read as two.
TEETH = """
    c3 c2
"""
# Front of the right ear, 2 x 2. The last texel is inside the head and is left out.
EAR = """
    a1 a2
    a1 ..
"""


def coat(p):
    base = 2.6 + (p.y - 5) / 6                  # darker towards the belly
    base += (p.ny > 0.5) * 0.8                  # tops
    base -= (p.ny < -0.5) * 1.2                 # undersides
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.5                 # where boxes meet
    return np.clip(base, 1.2, 4.6)


def snout(p):
    return 1.6 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.4


def feet(p):
    """The lowest row of each leg and the soles: dark skin."""
    return np.where(p.y < 1, 1.5 - (p.ny < -0.5) * 0.5, np.nan)


def scales(p):
    """The tail: dark skin with rows of scales, every second row shifted by one texel."""
    row = np.floor(p.z).astype(int)
    col = np.floor(p.x).astype(int)
    return 1.2 + ((row + col) % 2) * 0.9 - (p.ny < -0.5) * 0.6


def dark_coat(p):
    """The dark coat: the same shading, squeezed into the darkest shades of panda_brown."""
    return 0.5 + (coat(p) - 1.2) / 3.4 * 1.4


def paint(model, blink=False, coat_name=None):
    """Paint the texture; with blink=True the same with the eyes shut."""
    dark = coat_name == "dark"
    sheet = Sheet(model.read())
    if dark:
        sheet.shade(DARK, break_up(dark_coat, shift=1.6, speckle=0.12))
    else:
        sheet.shade(FUR, break_up(coat))
    sheet.shade(MUZZLE, break_up(snout, shift=0.8), cubes="snout")
    sheet.shade(DARK, feet, cubes=[f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")])
    sheet.shade(DARK, break_up(scales, shift=0.8), cubes="tail")
    ramps = {"a": DARK if dark else FUR, "b": DARK, "c": MUZZLE}
    sheet.feature("snout", "north", NOSE, ramps)
    sheet.feature("skull", "north", EYE_SHUT if blink else EYE, ramps, at=(0, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR, ramps, mirror=True)
    sheet.feature("teeth", "north", TEETH, ramps)
    sheet.feature("teeth", "south", TEETH, ramps)
    sheet.match_flush()                         # legs and body share a plane: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
