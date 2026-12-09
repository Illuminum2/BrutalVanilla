"""The reticulated giraffe's texture, painted by rules in model space (docs/texturing.md).

Ramps: red_deer_coat (steps 1-5) for the liver-red patches, lynx_cream (1-4) for the white
network between them, the pale belly, lower legs and inner ears, lynx_dark (0-2) for the
hooves, eyes, nostrils, mane and tail tuft.
The reticulated pattern is a 3D Voronoi net: seed points on a jittered grid, a cream line where
a texel is almost as near to its second seed as to its first. The lines widen down the legs, so
the patches break up into the pale stockings, as on the real animal. Tops lighter, bottoms and
backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

PATCH = ramp("red_deer_coat")[1:6]
CREAM = ramp("lynx_cream")[1:5]
DARK = ramp("lynx_dark")[:3]

CELL = 7.0          # patch spacing in texels
LINE = 0.6          # line half-width (second-nearest minus nearest seed distance)
STOCKING_TOP = 18   # below this height the lines widen into pale legs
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


def seeds():
    """The jittered grid of patch centres over the whole model, the same every run."""
    rng = np.random.default_rng(108)
    grid = np.stack(np.meshgrid(np.arange(-14, 15, CELL), np.arange(0, 91, CELL), np.arange(-56, 29, CELL),
                                indexing="ij"), -1).reshape(-1, 3)
    return grid + rng.uniform(-0.4, 0.4, grid.shape) * CELL


SEEDS = seeds()


def net(p):
    """Per texel: the gap between the nearest and second-nearest seed, and the nearest seed's index."""
    pos = np.stack([p.x, p.y, p.z], -1).reshape(-1, 3)
    dist = np.linalg.norm(pos[:, None, :] - SEEDS[None, :, :], axis=-1)
    near = np.partition(dist, 1, axis=1)
    gap = (near[:, 1] - near[:, 0]).reshape(np.shape(p.x))
    return gap, np.argmin(dist, axis=1).reshape(np.shape(p.x))


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


# check warns that front_leg_right's west and the rump's east face have 8 colours: there the patches
# meet the stocking or the pale belly edge, so both ramps meet with their shading; kept, as on the animal.
def line_width(p):
    """Wider down the legs, so the lower legs are mostly cream; the belly all cream."""
    width = LINE + np.clip(STOCKING_TOP - p.y, 0, None) * 0.35
    return np.where((p.ny < -0.5) & (p.y > 25), 99, width)


# Per form: how much lighter the patches are (the old bull's near black-brown, the calf's paler).
LIFT = {None: 0.0, "female": 0.2, "old": -1.0, "young": 0.7}


def patch(p, lift=0.0):
    """Liver-red inside each cell, each cell a little lighter or darker than its neighbours."""
    gap, cell = net(p)
    head = starts(p, "skull", "muzzle", "jaw")
    shade = 2.2 + lift + light(p) + (cell % 3 - 1) * 0.3 * ~head - head * 0.4   # the head plainer: an eye sits there
    return np.where(gap >= line_width(p), np.clip(shade, 0.3, 4.6), np.nan)


def lines(p):
    return np.clip(2.2 + light(p) * 0.8, 0.3, 3.6)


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
    sheet.shade(CREAM, break_up(lines, shift=0.6, speckle=0.03))   # the net everywhere; the patches over it
    head = ["skull", "muzzle", "jaw"]
    body = [c for c in sorted(set(sheet.texels.cube.tolist())) if c not in head]
    lift = LIFT[form]
    sheet.shade(PATCH, break_up(lambda p: patch(p, lift), shift=0.8, scale=2, speckle=0.04), cubes=body)
    sheet.shade(PATCH, break_up(lambda p: patch(p, lift), shift=0.3, scale=2, speckle=0.0), cubes=head)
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
