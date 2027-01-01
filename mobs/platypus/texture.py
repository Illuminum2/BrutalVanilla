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


def clumped(rule, scale=1.6, seed=3, share=0.32):
    """The rule in calm clumps of fur two to six texels across: on every face a shade lighter on `share` of its
    texels, a shade darker on as many, no dither; the rule's own steps get a wavy border."""
    def painted(p):
        value, clump = rule(p) + np.zeros(len(p.x)), p.noise(scale, seed)
        value = np.floor(value + 0.5 + 0.8 * (p.noise(2.5, seed + 9) - 0.5))
        for cube, face in set(zip(p.cube, p.face)):
            on = (p.cube == cube) & (p.face == face)
            low, high = np.quantile(clump[on], [share, 1 - share])
            value[on] += (clump[on] > high) * 1.0 - (clump[on] < low)
        return value
    return painted


def coat(p):
    base = 2.4 + (p.y - 3) / 5                  # darker towards the belly
    base += (p.ny > 0.5) * 0.8                  # tops
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.5                 # where boxes meet
    return np.clip(base, 1.0, 4.2)


def belly(p):
    """The underside and the lowest row of the flanks: pale golden fur, fading up the sides."""
    under = p.ny < -0.5
    low_flank = (abs(p.ny) < 0.5) & (p.y < 2) & (p.cube == "torso")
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
    """Two nostrils on top of the bill, on its front row of texels (wherever the tip is, so a shorter
    bill gets them too), a texel apart."""
    return np.where((p.ny > 0.5) & (p.z < p.z.min() + 0.5) & (abs(p.x) < 1), 0.5, np.nan)


def eye_spot(p, blink):
    """The eye sits in a groove on the skull's side just above the bill, at its front texel; a
    small pale spot just behind it. Shut, the
    eye is a lid: the coat, two steps darker than round it."""
    side = (abs(p.nx) > 0.5) & (p.y > 2) & (p.y < 3)
    eye = side & (p.z < -4)
    spot = side & (p.z > -4) & (p.z < -3)
    return eye, spot


def soft(rule):
    """The young's softer fur: a little lighter, with less contrast between top and flank."""
    return lambda p: 0.75 * rule(p) + 0.9


def paint(model, blink=False, form=None):
    """Paint the texture; with blink=True the same with the eyes shut. form "young" softens the fur."""
    sheet = Sheet(model.read())
    young = form == "young"
    sheet.shade(FUR, clumped(soft(coat) if young else coat))
    sheet.shade(BELLY, clumped(belly))
    sheet.shade(SKIN, clumped(bill, share=0.25), cubes="bill")
    sheet.shade(SKIN, nostrils, cubes="bill")
    sheet.shade(SKIN, break_up(feet, shift=0.8), cubes=LEGS)
    sheet.shade(FUR, clumped(tail), cubes="tail")
    eye, spot = (lambda p: eye_spot(p, blink)[0]), (lambda p: eye_spot(p, blink)[1])
    sheet.shade(FUR if blink else SKIN, 0, cubes="skull", where=eye)
    sheet.shade(BELLY, 1.6, cubes="skull", where=spot)
    sheet.match_flush()                         # all four feet share planes with the torso's sides and ends
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
