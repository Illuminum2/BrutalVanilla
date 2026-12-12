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
# Per coat: body ramp, its lift, the mane's and tail's ramp and their base step, the ramp of the
# dark points (lower legs) or None, and dapples on the flanks. All existing ramps.
COATS = {
    None: (COAT, COAT_LIFT, COAT, 1.6 + COAT_LIFT, None, False),
    "white": (ramp("badger_white"), -0.6, ramp("badger_white"), 2.6, None, False),
    "pale": (ramp("sand_cat_fur")[1:7], -0.2, ramp("squirrel_cream"), 2.2, None, False),
    "bay": (ramp("bear_fur")[1:7], -0.6, ramp("skunk_black"), 1.8, ramp("skunk_black"), False),
    "dark": (ramp("squirrel_dark"), -1.4, ramp("skunk_black"), 1.4, None, False),
    "grey": (ramp("lynx_fur_grey")[1:7], -0.4, ramp("badger_white"), 2.2, ramp("lynx_fur_grey")[:4], True),
}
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


def coat_rule(p, lift=COAT_LIFT):
    """The coat: darker towards the belly, the face a little darker."""
    base = 3.4 + lift + light(p) * 0.8 + np.clip((p.y - 18) / 10, -0.5, 0.4)   # a calm, glossy coat (note 9)
    base -= starts(p, "muzzle") * (0.5 + (p.z < -22) * 0.6)   # the coat darker towards the nose, no bare block (note 10)
    # Whole steps: break_up dithers a fraction into a 50/50 checker, which read as noise (note 9);
    # on whole steps only its clumps and a few single texels vary the coat.
    return np.round(base)


def hair(p, base=1.6 + COAT_LIFT):
    """Mane and tail: their own step (on the chestnut a step darker than the coat), lighter on top,
    streaked along the hair by the break_up's long clumps."""
    return base + light(p) * 0.7


def points(p):
    """Dark lower legs (the bay's black points, the grey's darker legs), above the hooves."""
    return np.where((p.y < 9) & (p.y >= HOOF_TOP), 1.6 + light(p) * 0.5, np.nan)


def dapples(p, lift):
    """The dapple grey's lighter rings on the flanks and quarters: a step up in clumps of the noise."""
    side = (np.abs(p.nx) > 0.5) & (p.y > 15)
    return np.where(side & (p.noise(2.5, 7) > 0.6), np.round(4.4 + lift + light(p) * 0.5), np.nan)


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
    fur, lift, mane, mane_base, dark_points, dappled = COATS[coat]
    top = len(fur) - 1
    sheet.shade(fur, lambda p: np.clip(break_up(lambda q: coat_rule(q, lift), shift=1.3, scale=5, speckle=0.01)(p), 0.0, top))
    if dappled:
        sheet.shade(fur, lambda p: np.clip(dapples(p, lift), 0.0, top), cubes=["chest", "rump", "neck"])
    if dark_points is not None:
        sheet.shade(dark_points, break_up(points, shift=0.6, speckle=0.0), cubes=pick("front_shin", "hind_shin"))
    hair_top = min(len(mane) - 1, mane_base + 1.8)
    sheet.shade(mane, lambda p: np.clip(break_up(lambda q: hair(q, mane_base), shift=0.8, scale=2, speckle=0.0)(p), 0.0, hair_top),
                cubes=["mane", "tail"])
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_shin", "hind_shin"))
    sheet.shade(DARK, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "c": fur}, at=(3, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
