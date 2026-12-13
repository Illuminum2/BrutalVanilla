"""Paints the green sea turtle: an olive-brown shell with dark radiating streaks and scute seams,
a cream belly, dark grey skin with pale scale edges and undersides.

Every colour is a step of sea_turtle_shell, sea_turtle_skin or pike_belly. Run by build.py.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SHELL = ramp("sea_turtle_shell")   # 0 .. 6, dark to light
SKIN = ramp("sea_turtle_skin")     # 0 .. 5
PALE = ramp("pike_belly")          # 0 .. 3

# check counts 8 colours on "shell up": two of them are skin texels under the head, never seen.
CARAPACE = ["shell", "dome"]
FLIPPERS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
SEAMS_Z = (-2.5, 1.5)              # seams between the vertebral scutes on the dome
COSTAL_SEAMS_Z = (-0.5, 3.5)       # seams between the costal scutes, on the dome's flanks
VERTEBRAL = 3                      # the vertebral scutes run down the dome's middle, |x| < 3


def carapace(p):
    """Lightest on the dome's crown, a step darker on its flanks and on the rim, darkest on the rim's
    sides, so the shell reads as rounded; dark streaks radiate from each scute's back edge."""
    top, side, rim = p.ny > 0.5, np.abs(p.nx) > 0.5, p.cube == "shell"
    value = 3.4 + 0.8 * top - 0.7 * side - 1.0 * (p.nz > 0.5) - 0.06 * p.z - 0.9 * rim
    angle = np.arctan2(np.abs(p.x), p.z + 9)
    streak = ((angle * 7 + 1.2 * p.noise(3, seed=4)) % 1) < 0.35
    value = value - 1.3 * (streak & (top | side & ~rim))
    dome = p.cube == "dome"
    vertebral = top & (np.abs(p.x) < VERTEBRAL)
    seam = dome & (vertebral & np.any([np.abs(p.z - z) < 0.5 for z in SEAMS_Z], axis=0)
                   | top & (np.abs(np.abs(p.x) - VERTEBRAL - 0.5) < 0.5)
                   | ~vertebral & np.any([np.abs(p.z - z) < 0.5 for z in COSTAL_SEAMS_Z], axis=0))
    value = np.where(seam, 0.8, value)
    rim = (p.cube == "shell") & (np.abs(p.nx) > 0.5) & (p.y < 3)    # the shell's lower edge, in shade
    return np.clip(value - 0.8 * rim - 0.7 * (p.joint < 1), 0.8, 5.0)


def skin(p):
    """Darker above, a texel lighter on the head's front, pale scale edges scattered on top."""
    value = 2.0 + 0.6 * (p.ny > 0.5) + 0.5 * (p.nz < -0.5) - 0.5 * (p.joint < 1)
    return np.where((p.ny > 0.5) & (p.grain(6) > 0.82), 4.4, value)


def is_pale_skin(p):
    """Undersides of the head and flippers, and the flippers' trailing edges, are cream."""
    under = p.ny < -0.5
    trailing = np.isin(p.cube, FLIPPERS) & (p.nz > 0.5)
    throat = (p.cube == "head") & (np.abs(p.nx) > 0.5) & (p.y < 2)
    return under | trailing | throat


def is_eye(p):
    side = (np.abs(p.nx) > 0.5) & (p.z < -11)
    front = (p.nz < -0.5) & (np.abs(p.x) > 2)
    return (p.cube == "head") & (side | front) & (p.y > 3) & (p.y < 4)


def beak(p):
    """The beak on the head's front: horn-coloured, a dark mouth line under it."""
    return np.where(p.y < 2, 0.5, 4.6)


def is_beak(p):
    return (p.cube == "head") & (p.nz < -0.5) & (np.abs(p.x) < 2) & (p.y < 3)


def paint(model, form=None, blink=False):
    """form "young": the hatchling's near-black shell with a pale rim; "male": the tail in skin."""
    sheet = Sheet(model.read())
    if form == "young":
        shell = lambda p: np.where((np.abs(p.nx) > 0.5) | (p.nz > 0.5), 0.6, np.clip(carapace(p) - 2.0, 0.3, 2.4))
        sheet.shade(SHELL, break_up(shell, shift=0.6, speckle=0.02), cubes=CARAPACE)
        sheet.shade(PALE, break_up(lambda p: 1.4, shift=0.6, speckle=0.02), cubes=["shell"],
                    where=lambda p: ((np.abs(p.nx) > 0.5) | (np.abs(p.nz) > 0.5)) & (p.fy == p.fh - 1))
    else:
        sheet.shade(SHELL, break_up(carapace, shift=0.8, speckle=0.03), cubes=CARAPACE)
    sheet.shade(PALE, break_up(lambda p: 2.2 - 0.8 * (p.ny < -0.5) - 0.6 * (p.joint < 1), shift=1.0, speckle=0.03),
                cubes=["belly"])
    parts = ["head"] + FLIPPERS + (["tail"] if form == "male" else [])
    sheet.shade(SKIN, break_up(skin, shift=1.0, speckle=0.05), cubes=parts)
    sheet.shade(PALE, break_up(lambda p: 1.6 - 0.6 * (p.joint < 1), shift=0.8, speckle=0.03), cubes=parts,
                where=is_pale_skin)
    sheet.shade(SHELL, beak, where=is_beak)
    sheet.shade(SKIN, 2.5 if blink else 0, where=is_eye)

    sheet.match_flush()
    if sheet.warnings:
        print("\n".join(sheet.warnings))
    return sheet.image
