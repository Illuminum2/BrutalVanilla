"""The lynx's texture, painted by rules in model space (docs/texturing.md).

Ramps: lynx_fur (7 shades, 0 dark .. 6 light) for the tawny coat, lynx_cream (5) for the
belly, throat, muzzle, chin, cheek ruffs and inner ears, lynx_dark (4) for the spots, ear
backs, tufts and the tail tip, goblin_eye (3, amber) for the eyes. Variants: snow paints the
coat from lynx_fur_grey with a few faint spots, spotted from lynx_fur_red with larger, darker spots. Light from the top left;
tops lighter, bottoms and backs darker, lighter along the back; one shade darker where boxes
meet; clumped noise everywhere, different on the two flanks. Soft dark spots on the flanks,
the legs and the top of the head, none on the cream.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
COATS = {None: FUR, "snow": ramp("lynx_fur_grey"), "spotted": ramp("lynx_fur_red")}
# Spots per variant: noise scale, threshold (higher: fewer) and the shade of lynx_dark (or of the coat
# for the snow variant's faint spots). snow: almost none; spotted: larger, more and darker.
SPOTS = {None: (2.2, 0.7, 2), "snow": (2.2, 0.86, None), "spotted": (1.6, 0.66, 1)}

BODY = ["chest", "shoulders", "waist", "rump", "hips"]

# Skull front, 8 x 7, from the model stage's grid: eyes on row 2 (y 19), columns 1-2 and 5-6.
# Amber with the pupil on the inner texel; under it a pale patch and the dark tear line (note 19).
EYE = """
    e2 d1
    c3 d2
"""
LID = """
    f2 f2
    c3 d2
"""
# Muzzle front, 6 x 3 (note 19): the tawny bridge with the brick-brown nose, the dark philtrum under it,
# pale whisker pads with a dark dot each.
NOSE = """
    f4 f3 f1 f1 f3 f4
    c4 c3 d1 d1 c3 c4
    c3 d2 c4 c4 d2 c3
"""
# Ear front (the inner ear, 3 x 4): pale fur inside a darker rim; row 0 at the top.
EAR_INNER = """
    d2 d2 d2
    d2 c2 c2
    d2 c3 c2
    f2 c3 c3
"""
# Ear back (3 x 4): black with the grey-white spot lynxes have there.
EAR_BACK = """
    d1 d1 d1
    d1 c1 d1
    d1 c2 d2
    d2 d2 f2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def coat(p):
    """The tawny coat everywhere: orientation, height, joints."""
    base = 3.4
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 13) / 14                          # lighter along the back, darker towards the belly
    base -= (p.joint < 1) & (p.y > 3)                # occlusion where boxes meet (not under the paws)
    return base


def cream_area(p):
    """The pale underside: belly and throat, the muzzle, chin and the cheek ruffs."""
    body = np.isin(p.cube, BODY)
    # The belly line: a clean row at y 11 on every side, front and back face (notes 16, 20, 21).
    # Not on the rump's sides and back: the hind thighs cover that row, a cream texel beside them stands alone.
    belly = body & ((p.ny < -0.5) | ((p.y < 11) & (p.cube != "rump")))
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < 13)   # a smaller bib, apart from the ruffs (note 19)
    face = np.isin(p.cube, ["muzzle", "chin"]) & (p.ny < 0.5)
    ruff = is_(p, "ruff")
    return belly | throat | face | ruff   # the legs stay brown all round (note 17)


def cream(p):
    return np.maximum(2.0, 2.7 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (p.y - 10) / 16)   # b1..b4: the darkest cream is left out


def ruff_bars(p):
    """The two dark bars through the cheek ruffs, wobbled by noise."""
    wobble = p.noise(1.5, seed=6) - 0.5
    bars = (np.abs(p.y - 17.5 - wobble) < 0.5) | (np.abs(p.y - 14.5 - wobble) < 0.5)   # two bars (note 19)
    return is_(p, "ruff") & bars & (p.ny < 0.5)


def spots(p, scale=2.2, threshold=0.7):
    """Dark spots on the flanks, legs and the top of the head; none on the cream or the face."""
    where = (np.isin(p.cube, BODY) | is_(p, "leg") | is_(p, "shank") | is_(p, "hock")
             | ((p.cube == "skull") & (p.nz > -0.5)))
    where &= ~cream_area(p) & ~is_(p, "paw") & (p.ny > -0.5)
    return where & (p.noise(scale, seed=9) > threshold)


def paint(model, blink=False, variant=None):
    """Paint the main texture or a variant's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    coat_ramp = COATS[variant]
    scale, threshold, shade = SPOTS[variant]
    sheet.shade(coat_ramp, break_up(coat))
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(coat_ramp, break_up(coat, shift=1.0, speckle=0.0), cubes="skull", faces="north")
    sheet.shade(CREAM, break_up(cream, shift=0.6, speckle=0.0), where=cream_area)
    in_spot = lambda p: spots(p, scale, threshold)
    if shade is None:   # snow: faint spots, two steps darker than the pale coat
        sheet.shade(coat_ramp, break_up(lambda p: coat(p) - 2, shift=0.5, speckle=0.0), where=in_spot)
    else:               # one flat step: the spots are clumps, the coat around them varies
        sheet.shade(DARK, shade, where=in_spot)
    sheet.shade(DARK, break_up(1.8, shift=0.6, speckle=0.0), where=ruff_bars)
    sheet.shade(DARK, break_up(1.5, shift=0.5, speckle=0.0), cubes="tail_tip")
    sheet.shade(DARK, break_up(lambda p: 1.5 + (p.ny > 0.5) * 0.5, shift=0.5, speckle=0.0),
                cubes=["tuft_right", "tuft_left"])
    sheet.shade(DARK, break_up(1.6, shift=0.6, speckle=0.0), cubes=["ear_right", "ear_left"], faces=["up", "east", "west"])
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "d": DARK, "f": coat_ramp}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": CREAM, "d": DARK, "f": coat_ramp}, mirror=True)
    sheet.feature("skull", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": coat_ramp},
                  at=(1, 2), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK, "f": coat_ramp})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
