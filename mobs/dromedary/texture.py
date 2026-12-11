"""The dromedary's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: camel_coat (7 shades, new) for the coat; rhino_hide (7) for the bare grey skin of the foot
pads, the knee calluses and the chest pad; lynx_dark (4) for eyes, nostrils and the lip groove.
A sandy coat, darker towards the belly and on the throat's shaggy hair, the hump's top and the
muzzle and lower legs paler, as on the real animal; a darker tuft at the tail's end. Tops lighter,
bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("camel_coat")
SKIN = ramp("rhino_hide")
DARK = ramp("lynx_dark")

COATS = {None: (FUR, 0.0)}

CHEST_PAD_FRONT = -11      # the chest pad: the chest's underside behind this z, ahead of the belly
CHEST_PAD_BACK = -3
KNEE = {"front": 10, "hind": 11}   # knee heights (build.py): the calluses around them
TUFT_BELOW = 20            # the tail's tuft: its rows below this y

# Skull side (east; mirrored onto west), its two front columns (fx 5, 6), rows 0 to 3 (head-local
# y 41 to 38, the face grid in build.py): a heavy dark brow with the lashes, the eye 2 x 2 with a
# lighter back corner, paler fur under it.
EYE_SIDE = """
    f1 f1
    d0 d1
    d0 d0
    f5 f5
"""
SHUT_SIDE = """
    f1 f1
    f2 f2
    f1 f1
    f5 f5
"""
# Skull front, the outer column beside the muzzle, rows 0 to 3: the eye's front edge.
EYE = """
    f1
    d1
    d0
    f5
"""
SHUT = """
    f1
    f2
    f1
    f5
"""
# Muzzle front, 4 x 4, y 41 (top) to y 37: slit nostrils at the upper corners, the split upper
# lip's groove down the middle of the bottom row.
NOSE = """
    .. .. .. ..
    d2 .. .. d2
    d3 .. .. d3
    .. d2 d2 ..
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat(p):
    """Fur: darker towards the belly and on the throat, the hump's top, muzzle and lower legs paler."""
    base = 3.5 + light(p) + np.clip((p.y - 24) / 12, -0.8, 0.6)
    base += starts(p, "hump") * 0.3
    base += starts(p, "muzzle", "jaw") * 0.8
    base += starts(p, "front_shin", "hind_shin") * 0.7
    base -= starts(p, "neck") * (p.ny < -0.5) * 0.6          # the shaggy throat
    base -= starts(p, "tail") * (p.y < TUFT_BELOW) * 1.6        # the tail's tuft
    return np.clip(base, 0.4, 6.0)


def pad(p):
    """The broad foot pad: bare grey skin, palest at its top edge."""
    return 2.2 + light(p) * 0.6


def callus(p):
    """Bare grey calluses on the front of the knees and under the chest, where it kneels."""
    front = starts(p, "front_leg", "front_shin")
    hind = starts(p, "hind_leg", "hind_shin")
    knee = np.where(front, KNEE["front"], KNEE["hind"])
    on_knee = (front | hind) & (p.nz < -0.5) & (np.abs(p.y - knee) < 1.5)
    on_chest = starts(p, "chest") & (p.ny < -0.5) & (p.z > CHEST_PAD_FRONT) & (p.z < CHEST_PAD_BACK) & (np.abs(p.x) < 3)
    return np.where(on_knee | on_chest, 3.0 + light(p) * 0.5, np.nan)


def inner_ear(p):
    """The ear's front face inside its rim: darker."""
    inside = (p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0)
    return np.where(inside, 1.6, np.nan)


def paint(model, blink=False, form=None, coat_name=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, step = COATS[coat_name]
    sheet.shade(fur, break_up(lambda p: np.clip(coat(p) + step, 0.4, 6.0), shift=0.9, scale=4, speckle=0.03))
    sheet.shade(SKIN, break_up(callus, shift=0.6, speckle=0.0), cubes=pick("front_leg", "front_shin", "hind_leg", "hind_shin", "chest"))
    sheet.shade(SKIN, break_up(pad, shift=0.5, speckle=0.02), cubes=pick("front_pad", "hind_pad"))
    sheet.shade(fur, break_up(inner_ear, shift=0.4, speckle=0.0), cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "f": fur}, at=(0, 0), mirror=True)
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, {"d": DARK, "f": fur}, at=(5, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
