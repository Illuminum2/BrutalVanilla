"""The wild boar's texture, painted by rules in model space (docs/texturing.md).

Ramps: boar_bristle (7 shades, 0 dark .. 6 light) for the coat, boar_snout (5 shades)
for the snout's skin, boar_tusk (4 shades) for the tusks. Light from the top left;
tops lighter, bottoms and backs darker; darker towards the belly and the legs, the
lower legs nearly black as on the animal; one shade darker where boxes meet; clumped
noise for the bristles, different on the two sides. The ridge is darker with grizzled
tips and a ragged top edge of transparent texels.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

BRISTLE = ramp("boar_bristle")
SNOUT = ramp("boar_snout")
TUSK = ramp("boar_tusk")

# Skull front, from the model stage's grid: eyes at row 1 (y 9), columns 1 and 6.
EYE = """
    a0
"""
LID = """
    a3
"""
# Snout front, 4 x 4: the flat nose disc, two nostrils on the second row, darker lip below.
NOSE = """
    c3 c3 c3 c3
    c0 c2 c2 c0
    c2 c2 c2 c2
    c1 c1 c1 c1
"""
# Inner ear (front face of each ear, 2 x 3): darker towards the opening.
EAR = """
    a3 a2
    a1 a1
    a1 a2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def coat(p):
    """The bristles everywhere: orientation, height, joints."""
    base = 3.5
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4               # sides a little down
    base -= (p.nz > 0.5) * 1.0                       # backs
    base += (p.y - 10) / 8                           # lighter along the back, darker to the belly
    legs = is_(p, "leg")
    base -= legs * ((6 - p.y) / 6 * 1.5 + 0.3)       # legs darken downwards, the trotters nearly black
    base -= (p.joint < 1) & ~(legs & (p.y > 5))      # occlusion where boxes meet, not on the legs' top rows
    base += (p.noise(2.5, seed=3) > 0.8) * 1.0       # clumps of grizzled tips
    base += is_(p, "skull") * (p.ny < 0.5) * 0.3     # the face a touch paler than the flanks
    return base


def ridge(p):
    """The bristle ridge: darker than the back, its top row tipped lighter."""
    return 2.0 + (p.fy == 0) * 2.0


def tail(p):
    """A thin dark tail, its tassel at the end darkest."""
    up = p.fh - 1 - p.fy
    return 2.5 - (up <= 1) * 1.5


def snout(p):
    return 2.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)


def tusk(p):
    # Smooth ivory: no break_up, only top lighter and the root darker.
    return 2.0 + (p.ny > 0.5) - (p.y < 8) * 1.0


def winter(p):
    """Longer, darker winter coat: the whole coat 0.7 of a shade darker, tips less grizzled."""
    return coat(p) - 0.7 - (p.noise(2.5, seed=3) > 0.8) * 0.5


def piglet(p):
    """A piglet's pale brown coat: the lighter half of the ramp, less contrast."""
    return 3.5 + (coat(p) - 3.5) * 0.6 + 1.0


def _stripe_lines(p):
    """Per texel, its position across the stripes (0 on a cream line, 1 on the dark band beside it,
    else 2): rows along the flanks, columns along the tops, so every line runs from head to tail
    as on a real piglet; on the front and back faces only the lines' ends, near the side edges."""
    wobble = (p.noise(2.0, seed=5) - 0.5) * 1.0
    row = np.floor(p.y + wobble) % 3                       # flanks: a line every third row
    col = np.floor(np.abs(p.x) + wobble) % 3               # tops: lines at |x| 2 and 5, the spine dark
    across = np.where(p.ny > 0.5, col, row)
    side = (np.abs(p.nx) > 0.5) | (p.ny > 0.5)
    ends = (np.abs(p.nz) > 0.5) & (np.abs(p.x) > 2.5)
    body = np.isin(p.cube, ["chest", "rump"]) & (side | ends) & (p.y > 6) & ~p.hidden
    return np.where(body, np.where(across == 2, 0, np.where(across == 1, 1, 2)), 2)


def stripes(p):
    """Cream lines (notes 6, 8, 9), broken into dashes in places and none on the head."""
    return (_stripe_lines(p) == 0) & (p.noise(1.5, seed=9) > 0.22)


def stripe_bands(p):
    """The darker brown band along each cream line."""
    return _stripe_lines(p) == 1


def paint(model, blink=False, variant=None):
    """Paint the main texture or a variant's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BRISTLE, break_up({"winter": winter, "piglet_stripes": piglet}.get(variant, coat)))
    if variant == "piglet_stripes":
        sheet.shade(BRISTLE, break_up(3.0, shift=1.0), where=stripe_bands)
        sheet.shade(TUSK, break_up(2.0, shift=1.0, speckle=0.03), where=stripes)
    sheet.shade(BRISTLE, break_up(ridge, shift=1.0), cubes="ridge")
    sheet.shade(BRISTLE, break_up(tail, shift=1.0), cubes="tail")
    sheet.shade(SNOUT, break_up(snout, shift=0.8, speckle=0.03), cubes="snout")
    if variant != "piglet_stripes":
        sheet.shade(TUSK, tusk, cubes=["tusk_right", "tusk_left"])
    sheet.feature("snout", "north", NOSE, {"c": SNOUT})
    sheet.feature("skull", "north", LID if blink else EYE, {"a": BRISTLE}, at=(1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": BRISTLE}, mirror=True)
    sheet.clear(cubes="ridge", where=lambda p: (p.fy == 0) & (p.noise(0.7, seed=7) < 0.35))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
