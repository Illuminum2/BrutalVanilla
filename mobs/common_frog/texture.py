"""The common frog's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: frog_skin (7 shades, 0 dark .. 6 light) for the orange-brown skin, its dark blotches,
the bars on the hind legs, the dark mask behind the eye and the pupils; lynx_cream for the
pale throat, belly and upper lip; goblin_eye for the golden iris; crocodile_tongue for the
tongue and the inside of the mouth (hidden at rest, seen when the jaw opens).

Light from the top left; tops lighter, bottoms and backs darker, lighter with height; the markings are hand-drawn maps (BACK, FLANK_*, *_BARS), different on the two sides, as on
the animal. Smooth, damp skin: calm clumps, no dither.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

SKIN = ramp("frog_skin")
COAT_SKIN = {None: SKIN, "warm": ramp("frog_skin_warm"), "cold": ramp("frog_skin_cold")}
TADPOLE = ramp("tadpole_skin")
CREAM = ramp("lynx_cream")
IRIS = ramp("goblin_eye")
MOUTH = ramp("crocodile_tongue")

SKIN_CUBES = ["torso", "skull", "jaw", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left",
              "hind_foot_right", "hind_foot_left"]
EYES = ["eye_right", "eye_left"]

# Skull front, 6 x 2 (model stage's face grid): the nostrils on the top row, columns 1 and 4.
NOSTRIL = """
    s1
"""
# An eye box's front, 2 x 1: the pupil wraps the outer front corner (the eyes look forward and out), the golden
# iris on both sides of it, darker behind.
EYE = """
    s0 i1
"""
# An eye box's outer side, 2 x 1 (back texel first, as ascii prints it for the right eye).
EYE_SIDE = """
    i0 s0
"""
# The shut eye: the same texels as a lid, darker than the skin on the eye's top.
LID = """
    k2 k2
"""


# The back from above, snout (z -4) to rump, x -3 to 3: o the pale ridges from behind the eyes to the hips,
# # the dark chevron between the shoulders and the blotches, x fainter ones. The eyes stand on rows 2 and 3.
BACK = ["......",
        ".....x",
        "......",
        "..##..",
        "o#..#o",
        "o...#o",
        "o#...o",
        "o#.x.o"]
# The flanks, front (z -1) to back, top row first; the thigh hides the lower back part. The sides differ.
FLANK_RIGHT = ["...#.",
               "..#..",
               "....."]
FLANK_LEFT = ["..#..",
              ".....",
              ".#..."]
# The cross-bars on a hind leg, front to back: the side and, first, the top.
THIGH_BARS = [".#.#",
              ".##."]
SHANK_BARS = ["#..#.",
              "..#.."]


def clumped(rule, scale=1.6, seed=1, share=0.32):
    """The rule in calm clumps of fur two to six texels across: on every face a shade lighter on `share` of its
    texels, a shade darker on as many, no dither; the rule's own steps get a wavy border."""
    def painted(p):
        value, clump = rule(p) + np.zeros(len(p.x)), p.noise(scale, seed)
        value = np.floor(value + 0.5 + 0.8 * (p.noise(2.5, seed + 9) - 0.5))
        for cube, face in set(zip(p.cube, p.face)):
            on = (p.cube == cube) & (p.face == face)
            low, high = np.quantile(clump[on], [share, 1 - share])
            value[on] += (clump[on] > high) * 1.0 - (clump[on] < low)
        return value
    return painted


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def drawn(rows, row, column, mark):
    """Where a map shows `mark` at these rows and columns; beyond its edges the edge repeats."""
    grid = np.array([[ch == mark for ch in line] for line in rows])
    row, column = (np.clip(np.floor(c).astype(int), 0, n - 1) for c, n in ((row, len(grid)), (column, len(grid[0]))))
    return grid[row, column]


def skin(p):
    """The damp skin, calm, with the drawn markings: the pale ridges and dark blotches of the back, the mask, the
    cross-bars on the hind legs."""
    top, side = p.ny > 0.5, np.abs(p.nx) > 0.5
    base = 3.0
    base += top * 0.7                                # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= side * 0.3                               # sides
    base -= (p.nz > 0.5) * 0.4                       # backs
    base += (p.y - 3) / 5                            # lighter up the back, darker to the ground
    base -= is_(p, "jaw") * 0.7                      # the lower jaw a shade darker, in the head's shadow

    base = np.where(is_(p, "eye") & top, 4.0, base)

    trunk = is_(p, "torso") | is_(p, "skull")
    back = trunk & top
    base += (back & drawn(BACK, p.z + 4, p.x + 3, "o")) * 0.9
    base -= (back & drawn(BACK, p.z + 4, p.x + 3, "x")) * 1.0
    base -= (back & drawn(BACK, p.z + 4, p.x + 3, "#")) * 2.0
    torso = is_(p, "torso")
    for flank, map_ in ((p.nx > 0.5, FLANK_RIGHT), (p.nx < -0.5, FLANK_LEFT)):
        base -= (torso & flank & drawn(map_, 5 - p.y, p.z + 1, "#")) * 1.5
    # The mask: a dark patch on the side of the head from the eye back to the eardrum, above the lip.
    mask = trunk & side & (p.z > -3) & (p.z < 0) & (p.y > 4)
    base = np.where(mask, 0.6, base)
    # The faces inside the neck, seen as a thin edge where the torso overlaps the head: the shades beside them.
    base = np.where((torso & (p.nz < -0.5)) | (is_(p, "skull") & (p.nz > 0.5)), 3.0 + (p.y > 4) * 0.8, base)
    base = np.where(torso & (p.nz < -0.5) & (np.abs(p.x) > 2), 1.0, base)

    thigh, shank = (is_(p, "hind_leg") & ~is_(p, "foot")), is_(p, "hind_foot")
    for leg, bars in ((thigh, THIGH_BARS), (shank, SHANK_BARS)):
        base -= (leg & (p.ny > -0.5) & drawn(bars, ~top, lengthwise(p), "#")) * 1.6
    base -= (is_(p, "front_leg") & side & (p.y < 2) & (p.y > 1)) * 1.0   # a bar across the forearm
    return base


def lengthwise(p):
    """The texel's place along its hind leg box, 0 at the front (the box is turned, so by its share of the length)."""
    place = np.zeros(len(p))
    for cube in np.unique(p.cube):
        own = p.cube == cube
        for face in np.unique(p.face[own]):
            here = own & (p.face == face)
            z = p.z[here] - p.z[here].min()
            long = p.fh if face in ("up", "down") else p.fw
            place[here] = np.rint(z / max(z.max(), 0.1) * (long[here][0] - 1)) if face not in ("north", "south") else 0
    return place


def belly(p):
    """The pale throat and belly, darker into the joints, with a few grey speckles."""
    return 2.6 - (p.joint < 1) * 1.0 + (p.y > 1.5) * 0.3


def lip(p):
    """The pale upper lip: the skull's lowest row on its sides, under the dark mask."""
    rim = is_(p, "torso") & (p.nz < -0.5) & (np.abs(p.x) > 2) & (p.y > 3) & (p.y < 4)   # the torso's edge over it
    return (is_(p, "skull") & (p.y < 4) & (np.abs(p.nx) > 0.5)) | rim


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's (warm: pale grey-white, cold: green; the same rules on the coat's skin
    ramp); with blink=True the same with the eyes shut (lids of skin over iris and pupil). The pupils keep frog_skin's
    darkest shade in every coat."""
    sheet = Sheet(model.read())
    sheet.shade(COAT_SKIN[coat], clumped(skin, share=0.15), cubes=SKIN_CUBES + EYES)
    # Underside: the belly and the jaw's bottom, which is the throat.
    sheet.shade(CREAM, clumped(belly), cubes=["torso", "jaw"], faces="down")
    sheet.shade(CREAM, lambda p: 2.0 - (p.z > -2), where=lip)
    # Inside the mouth (the jaw's top and the skull's bottom, hidden while it is shut) and the tongue.
    sheet.shade(MOUTH, lambda p: 0.5, cubes="jaw", faces="up")
    sheet.shade(MOUTH, lambda p: np.where(p.hidden, 0.0, np.nan), cubes="skull", faces="down")   # the roof, above the jaw
    sheet.shade(CREAM, lambda p: np.where(p.hidden, np.nan, 1.0), cubes="skull", faces="down")    # the lip's underside beside it
    sheet.shade(MOUTH, clumped(lambda p: 2.2 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.5), cubes="tongue")
    # The eyes: golden iris and dark pupil, or shut.
    eye = {"i": IRIS, "s": SKIN, "k": COAT_SKIN[coat]}
    sheet.feature("eye_right", "north", LID if blink else EYE, eye, mirror=True)
    sheet.feature("eye_right", "east", LID if blink else EYE_SIDE, eye, mirror=True)
    sheet.feature("skull", "north", NOSTRIL, {"s": COAT_SKIN[coat]}, at=(1, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image


def paint_tadpole(model, coat=None):
    """The tadpole (the young form): near-black brown all over, a little paler below, and the
    tail fin a shade lighter, its tip rounded (transparent corners). Real tadpoles of the species
    look alike wherever they live, so every coat paints it the same. Its eyes are dark beads: no blink."""
    sheet = Sheet(model.read())
    body = lambda p: 2.2 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 + (p.y - 1.5) / 3
    sheet.shade(TADPOLE, clumped(body), cubes="torso")
    sheet.shade(TADPOLE, lambda p: 0.0, cubes=["eye_right", "eye_left"])
    sheet.shade(TADPOLE, clumped(lambda p: 2.6 + (p.y - 1.5) / 4), cubes="fin")
    edge = lambda p: np.abs(p.y - 1.5)             # 0 at the fin's middle, 1.5 at its top and bottom edges
    sheet.clear(cubes="fin", where=lambda p: (edge(p) > 0.9) & (p.z > 5))   # the tip rounded
    sheet.match_flush()                            # the eyes sit in the torso's corners
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
