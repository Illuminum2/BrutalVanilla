"""The marmot's texture, painted by rules in model space (docs/texturing.md).

Ramps: marmot_fur (8 shades, 0 dark .. 7 light) for the grizzled coat, the dark cap, the paws,
the tail's tip, the eyes and the nose; bear_muzzle (5 shades) for the pale muzzle and cheeks
and the tawny belly. Light from the top left; tops lighter, bottoms and backs darker; the
back lighter than the flanks; one shade darker where boxes meet; clumped grizzled tips,
different on the two sides. The tail darkens to a near-black tip at the back.

Variants: pale and dark shift the coat to the ramp's light or dark half; autumn_fat is painted
as the main model, its extra fat box by the same rules.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("marmot_fur")
PALE = ramp("bear_muzzle")

# Skull front, 4 x 3, from the model stage's grid: eyes on row 0 at columns 0 and 3,
# the muzzle covers columns 1-2 of rows 1-2; the cheeks beside it are pale.
EYE = """
    f0
"""
LID = """
    f2
"""
CHEEK = """
    m3
    m2
"""
# Muzzle front, 2 x 2: the dark nose on the top row, the pale chin below.
NOSE = """
    f1 f1
    m4 m3
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def coat(p):
    """The grizzled fur everywhere: orientation, height, joints, the dark cap on the head."""
    base = 3.8
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4               # sides a little down
    base -= (p.nz > 0.5) * 1.0                       # backs
    base += (p.y - 4) / 3                            # lighter along the back, darker to the belly
    legs = is_(p, "leg")
    base -= legs * ((3 - p.y) / 3 * 2.0 + 0.5)       # paws dark, as on the animal
    base -= (p.joint < 1) & ~(legs & (p.y > 1))      # occlusion where boxes meet, not on the legs' top rows
    base += (p.noise(2.0, seed=3) > 0.75) * 1.0      # clumps of pale grizzled tips
    cap = is_(p, "skull") & ((p.ny > 0.5) | (p.y > 6) & (p.nz > -0.5)) | is_(p, "ear")
    base -= cap * 1.8                                # the dark crown and ears, not on the face: the eyes show
    base += is_(p, "skull") * (p.nz > 0.5) * 2.5     # the back of the head about as light as the crown (note 5)
    return base


def belly(p):
    """The tawny underside: the pale ramp's darker half, in shadow."""
    return 1.2 - (p.joint < 1)


def muzzle(p):
    return 3.0 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) * 1.5 - (np.abs(p.nx) > 0.5) * 0.5


def pale(p):
    """Paler, greyer-blond coat for high slopes near the snow: the ramp's light half, less contrast."""
    return coat(p) * 0.6 + 2.6


def dark(p):
    """Dark chocolate-brown coat: the ramp's dark half, the grizzled tips kept."""
    return coat(p) * 0.8 - 0.9


COATS = {"pale": pale, "dark": dark}
BELLY_SHIFT = {"pale": 1.5, "dark": -0.5}


def paint(model, blink=False, variant=None):
    """Paint the main texture or a variant's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    fur = COATS.get(variant, coat)
    sheet.shade(FUR, break_up(fur))
    shift = BELLY_SHIFT.get(variant, 0)
    sheet.shade(PALE, break_up(lambda p: belly(p) + shift, shift=1.0), cubes=["chest", "rump"] + (["fat"] if variant == "autumn_fat" else []), faces="down")
    sheet.shade(FUR, break_up(lambda p: fur(p) - np.clip(p.z - 6, 0, 2) * 1.2, shift=1.0), cubes="tail")
    sheet.shade(PALE, break_up(muzzle, shift=0.8, speckle=0.03), cubes="muzzle")
    sheet.feature("muzzle", "north", NOSE, {"f": FUR, "m": PALE})
    sheet.feature("skull", "north", CHEEK, {"m": PALE}, at=(0, 1), mirror=True)
    sheet.feature("skull", "north", LID if blink else EYE, {"f": FUR}, at=(0, 0), mirror=True)
    sheet.match_flush()                 # legs' outer sides lie in the body's sides (and the fat's in the rump's): same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
