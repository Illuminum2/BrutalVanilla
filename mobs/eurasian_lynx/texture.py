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
low-contrast mottling (two noise scales) with clear dark spots on the flanks, legs and the top of
the head, none on the cream.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
COATS = {None: FUR, "snow": ramp("lynx_fur_grey"), "spotted": ramp("lynx_fur_red")}
# Spots per coat: noise scale, threshold (higher: fewer) and the shade of lynx_dark (or None for the
# snow coat's faint spots, two steps darker than the coat). snow: almost none; spotted: larger, more, darker.
SPOTS = {None: (1.2, 0.72, 2), "snow": (1.2, 0.86, None), "spotted": (1.5, 0.66, 1)}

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


def fur(p, mottle=0.8):
    """The tawny coat everywhere: orientation, height, joints."""
    base = 3.4
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 9) / 10                           # lighter along the back, darker towards the belly
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(5.0, seed=3) - 0.5)    # the soft mottling: broad clouds about a step apart
    return base


def cream_area(p):
    """The pale underside and face: belly, throat, muzzle, the cheeks beside it, the ruff and its beard."""
    body = p.cube == "body"
    belly = body & ((p.ny < -0.5) | ((p.y < 7) & (np.abs(p.nx) > 0.5)))   # the bottom and the lowest row of the flanks
    throat = body & (p.nz < -0.5) & (p.y < 10)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    head = p.cube == "head"
    cheeks = head & (p.nz < -0.5) & (p.y < 12) & (np.abs(p.x) > 2)       # beside the muzzle (face grid C)
    ruff = head & (np.abs(p.nx) > 0.5) & (p.y < 12)                       # the ruff on the head's sides
    chin = head & (p.ny < -0.5)
    return belly | throat | muzzle | cheeks | ruff | chin | np.isin(p.cube, RUFF)


def cream(p):
    return np.maximum(2.0, 2.7 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (p.y - 8) / 8)


def ruff_bars(p):
    """The two dark bars through the cheek ruff: on the head's sides, running back and down, and
    across the beard."""
    side = (p.cube == "head") & (np.abs(p.nx) > 0.5)
    slope = p.y + (p.z + 7.5) * 0.5                  # lower towards the back of the head
    bars = side & ((np.abs(slope - 11.5) < 0.5) | (np.abs(slope - 9.5) < 0.5))
    beard = np.isin(p.cube, RUFF) & (np.abs(p.x) > 1) & (np.abs(p.x) < 3) & (p.y > 7)
    return bars | beard


def spots(p, scale, threshold):
    """Dark spots on the flanks and top, the legs' outsides and the top of the head; none on the cream."""
    where = (p.cube == "body") | (np.isin(p.cube, LEGS) & (p.y > 1)) | ((p.cube == "head") & (p.ny > 0.5))
    where &= ~cream_area(p) & (p.ny > -0.5)
    return where & (p.noise(scale, seed=9) > threshold)


def toes(p):
    """The black toe marks: the bottom row of each foot's front, at its two outer texels."""
    return np.isin(p.cube, LEGS) & (p.nz < -0.5) & (p.y < 1) & (p.fx != 1)


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    coat_ramp = COATS[coat]
    scale, threshold, shade = SPOTS[coat]
    sheet.shade(coat_ramp, break_up(fur, shift=1.0))   # low contrast: the mottling a step each way
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(coat_ramp, break_up(lambda p: fur(p, mottle=0.0), shift=0.8, speckle=0.0), cubes="head",
                faces=["north", "east", "west"])
    sheet.shade(CREAM, break_up(cream, shift=0.6, speckle=0.0), where=cream_area)
    in_spot = lambda p: spots(p, scale, threshold)
    if shade is None:   # snow: faint spots, two steps darker than the pale coat
        sheet.shade(coat_ramp, break_up(lambda p: fur(p) - 2, shift=0.5, speckle=0.0), where=in_spot)
    else:               # one flat step: the spots are clumps, the coat around them varies
        sheet.shade(DARK, shade, where=in_spot)
    sheet.shade(DARK, 2, where=ruff_bars)   # one flat step: thin bars, the ruff's cream around them varies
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
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
