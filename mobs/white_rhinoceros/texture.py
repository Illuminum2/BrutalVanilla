"""The rhinoceros's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: rhino_hide (7 shades, 0 dark .. 6 light) for the hide (rhino_hide_old on the old form), boar_tusk (4) for the horns and
toenails, boar_bristle for the eyes, nostrils, ear openings, ear tips and tail tuft. Light
from the top; darker to the belly and feet. The body is a few whole boxes, so the shape of the
real animal is painted on them: the skin folds behind the shoulder and in front of the thigh,
the creases round the neck, the wrinkled knees and ankles, the toenails.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

HIDE = ramp("rhino_hide")
HORN = ramp("boar_tusk")
DARK = ramp("boar_bristle")
OLD_HIDE = ramp("rhino_hide_old")     # the old form: greyer
RAMPS = {"h": HIDE, "t": HORN, "d": DARK}

HORNS = ["horn_1", "horn_2", "rear_horn"]
LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
EARS = ["ear_right", "ear_left"]
NECK = ["neck"]

# The eye, by its place on the skull's sides before the tilt (notes 6 and 7): (z, y) of a texel's front bottom corner -> shade. Front is the lower z.
EYE = {
    (-27, 20): "d4", (-26, 20): "d0",                       # 2 x 2, the glint in front, a brown sheen (a hide shade there reads as a notch)
    (-27, 19): "d0", (-26, 19): "d0",
}
SHUT = {(-27, 20): "h2", (-26, 20): "h2", (-27, 19): "h0", (-26, 19): "h0"}   # the lid over the whole eye, above a dark lash line
AROUND = {
    (-26, 21): "h1", (-25, 21): "h2", (-25, 20): "h2",      # the heavy lid and the crease behind it
    (-28, 20): "h2", (-28, 19): "h3",
    (-27, 18): "h2", (-28, 18): "h4",                       # the fold under it
}
# The muzzle's front, 10 x 8: nostrils at the outer corners, the mouth line, the lower lip.
LIPS = """
    .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. ..
    .. h1 h1 .. .. .. .. h1 h1 ..
    .. d1 d0 .. .. .. .. d0 d1 ..
    .. .. .. .. .. .. .. .. .. ..
    h1 h1 h1 h2 h1 h1 h2 h1 h1 h1
    .. h2 .. .. .. .. .. .. h2 ..
"""
EAR = """
    d1 d2 d1
    h3 d2 h3
    h3 d1 h3
    h3 d2 h3
"""
# The bottom row of each leg's front: three toenails.
NAILS = "t1 h1 t1 t1 t1 h1 t1"


def mottled(rule, spread=2.8, scale=2.0, speckle=0.1, seed=11):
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


def on_head(p):
    """The texels' (y, z) on the head before its 30 degree tilt about (17, -14)."""
    y, z, c, s = p.y - 17, p.z + 14, np.cos(np.pi / 6), np.sin(np.pi / 6)
    return 17 + y * c - z * s, -14 + y * s + z * c


def spots(sheet, cells, ramps):
    """Paint single texels on both sides of the face."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            ly, lz = on_head(p)
            return (np.abs(p.nx) > 0.5) & (np.floor(ly) == y) & (np.floor(lz) == z)
        sheet.shade(ramps[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["skull"], where=here)


def fold(p, heights, places):
    """A skin crease down the flank at z = places over y = heights: dark, with a lit lip behind it."""
    # Measured 0.01 off the crease, so no texel's centre lies exactly 0.6 or 1.6 from it: there the last
    # bit of np.interp decided the side, and that bit differs between machines.
    off = p.z - np.interp(p.y, heights, places) + 0.01
    on = (np.abs(p.nx) > 0.5) & (p.y > heights[0]) & (p.y < heights[-1])
    return on * (-1.7 * (np.abs(off) < 0.6) + 0.5 * ((off >= 0.6) & (off < 1.6)))


def hide(p):
    value = 3.7 + (p.y - 14) / 14
    value += 0.4 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    trunk = np.char.startswith(p.part.astype(str), "body") & ~np.char.startswith(p.part.astype(str), "body/")
    value += trunk * fold(p, [9, 12, 16, 21], [0, 0, -1, -2])            # behind the shoulder
    value += trunk * fold(p, [10, 14, 17, 20, 23], [5, 7, 10, 12, 12])   # in front of the thigh
    # The neck's creases run around it, across the head's axis (tilted 30 degrees).
    along = on_head(p)[1]
    crease = np.isin(p.cube, NECK) & (np.floor(along) % 3 == 0) & (p.noise(3, 5) > 0.35)
    value -= 1.0 * crease
    # Wrinkled knees and ankles, a darker foot pad round the bottom.
    leg = np.isin(p.cube, LEGS)
    value -= 0.8 * (leg & np.isin(np.floor(p.y), (3, 6, 8)) & (p.noise(2, 8) > 0.45))
    value -= 0.7 * (leg & (p.y < 1.5))
    return np.clip(value, 0.8, 5.6)


def wrinkled(p):
    """The old form's hide: the same, a little paler, with a net of fine wrinkles all over."""
    net = np.abs(p.noise(4, 51) - 0.5) < 0.035
    return np.clip(hide(p) + 0.25 - 1.3 * net, 0.5, 5.6)


def horn(p):
    """Rough and dark at the base, worn pale to the tip."""
    step = {"horn_1": 0.3, "horn_2": 1.4, "rear_horn": 0.5}
    rows = {"horn_1": 0.8, "horn_2": 1.3, "rear_horn": 1.3}            # and within each box, base to tip
    of = lambda table: np.vectorize(table.get)(p.cube.astype(str)).astype(float)
    up = np.where(np.abs(p.ny) > 0.5, p.ny > 0, 1 - (p.fy + 0.5) / p.fh)
    return of(step) + of(rows) * up


def paint(model, blink=False, form=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    old = form == "old"
    ramps = RAMPS | {"h": OLD_HIDE} if old else RAMPS
    sheet.shade(ramps["h"], mottled(wrinkled if old else hide, spread=2.6))
    sheet.shade(HORN, break_up(horn, shift=0.5, speckle=0.02), cubes=HORNS)
    sheet.shade(DARK, break_up(lambda p: 1.2 + 0 * p.y, shift=0.8), cubes=["tail_tuft"])
    sheet.shade(DARK, lambda p: 1.4 + 0 * p.y, cubes=EARS, where=lambda p: (p.fy == 0) | (p.ny > 0.7))   # the tufted tips
    sheet.feature("muzzle", "north", LIPS, ramps)
    spots(sheet, AROUND | (SHUT if blink else EYE), ramps)
    sheet.feature("ear_right", "north", EAR, ramps, mirror=True)
    for leg in LEGS:
        sheet.feature(leg, "north", NAILS, ramps, at=(0, 11))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
