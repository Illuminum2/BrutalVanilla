"""The bison's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, panda_brown (4 shades)
for hooves, nose and eyes, bear_muzzle (5 shades) for the pale horns. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the belly and the hooves; one shade darker where boxes
meet. The front half (head, mane, beard, forelegs) is a shade darker than the body,
as on the real animal. The hair planes are cut into tufts of random width and length (notes 5, 9).
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
HORN = ramp("bear_muzzle")   # the pale horns of the owner's concept (note 7), its lightest steps

PLANES = ("shag", "shag_right", "shag_left", "mane", "beard", "tail_tuft")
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


# The calf's muzzle front, 6 x 6 (note 21): the same nose pad, two columns narrower.
NOSE_CALF = """
    .. .. .. .. .. ..
    d2 d2 d2 d2 d2 d2
    d0 d1 d2 d2 d1 d0
    d1 d2 d2 d2 d2 d1
    .. .. .. .. .. ..
    .. d1 d1 d1 d1 ..
"""


def coat(p):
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
    base += np.isin(p.cube, ["hump", "shag"]) * 0.6  # the hump catches the light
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
    """Per texel of the planes: its column's drop and shade; drop -1 for other texels."""
    drop = np.full(p.x.shape, -1.0)
    shade = np.zeros(p.x.shape)
    for cube in PLANE_SEED:
        sel = p.cube == cube
        if not sel.any():
            continue
        along = p.z[sel] if cube.startswith("shag_") else p.x[sel]   # the side planes run along z
        column = np.floor(along - np.floor(along.min())).astype(int)
        d, t = strands(cube, column.max() + 1)
        drop[sel], shade[sel] = d[column], t[column]
    return drop, shade


def hair(p):
    """The hanging planes as tufts: darker roots, a shade per tuft and strand, lighter tips."""
    _, shade = strand_of(p)
    down = p.fy / np.maximum(p.fh - 1, 1)            # 0 at the root, 1 at the lowest row
    base = coat(p) - np.isin(p.cube, ["beard", "tail_tuft", "mane"]) * 1.0
    return np.clip(base - 0.8 + down * 1.6 + shade, 0.6, 5.6)   # inside the ramp, so it still varies


def frost(p):
    """Winter: the lowest 2 rows of every hair tuft frost-pale, the top of the coat a little paler."""
    up = p.fh - 1 - p.fy
    return np.clip(hair(p) + (up <= 1) * 1.6, 0.6, 6.0)


def calf_coat(p):
    """Calf: the coat's rule on the 5-step reddish ramp (bear_muzzle), a little darker overall."""
    return coat(p) * 4 / 6 - 0.3


def cut(p):
    """The texels below each strand's end: transparent."""
    drop, _ = strand_of(p)
    up = p.fh - 1 - p.fy                             # 0 on the plane's lowest row
    return (drop >= 0) & (up < drop) & (p.fy >= 2)


def horn(p):
    """Horns: smooth and pale, a step darker at the tips, the top a little lighter."""
    return 3.2 - np.char.startswith(p.cube.astype(str), "horn_tip") * 1.0 + (p.ny > 0.5) * 0.6


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.0 + (p.ny > 0.5) - (p.nx > 0.5) * 0.5, np.nan)


def EYE_SIDE(p):
    """The eye's texels on each side face of the skull, in its front column at the eye's rows (y 19, 20)."""
    return np.where((np.abs(p.nx) > 0.5) & (p.z < -22) & np.isin(np.floor(p.y), (19, 20)), 0.0, np.nan)


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    if variant == "calf":   # reddish, no hair planes
        sheet.shade(HORN, break_up(calf_coat, shift=0.6, scale=5, speckle=0.015))
    else:
        sheet.shade(FUR, break_up(coat, shift=0.7, scale=5, speckle=0.015))   # calm: broad clumps, few single texels (note 6)
        hair_rule = frost if variant == "winter" else hair
        sheet.shade(FUR, break_up(hair_rule, shift=0.4, scale=5, speckle=0.0), cubes=list(PLANES))
    have = set(sheet.texels.cube.tolist())       # a variant may lack some cubes (the calf: horn tips, hair)
    sheet.shade(HORN, break_up(horn, shift=0.6, speckle=0.02), cubes=[c for c in HORNS if c in have])
    sheet.shade(DARK, break_up(hoof, shift=0.6, speckle=0.02), cubes=list(LEGS))
    sheet.feature("muzzle", "north", NOSE_CALF if variant == "calf" else NOSE, {"d": DARK})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "f": HORN if variant == "calf" else FUR}, at=(0, 1), mirror=True)
    if not blink:
        sheet.shade(DARK, EYE_SIDE, cubes="skull")
    if have & set(PLANES):
        sheet.clear(cubes=[c for c in PLANES if c in have], where=cut)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
