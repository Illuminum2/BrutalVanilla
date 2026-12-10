"""The domestic pig's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: pig_skin (7 shades, 0 dark mauve .. 6 light warm pink) for the skin, the snout, the ears and
the eyes; bear_fur (7 shades of brown) for the trotters' hooves (note 4: brown). Light from the top left; tops
lighter, bottoms and backs darker; a little darker towards the belly and down the legs; one shade
darker where boxes meet; clumped noise for the thin pale bristles over the skin, different on the
two sides. The snout disc is a shade rosier with two dark nostrils; the inner ears are darker;
the tail's curl is cut out of its plane.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("pig_skin")
HOOF = ramp("bear_fur")

# Skull front, from the model stage's grid: eyes at row 1 (y 11), columns 1 and 6.
EYE = """
    a0
"""
LID = """
    a3
"""
# Snout front, 4 x 3: the flat disc, two nostrils on the middle row, the lower lip a shade darker.
NOSE = """
    a4 a4 a4 a4
    a1 a3 a3 a1
    a3 a3 a3 a2
"""
# Inner ear (front face of each ear, 2 x 3): darker towards the opening at the bottom.
EAR = """
    a4 a4
    a3 a3
    a2 a3
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def skin(p):
    """The pink skin everywhere: orientation, height, joints."""
    base = 4.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms (the belly)
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 10) / 14                          # lighter along the back, darker to the belly
    legs = is_(p, "leg")
    base -= legs * ((6 - p.y) / 6 * 0.8)             # legs darken a little downwards
    base -= (p.joint < 1) & ~(legs & (p.y > 5))      # occlusion where boxes meet, not on the legs' top rows
    base += (p.noise(2.0, seed=5) > 0.82) * 0.8      # thin pale bristles in small clumps
    return base


def snout(p):
    return 3.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)


def tail(p):
    return 3.5 + (p.fy == 0) * 0.5


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(SKIN, break_up(skin, shift=0.9, speckle=0.04))
    sheet.shade(SKIN, break_up(tail, shift=0.6), cubes="tail")
    sheet.shade(SKIN, break_up(snout, shift=0.8, speckle=0.03), cubes="snout")
    # The hooves: the lowest row of each leg, brown horn; smooth, so only the front a shade lighter.
    sheet.shade(HOOF, lambda p: np.where(p.y < 1, 2 + (p.nz < -0.5), np.nan), cubes=[
        "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"])
    sheet.feature("snout", "north", NOSE, {"a": SKIN})
    sheet.feature("skull", "north", LID if blink else EYE, {"a": SKIN}, at=(1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": SKIN}, mirror=True)
    # The curl: the tail plane's middle row cut away on one side, so the three rows read as a loop.
    sheet.clear(cubes="tail", where=lambda p: (p.fy == 1) & (p.x < 0))
    sheet.match_flush()                 # legs' top rows lie against the body: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
