"""The red deer's texture, painted by rules in model space (docs/texturing.md).

Ramps: red_deer_coat (7 shades) for the coat, boar_bristle (7) for the stag's mane, hooves, eyes and
nose, bear_muzzle (5) for the rump patch, inner ears and chin, boar_tusk (4) for the antlers.
Red-brown body, darker towards the belly and on the lower legs, a greyer face, a dark neck mane and
a pale buff rump patch edged in dark, as on the real animal. Tops lighter, bottoms and backs darker,
one shade darker where boxes meet.

Variants: the hind's coat a little paler; the highland deer's greyer (bear_fur) and shaggier, with
more variation; the old stag's coat and mane darker.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

# Only the steps the mob needs, to stay at 15 colours: coat 0-5, bristle 0-3, buff 2-3, tusk 1-3.
COAT = ramp("red_deer_coat")[:6]
DARK = ramp("boar_bristle")[:4]
PALE = ramp("bear_muzzle")[2:4]
BONE = ramp("boar_tusk")[1:]
GREY = ramp("bear_fur")[:6]     # the highland deer's greyer coat

# Per variant: coat ramp, coat shift (steps), mane shift, break_up shift and speckle.
LOOK = {
    None: (COAT, 0.0, 0.0, 0.9, 0.04),
    "hind": (COAT, 0.3, 0.0, 0.9, 0.04),
    "highland": (GREY, 0.2, 0.0, 1.3, 0.07),
    "old_stag": (COAT, -0.4, -0.6, 0.9, 0.04),
}

HOOF_TOP = 1.6

# Skull side (east face; the front is the right-hand column), at (3, 1): the eye 2 wide, dark with a
# lighter back corner, and the dark preorbital gland a row lower in front of it.
EYE = """
    d1 d0 ..
    .. .. d2
"""
SHUT = """
    c2 c2 ..
    .. .. d2
"""
# Muzzle front, 4 x 4, y 31 (top) to y 27: the dark nose pad with nostrils, a pale chin below.
NOSE = """
    .. .. .. ..
    d1 d0 d0 d1
    .. d2 d2 ..
    p1 p1 p1 p1
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat(p, lift=0.0):
    """Fur: darker towards the belly and down the legs, a greyer, darker face and neck."""
    base = 3.0 + lift + light(p) + np.clip((p.y - 16) / 8, -0.8, 0.8)
    leg = starts(p, "front_leg", "hind_leg")
    base -= leg * np.clip((10 - p.y) / 8, 0, 1) * 1.2              # dark stockings
    base -= starts(p, "skull", "muzzle", "jaw", "throat") * 0.6
    base -= starts(p, "neck") * 0.4
    return np.clip(base, 0.6, 5.0)


def mane(p, lift=0.0):
    """The stag's neck mane: dark grey-brown, lighter on top."""
    return np.clip(2.4 + lift + light(p) * 0.8, 0.4, 3.0)


def rump_patch(p):
    """The pale patch high on the rump's back, wrapping over the rear of its top (note 6), and on the
    back of the thighs; a dark coat border around it."""
    rear = (p.nz > 0.5) & (p.y > 17)
    top = (p.ny > 0.5) & (p.z > 8) & starts(p, "rump")
    inside = (rear | top) & (np.abs(p.x) < 3.2)
    inside |= (p.nz > 0.5) & starts(p, "thigh") & (np.abs(p.x) < 3.5) & (p.y > 17)
    return np.where(inside, 0.8 + (p.y > 19) * 0.6 + top * 0.4 - (p.joint < 1) * 0.6, np.nan)


def patch_border(p):
    around = (p.nz > 0.5) & (p.y > 11.5) | (p.ny > 0.5) & (p.z > 7) & starts(p, "rump")
    return np.where(around & np.isnan(rump_patch(p)), 1.4, np.nan)


def tail(p):
    """Buff underneath and behind, a dark line on top."""
    return np.where(p.ny > 0.5, np.nan, 0.8 + light(p) * 0.4)


def antler(p):
    """Bone: the beam darker at the skull, tines and crown paler towards their tips."""
    base = 0.6 + light(p) * 0.6 + (p.y - 32) / 9
    base += starts(p, "brow", "bez", "trez", "crown") * 0.7
    return np.clip(base, 0.2, 2.8)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.5, np.nan)


def inner_ear(p):
    """The ear's front face inside a dark rim; the rim and the tip dark on both sides."""
    front = p.nz < -0.5
    rim = (p.fx == 0) | (p.fx == p.fw - 1) | (p.fy == 0)
    return np.where(front & ~rim, 0.6, np.nan)


def ear_rim(p):
    return np.where((p.fy == 0) | (p.fx == 0) | (p.fx == p.fw - 1), 1.5, np.nan)


def paint(model, blink=False, variant=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, lift, mane_lift, shift, speckle = LOOK[variant]
    sheet.shade(fur, break_up(lambda p: coat(p, lift), shift=shift, scale=3, speckle=speckle))
    if pick("mane"):
        sheet.shade(DARK, break_up(lambda p: mane(p, mane_lift), shift=shift + 0.1, scale=2, speckle=speckle + 0.01),
                    cubes="mane")
    sheet.shade(fur, break_up(patch_border, shift=0.4, speckle=0.0),
                cubes=["rump", "thigh_right", "thigh_left"])
    sheet.shade(PALE, break_up(rump_patch, shift=0.6, speckle=0.03), cubes=["rump", "thigh_right", "thigh_left"])
    sheet.shade(PALE, break_up(tail, shift=0.5, speckle=0.0), cubes="tail")
    sheet.shade(BONE, break_up(antler, shift=0.6, speckle=0.03), cubes=pick("beam", "brow", "bez", "trez", "crown"))
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_leg", "hind_leg"))
    sheet.shade(DARK, ear_rim, cubes=pick("ear"))
    sheet.shade(PALE, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK, "p": PALE})
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "c": fur}, at=(3, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
