"""The pipistrelle's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the brown coat (the belly a step paler, as the real bat), panda_brown for the
dark skin: wings, ears, muzzle, feet and eyes. Tops lighter, undersides and joints darker.
The wings are thin planes drawn from maps. All rest rotations are about z, so p.z is the same
folded or spread: the wing's leading edge is its front row (z -2).
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
SKIN = ramp("panda_brown")

# The wing's skin, one row per texel of the chord (leading edge first), one column per texel from the
# shoulder to the wrist and from the wrist to the tip; steps of SKIN, . is open air. The dark lines are
# the bones: the forearm, then the fingers fanning out from the wrist; behind them the hand narrows.
ARM_MAP = """
    0 0 0
    2 2 1
    2 2 2
    1 1 1
"""
HAND_MAP = """
    0 0 0
    0 1 2
    2 0 1
    0 . .
"""
# Skull front, 4 x 3, and its sides, 2 x 3: the eye wraps round the top front corner.
EYE = "b0"
# The eye shut: a lid a step darker than the fur around it.
SHUT = "a1"
# Muzzle front, 2 x 2: the nose on the top row, the chin below.
NOSE = """
    b0 b0
    b2 b2
"""


def coat(p):
    base = 3.4 + (p.ny > 0.5) * 0.9           # tops
    base -= (p.nz > 0.5) * 0.6                 # the back end
    base += (p.ny < -0.5) * 0.7                # the belly: paler, as the real bat's
    base -= ((p.joint < 1) & (p.ny < 0.5)) * 0.6   # where boxes meet: the neck, the shoulders
    return base


def feet(p):
    return 1.2 + (p.ny > 0.5) * 0.6


def muzzle(p):
    return 1.9 + (p.ny > 0.5) * 0.6


def draw(sheet, cubes, template, column, row):
    """Paint both faces of thin planes from a map; `column` and `row` find a texel's cell in it."""
    cells = np.array([line.split() for line in template.split("\n") if line.strip()])
    cell = lambda p: cells[row(p).clip(0, len(cells) - 1), column(p).clip(0, len(cells[0]) - 1)]
    sheet.shade(SKIN, lambda p: np.where(cell(p) == ".", "0", cell(p)).astype(float), cubes=cubes)
    sheet.clear(cubes=cubes, where=lambda p: cell(p) == ".")


def chord(p):
    return np.floor(p.z + 2).astype(int)


def ear(p):
    """A dark shell with a paler hollow at its foot, seen from the front."""
    return 1 + ((p.nz < -0.5) & (p.fy > 0)) * 2 + (p.nz > 0.5) * (p.noise(1.5, 4) > 0.5)


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, lambda p: np.clip(break_up(coat)(p), 1, 6), cubes=["torso", "skull"])
    sheet.shade(SKIN, feet, cubes=["leg_right", "leg_left"])
    sheet.shade(SKIN, muzzle, cubes="muzzle")
    # At rest the arm hangs down from the shoulder (y 3) and the hand goes back up from the wrist (y 0).
    draw(sheet, ["wing_right", "wing_left"], ARM_MAP, lambda p: np.floor(3 - p.y).astype(int), chord)
    draw(sheet, ["wing_tip_right", "wing_tip_left"], HAND_MAP, lambda p: np.floor(p.y).astype(int), chord)
    ramps = {"a": FUR, "b": SKIN}
    sheet.shade(SKIN, ear, cubes=["ear_right", "ear_left"])
    sheet.feature("muzzle", "north", NOSE, ramps)
    lid = SHUT if blink else EYE
    sheet.feature("skull", "north", lid, ramps, at=(0, 0), mirror=True)
    sheet.feature("skull", "east", lid, ramps, at=(1, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
