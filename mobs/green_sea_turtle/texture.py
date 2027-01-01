"""Paints the green sea turtle: an olive-brown shell with a drawn map of scutes and their seams,
a cream belly, dark grey skin with pale scale edges and undersides.

Every colour is a step of sea_turtle_shell, sea_turtle_skin or pike_belly. Run by build.py.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SHELL = ramp("sea_turtle_shell")   # 0 .. 6, dark to light
SKIN = ramp("sea_turtle_skin")     # 0 .. 5
PALE = ramp("pike_belly")          # 0 .. 3

CARAPACE = ["shell", "dome"]
ARMS = ["front_leg_right", "front_leg_left"]
FLIPPERS = ARMS + ["hind_leg_right", "hind_leg_left"]

# The carapace from above, right half (the left mirrors it): a row a texel of z from the front edge back, a
# column a texel out from the middle. "s" is a seam; six-sided vertebral scutes run down the middle, the
# costal seams leave from their corners, the last column and the ends are the marginal scutes.
SCUTES = ("44444s4",
          "44444s4",
          "444s444",
          "44s445s",
          "554s444",
          "444sss4",
          "445s444",
          "54s445s",
          "sss5544",
          "45s444s",
          "454s544",
          "444sss4",
          "544s444",
          "44s445s",
          "44s4444",
          "54s4444")
SEAM = 2
HEAD_TOP = ("323323",        # the head's scales from above, front row first; "p" is a pale scale edge
            "23pp32",
            "p2332p",
            "332233",
            "3p33p3")
FLIPPER_TOP = ("23323323",   # along the flipper, a row a texel across it
               "3p223p32",
               "2332p233",
               "p32p332p")


def _read(rows, row, column, **named):
    """The map's value at each texel: digits as they are, letters by name."""
    values = np.array([[named[c] if c in named else float(c) for c in line] for line in rows])
    return values[np.clip(row, 0, len(rows) - 1).astype(int), np.clip(column, 0, len(rows[0]) - 1).astype(int)]


def _depth(p):
    """Texels behind the front of the head, 0.5 for its first row."""
    return p.z - p.z[p.cube == "head"].min()


def carapace(p):
    """The scute map seen from above. A wall carries on the seams at its top and is darker further down,
    so the scutes run over the step."""
    x, z = np.abs(p.x) - 0.5 * np.abs(p.nx), p.z - 0.5 * p.nz
    value = _read(SCUTES, np.floor(z) + 8, np.floor(x), s=SEAM)
    wall, rim = p.ny < 0.5, p.cube == "shell"
    value = np.where(wall, np.where(value > SEAM, 4 - 0.8 * p.fy, 1), value - rim)
    return np.clip(np.where(p.ny < -0.5, 1.6, value) + (value > SEAM) * (p.noise(2.0, 7) - 0.5) * 2, 0.8, 4.4)


def skin(p):
    """Dark scales, lighter from above, with pale edges between some of them."""
    value = 2.0 + 0.5 * (p.nz < -0.5) - 0.5 * (p.joint < 1)
    top = p.ny > 0.5
    value = np.where(top & (p.cube == "head"), _read(HEAD_TOP, _depth(p), p.x + 3, p=4.3), value)
    flipper = top & np.isin(p.cube, FLIPPERS)
    return np.where(flipper, _read(FLIPPER_TOP, p.fy, p.fx, p=4.0) - 0.2, value)


def is_pale_skin(p):
    """Undersides of the head and flippers, and the flippers' trailing edges, are cream."""
    under = p.ny < -0.5
    trailing = np.isin(p.cube, FLIPPERS) & (p.nz > 0.5)
    throat = (p.cube == "head") & (np.abs(p.nx) > 0.5) & (p.y < 2)
    return under | trailing | throat


def is_eye_ring(p):
    """The pale scales behind and under the eye."""
    behind = (p.y > 3) & (p.y < 4) & (_depth(p) > 2) & (_depth(p) < 3)
    under = (p.y > 2) & (p.y < 3) & (_depth(p) < 2)
    return (p.cube == "head") & (np.abs(p.nx) > 0.5) & (behind | under)


def is_eye(p):
    side = (np.abs(p.nx) > 0.5) & (_depth(p) < 2)
    front = (p.nz < -0.5) & (np.abs(p.x) > 2)
    return (p.cube == "head") & (side | front) & (p.y > 3) & (p.y < 4)


def beak(p):
    """The horn beak on the head's front, its hooked tip between the mouth's dark corners."""
    return np.where(p.y > 2, 4.4, np.where(np.abs(p.x) < 1, 4.4, 0.8))


def is_beak(p):
    return (p.cube == "head") & (p.nz < -0.5) & (np.abs(p.x) < 2) & (p.y < 3)


def paint(model, form=None, blink=False):
    """form "young": the hatchling's near-black shell with a pale rim; "male": the tail in skin."""
    sheet = Sheet(model.read())
    if form == "young":
        sheet.shade(SHELL, break_up(lambda p: np.clip(carapace(p) - 2.2, 0.2, 2.4), shift=0.5, speckle=0), cubes=CARAPACE)
        sheet.shade(PALE, break_up(lambda p: 1.4, shift=0.6, speckle=0.02), cubes="shell",
                    where=lambda p: (np.abs(p.ny) < 0.5) & (p.fy == p.fh - 1))
    else:
        sheet.shade(SHELL, break_up(carapace, shift=0.4, scale=4, speckle=0), cubes=CARAPACE)
    sheet.shade(PALE, break_up(lambda p: 2.0 - 0.5 * (p.ny < -0.5) - 0.6 * (p.joint < 1) + (p.noise(2.0, 8) - 0.5) * 3, shift=1.0, speckle=0.03),
                cubes=["belly"])
    parts = ["neck", "head"] + FLIPPERS + (["tail"] if form == "male" else [])
    sheet.shade(SKIN, break_up(skin, shift=0.8, speckle=0), cubes=parts)
    sheet.shade(PALE, break_up(lambda p: 1.4 - 0.4 * (p.joint < 1) + (p.noise(1.6, 9) - 0.5) * 4, shift=0.8, speckle=0), cubes=parts,
                where=is_pale_skin)
    sheet.shade(SKIN, 3, where=is_eye_ring)
    sheet.shade(SHELL, beak, where=is_beak)
    sheet.shade(SKIN, 1 if blink else 0, where=is_eye)
    if not blink:       # a brown iris behind the pupil, so the shut lid shows
        sheet.shade(SHELL, 4, where=lambda p: is_eye(p) & (_depth(p) > 1))

    sheet.match_flush()
    if sheet.warnings:
        print("\n".join(sheet.warnings))
    return sheet.image
