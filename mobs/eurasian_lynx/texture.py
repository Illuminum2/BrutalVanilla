"""The lynx's texture, painted by rules in model space (docs/mobs/texturing.md).

The rework (owner's pass) puts the detail here instead of in boxes: the spots, the cheek ruff on
the head's sides and its beard below the jaw, the pale chin and belly, the black toe marks on the
front of the feet, the black tail tip.

Ramps: lynx_fur (7 shades, 0 dark .. 6 light) for the tawny coat, lynx_cream (5) for the belly,
throat, muzzle, chin, cheek ruff and inner ears, lynx_dark (4) for the spots, ear backs, tufts,
toe marks and the tail tip, goblin_eye (3, amber) for the eyes. Coats: snow paints the coat from
lynx_fur_grey with a few faint spots, spotted from lynx_fur_red with larger, darker spots. Light
from the top left; tops lighter, bottoms and backs darker, lighter along the back; one shade darker
where boxes meet; clumped noise everywhere, different on the two flanks. The coat is a soft,
low-contrast mottling with clear dark spots on the flanks, back, neck, legs and the top of the
head, drawn by hand as maps, different on the two flanks, none on the cream.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
COATS = {None: FUR, "snow": ramp("lynx_fur_grey"), "spotted": ramp("lynx_fur_red")}
# Spots per coat: the letters of the maps below it has, and the shade of lynx_dark (or None for the snow
# coat's faint spots, two steps darker than the coat). snow: almost none; spotted: larger, more, darker.
SPOTS = {None: ("#o", 3), "snow": ("#", None), "spotted": ("#o+", 1)}

# The spots, drawn by hand: "#" on every coat, "o" on all but snow, "+" on the spotted coat only.
# The flanks (y 12 down to 6) and the back (from the right edge to the left), from the shoulders to the rump.
FLANKS = {
    1: ("..#o........",
        "...o..o#....",
        "o.....+...o#",
        ".#..o.......",
        "....#..+#...",
        ".+........o.",
        "............"),
    -1: ("#......oo...",
         ".o..+.....#.",
         "...#......#+",
         "...oo..#....",
         ".#........o.",
         ".....o.+....",
         "............"),
}
BACK = ("..o#....+...",
        "......#...oo",
        ".#..........",
        ".o...+..#...",
        "....#......o",
        "....#..o....",
        ".+........#.",
        "...o..oo....")
# The neck's sides and top, from the head back.
NECK = (".....",
        ".o...",
        "...##",
        "o....",
        ".....")
CREST = (".....", ".#...", ".....", "...o.", "o....", ".....")
# The legs, the lowest row bare for the toes: the outer side front to back, the front and the back.
FRONT_LEG = ("...", "..#", "o.+", "...", ".#.", "...", "...")
HIND_LEG = ("...", "#..", "#.+", "...", "..o", "...", "...")
LEG_ENDS = ("...", "...", ".o.", "...", "+..", "...", "...")
# The top of the head, front to back: the forehead's two dark lines, breaking up between the ears.
CROWN = (".o..o.",
         ".#..#.",
         "......",
         "..oo..",
         "......")
# The cheek ruff on the head's sides (y 11 down to 9, front to back): one streak running back and
# down into the beard.
STREAK = ("##...",
          "..##.",
          "....#")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
RUFF = ["ruff", "coat_snow_ruff"]
TAIL_PIVOT = (13, 5)   # y, z of the tail's pivot: the tip is what lies more than 2.5 from it

# Head front, 6 x 6, from the model's face grid: eyes on row 1 (y 13), columns 0-1 and 4-5, amber
# with the pupil inside; under each a pale texel and the dark tear line under the pupil (one dark: the face stays
# within 7 colours).
EYE = """
    e2 d1
    c3 d1
"""
LID = """
    f2 f1
    c3 d1
"""
# Muzzle front, 4 x 3: the dark nose on the tawny bridge, the philtrum under it, pale whisker pads
# with a dark dot each, the pale chin with the dark mouth line.
NOSE = """
    f4 d1 d1 f4
    c3 d2 d2 c3
    c4 c2 c2 c4
"""
# Ear front (the inner ear, 2 x 3): pale fur inside a darker rim; row 0 at the top.
EAR_INNER = """
    d2 d2
    c2 d2
    c3 f2
"""
# Ear back (2 x 3): black with the grey-white spot lynxes have there.
EAR_BACK = """
    d1 d1
    c2 d1
    d2 f2
"""


def tail_tip(p):
    return np.hypot(p.y - TAIL_PIVOT[0], p.z - TAIL_PIVOT[1]) > 2.5


GRAIN = 28   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.3, seed=GRAIN)
    return 1.0 * (n > 0.6) - 1.0 * (n < 0.4)


def fur(p, mottle=0.8):
    """The tawny coat everywhere: orientation, height, joints."""
    base = 3.4
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * (0.8 - 0.5 * (p.cube == "body"))   # backs, the rump less: it was one dark patch
    base += (p.y - 9) / 10                           # lighter along the back, darker towards the belly
    base -= (p.joint < 1) & (p.y > 2) & (p.cube != "tail")                # occlusion where boxes meet (not at the feet)
    base += mottle * clumps(p)
    return base


def cream_area(p):
    """The pale underside and face: belly, throat, muzzle, the cheeks beside it, the ruff and its beard."""
    body = p.cube == "body"
    belly = body & ((p.ny < -0.5) | ((p.y < 7) & (np.abs(p.nx) > 0.5)))   # the bottom and the lowest row of the flanks
    throat = (p.cube == "neck") & (p.ny < -0.5)      # not its front, which comes through the tawny breast in the bite
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    head = p.cube == "head"
    cheeks = head & (p.nz < -0.5) & (p.y < 12) & (np.abs(p.x) > 2)       # beside the muzzle (face grid C)
    ruff = head & (np.abs(p.nx) > 0.5) & (p.y < 12)                       # the ruff on the head's sides
    chin = head & (p.ny < -0.5)
    return belly | throat | muzzle | cheeks | ruff | chin | np.isin(p.cube, RUFF)


def cream(p):
    return np.maximum(2.0, 2.7 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (p.y - 8) / 8)


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def drawn(rows, letters, row, column):
    """The texels of a map that hold one of the letters, at these rows and columns; nothing beyond its edges."""
    grid = np.array([[ch in letters for ch in line] for line in rows])
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def ruff_marks(p):
    """The dark streak through the cheek ruff and its end in the beard."""
    side = (p.cube == "head") & (np.abs(p.nx) > 0.5)
    beard = np.isin(p.cube, RUFF) & (np.abs(p.x) > 1) & (np.abs(p.x) < 3) & (p.y > 7)
    return side & drawn(STREAK, "#", 11 - cell(p.y), cell(p.z) + 10) | beard


def spots(p, letters):
    """The dark spots on flanks, back, neck, legs and the top of the head; none on the cream."""
    side, top, right = np.abs(p.nx) > 0.5, p.ny > 0.5, p.nx > 0
    down, along = 12 - cell(p.y), cell(p.z) + 6
    flank = np.where(right, drawn(FLANKS[1], letters, down, along), drawn(FLANKS[-1], letters, down, along))
    body = (p.cube == "body") & np.select([side, top], [flank, drawn(BACK, letters, 3 - cell(p.x), along)], False)
    neck = (p.cube == "neck") & np.select(
        [side, top], [drawn(NECK, letters, 11 - cell(p.y), cell(p.z) + 5),
                      drawn(CREST, letters, 2 - cell(p.x), cell(p.z) + 5)], False)
    outer, end = p.nx * np.sign(p.x) > 0.5, np.abs(p.nz) > 0.5
    down, along = 6 - cell(p.y), cell(p.z) % 3
    leg = np.isin(p.cube, LEGS) & np.select(
        [outer & (p.z < 0), outer, end],
        [drawn(FRONT_LEG, letters, down, along), drawn(HIND_LEG, letters, down, along),
         drawn(LEG_ENDS, letters, down, p.fx)], False)
    crown = (p.cube == "head") & top & drawn(CROWN, letters, cell(p.z) + 10, cell(p.x) + 3)
    return (body | neck | leg | crown) & ~cream_area(p)


def toes(p):
    """The black toe marks: the bottom row of each foot's front, at its two outer texels."""
    return np.isin(p.cube, LEGS) & (p.nz < -0.5) & (p.y < 1) & (p.fx != 1)


def same_tone(sheet, where, source, at):
    """Each texel of `where` takes the colour of the texel of the boxes `source` that looks the same way and lies nearest
    to at(x, y, z) of its own place. Swinging legs come before and behind the body's faces and each other's: where both
    have one colour, that does not show."""
    p = sheet.texels
    places = np.stack([p.x, p.y, p.z], axis=1)
    own = np.flatnonzero(np.isin(p.cube, source))
    colours = sheet.pixels[p.v, p.u].copy()
    for i in np.flatnonzero(where(p)):
        there = own[p.face[own] == p.face[i]]
        nearest = there[np.argmin(np.linalg.norm(places[there] - at(*places[i]), axis=1))]
        sheet.pixels[p.v[i], p.u[i]] = colours[nearest]


def calm_joints(sheet):
    """One tone per column where the legs meet the body in front and behind and the same inner edge on both legs."""
    belly = sheet.cube("body").from_[1]
    for legs, way in ((LEGS[:2], -1), (LEGS[2:], 1)):
        same_tone(sheet, lambda p: np.isin(p.cube, ["body", *legs]) & (p.nz * way > 0.5) & (np.abs(p.y - belly) < 3),
                  legs, lambda x, y, z: (x, belly + 0.5, z))
        same_tone(sheet, lambda p: (p.cube == legs[1]) & (np.abs(p.nz) > 0.5) & (p.x > -1), legs[:1], lambda x, y, z: (-x, y, z))
    same_tone(sheet, lambda p: (p.cube == "neck") & (p.nz < -0.5), ["body"], lambda x, y, z: (x, y - 1, z))


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    coat_ramp = COATS[coat]
    letters, shade = SPOTS[coat]
    sheet.shade(coat_ramp, lambda p: np.round(fur(p)))   # broad quiet patches: dithered they were a checker among the spots
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(coat_ramp, lambda p: np.round(fur(p, mottle=0.6)), cubes="head",
                faces=["north", "east", "west"])
    sheet.shade(CREAM, break_up(lambda p: cream(p) + 0.7 * clumps(p), shift=0.3, speckle=0.0), where=cream_area)
    in_spot = lambda p: spots(p, letters)
    if shade is None:   # snow: faint spots, two steps darker than the pale coat
        sheet.shade(coat_ramp, break_up(lambda p: fur(p) - 2, shift=0.5, speckle=0.0), where=in_spot)
    else:               # one flat step: the spots are clumps, the coat around them varies
        sheet.shade(DARK, shade, where=in_spot)
    sheet.shade(DARK, 2, where=ruff_marks)   # one flat step: a thin streak, the ruff's cream around them varies
    sheet.shade(DARK, break_up(1.5, shift=0.5, speckle=0.0), cubes="tail", where=tail_tip)
    sheet.shade(DARK, 1, where=toes)   # the toe marks: a flat step, small marks
    sheet.shade(DARK, break_up(lambda p: 1.5 + (p.ny > 0.5) * 0.5, shift=0.5, speckle=0.0),
                cubes=["tuft_right", "tuft_left"])
    sheet.shade(DARK, break_up(1.6, shift=0.6, speckle=0.0), cubes=["ear_right", "ear_left"], faces=["up", "east", "west"])
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "d": DARK, "f": coat_ramp}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": CREAM, "d": DARK, "f": coat_ramp}, mirror=True)
    sheet.feature("head", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": coat_ramp},
                  at=(0, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK, "f": coat_ramp})
    # The beard's lower edge is ragged: every other texel of its bottom row left out, so it ends in points.
    sheet.clear(cubes=RUFF, where=lambda p: (p.fy == p.fh - 1) & (p.fx % 2 == 1))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    calm_joints(sheet)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
