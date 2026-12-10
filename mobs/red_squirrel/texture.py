"""The red squirrel's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: squirrel_fur (7 shades, 0 dark .. 6 light) for the coat, eyes and nose; squirrel_cream
(4 shades) for the belly, chest and throat. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the paws; one shade darker where boxes meet; clumped noise for the
fur, different on the two sides. The tail is a shade browner than the back with lighter tips in
clumps, the ear tufts dark.

Coats (docs/mobs/building.md#coats): dark paints the coat from squirrel_dark (6 shades, the coat's
values shifted down to fit), winter from squirrel_grey (7 shades, as the main coat); both keep the
cream belly and the dark eyes and nose from squirrel_fur. The winter coat's tufts are dark in every
texture; only that coat shows them.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("squirrel_fur")
CREAM = ramp("squirrel_cream")
# The coat's ramp per coat (None: the main one), and the shift of the coat's values onto it.
COATS = {None: (FUR, 0.0), "dark": (ramp("squirrel_dark"), -0.9), "winter": (ramp("squirrel_grey"), 0.0)}

# Skull front, 4 x 3, from the model stage's face grid: eyes in row 0 (y 6), columns 0 and 3,
# wrapping round to the sides (EYE_SIDE, the front column of each side face).
EYE = """
    a0
"""
LID = """
    a2
"""
# Muzzle front, 2 x 2: the dark nose across its top row, the coat below (notes 28, 30: no cream on
# the face).
NOSE = """
    a1 a1
    b3 b3
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def fur(p):
    """The red fur everywhere: orientation, height, joints."""
    base = 3.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 4) / 6                            # lighter along the back, darker to the paws
    legs = is_(p, "leg")
    base -= legs * (3 - np.minimum(p.y, 3)) / 3 * 1.0    # paws a shade darker
    base -= (p.joint < 1) & ~(legs & (p.y > 2))      # occlusion where boxes meet, not on the legs' top rows
    return base


def tail(p):
    """The tail: a shade browner than the back, tips lighter in clumps."""
    base = 3.0 + (p.ny > 0.5) * 0.6 - (p.nz > 0.5) * 0.4 - (p.joint < 1) * 0.8
    base += (p.noise(2.5, seed=12) - 0.5) * 1.6      # bushy clumps, darker and lighter
    base += (p.noise(1.8, seed=11) > 0.72) * 1.5     # pale tips of the long hairs
    rim = (p.fx == 0) | (p.fx == p.fw - 1)
    base += rim * (np.abs(p.nx) < 0.5) * 0.6         # the fringe along the tail's edges catches the light
    return base


def ear(p):
    """The ear: red at the root, the tuft on its top texel dark."""
    up = p.fh - 1 - p.fy                             # 0 on the lowest row
    return np.where(up == 0, 3.5, 1.2)


def belly(p):
    """Cream on the underside, the chest's front, the throat and the muzzle's underside; none on the
    face's front and sides (note 28)."""
    under = (p.ny < -0.5) & (is_(p, "torso") | is_(p, "skull") | is_(p, "muzzle"))
    chest = is_(p, "torso") & (p.nz < -0.5)
    return under | chest


def paint(model, blink=False, coat=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    COAT, shift = COATS[coat]
    sheet.shade(COAT, break_up(lambda p: fur(p) + shift))
    sheet.shade(COAT, break_up(lambda p: tail(p) + shift, shift=1.2), cubes=["tail", "tail_mid", "tail_tip"])
    sheet.shade(COAT, lambda p: ear(p) + shift, cubes=["ear_right", "ear_left"])   # two texels each: no room for noise
    sheet.shade(COAT, 0.8, cubes=["tuft_right", "tuft_left"])
    sheet.shade(CREAM, break_up(lambda p: 2.4 - (p.ny < -0.5) * 0.6 - (p.joint < 1), shift=1.0),
                where=belly)
    sheet.feature("muzzle", "north", NOSE, {"a": FUR, "b": COAT})
    # note 26: the muzzle's lower side texels red, not dark (cream only on the lip's front)
    sheet.shade(COAT, 3.5 + shift, where=lambda p: is_(p, "muzzle") & (np.abs(p.nx) > 0.5) & (p.y < 5))
    eye_side = lambda p: is_(p, "skull") & (np.abs(p.nx) > 0.5) & (p.y > 6) & (p.z < -4)
    if blink:
        sheet.feature("skull", "north", LID, {"a": COAT}, at=(0, 0), mirror=True)
        sheet.shade(COAT, 2 + shift, where=eye_side)
    else:
        sheet.feature("skull", "north", EYE, {"a": FUR}, at=(0, 0), mirror=True)
        sheet.shade(FUR, 0, where=eye_side)
    sheet.match_flush()                 # legs' top rows lie in the torso's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
