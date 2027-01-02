"""The tiger's texture, painted by rules in model space (docs/texturing.md).

The boxes are few; the tiger is in the paint: the black stripes, drawn by hand as maps, running down
the flanks from the back, forking and breaking off, closer on the rump, bands on the thighs and rings
on the tail with a black tip; the white belly, throat, inner legs, cheeks, cheek ruffs, chin and the spots over the eyes; the
black ear backs with their white spot.

Ramps: tiger_fur (7 shades, 0 dark .. 6 light) for the orange coat, lynx_dark (4, warm near-black)
for the stripes, ear backs and pupils, badger_white (5) for the white parts, goblin_eye (3, amber)
for the eyes, crocodile_tongue (4) for the pink nose pad.

Forms and coats (build.py, BODY and COATS): every rule reads the model's measures from G, so it fits
the old tiger and the cub. The old tiger: the coat on lynx_fur (greyer, faded), hip bones and a
hollow flank, pale scars on the face. The cub: a looser, fluffier coat. The
pale coat (the white tiger): lynx_cream fur, panda_brown stripes, heron_plumage blue-grey eyes. The
snow coat (the Amur tiger): the orange a step paler, the stripes wider apart and shorter, the long
cheek and throat fringe (coat_snow_ruff) white with a ragged edge. Light from the top left; tops lighter,
bottoms and backs darker, darker towards the belly; one shade darker where boxes meet; clumped
noise everywhere, different on the two flanks.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("tiger_fur")
DARK = ramp("lynx_dark")
WHITE = ramp("badger_white")
EYE_RAMP = ramp("goblin_eye")
NOSE_RAMP = ramp("crocodile_tongue")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
TAIL = ["tail", "tail_mid", "tail_tip"]
RUFFS = ["ruff_right", "ruff_left"]
FRINGE = "coat_snow_ruff"
LYNX = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
BROWN = ramp("panda_brown")
BLUE = ramp("heron_plumage")[1:4]   # 454c59 5b6371 707b89: the white tiger's grey-blue eye

# The model's measures (build.py passes them; these are the adult's): the back line, half the body's
# width, the chest's and the rump's undersides, the skull's front and underside, the tail's pivot
# (y, z) and its segments' pivot-to-pivot lengths.
ADULT = dict(back=15, half=5, belly=7, rump_belly=8, skull_front=-16, skull_bottom=8, tail_pivot=(13, 9),
             tail_steps=(5, 5, 5), fore_front=-10, hind_front=5)
ADULT_FRONT = -11            # the adult chest's front: the stripe maps' first column
G = dict(ADULT)
STYLE = dict(form=None, coat=None)

# The tail's segments in the rest pose (build.py: pivots, and pitches 60, -25, -25): each segment's
# pivot in model space, its direction, and the arc length along the tail where it starts.
_DIRS = [60, 35, 10]                   # each segment's total pitch, degrees


def _segments():
    out, pivot, arc = {}, np.array(G["tail_pivot"], dtype=float), 0.0
    for cube, total, length in zip(TAIL, _DIRS, G["tail_steps"]):
        d = np.array([-np.sin(np.radians(total)), np.cos(np.radians(total))])
        out[cube] = (pivot, d, arc)
        pivot, arc = pivot + length * d, arc + length
    return out


SEGMENTS = _segments()


# The face: the left half of the skull's front (columns 0..3, rows y 13..8, top first), mirrored to
# the right. f the coat, d black, c white, e the amber eye; '..' is left as the rule painted it
# (hidden behind the muzzle and jaw). From the face grid in build.py.
FACE = """
    f3 d1 f4 d1
    f3 c4 c4 f4
    c3 e2 d1 f4
    c3 c4 .. ..
    d1 c3 .. ..
    c3 c3 .. ..
"""
FACE_BLINK = """
    f3 d1 f4 d1
    f3 c4 c4 f4
    c3 f2 f2 f4
    c3 c4 .. ..
    d1 c3 .. ..
    c3 c3 .. ..
"""
# The muzzle's front, 4 x 2: the pink nose pad between white whisker pads, the dark mouth line.
NOSE = """
    c4 n1 n1 c4
    c3 d1 d1 c3
"""
# The ears: white fur inside a dark rim at the front; black behind with the white spot (the back's
# lower row lies against the chest's front and is hidden: the spot goes on the top row).
EAR_FRONT = """
    d1 c3
    c3 c4
"""
EAR_BACK = """
    c4 d1
"""


GRAIN = 7   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.3, seed=GRAIN)
    return 1.0 * (n > 0.6) - 1.0 * (n < 0.4)


def fur(p):
    """The orange coat everywhere: orientation, height, joints."""
    base = 3.6
    base += (p.ny > 0.5) * 0.6                       # tops (calm, so the stripes read: note 5)
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    nape = (p.cube == "skull") & (p.nz > 0.5)       # bared when the head goes down: as the rest of the head
    base -= (p.nz > 0.5) * 0.8 * ~nape               # backs
    base += (p.y - G["back"] * 2 / 3) / (G["back"] * 0.6)   # lighter along the back, darker towards the paws
    if STYLE["coat"] == "snow":
        base += 0.7                                  # the Amur's paler orange
    if STYLE["form"] == "old":
        body = np.isin(p.cube, ["chest", "rump"]) & (np.abs(p.nx) > 0.5)
        base -= 0.8 * (body & (np.abs(p.z - 0.5) < 1.5) & (p.y > G["belly"] + 2))   # the hollow flank before the hip
        base += 0.8 * ((p.cube == "rump") & (np.abs(p.x) > G["half"] - 2) & (p.y > G["back"] - 2)
                       & (np.abs(p.z - 3) < 1.5))    # the hip bones, under the skin
        base += 0.6 * ((p.ny > 0.5) & np.isin(p.cube, ["chest", "rump"]) & (np.abs(p.x) < 1))   # the spine
    base -= (p.joint < 1) & (p.y > 2) & ~nape                # occlusion where boxes meet (not at the feet)
    base += 0.8 * clumps(p)
    return base


def white_area(p):
    """The white underside and face: belly, throat, inner legs, cheeks, ruffs, chin, muzzle sides."""
    body = np.isin(p.cube, ["chest", "rump"])
    edge = np.where(p.cube == "rump", G["rump_belly"], G["belly"]) + 1
    belly = body & ((p.ny < -0.5) | ((p.y < edge) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < G["belly"] + 4)
    inner_leg = np.isin(p.cube, LEGS) & (p.nx * np.sign(p.x) < -0.5)        # the faces towards the other leg
    leg_back = (np.isin(p.cube, ["front_leg_right", "front_leg_left"]) & (p.nz > 0.5)
                & (p.y < (G["belly"] + 1) * 5 / 8))
    skull = p.cube == "skull"
    cheeks = skull & (np.abs(p.nx) > 0.5) & (p.y < G["skull_bottom"] + 3)  # the lower sides of the head
    if STYLE["form"] == "young":
        cheeks &= p.z < G["skull_front"] + 3         # the back of the cub's crosses the shoulder at a meal
    chin = skull & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (np.abs(p.nx) > 0.5)
    return (belly | throat | inner_leg | leg_back | cheeks | chin | muzzle
            | np.isin(p.cube, RUFFS + ["jaw", FRINGE]))


def white(p):
    value = 2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.6 + (p.y - 8) / 10 + 0.7 * clumps(p)
    if STYLE["form"] == "old":
        value -= 0.5                                 # greyer with age
    return value


# The stripes, drawn by hand as maps of whole texels ("#" dark), in the coordinates neighbouring faces
# share, so a stripe meets its continuation at every edge. As on the animal: one or two texels wide,
# few on the shoulder, close on the haunch, forking, breaking off and tapering towards the belly.
# Columns run from the breast (z -11) to the rump (z 9); the cub's shorter body reads a slice of them.

# The flank, from the back line down.
FLANK = ("..#...##...#..##..#.#",
         "..#...##..##..##..#.#",
         "..##...#..#..#.#..#.#",
         "...#...#..#..#.#.##.#",
         "...#..##..#..#..#.#..",
         "......#...##....#.##.",
         "......#....#..#.#..#.")
# The back from above, from the right edge (which is the flank's top row) to the left.
BACK = ("..#...##...#..##..#.#",
        "..#...#....#..#...#.#",
        "..#...#...##..#..##.#",
        ".##...#...#...#..#..#",
        ".#....#...#..##..#..#",
        ".#.......##..#...#..#",
        "..#...#..#...##..##.#",
        "..#...#..##...#...#.#",
        "..#...##..##..#...#.#",
        "..#...##...#..##..#.#")
# The Amur's: wider apart, thinner, shorter.
SNOW_FLANK = ("..#....#...#...#...#.",
              "..#....#...#...##..#.",
              ".......#..##....#..#.",
              ".......#..#.....#.##.",
              "..........#...#...#..",
              "..............#......",
              ".....................")
SNOW_BACK = ("..#....#...#...#...#.",
             "..#....#...#...#...#.",
             "..#...##...#..##...#.",
             "......#....#..#...##.",
             "..#...#...##..#...#..",
             "..#.......#...#...#..",
             ".##....#..#...##..#..",
             ".#.....#..##...#..##.",
             "..#....#...#...#...#.",
             "..#....#...#...#...#.")
# One buttock on the rump's back, from its edge to the tail: the last flank stripe goes on round the corner.
BUTTOCK = ("#....", "#....", "##...", "..##.", ".....", "##...", ".....")
# The legs, going round from the inner front corner: front face, outer side (front to back), back face.
# The thighs are banded, the forelegs nearly plain.
FRONT_LEG = ("............",
             "............",
             "............",
             ".#.......##.",
             "......####..")
HIND_LEG = ("............",
            "...###......",
            ".....####...",
            "............",
            "..####....#.",
            "............",
            "......###...")
# The skull's side from its front, and its top, front row first, from edge to edge.
CHEEK = ("..#..#",
         "..##.#",
         "....##",
         "...##.",
         "#.....",
         "......")
CROWN = (".#.##.#.",
         "........",
         "##....##",
         "..####..",
         "........",
         "........")
# The cheek ruff's outer side, front to back: an orange root and back edge (which crosses the shoulder when the
# head goes down), the black crescent on the white.
RUFF = ("f#f", ".#f", ".#f", "..f")
# The tail's rings: the dark texels along its 15, the last ones the black tip.
RINGS = (1, 4, 5, 9, 10, 12, 13, 14, 15)     # one over each joint, so that nothing shows where two segments cross


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def drawn(rows, row, column, mark="#"):
    """The marked texels of a map at these rows and columns; nothing beyond its edges."""
    grid = np.array([[ch == mark for ch in line] for line in rows])
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def body_stripes(p):
    """The flanks, the back and the buttocks, down to a texel above the white belly."""
    flank, over = (SNOW_FLANK, SNOW_BACK) if STYLE["coat"] == "snow" else (FLANK, BACK)
    row, column = G["back"] - 1 - cell(p.y), cell(p.z) - ADULT_FRONT
    in_from_edge = G["half"] - 1 - cell(np.abs(p.x))
    across = np.where(p.x > 0, in_from_edge, len(over) - 1 - in_from_edge)
    marks = np.select([np.abs(p.nx) > 0.5, p.ny > 0.5, p.nz > 0.5],
                      [drawn(flank, row, column), drawn(over, across, column), drawn(BUTTOCK, row, in_from_edge)], False)
    front = p.z.min(where=p.cube == "chest", initial=0)
    side = np.abs(p.nx) > 0.5
    collar = (p.z < front + 2 + side) & (side | (np.abs(p.x) < G["half"] - 1))   # where skull and ruffs cross
    return np.isin(p.cube, ["chest", "rump"]) & marks & (p.y > G["belly"] + 1) & ~collar


def leg_stripes(p):
    """Broken bands round the outside of the legs: the thighs' run on into the haunch's stripes."""
    hind = p.z > 0
    top = np.where(hind, G["rump_belly"], G["belly"])
    out = cell(np.abs(p.x)) - (G["half"] - 4)
    side = cell(p.z) - np.where(hind, G["hind_front"], G["fore_front"])
    outer = p.nx * np.sign(p.x) > 0.5
    column = np.select([p.nz < -0.5, outer, p.nz > 0.5], [out, 4 + side, 11 - out], -1)
    row = top - cell(p.y)
    return np.isin(p.cube, LEGS) & np.where(hind, drawn(HIND_LEG, row, column), drawn(FRONT_LEG, row, column))


def head_stripes(p):
    """The lines over the crown and down the cheeks, and the crescent on the ruffs."""
    skull = p.cube == "skull"
    down, back = G["skull_bottom"] + 5 - cell(p.y), cell(p.z) - G["skull_front"]
    side = np.abs(p.nx) > 0.5
    skull &= (STYLE["form"] != "young") | (back < 3)     # none at the back of the cub's, which lies against the chest
    ruff = np.isin(p.cube, RUFFS) & side & drawn(RUFF, down - 2, back - 2)
    return ((skull & side & drawn(CHEEK, down, back)) | ruff
            | (skull & (p.ny > 0.5) & drawn(CROWN, back, cell(p.x) + 4)))


def ruff_root(p):
    """The coat's orange running out over the ruff's upper edge."""
    down, back = G["skull_bottom"] + 5 - cell(p.y), cell(p.z) - G["skull_front"]
    return np.isin(p.cube, RUFFS) & ((p.ny > 0.5) | ((np.abs(p.nx) > 0.5) & drawn(RUFF, down - 2, back - 2, "f")))


def tail_stripes(p):
    """Rings of uneven width, and the black tip."""
    arc = np.full(p.y.shape, -1.0)
    for cube, (pivot, d, start) in SEGMENTS.items():
        s = (p.y - pivot[0]) * d[0] + (p.z - pivot[1]) * d[1]
        arc = np.where(p.cube == cube, start + s, arc)
    return np.isin(p.cube, TAIL) & np.isin(cell(arc * sum(ADULT["tail_steps"]) / sum(G["tail_steps"])), RINGS)


def scars(p):
    """The old tiger's scars: a few pale lines over the muzzle side and the cheek, and a nick across
    the right brow, different on each side."""
    yb, zf = p.y - G["skull_bottom"], p.z - G["skull_front"]
    skull = (p.cube == "skull") & (np.abs(p.nx) > 0.5)
    cheek = skull & (np.abs(yb + zf - np.where(p.x > 0, 4, 5)) < 0.5) & (zf < 3)
    muzzle = (p.cube == "muzzle") & (p.nx > 0.5) & (np.abs(p.z - G["skull_front"] + 1.5) < 0.5)
    brow = (p.cube == "skull") & (p.ny > 0.5) & (np.abs(p.x - 2) < 0.5) & (zf < 3)
    return cheek | muzzle | brow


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



def paint(model, geo=None, form=None, coat=None, blink=False):
    """Paint the texture of a model (the measures geo from build.py; None for the adult's), its form
    and coat; with blink=True the same with the eyes shut."""
    global SEGMENTS
    G.clear()
    G.update(geo or ADULT)
    STYLE.update(form=form, coat=coat)
    SEGMENTS = _segments()
    fur_ramp = FUR
    if coat == "pale":
        fur_ramp = CREAM
    elif form == "old":
        fur_ramp = LYNX                              # faded, greyer
    dark = BROWN if coat == "pale" else DARK
    eye = BLUE if coat == "pale" else EYE_RAMP
    steps = len(fur_ramp) - 1
    on_ramp = lambda rule: (lambda p: rule(p) * steps / 6)   # fur() is written for 7 shades
    shift = 0.5 if form == "young" else 0.3         # the cub's fluffier coat

    sheet = Sheet(model.read())
    sheet.shade(fur_ramp, break_up(on_ramp(fur), shift=shift, speckle=0.0))
    # The flanks a little calmer: with the stripes and the white belly edge they stay within 7 colours.
    sheet.shade(fur_ramp, break_up(on_ramp(fur), shift=0.9 * shift, speckle=0.0), cubes=["chest", "rump"],
                faces=["east", "west"])
    sheet.shade(WHITE, break_up(white, shift=0.3, speckle=0.0), where=white_area)
    sheet.shade(fur_ramp, break_up(on_ramp(fur), shift=0.5, speckle=0.0), where=ruff_root)
    stripe = lambda p: body_stripes(p) | leg_stripes(p) | head_stripes(p) | tail_stripes(p)
    # The stripes are one flat step on the sides and one lighter on tops: thin bands, the coat varies around them.
    sheet.shade(dark, lambda p: 1 + (p.ny > 0.5), where=stripe)
    sheet.shade(dark, break_up(1.4, shift=0.5, speckle=0.0), cubes=["ear_right", "ear_left"],
                faces=["up", "east", "west"])
    if form == "old":
        sheet.shade(WHITE, lambda p: 1.0 + 0 * p.y, where=scars)
    # The snow coat's fringe (in every model, shown with that coat only): its lower edge ragged, long
    # fur and not a cut edge.
    sheet.clear(cubes=[FRINGE], where=lambda p: (p.y < G["skull_bottom"] - 1) & (p.noise(1.0, seed=41) > 0.55))
    sheet.feature("ear_right", "north", EAR_FRONT, {"c": WHITE, "d": dark}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": WHITE, "d": dark}, mirror=True)
    sheet.feature("skull", "north", FACE_BLINK if blink else FACE,
                  {"e": eye, "d": dark, "c": WHITE, "f": fur_ramp if steps == 6 else _seven(fur_ramp)}, mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": WHITE, "d": dark, "n": NOSE_RAMP})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    same_tone(sheet, lambda p: (p.cube == "skull") & (p.ny > 0.5) & (p.z > sheet.cube("skull").to[2] - 2), ["chest"],
              lambda x, y, z: (x, y, z))     # the back of the head, which goes into the shoulders in the bite
    if coat != "snow":                  # above the forelegs, which swing through; the snow coat's white fringe hangs there
        same_tone(sheet, lambda p: (p.cube == "chest") & (p.nz < -0.5) & (p.y < G["belly"] + 2) & (np.abs(p.x) > 1),
                  ["front_leg_right", "front_leg_left"], lambda x, y, z: (x, y, z))
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image


def _seven(colours):
    """A ramp of fewer shades read with the face template's 0..6 digits: each digit the nearest shade."""
    n = len(colours) - 1
    return [colours[round(i * n / 6)] for i in range(7)]
