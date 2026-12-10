"""The moose's texture, painted by rules in model space (docs/mobs/texturing.md).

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
STOCKING_TOP = 11
SKULL_FRONT = -25

# Skull front, the outer column beside the muzzle, rows 0 to 3 (y 31 to 28): the eye's front edge,
# paler fur above and below it (note 3). The eye itself is on the skull's side (EYE_SIDE).
EYE = """
    f4
    d0
    d1
    f4
"""
# Skull side (east; mirrored onto west), its two front columns (fx 6, 7), rows 0 to 3: the eye 2 x 2
# at head-local y 29..31 (face grid in build.py) with a light catchlight at its front top, pale fur
# above and below (note 15: placed by face rows, as the head's tilt moves the side's rows in model space).
EYE_SIDE = """
    f4 f4
    d0 c3
    d0 d0
    f4 f4
"""
SHUT_SIDE = """
    f4 f4
    f3 f3
    f1 f1
    f4 f4
"""
SHUT = """
    f4
    f3
    f1
    f4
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
    base += starts(p, "muzzle") * 0.7
    base -= starts(p, "bell") * 0.6
    return np.clip(base, 0.5, 5.4)


def antler(p):
    """Bone: tips palest, the base at the skull darker."""
    base = 2.0 + light(p) * 0.8 + starts(p, "tine", "brow_tine") * 0.9 + starts(p, "wing") * 0.4
    base -= starts(p, "beam") * 0.6
    return np.clip(base, 0.4, 3.8)


def stocking(p):
    """The pale lower legs (the coat ramp's light end), from the hoof up to about y 11, with a ragged top edge."""
    top = STOCKING_TOP + (p.noise(0.6, 9) - 0.5) * 3
    return np.where((p.y >= HOOF_TOP) & (p.y < top), 4.6 + light(p) * 0.4 + np.clip((top - p.y) / 8, 0, 0.8), np.nan)


def hoof(p):
    return np.where(starts(p, "front_leg", "front_shin", "hind_leg") & (p.y < HOOF_TOP), 1.2 + light(p) * 0.6, np.nan)


def inner_ear(p):
    """The ear's front face inside its dark rim (note 11): pale, palest towards the tip."""
    inside = (p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0) & (p.fy < p.fh - 1)
    return np.where(inside, 2.2 + (p.fh - 1 - p.fy) / p.fh * 1.4, np.nan)


def grey_face(p):
    """The old bull's face: grey, palest at the muzzle."""
    return np.clip(fur_shade(p) + 1.6 + starts(p, "muzzle") * 0.4, 1.0, 5.6)


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, step = COATS[coat]
    step += FORM_STEP[form]
    sheet.shade(fur, break_up(lambda p: np.clip(fur_shade(p) + step, 0.5, 5.6), shift=0.9, scale=4, speckle=0.03))
    if form == "old":
        sheet.shade(BRISTLE, break_up(grey_face, shift=0.8, scale=3, speckle=0.03), cubes=["skull", "muzzle"])
    antlers = pick("beam", "palm", "wing", "tine", "brow")       # the female has none
    if antlers:
        sheet.shade(PALE, break_up(antler, shift=0.8, speckle=0.03), cubes=antlers)
    sheet.shade(fur, break_up(stocking, shift=0.4, speckle=0.0), cubes=pick("front_leg", "front_shin", "hind_leg"))
    sheet.shade(DARK, hoof, cubes=pick("front_leg", "front_shin", "hind_leg"))   # hooves: smooth horn, one shade a face
    sheet.shade(PALE, break_up(inner_ear, shift=0.5, speckle=0.0), cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "f": fur, "c": PALE}, at=(0, 0), mirror=True)
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, {"d": DARK, "f": fur, "c": PALE}, at=(6, 0), mirror=True)
    planes = pick("coat_winter", "bell")              # the winter fur and the bell: ragged lower edge
    if planes:
        sheet.clear(cubes=planes, where=lambda p: (p.fh - 1 - p.fy == 0) & (p.noise(0.7, 8) < 0.5))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
