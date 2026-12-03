"""The rhinoceros's texture, painted by rules in model space (docs/texturing.md).

Ramps: rhino_hide (7 shades, 0 dark .. 6 light) for the hide, boar_tusk (4) for the horns and
toenails, boar_bristle for the eyes, nostrils, ear openings, tail tuft and the woolly variant's hair. Light
from the top; darker to the belly and feet. The body's steps are small, so their tops are only
a little lighter than their sides and their joints are not darkened: that would outline every
step. The skin folds of the real animal (shoulder, hip, neck) carry the pattern instead.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

HIDE = ramp("rhino_hide")
HORN = ramp("boar_tusk")
DARK = ramp("boar_bristle")
MUD = ramp("boar_snout")         # the muddy variant's dried reddish-grey mud, its lighter steps
RAMPS = {"h": HIDE, "t": HORN, "d": DARK}

HORNS = ["horn_1", "horn_2", "horn_3", "horn_4", "rear_horn", "rear_horn_tip"]
TOES = [f"{end}_toes_{side}" for end in ("front", "hind") for side in ("right", "left")]
NECK = ["neck", "neck_upper", "neck_fold"]

# The eye, by its place on the head's sides before the tilt, as it spans two flush boxes
# (notes 6 and 7): (z, y) of a texel's front bottom corner -> shade. Front is the lower z.
EYE = {
    (-27, 20): "h5", (-26, 20): "d0",                       # 2 x 2, the glint in front
    (-27, 19): "d0", (-26, 19): "d0",
}
SHUT = {(-27, 20): "h3", (-26, 20): "h3", (-27, 19): "h1", (-26, 19): "h1"}
AROUND = {
    (-26, 21): "h1", (-25, 21): "h2", (-25, 20): "h2",      # the heavy lid and the crease behind it
    (-28, 20): "h2", (-28, 19): "h3",
    (-27, 18): "h2", (-28, 18): "h4",                       # the fold under it
}
# The square upper lip's front, 10 x 5: nostrils at the outer corners, the mouth line below.
LIPS = """
    .. .. .. .. .. .. .. .. .. ..
    .. h1 h1 .. .. .. .. h1 h1 ..
    .. d1 d0 .. .. .. .. d0 d1 ..
    .. .. .. .. .. .. .. .. .. ..
    h1 h1 h1 h2 h1 h1 h2 h1 h1 h1
"""
EAR = """
    h4 h4 h4
    h3 d2 h3
    h3 d1 h3
    h3 d2 h3
"""
NAILS = "t1 h1 t1 t1 h1 t1"


def on_head(p):
    """The texels' (y, z) on the head before its 30 degree tilt about (17, -14)."""
    y, z, c, s = p.y - 17, p.z + 14, np.cos(np.pi / 6), np.sin(np.pi / 6)
    return 17 + y * c - z * s, -14 + y * s + z * c


def spots(sheet, cells):
    """Paint single texels on both sides of the face."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            ly, lz = on_head(p)
            return (np.abs(p.nx) > 0.5) & (np.floor(ly) == y) & (np.floor(lz) == z)
        sheet.shade(RAMPS[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["cheek_front", "forehead"], where=here)


def fold(p, heights, places):
    """A skin crease down the flank at z = places over y = heights: dark, with a lit lip behind it."""
    off = p.z - np.interp(p.y, heights, places)
    on = (np.abs(p.nx) > 0.5) & (p.y > heights[0]) & (p.y < heights[-1])
    return on * (-1.5 * (np.abs(off) < 0.6) + 0.5 * ((off >= 0.6) & (off < 1.6)))


def hide(p):
    value = 3.7 + (p.y - 14) / 14
    value += 0.4 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    trunk = np.char.startswith(p.part.astype(str), "body") & ~np.char.startswith(p.part.astype(str), "body/")
    value += trunk * fold(p, [9, 12, 16, 21], [0, 0, -1, -2])            # behind the shoulder
    value += trunk * fold(p, [10, 14, 17, 20, 23], [5, 7, 10, 12, 12])   # in front of the thigh
    # The neck's creases run around it, across the head's axis (tilted 30 degrees).
    along = on_head(p)[1]
    crease = np.isin(p.cube, NECK) & (np.floor(along) % 3 == 0) & (p.noise(3, 5) > 0.35)
    value -= 1.0 * crease
    # Wrinkled knees and ankles.
    leg = np.char.find(p.cube.astype(str), "shank") >= 0
    value -= 0.8 * (leg & np.isin(np.floor(p.y), (3, 6)) & (p.noise(2, 8) > 0.45))
    return np.clip(value, 0.8, 5.3)


PLANES = ["skirt_right", "skirt_left", "mane", "shag", "crest"]
BARE = ["cheek_front", "muzzle", "muzzle_top", "lower_lip", "ear_right", "ear_left"] + TOES


def strand(p):
    """The texel's lock of hair, 1 wide, running down a side and back over a top: a number in
    0 .. 1 that stays the same along the lock."""
    along = np.where(np.abs(p.nx) > 0.5, p.z, p.x)
    return np.abs(np.sin(np.floor(along) * 12.9898 + np.sign(p.nx) * 3.7)) * 7919 % 1


def furry(p):
    """Where the woolly rhinoceros's hair covers its skin (note 10): thick on the back and the
    nape, hanging in uneven locks down the upper sides, single hairs below, none on the face's
    front, ears and feet."""
    hem = 18.5 - 5 * strand(p) + 4 * (p.noise(6, 41) - 0.5)
    thick = (p.y > hem) | (p.ny > 0.5) & (p.y > 20)
    hairs = (strand(p) < 0.3) & (p.noise(2, 42) > 0.5)
    bare = np.isin(p.cube, BARE + HORNS) | (np.char.find(p.cube.astype(str), "foot") >= 0)
    return np.isin(p.cube, PLANES) | ~bare & (thick | hairs)


def wool(p):
    """The hair's greyish brown: darkest along the back, a shade of its own per lock."""
    value = 4.3 - np.clip((p.y - 17) / 8, 0, 1) * 1.6 + 1.2 * (strand(p) - 0.5)
    return np.clip(value - 0.8 * np.isin(p.cube, ["crest", "shag"]), 1.2, 5.4)


def ragged(p):
    """The planes' loose ends, in locks of uneven length: at the top of the crest, else below."""
    short = np.floor(2.6 * strand(p))
    up = np.where(p.cube == "crest", p.fy, p.fh - 1 - p.fy)
    return up < np.where(p.cube == "crest", np.minimum(short, 1), short)


def muddy(p):
    """Wallowed: mud up to the flanks with a ragged edge, and splashes above it."""
    edge = 12 + 8 * (p.noise(7, 31) - 0.5) + 3 * (p.noise(2.5, 32) - 0.5)
    return (p.y < edge) | (p.noise(3, 33) > 0.74)


def horn(p):
    """Rough and dark at the base, worn pale to the tip."""
    step = {"horn_1": 0.4, "horn_2": 1.0, "horn_3": 1.7, "horn_4": 2.3, "rear_horn": 0.6, "rear_horn_tip": 1.5}
    return np.vectorize(step.get)(p.cube.astype(str)).astype(float) + 0.4 * (p.ny > 0.5)


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(HIDE, break_up(hide, shift=0.7, scale=5, speckle=0.015))
    if variant == "woolly":
        sheet.shade(DARK, break_up(wool, shift=0.6, scale=3, speckle=0.02), where=furry)
        sheet.clear(cubes=PLANES, where=ragged)
    if variant == "muddy":
        sheet.shade(MUD, break_up(lambda p: 2.9 + 0.4 * (p.ny > 0.5) + (p.y - 8) / 25, shift=0.9, scale=3, speckle=0.02),
                    where=lambda p: muddy(p) & ~np.isin(p.cube, HORNS))
    sheet.shade(HORN, break_up(horn, shift=0.5, speckle=0.02), cubes=HORNS)
    sheet.shade(DARK, break_up(lambda p: 1.2 + 0 * p.y, shift=0.8), cubes=["tail_tuft", "ear_tip_right", "ear_tip_left"])
    sheet.clear(cubes="tail_tuft", where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, 3) < 0.5))
    sheet.feature("muzzle", "north", LIPS, RAMPS)
    spots(sheet, AROUND | (SHUT if blink else EYE))
    sheet.feature("ear_right", "north", EAR, RAMPS, mirror=True)
    for toes in TOES:
        sheet.feature(toes, "north", NAILS, RAMPS)
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
