"""The reticulated giraffe's texture, painted by rules in model space (docs/texturing.md).

Ramps: red_deer_coat (steps 2-6) for the chestnut patches, lynx_cream (1-4) for the near-white
net between them, the pale belly, lower legs and inner ears, lynx_dark (0-2) for the hooves,
eyes, nostrils, mane and tail tuft.
The reticulated pattern is a Voronoi net over the model's surface: patch centres spread over the
visible texels (large on body and neck, smaller on the legs, small on the face), an even net of
about 1.2 texels where a texel is near the border of two patches, measured along its face. The
net widens down the legs, so the patches shrink to the knee and give way to pale stockings, and
on the face and muzzle, so the head is pale with small patches, as on the real animal. Patches
are whole ramp steps, so each is one flat colour: tops lighter, bottoms and backs darker, one
shade darker where boxes meet, every third patch a step lighter.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

PATCH = ramp("red_deer_coat")[2:7]
CREAM = ramp("lynx_cream")[1:5]
DARK = ramp("lynx_dark")[:3]

# Patch spacing in texels: large polygons on the body and neck, smaller on the legs, small on the face.
SPACING = {"chest": 6.0, "rump": 6.0, "neck": 5.5, "neck_upper": 5.0, "skull": 3.0, "muzzle": 3.0, "jaw": 3.0}
LEG_SPACING = 4.0
LINE = 0.6          # the net's half-width in texels, measured along the face
STOCKING_TOP = 20   # below this height the net widens into the pale lower legs
HOOF_TOP = 1.6

# Skull side (east face, the front the right-hand columns), at (5, 1): a large dark eye.
EYE = """
    d1 d0
    d1 d1
"""
SHUT = """
    p1 p1
    d1 d1
"""
# Muzzle front, 4 x 4: two dark nostrils high up.
NOSE = """
    .. .. .. ..
    d1 .. .. d1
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
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def line_width(p):
    """Wider down the legs, so the patches shrink to the knee and the lower legs are pale; wider on
    the face, so it is pale with small patches, and widest on the muzzle; the belly all cream."""
    width = (LINE + np.clip(STOCKING_TOP - p.y, 0, None) * 0.3
             + starts(p, "skull", "jaw") * 0.15 + starts(p, "muzzle") * 0.7)
    return np.where((p.ny < -0.5) & (p.y > 25), 99, width)


# Per form: how much lighter the patches are (the old bull's near black-brown, the calf's paler).
LIFT = {None: 0.0, "female": 0.2, "old": -1.4, "young": 0.6}


def patch(p, seed_points, lift=0.0):
    """Even chestnut inside each patch, a patch a touch lighter or darker than its neighbours."""
    gap, cell = net(p, seed_points)
    head = starts(p, "skull", "muzzle", "jaw")
    shade = np.round(2.3 + lift + light(p) + (cell % 3 == 0) * 0.6 + head * 0.3)   # whole steps: flat patches
    return np.where(gap >= line_width(p), np.clip(shade, 0.3, 4.6), np.nan)


def lines(p):
    """The net: near white on top and on the sides, a shade darker underneath."""
    return np.clip(3.3 + light(p) * 0.8, 0.3, 3.6)


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def mane(p):
    """The short dark mane: a 2-texel strip down the middle of the neck's back."""
    return np.where((p.face == "south") & (np.abs(p.x) < 1), 1.2 + (p.ny > 0.5) * 0.6, np.nan)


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
    sheet.shade(CREAM, break_up(lines, shift=0.3, speckle=0.0))   # the net everywhere; the patches over it
    seed_points = seeds(sheet.texels)
    lift = LIFT[form]
    sheet.shade(PATCH, break_up(lambda p: patch(p, seed_points, lift), shift=0.3, scale=2, speckle=0.05))
    sheet.shade(DARK, break_up(mane, shift=0.4, speckle=0.0), cubes=["neck", "neck_upper"])
    sheet.shade(DARK, break_up(hoof, shift=0.3, speckle=0.0), cubes=["front_shin_right", "front_shin_left",
                                                                     "hind_shin_right", "hind_shin_left"])
    sheet.shade(DARK, break_up(lambda p: 1.2 + light(p) * 0.5, shift=0.5, speckle=0.0), cubes="tail_tuft")
    if form in ("female", "young"):
        sheet.shade(DARK, ossicone_tuft, cubes=["ossicone_right", "ossicone_left"])
    else:
        sheet.shade(CREAM, ossicone_top, cubes=["ossicone_right", "ossicone_left"])
    sheet.shade(CREAM, inner_ear, cubes=["ear_right", "ear_left"])
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "p": PATCH}, at=(5, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
