"""The wild boar's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: boar_bristle (7 shades, 0 dark .. 6 light) for the coat, boar_snout (5 shades)
for the snout's skin, boar_tusk (4 shades) for the tusks. Light from the top left;
tops lighter, bottoms and backs darker; darker towards the belly and the legs, the
lower legs nearly black as on the animal; one shade darker where boxes meet; clumped
noise for the bristles, different on the two sides. The ridge is darker with grizzled
tips and a ragged top edge of transparent texels.

The coat winter is a texture of its own in every model: darker, its ridge a row taller (the
plane ridge_winter). The form old has a grizzled snout: grey-brown tips (boar_tusk) on the
snout and the lower face. The form female has the same coat on her own boxes: no tusks, the
eyes at the edges of her narrower face, and a nose disc of three rows on her lower snout.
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
# The sow's snout front, 4 x 3: the same disc on her lower snout, without the pale top row.
NOSE_SOW = """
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


def bristles(p):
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
    return bristles(p) - 0.7 - (p.noise(2.5, seed=3) > 0.8) * 0.5


def grizzled(p):
    """The old boar's grey muzzle: pale tips scattered over the snout and the face around it."""
    face = is_(p, "snout") | (is_(p, "skull") & (p.y < 8.5) & (p.z < -10))
    return face & (p.noise(0.8, seed=11) > 0.45)


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BRISTLE, break_up(winter if coat == "winter" else bristles))
    sheet.shade(BRISTLE, break_up(ridge, shift=1.0), cubes="ridge_winter")
    sheet.shade(BRISTLE, break_up(2.0 if coat == "winter" else ridge, shift=1.0), cubes="ridge")   # winter: its top row is ridge_winter
    sheet.shade(BRISTLE, break_up(tail, shift=1.0), cubes="tail")
    sheet.shade(SNOUT, break_up(snout, shift=0.8, speckle=0.03), cubes="snout")
    if form == "old":
        sheet.shade(TUSK, break_up(1.2, shift=1.0), where=grizzled)
    sow = form == "female"
    if not sow:
        sheet.shade(TUSK, tusk, cubes=["tusk_right", "tusk_left"] + (["tusk_tip_right", "tusk_tip_left"] if form == "old" else []))
    sheet.feature("snout", "north", NOSE_SOW if sow else NOSE, {"c": SNOUT})
    # the eyes one column in from the edges of the boar's face; at the edges of the sow's, which is 6 wide
    sheet.feature("skull", "north", LID if blink else EYE, {"a": BRISTLE}, at=(0 if sow else 1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": BRISTLE}, mirror=True)
    sheet.clear(cubes="ridge_winter" if coat == "winter" else "ridge",
                where=lambda p: (p.fy == 0) & (p.noise(0.7, seed=7) < 0.35))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
