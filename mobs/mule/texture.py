"""The mule's texture, painted by rules in model space (docs/mobs/texturing.md). Started from the
horse's texture script (mob/horse).

Ramps: red_deer_coat (its 5 darkest shades) for the dark reddish brown (bay-brown) coat, the mane
and tail darker and the lower legs darkening towards the hooves; bear_muzzle (4) for the pale tan
"mealy" points: the front of the muzzle, a ring under and before the eye, the belly and the inside
of the ears; badger_dark (4) for the hooves, the eyes, the nostrils and the ear tips. Tops lighter,
bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("red_deer_coat")[:5]
PALE = ramp("bear_muzzle")[:4]
DARK = ramp("badger_dark")[:4]

HOOF_TOP = 1.6     # the hoof: the lowest row and a half of each shin
LEG_DARK = 10      # below this height the legs darken towards the hooves, as on a bay
MUZZLE_PALE = -21  # the muzzle in front of this z (at rest) is the pale tan nose

# Skull side (east face, 7 wide: the front is the right-hand column), at (3, 1): the eye 2 wide, dark
# with a lighter back corner, 1 below the skull's top and 2 behind its front (the face grid), a pale
# ring before and under it.
EYE = """
    d2 d0 p1
    p1 p1 p1
"""
SHUT = """
    c1 c1 p1
    p1 p1 p1
"""
# Muzzle front, 4 wide x 5 high, top row first: one nostril on each side, a slit 2 tall in the outer
# column, dark at its bottom; no lip marks (four dots read as a face, note 5).
NOSE = """
    .. .. .. ..
    d3 .. .. d3
    d1 .. .. d1
    .. .. .. ..
    .. .. .. ..
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat_rule(p):
    """Bay-brown: darker towards the belly and down the legs to near black above the hooves."""
    base = 1.8 + light(p) * 0.8 + np.clip((p.y - 18) / 10, -0.5, 0.4)
    base -= np.clip((LEG_DARK - p.y) / 4, 0, 2.2)
    return np.round(base)


def hair(p):
    """Mane and tail: the coat's darkest shades, lighter on top, streaked by break_up's clumps."""
    return 0.9 + light(p) * 0.6


def pale(p):
    """The mealy points: the front of the muzzle and the belly (the chest's and rump's undersides)."""
    nose = starts(p, "muzzle") & (p.z < MUZZLE_PALE)
    belly = starts(p, "chest", "rump") & (p.ny < -0.5)
    return np.where(nose, 2.0 + light(p) * 0.6, np.where(belly, 1.0, np.nan))


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.5, np.nan)


def ear(p):
    """The ear's front face pale inside a coat rim; the top two rows dark, as the tips are."""
    tip = p.fy < 2
    front = p.nz < -0.5
    rim = (p.fx == 0) | (p.fx == p.fw - 1)
    return np.where(tip, 0.0, np.where(front & ~rim, 1.0, np.nan)), tip


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    sheet.shade(COAT, lambda p: np.clip(break_up(coat_rule, shift=0.9, scale=5, speckle=0.01)(p), 0.0, 4.0))
    sheet.shade(COAT, lambda p: np.clip(break_up(hair, shift=0.8, scale=2, speckle=0.0)(p), 0.0, 2.0),
                cubes=["mane", "tail", "tail_hair"])
    sheet.shade(PALE, break_up(pale, shift=0.6, scale=2, speckle=0.0), cubes=pick("muzzle", "chest", "rump"))
    sheet.shade(PALE, lambda p: np.where(~ear(p)[1], ear(p)[0], np.nan), cubes=pick("ear"))
    sheet.shade(DARK, lambda p: np.where(ear(p)[1], 1.0 + (p.ny > 0.5), np.nan), cubes=pick("ear"))
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_shin", "hind_shin"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "c": COAT, "p": PALE}, at=(3, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
