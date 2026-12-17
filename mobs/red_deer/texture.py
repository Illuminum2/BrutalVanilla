"""The red deer's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: red_deer_coat (7 shades) for the coat, boar_bristle (7) for the stag's mane, hooves, eyes and
nose, bear_muzzle (5) for the rump patch, inner ears and chin, boar_bristle and boar_tusk (4) for the
antlers: brown-grey, darker at the skull, with pale tips.
Red-brown body with a paler belly, darker on the lower legs, a greyer face, the dark neck mane
painted on the neck's throat and lower sides, and a pale buff rump patch edged in dark, as on the
real animal. Tops lighter, bottoms and backs darker, one shade darker where boxes meet.

Forms: the female's coat a little paler and without the stag's mane; the old stag's coat darker,
his mane darker and further up the neck. Coat highland: greyer (bear_fur) and shaggier, with more
variation, in every model, the mane a column further up the neck's sides. Coat winter: the
grey-brown winter coat (boar_bristle, its lighter six steps), thick and clumped, in every model; the
stag's mane darker and two columns further up the neck's sides (the hind has none, as in life), and
the rump patch framed in blackish hair, so it stands out against the grey coat.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

# Only the steps the mob needs, to stay at 16 colours: coat 0-5, bristle 0-3 (antlers 4-5), buff 2-3, tusk 1-2.
COAT = ramp("red_deer_coat")[:6]
DARK = ramp("boar_bristle")[:4]
PALE = ramp("bear_muzzle")[2:4]
BONE = ramp("boar_tusk")[1:3]   # the antler tips (two steps, to stay at 16 colours)
ANTLER = ramp("boar_bristle")[4:6]   # the antlers' brown-grey, lighter than the mane
GREY = ramp("bear_fur")[:6]     # the highland deer's greyer coat
WINTER = ramp("boar_bristle")[1:7]   # the grey-brown winter coat, a step up the mane's ramp

# Per form: coat shift (steps), mane shift, and how far up the neck's sides the mane reaches (columns
# from the throat; 0: no mane).
FORMS = {None: (0.0, 0.0, 1), "female": (0.3, 0.0, 0), "old": (-0.4, -0.6, 2)}
# Per coat: coat ramp, extra coat shift, break_up shift, speckle, how many columns further up the
# neck's sides the mane reaches (the highland deer's longer mane, painted: note 33), the mane's extra
# shift, and the rump patch's border (its ramp, None for the coat's own, and its step).
COATS = {None: (COAT, 0.0, 0.9, 0.04, 0, 0.0, (None, 1.4)),
         "highland": (GREY, 0.2, 1.3, 0.07, 1, 0.0, (None, 1.4)),
         "winter": (WINTER, 0.6, 1.1, 0.05, 2, -0.7, (DARK, 2.0))}

HOOF_TOP = 1.6

# Skull side (east face; the front is the right-hand column), at (4, 1): the eye 2 wide, dark with a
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


def coat_rule(p, lift=0.0):
    """Fur: darker towards the belly and down the legs, a greyer, darker face and neck."""
    base = 3.0 + lift + light(p) + np.clip((p.y - 16) / 8, -0.8, 0.8)
    leg = starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin")
    base -= leg * np.clip((10 - p.y) / 8, 0, 1) * 1.2              # dark stockings
    base -= starts(p, "skull", "muzzle", "jaw") * 0.6
    base -= starts(p, "neck") * 0.4
    return np.clip(base, 0.6, 5.0)


def belly(p):
    """The paler belly under chest and rump, a dark row where it meets the flanks."""
    under = (p.ny < -0.5) & (np.abs(p.x) < 3)
    return np.where(under, 1.0 - (p.joint < 1) * 0.6, np.nan)


def mane_area(p, reach):
    """The neck's throat face and on its sides the `reach` columns next to the throat; nothing on
    the body (notes 29-33)."""
    throat = p.face == "north"
    side = ((p.face == "east") & (p.fx >= p.fw - reach)) | ((p.face == "west") & (p.fx < reach))
    return (throat | side) & starts(p, "neck") & (reach > 0)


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


def patch_border(p, step=1.4):
    around = (p.nz > 0.5) & (p.y > 11.5) | (p.ny > 0.5) & (p.z > 7) & starts(p, "rump")
    return np.where(around & np.isnan(rump_patch(p)), step, np.nan)


def tail(p):
    """Buff underneath and behind, a dark line on top."""
    return np.where(p.ny > 0.5, np.nan, 0.8 + light(p) * 0.4)


def tip_share(p):
    """Along an antler segment (a 1x1 column built upwards): 0 at its tip, 1 at its base."""
    return np.where(p.face == "up", 0.0, np.where(p.face == "down", 1.0, (p.fy + 0.5) / p.fh))


def antler(p):
    """Brown-grey bone, darker at the skull and along the beams (as on the real antler)."""
    base = 2.2 + light(p) * 0.5 - tip_share(p) * 0.8 - (p.y < 36) * 0.6
    return np.clip(base - 1, 0.0, 1.0)


def antler_tip(p):
    """The polished tips of the tines and crown: pale bone on the outer third."""
    tine = ~starts(p, "beam_1")
    end = tip_share(p) < 0.34
    return np.where(tine & end, 1.4 + light(p) * 0.5 - tip_share(p) * 2, np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.5, np.nan)


def inner_ear(p):
    """The ear's front face inside a dark rim; the rim and the tip dark on both sides."""
    front = p.nz < -0.5
    rim = (p.fx == 0) | (p.fx == p.fw - 1) | (p.fy == 0)
    return np.where(front & ~rim, 0.6, np.nan)


def ear_rim(p):
    return np.where((p.fy == 0) | (p.fx == 0) | (p.fx == p.fw - 1), 1.5, np.nan)


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    lift, mane_lift, reach = FORMS[form]
    fur, coat_lift, shift, speckle, longer, mane_shift, (border, border_step) = COATS[coat]
    lift += coat_lift
    mane_lift += mane_shift
    reach += longer * (reach > 0)
    sheet.shade(fur, break_up(lambda p: coat_rule(p, lift), shift=shift, scale=3, speckle=speckle))
    sheet.shade(PALE, break_up(belly, shift=0.4, speckle=speckle), cubes=["chest", "rump"])
    dark_mane = break_up(lambda p: mane(p, mane_lift), shift=shift + 0.1, scale=2, speckle=speckle + 0.01)
    sheet.shade(DARK, lambda p: np.where(mane_area(p, reach), dark_mane(p), np.nan), cubes="neck")
    sheet.shade(border or fur, break_up(lambda p: patch_border(p, border_step), shift=0.4, speckle=0.0),
                cubes=["rump", "thigh_right", "thigh_left"])
    sheet.shade(PALE, break_up(rump_patch, shift=0.6, speckle=0.03), cubes=["rump", "thigh_right", "thigh_left"])
    sheet.shade(PALE, break_up(tail, shift=0.5, speckle=0.0), cubes="tail")
    antlers = pick("beam", "brow", "bez", "trez", "crown")
    sheet.shade(ANTLER, break_up(antler, shift=0.5, speckle=0.03), cubes=antlers)
    sheet.shade(BONE, break_up(antler_tip, shift=0.3, speckle=0.0), cubes=antlers)
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_leg", "hind_leg", "front_shin", "hind_shin"))
    sheet.shade(DARK, ear_rim, cubes=pick("ear"))
    sheet.shade(PALE, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK, "p": PALE})
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "c": fur}, at=(4, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
