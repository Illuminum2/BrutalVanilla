from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

SCALE = ramp("pike_scale")   # 0 .. 6
BELLY = ramp("pike_belly")   # 0 .. 3
FIN = ramp("pike_fin")       # 0 .. 4

HEAD_CUBES = ["skull", "bill", "jaw"]
BODY_CUBES = ["trunk", "stock"] + HEAD_CUBES
FIN_CUBES = ["fin_right", "fin_left", "pelvic_fin_right", "pelvic_fin_left", "fin_top", "fin_bottom", "tail_fin"]

EYE = (5.5, -6.5)       # y, z of the eye's texel centre on each side of the skull (note 4)
GILL = -4.5             # z of the gill cover's dark edge, on the skull's last column

# The pale bean-shaped spots on a flank, from the gills (z -5) to the tail (z 11), the top row of the
# trunk first; the left side reads the same rows further along.
SPOTS = ("....o.......o...",
         ".oo...oo..oo...o",
         "....oo...o...oo.",
         "..o.....oo....o.")
SPOTS_TOP = 7           # y of the trunk's back
# The outlines of the fins that stand upright, seen from the right: front to the left
FORK = ("..##", ".###", "###.", "###.", "###.", ".###", "..##")
DORSAL = (".##.", "####", "####")
ANAL = ("###", "###", ".##")
# Dark marks on them in loose rows (note 7)
FORK_MARKS = ("...#", "....", "..#.", "....", "..#.", "....", "...#")
DORSAL_MARKS = ("..#.", ".#..", "...#")
ANAL_MARKS = ("..#", ".#.", "...")


def mottled(rule, spread=2.0, scale=1.8, speckle=0.05, seed=0):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    plain faces so get no patch of one colour, and no fine noise either."""
    def painted(p):
        at = np.stack([p.x, p.y, p.z]) / scale
        nearest, tone = np.full(at.shape[1:], np.inf), np.zeros(at.shape[1:])
        for step in product((-1, 0, 1), repeat=3):
            cell = [(np.floor(c) + s).astype(np.int64) for c, s in zip(at, step)]
            away = sum((c + hash_noise(seed + i, *cell) - a) ** 2 for i, (c, a) in enumerate(zip(cell, at)))
            tone = np.where(away < nearest, hash_noise(seed + 3, *cell), tone)
            nearest = np.minimum(away, nearest)
        dots = p.grain(seed + 1)
        value = np.asarray(rule(p) if callable(rule) else rule, dtype=float)
        return np.floor(value + spread * (tone - 0.5) + 0.5) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return painted


def drawn(rows, row, column):
    """Where a map of characters has a mark; False outside it."""
    grid = np.array([[c in "#o" for c in line] for line in rows])
    row, column = np.floor(row).astype(int), np.floor(column).astype(int)
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def clumps(rule, amount=1.0, scale=2.2, seed=0):
    """The rule's steps with calm clumps of the neighbouring ones."""
    return lambda p: np.floor(rule(p) + amount * (p.noise(scale, seed) - 0.5) + 0.5)


def is_side(p):
    return np.abs(p.nx) > 0.5


def coat(p):
    """Countershaded: a dark olive back, green flanks, lighter low on the sides."""
    side = np.interp(p.y, [3, 4, 5.5, 7], [4.2, 3.4, 2.8, 1.8])
    back = 1.7 + 0.7 * (np.abs(p.x) > 1) + 0.8 * (p.cube == "bill")
    return np.where(p.ny > 0.5, back, side)


def is_belly(p):
    """Undersides and the lowest row of the sides, the border rising in places."""
    low = np.select([p.cube == "trunk", p.cube == "jaw", np.isin(p.cube, HEAD_CUBES)],
                    [3 + (p.noise(1.6, seed=5) > 0.62), 0, 3], 4)
    return (p.ny < -0.5) | ((p.ny < 0.5) & (p.y < low))


def belly(p):
    return 2.4 - 0.9 * (p.ny < -0.5)


def is_spot(p):
    along = p.z + 5 + 6 * (p.nx < 0)
    return is_side(p) & ~is_belly(p) & drawn(SPOTS, SPOTS_TOP - p.y, along % len(SPOTS[0]))


def is_eye(p):
    return is_side(p) & (np.abs(p.y - EYE[0]) < 0.1) & (np.abs(p.z - EYE[1]) < 0.1)


def is_cheek(p):
    """The pale bar under and behind the eye."""
    return is_side(p) & (np.abs(p.y - EYE[0] + 1) < 0.1) & (p.z < GILL)


def is_gill(p):
    return is_side(p) & (np.abs(p.z - GILL) < 0.1) & (p.y > 3) & (p.y < 5)


def fin(p):
    """Amber fins, darker at the root."""
    root = np.select([p.cube == "fin_top", p.cube == "fin_bottom", p.cube == "tail_fin"],
                     [p.y - 7, 3 - p.y, p.z - 10], np.abs(p.x) - 1)
    return 1.9 + 0.55 * root


def upright(rows, top, front):
    """A fin's map read by the model's y and z."""
    return lambda p: drawn(rows, top - p.y, p.z - front)


def paint_fins(sheet):
    sheet.shade(FIN, clumps(lambda p: np.minimum(fin(p), 3.6), amount=0.7, seed=11), cubes=FIN_CUBES)
    for cube, shape, marks, top, front in (("tail_fin", FORK, FORK_MARKS, 8, 10),
                                           ("fin_top", DORSAL, DORSAL_MARKS, 10, 5),
                                           ("fin_bottom", ANAL, ANAL_MARKS, 3, 5)):
        inside = upright(shape, top, front)
        sheet.shade(FIN, 2, cubes=cube, where=upright(marks, top, front))
        sheet.clear(cubes=cube, where=lambda p: ~inside(p))


def paint_mouth(sheet):
    """Seen only when the jaw opens: a dark red floor and roof, and teeth that stand one by one."""
    sheet.shade(FIN, 1, cubes="jaw", faces="up", where=lambda p: p.z > -13)
    sheet.shade(FIN, 1, cubes="bill", faces="down")
    sheet.shade(BELLY, 3, cubes="teeth")
    sheet.clear(cubes="teeth", where=lambda p: (np.abs(p.ny) > 0.5) | (p.nz > 0.5) | (is_side(p) & (np.abs(p.z + 10.5) < 0.1)))


def paint(model):
    sheet = Sheet(model.read())
    sheet.shade(SCALE, mottled(coat), cubes=BODY_CUBES)
    sheet.shade(SCALE, 5, cubes="skull", where=is_cheek)
    sheet.shade(SCALE, 5, cubes=["trunk", "stock"], where=is_spot)
    sheet.shade(BELLY, mottled(belly), cubes=BODY_CUBES, where=is_belly)
    sheet.shade(BELLY, 2, cubes="skull", where=lambda p: is_side(p) & is_belly(p))
    # one shade under the jaw's hinge, where the two undersides cross as the mouth moves
    sheet.shade(BELLY, 1, cubes=["skull", "jaw"], faces="down", where=lambda p: np.abs(p.z + 8) < 1)
    sheet.shade(SCALE, 1, cubes=["skull", "trunk"], where=is_gill)
    sheet.shade(SCALE, 0, cubes="skull", where=is_eye)   # black, note 6
    paint_mouth(sheet)
    paint_fins(sheet)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
