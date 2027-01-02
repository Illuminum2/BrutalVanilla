"""The walrus's texture, painted by rules in model space (docs/texturing.md).

Ramps: walrus_skin (7 shades, 0 dark .. 6 light) for the skin and the whisker bristles, boar_tusk (4)
for the tusks, boar_bristle for the eyes and nostrils. Light from the top;
darker to the belly, at the joints and on the flippers. The body is a few whole boxes, so the
walrus's skin is painted on them, smooth (note 5): hand-drawn folds at the neck and shoulders, the bristled whisker pad.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("walrus_skin")
TUSK = ramp("boar_tusk")
DARK = ramp("boar_bristle")

TRUNK = ["chest", "rump", "hips"]
LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
FLIPPERS = ["front_flipper_right", "front_flipper_left", "hind_flipper_right", "hind_flipper_left"]

# Per form, from build.py's tables. eye: one dark texel on each side of the skull, 2 rows below its
# top and 1 behind its front (the bull's skull top 19, front -23);
# nostril: the whisker pad's front row (z) and the slits' x; pad: its top, half its width; chest: its
# front, top and half its width; neck: its front and top; base: the skin's shade at y 10; folds: the creases.
FORMS = {
    None: dict(eye=(16, -22), nostril=(-26, (-3, 2)), pad=(14, 6), chest=(-16, 17, 9), neck=(-20, 16),
               base=3.3, low=1.6, high=4.4, folds=True),
    # The cow: the same skin.
    "female": dict(eye=(14, -20), nostril=(-24, (-3, 2)), pad=(12, 5), chest=(-14, 15, 8), neck=(-18, 14),
                   base=3.3, low=1.6, high=4.4, folds=True),
    # The calf: dark brown and smooth (a calf's skin is covered in short hair and not yet creased),
    # 1.5 steps darker; the eye 1 row higher on its small skull.
    "young": dict(eye=(9, -13), nostril=(-16, (-2, 1)), pad=(9, 3), chest=(-9, 10, 5), neck=(-11, 9),
                  base=2.05, low=0.6, high=3.6, folds=False),
}
F = FORMS[None]          # the form being painted: paint() sets it

# The folds, drawn by hand (notes 5, 7 and 8): "#" a step darker than the skin, "+" the lit roll beside
# it. Wide at the neck and shoulder, where the blubber bunches, and running out over the flank and the
# back: none is a ring round the body, or it reads as a stripe. Columns from the chest's front to the tail.
FLANK = [                                       # rows from the back down
    "..##+....##.......##........#........",
    "..##+....##+......##........##.......",
    "...#+....##+......##+.......##.......",
    "...##....+##......##+........#.......",
    "...##.....##.......#+........#+......",
    "...##.....##+......#.........#+......",
    "...#......+##......#...#.....#.......",
    "..##.......##..........#..........#..",
    "..#........##..........##.........#..",
    "..#.........#..........+#........##..",
    "............#...........#........#...",
    ".......................##............",
    ".....................................",
    ".....................................",
]
BACK = [                                        # rows from the left edge over the back to the right; the belly's too
    "..##+....##.......##........#........",
    "..##+....##+.......#........#........",
    "...##....+##.......#.................",
    "...##.....##..................#......",
    "....#......#..........#.......##.....",
    "....#.................#........#.....",
    "....##.........#......##.............",
    ".....#.........##......#.............",
    "................#................#...",
    ".................................#...",
    "..........#...............#......#...",
    "...#......#..............##..........",
    "...#.......#.............#...........",
    "...##......#......#..................",
    "...##.....##......#..................",
    "...#+.....##......##.......#.........",
    "..##+....##.......##.......##........",
    "..##+....##.......##........#........",
]
NECK = [                                        # the neck's side, from its front back to the chest
    "....", ".#+.", ".#+.", ".##.", "..#.", "..#.", ".##.", ".#..", ".#..", "....", "....",
]
# The whisker pad's front: "l" bristles, hanging in short strokes a step lighter than the skin (no
# white, note 6), "d" the groove between its two halves. Its sides carry on with bristles alone.
PAD = [
    "............",
    ".l..l..l..l.",
    ".l.ll..l..ll",
    "l..l.dd.l..l",
    "l.l..dd.ll..",
    "..l..dd..l..",
]
PAD_SIDE = ["...", ".l.", ".l.", "l..", "l.l", "..l"]


def mottled(rule, spread=2.3, scale=2.6, speckle=0.03, seed=23):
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
    """The marks of a map at each texel's row and column; plain skin outside it."""
    marks = np.array([list(line) for line in rows])
    row, column = np.floor(row).astype(int), np.floor(column).astype(int)
    inside = (row >= 0) & (row < marks.shape[0]) & (column >= 0) & (column < marks.shape[1])
    return np.where(inside, marks[np.clip(row, 0, marks.shape[0] - 1), np.clip(column, 0, marks.shape[1] - 1)], ".")


def folds(p):
    """The mark of the fold maps on every texel of the trunk and the neck."""
    front, top, half = F["chest"]
    trunk, neck = np.isin(p.cube, TRUNK), p.cube == "neck"
    side, back = np.abs(p.nx) > 0.5, np.abs(p.ny) > 0.5
    from_edge = np.where(p.x < 0, p.x + half, len(BACK) - half + p.x)      # a narrower back leaves out the middle rows
    marks = np.where(trunk & side, drawn(FLANK, top - p.y, p.z - front), ".")
    marks = np.where(trunk & back, drawn(BACK, from_edge, p.z - front), marks)
    return np.where(neck & side, drawn(NECK, F["neck"][1] - p.y, p.z - F["neck"][0]), marks)


def pad(p):
    """The mark of the whisker pad's maps, from the pad's top down and out from its middle."""
    top, half = F["pad"]
    muzzle = p.cube == "muzzle"
    marks = np.where(muzzle & (p.nz < -0.5), drawn(PAD, top - p.y, p.x + len(PAD[0]) / 2), ".")
    return np.where(muzzle & (np.abs(p.nx) > 0.5), drawn(PAD_SIDE, top - p.y, p.z - F["nostril"][0]), marks)


def skin(p):
    # Lighter and warmer overall (note 7): the large areas sit on steps 3 and 4, the warm tans.
    value = F["base"] + (p.y - 10) / 12
    value += 0.7 * (p.ny > 0.5) - 0.7 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    legs = np.isin(p.cube, LEGS)
    value -= 0.6 * legs + 0.9 * np.isin(p.cube, FLIPPERS) + 0.5 * (legs & (p.joint < 1))
    return np.clip(value, F["low"], F["high"])


def hide(p):
    """The skin in calm clumps, smooth, not spotted (notes 5 and 7). The whisker pad's front and sides
    are one shade: the bristles are drawn on it."""
    bristled = (p.cube == "muzzle") & (np.abs(p.ny) < 0.5)
    return np.where(bristled, np.round(F["base"]) + 0.1, mottled(skin)(p))


def folded(p):
    marks = folds(p) if F["folds"] else np.full(len(p), ".")
    bristles = pad(p)
    return (np.where(marks == "#", -1.0, 0) + np.where(marks == "+", 0.5, 0)
            + np.where(bristles == "l", 1.0, 0) - np.where(bristles == "d", 1.0, 0))


def tusk(p):
    """Yellowed at the root in the muzzle, worn white to the tip."""
    return 3.3 - 0.2 * (p.y - 1) + 0.3 * (p.nz < -0.5)


def eye(p):
    side = np.abs(p.nx) > 0.5
    eye_y, eye_z = F["eye"]
    here = side & (np.floor(p.y) == eye_y) & (np.floor(p.z) == eye_z)
    return here


def around_eye(p):
    """The skin round the eye, one calm shade, so the shut eye shows on it."""
    side = np.abs(p.nx) > 0.5
    eye_y, eye_z = F["eye"]
    return side & (np.abs(np.floor(p.y) - eye_y) <= 1) & (np.abs(np.floor(p.z) - eye_z) <= 1)


def nostril(p):
    """Two slits on top of the whisker pad, at its front edge."""
    front, xs = F["nostril"]
    return (p.cube == "muzzle") & (p.ny > 0.5) & (p.z < front + 1) & np.isin(np.floor(p.x), xs)


def paint(model, form=None, blink=False):
    """Paint the texture of the main model or a form; with blink=True the same with the eyes shut."""
    global F
    F = FORMS[form]
    sheet = Sheet(model.read())
    sheet.shade(SKIN, lambda p: hide(p) + folded(p))
    if form != "young":
        sheet.shade(TUSK, break_up(tusk, shift=0.3, speckle=0.0),
                    where=lambda p: np.char.startswith(p.cube.astype(str), "tusk"))
    sheet.shade(DARK, 1, where=nostril)
    calm = 2 if form == "young" else 3
    sheet.shade(SKIN, calm, cubes=["skull"], where=around_eye)
    if blink:                           # the lid: the skin round the eye, a step darker
        sheet.shade(SKIN, calm - 1, cubes=["skull"], where=eye)
    else:
        sheet.shade(DARK, 0, cubes=["skull"], where=eye)
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
