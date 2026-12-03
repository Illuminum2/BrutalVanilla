import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SCALE = ramp("pike_scale")   # 0 .. 6
BELLY = ramp("pike_belly")   # 0 .. 3
FIN = ramp("pike_fin")       # 0 .. 4

BODY_CUBES = ["trunk", "peduncle", "skull", "bill", "jaw"]
FIN_CUBES = ["fin_right", "fin_left", "pelvic_fin_right", "pelvic_fin_left", "fin_top", "fin_bottom", "tail_fin"]

# Skull side (3 long x 4 high, from the model's face grid): a black eye in the middle
# column (z -8.5, note 4) of the second row (y 4.5), a dark brow texel above it (y 5.5).
def is_eye(p):
    return (abs(p.nx) > 0.5) & (abs(p.z + 8.5) < 0.1) & (abs(p.y - 4.5) < 0.1)


def is_brow(p):
    return (abs(p.nx) > 0.5) & (abs(p.z + 8.5) < 0.1) & (abs(p.y - 5.5) < 0.1)


def coat(p):
    """Countershaded: dark back, green flanks, lighter low on the sides; lit from above."""
    value = 4.6 - (p.y - 1) * 0.6
    return value + 0.6 * (p.ny > 0.5) - 0.8 * (p.nz > 0.5) - (p.joint < 1)


def is_belly(p):
    return (p.ny < -0.5) | ((abs(p.nx) > 0.5) & (p.y < 2.2))


def is_spot(p):
    """Pale bean-shaped spots in loose rows on the flanks and back of the trunk and tail."""
    flank = (p.ny > -0.5) & (p.y > 2) & ~is_belly(p)
    return flank & (p.noise(1.3, seed=4) > 0.68)


def fins(p):
    """Red-brown fins; the paired fins and the back and belly fins a little more orange."""
    return 2.4 + 0.6 * (p.cube != "tail_fin")


def is_blotch(p):
    return p.noise(1.1, seed=11) > 0.7


def median_fin(p):
    """Back and belly fins (note 7): darker at the base on the tail, lighter to the free edge."""
    edge = np.where(p.y > 3, (p.y - 5) / 3, (2 - p.y) / 2)   # 0 at the base, 1 at the edge
    return 2.2 + 1.8 * edge


def is_fin_spot(p):
    """Dark spots in loose rows on the back and belly fins, as on a real pike's."""
    return p.noise(0.9, seed=7) > 0.64


def paint(model):
    sheet = Sheet(model.read())
    sheet.shade(SCALE, break_up(coat, shift=1.2), cubes=BODY_CUBES)
    sheet.shade(BELLY, break_up(lambda p: 2.2 - (p.joint < 1), shift=0.8, speckle=0.03), cubes=BODY_CUBES, where=is_belly)
    sheet.shade(BELLY, break_up(1.2, shift=0.8, speckle=0.0), cubes=["trunk", "peduncle"], where=is_spot)
    # inside of the mouth, seen only when the jaw opens
    sheet.shade(FIN, 1, cubes="jaw", faces="up")
    sheet.shade(FIN, 1, cubes="bill", faces="down")
    sheet.shade(FIN, break_up(fins, shift=1.0), cubes=FIN_CUBES)
    sheet.shade(FIN, break_up(median_fin, shift=0.8, speckle=0.0), cubes=["fin_top", "fin_bottom"])
    sheet.shade(FIN, break_up(0.8, shift=0.6, speckle=0.0), cubes=["fin_top", "fin_bottom", "tail_fin"], where=is_blotch)
    sheet.shade(FIN, 1, cubes=["fin_top", "fin_bottom"], where=is_fin_spot)
    sheet.shade(SCALE, 0, cubes="skull", where=is_eye)   # black eye, note 6
    sheet.shade(SCALE, 1, cubes="skull", where=is_brow)
    # note 5: a speckle on the forehead read as a hole
    sheet.shade(SCALE, 2, cubes="skull", faces="north", where=lambda p: (abs(p.x + 1.5) < 0.1) & (abs(p.y - 4.5) < 0.1))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
