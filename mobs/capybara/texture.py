"""The capybara's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the coarse reddish-brown coat, badger_dark for the bare
dark skin: nostrils, eyes, the morrillo, the ears' insides and the feet.
Tops are lighter, undersides, the back end and joints darker; the legs and the
muzzle a step darker than the body, as on the real animal. Nothing is one flat
colour. Eyes, nostrils and the morrillo are placed by position, from the face
grid in build.py.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")          # 0 .. 6, dark to light
SKIN = ramp("badger_dark")      # 0 .. 4

LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
EARS = ["ear_right", "ear_left"]


def coat(p):
    base = 3.6 + (p.y - 6) / 5                  # darker towards the belly, lighter on the back
    base += (p.ny > 0.5) * 0.8                  # tops
    base -= (p.ny < -0.5) * 1.2                 # undersides
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.6                 # where boxes meet
    legs = np.char.find(p.cube, "leg") >= 0
    base -= legs * (0.5 + (p.y < 2) * 0.6)      # the legs are darker than the body, darkest near the feet
    muzzle = p.cube == "muzzle"
    base -= muzzle * 0.7                        # the muzzle's short hair is darker
    return np.clip(base, 1.2, 5.2)


def feet(p):
    """The lowest row of each leg and the soles: dark skin, the webbed toes a shade apart;
    on the front of each foot the short hoof-like nails, the darkest shade."""
    toes = (np.floor(p.x) + np.floor(p.z)) % 2
    nails = (p.nz < -0.5) & (toes == 0)
    return np.where(p.y < 1, np.where(nails, 0.0, 1.6 + toes * 0.9 - (p.ny < -0.5) * 1.0), np.nan)


def ear(p):
    """The ears: almost bare, dark; their fronts darker inside, a lighter rim on top."""
    return 2.6 + (p.ny > 0.5) * 1.4 - (p.nz < -0.5) * (p.y < 11) * 1.4


def eyes(p, blink):
    """One dark texel each side of the skull, high and back: y 8, z -8 (build.py)."""
    eye = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.floor(p.y) == 8) & (np.floor(p.z) == -8)
    if blink:
        return np.where(eye, 2.0, np.nan)       # the lid: a dark fur shade (FUR)
    return np.where(eye, 0.0, np.nan)           # SKIN


def eye_rims(p):
    """Around each eye: a dark fur brow above it (y 9) and a lid line below and behind it."""
    side = (p.cube == "skull") & (np.abs(p.nx) > 0.5)
    y, z = np.floor(p.y), np.floor(p.z)
    brow = side & (y == 9) & (z == -8)
    lid = side & (((y == 7) & (z == -8)) | ((y == 8) & (z == -7)))
    return np.where(brow, 1.0, np.where(lid, 2.0, np.nan))


def mouth_corners(p):
    """The end of the mouth line on each side of the muzzle, at its front: y 5, z -12."""
    corner = (p.cube == "muzzle") & (np.abs(p.nx) > 0.5) & (np.floor(p.y) == 5) & (np.floor(p.z) == -12)
    return np.where(corner, 1.0, np.nan)


def nostrils(p):
    """The muzzle's front, top row: the outer two texels (x -2 and +1)."""
    hole = (p.cube == "muzzle") & (p.nz < -0.5) & (np.floor(p.y) == 8) & (np.abs(p.x) > 1)
    return np.where(hole, 0.0, np.nan)


def mouth(p):
    """The cleft upper lip: the middle two texels of the muzzle's front, second row from the bottom."""
    lip = (p.cube == "muzzle") & (p.nz < -0.5) & (np.floor(p.y) == 5) & (np.abs(p.x) < 1)
    return np.where(lip, 1.0, np.nan)


def morrillo(p):
    """The male's scent gland: a dark bare oval on top of the muzzle, 2 wide and 2 long."""
    gland = (p.cube == "muzzle") & (p.ny > 0.5) & (np.abs(p.x) < 1) & (p.z > -11.5)
    return np.where(gland, 1.4 + p.grain(5) * 0.8, np.nan)


def paint(model, blink=False):
    """Paint the texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(coat, speckle=0.1))   # coarse hair: more single texels off
    sheet.shade(FUR, eye_rims)
    sheet.shade(FUR, mouth_corners)
    sheet.shade(SKIN, feet, cubes=LEGS)
    sheet.shade(SKIN, break_up(ear, shift=0.6, speckle=0.03), cubes=EARS)
    sheet.shade(SKIN, morrillo)
    sheet.shade(SKIN, nostrils)
    sheet.shade(SKIN, mouth)
    sheet.shade(FUR if blink else SKIN, lambda p: eyes(p, blink))
    sheet.match_flush()                         # legs and body share a plane: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
