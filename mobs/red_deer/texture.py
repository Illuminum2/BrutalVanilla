"""The red deer's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: red_deer_coat (7 shades) for the coat, boar_bristle (7) for the stag's mane, hooves, eyes and
nose, bear_muzzle (5) for the rump patch, inner ears and chin, boar_bristle and boar_tusk (4) for the
antlers: brown-grey, darker at the skull, with pale tips.
Red-brown body with a paler belly, darker on the lower legs, a greyer face, the dark mane painted on the
lower half of the neck, and a pale buff rump patch edged in dark, as on the real animal. Tops lighter, bottoms and
backs darker. The coat lies in calm clumps of three neighbouring tones that run on across the seams.

Forms: the female's coat a little paler and without the stag's mane; the old stag's coat darker,
his mane darker and further up the neck. Coat highland: greyer (bear_fur) and shaggier, with more
variation, in every model, the mane a row further up the neck's sides. Coat winter: the
grey-brown winter coat (boar_bristle, its lighter six steps), thick and clumped, in every model; the
stag's mane darker and a row further up the neck's sides (the hind has none, as in life), and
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

# Per form: coat shift (steps), mane shift, and how far up the neck's sides the mane reaches (rows from
# the throat; 0: no mane).
FORMS = {None: (0.0, 0.0, 3), "female": (0.3, 0.0, 0), "old": (-0.4, -0.6, 4)}
# Per coat: coat ramp, extra coat shift, how many rows further up the neck's sides the mane reaches (the highland
# deer's longer mane, painted: note 33), the mane's extra shift, and the rump patch's border (its ramp, None for the
# coat's own, and its step).
COATS = {None: (COAT, 0.0, 0, 0.0, (None, 1.4)),
         "highland": (GREY, 0.2, 1, 0.0, (None, 1.4)),
         "winter": (WINTER, 0.6, 1, -0.7, (DARK, 2.0))}

SPREAD = 0.8     # how far the clumps stray from the coat's own tone
HOOF_TOP = 1.6

# Skull side (east face; the front is the right-hand column), at (4, 1): the eye 2 wide, dark with a
# lighter back corner, and the dark preorbital gland a row lower in front of it.
EYE = """
    d1 d0 ..
    .. .. d2
"""
SHUT = """
    {lid} {lid} ..
    .. .. d2
"""
# Muzzle front, 4 x 3: the dark nose pad with nostrils; the pale chin is on the jaw.
NOSE = """
    .. .. .. ..
    d1 d0 d0 d1
    .. d2 d2 ..
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation, for every part."""
    return (p.ny > 0.5) * 0.7 - (p.ny < -0.5) * 0.9 - (p.nz > 0.5) * 0.4


def clumps(rule, spread=0.65, scale=1.7, seed=0):
    """A rule for Sheet.shade that paints `rule` in calm clumps: about half of the texels at its own step, the rest a
    step lighter or darker in patches some texels across, uneven and without single dots."""
    def clumped(p):
        value = np.asarray(rule(p), dtype=np.float64)
        return np.floor(value + 0.5 + np.clip((p.noise(scale, seed) - 0.5) / 0.17 * spread, -1, 1))
    return clumped


def coat_rule(p, lift=0.0):
    """Fur: darker towards the belly and down the legs, a greyer, darker face."""
    base = 2.8 + lift + light(p) + np.clip((p.y - 16) / 10, -0.6, 0.4)
    base -= starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin") * np.clip((11 - p.y) / 9, 0, 1) * 1.0   # stockings
    base -= starts(p, "skull", "muzzle", "jaw") * 0.6
    return np.clip(base, 0.7, 4.6)


def belly(p):
    """The paler belly under chest and rump, with a ragged edge."""
    under = (p.ny < -0.5) & (np.abs(p.x) < 2.4 + 1.6 * (p.noise(1.7, 7) - 0.5))
    return np.where(under, 0.9, np.nan)


def mane_area(p, reach):
    """The neck's underside and the `reach` rows of its sides next to it, with a ragged upper edge; nothing on the
    body, which the neck moves over (notes 29-33)."""
    side = (np.abs(p.nx) > 0.5) & (p.fh - p.fy <= reach + 2.2 * (p.noise(1.7, 9) - 0.5))
    return (p.cube == "neck") & (reach > 0) & ((p.ny < -0.5) | (p.nz < -0.5) | side)


def mane(p, lift=0.0):
    """The stag's neck mane: dark grey-brown."""
    return np.clip(1.9 + lift + (np.abs(p.nx) > 0.5) * 0.4, 0.4, 3.0)


def rump_patch(p):
    """The pale patch high on the rump's back, wrapping over the rear of its top (note 6)."""
    rear = (p.nz > 0.5) & (p.y > 16)
    top = (p.ny > 0.5) & (p.z > 8.6 + 1.4 * (p.noise(1.7, 11) - 0.5))
    return np.where((rear | top) & (np.abs(p.x) < 3), 1.0 + top * 0.3, np.nan)


def patch_border(p, step=1.4):
    around = (p.nz > 0.5) & (p.y > 15 + (p.noise(1.7, 12) - 0.5)) | (p.ny > 0.5) & (p.z > 7.6)
    return np.where(around & np.isnan(rump_patch(p)), step, np.nan)


def tail(p):
    return 0.9 + light(p) * 0.4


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
    """The ear's pale front face inside a rim of coat."""
    front = p.nz < -0.5
    rim = (p.fx == 0) | (p.fx == p.fw - 1) | (p.fy == 0)
    return np.where(front & ~rim, 0.6, np.nan)


def ear_tip(p):
    return np.where((p.fy == 0) & (p.ny > -0.5), 1.0, np.nan)


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    lift, mane_lift, reach = FORMS[form]
    fur, coat_lift, longer, mane_shift, (border, border_step) = COATS[coat]
    lift += coat_lift
    mane_lift += mane_shift
    reach += longer * (reach > 0)
    sheet.shade(fur, clumps(lambda p: coat_rule(p, lift), spread=SPREAD))
    sheet.shade(PALE, clumps(belly, spread=0.9), cubes=["chest", "rump"])
    dark_mane = clumps(lambda p: mane(p, mane_lift), spread=0.8)
    sheet.shade(DARK, lambda p: np.where(mane_area(p, reach), dark_mane(p), np.nan), cubes="neck")
    sheet.shade(border or fur, lambda p: patch_border(p, border_step), cubes="rump")
    sheet.shade(PALE, clumps(rump_patch, spread=0.4), cubes="rump")
    sheet.shade(PALE, clumps(tail, spread=0.4), cubes="tail")
    antlers = pick("beam", "brow", "bez", "trez", "crown")
    sheet.shade(ANTLER, break_up(antler, shift=0.5, speckle=0.03), cubes=antlers)
    sheet.shade(BONE, break_up(antler_tip, shift=0.3, speckle=0.0), cubes=antlers)
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=pick("front_leg", "hind_leg", "front_shin", "hind_shin"))
    sheet.shade(fur, ear_tip, cubes=pick("ear"))
    sheet.shade(PALE, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.shade(PALE, lambda p: np.where(p.ny > 0.5, np.nan, 1.0), cubes="jaw", faces=["north", "down"])
    lid = f"c{max(0, round(3.0 + lift - 1.6))}"    # darker than the coat round the eye
    sheet.feature("skull", "east", SHUT.format(lid=lid) if blink else EYE, {"d": DARK, "c": fur}, at=(4, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
