"""The bear's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, bear_muzzle
(5 shades) for the snout. Light from the top left; tops lighter, bottoms
and backs darker; darker towards the belly and the paws; one shade darker
where boxes meet; clumped noise for the fur, different on the two sides (note 7). The planes (neck ruff, flank
fringes) get a ragged lower edge of transparent texels (note 2).
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
MUZZLE = ramp("bear_muzzle")

PLANES = ("ruff", "fringe_right", "fringe_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")

# Face of the skull, from the model stage's grid: eyes at row 2 (y 14), columns 1 and 6.
EYE = """
    a0
"""
BROW = """
    a3
"""
# Snout front, 4 x 4: the nose on the top two rows, the mouth below it darker.
NOSE = """
    .. a0 a0 ..
    .. a1 a1 ..
    .. .. .. ..
    .. .. .. ..
"""
# Inner ear (front face of each ear, 2 x 2): darker.
EAR = """
    a2 a2
    a1 a2
"""


def coat(p):
    """The fur everywhere: orientation, height, joints, clumped noise."""
    base = 3.0
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.5               # sides a half step down
    base -= (p.nz > 0.5) * 1.0                       # backs (faces looking back)
    base += (p.y - 13) / 9                           # lighter towards the back, darker towards belly and paws
    legs = np.char.find(p.cube.astype(str), "leg") >= 0
    base -= legs * (9 - p.y) / 9 * 1.6 - legs * 0.3            # legs darken gradually downwards, from body shade at the top (note 8)
    base -= (p.y < 2.5) * legs * 0.5                 # paws darker still
    base += legs * (p.noise(1.0, seed=11, mirror=False) - 0.5) * 1.4   # ragged band edges on the legs (note 9)
    base -= (p.joint < 1) & ~(legs & (p.y > 8))      # occlusion where boxes meet, but not on the legs' top rows
    base += (p.noise(2.5, seed=3, mirror=False) > 0.78) * 1.0      # clumps of lighter tips
    base -= (p.noise(2.5, seed=8, mirror=False) > 0.82) * 1.0      # clumps of darker under-fur
    base += (p.noise(6, seed=21, mirror=False) - 0.5) * 0.9    # broad, slight shifts of the coat (note 17)
    dots = p.grain(seed=4, mirror=False)
    base += (dots > 0.95) * 1.0 - (dots < 0.04) * 1.0          # scattered single hairs lighter or darker (note 17)
    shoulder = np.isin(p.cube, ["hump", "shoulders"]) & (p.ny > 0.5)
    base += shoulder * 0.5                           # the hump catches the light
    return base


def snout(p):
    base = 2.0 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)
    return base


# Per plane: the texel columns along its edge (floor of x for the ruff, of z for the
# fringes) cut from the lowest row and from the row above it. Each side differs (note 6).
CUTS = {
    "ruff": ({-4, -1, 1, 3}, {-4, 2}),
    "fringe_right": ({-5, -2, 0, 3}, {-5, 4}),
    "fringe_left": ({-4, -1, 2, 4}, {-5, 1}),
}
# Streaks along each plane (half a shade each): a shade offset per column, so the hair does not read as one colour.
STREAK = (0, 1, 0, -1, 1, 1, 0, -1, 0, 1, -1)


def plane_streaks(p):
    """Planes: the coat at that place (so the fringe continues the flank, note 7), with a
    half-step streak per column and lighter tips on the lowest row."""
    along = np.where(p.cube == "ruff", p.x, p.z)
    k = np.floor(along).astype(int) + np.where(p.cube == "fringe_left", 3, 0) + 5
    streak = np.asarray(STREAK)[k % len(STREAK)]
    up = p.fh - 1 - p.fy
    return coat(p) + 0.5 + streak * 0.5 + (up == 0) * 0.5


def ragged(sheet):
    """Clear the CUTS texels along the lower edge of each plane, on both its sides."""
    p = sheet.texels
    for cube, (lowest, second) in CUTS.items():
        sel = p.cube == cube
        along = np.floor(p.x[sel] if cube == "ruff" else p.z[sel]).astype(int)
        up = p.fh[sel] - 1 - p.fy[sel]                         # 0 on the lowest row, 1 on the next
        cut = ((up == 0) & np.isin(along, list(lowest))) | ((up <= 1) & np.isin(along, list(second)))
        sheet.pixels[p.v[sel][cut], p.u[sel][cut]] = 0


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, coat)
    sheet.shade(FUR, plane_streaks, cubes=list(PLANES))
    sheet.shade(FUR, break_up(0.8, shift=1.0, speckle=0.08), cubes=list(LEGS), faces="down")   # soles: dark, not one flat colour
    sheet.shade(MUZZLE, snout, cubes="snout")
    sheet.feature("snout", "north", NOSE, {"a": FUR})
    sheet.feature("skull", "north", BROW if blink else EYE, {"a": FUR}, at=(1, 2), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": FUR}, mirror=True)
    ragged(sheet)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
