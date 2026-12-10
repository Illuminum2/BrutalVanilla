"""The capybara's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the coarse reddish-brown coat (boar_bristle for the dark
coat, lynx_fur for the pale one, the same rule on each: all three have 7
shades), badger_dark for the bare dark skin: nostrils, eyes, the morrillo
(the adult male's only), the ears' insides and the feet. The pup's coat is a
step paler and fluffier: more single texels off.
Tops are lighter, undersides, the back end and joints darker; the legs and the
muzzle a step darker than the body, as on the real animal. Nothing is one flat
colour. Eyes, nostrils and the morrillo are placed by position, from the face
grid in build.py.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("badger_dark")      # 0 .. 4; the coats' ramps are 0 .. 6, dark to light

LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
EARS = ["ear_right", "ear_left"]


def coat(p, pup=False):
    base = 3.6 + pup * 0.6 + (p.y - 6) / 5                  # darker towards the belly, lighter on the back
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


def eyes(p, m, blink):
    """One dark texel each side of the skull, high and back: on the adult y 8, z -8 (build.py)."""
    eye = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.floor(p.y) == m["eye_y"]) & (np.floor(p.z) == m["eye_z"])
    if blink:
        return np.where(eye, 2.0, np.nan)       # the lid: a dark fur shade (FUR)
    return np.where(eye, 0.0, np.nan)           # SKIN


def eye_rims(p, m):
    """Around each eye: a dark fur brow above it and a lid line below and behind it."""
    side = (p.cube == "skull") & (np.abs(p.nx) > 0.5)
    y, z = np.floor(p.y) - m["eye_y"], np.floor(p.z) - m["eye_z"]
    brow = side & (y == 1) & (z == 0)
    lid = side & (((y == -1) & (z == 0)) | ((y == 0) & (z == 1)))
    return np.where(brow, 1.0, np.where(lid, 2.0, np.nan))


def mouth_corners(p, m):
    """The end of the mouth line on each side of the muzzle, at its front (adult: y 5, z -12)."""
    corner = (p.cube == "muzzle") & (np.abs(p.nx) > 0.5) & (np.floor(p.y) == m["mouth_y"]) & (np.floor(p.z) == m["muzzle_z"])
    return np.where(corner, 1.0, np.nan)


def nostrils(p, m):
    """The muzzle's front, top row: the outer two texels (x -2 and +1)."""
    hole = (p.cube == "muzzle") & (p.nz < -0.5) & (np.floor(p.y) == m["nostril_y"]) & (np.abs(p.x) > 1)
    return np.where(hole, 0.0, np.nan)


def mouth(p, m):
    """The cleft upper lip: the middle two texels of the muzzle's front, second row from the bottom."""
    lip = (p.cube == "muzzle") & (p.nz < -0.5) & (np.floor(p.y) == m["mouth_y"]) & (np.abs(p.x) < 1)
    return np.where(lip, 1.0, np.nan)


def morrillo_rule(p, m):
    """The male's scent gland: a dark bare oval on top of the muzzle, 2 wide and 2 long, at its back."""
    gland = (p.cube == "muzzle") & (p.ny > 0.5) & (np.abs(p.x) < 1) & (p.z > m["muzzle_z"] + 0.5)
    return np.where(gland, 1.4 + p.grain(5) * 0.8, np.nan)


def paint(model, m, fur="bear_fur", morrillo=True, pup=False, blink=False):
    """Paint the texture of one model (m: its measures from build.py) in one coat's ramp; with blink=True the
    same with the eyes shut."""
    FUR = ramp(fur)
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(lambda p: coat(p, pup), speckle=0.14 if pup else 0.1))   # coarse hair; the pup fluffier
    sheet.shade(FUR, lambda p: eye_rims(p, m))
    sheet.shade(FUR, lambda p: mouth_corners(p, m))
    sheet.shade(SKIN, feet, cubes=LEGS)
    sheet.shade(SKIN, break_up(ear, shift=0.6, speckle=0.03), cubes=EARS)
    if morrillo:
        sheet.shade(SKIN, lambda p: morrillo_rule(p, m))
    sheet.shade(SKIN, lambda p: nostrils(p, m))
    sheet.shade(SKIN, lambda p: mouth(p, m))
    sheet.shade(FUR if blink else SKIN, lambda p: eyes(p, m, blink))
    sheet.match_flush()                         # legs and body share a plane: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
