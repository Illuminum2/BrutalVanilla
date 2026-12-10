"""The saiga's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: lynx_fur (7 shades, 0 dark .. 6 light) for the sandy summer coat, lynx_cream (5 shades) for
the white belly, the inside of the legs and the throat, boar_tusk (4 shades) for the wax-coloured
ringed horns, lynx_dark (4 shades) for the hooves, eyes and nostrils.
Light from the top left; tops lighter, bottoms and backs darker; the legs darker towards the hooves;
one shade darker where boxes meet. The belly's cream rises a little up the flanks with a ragged
border; a darker smudge under the eye marks the cheek.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
HORN = ramp("boar_tusk")
DARK = ramp("lynx_dark")
MANE = ("coat_winter_mane", "coat_winter_mane_right", "coat_winter_mane_left")

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HORNS = tuple(f"horn_{piece}_{side}" for piece in ("base", "tip") for side in ("right", "left"))
BODY = ("chest", "rump")
BELLY_LINE = 7.6   # y below which the body's flanks turn cream (the body's bottom is at y 6 and 7)

# Skull front (4 x 5, row 0 at y 14): the eye in the outer column of row 1; the rows below are behind the nose.
EYE = """
    ..
    d0
"""
SHUT = """
    ..
    f2
"""
# Skull side, from its front edge back (4 deep, row 0 at y 14): no eye here, the eyes are on the
# front only (note 9); the cheek's darker smudge stays.
EYE_SIDE = """
    .. f3 .. ..
    f4 f4 f3 ..
    .. f2 f2 ..
"""
SHUT_SIDE = """
    .. f3 .. ..
    f4 f2 f2 ..
    .. f2 f2 ..
"""


def coat(p):
    base = 4.9
    base += (p.ny > 0.5) * 0.6                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += np.clip((p.y - 10) / 6, -0.7, 0.5)       # lighter up the back, darker to the belly
    legs = np.isin(p.cube, LEGS)
    base -= legs * np.clip((7 - p.y) / 7, 0, 1) * 1.3   # legs darken down to the hooves
    base -= ((p.joint < 1) & ~(legs & (p.y > 5))) * 0.8
    base -= (p.cube == "nose") * 0.3 - (p.cube == "nose") * (p.ny > 0.5) * 0.4   # the nose a little darker, its top lit
    base -= np.char.startswith(p.cube.astype(str), "ear") * 0.4
    return np.clip(base, 2.2, 5.4)                   # inside the ramp, so break_up still varies


def winter_coat(p):
    """The winter coat on lynx_cream (5 shades): the summer rule's light and shade moved onto the
    near-white ramp, so tops, joints and legs still read; the mane's tips lighter than its roots."""
    mane = np.isin(p.cube, MANE)
    return np.clip((coat(p) - 2.2) * 0.75 + 1.0 + mane * (p.fy * 0.4 - 0.2), 0.9, 3.6)


def winter_belly(p):
    return np.where(np.isfinite(belly(p)), 3.4 - (p.ny < -0.5) * 0.6, np.nan)


def belly(p):
    """The white underside: the body's bottom and its lowest flank rows, the inside of the upper legs,
    the throat under the neck."""
    edge = BELLY_LINE + (p.noise(1.5, 11) - 0.5) * 1.6
    body = np.isin(p.cube, BODY) & ((p.ny < -0.5) | (p.y < edge))
    inner = np.isin(p.cube, LEGS) & (np.abs(p.x) < 2) & (np.abs(p.nx) > 0.5) & (p.y > 3)
    throat = (p.cube == "neck") & (p.ny < -0.5)
    shade = 2.8 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.6 - (p.nz > 0.5) * 0.4
    return np.where(body | inner | throat, np.clip(shade, 2.0, 2.6), np.nan)


def horn(p):
    """Rings across the horn on every second row; the tip lighter, bottoms darker."""
    tip = np.char.startswith(p.cube.astype(str), "horn_tip")
    # Whole steps: a fraction would be dithered and break the rings into spots.
    return np.clip(1.0 + (p.fy % 2 == 0) * 1.0 + tip * 1.0 - (p.ny < -0.5) * 1.0, 0, 3)


def nostrils(p):
    """The two nostrils close together in the middle under the nose, opening downwards as the real
    saiga's (notes 3, 4, 6 and 8): the front row of the jaw's underside (x -1 and 0, z -14..-13);
    the jaw's front stays coat."""
    return np.where((p.ny < -0.5) & (p.z < np.min(p.z) + 1), 1.0, np.nan)


def hoof(p):
    return np.where(p.y < 1, 1.0 + (p.nz < -0.5) * 0.8, np.nan)


def side_columns(sheet, face):
    """Is the skull's front edge in column 0 of this side face? (Seen from outside the front edge is
    on the left of one side and the right of the other, so find it by position.)"""
    idx = [i for i in range(len(sheet.texels.x)) if sheet.texels.cube[i] == "skull" and sheet.texels.face[i] == face]
    front = min(idx, key=lambda i: sheet.texels.z[i])
    return sheet.texels.fx[front] == 0


def flipped(grid):
    return "\n".join(" ".join(reversed(line.split())) for line in grid.strip().splitlines())


def paint(model, blink=False, form=None, coat=None):
    """Paint the main texture, or a coat ("winter"); with blink=True the same with the eyes shut.
    The forms share the coat's colours."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())       # a form has no horns
    if coat == "winter":
        sheet.shade(CREAM, break_up(winter_coat, shift=0.7, scale=4, speckle=0.03))
        sheet.shade(CREAM, break_up(winter_belly, shift=0.4, speckle=0.02))
    else:
        sheet.shade(FUR, break_up(globals()["coat"], shift=0.9, scale=4, speckle=0.03))
        sheet.shade(CREAM, break_up(belly, shift=0.6, speckle=0.02))
    sheet.shade(HORN, break_up(horn, shift=0.2, speckle=0.02), cubes=[c for c in HORNS if c in have])
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=list(LEGS))
    # The face templates' coat shades come from the coat's own ramp, so the winter cheek is pale too (note 10).
    ramps = {"d": DARK, "f": CREAM if coat == "winter" else FUR}
    sheet.shade(DARK, nostrils, cubes="jaw")
    sheet.feature("skull", "north", SHUT if blink else EYE, ramps, at=(0, 0), mirror=True)
    grid = SHUT_SIDE if blink else EYE_SIDE
    if not side_columns(sheet, "east"):
        grid = flipped(grid)
    sheet.feature("skull", "east", grid, ramps, at=(0, 0), mirror=True)
    # The mane ends in tufts: gaps in its lowest row.
    planes = [c for c in MANE if c in have]
    if planes:
        sheet.clear(cubes=planes, where=lambda p: (p.fh - 1 - p.fy == 0) & (p.noise(0.7, 7) < 0.5))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
