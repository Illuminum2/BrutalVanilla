"""The addax's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: lynx_cream (5 shades, 0 dark .. 4 light) for the sandy-white summer coat; bear_fur
(7 shades) for the brown forehead tuft, the X on the nose and the inner ears; panda_brown
(4 shades) for horns, hooves, nose, eyes and the tail's tuft; squirrel_grey (7 shades) for the
winter coat's grey-brown. The calf (form "young") is sand all over, without the face's markings.
Light from the top left; tops lighter, bottoms and backs darker; a little darker towards the belly
and down the legs; a shade darker where boxes meet. The horns carry a ridge on every second texel.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("lynx_cream")
SAND = ramp("squirrel_cream")   # the warmer sandy front: head, neck and shoulders (note 5)
BROWN = ramp("bear_fur")
DARK = ramp("panda_brown")
GREY = ramp("squirrel_grey")    # the winter coat: grey-brown, darker brown on head, neck and shoulders

HORNS = [f"{piece}_{side}" for piece in ("horn", "horn_mid", "horn_tip") for side in ("right", "left")]
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HOOF_TOP = 2      # the lowest 2 rows of each leg are hoof
TUFT_ROWS = 2     # the tail's lowest rows are its black tuft

# Skull front (6 x 6, row 0 at the top, under the horns): the muzzle covers rows 2..5 of the middle
# four columns, so only the forehead and the cheeks show. The brown tuft on the forehead, the white
# band at the cheeks (the face grid in build.py).
FACE = """
    b3 b4 b4 b4 b4 b3
    c4 b3 b4 b4 b3 c4
    c4 .. .. .. .. c4
    c4 .. .. .. .. c4
"""
# Muzzle front (4 x 4): the end of the X, the dark nose pad and nostrils below it.
NOSE = """
    c4 b3 b3 c4
    b3 c4 c4 b3
    d2 d1 d1 d2
    d1 d0 d0 d1
"""


def bridge(p):
    """The muzzle's top, from the skull forward: the white band, then the brown X over the nose."""
    front = (p.z - p.z.min()) / max(p.z.max() - p.z.min(), 1e-6)   # 0 at the nose end, 1 at the skull
    row = np.minimum((front * 4).astype(int), 3)
    outer = np.abs(p.x) > 1
    brown = ((row == 0) & ~outer) | ((row == 1) & outer) | ((row == 2) & ~outer)
    return np.where(p.ny > 0.3, np.where(brown, 2.6, np.nan), np.nan)


def crown(p):
    """The tuft carries on over the skull's top between the horns: its front half, the middle four columns."""
    front = (p.z - p.z.min()) / max(p.z.max() - p.z.min(), 1e-6)
    return np.where((p.ny > 0.3) & (front < 0.5) & (np.abs(p.x) < 2), 3.4 - front * 1.6 + (p.ny > 0.8) * 0.3, np.nan)


def bridge_white(p):
    return np.where(p.ny > 0.3, 4.0, np.nan)


# The calf's muzzle front (4 x 3): no X yet, the nose pad and nostrils.
NOSE_YOUNG = """
    s2 s3 s3 s2
    d2 d1 d1 d2
    .. d0 d0 ..
"""
# Skull side, from its front edge back: the brow, the eye, the pale ring under it.
EYE_RIGHT = """
    b3 b3 ..
    d0 d2 ..
    c4 c4 ..
"""
SHUT_RIGHT = """
    b3 b3 ..
    b2 b2 ..
    c4 c4 ..
"""


def coat(p):
    base = 3.1
    base += (p.ny > 0.5) * 0.3                       # tops
    base -= (p.ny < -0.5) * 1.3                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides
    base -= (p.nz > 0.5) * 0.5                       # backs
    base += np.clip((p.y - 13) / 10, -0.6, 0.4)      # a little lighter up the back, darker to the belly
    legs = np.isin(p.cube, LEGS)
    base -= legs * np.clip((8 - p.y) / 8, 0, 1) * 0.6   # legs a little darker towards the hooves
    base -= ((p.joint < 1) & ~(legs & (p.y > 7))) * 0.7
    base -= np.char.startswith(p.cube.astype(str), "ear") * 0.4
    return np.clip(base, 0.8, 3.5)                   # inside the ramp, so break_up still varies


def ear_inside(p):
    """The ear's front face is its inside: brown in the middle, pale at the rim."""
    return np.where((p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1), 3.0, np.nan)


def neck_shade(p):
    """Under the head, the top of the neck a step darker (the head shades it)."""
    return np.where(p.y > 19, -0.5, 0.0)


def horn(p):
    """Ridges across the horn, every second row; the tips smooth and a step darker."""
    tip = np.char.startswith(p.cube.astype(str), "horn_tip")
    ridge = (p.fy % 2 == 0) & ~tip
    return np.clip(1.0 + ridge * 1.0 + (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - tip * 0.6, 0, 3)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.6 + (p.nz < -0.5) * 0.6 + p.y * 0.3, np.nan)


def tail_tuft(p):
    return np.where(p.fy >= p.fh - TUFT_ROWS, 0.6 + (p.nz > 0.5) * 0.4, np.nan)


def side_template(sheet, cube, grid, at_row):
    """A template on the right side face, placed from its front edge, and its mirror on the left."""
    east = [i for i in range(len(sheet.texels.x)) if sheet.texels.cube[i] == cube and sheet.texels.face[i] == "east"]
    front = min(east, key=lambda i: sheet.texels.z[i])
    width = int(sheet.texels.fw[front])
    first = sheet.texels.fx[front] == 0
    cols = len(grid.strip().splitlines()[0].split())
    if not first:
        grid = "\n".join(" ".join(reversed(line.split())) for line in grid.strip().splitlines())
    return grid, (0 if first else width - cols, at_row)


FRONT_CUBES = ("neck", "neck_upper", "skull", "muzzle", "ear_right", "ear_left")
SANDY_TO = -3.5   # z: the chest is sandy in front of this at mid height, further back over the shoulders, with a ragged border


def sandy(p):
    """Head, neck and the front of the chest a warmer sand, still light; the same shading as the coat,
    moved onto the sand ramp (4 shades), its border with the white body broken by clumped noise."""
    front = np.isin(p.cube, FRONT_CUBES) | ((p.cube == "chest") & (p.z + 4 * p.noise(2, 21) < SANDY_TO + 2 + (p.y - 13) * 0.4))
    return np.where(front, np.clip(coat(p) * 0.85 - 0.4, 0.4, 2.7), np.nan)


WHITE_FROM = 2.5   # z: in winter the hindquarters behind this stay white, with a ragged border


def winter(p, young=False):
    """Grey-brown over the body, darker brown on head, neck and shoulders; legs and the hindquarters
    stay white (nan: left as painted). The calf's is a lighter grey-sand all over but the legs."""
    legs = np.isin(p.cube, LEGS)
    base = coat(p) * 1.1 + 0.4
    if young:
        return np.where(legs, np.nan, np.clip(base + 1.2, 2.2, 5.6))
    front = np.isin(p.cube, FRONT_CUBES) | ((p.cube == "chest") & (p.z + 4 * p.noise(2, 21) < SANDY_TO + 2 + (p.y - 13) * 0.4))
    rump = p.z + 3 * p.noise(2.5, 33) > WHITE_FROM + 1.5
    return np.where(legs | rump | (p.cube == "tail"), np.nan, np.clip(base - front * 1.3, 0.6, 4.6))


def paint(model, blink=False, form=None, coat=None):
    """Paint the main texture or a form's, in the summer coat or the winter one; with blink=True the
    same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())       # the calf has no horns
    young = form == "young"
    neck = lambda p: neck_shade(p) * np.char.startswith(p.cube.astype(str), "neck")
    if young:
        sheet.shade(SAND, break_up(lambda p: np.clip(globals()["coat"](p) * 0.85 - 0.4, 0.3, 2.6) + neck(p),
                                   shift=0.9, scale=3, speckle=0.04))
    else:
        sheet.shade(COAT, break_up(lambda p: globals()["coat"](p) + neck(p), shift=1.0, scale=4, speckle=0.04))
        sheet.shade(SAND, break_up(lambda p: sandy(p) + neck(p), shift=0.9, scale=3, speckle=0.04))
    if coat == "winter":
        sheet.shade(GREY, break_up(lambda p: winter(p, young) + neck(p), shift=1.0, scale=3, speckle=0.04))
    sheet.shade(BROWN, break_up(ear_inside, shift=0.5, speckle=0.0), cubes=["ear_right", "ear_left"])
    horns = [c for c in HORNS if c in have]
    if horns:
        sheet.shade(DARK, break_up(horn, shift=0.2, speckle=0.02), cubes=horns)
    sheet.shade(DARK, break_up(hoof, shift=0.5, speckle=0.02), cubes=list(LEGS))
    sheet.shade(DARK, break_up(tail_tuft, shift=0.4, speckle=0.0), cubes="tail")
    ramps = {"b": BROWN, "c": COAT, "d": DARK, "s": SAND}
    if young:
        sheet.feature("muzzle", "north", NOSE_YOUNG, ramps)
    else:
        sheet.shade(COAT, bridge_white, cubes="muzzle", faces="up")
        sheet.shade(BROWN, break_up(bridge, shift=0.3, speckle=0.0), cubes="muzzle", faces="up")
        sheet.shade(BROWN, break_up(crown, shift=0.5, speckle=0.0), cubes="skull", faces="up")
        sheet.feature("skull", "north", FACE, ramps)
        sheet.feature("muzzle", "north", NOSE, ramps)
    grid, at = side_template(sheet, "skull", SHUT_RIGHT if blink else EYE_RIGHT, 1)
    sheet.feature("skull", "east", grid, ramps, at=at, mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
