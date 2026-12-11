"""The horse's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: red_deer_coat (6 shades) for the chestnut coat, its mane and tail a step darker and
streaked; badger_dark (4) for the hooves, the eyes, the nostrils and lips and the inner ears. Tops lighter, bottoms and backs darker, one shade darker where boxes meet, the
lower legs a little darker, as on a chestnut. No markings: vanilla's blaze and socks are the game's
overlay layer (behaviour.md).
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("red_deer_coat")[:6]
COAT_LIFT = -0.8  # the deep chestnut, a step darker (note 11, option C)
DARK = ramp("badger_dark")[:4]

HOOF_TOP = 1.6   # the hoof: the lowest row and a half of each shin

# Skull side (east face, 7 wide: the front is the right-hand column), at (3, 1): the eye 2 wide, dark
# with a lighter back corner, 1 below the skull's top and 2 behind its front (the face grid).
EYE = """
    d2 d0
"""
SHUT = """
    c1 c1
"""
# Muzzle front, 4 wide x 5 high, top row first: the nostrils on the top corners, the dark lips at the
# bottom corners only (a full line reads as a bar).
NOSE = """
    .. .. .. ..
    d0 .. .. d0
    .. .. .. ..
    .. .. .. ..
    d2 .. .. d2
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat_rule(p, lift=0.0):
    """Chestnut: darker towards the belly and down the legs, the face a little darker."""
    base = 3.4 + COAT_LIFT + lift + light(p) * 0.8 + np.clip((p.y - 18) / 10, -0.5, 0.4)   # a calm, glossy coat (note 9)
    base -= starts(p, "muzzle") * (0.5 + (p.z < -22) * 0.6)   # the coat darker towards the nose, no bare block (note 10)
    # Whole steps: break_up dithers a fraction into a 50/50 checker, which read as noise (note 9);
    # on whole steps only its clumps and a few single texels vary the coat.
    return np.round(base)


def hair(p, lift=0.0):
    """Mane and tail: a step darker than the coat, lighter on top, streaked along the hair by the
    break_up's long clumps."""
    return 1.6 + COAT_LIFT + lift + light(p) * 0.7


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.5, np.nan)


def inner_ear(p):
    """The ear's front face inside a coat rim."""
    front = p.nz < -0.5
    rim = (p.fx == 0) | (p.fx == p.fw - 1) | (p.fy == 0)
    return np.where(front & ~rim, 1.0, np.nan)


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    # A 6x6 one-colour block on the rump's side is wanted: a horse's coat is short and glossy, and the
    # contributor asked for a calmer coat after the speckled one (notes 9-11).
    sheet.shade(COAT, lambda p: np.clip(break_up(coat_rule, shift=1.3, scale=5, speckle=0.01)(p), 0.0, 5.0))
    sheet.shade(COAT, lambda p: np.clip(break_up(hair, shift=0.8, scale=2, speckle=0.0)(p), 0.0, 2.6),
                cubes=["mane", "tail"])
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_shin", "hind_shin"))
    sheet.shade(DARK, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "c": COAT}, at=(3, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
