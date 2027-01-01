"""The reticulated giraffe's texture, painted by rules in model space (docs/texturing.md).

Ramps: red_deer_coat (steps 2-6) for the chestnut patches, lynx_cream (1-4) for the near-white
net between them, the pale belly, lower legs and inner ears, lynx_dark (0-2) for the hooves,
eyes, nostrils, mane and tail tuft.
The reticulated pattern is a Voronoi net over the model's surface: patch centres spread over the
visible texels (large on body and neck, smaller on the legs, small on the face), an even net of
about 1.2 texels where a texel is near the border of two patches, measured along its face. The
net widens down the legs, so the patches shrink to the knee and give way to pale stockings.
Tops lighter, bottoms and backs darker, every third patch a step lighter; inside a patch and on the pale
legs the shade lies in calm clumps of neighbouring tones. The face is drawn by hand: a
chestnut crown and cheek, a pale ring under the eye, a pale muzzle with a brown bridge.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

PATCH = ramp("red_deer_coat")[2:7]
CREAM = ramp("lynx_cream")[1:5]
DARK = ramp("lynx_dark")[:3]
MANE = ramp("red_deer_coat")[:3]    # dark chestnut, a shade under the patches

# Patch spacing in texels: large polygons on the body and neck, smaller on the legs, small on the face.
SPACING = {"chest": 6.0, "rump": 6.0, "neck": 5.5, "neck_upper": 5.0}
LEG_SPACING = 4.0
LINE = 0.6          # the net's half-width in texels, measured along the face
KNEE_TOP = 17       # the front of the leg is pale to here, so knee and shin match when the leg folds
STOCKING_TOP = 20   # below this height the net widens into the pale lower legs
HOOF_TOP = 1.6

# The face, drawn: p the patches' ramp (2 the coat's middle), c the cream, d the dark. The east faces show
# the front in the right-hand columns; `mirror` paints the other side.
SKULL_SIDE = """
    p2 p2 p2 p2 p2 p2 p2 p2 p2
    p2 p2 p2 p2 p2 p2 p2 p2 c3
    p2 p2 p2 p2 p2 p2 p2 p2 c3
    p2 p2 p2 p2 p2 c3 c3 c3 c3
    p2 p2 p2 p2 p2 c3 p2 p2 c3
    p2 p2 p2 p2 p2 c3 c3 c3 c3
"""
SKULL_FRONT = """
    p3 p3 p3 p3 p3 p3
    c3 p3 p3 p3 p3 c3
    c3 c3 c3 c3 c3 c3
    c3 c3 c3 c3 c3 c3
    c3 c3 c3 c3 c3 c3
    c3 c3 c3 c3 c3 c3
"""
SKULL_TOP = """
    p3 p3 p3 p3 p3 p3
    p3 p3 p3 p3 p3 p3
    p3 p3 p3 p3 p3 p3
    p3 p3 p3 p3 p3 p3
    c3 p3 p3 p3 p3 c3
    c3 c3 p3 p3 c3 c3
    p3 c3 c3 c3 c3 p3
    p3 p3 c3 c3 p3 p3
    p3 p3 p3 p3 p3 p3
"""
MUZZLE_SIDE = """
    p2 p2 p2 c3 p2 c3 c3 c2
    c3 c3 c3 c3 c3 c3 c2 c2
    c3 p2 p2 c3 c3 c3 c2 c2
    c3 c3 c3 c3 c3 c2 c2 c2
    c2 c2 c3 c3 c2 c2 c2 c2
"""
MUZZLE_TOP = """
    p3 p3 p3 p3
    p3 p3 p3 p3
    p3 p3 p3 p3
    c3 p3 p3 c3
    p3 p3 p3 p3
    c3 p3 p3 c3
    c3 c3 c3 c3
    c2 c2 c2 c2
"""
FACE = {("skull", "east"): SKULL_SIDE, ("muzzle", "east"): MUZZLE_SIDE, ("skull", "north"): SKULL_FRONT,
        ("skull", "up"): SKULL_TOP, ("muzzle", "up"): MUZZLE_TOP}
# The eye on the skull's side, at (5, 1): large and dark, its shut lid the crown's shade one step darker
# over a lash line.
EYE = """
    d1 d0
    d1 d1
"""
SHUT = """
    p1 p1
    d1 d1
"""
# Muzzle front, 4 x 5: two dark nostrils high up.
NOSE = """
    .. .. .. ..
    d1 .. .. d1
    .. .. .. ..
"""


def seeds(p):
    """Patch centres on the model's visible surface, at least the local spacing apart, the same
    every run. Seeds on the surface keep every border at right angles to the face it crosses, so the
    net is one even width everywhere and closes around every patch, also over a box's edges."""
    visible = ~p.hidden
    pos = np.stack([p.x, p.y, p.z], -1)[visible]
    spacing = np.array([SPACING.get(c, LEG_SPACING) for c in p.cube[visible].astype(str)])
    chosen = []
    for i in np.argsort(p.grain(108)[visible], kind="stable"):
        if not chosen or np.min(np.linalg.norm(pos[chosen] - pos[i], axis=1)) >= spacing[i]:
            chosen.append(i)
    return pos[chosen]


def net(p, seed_points):
    """Per texel: the distance along its face to the nearest border between two patches, and its patch."""
    pos = np.stack([p.x, p.y, p.z], -1)
    dist2 = np.sum((pos[:, None, :] - seed_points[None, :, :]) ** 2, axis=-1)
    # For equal distances, keep seed order; SIMD and scalar quicksort can pick different borders.
    order = np.argsort(dist2, axis=1, kind="stable")[:, :2]
    rows = np.arange(len(pos))
    first, second = seed_points[order[:, 0]], seed_points[order[:, 1]]
    apart = second - first
    along = apart - np.sum(apart * p.normal, axis=1, keepdims=True) * p.normal   # the part in the face's plane
    across = np.maximum(np.linalg.norm(along, axis=1), 0.5 * np.linalg.norm(apart, axis=1))
    gap = (dist2[rows, order[:, 1]] - dist2[rows, order[:, 0]]) / (2 * across)
    return gap, order[:, 0]


def light(p):
    """Orientation, for every part."""
    return (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2 - (p.nz > 0.5) * 0.4


def clumps(rule, spread=0.65, scale=1.7, seed=0):
    """A rule for Sheet.shade that paints `rule` in calm clumps: about half of the texels at its own step, the rest a
    step lighter or darker in patches some texels across, uneven and without single dots."""
    def clumped(p):
        value = np.asarray(rule(p), dtype=np.float64)
        return np.floor(value + 0.5 + np.clip((p.noise(scale, seed) - 0.5) / 0.17 * spread, -1, 1))
    return clumped


def line_width(p):
    """Wider down the legs, so the patches shrink to the knee and the lower legs are pale; the belly
    all cream, and the ends of the upper legs, which show when a leg folds."""
    width = LINE + np.clip(STOCKING_TOP - p.y, 0, None) * 0.3
    return np.where((p.ny < -0.5) & ((p.y > 25) | starts(p, "front_leg", "hind_leg")), 99, width)


# Per form: how much lighter the patches are (the old bull's near black-brown, the calf's paler).
LIFT = {None: 0.0, "female": 0.2, "old": -1.4, "young": 0.6}


def patch(p, seed_points, lift=0.0):
    """Chestnut inside each patch, a patch a touch lighter or darker than its neighbours."""
    gap, cell = net(p, seed_points)
    shade = 2.0 + lift + light(p) + (cell % 3 == 0) * 0.6
    inside = (gap >= line_width(p)) & ~starts(p, "front_shin", "hind_shin")
    inside &= ~(starts(p, "front_leg") & (p.y < KNEE_TOP))
    # a patch the wide net leaves only a crumb of on the lower legs goes, so no stray texel sits there
    crumb = (np.bincount(cell, weights=inside)[cell] < 4) & (p.y < STOCKING_TOP)
    return np.where(inside & ~crumb, np.clip(shade, 0, 4), np.nan)


def drawn(drawing, letter, mirror=False):
    """A rule that paints a drawing's cells of one letter, also where a horn or the muzzle covers some
    (`feature` refuses those, and which they are differs by form)."""
    cells = np.array([row.split() for row in drawing.strip().splitlines()])
    shade = np.where(np.char.startswith(cells, letter), np.char.lstrip(cells, "pc").astype(float), np.nan)
    if mirror:
        shade = shade[:, ::-1]
    return lambda p: shade[p.fy.astype(int), p.fx.astype(int)]


def lines(p):
    """The net: near white on top and on the sides, a shade darker underneath."""
    return np.clip(3.3 + light(p) * 0.8 - (p.ny < -0.5) * 0.5, 0.3, 3.6)


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def mane(p):
    """The short dark chestnut mane: a 2-texel strip down the middle of the neck's back and the skull's."""
    back = (p.face == "south") | ((p.face == "up") & (p.cube == "neck_upper"))
    return np.where(back & (np.abs(p.x) < 1), 0.8, np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.0 + light(p) * 0.5, np.nan)


def ossicone_top(p):
    """The bull's bald, worn ossicone tips: pale bone on the top two rows."""
    return np.where((p.face == "up") | (p.fy < 2), 3.0 + light(p) * 0.5, np.nan)


def ossicone_tuft(p):
    """The female's and the calf's hair tufts: dark on the top and the top row."""
    return np.where((p.face == "up") | (p.fy < 1), 0.8 + light(p) * 0.5, np.nan)


def inner_ear(p):
    return np.where(p.ny < -0.5, 1.0, np.nan)


def paint(model, blink=False, form=None):
    sheet = Sheet(model.read())
    sheet.shade(CREAM, clumps(lines, spread=0.95))   # the net everywhere; the patches over it
    seed_points = seeds(sheet.texels)
    lift = LIFT[form]
    sheet.shade(PATCH, clumps(lambda p: patch(p, seed_points, lift), spread=0.55))
    coat = [PATCH[int(np.clip(i + np.round(lift), 0, 4))] for i in range(5)]     # the face in the form's shade
    sheet.shade(coat, clumps(lambda p: np.full(len(p.x), 2.0), spread=0.55), cubes="skull", faces="south")
    face = {"p": coat, "c": CREAM, "d": DARK}
    for (cube, side), drawing in FACE.items():
        for letter in "pc":
            sheet.shade(face[letter], clumps(drawn(drawing, letter), spread=0.5), cubes=cube, faces=side)
            if side == "east":
                sheet.shade(face[letter], clumps(drawn(drawing, letter, mirror=True), spread=0.5), cubes=cube, faces="west")
    sheet.shade(CREAM, clumps(lambda p: np.full(len(p.x), 2.0), spread=0.5), cubes="muzzle", faces=("north", "down"))
    sheet.shade(MANE, clumps(mane, spread=0.4), cubes=["neck", "neck_upper", "skull"])
    sheet.shade(DARK, clumps(hoof, spread=0.3), cubes=["front_shin_right", "front_shin_left",
                                                                     "hind_shin_right", "hind_shin_left"])
    sheet.shade(DARK, clumps(lambda p: 1.0 + light(p) * 0.5, spread=0.5), cubes="tail_tuft")
    if form in ("female", "young"):
        sheet.shade(DARK, ossicone_tuft, cubes=["ossicone_right", "ossicone_left"])
    else:
        sheet.shade(CREAM, ossicone_top, cubes=["ossicone_right", "ossicone_left"])
    sheet.shade(CREAM, inner_ear, cubes=["ear_right", "ear_left"])
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "east", SHUT if blink else EYE, face, at=(5, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
