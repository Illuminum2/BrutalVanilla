import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

GREY = ramp("shark_grey")          # 0 .. 6
WHITE = ramp("badger_white")       # 0 .. 4
MOUTH = ramp("crocodile_tongue")   # 0 .. 3

BODY_CUBES = ["trunk", "skull", "snout", "jaw", "tail", "peduncle"]
FIN_CUBES = ["fin_right", "fin_left", "pelvic_fin_right", "pelvic_fin_left", "fin_top", "lobe_upper", "lobe_lower"]

# From the model's face grid: the eye on each side of the skull at y 12 (texel centre 12.5), z -25
# (texel centre -24.5). Five gill slits on the trunk's front flanks, every other texel from z -15.5.
EYE = (12.5, -24.5)
GILLS = {-15.5: 5, -13.5: 5, -11.5: 5, -9.5: 4, -7.5: 4}   # slit z: height in texels, from y 13 down


def line(p):
    """The height of the grey-over-white border: low on the body, higher on the head and tail,
    jagged by a texel or two as on the real shark."""
    base = np.where(p.z < -16, 10, np.where(p.z > 8, 10, 9))
    return base + np.floor((p.noise(2.5, seed=3) - 0.5) * 3)


def is_grey(p):
    return (p.ny > 0.5) | ((p.ny > -0.5) & (p.y > line(p)))


def back(p):
    """Slate grey, lit from above: tops a step lighter, backs and joints a step darker."""
    return 3.4 + 0.9 * (p.ny > 0.5) - 0.9 * (p.nz > 0.5) + 0.4 * (p.nz < -0.5) - (p.joint < 1)


def belly(p):
    """White below, the undersides in shadow."""
    return 3.6 - 1.4 * (p.ny < -0.5) - (p.joint < 1)


def fin(p):
    """Fins grey above and on their faces, white beneath."""
    return 3.0 + 0.8 * (p.ny > 0.5) - 0.6 * (p.nz > 0.5) - (p.joint < 1)


def is_fin_under(p):
    return (p.ny < -0.5) & np.isin(p.cube, ["fin_right", "fin_left", "pelvic_fin_right", "pelvic_fin_left"])


def is_pectoral_tip(p):
    """The black tips under the pectorals."""
    return (p.ny < -0.5) & (np.abs(p.x) > 14)


def is_eye(p):
    return (np.abs(p.nx) > 0.5) & (np.abs(p.y - EYE[0]) < 0.1) & (np.abs(p.z - EYE[1]) < 0.1)


def is_gill(p):
    slit = np.zeros(p.y.shape, bool)
    for z, height in GILLS.items():
        slit |= (np.abs(p.z - z) < 0.1) & (p.y < 13) & (p.y > 13 - height)
    return (np.abs(p.nx) > 0.5) & slit


def paint(model):
    sheet = Sheet(model.read())
    sheet.shade(WHITE, break_up(belly, shift=0.6, speckle=0.02), cubes=BODY_CUBES)
    sheet.shade(GREY, break_up(back, shift=0.8, speckle=0.03), cubes=BODY_CUBES, where=is_grey)
    sheet.shade(GREY, break_up(fin, shift=0.9, speckle=0.04), cubes=FIN_CUBES)
    sheet.shade(WHITE, break_up(3, shift=0.8, speckle=0.0), cubes=FIN_CUBES, where=is_fin_under)
    sheet.shade(GREY, 1, cubes=["fin_right", "fin_left"], where=is_pectoral_tip)
    # check warns of 8 colours on the trunk's flanks: 4 greys and 3 whites across the colour line,
    # plus the gill slits' dark grey, a feature
    sheet.shade(GREY, 1, cubes="trunk", where=is_gill)
    sheet.shade(GREY, 0, cubes="skull", where=is_eye)
    # the mouth: no line or teeth at rest, the jaw white all over (notes 1, 2); inside pink, seen when
    # the jaw opens
    sheet.shade(MOUTH, 2, cubes="jaw", faces="up", where=lambda p: p.hidden)
    sheet.shade(MOUTH, 1, cubes="skull", faces="down", where=lambda p: p.hidden)
    sheet.shade(WHITE, break_up(2.6, shift=0.6, speckle=0.0), cubes="skull", faces="down", where=lambda p: ~p.hidden)   # note 3
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
