"""The hippopotamus's texture, painted by rules in model space (docs/texturing.md).

Ramps: hippo_hide (7 shades, 0 dark .. 6 light) for the hide, hippo_pink (5) for the pink skin
(the lower flanks and belly, the creases, round the eyes and ears, the lips and the inside of
the mouth), boar_tusk (4) for the canines and toenails. Light from the top; darker to the belly
and feet. The body is a few whole boxes, so the real animal's shape is painted on them: the
neck folds, the crease behind the shoulder and in front of the thigh, the toes, the nostrils
on top of the muzzle, the bristle dots on the lips.

The hide is calm: small clumps of whole steps, no dither (mottled); the inside of the mouth the same (clumps).
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

HIDE = ramp("hippo_hide")
PINK = ramp("hippo_pink")
TUSK = ramp("boar_tusk")
RAMPS = {"h": HIDE, "p": PINK, "t": TUSK}

LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
EARS = ["ear_right", "ear_left"]
BUMPS = ["eye_bump_right", "eye_bump_left"]
NOSTRILS = ["nostril_right", "nostril_left"]
CANINES = ["canine_right", "canine_left"]
HEAD = ["neck", "skull", "muzzle", "jaw"] + BUMPS + NOSTRILS
TRUNK = ["barrel", "rump"]
K = 1.0          # the form's size against the adult's: heights and lengths in the rules are the adult's
YOUNG = False
OLD = False


def mottled(rule, spread=3.6, scale=2.0, speckle=0.1, seed=53):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    plain faces so get no patch of one colour, and no fine noise either."""
    def painted(p):
        at = np.stack([p.x, p.y, p.z]) / scale
        nearest, tone = np.full(at.shape[1:], np.inf), np.zeros(at.shape[1:])
        for step in product((-1, 0, 1), repeat=3):
            cell = [(np.floor(c) + s).astype(np.int64) for c, s in zip(at, step)]
            away = sum((c + hash_noise(seed + i, *cell) - a) ** 2 for i, (c, a) in enumerate(zip(cell, at)))
            tone = np.where(away < nearest, (hash_noise(seed + 3, *cell) + sum(cell) % 3) / 3, tone)    # cells side by side differ
            nearest = np.minimum(away, nearest)
        dots = p.grain(seed + 1)
        value = np.asarray(rule(p) if callable(rule) else rule, dtype=float)
        return np.floor(value + spread * (tone - 0.5) + 0.5) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return painted


def is_(p, names):
    return np.isin(p.cube, names)


def fold(p, heights, places):
    """A skin crease down the flank at z = places over y = heights (the adult's): 1 on the crease,
    0.5 on the lit lip behind it."""
    y, z = p.y / K, p.z / K
    off = z - np.interp(y, heights, places) + 0.01          # off the exact half: same on every machine
    on = (np.abs(p.nx) > 0.5) & (y > heights[0]) & (y < heights[-1])
    return on * (1.0 * (np.abs(off) < 0.6) - 0.5 * ((off >= 0.6) & (off < 1.6)))


def clumps(rule, amount, scale, seed):
    """A rule in calm clumps: shifted by coarse noise and cut to whole steps, without dither, so the
    smooth hide does not read as gravel; the body gets a few small patches a step lighter or darker."""
    def clumped(p):
        value = np.floor(rule(p) + amount * (p.noise(scale, seed) - 0.5) + 0.5)
        patch = p.noise(2, seed + 8)
        spots = value + (patch > 0.70) - (patch < 0.30)
        return np.where(is_(p, HEAD + EARS), value, np.clip(spots, np.minimum(value, 1), np.maximum(value, 4)))
    return clumped


# Skin creases on the barrel's flanks, (heights, places): behind the shoulder, in front of the thigh,
# and two short ones in the flank between them.
CREASES = (([8, 11, 15, 21], [-6, -5, -6, -8]), ([9, 12, 16, 20], [5, 6, 8, 9]))
WRINKLES = (([14, 16, 19], [-3, -2, -2]), ([10, 13, 14], [1, 2, 3]))


def hide(p):
    """The hide: lighter with height and on tops, darker under and at the joints; folds."""
    y = p.y / K
    value = 3.0 + (y - 15) / 11
    value += 0.6 * (p.ny > 0.5) - 1.2 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    trunk = is_(p, TRUNK)
    for crease in CREASES:
        value += trunk * np.where(fold(p, *crease) > 0.9, -1.4, np.where(fold(p, *crease) < -0.4, 0.4, 0))
    for wrinkle in WRINKLES if not YOUNG else ():
        value -= 0.9 * trunk * (fold(p, *wrinkle) > 0.9)
    # The neck: one fold round it behind the jaw, broken near the top.
    value -= 0.9 * is_(p, ["neck"]) * (np.floor(p.z) == (-10 if YOUNG else -20)) * (y < 18)
    # Legs: a wrinkle at the wrist, a darker foot.
    leg = is_(p, LEGS)
    value -= 0.8 * leg * (np.floor(p.y) == round(4 * K)) * (p.noise(3, 8) > 0.4)
    value -= 0.8 * leg * (p.y < 2 * K)
    value += 0.6 * is_(p, ["jaw"])              # not darker than the lip above it: the mouth line reads
    # The muzzle: the mouth line runs on along its sides; a few bristle dots on the lips, by hand.
    muzzle = is_(p, ["muzzle"])
    side = np.abs(p.nx) > 0.5
    value -= 0.9 * muzzle * side * (p.fy == p.fh - 1)
    if not YOUNG:
        z, x = np.floor(p.z), np.floor(np.abs(p.x))
        dots = side & np.isin(100 * np.floor(p.y) - z, [1331, 1528, 1329])            # (y, z): (13, -31), (15, -28), (13, -29)
        dots |= (p.ny > 0.5) & ((x == 1) & (z == -29) | (x == 4) & (z == -27))
        value -= 0.8 * muzzle * dots
    return np.clip(value, 1.6, 4.2)


def pink(p):
    """Where the hide turns pink: the belly underneath, and in patches (not a band, note 3) low
    on the flanks, more of them the lower they are; under the
    jaw. Coarse noise, so the patches clump."""
    patch = p.noise(3, 41)
    side = np.abs(p.nx) > 0.5
    inner = p.nx * p.x < 0
    more = 0.09 if YOUNG else 0.0                     # the calf is pinker
    body = is_(p, TRUNK) & ((p.ny < -0.5) | side & (patch > 0.70 - more + (p.y / K - 7) / 9))
    throat = is_(p, ["neck", "jaw"]) & (p.ny < -0.5)
    inner_leg = is_(p, LEGS) & inner & (p.y > 5 * K) & (p.noise(3, 44) > 0.7 - more)
    return body | throat | inner_leg          # no pink at the mouth corners (note 7)


# The old bull's fight scars: strokes (front z, top y, texels down and back), drawn by hand for each
# side; tusk slashes come in pairs.
SCARS = {1: ((-13, 21, 4), (-11, 21, 3), (-2, 17, 5), (3, 21, 3), (13, 18, 4), (15, 18, 2), (-19, 17, 3)),
         -1: ((-12, 18, 5), (-3, 22, 3), (-1, 22, 4), (4, 15, 3), (12, 21, 4), (-18, 19, 3))}


def scar(p):
    """The old bull's fight scars: pale strokes slanting down and back over flanks, shoulders and neck."""
    z, y = np.floor(p.z), np.floor(p.y)
    on = np.zeros(p.y.shape, dtype=bool)
    for side, strokes in SCARS.items():
        for z0, y0, length in strokes:
            step = y0 - y
            on |= (p.nx * side > 0.5) & (step >= 0) & (step < length) & (z == z0 + np.floor(step / 2))
    return on & is_(p, TRUNK + ["neck"])


def pink_value(p):
    value = 1.7 + 0.2 * (p.y / K - 7) - 0.8 * ((p.ny < -0.5) | (p.joint < 1))
    return value


def eye(blink, g):
    """The eye at the front outer corner of each bump, seen from the side and from the front
    (note 5): dark on the side's front texels and the front's outer texel, the lid lighter behind
    and inside it, a pink rim under the eye where the bump is 2 high."""
    rim, top = g["eye_rows"]
    def rule(p):
        side = (np.abs(p.nx) > 0.5) & (p.nx * p.x > 0)     # the outer side only: no eye facing the other
        front = p.nz < -0.5
        row, z, x = np.floor(p.y), np.floor(p.z), np.abs(p.x)
        out = np.full(p.y.shape, np.nan)
        if rim is not None:
            near = side & (z <= g["eye_z"] + 1) | front & (x > g["eye_x"] - 1)
            out = np.where(near & (row == rim), 1.5, out)                      # the pink rim under the eye
        if blink:
            out = np.where((side | front) & (row == top), 2.0, out)
        else:
            dark = side & (z <= g["eye_z"]) | front & (x > g["eye_x"])
            lid = side & (z == g["eye_z"] + 1) | front & (x > g["eye_x"] - 1) & (x < g["eye_x"])
            out = np.where((row == top) & dark, 0.0, out)
            out = np.where((row == top) & lid, 3.0, out)
        return out
    return rule


# Top of each nostril pad, 3 x 3, the last row its front edge: a slit slanting inwards to the front.
NOSTRIL = """
    h4 h4 h4
    h4 h0 h4
    h0 h1 h4
"""
# The front of the muzzle, 14 x 6: plain hide over the mouth line, one shade darker and even, so
# the shut mouth reads as a line across one head, not a seam to a second box.
MUZZLE_FRONT = """
    .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    h2 h2 h2 h2 h2 h2 h2 h2 h2 h2 h2 h2 h2 h2
"""
# The bottom row of each leg's front: four toes with pale nails, 6 wide.
TOES = "t1 t2 h1 t2 t1 h1"
# Inside each ear (its front face, 2 x 2).
EAR = """
    h2 p1
    p2 p1
"""
# The calf's: a muzzle 8 wide, 3 long and 4 high, soft and short; legs 4 wide; ears 1 x 2.
CALF_MUZZLE_TOP = """
    .. h4 h4 .. .. h4 h4 ..
    .. h4 h1 .. .. h1 h4 ..
    .. .. .. .. .. .. .. ..
"""
CALF_MUZZLE_FRONT = """
    .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. ..
    h2 h2 h2 h2 h2 h2 h2 h2
"""
CALF_EAR = """
    p1
    p2
"""
# Per form: the eye's rows (rim, eye) and its front z and outer x, the inside
# of the mouth's half width behind the muzzle, the templates and where the toes sit.
GEOMETRY = {
    "adult": dict(k=1.0, eye_rows=(19, 20), eye_z=-25, eye_x=5, lip_x=5, top=None,
                  front=MUZZLE_FRONT, ear=EAR, toes=(TOES, (0, 11))),
    "young": dict(k=0.55, eye_rows=(None, 11), eye_z=-14, eye_x=3, lip_x=2, top=(CALF_MUZZLE_TOP, (0, 0)),
                  front=CALF_MUZZLE_FRONT, ear=CALF_EAR, toes=("t1 h1 t1 h1", (0, 6))),
}


def paint(model, blink=False, form=None):
    """Paint the texture of the main model or a form; with blink=True the same with the eyes shut."""
    global K, YOUNG, OLD
    g = GEOMETRY["young" if form == "young" else "adult"]
    K, YOUNG, OLD = g["k"], form == "young", form == "old"
    sheet = Sheet(model.read())
    sheet.shade(HIDE, mottled(hide, spread=3.1, scale=3.0, speckle=0.04))
    sheet.shade(PINK, lambda p: np.clip(mottled(pink_value, scale=2.6, speckle=0.04, seed=5)(p), 0, 2), where=pink)      # dull: no bright band on the flanks
    if OLD:
        sheet.shade(PINK, lambda p: 3.2 + 0 * p.y, where=scar)
    # The inside of the mouth, seen when the jaw opens: the underside of muzzle and skull, the jaw's
    # top back to the hinge. Its outer texels behind the muzzle show with the mouth shut: hide (note 8).
    inside = lambda p: is_(p, ["muzzle"]) | (np.abs(p.x) < g["lip_x"]) | (p.z < g["eye_z"] - 1) & (np.abs(p.x) < g["lip_x"] + 1)
    sheet.shade(PINK, clumps(lambda p: 1.4 + 0 * p.y, 0.9, 4, 3), cubes=["muzzle", "skull"], faces="down", where=inside)
    sheet.shade(PINK, clumps(lambda p: 2.2 - 0.9 * (p.z > g["eye_z"]), 0.9, 4, 5), cubes=["jaw"], faces="up", where=inside)
    if not YOUNG:                       # the calf has no tusks yet
        # The short front teeth, two in each jaw, and the upper canines' stumps.
        sheet.shade(TUSK, lambda p: 2.0 + 0 * p.y, cubes=["jaw"], faces="up",
                    where=lambda p: (np.abs(p.x) > 1) & (np.abs(p.x) < 2) & (p.z < -29))
        sheet.shade(TUSK, lambda p: 1.0 + 0 * p.y, cubes=["muzzle"], faces="down",
                    where=lambda p: (p.z < -30) & (np.abs(p.x) > 1) & (np.abs(p.x) < 3))
        sheet.shade(TUSK, break_up(lambda p: 1.8 + 0.8 * (p.y > 14.5) + 0 * p.y, shift=0.4, speckle=0.0), cubes=CANINES)
    rim, top = g["eye_rows"]
    if rim is not None:
        sheet.shade(PINK, eye(blink, g), cubes=BUMPS, where=lambda p: np.floor(p.y) == rim)
    sheet.shade(HIDE, eye(blink, g), cubes=BUMPS, where=lambda p: np.floor(p.y) == top)
    if g["top"]:
        template, at = g["top"]
        sheet.feature("muzzle", "up", template, RAMPS, at=at)
    else:
        sheet.feature("nostril_right", "up", NOSTRIL, RAMPS, mirror=True)
    sheet.feature("muzzle", "north", g["front"], RAMPS)
    sheet.feature("ear_right", "north", g["ear"], RAMPS, mirror=True)
    toes, at = g["toes"]
    for leg in LEGS:
        sheet.feature(leg, "north", toes, RAMPS, at=at)
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
