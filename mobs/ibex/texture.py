"""The ibex's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, panda_brown (4 shades) for horns,
hooves, nose and eyes, bear_muzzle (5 shades) for the pale muzzle and the eye's ring.
Light from the top left; tops lighter, bottoms and backs darker; darker towards the hooves;
one shade darker where boxes meet. The horns carry a ridge on every second texel.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
PALE = ramp("bear_muzzle")

HORNS = [f"horn_{i}_{side}" for i in range(1, 6) for side in ("right", "left")]
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HOOF_TOP = 2   # the lowest 2 rows of each leg are hoof

# Skull front (6 x 6, row 0 at y 23): the eye at row 2 in the outer column, a darker brow above it.
EYE = """
    f2
    d0
"""
SHUT = """
    f2
    f1
"""
# Skull side, from its front edge back: dark pupil, pale ring, the brow above both.
EYE_RIGHT = """
    f2 f2
    d0 p3
"""
SHUT_RIGHT = """
    f2 f2
    f1 f1
"""
# Muzzle front (4 x 3): nose pad with two nostrils.
NOSE = """
    .. d2 d2 ..
    d0 d1 d1 d0
    .. d1 d1 ..
"""


def coat(p):
    base = 3.9
    base += (p.ny > 0.5) * 0.6                       # tops
    base -= (p.ny < -0.5) * 1.6                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += np.clip((p.y - 12) / 9, -0.9, 0.6)       # lighter up the back, darker to the belly
    legs = np.isin(p.cube, LEGS)
    base -= legs * np.clip((9 - p.y) / 9, 0, 1) * 1.2   # legs darken down to the hooves
    base -= ((p.joint < 1) & ~(legs & (p.y > 7))) * 0.8
    base -= np.isin(p.cube, ["tail", "beard"]) * 1.6
    base -= np.char.startswith(p.cube.astype(str), "ear") * 0.5
    return np.clip(base, 0.9, 5.3)                   # inside the ramp, so break_up still varies


def muzzle(p):
    return np.clip(2.2 + (p.ny > 0.5) * 0.7 - (p.ny < -0.5) * 1.0 - (p.joint < 1) * 0.5
                   - (p.cube == "jaw") * 0.7, 0.6, 3.6)


def horn(p):
    """Ridges across the horn: rows on the upright boxes, rows or columns along the lying ones."""
    lying = np.isin(p.cube, [f"horn_{i}_{s}" for i in (3, 4) for s in ("right", "left")])
    sides = np.isin(p.face, ["east", "west"])
    step = np.where(lying & sides, p.fx, p.fy)
    tip = np.char.startswith(p.cube.astype(str), "horn_5")
    # Whole steps: a fraction would be dithered and break the bands into spots.
    return np.clip(1.0 + (step % 2 == 0) * 1.0 + (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - tip * 1.0, 0, 3)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.8 + (p.nz < -0.5) * 0.5 + p.y * 0.2, np.nan)


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(coat, shift=0.9, scale=4, speckle=0.03))
    sheet.shade(PALE, break_up(muzzle, shift=0.6, speckle=0.02), cubes=["muzzle", "jaw"])
    sheet.shade(DARK, break_up(horn, shift=0.2, speckle=0.02), cubes=HORNS)
    sheet.shade(DARK, break_up(hoof, shift=0.6, speckle=0.02), cubes=list(LEGS))
    ramps = {"d": DARK, "f": FUR, "p": PALE}
    sheet.feature("muzzle", "north", NOSE, ramps)
    sheet.feature("skull", "north", SHUT if blink else EYE, ramps, at=(0, 1), mirror=True)
    # The mob's right side is the east face; seen from outside its front edge is on the left or
    # the right, so find the column by position and not by guess.
    east = [i for i in range(len(sheet.texels.x)) if sheet.texels.cube[i] == "skull" and sheet.texels.face[i] == "east"]
    front = min(east, key=lambda i: sheet.texels.z[i])
    first = sheet.texels.fx[front] == 0
    grid = SHUT_RIGHT if blink else EYE_RIGHT
    if not first:
        grid = "\n".join(" ".join(reversed(line.split())) for line in grid.strip().splitlines())
    sheet.feature("skull", "east", grid, ramps, at=(0 if first else 3, 1), mirror=True)
    # A ragged lower end on the beard.
    sheet.clear(cubes="beard", where=lambda p: (p.fh - 1 - p.fy == 0) & (p.z > -12))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
