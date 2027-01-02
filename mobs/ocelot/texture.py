"""The ocelot's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (the lynx's, they fit): lynx_fur (7 shades, 0 dark .. 6 light) for the golden-tawny coat,
lynx_cream (5) for the belly, throat, chin, muzzle and the rims under the eyes, lynx_dark (4) for the
blotch rims, stripes, spots, tail rings and ear backs, goblin_eye (3, amber) for the eyes.

The markings, drawn by hand as maps, different on the two flanks: along the upper flank a chain of open
rosettes drawn out lengthwise (a dark rim round a centre a step darker than the coat), small solid spots
below them towards the belly; broken lines along the back; bars and spots down the legs; two dark
stripes over the pale cheek and two lines from the brows to the nape; even dark rings
along the whole tail and a dark tip; black ear backs with the pale spot. Light from the top left; tops lighter,
bottoms and backs darker; one shade darker where boxes meet; broad quiet patches between the markings.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")

TAILS = ["tail", "tail_tip"]
LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left"]
# The kitten's body lies lower: its heights are lifted to the adult's before the rules read them
# (the body 2 lower, the head 3), it begins 1 further back, and its tail starts at y 6, z 4 (the
# adult's at y 9, z 5). Its markings are blurred: the blotch rims and spots a step paler (dark 3 for
# 2), the blotch centres a step nearer the coat.
FORMS = {False: {"body_lift": 0, "head_lift": 0, "tail_root": (8, 5), "tail_tip": 7.5, "body_top": 9, "body_front": -5, "mark": 2, "centre": 2},
         True: {"body_lift": 2, "head_lift": 3, "tail_root": (5, 4), "tail_tip": 4, "body_top": 8, "body_front": -4, "mark": 3, "centre": 3}}
form = FORMS[False]   # set by paint()
HEAD = ["head", "muzzle", "ear_right", "ear_left"]


def height(p):
    """The texel's height as on the adult."""
    return p.y + np.where(np.isin(p.cube, HEAD), form["head_lift"], form["body_lift"])

# The markings, drawn by hand: "#" a dark rim, stripe or solid spot, "o" the centre of a rosette, "c" pale.
# The flanks (y 8 down to 5) and the back (from the right edge to the left), from the shoulders to the
# rump (the neck inside the shoulders wears the same): open rosettes of uneven length in a chain, small spots below them, broken lines along the spine.
FLANKS = {
    1: (".##...###..",
        "#oo#.#ooo#.",
        ".##...##..#",
        "....#....#."),
    -1: ("..##...##..",
         ".#oo#.#ooo#",
         "..#....##..",
         "#...#.....#"),
}
BACK = ("....#....#.",
        ".##..##..##",
        "...........",
        "......#....",
        ".##.##..##.",
        "#......#...")
# The legs, the lowest rows bare for the toes: the outer sides, the front and the back (mirrored left and right,
# as the kitten's legs touch in the middle).
FRONT_LEG = ("..", "##", "..", ".#", "..")
HIND_LEG = ("#.", "..", "##", "..", "..")
LEG_ENDS = ("..", "..", "..", "#.", "..")
# The head's sides (y 10 down to 6, front to back): two dark stripes over a pale cheek, one from the
# eye's corner, one from the mouth. Its top, front to back: the two lines from the brows to the nape.
CHEEK = ("....",
         "#...",
         "c##.",
         "cc..",
         "c##.")
CROWN = (".#..#.",
         ".#..#.",
         ".#..#.",
         "......")

# Head front, 6 x 5, from the model's face grid: eyes on row 1 (y 9), columns 0-1 and 4-5, amber
# with the pupil inside; a pale brow over the pupil, which parts it from the crown's stripe, and the
# pale rim under the eye.
EYE = """
    f3 c4
    e2 d1
    c3 f3
"""
LID = """
    f3 c4
    f2 f1
    c3 f3
"""
# Muzzle front, 4 x 2: the dark nose on the bridge, pale whisker pads beside it; the pale chin with
# the dark mouth line.
NOSE = """
    c3 d2 d2 c3
    c4 c2 c2 c4
"""
# Ear front (the inner ear, 2 x 2): pale fur inside a darker rim; row 0 at the top.
EAR_INNER = """
    d2 d2
    c2 c3
"""
# Ear back (2 x 2): black with the pale spot ocelots have there.
EAR_BACK = """
    d1 d1
    c3 d1
"""


GRAIN = 14   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.3, seed=GRAIN)
    return 1.0 * (n > 0.6) - 1.0 * (n < 0.4)


def fur(p, mottle=0.8):
    """The golden coat everywhere: orientation, height, joints."""
    base = 3.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += np.isin(p.cube, ["body", "neck"]) & (np.abs(p.nx) > 0.5) & (height(p) > 5)   # the flanks' light ground, so the rosettes' centres show
    base += (height(p) - 7) / 8                            # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (height(p) > 2) & ~np.isin(p.cube, ["body", "neck"])   # occlusion where boxes meet (not
                                                     # at the feet; on the trunk it stood as a dark bar behind the head)
    base += mottle * clumps(p)
    return base


def cream_area(p):
    """The pale underside and face: belly, throat, chin, muzzle, the legs' insides."""
    body = p.cube == "body"
    belly = body & ((p.ny < -0.5) | ((height(p) < 5) & (np.abs(p.nx) > 0.5)))   # the bottom and the lowest row of the flanks
    throat = body & (p.nz < -0.5) & (height(p) < 8) & (np.abs(p.x) < 2) | (p.cube == "neck") & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    chin = (p.cube == "head") & (p.ny < -0.5)
    inner_legs = np.isin(p.cube, LEGS) & (p.nx * p.x < -0.1)               # the faces towards the mob's middle
    return belly | throat | muzzle | chin | inner_legs


def cream(p):
    return np.maximum(2.0, 2.7 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (height(p) - 6) / 6)


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def drawn(rows, letters, row, column):
    """The texels of a map that hold one of the letters, at these rows and columns; nothing beyond its edges."""
    grid = np.array([[ch in letters for ch in line] for line in rows])
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def markings(p, letters):
    """The coat's markings on flanks, back, neck and legs; none on the cream."""
    side, top, end = np.abs(p.nx) > 0.5, p.ny > 0.5, np.abs(p.nz) > 0.5
    down, along = form["body_top"] - 1 - cell(height(p)), cell(p.z) - form["body_front"]
    flank = np.where(p.nx > 0, drawn(FLANKS[1], letters, down, along), drawn(FLANKS[-1], letters, down, along))
    body = np.isin(p.cube, ["body", "neck"]) & np.select([side, top], [flank, drawn(BACK, letters, 2 - cell(p.x), along)], False)
    down = 4 - cell(height(p))
    leg = np.isin(p.cube, LEGS) & np.select(
        [side & (p.z < 0), side, end],
        [drawn(FRONT_LEG, letters, down, p.fx), drawn(HIND_LEG, letters, down, p.fx),
         drawn(LEG_ENDS, letters, down, np.where(p.x > 0, p.fx, 1 - p.fx))], False)
    return (body | leg) & ~cream_area(p)


def face(p, letters):
    """The markings of the head's sides, from the eye back, and of its top."""
    head, along = p.cube == "head", cell(p.z) - form["body_front"] + 3
    return head & np.select([np.abs(p.nx) > 0.5, p.ny > 0.5],
                            [drawn(CHEEK, letters, 10 - cell(height(p)), along),
                             drawn(CROWN, letters, along, cell(p.x) + 3)], False)


def tail_rings(p):
    """Dark rings one texel wide, every second texel from 2 out from the root, and a dark tip."""
    d = np.hypot(p.y - form["tail_root"][0], p.z - form["tail_root"][1])
    return (d > 2) & ((np.mod(np.floor(d), 2) == 1) | (d > form["tail_tip"]))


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
    """One tone per column where the legs meet the body in front and behind, and the same inner edge on both legs."""
    belly = sheet.cube("body").from_[1]
    for legs, way in ((LEGS[:2], -1), (LEGS[2:], 1)):
        same_tone(sheet, lambda p: np.isin(p.cube, ["body", *legs]) & (p.nz * way > 0.5) & (np.abs(p.y - belly) < 2),
                  legs, lambda x, y, z: (x, belly + 0.5, z))
        same_tone(sheet, lambda p: (p.cube == legs[1]) & (np.abs(p.nz) > 0.5) & (p.x > -1), legs[:1], lambda x, y, z: (-x, y, z))


def paint(model, blink=False, young=False):
    """Paint the main texture, or the kitten's with young=True; with blink=True the same with the
    eyes shut."""
    global form
    form = FORMS[young]
    sheet = Sheet(model.read())
    sheet.shade(FUR, lambda p: np.round(fur(p)))   # quiet patches: dithered they were a checker among the rosettes
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(FUR, lambda p: np.round(fur(p, mottle=0.0)), cubes="head",
                faces=["north", "east", "west"])
    sheet.shade(CREAM, break_up(lambda p: cream(p) + 0.7 * clumps(p), shift=0.3, speckle=0.0), where=cream_area)
    sheet.shade(FUR, form["centre"], where=lambda p: markings(p, "o"))   # the blotch centres: one flat step, the flank keeps its 7 colours
    sheet.shade(DARK, form["mark"], where=lambda p: markings(p, "#"))   # one flat step: thin rims
    sheet.shade(CREAM, 3, where=lambda p: face(p, "c"))
    sheet.shade(DARK, 1, where=lambda p: face(p, "#"))
    sheet.shade(DARK, break_up(1.6, shift=0.5, speckle=0.0), cubes=TAILS, where=tail_rings)
    sheet.shade(DARK, break_up(1.6, shift=0.6, speckle=0.0), cubes=EARS, faces=["up", "east", "west"])
    sheet.shade(FUR, 4, cubes=EARS, faces=["east", "west"], where=lambda p: p.fy == 1)   # the ear's root in the head's colour
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("head", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": FUR},
                  at=(0, 0), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    calm_joints(sheet)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
