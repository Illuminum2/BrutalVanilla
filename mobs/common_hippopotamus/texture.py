"""The hippopotamus's texture, painted by rules in model space (docs/texturing.md).

Ramps: hippo_hide (7 shades, 0 dark .. 6 light) for the hide, hippo_pink (5) for the pink skin
(the lower flanks and belly, the creases, round the eyes and ears, the lips and the inside of
the mouth), boar_tusk (4) for the canines and toenails. Light from the top; darker to the belly
and feet. The body is a few whole boxes, so the real animal's shape is painted on them: the
neck folds, the crease behind the shoulder and in front of the thigh, the toes, the nostrils
on top of the muzzle, the bristle dots on the lips.

check warns that a few flanks and a leg front use 8 or 9 colours: hide steps 2 to 5, the
crease behind the shoulder or in front of the thigh in steps 0 and 1 (a feature), and the pink
belly in steps 1 to 3 (a second material); each material stays within 3 to 5 steps.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

HIDE = ramp("hippo_hide")
PINK = ramp("hippo_pink")
TUSK = ramp("boar_tusk")
RAMPS = {"h": HIDE, "p": PINK, "t": TUSK}

LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
EARS = ["ear_right", "ear_left"]
BUMPS = ["eye_bump_right", "eye_bump_left"]
CANINES = ["canine_right", "canine_left"]
HEAD = ["skull", "muzzle", "jaw"] + BUMPS
TRUNK = ["chest", "rump"]
K = 1.0          # the form's size against the adult's: heights and lengths in the rules are the adult's
YOUNG = False
OLD = False
NECK_Z = -21     # the skull box behind this z is the neck


def is_(p, names):
    return np.isin(p.cube, names)


def neck(p):
    return is_(p, ["skull"]) & (p.z > NECK_Z)


def fold(p, heights, places):
    """A skin crease down the flank at z = places over y = heights (the adult's): 1 on the crease,
    0.5 on the lit lip behind it."""
    y, z = p.y / K, p.z / K
    off = z - np.interp(y, heights, places) + 0.01          # off the exact half: same on every machine
    on = (np.abs(p.nx) > 0.5) & (y > heights[0]) & (y < heights[-1])
    return on * (1.0 * (np.abs(off) < 0.6) - 0.5 * ((off >= 0.6) & (off < 1.6)))


def hide(p):
    """The hide: lighter with height and on tops, darker under and at the joints; folds."""
    y = p.y / K
    value = 3.2 + (y - 15) / 14
    value += 0.3 * (p.ny > 0.5) - 1.2 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    value += 0.3 * ((p.fy == 0) & (np.abs(p.ny) < 0.5)) * (y > 20)          # the lit top edge of the sides
    value -= 1.0 * (p.joint < 1)
    trunk = is_(p, TRUNK)
    value -= 1.3 * trunk * (fold(p, [8, 11, 16, 21], [-6, -6, -7, -8]) > 0.9)       # behind the shoulder
    value -= 1.3 * trunk * (fold(p, [9, 12, 16, 20], [5, 6, 8, 9]) > 0.9)           # in front of the thigh
    value += 0.4 * trunk * (fold(p, [8, 11, 16, 21], [-6, -6, -7, -8]) < -0.4)
    # The neck's heavy folds run round it.
    value -= 1.2 * neck(p) * (np.floor(p.z) % (2 if YOUNG else 3) == 0) * (p.noise(2, 5) > 0.3)
    # Legs: wrinkles at the wrist, a darker foot.
    leg = is_(p, LEGS)
    value -= 0.9 * leg * (np.floor(p.y) == round(4 * K)) * (p.noise(1.5, 8) > 0.4)
    value -= 0.8 * leg * (p.y < 2 * K)
    # A fine net of wrinkles and a mottle over the large plain boxes; the head calmer, so the
    # eyes and nostrils read (owner pass).
    calm = is_(p, HEAD)
    value -= 0.8 * ~calm * (np.abs(p.noise(3, 21) - 0.5) < 0.03)
    value += np.where(calm, 0.3, 0.6) * (p.noise(2, 33) - 0.5)
    return np.clip(value, 0.6, 5.7)


def pink(p):
    """Where the hide turns pink: the belly underneath, and in patches (not a band, note 3) low
    on the flanks, more of them the lower they are; under the
    jaw. Coarse noise, so the patches clump."""
    patch = p.noise(2.5, 41)
    side = np.abs(p.nx) > 0.5
    more = 0.14 if YOUNG else 0.0                     # the calf is pinker
    body = is_(p, TRUNK) & ((p.ny < -0.5) | side & (patch > 0.42 - more + (p.y / K - 7) / 7))
    throat = (neck(p) | is_(p, ["jaw"])) & (p.ny < -0.5)
    inner_leg = is_(p, LEGS) & (p.y > 5 * K) & (p.noise(2, 44) > 0.7 - more)
    return body | throat | inner_leg          # no pink at the mouth corners (note 7)


def scar(p):
    """The old bull's fight scars: short pale streaks slanting down and back over the flanks,
    shoulders and neck, different on each side."""
    side = np.abs(p.nx) > 0.5
    band = np.abs((p.z + 0.8 * p.y) % 9 - 4.5) < 0.5
    return side & (is_(p, TRUNK) | neck(p)) & band & (p.noise(2, 61) > 0.62) & (p.y > 10)


def pink_value(p):
    value = 1.8 + 0.4 * (p.y / K > 10) - 0.8 * ((p.ny < -0.5) | (p.joint < 1))
    return value + 1.2 * (p.ny < -0.5) * (p.noise(2, 47) - 0.5)        # the wide undersides mottled


def eye(blink, g):
    """The eye at the front outer corner of each bump, seen from the side and from the front
    (note 5): dark on the side's front texels and the front's outer texel, the lid lighter behind
    and inside it, a pink rim under the eye where the bump is 2 high."""
    rim, top = g["eye_rows"]
    def rule(p):
        side = np.abs(p.nx) > 0.5
        front = p.nz < -0.5
        row, z, x = np.floor(p.y), np.floor(p.z), np.abs(p.x)
        out = np.full(p.y.shape, np.nan)
        if rim is not None:
            near = side & (z <= g["eye_z"] + 1) | front & (x > g["eye_x"] - 1)
            out = np.where(near & (row == rim), 1.5, out)                      # the pink rim under the eye
        if blink:
            out = np.where((side | front) & (row == top), 2.0, out)
        else:
            dark = side & (z <= g["eye_z"]) | front & (x > g["eye_x"])
            lid = side & (z == g["eye_z"] + 1) | front & (x > g["eye_x"] - 1) & (x < g["eye_x"])
            out = np.where((row == top) & dark, 0.0, out)
            out = np.where((row == top) & lid, 3.0, out)
        return out
    return rule


# Top of the muzzle, x -9..9 (18), z -36..-27 (9). On this face row 0 is the back (z -27) and
# the last row the front edge: the nostrils sit on their raised pads near the front.
MUZZLE_TOP = """
    .. .. .. h4 h4 .. .. .. .. .. .. .. .. h4 h4 .. .. ..
    .. .. .. h4 h1 .. .. .. .. .. .. .. .. h1 h4 .. .. ..
    .. .. .. h4 h1 .. .. .. .. .. .. .. .. h1 h4 .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
"""
# The front of the muzzle, 18 x 8: plain hide over the mouth line, a shade darker (owner pass:
# the bristle dots and lip spots read as a second pair of eyes and a face).
MUZZLE_FRONT = """
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. .. ..
    h1 h2 h2 h1 h2 h2 h1 h2 h2 h2 h1 h2 h2 h1 h2 h2 h2 h1
"""
# The bottom row of each leg's front: four toes with pale nails, 6 wide.
TOES = "t1 t2 h1 t2 t1 h1"
# Inside each ear (its front face, 2 x 2).
EAR = """
    h2 p1
    p2 p1
"""
# The calf's: a muzzle 10 wide, 4 long and 4 high, soft and short; legs 4 wide; ears 1 x 2.
CALF_MUZZLE_TOP = """
    .. .. .. .. .. .. .. .. .. ..
    .. .. h4 h4 .. .. h4 h4 .. ..
    .. .. h0 h4 .. .. h4 h0 .. ..
    .. .. .. .. .. .. .. .. .. ..
"""
CALF_MUZZLE_FRONT = """
    .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. ..
    .. .. .. .. .. .. .. .. .. ..
    h1 h2 h2 h1 h2 h2 h1 h2 h2 h1
"""
CALF_EAR = """
    p1
    p2
"""
# Per form: the eye's rows (rim, eye) and its front z and outer x, the muzzle's back z (where the
# inside of the mouth ends) and half width, the templates and where the toes sit.
GEOMETRY = {
    "adult": dict(k=1.0, neck_z=-21, eye_rows=(21, 22), eye_z=-25, eye_x=7, mouth_z=-27, mouth_x=9, top=(MUZZLE_TOP, (0, 5)),
                  front=MUZZLE_FRONT, ear=EAR, toes=(TOES, (0, 11))),
    "young": dict(k=0.55, neck_z=-11, eye_rows=(None, 13), eye_z=-14, eye_x=4, mouth_z=-15, mouth_x=5, top=(CALF_MUZZLE_TOP, (0, 0)),
                  front=CALF_MUZZLE_FRONT, ear=CALF_EAR, toes=("t1 h1 t1 h1", (0, 6))),
}


def paint(model, blink=False, form=None):
    """Paint the texture of the main model or a form; with blink=True the same with the eyes shut."""
    global K, YOUNG, OLD, NECK_Z
    g = GEOMETRY["young" if form == "young" else "adult"]
    K, YOUNG, OLD, NECK_Z = g["k"], form == "young", form == "old", g["neck_z"]
    sheet = Sheet(model.read())
    sheet.shade(HIDE, break_up(hide, shift=0.7, scale=4, speckle=0.02))
    sheet.shade(PINK, break_up(pink_value, shift=0.4, scale=3, speckle=0.01), where=pink)
    if OLD:
        sheet.shade(PINK, lambda p: 3.2 + 0 * p.y, where=scar)
    # The inside of the mouth, seen when the jaw opens: the muzzle's underside and the jaw's top.
    sheet.shade(PINK, break_up(lambda p: 1.6 + 0 * p.y, shift=0.8), cubes=["muzzle"], faces="down")
    # Only under the muzzle: behind it the jaw's top shows beside the skull, hide there (note 8).
    sheet.shade(PINK, break_up(lambda p: 2.2 + 0 * p.y, shift=0.8), cubes=["jaw"], faces="up",
                where=lambda p: (p.z < g["mouth_z"]) & (np.abs(p.x) < g["mouth_x"]))   # not the old bull's wider jowls
    if not YOUNG:                       # the calf has no canines yet
        sheet.shade(TUSK, break_up(lambda p: 1.8 + 0.8 * (p.y > 14.5) + 0 * p.y, shift=0.4, speckle=0.0), cubes=CANINES)
    rim, top = g["eye_rows"]
    if rim is not None:
        sheet.shade(PINK, eye(blink, g), cubes=BUMPS, where=lambda p: np.floor(p.y) == rim)
    sheet.shade(HIDE, eye(blink, g), cubes=BUMPS, where=lambda p: np.floor(p.y) == top)
    template, at = g["top"]
    sheet.feature("muzzle", "up", template, RAMPS, at=at)
    sheet.feature("muzzle", "north", g["front"], RAMPS)
    sheet.feature("ear_right", "north", g["ear"], RAMPS, mirror=True)
    toes, at = g["toes"]
    for leg in LEGS:
        sheet.feature(leg, "north", toes, RAMPS, at=at)
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
