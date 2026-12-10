"""The sloth's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: marmot_fur for the shaggy grey-brown coat, the brown throat and the light buff face,
lynx_cream for the claws, lynx_dark for the eye stripes, the eyes and the nose.
Tops are lighter, undersides and joints darker; the long fur hangs in vertical streaks.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("marmot_fur")       # 8 shades, 0 darkest
CREAM = ramp("lynx_cream")     # 5 shades
DARK = ramp("lynx_dark")       # 4 shades

# Skull front, 4 x 4 (build.py's face grid): the eye at column 0 of row 1, mirrored to column 3.
EYE = """
    b0
"""
EYE_SHUT = """
    b2
"""
# Muzzle front, 2 x 2: the dark nose on the top row, the pale lip below.
NOSE = """
    b0 b1
    a5 a6
"""


def coat(p):
    base = 3.6 + (p.y - 4) / 5                  # darker towards the belly and the hands
    base += (p.ny > 0.5) * 1.0                  # tops
    base -= (p.ny < -0.5) * 1.6                 # undersides
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.7                 # where boxes meet
    # the long fur hangs: on the sides, thin streaks a texel wide and two or three long, a step
    # lighter or darker (note 3: no blotches)
    side = np.abs(p.ny) < 0.5
    h = hash_noise(7, np.floor(p.x), np.floor(p.z), np.floor(p.y / 3))
    base += side * ((h > 0.75) * 1.0 - (h < 0.25) * 1.0)
    return base


def head_fur(p):
    """The crown and the sides of the head: paler than the body, the fur short."""
    return coat(p) + 1.2


def throat(p):
    """The brown throat under the head and on the chest: a darker, warmer patch."""
    return np.where((p.nz < -0.5) | (p.ny < -0.5), 2.2 + (p.y - 3) / 3, np.nan)


def face(p):
    """The light buff mask on the front of the head and the muzzle (note 2: not white)."""
    return 6.0 + (p.y - 3) / 3 - (p.joint < 1) * 0.6


def stripes(p):
    """The dark stripe through each eye, running back along the side of the head."""
    on = (p.y > 4) & (p.y < 5) & (np.abs(p.nx) > 0.5) & (p.z < -5)
    return np.where(on, 2.0, np.nan)


def claws(p):
    """Horn-coloured claws, darker at the tips; truly small and smooth, so little variation."""
    return 1.4 - (p.nz < -0.5) * 0.6 + (p.ny > 0.5) * 0.6


def paint(model, blink=False, coat_name=None):
    """Paint the texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, lambda p: np.clip(break_up(coat, shift=0.8, scale=2.0)(p), 1, 6))
    sheet.shade(FUR, lambda p: np.clip(break_up(head_fur)(p), 2, 7), cubes="skull")
    sheet.shade(FUR, lambda p: np.clip(break_up(throat, shift=1.0)(p), 1, 3), cubes="torso",
                where=lambda p: (p.z < -3.5) & (p.y < 4))
    sheet.shade(FUR, lambda p: np.clip(break_up(throat, shift=1.0)(p), 1, 3), cubes="skull",
                where=lambda p: p.ny < -0.5)
    sheet.shade(FUR, lambda p: np.clip(break_up(face, shift=1.0, speckle=0.03)(p), 5, 7),
                cubes=["skull", "muzzle"], where=lambda p: p.nz < -0.5)
    sheet.shade(DARK, stripes, cubes="skull")
    for side in ("right", "left"):
        sheet.shade(CREAM, claws, cubes=f"claws_{side}")
    ramps = {"a": FUR, "b": DARK, "c": CREAM}
    sheet.feature("skull", "north", EYE_SHUT if blink else EYE, ramps, at=(0, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE, ramps)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
