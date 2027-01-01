"""The orca's texture: glossy blue-black above, sharp white patches below, a grey saddle.

Ramps (all existing): capercaillie_dark (blue-black, 5), badger_white (off-white, 5),
heron_plumage (greys, its middle steps for the saddle patch), crocodile_tongue (the mouth); the
calf's patches are squirrel_cream (yellowish-orange, 4) instead of white and its saddle is fainter. No pure black, no outlines.

Forms: every rule works on the main model's coordinates. A form's texel is mapped there first,
along the body piecewise between its anchors (melon tip, trunk front and back, peduncle end, fluke
tip; build.layout), across and up by the trunk's width and depth, so the pattern sits on the
female and the calf where it sits on the male.

The pattern, in model space (z from the melon -50 to the fluke 52, y up from the belly 0):
  white  the lower jaw up to the mouth line and the throat; the belly between the pectorals, narrowing
         to a band behind them; the flank lobes, fingers that sweep up and back from the belly over the
         rear trunk and tail stock with black below their tips; the fluke's underside; the eye patch, a
         lying oval above and behind the eye on the skull's side
  grey   the saddle behind the dorsal fin, over the back and a little down both sides
  black  everything else, the fins included
The orca's borders are crisp, so each is a drawn curve that only wobbles by noise (under half a
texel), and the shades within a colour are calm clumps, not dithered.
"""

from itertools import product

import numpy as np
from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

BLACK = ramp("capercaillie_dark")   # 0..4
WHITE = ramp("badger_white")        # 0..4
GREY = ramp("heron_plumage")        # 0..7, steps 1..3 used
CREAM = ramp("squirrel_cream")      # 0..3, the calf's patches
MOUTH = ramp("crocodile_tongue")    # 0..3

FINS = ["fin_top_back", "fin_top_edge"] + [f"{box}_{fin}_{side}" for fin in ("fin", "lobe") for side in ("right", "left")
                                           for box in ("root", "blade", "tip")]

MAIN = dict(anchors=[-50, -30, 10, 44, 52], w=20, h=22)
form = MAIN    # the measures of the model being painted (paint sets it)


def mottled(rule, spread=2.2, scale=2.8, speckle=0.03, seed=37):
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


def Z(p):
    return np.interp(p.z, form["anchors"], MAIN["anchors"])


def Y(p):
    return p.y * MAIN["h"] / form["h"]


def X(p):
    return p.x * MAIN["w"] / form["w"]

EYE_Z = -41     # the middle of the eye on the skull's side: 9 texels behind the melon tip


# The eye patch on the skull's side: a lying oval whose rear end sits a little higher, up to the
# chest; front at the left, the top row first.
PATCH = {
    None: ("....#####..",
           "..########.",
           "##########.",
           ".#######..."),
    "young": ("..####.",
              "######.",
              ".####.."),
}


def wobble(p, seed, amount=0.45):
    """A border that runs a little either way, in clumps, so a patch's edge is not ruled."""
    return amount * (p.noise(3.0, seed) - 0.5) * 2


def clumps(rule, amount=1.8, scale=2.4, seed=0):
    """The rule's steps with clumps of the neighbouring ones, their edges frayed a little by a texel's grain."""
    return lambda p: np.floor(rule(p) + amount * (p.noise(scale, seed) - 0.5) + 0.45 * (p.grain(seed) - 0.5) + 0.5)


def belly_half(z):
    """Half the width of the white on the underside, along the body."""
    return np.interp(z, [-50, -26, -18, -10, -2, 6, 14, 22, 30], [10, 10, 7, 4, 4, 7, 7, 4, 0])


def throat_top(z):
    """How high the white reaches up the sides of the chest, from the mouth line down to the belly."""
    return np.interp(z, [-31, -28, -24, -18, -12], [7.5, 6, 3.5, 1.5, -1])


def lobe(z):
    """The flank lobe's lower and upper edge: a finger that sweeps up and back."""
    return (np.interp(z, [9, 13, 18, 23, 27], [-1, 2, 6.5, 9.5, 11.5]),
            np.interp(z, [-6, -1, 5, 11, 17, 23, 27], [-1, 2, 6, 10, 12.5, 13, 11.5]))


def is_white(p):
    side = np.abs(p.nx) > 0.5
    bottom = p.ny < -0.5
    z, y = Z(p), Y(p)
    fluke_under = (np.char.find(p.cube.astype(str), "lobe") >= 0) & bottom & (p.fy > 0) & (p.fy < p.fh - 1) & (np.abs(X(p)) < 11.5)
    under = bottom & (np.abs(X(p)) < belly_half(z) + wobble(p, 3)) & ~np.isin(p.cube, ["skull", "melon"])
    low, high = lobe(z)
    upright = (side | (p.nz != 0)) & ~np.isin(p.cube, ["skull", "melon"])
    flank = upright & (y < high + wobble(p, 4)) & (y > low + wobble(p, 7)) & (z < 27)
    throat = upright & (y < throat_top(z) + wobble(p, 8))
    chin = (p.cube == "jaw") & (bottom | (y < np.interp(z, [-41, -33], [8, 6])))
    rows = PATCH["young" if form["h"] < MAIN["h"] else None]
    col = np.floor(p.z - form["z0"]).astype(int) + len(rows[0])
    row = len(rows) - 1 - (np.floor(p.y).astype(int) - form["mouth_y"] - 1 - len(rows))
    on = (p.cube == "skull") & side & (row >= 0) & (row < len(rows)) & (col >= 0) & (col < len(rows[0]))
    patch = on & (np.array([list(r) for r in rows])[np.clip(row, 0, len(rows) - 1), np.clip(col, 0, len(rows[0]) - 1)] == "#")
    return ~np.isin(p.cube, FINS) & (under | flank | throat | chin | patch) | fluke_under


def is_saddle(p):
    """Measured from the middle of the back over its edge and down the side, so the saddle hangs over both."""
    out = np.abs(X(p)) + 22 - Y(p)
    reach = np.interp(Z(p), [1, 4, 8, 12, 16, 20, 25], [0, 6, 12, 15, 14, 9, 0])
    return ~np.isin(p.cube, FINS) & (p.ny > -0.5) & (out < reach + wobble(p, 6))


def black(p):
    """Glossy: lighter with height and on tops (the sheen), darker under."""
    return 0.5 + np.minimum(Y(p), 22) / 22 + 0.6 * (p.ny > 0.5) - 0.3 * (p.ny < -0.5)


def white(p):
    return 2.7 + Y(p) / 20 + 0.6 * (p.ny > 0.5) - 0.5 * (p.ny < -0.5)


def paint_mouth(sheet, m):
    """Inside the mouth, seen only while the jaw is open (attack): a pink floor and roof, darker
    towards the throat, in a ring of teeth that stand one by one, the upper ones over the lower gaps."""
    half, front = m["jaw"][0] / 2, m["melon_z"] + 1
    floor = lambda p: (p.cube == "jaw") & (p.ny > 0.5)
    roof = lambda p: np.isin(p.cube, ["skull", "melon"]) & (p.ny < -0.5)
    within = lambda p, inset: (np.abs(p.x) < half - inset) & (p.z > front + inset)
    sheet.shade(BLACK, 1, where=roof)
    sheet.shade(MOUTH, lambda p: np.clip(np.floor(1.9 - (p.z - front) / 9), 0, 1), where=lambda p: (floor(p) | roof(p)) & within(p, 1))
    along = lambda p: np.floor(np.where(p.z < front + 2, np.abs(p.x), p.z - front)) + roof(p)
    sheet.shade(MOUTH, 2, where=lambda p: floor(p) & (np.abs(p.x) < half - 4) & (p.z > front + 4))     # the tongue
    sheet.shade(WHITE, 4, where=lambda p: (floor(p) | roof(p)) & within(p, 1) & ~within(p, 2) & (along(p) % 2 == 0)
                & (p.z < front + 0.7 * m["skull"][2]))


def paint(mob, measures=MAIN, young=False, blink=False):
    global form
    form = measures
    sheet = Sheet(mob.read())
    top = lambda p: (p.ny > 0.5).astype(float)
    sheet.shade(BLACK, lambda p: np.clip(mottled(black)(p), top(p), 2 + top(p)))
    if young:   # the calf's patches: the cream ramp has a step less, so one lower
        sheet.shade(CREAM, lambda p: np.clip(mottled(lambda q: white(q) - 1, spread=1.6)(p), 1, 3), where=is_white)
    else:
        sheet.shade(WHITE, lambda p: np.clip(mottled(white, seed=1)(p), 1, 3 + (p.nz < -0.5)), where=is_white)
    sheet.shade(GREY, clumps(lambda p: 1.5 if young else 2.5, seed=2), where=is_saddle)
    # the blowhole, a dark slot on top of the head
    sheet.shade(BLACK, 0, where=lambda p: (p.cube == "skull") & (p.ny > 0.5) & (np.abs(p.x) < 2) & (np.floor(p.z) == form["z0"] - 4))
    # the eye, 2 x 2 in the black just below the front of the eye patch: darkest, with the glint of the
    # wet eye at its upper front, in a lighter rim so it stands out of the black. Blink: a lid a step
    # darker than the rim over a dark lash line; the white patch above is skin, not the eye, and stays
    ez = int(round(float(np.interp(EYE_Z, MAIN["anchors"], form["anchors"]))))
    ey = form["mouth_y"] + 3
    out = lambda p: (np.maximum(np.abs(p.z - ez), np.abs(p.y - ey)), np.abs(p.z - ez) + np.abs(p.y - ey))
    socket = lambda p: (p.cube == "skull") & (np.abs(p.nx) > 0.5) & ~is_white(p)
    eye = lambda p: socket(p) & (out(p)[0] < 1)
    sheet.shade(BLACK, 2, where=lambda p: socket(p) & (out(p)[0] < 2) & (out(p)[1] < 2.5))
    if blink:
        sheet.shade(BLACK, lambda p: 1.0 * (p.y > ey), where=eye)
    else:
        sheet.shade(BLACK, lambda p: 4.0 * ((p.y > ey) & (p.z < ez)), where=eye)
    paint_mouth(sheet, form)
    sheet.match_flush()
    return sheet.image
