"""The platypus's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the dense dark brown coat, bear_muzzle for the paler golden belly and the
small pale spot behind each eye, skunk_black for the bare skin: the bill (dark slate grey) and
the webbed feet.
Tops are lighter, undersides and joints darker. Nothing is one flat colour.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
BELLY = ramp("bear_muzzle")
SKIN = ramp("skunk_black")

LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]


def coat(p):
    base = 2.4 + (p.y - 3) / 5                  # darker towards the belly
    base += (p.ny > 0.5) * 0.8                  # tops
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.5                 # where boxes meet
    return np.clip(base, 1.0, 4.2)


def belly(p):
    """The underside and the lowest row of the flanks: pale golden fur, fading up the sides."""
    under = p.ny < -0.5
    low_flank = (abs(p.ny) < 0.5) & (p.y < 2) & np.isin(p.cube, ["torso", "skull"])
    return np.where(under, 1.2 - (p.joint < 1) * 0.6, np.where(low_flank, 2.2, np.nan))


def bill(p):
    """Smooth dark skin: the top lighter, the edges and underside darker."""
    return 3.0 + (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.5 - (p.joint < 1) * 0.8


def feet(p):
    """The bare webbed feet: the part of each leg below the belly. All four boxes are alike, so the
    front feet show as the broad paddles by paint: their webbing a step lighter, with a lighter
    rim along the front, where it spreads past the claws."""
    front = np.char.find(p.cube, "front") >= 0
    base = 1.6 + front * 0.8 + (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0
    rim = front & (p.nz < -0.5)
    return np.where(p.y < 1, base + rim * 1.0, np.nan)


def tail(p):
    """The paddle tail: coarser, darker fur than the body, bare and paler underneath."""
    return np.where(p.ny < -0.5, 0.8, 1.8 + (p.ny > 0.5) * 0.8)


def nostrils(p):
    """Two nostrils on top of the bill, a texel from its tip, a texel apart."""
    return np.where((p.ny > 0.5) & (p.z < -7) & (abs(p.x) < 1), 0.5, np.nan)


def eye_spot(p, blink):
    """The eye sits in a groove on the skull's side just above the bill, at its front texel; a
    small pale spot just behind it. Shut, the eye is fur."""
    side = (abs(p.nx) > 0.5) & (p.y > 2) & (p.y < 3)
    eye = side & (p.z < -4)
    spot = side & (p.z > -4) & (p.z < -3)
    return eye, spot


def paint(model, blink=False):
    """Paint the texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(coat))
    sheet.shade(BELLY, break_up(belly, shift=0.8))
    sheet.shade(SKIN, break_up(bill, shift=0.8, speckle=0.04), cubes="bill")
    sheet.shade(SKIN, nostrils, cubes="bill")
    sheet.shade(SKIN, break_up(feet, shift=0.8), cubes=LEGS)
    sheet.shade(FUR, break_up(tail, shift=1.0), cubes="tail")
    eye, spot = (lambda p: eye_spot(p, blink)[0]), (lambda p: eye_spot(p, blink)[1])
    if not blink:
        sheet.shade(SKIN, 0, cubes="skull", where=eye)
    sheet.shade(BELLY, 3, cubes="skull", where=spot)
    sheet.match_flush()                         # all four feet share planes with the torso's sides and ends
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
