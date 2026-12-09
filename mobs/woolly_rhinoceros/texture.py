"""The woolly rhinoceros's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, the brown of the frozen finds and
the restorations; boar_bristle (7) for the eyes, nostrils, ear openings and the tail's tuft;
rhino_hide (7) for the bare skin of the lips, the toenails and the grey skin that shows through
the wool in places (note 6); rhino_hide_old (7), near-neutral grey, for the horns (note 7);
bear_muzzle (5) for the calf's reddish-blond wool. The old form: the same, its coat patchier.
Light from the top; darker to the belly and the feet, one shade darker where boxes meet.

The wool covers the whole animal, legs, belly and head included (the owner's note on #58). It
is painted as long hair: vertical strands of their own shade that run across the boxes, a
ragged fringe on the lowest rows of the hump, belly and throat fur, lighter on the hump and the
back where the long guard hair catches the light, darker on the legs. The darker band across
the middle of the body is the one cave paintings (Chauvet) show.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("boar_bristle")
SKIN = ramp("rhino_hide")
GREY = ramp("rhino_hide_old")
CALF_FUR = ramp("bear_muzzle")      # the calf's reddish-blond wool, as on the frozen calf Sasha (5 shades)
RAMPS = {"f": FUR, "d": DARK, "s": SKIN, "g": GREY}

HORNS = ["horn_1", "horn_2", "horn_3", "horn_4", "rear_horn"]
SHANKS = [f"{end}_shank_{side}" for end in ("front", "hind") for side in ("right", "left")]
UPPER = ["upper_arm_right", "upper_arm_left", "thigh_right", "thigh_left"]
EARS = ["ear_right", "ear_left"]
FRINGES = ["belly_fur", "throat_fur", "hump"]     # long hair hanging: their lowest rows are ragged
HEAD = ["neck", "skull", "muzzle", "throat_fur"]

# The head is built straight and tilted nose-down about the neck pivot (build.py): the adult's
# (and the old one's) 32 degrees about (y 18, z -13), the calf's 24 about (14, -8). GEO is the
# model being painted.
GEO = {"tilt": 32, "pivot": (18, -13)}


def on_head(p):
    """The texels' (y, z) on the head before its tilt."""
    t = np.radians(GEO["tilt"])
    (py, pz), c, s = GEO["pivot"], np.cos(t), np.sin(t)
    y, z = p.y - py, p.z - pz
    return py + y * c - z * s, pz + y * s + z * c


def hashed(column, seed):
    """A fixed random value in [0, 1) per whole-texel column."""
    v = np.sin(column * 12.9898 + seed * 78.233) * 43758.5453
    return v - np.floor(v)


def strand(p):
    """The shade of the hair strand a texel lies on, -1 .. 1: strands hang down the sides, so
    a column runs along z on the flanks and along x on the front and back; tops get clumps."""
    side = np.abs(p.nx) > 0.5
    column = np.floor(np.where(side, p.z, p.x)) + 100 * np.sign(p.x) * side
    tone = (hashed(column, 3) - 0.5) * 2
    # A strand does not run the whole height: it fades in and out with slow noise.
    return tone * (p.noise(5, 11) > 0.35)


def fur(p):
    value = 3.2
    value += 0.6 * (p.ny > 0.5) - 1.8 * (p.ny < -0.5) - 0.3 * (np.abs(p.nx) > 0.5) - 0.7 * (p.nz > 0.5)
    value += (p.y - 15) / 10                          # lighter up the back, darker to the belly
    value += 0.6 * (p.cube == "hump")                 # the long guard hair over the hump
    value += 0.55 * strand(p)                         # notes 6 and 9: softer strands than at first
    value += 0.7 * (p.noise(1.5, 71) > 0.64) - 0.5 * (p.noise(1.5, 73) < 0.3)   # note 9: small lit curls of wool, shadows between
    # The dark band behind the shoulders, as in the cave paintings: soft, broken by noise.
    band = np.exp(-(((p.z - 3) / 4) ** 2)) * (p.y > 8) * (p.noise(4, 17) > 0.3)
    value -= 0.9 * band
    # Legs: darker down to the feet; the long hair of the upper leg over the shank.
    legs = np.isin(p.cube, SHANKS + UPPER)
    value -= legs * np.clip((10 - p.y) / 8, 0, 1) * 1.4
    value -= 1.0 * (p.joint < 1) * ~(legs & (p.y > 8))
    # The head: the face a shade darker, the brow lighter.
    head = np.isin(p.cube, HEAD)
    value -= 0.5 * head
    return np.clip(value, 0.8, 4.6)                    # below a5, so break_up still varies the lightest tops


def fringe(p):
    """The lowest rows of the long hanging hair: strands ending at different lengths, light tips
    against the dark gaps between them."""
    row_up = p.fh - 1 - p.fy                           # 0 on a face's lowest row
    side = (np.abs(p.nx) > 0.5) | (np.abs(p.nz) > 0.5)
    column = np.floor(np.where(np.abs(p.nx) > 0.5, p.z, p.x)) + 50 * np.sign(p.x)
    length = np.floor(hashed(column, 7) * 3)           # 0, 1 or 2 rows longer than its neighbours
    tip = side & (row_up <= 1) & np.isin(p.cube, FRINGES)
    shade = np.where(row_up < 2 - length, -1.6, 0.6)   # a short strand: a dark gap; a long one: a lit tip
    return np.where(tip, fur(p) + shade, np.nan)


def horn(p):
    """Grey keratin (note 7), darker at the base, lighter towards the tip, worn lighter on the
    front edge where it swept the snow."""
    step = {"horn_1": 2.0, "horn_2": 2.6, "horn_3": 3.2, "horn_4": 3.8, "rear_horn": 2.4}
    value = np.vectorize(step.get)(p.cube.astype(str)).astype(float)
    front = np.isin(p.cube, HORNS[:4]) & (p.face == "north")   # the front edge
    return np.clip(value + 0.3 * (p.ny > 0.5) + 0.5 * front, 2.0, 4.8)   # 3 shades: g2 .. g4


# The horn's lower part mixed with brown (note 8): clumps of rhino_hide's grey-brown, most at
# the base and fading out towards the tip.
BROWN_SHARE = {"horn_1": 0.55, "horn_2": 0.48, "horn_3": 0.42, "horn_4": 0.0, "rear_horn": 0.5}   # noise thresholds


def horn_brown(p):
    share = np.vectorize(BROWN_SHARE.get)(p.cube.astype(str)).astype(float)
    return p.noise(1.2, 61) < share


def horn_brown_shade(p):
    return 1.4 + 0.8 * (p.ny > 0.5) + 0.8 * (p.face == "north") + 0.8 * p.grain(62)


# Where the grey skin shows through the wool (note 6): small clumps on the flanks, shoulders,
# haunches and legs, never on the hump's guard hair, the hanging fringes or the face.
BARE = ["chest", "rump", "neck"] + UPPER + SHANKS


def bare(p, threshold):
    return np.isin(p.cube, BARE) & (p.ny > -0.5) & (p.noise(2.5, 41) > threshold)   # note 9: 0.83, fewer and smaller


def skin(p):
    """One shade per patch face (c2 on sides and fronts, c3 on tops), so a flank keeps to 7
    colours; the patches are small clumps with noisy outlines, so no area of it reads flat."""
    return 2.0 + 1.0 * (p.ny > 0.5) + 0 * p.y


# The muzzle's front, 10 x 7 (y 12..18 head-local, top row first): fur on top, the bare skin of
# the broad lips below it, nostrils at the outer corners, the mouth line, the lower lip.
LIPS = """
    .. .. .. .. .. .. .. .. .. ..
    s2 s2 s1 s2 s2 s2 s2 s1 s2 s2
    s1 d0 d0 s2 s2 s2 s2 d0 d0 s1
    s1 s2 s1 s2 s2 s2 s2 s1 s2 s1
    s1 s2 s2 s1 s2 s2 s1 s2 s2 s1
    s0 s0 s1 s0 s0 s0 s0 s1 s0 s0
    s1 s2 s1 s1 s2 s2 s1 s1 s2 s1
"""
# The eye on each side of the skull (head-local z -27..-26, y 17..18): 2 x 2 (note 5), dark with
# a glint in its upper front texel, a dark lid of fur over it; shut, the lid's fur closes over it.
EYE = {(-27, 18): "g4", (-26, 18): "d0", (-27, 17): "d0", (-26, 17): "d0",
       (-27, 19): "f1", (-26, 19): "f1"}
SHUT = {(-27, 18): "f1", (-26, 18): "f1", (-27, 17): "f2", (-26, 17): "f2",
        (-27, 19): "f1", (-26, 19): "f1"}
# The ear's front: the opening, darker, edged with fur.
EAR = """
    f2 f3
    d0 f2
    d1 f2
"""
# The bottom row of each leg's front: three toenails.
NAILS = {"front": "s2 f0 s3 s2 f0 s2", "hind": "s2 f0 s2 s3 s2 f0 s2"}

# The calf: its muzzle's front 8 x 5 (y 10..14 head-local), the skin below the fur line at y 13,
# the eye on the skull's side at z -19..-18, y 13..14, toenails on shanks 4 and 5 wide, 6 high.
LIPS_YOUNG = """
    .. .. .. .. .. .. .. ..
    s1 d0 s2 s2 s2 s2 d0 s1
    s1 s2 s2 s1 s1 s2 s2 s1
    s0 s0 s1 s0 s0 s1 s0 s0
    s1 s2 s1 s2 s2 s1 s2 s1
"""
EYE_YOUNG = {(-19, 14): "g4", (-18, 14): "d0", (-19, 13): "d0", (-18, 13): "d0",
             (-19, 15): "f1", (-18, 15): "f1"}
SHUT_YOUNG = {(-19, 14): "f1", (-18, 14): "f1", (-19, 13): "f2", (-18, 13): "f2",
              (-19, 15): "f1", (-18, 15): "f1"}
NAILS_YOUNG = {"front": "s2 f0 s3 s2", "hind": "s2 f0 s3 f0 s2"}

# Per form: the head's tilt and pivot, the face, the fur line on the muzzle (head-local y), the
# toenails' row, and the bare grey patches' noise threshold (None: none; the old one's coat is
# patchier, the calf's fluffy).
FORM = {
    None: dict(tilt=32, pivot=(18, -13), lips=LIPS, eye=EYE, shut=SHUT, fur_line=17, nails=NAILS, nail_row=7, bare=0.83),
    "old": dict(tilt=32, pivot=(18, -13), lips=LIPS, eye=EYE, shut=SHUT, fur_line=17, nails=NAILS, nail_row=7, bare=0.78),
    "young": dict(tilt=24, pivot=(14, -8), lips=LIPS_YOUNG, eye=EYE_YOUNG, shut=SHUT_YOUNG, fur_line=13,
                  nails=NAILS_YOUNG, nail_row=5, bare=None),
}


def spots(sheet, cells, ramps):
    """Paint single texels on both sides of the skull, placed head-local."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            ly, lz = on_head(p)
            return (np.abs(p.nx) > 0.5) & (np.floor(ly + 1e-6) == y) & (np.floor(lz + 1e-6) == z)
        sheet.shade(ramps[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["skull"], where=here)


def within(rule, low, high):
    """A broken-up rule kept to the ramp's steps low .. high, so the texture keeps to 16 colours."""
    return lambda p: np.clip(rule(p), low, high + 0.99)


def paint(model, blink=False, form=None):
    """Paint the texture of the main model or a form; with blink=True the same with the eyes shut."""
    look = FORM[form]
    GEO.update(tilt=look["tilt"], pivot=look["pivot"])
    sheet = Sheet(model.read())
    young = form == "young"
    coat, top = (CALF_FUR, 4) if young else (FUR, 5)
    ramps = {**RAMPS, "f": coat}
    lift = 0.3 if young else 0.0                       # the calf's lower body would read darker: lifted to blond
    sheet.shade(coat, within(break_up(lambda p: fur(p) + lift, shift=0.9, scale=3, speckle=0.05), 0, top))
    sheet.shade(coat, within(break_up(lambda p: fringe(p) + lift, shift=0.4, speckle=0.0), 0, top))
    if look["bare"] is not None:
        sheet.shade(SKIN, skin, where=lambda p: bare(p, look["bare"]))
    horns = [c for c in HORNS if c in sheet.hidden()]  # the calf has only the first
    sheet.shade(GREY, within(break_up(horn, shift=0.5, speckle=0.02), 2, 4), cubes=horns)
    sheet.shade(SKIN, within(horn_brown_shade, 1, 3), cubes=horns, where=horn_brown)
    sheet.shade(DARK, break_up(lambda p: 0.9 + 0.5 * (p.ny > 0.5) + 0 * p.y, shift=0.4), cubes=["tail_tuft"])
    sheet.clear(cubes="tail_tuft", where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, 3) < 0.5))
    sheet.feature("muzzle", "north", look["lips"], ramps)
    # The lips' skin round the muzzle's sides and underside, below the fur line.
    sheet.shade(SKIN, break_up(lambda p: 1.8 - 0.6 * (p.ny < -0.5) + 0 * p.y, shift=0.5, speckle=0.02),
                cubes=["muzzle"], where=lambda p: (p.face != "north") & (on_head(p)[0] < look["fur_line"]))
    spots(sheet, look["shut"] if blink else look["eye"], ramps)
    sheet.feature("ear_right", "north", EAR, ramps, mirror=True)
    for shank in SHANKS:
        sheet.feature(shank, "north", look["nails"][shank.split("_")[0]], ramps, at=(0, look["nail_row"]))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
