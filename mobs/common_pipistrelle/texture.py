"""The pipistrelle's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the brown coat (the belly a step paler, as the real bat), panda_brown for the
dark skin: wings, ears, muzzle, feet and eyes. Tops lighter, undersides and joints darker.
All rest rotations are about z, so p.z is the same folded or spread: the wing's leading edge is
its front row (z -2), and a finger bone runs along the hand at z 0.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
SKIN = ramp("panda_brown")

WINGS = ["wing_right", "wing_left", "wing_tip_right", "wing_tip_left"]
EARS = ["ear_right", "ear_left"]

# Skull front, 4 x 3, from the face grid in build.py: the eye in the top outer corner.
EYE = """
    b0
"""
# The eye shut: a lid a step darker than the fur around it.
SHUT = """
    a2
"""
# Muzzle front, 2 x 2: two nostrils on the top row, the mouth line below.
NOSE = """
    b0 b0
    b1 b1
"""


def coat(p):
    base = 3.4 + (p.ny > 0.5) * 0.9           # tops
    base -= (p.nz > 0.5) * 0.6                 # the back end
    base += (p.ny < -0.5) * 0.7                # the belly: paler, as the real bat's
    base -= (p.joint < 1) * 0.8                # where boxes meet: the neck, the shoulders
    return base


def skin(p):
    """Wing membrane, ears, feet: dark skin, the leading edge and the finger bone darkest."""
    base = 2.0 + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 0.6
    bone = (p.z < -1.5) | ((p.z > 0) & (p.z < 1) & np.isin(p.cube, ["wing_tip_right", "wing_tip_left"]))
    return base - bone * 1.2


def muzzle(p):
    return 1.6 + (p.ny > 0.5) * 0.6 - (p.joint < 1) * 0.6


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, lambda p: np.clip(break_up(coat)(p), 1, 6), cubes=["torso", "skull"])
    sheet.shade(SKIN, lambda p: np.clip(break_up(skin, shift=0.8, speckle=0.04)(p), 0, 3), cubes=WINGS + EARS
                + ["leg_right", "leg_left"])
    sheet.shade(SKIN, lambda p: np.clip(break_up(muzzle, shift=0.6)(p), 0, 3), cubes="muzzle")
    ramps = {"a": FUR, "b": SKIN}
    sheet.feature("muzzle", "north", NOSE, ramps)
    sheet.feature("skull", "north", SHUT if blink else EYE, ramps, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
