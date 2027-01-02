"""The woolly rhinoceros's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, the brown of the frozen finds and
the restorations; boar_bristle (7) for the eyes, nostrils, ear openings and the tail's tuft;
rhino_hide (7) for the bare skin of the lips, the toenails and the grey skin that shows through
the wool in places (note 6); rhino_hide_old (7), near-neutral grey, for the horns (note 7);
bear_muzzle (5) for the calf's reddish-blond wool. The old form: the same, its coat patchier.
Light from the top; darker to the belly and the feet, one shade darker where boxes meet.

The wool covers the whole animal, legs, belly and head included (the owner's note on #58). It
is painted as long hair: hanging clumps of a shade each that run across the boxes, a
ragged fringe on the lowest rows of the belly, lighter on the hump and the
back where the long guard hair catches the light, darker on the legs. The darker band across
the middle of the body is the one cave paintings (Chauvet) show.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("boar_bristle")
SKIN = ramp("rhino_hide")
GREY = ramp("rhino_hide_old")
CALF_FUR = ramp("bear_muzzle")      # the calf's reddish-blond wool, as on the frozen calf Sasha (5 shades)
RAMPS = {"f": FUR, "d": DARK, "s": SKIN, "g": GREY}

HORNS = ["horn_1", "horn_2", "horn_3", "rear_horn"]
LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
EARS = ["ear_right", "ear_left"]
BODY = ["chest", "rump", "hump"]
HEAD = ["neck", "skull", "muzzle"]

# The head is built straight and tilted nose-down about the neck pivot (build.py): the adult's
# (and the old one's) 32 degrees about (y 19, z -10), the calf's 24 about (14, -8). GEO is the
# model being painted.
GEO = {"tilt": 32, "pivot": (19, -10), "belly": 7}


def mottled(rule, spread=2.8, scale=2.0, tall=1.0, speckle=0.1, seed=11):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    plain faces so get no patch of one colour, and no fine noise either. `tall` draws the clumps out
    downwards, as long hair hangs."""
    def painted(p):
        at = np.stack([p.x, p.y / tall, p.z]) / scale
        nearest, tone = np.full(at.shape[1:], np.inf), np.zeros(at.shape[1:])
        for step in product((-1, 0, 1), repeat=3):
            cell = [(np.floor(c) + s).astype(np.int64) for c, s in zip(at, step)]
            away = sum((c + hash_noise(seed + i, *cell) - a) ** 2 for i, (c, a) in enumerate(zip(cell, at)))
            tone = np.where(away < nearest, (hash_noise(seed + 3, *cell) + sum(cell) % 3) / 3, tone)    # cells side by side differ
            nearest = np.minimum(away, nearest)
        dots = p.grain(seed + 1)
        value = np.asarray(rule(p) if callable(rule) else rule, dtype=float)
        return np.floor(value + spread * (tone - 0.5) + 0.5) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return painted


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


def fur(p):
    value = 3.2
    value += 0.6 * (p.ny > 0.5) - 1.8 * (p.ny < -0.5) - 0.3 * (np.abs(p.nx) > 0.5) - 0.7 * (p.nz > 0.5)
    value += (p.y - 15) / 10                          # lighter up the back, darker to the belly
    value -= 0.6 * (p.cube == "hump") * (p.y - 23) / 10     # the hump runs on from the back's shade: a rise of it, no lit box
    # The dark band behind the shoulders, as in the cave paintings: soft, broken by noise.
    band = np.exp(-(((p.z - 3) / 4) ** 2)) * (p.y > 8) * (p.noise(4, 17) > 0.3)
    value -= 0.9 * band
    # Legs: darker down to the feet.
    legs = np.isin(p.cube, LEGS)
    value -= legs * np.clip((GEO["belly"] + 1 - p.y) / 7, 0, 1) * 1.4
    value -= (p.ny > 0.5) * 1.2 * legs                # their tops show only when it lies: the flank's hair
    # The coat runs on over the hump, the nape and the jaw: a dark line there would outline the boxes.
    seamless = (legs & (p.y > 5)) | np.isin(p.cube, BODY + ["neck", "skull"])
    value -= 1.0 * (p.joint < 1) * ~seamless
    # The head: the face a shade darker, the brow lighter.
    head = np.isin(p.cube, HEAD)
    value -= 0.5 * head - 0.3 * (p.cube == "neck")
    return np.clip(value, 0.8, 4.3)                    # below f5, so the lightest tops still vary


def fringe(p):
    """The lowest rows of the long hanging hair: strands ending at different lengths, light tips
    against the dark gaps between them."""
    row_up = np.floor(p.y - GEO["belly"])              # 0 on the body's lowest row
    side = np.abs(p.ny) < 0.5
    column = np.floor(np.where(np.abs(p.nx) > 0.5, p.z, p.x)) + 50 * np.sign(p.x)
    length = np.floor(hashed(column, 7) * 3)           # 0, 1 or 2 rows longer than its neighbours
    tip = side & (row_up <= 1) & np.isin(p.cube, BODY)
    shade = np.where(row_up < 2 - length, -1.6, 0.6)   # a short strand: a dark gap; a long one: a lit tip
    return np.where(tip, fur(p) + shade, np.nan)


def horn(p):
    """Grey keratin (note 7), darker at the base, lighter towards the tip, worn lighter on the
    front edge where it swept the snow."""
    step = {"horn_1": 2.0, "horn_2": 2.8, "horn_3": 3.8, "rear_horn": 2.4}
    value = np.vectorize(step.get)(p.cube.astype(str)).astype(float)
    front = np.isin(p.cube, HORNS[:3]) & (p.face == "north")   # the front edge
    return np.clip(value + 0.3 * (p.ny > 0.5) + 0.5 * front, 2.0, 4.8)   # 3 shades: g2 .. g4


# The horn's lower part mixed with brown (note 8): clumps of rhino_hide's grey-brown, most at
# the base and fading out towards the tip.
BROWN_SHARE = {"horn_1": 0.55, "horn_2": 0.46, "horn_3": 0.0, "rear_horn": 0.5}   # noise thresholds


def horn_brown(p):
    share = np.vectorize(BROWN_SHARE.get)(p.cube.astype(str)).astype(float)
    return p.noise(1.2, 61) < share


def horn_brown_shade(p):
    return 1.4 + 0.8 * (p.ny > 0.5) + 0.8 * (p.face == "north") + 0.8 * p.grain(62)


# Where the grey skin shows through the wool (note 6): small clumps on the flanks, shoulders,
# haunches and legs, never on the hump's guard hair, the hanging fringes or the face.
BARE = ["chest", "rump", "neck"] + LEGS


def bare(p, threshold):
    nape, corner = (p.cube == "neck") & (p.ny > 0.5), (p.cube == "chest") & (p.z < -13)   # there a patch reads as a bar
    return np.isin(p.cube, BARE) & ~nape & ~corner & (p.ny > -0.5) & (p.noise(2.5, 41) > threshold)   # note 9: 0.83, fewer and smaller


def skin(p):
    """One shade per patch face (c2 on sides and fronts, c3 on tops), so a flank keeps to 7
    colours; the patches are small clumps with noisy outlines, so no area of it reads flat."""
    return 2.0 + 1.0 * (p.ny > 0.5) + 0 * p.y


# The muzzle's front, 10 x 7 (y 14..20 head-local, top row first): fur on top, the bare skin of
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
# The eye on each side of the skull (head-local z -27..-26, y 19..20): 2 x 2 (note 5), dark with
# a glint in its upper front texel, a dark lid of fur over it; shut, the
# lid closes over it in the fur's shade above a dark lash line.
EYE = {(-27, 20): "g4", (-26, 20): "d0", (-27, 19): "d0", (-26, 19): "d0",
       (-27, 21): "f1", (-26, 21): "f1"}
SHUT = {(-27, 20): "f2", (-26, 20): "f2", (-27, 19): "d1", (-26, 19): "d1",
        (-27, 21): "f1", (-26, 21): "f1"}
# The ear's front: the opening, darker, edged with fur.
EAR = """
    f2 f3
    d0 f2
    d1 f2
"""
# The bottom row of each leg's front: three toenails.
NAILS = "s2 f0 s2 s3 s2 f0 s2"

# The calf: its muzzle's front 8 x 5 (y 10..14 head-local), the skin below the fur line at y 13,
# the eye on the skull's side at z -19..-18, y 13..14, toenails on legs 4 wide, 9 high.
LIPS_YOUNG = """
    .. .. .. .. .. .. .. ..
    s1 d0 s2 s2 s2 s2 d0 s1
    s1 s2 s2 s1 s1 s2 s2 s1
    s0 s0 s1 s0 s0 s1 s0 s0
    s1 s2 s1 s2 s2 s1 s2 s1
"""
EYE_YOUNG = {(-19, 14): "g4", (-18, 14): "d0", (-19, 13): "d0", (-18, 13): "d0",
             (-19, 15): "f1", (-18, 15): "f1"}
SHUT_YOUNG = {(-19, 14): "f1", (-18, 14): "f1", (-19, 13): "d2", (-18, 13): "d2",
              (-19, 15): "f1", (-18, 15): "f1"}
NAILS_YOUNG = "s2 f0 s3 s2"

# Per form: the head's tilt and pivot, the face, the fur line on the muzzle (head-local y), the
# toenails' row, and the bare grey patches' noise threshold (None: none; the old one's coat is
# patchier, the calf's fluffy).
FORM = {
    None: dict(tilt=32, pivot=(19, -10), belly=7, lips=LIPS, eye=EYE, shut=SHUT, fur_line=19, nails=NAILS, nail_row=10, bare=0.83),
    "old": dict(tilt=32, pivot=(19, -10), belly=7, lips=LIPS, eye=EYE, shut=SHUT, fur_line=19, nails=NAILS, nail_row=10, bare=0.78),
    "young": dict(tilt=24, pivot=(14, -8), belly=6, lips=LIPS_YOUNG, eye=EYE_YOUNG, shut=SHUT_YOUNG, fur_line=13,
                  nails=NAILS_YOUNG, nail_row=8, bare=None),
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
    GEO.update(tilt=look["tilt"], pivot=look["pivot"], belly=look["belly"])
    sheet = Sheet(model.read())
    young = form == "young"
    coat, top = (CALF_FUR, 4) if young else (FUR, 5)
    ramps = {**RAMPS, "f": coat}
    lift = 0.3 if young else 0.0                       # the calf's lower body would read darker: lifted to blond
    sheet.shade(coat, within(mottled(lambda p: np.minimum(fur(p) + lift, 3.2 if young else 4.3), spread=2.2 if young else 2.4, scale=1.8, tall=1.8), 0, top))
    if young:                                          # short hair: the belly's edge and the legs that swing past it in one calm tone
        sheet.shade(coat, within(mottled(lambda p: np.where(np.isin(p.cube, LEGS), 2.3, 2.5), spread=1.4, scale=1.8, tall=1.8), 0, top),
                    cubes=["chest", "rump", *LEGS], where=lambda p: np.abs(p.y - look["belly"]) < 3)
    else:
        sheet.shade(coat, within(break_up(lambda p: fringe(p) + lift, shift=0.4, speckle=0.0), 0, top))
    if look["bare"] is not None:
        sheet.shade(SKIN, skin, where=lambda p: bare(p, look["bare"]))
    horns = [c for c in HORNS if c in sheet.hidden()]  # the calf has only the first
    sheet.shade(GREY, within(break_up(horn, shift=0.5, speckle=0.02), 2, 4), cubes=horns)
    sheet.shade(SKIN, within(horn_brown_shade, 1, 3), cubes=horns, where=horn_brown)
    sheet.shade(DARK, break_up(lambda p: 0.9 + 0.5 * (p.ny > 0.5) + 0 * p.y, shift=0.4), cubes=["tail_tuft"])
    sheet.feature("muzzle", "north", look["lips"], ramps)
    # The lips' skin round the muzzle's sides and underside, below the fur line.
    sheet.shade(SKIN, break_up(lambda p: 1.8 - 0.6 * (p.ny < -0.5) + 0 * p.y, shift=0.5, speckle=0.02),
                cubes=["muzzle"], where=lambda p: (p.face != "north") & (on_head(p)[0] < look["fur_line"]))
    spots(sheet, look["shut"] if blink else look["eye"], ramps)
    sheet.feature("ear_right", "north", EAR, ramps, mirror=True)
    for leg in LEGS:
        sheet.feature(leg, "north", look["nails"], ramps, at=(0, look["nail_row"]))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
