"""The bison's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, panda_brown (4 shades)
for hooves, nose and eyes, bear_muzzle (5 shades) for the pale horns. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the belly and the hooves; one shade darker where boxes
meet. The front half (head, mane, beard, forelegs) is a shade darker than the body,
as on the real animal. The hair planes are cut into tufts of random width and length (notes 5, 9).

The winter coat: each hair plane and its coat_winter_ end are painted as one longer plane, its
lowest two rows frost-pale. The old form: the same ramps, the coat in broad lighter and darker
patches and two scars. The young form: reddish, the coat's rule on bear_muzzle; in winter, when
the calf is half a year old, the adult's brown.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
HORN = ramp("bear_muzzle")   # the pale horns of the owner's concept (note 7), its lightest steps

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


def fur(p, k=1.0):
    """The fur everywhere: orientation, height, the darker front, joints. k: the model's scale
    against the bull's (the calf's 10/12), so the gradients lie on its body as on his."""
    y, z = p.y / k, p.z / k
    base = 3.0
    base += (p.ny > 0.5) * 0.5                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.5               # sides
    base -= (p.nz > 0.5) * 1.0                       # backs
    base += (y - 16) / 10                            # lighter up the back, darker to the belly
    base -= np.clip((2 - z) / 14, 0, 1) * 0.9        # darker towards the front: a gradient from the rump to the head (note 6)
    legs = np.isin(p.cube, LEGS)
    base -= legs * (12 - y) / 12 * 1.5               # legs darken downwards to the hooves
    base -= (p.joint < 1) & ~(legs & (y > 10))       # occlusion where boxes meet, not on the legs' top rows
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


def old_fur(p):
    """The old bull's coat, worn and patchy: broad lighter and darker patches over the body."""
    return np.clip(fur(p) + (p.noise(3.5, 41) - 0.5) * 2.6, 0.8, 5.4)


# The old bull's scars, hairless pale skin: a long one down the right shoulder, a short one on the left flank.
SCAR_SHOULDER = """
    s3 .. .. ..
    s3 s2 .. ..
    .. s3 s2 ..
    .. .. s3 ..
    .. .. s2 s3
    .. .. .. s2
"""
SCAR_FLANK = """
    .. .. s3
    .. s3 s2
    s3 s2 ..
    s2 .. ..
"""


def calf_fur(p):
    """The calf: the coat's rule on the 5-step reddish ramp (bear_muzzle), a little darker overall."""
    return fur(p, CALF) * 4 / 6 - 0.3


CALF = 10 / 12   # the calf's scale against the bull (build.py)
# The calf's face: the eye one texel wide at the skull's front corner, the nose pad on the 4 x 3 muzzle.
EYE_YOUNG = """
    f1
    d0
    d1
"""
SHUT_YOUNG = """
    f1
    f1
    f2
"""
NOSE_YOUNG = """
    d2 d2 d2 d2
    d0 d2 d2 d0
    .. d1 d1 ..
"""


def horn(p):
    """Horns: smooth and pale, a step darker at the tips, the top a little lighter."""
    return 3.2 - np.char.startswith(p.cube.astype(str), "horn_tip") * 1.0 + (p.ny > 0.5) * 0.6


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.0 + (p.ny > 0.5) - (p.nx > 0.5) * 0.5, np.nan)


def eye_side(top, front):
    """The eye's texels on each side face of the skull, in its front column (the skull's front face
    at z `front`) at the eye's rows (the fourth and fifth below the skull's top, y `top`)."""
    def rule(p):
        return np.where((np.abs(p.nx) > 0.5) & (p.z < front + 1) & np.isin(np.floor(p.y), (top - 4, top - 3)), 0.0, np.nan)
    return rule


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())       # a form may lack some cubes (the calf: horn tips, hair)
    winter, young = coat == "winter", form == "young"
    planes = [c for c in PLANES + ENDS if c in have]
    if young and not winter:
        coat_ramp = HORN
        sheet.shade(HORN, break_up(calf_fur, shift=0.6, scale=5, speckle=0.015))
    else:
        coat_ramp = FUR
        rule = old_fur if form == "old" else (lambda p: fur(p, CALF)) if young else fur
        sheet.shade(FUR, break_up(rule, shift=0.7, scale=5, speckle=0.015))   # calm: broad clumps, few single texels (note 6)
    if planes:
        sheet.shade(FUR, break_up(frost if winter else hair, shift=0.4, scale=5, speckle=0.0), cubes=planes)
    if form == "old":
        sheet.feature("chest", "east", SCAR_SHOULDER, {"s": HORN}, at=(4, 3))
        sheet.feature("rump", "west", SCAR_FLANK, {"s": HORN}, at=(6, 2))
    sheet.shade(HORN, break_up(horn, shift=0.6, speckle=0.02), cubes=[c for c in HORNS if c in have])
    sheet.shade(DARK, break_up(hoof, shift=0.6, speckle=0.02), cubes=list(LEGS))
    nose = NOSE_YOUNG if young else NOSE_NARROW if form == "female" else NOSE
    sheet.feature("muzzle", "north", nose, {"d": DARK})
    eye = (SHUT_YOUNG if blink else EYE_YOUNG) if young else (SHUT if blink else EYE)
    sheet.feature("skull", "north", eye, {"d": DARK, "f": coat_ramp}, at=(0, 1), mirror=True)
    if not blink:
        skull = sheet.texels.cube == "skull"
        top, front = int(np.ceil(sheet.texels.y[skull].max())), int(np.floor(sheet.texels.z[skull].min()))
        sheet.shade(DARK, eye_side(top, front), cubes="skull")
    if planes:
        sheet.clear(cubes=planes, where=lambda p: cut(p, winter))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
