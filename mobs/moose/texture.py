"""The moose's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades) for the coat, panda_brown (4) for hooves, nose and eyes, bear_muzzle (5)
for antlers and inner ears. Dark brown body, darker belly, paler lower legs and muzzle, as on the
real animal. Tops lighter, bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
PALE = ramp("bear_muzzle")
BRISTLE = ramp("boar_bristle")   # greyer and darker: the winter and dark coats

# Per coat: its ramp and how many steps lighter or darker it is; a form's own step on top.
COATS = {None: (FUR, 0.0), "winter": (BRISTLE, 2.5), "dark": (BRISTLE, -0.4)}
FORM_STEP = {None: 0.0, "female": 0.6, "old": 0.0}

HOOF_TOP = 2
EYE_Y = (30, 31)  # the eye's rows, from the face grid in build.py
SKULL_FRONT = -23

# Skull front, outer two columns, rows 0 to 3 (y 32 to 29). Note 3: the eye is 2 x 2 with a light
# inner corner, paler fur above and below it.
EYE = """
    f4 f4
    d0 c3
    d0 d1
    f4 ..
"""
SHUT = """
    f4 f4
    f3 f3
    f1 f1
    f4 ..
"""
# Muzzle front, 6 x 7, y 29 (top) to y 23: dark pad, nostrils at y 26, mouth at the bottom.
NOSE = """
    .. .. .. .. .. ..
    .. .. .. .. .. ..
    .. d3 d2 d2 d3 ..
    d0 d1 d2 d2 d1 d0
    d1 d2 d2 d2 d2 d1
    .. .. d2 d2 .. ..
    .. d1 d1 d1 d1 ..
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def fur_shade(p):
    """Fur: darker towards the belly, the hump lighter, lower legs and muzzle paler."""
    base = 1.9 + light(p) + np.clip((p.y - 24) / 10, -0.6, 0.8)
    base += starts(p, "hump") * 0.5
    leg = starts(p, "front_leg", "hind_leg")
    base += leg * np.clip((12 - p.y) / 5, 0, 1) * 2.6          # paler stockings
    base += starts(p, "muzzle", "jaw") * 0.7
    base -= starts(p, "bell") * 0.6
    return np.clip(base, 0.5, 5.4)


def antler(p):
    """Bone: tips palest, the base at the skull darker."""
    base = 2.0 + light(p) * 0.8 + starts(p, "tine", "brow_tine") * 0.9
    base -= starts(p, "beam", "palm_root", "brow_stem") * 0.6
    return np.clip(base, 0.4, 3.8)


def hoof(p):
    return np.where(starts(p, "front_leg", "hind_leg") & (p.y < HOOF_TOP), 1.2 + light(p) * 0.6, np.nan)


def inner_ear(p):
    """The ear's front face, inside its rim."""
    return np.where((p.nz < -0.5) & (p.fy == 1) & (p.fx > 0) & (p.fx < p.fw - 1), 0.5, np.nan)


def eye_side(p):
    return np.where((np.abs(p.nx) > 0.5) & (p.z < SKULL_FRONT + 1) & np.isin(np.floor(p.y), EYE_Y), 0.0, np.nan)


def eye_ring(p):
    """Paler fur behind the eye on the skull's sides, so it stands out from the side too."""
    return np.where((np.abs(p.nx) > 0.5) & (p.z < SKULL_FRONT + 2) & (p.y > 29) & (p.y < 33), 4.0, np.nan)


def grey_face(p):
    """The old bull's face: grey, palest at the muzzle."""
    return np.clip(fur_shade(p) + 1.6 + starts(p, "muzzle", "jaw") * 0.4, 1.0, 5.6)


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, step = COATS[coat]
    step += FORM_STEP[form]
    sheet.shade(fur, break_up(lambda p: np.clip(fur_shade(p) + step, 0.5, 5.6), shift=0.9, scale=4, speckle=0.03))
    if form == "old":
        sheet.shade(BRISTLE, break_up(grey_face, shift=0.8, scale=3, speckle=0.03), cubes=["skull", "muzzle", "jaw"])
    antlers = pick("beam", "palm", "tine", "brow")       # the female has none
    if antlers:
        sheet.shade(PALE, break_up(antler, shift=0.8, speckle=0.03), cubes=antlers)
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_leg", "hind_leg"))
    sheet.shade(PALE, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "f": fur, "c": PALE}, at=(0, 0), mirror=True)
    sheet.shade(fur, eye_ring, cubes="skull")
    if not blink:
        sheet.shade(DARK, eye_side, cubes="skull")
    planes = pick("coat_winter")                      # the winter fur: ragged lower edge
    if planes:
        sheet.clear(cubes=planes, where=lambda p: (p.fh - 1 - p.fy == 0) & (p.noise(0.7, 8) < 0.5))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
