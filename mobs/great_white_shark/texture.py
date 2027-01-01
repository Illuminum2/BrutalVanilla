from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

GREY = ramp("shark_grey")          # 0 .. 6
WHITE = ramp("badger_white")       # 0 .. 4
MOUTH = ramp("crocodile_tongue")   # 0 .. 3

BODY_CUBES = ["trunk", "chest", "skull", "snout", "stock", "peduncle"]
JAW_CUBES = ["jaw"]
TEETH_CUBES = ["teeth_upper", "teeth_lower"]
PAIRED = [f"{box}_{fin}_{side}" for fin in ("fin", "pelvic_fin") for box in ("root", "blade", "tip") for side in ("right", "left")]

EYE = (10.5, -25.5)     # y, z of the eye's texel centre on each side of the skull
# The five gill slits on the chest's sides, two texels apart: z: (top, bottom)
GILLS = {-18.5: (11, 6), -16.5: (11, 5), -14.5: (11, 5), -12.5: (11, 5), -10.5: (10, 5)}


def mottled(rule, spread=2.2, scale=2.6, speckle=0.02, seed=11):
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


def clumps(rule, amount=1.6, scale=2.6, seed=0):
    """The rule's steps with calm clumps of the neighbouring ones."""
    return lambda p: np.floor(rule(p) + amount * (p.noise(scale, seed) - 0.5) + 0.3 * (p.grain(seed) - 0.5) + 0.5)


def line(p):
    """The height of the grey-over-white border, crisp and drawn along the body: under the snout, low
    behind the eye, up over the gills' feet, down over the flank and up again to the tail; it runs in
    uneven waves and jags as on the real shark."""
    base = np.interp(p.z, [-36, -30, -26, -20, -14, -8, -2, 4, 10, 17, 24, 28],
                     [8.5, 8, 7, 7, 8, 6, 5, 7, 6, 7.5, 7, 8])
    waver = np.interp(p.z, [-26, -12], [1.0, 3.2])      # calm on the head, rough on the flank
    return base + waver * (p.noise(3.4, seed=3) - 0.5)


def is_grey(p):
    return (p.ny > 0.5) | ((p.ny > -0.5) & (p.y > line(p)))


def back(p):
    """Slate grey: darkest along the back, a step lighter down the flank."""
    down = 12 + 3 * (p.noise(4.0, seed=8) - 0.5) - p.y      # below the dark back's uneven edge
    return np.where(p.ny > 0.5, 3.1, 2.1 + np.clip(down, 0, 0.9))


def belly(p):
    """White below, the undersides in shadow."""
    return 3.2 - 0.9 * (p.ny < -0.5)


def fin(p):
    """The fins a step darker than the flank."""
    return 2.3 + 0.7 * (p.ny > 0.5)


def is_fin_under(p):
    return (p.ny < -0.5) & np.isin(p.cube, PAIRED)


def is_pectoral_tip(p):
    """The black tips under the pectorals."""
    return is_fin_under(p) & np.isin(p.cube, ["tip_fin_right", "tip_fin_left"])


def is_eye(p):
    return (np.abs(p.nx) > 0.5) & (np.abs(p.y - EYE[0]) < 0.1) & (np.abs(p.z - EYE[1]) < 0.1)


def is_gill(p):
    slit = np.zeros(p.y.shape, bool)
    for z, (top, bottom) in GILLS.items():
        slit |= (np.abs(p.z - z) < 0.1) & (p.y < top) & (p.y > bottom)
    return (np.abs(p.nx) > 0.5) & slit


def paint_mouth(sheet):
    """Seen only while the jaw is open: a pink floor and roof, darker towards the throat, and the rims
    of teeth that stand one by one, the lower ones in the gaps of the upper ones."""
    inside = lambda p: ((p.cube == "jaw") & (p.ny > 0.5)) | ((p.cube == "skull") & (p.ny < -0.5) & (np.abs(p.x) < 4) & (p.z > -25))
    sheet.shade(MOUTH, lambda p: np.where(p.z < -20, 2, 1), where=inside)
    along = lambda p: np.floor(np.where(np.abs(p.nz) > 0.5, p.x, p.z)) + (p.cube == "teeth_lower")
    sheet.shade(WHITE, 4, cubes=TEETH_CUBES)
    sheet.clear(cubes=TEETH_CUBES, where=lambda p: (np.abs(p.ny) > 0.5) | (p.nz > 0.5) | (along(p) % 2 == 0))


def paint(model):
    sheet = Sheet(model.read())
    sheet.shade(GREY, mottled(fin))
    sheet.shade(WHITE, mottled(belly), cubes=BODY_CUBES + JAW_CUBES)
    sheet.shade(GREY, mottled(back), cubes=BODY_CUBES, where=is_grey)
    sheet.shade(WHITE, mottled(belly), where=is_fin_under)
    sheet.shade(GREY, 1, where=is_pectoral_tip)
    sheet.shade(GREY, 1, cubes="chest", where=lambda p: is_gill(p) & is_grey(p))
    sheet.shade(WHITE, 1, cubes="chest", where=lambda p: is_gill(p) & ~is_grey(p))
    sheet.shade(GREY, 3, cubes="skull", where=lambda p: (np.abs(p.nx) > 0.5) & (np.hypot(p.y - EYE[0], p.z - EYE[1]) < 1.1))
    sheet.shade(GREY, 0, cubes="skull", where=is_eye)
    # the mouth has no line or teeth at rest, the jaw is white all over (notes 1, 2)
    paint_mouth(sheet)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
