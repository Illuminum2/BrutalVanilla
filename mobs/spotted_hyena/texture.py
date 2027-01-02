"""The spotted hyena's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (reused, no new one): marmot_fur (8 shades, 0 dark .. 7 light) for the sandy grey-buff coat,
lynx_dark (4) for the spots, the dark muzzle and face, the ear rims, the feet's toes, the black tail
brush and the eyes. Light from the top left; tops lighter, bottoms and backs darker; one shade darker
the legs meet the body; a calm coat with a soft mottling. The dark-brown spots are drawn by hand as maps,
different on the two flanks: uneven blots on the neck, flanks, rump and upper legs, fewer along the back, none on
the belly, the feet and the face; the short mane a darker ragged line along the neck's crest and the shoulders; the face darkening towards the black muzzle.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("marmot_fur")
DARK = ramp("lynx_dark")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left"]

# The skull's front, from the face grid in build.py: one dark eye texel at column 1 (and 4 by the
# mirror), row 1 (y 14); a darker texel of fur under it, the face darkening down to the muzzle.
EYE = """
    d0
    f3
"""
LID = """
    f2
    f3
"""
# The cub's lid, on its near-black ramp.
CUB_LID = """
    f1
    f3
"""
# The muzzle's front, 4 x 3: the black nose across the top, the dark lips, the mouth line.
NOSE = """
    d1 d0 d0 d1
    d2 d1 d1 d2
    d1 d0 d0 d1
"""
# The ear's front (3 x 3, row 0 at the top): the dark rim round the paler inner ear.
EAR_INNER = """
    d1 d2 d2
    d2 f4 f5
    d3 f5 f6
"""

# The cub's small ear front (2 x 2): a darker rim over the lighter inside.
CUB_EAR = """
    d1 d1
    d1 d3
"""


GRAIN = 29   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.3, seed=GRAIN)
    return 1.0 * (n > 0.6) - 1.0 * (n < 0.4)


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def coat(p):
    """The sandy coat: orientation, height, joints, a soft mottling."""
    base = 4.7
    base += (p.ny > 0.5) * 0.7                       # tops
    base -= (p.ny < -0.5) * 1.3                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.6                       # backs
    base += (p.y - 9) / 8                            # lighter along the back, darker towards the feet
    base -= (p.joint < 1) & (p.y > 2) & np.isin(p.cube, LEGS)   # occlusion under the body
    base += 0.8 * (p.noise(5.0, seed=3) - 0.5)       # broad clouds about a step apart
    return base + 0.9 * clumps(p)


def face(low):
    """The head on a skull whose underside is at y `low`: the coat (as if the skull's underside were at
    y 6, so the raised head is no lighter), darkening from the eyes down to the muzzle."""
    def shade(p):
        up = p.y - low
        return coat(p) - (low - 6) / 8 - np.clip((5 - up) * 0.6, 0, 2.5) * (p.nz < -0.5) - (up < 2) * 0.8
    return shade


def nape(p):
    """The cheek's back and the neck's front end, whose sides lie in one plane: one shade, or they flicker."""
    side = np.abs(p.nx) > 0.5
    return side & (((p.cube == "neck") & (p.z < -9)) | ((p.cube == "skull") & (p.z > -14)))


# The spots, drawn by hand ("#" dark): uneven blots of one to three texels, thinning out towards the
# belly and the feet. Columns run from the chest's front (z -7) to the rump's end.
FLANKS = {
    1: ("..##...........",
        "..#....##......",
        ".......#...##..",
        "#..##.......#..",
        "....#..##.....#",
        ".#......#..##..",
        "..............."),
    -1: ("#....##........",
         "......#..#.....",
         "..#.....##..##.",
         ".##..........#.",
         ".....##..#.....",
         ".#....#.....##.",
         "..............."),
}
# The back from above, from the right edge to the left.
BACK = ("..##...........",
        "..........##...",
        "......#....#..#",
        "...............",
        "...............",
        "..#......##....",
        "..##........#..",
        ".....##........")
# The neck's side from its front end back, and the outer sides of the legs, front to back.
NECK = (".........",
        ".....##..",
        ".....#...",
        "........#",
        "....##...",
        ".........")
FRONT_LEG = ("..#", ".##", "...", "#..", "...", "...", "...")
HIND_LEG = ("##.", ".#.", "...", ".##", "...", "...", "...")
# The mane from above, from the skull back over the shoulders, the two middle texels.
MANE = ("##", "##", "##", "##", "#.", "##", "##", ".#", "##", "#.", ".#")


def drawn(rows, row, column):
    """The marked texels of a map at these rows and columns; nothing beyond its edges."""
    grid = np.array([[ch == "#" for ch in line] for line in rows])
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def spots(p):
    """The dark spots on the neck, flanks, back and thighs; none on the belly, the lower legs and the face."""
    side, top, along = np.abs(p.nx) > 0.5, p.ny > 0.5, cell(p.z) + 7
    flank = np.where(p.nx > 0, drawn(FLANKS[1], 13 - cell(p.y), along), drawn(FLANKS[-1], 13 - cell(p.y), along))
    body = np.isin(p.cube, ["chest", "rump"]) & np.select([side, top],
                                                        [flank, drawn(BACK, 3 - cell(p.x), along)], False)
    from_front = np.where(p.nx > 0, p.fw - 1 - p.fx, p.fx)
    neck = (p.cube == "neck") & side & drawn(NECK, p.fy, from_front)
    outer, down = p.nx * np.sign(p.x) > 0.5, 6 - cell(p.y)
    leg = np.isin(p.cube, LEGS) & outer & np.where(p.z > 0, drawn(HIND_LEG, down, from_front), drawn(FRONT_LEG, down, from_front))
    return body | neck | leg


def mane(p):
    """The short mane: a darker, ragged line along the neck's crest that runs out over the shoulders."""
    crest = np.isin(p.cube, ["neck", "chest"]) & (p.ny > 0.5)
    return crest & drawn(MANE, cell(p.z) + 11, cell(p.x) + 1)


def brush(pivot):
    """The black brush: the tail beyond 2.5 texels from its pivot (y, z)."""
    return lambda p: np.hypot(p.y - pivot[1], p.z - pivot[2]) > 2.5


def cub(p):
    """The cub's plain near-black coat (lynx_dark, 0 .. 3): orientation, joints, a soft mottling."""
    base = 1.9 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 - (p.nz > 0.5) * 0.4 + (p.y - 6) / 10
    base -= (p.joint < 1) & (p.y > 2) & np.isin(p.cube, LEGS)
    return base + 0.8 * clumps(p)


def toes(p):
    """The dark toes: the bottom row of each foot's front, at its two outer texels."""
    return np.isin(p.cube, LEGS) & (p.nz < -0.5) & (p.y < 1) & (p.fx != 1)


def paint(model, blink=False, form=None):
    """Paint the main texture or the cub's ("young"); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    if form == "young":
        # Near-black and plain: no spots, no brush; the muzzle and the eyes the darkest step.
        sheet.shade(DARK, lambda p: np.round(cub(p)))
        sheet.shade(DARK, break_up(0.8, shift=0.5, speckle=0.0), cubes="muzzle")
        sheet.feature("ear_right", "north", CUB_EAR, {"d": DARK}, mirror=True)
        sheet.feature("skull", "north", CUB_LID if blink else EYE, {"d": DARK, "f": DARK}, at=(1, 1), mirror=True)
        sheet.match_flush()
        if sheet.warnings:
            raise ValueError("\n".join(sheet.warnings))
        return sheet.image
    sheet.shade(FUR, lambda p: np.clip(break_up(coat, shift=0.3, scale=4, speckle=0.0)(p), 2, 6))
    sheet.shade(FUR, lambda p: np.clip(break_up(face(sheet.cube("skull").from_[1]), shift=0.5, speckle=0.0)(p), 1, 6), cubes="skull")
    sheet.shade(FUR, lambda p: np.round(4.6 + 0.9 * clumps(p)), where=nape)
    sheet.shade(FUR, 4, where=mane)
    sheet.shade(DARK, break_up(lambda p: 1.8 + (p.ny > 0.5) * 0.8, shift=0.6, speckle=0.0), cubes="muzzle")
    sheet.shade(DARK, break_up(3.0, shift=0.8, speckle=0.0), where=spots)
    sheet.shade(DARK, break_up(1.2, shift=0.6, speckle=0.0), cubes="tail", where=brush(model.part("tail").pivot))
    sheet.shade(DARK, 2, where=toes)   # a flat step: small marks
    sheet.shade(DARK, break_up(2.0, shift=0.6, speckle=0.0), cubes=EARS, faces=["up", "east", "west", "south"])
    sheet.feature("ear_right", "north", EAR_INNER, {"d": DARK, "f": FUR}, mirror=True)
    sheet.feature("skull", "north", LID if blink else EYE, {"d": DARK, "f": FUR}, at=(1, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
