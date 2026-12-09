"""The bison's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, panda_brown (4 shades)
for hooves, nose and eyes, bear_muzzle (5 shades) for the pale horns. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the belly and the hooves; one shade darker where boxes
meet. The front half (head, mane, beard, forelegs) is a shade darker than the body,
as on the real animal. The hair planes are cut into tufts of random width and length (notes 5, 9).

The winter coat: each hair plane and its coat_winter_ end are painted as one longer plane, its
lowest two rows frost-pale. The old form: squirrel_grey (7 shades, warm grey-brown) for the hair
of the face and the beard.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
HORN = ramp("bear_muzzle")   # the pale horns of the owner's concept (note 7), its lightest steps
GREY = ramp("squirrel_grey")   # only the old form: the greyed hair of the face and the beard

PLANES = ("shag", "shag_right", "shag_left", "mane", "beard", "tail_tuft")
WINTER = "coat_winter_"      # the winter coat's longer end of a plane: the cube WINTER + the plane's name
ENDS = tuple(WINTER + plane for plane in PLANES if plane != "tail_tuft")
HORNS = ("horn_right", "horn_left", "horn_tip_right", "horn_tip_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HOOF_TOP = 2   # the lowest 2 rows of each leg are hoof

# Skull front, from the model stage's face grid: eyes at row 2 (y 20), columns 0 and 9.
# Note 8: the eye is 2 x 2 texels (note 11), dark with a lighter inner corner, under a dark brow row,
# and continues on the skull's side face (EYE_SIDE), so it reads from the side too.
EYE = """
    f1 f1
    d0 d2
    d0 d1
"""
SHUT = """
    f1 f1
    f1 f1
    f2 f2
"""
# Muzzle front, 8 x 6: the dark nose pad with the nostrils at row 2 (y 16), the mouth on the lowest row.
NOSE = """
    .. .. .. .. .. .. .. ..
    .. d2 d2 d2 d2 d2 d2 ..
    .. d0 d1 d2 d2 d1 d0 ..
    .. d1 d2 d2 d2 d2 d1 ..
    .. .. .. .. .. .. .. ..
    .. .. d1 d1 d1 d1 .. ..
"""


# The cow's muzzle front, 6 x 5: the same nose pad, two columns narrower, without the row above it.
NOSE_NARROW = """
    d2 d2 d2 d2 d2 d2
    d0 d1 d2 d2 d1 d0
    d1 d2 d2 d2 d2 d1
    .. .. .. .. .. ..
    .. d1 d1 d1 d1 ..
"""


def fur(p):
    """The fur everywhere: orientation, height, the darker front, joints."""
    base = 3.0
    base += (p.ny > 0.5) * 0.5                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.5               # sides
    base -= (p.nz > 0.5) * 1.0                       # backs
    base += (p.y - 16) / 10                          # lighter up the back, darker to the belly
    base -= np.clip((2 - p.z) / 14, 0, 1) * 0.9      # darker towards the front: a gradient from the rump to the head (note 6)
    legs = np.isin(p.cube, LEGS)
    base -= legs * (12 - p.y) / 12 * 1.5             # legs darken downwards to the hooves
    base -= (p.joint < 1) & ~(legs & (p.y > 10))     # occlusion where boxes meet, not on the legs' top rows
    base += np.isin(p.cube, ["hump", "shag", WINTER + "shag"]) * 0.6  # the hump catches the light
    return np.clip(base, 0.8, 5.4)                   # inside the ramp, so break_up still varies the darkest and lightest areas


# Tufts (notes 5 and 9): each plane is cut along its width into tufts of random width (1 to
# 3 texels), length and shade, drawn once from a fixed seed per plane, so no pattern repeats;
# a 3 wide tuft's edge columns end a row higher than its middle. The top 2 rows are the roots.
PLANE_SEED = {"shag": 5, "shag_right": 29, "shag_left": 31, "mane": 11, "beard": 17, "tail_tuft": 23}


def strands(cube, width):
    """Per column of the plane: how many rows short of the lowest row it ends, and its shade."""
    rng = np.random.default_rng(PLANE_SEED[cube])
    drop, shade = [], []
    while len(drop) < width:
        w = int(rng.integers(1, 4))
        short = int(rng.integers(0, 3))
        tone = float(rng.choice((-1.0, -0.5, 0.0, 0.5, 1.0)))
        for j in range(w):
            drop.append(short + (w == 3 and j != 1))
            shade.append(tone + float(rng.choice((-0.5, 0.0, 0.0, 0.5))))   # single hairs within a tuft
    return np.asarray(drop[:width]), np.asarray(shade[:width])


def strand_of(p):
    """Per texel of the planes: its column's drop and shade; drop -1 for other texels. A plane's
    winter end has its plane's columns."""
    drop = np.full(p.x.shape, -1.0)
    shade = np.zeros(p.x.shape)
    for plane in PLANE_SEED:
        for cube in (plane, WINTER + plane):
            sel = p.cube == cube
            if not sel.any():
                continue
            along = p.z[sel] if plane.startswith("shag_") else p.x[sel]   # the side planes run along z
            column = np.floor(along - np.floor(along.min())).astype(int)
            d, t = strands(plane, column.max() + 1)
            drop[sel], shade[sel] = d[column], t[column]
    return drop, shade


def rows(p, winter):
    """Per texel of a plane: its row from the root and the plane's length in rows. In the winter coat a
    plane and its winter end are one plane: the end's rows go on below the plane's."""
    row, length = p.fy.astype(float), p.fh.astype(float)
    if winter:
        for plane in PLANES:
            base, end = p.cube == plane, p.cube == WINTER + plane
            if base.any() and end.any():
                plane_rows, end_rows = p.fh[base].max(), p.fh[end].max()
                row = np.where(end, row + plane_rows, row)
                length = np.where(base, length + end_rows, np.where(end, length + plane_rows, length))
    return row, length


def hair(p, winter=False):
    """The hanging planes as tufts: darker roots, a shade per tuft and strand, lighter tips; in the
    winter coat the lowest 2 rows of every tuft frost-pale."""
    _, shade = strand_of(p)
    row, length = rows(p, winter)
    down = row / np.maximum(length - 1, 1)           # 0 at the root, 1 at the lowest row
    dark = ["beard", "tail_tuft", "mane", WINTER + "beard", WINTER + "mane"]
    base = fur(p) - np.isin(p.cube, dark) * 1.0
    value = np.clip(base - 0.8 + down * 1.6 + shade, 0.6, 5.6)   # inside the ramp, so it still varies
    if winter:
        value = np.clip(value + (length - 1 - row <= 1) * 1.6, 0.6, 6.0)
    return value


def frost(p):
    return hair(p, winter=True)


def cut(p, winter=False):
    """The texels below each strand's end: transparent."""
    drop, _ = strand_of(p)
    row, length = rows(p, winter)
    up = length - 1 - row                            # 0 on the plane's lowest row
    return (drop >= 0) & (up < drop) & (row >= 2)


def old_face(p):
    """The old bull's grey face: the front of the skull and the muzzle, with a ragged border, on the
    grey ramp a step lighter than the coat there."""
    front = p.z + p.noise(1.5, 43) * 2 < -19.5
    return np.where(front, np.clip(fur(p) + 1.2, 1.0, 5.6), np.nan)


def old_beard(p, winter=False):
    return np.clip(hair(p, winter) + 1.0, 0.6, 6.0)


def horn(p):
    """Horns: smooth and pale, a step darker at the tips, the top a little lighter."""
    return 3.2 - np.char.startswith(p.cube.astype(str), "horn_tip") * 1.0 + (p.ny > 0.5) * 0.6


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.0 + (p.ny > 0.5) - (p.nx > 0.5) * 0.5, np.nan)


def eye_side(top):
    """The eye's texels on each side face of the skull, in its front column at the eye's rows (the
    fourth and fifth below the skull's top, y `top`)."""
    def rule(p):
        return np.where((np.abs(p.nx) > 0.5) & (p.z < -22) & np.isin(np.floor(p.y), (top - 4, top - 3)), 0.0, np.nan)
    return rule


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())
    winter = coat == "winter"
    planes = [c for c in PLANES + ENDS if c in have]
    sheet.shade(FUR, break_up(fur, shift=0.7, scale=5, speckle=0.015))   # calm: broad clumps, few single texels (note 6)
    sheet.shade(FUR, break_up(frost if winter else hair, shift=0.4, scale=5, speckle=0.0), cubes=planes)
    if form == "old":
        sheet.shade(GREY, break_up(old_face, shift=0.5, scale=5, speckle=0.015), cubes=["skull", "muzzle"])
        sheet.shade(GREY, break_up(lambda p: old_beard(p, winter), shift=0.4, scale=5, speckle=0.0),
                    cubes=[c for c in ("beard", WINTER + "beard") if c in have])
    sheet.shade(HORN, break_up(horn, shift=0.6, speckle=0.02), cubes=list(HORNS))
    sheet.shade(DARK, break_up(hoof, shift=0.6, speckle=0.02), cubes=list(LEGS))
    sheet.feature("muzzle", "north", NOSE_NARROW if form == "female" else NOSE, {"d": DARK})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "f": FUR}, at=(0, 1), mirror=True)
    if not blink:
        top = int(np.ceil(sheet.texels.y[sheet.texels.cube == "skull"].max()))
        sheet.shade(DARK, eye_side(top), cubes="skull")
    sheet.clear(cubes=planes, where=lambda p: cut(p, winter))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
