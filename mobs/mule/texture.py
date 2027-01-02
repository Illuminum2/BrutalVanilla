"""The mule's texture, painted by rules in model space (docs/mobs/texturing.md). Started from the
horse's texture script (mob/horse).

Ramps: red_deer_coat (its 5 darkest shades) for the dark reddish brown (bay-brown) coat, the mane
and tail darker and the lower legs darkening towards the hooves; bear_muzzle (4) for the pale tan
"mealy" points: the front of the muzzle, a ring under and before the eye, the belly and the inside
of the ears; badger_dark (4) for the hooves, the eyes, the nostrils and the ear tips. Tops lighter,
bottoms and backs darker; over everything calm clumps of three neighbouring shades.

Coats (COATS): dark, near-black from boar_bristle with the same pale tan points; red, chestnut
from lynx_fur_red, the mane and tail the body's colour; grey, from lynx_fur_grey, the points its
palest greys.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

SEED = 112          # picked over every form and coat for the smallest one-colour patches
DARK = ramp("badger_dark")[:4]
# Per coat: the coat's ramp, its base step, the hair's base step, the ramp of the pale points and
# their base step.
COATS = {
    None: (ramp("red_deer_coat")[:5], 1.8, 0.9, ramp("bear_muzzle")[:4], 2.0),
    "dark": (ramp("boar_bristle")[:5], 1.6, 0.6, ramp("bear_muzzle")[:4], 1.6),
    "red": (ramp("lynx_fur_red")[:6], 2.1, 2.0, ramp("bear_muzzle")[:4], 2.4),
    "grey": (ramp("lynx_fur_grey")[:7], 3.1, 2.4, ramp("lynx_fur_grey")[3:7], 2.0),
}

HOOF_TOP = 1.6     # the hoof: the lowest row and a half of each shin
LEG_DARK = 0.42    # below this share of the back's height the legs darken towards the hooves

# Skull side (east face, 7 wide: the front is the right-hand column), at (3, 1): the eye 2 wide, dark
# with a lighter back corner, 1 below the skull's top and 2 behind its front (the face grid), a pale
# ring before and under it.
EYE = """
    d2 d0 p1
    p1 p1 p1
"""
SHUT = """
    l0 l0 p1
    p1 p1 p1
"""
# Muzzle front, its top 4 rows (the foal's muzzle is 4 high, the adult's 5), top row first: one nostril on each side, a slit 2 tall in the outer
# column, dark at its bottom; no lip marks (four dots read as a face, note 5).
NOSE = """
    .. .. .. ..
    d3 .. .. d3
    d1 .. .. d1
    .. .. .. ..
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation, for every part. No shade where boxes meet: the neck slides out of the chest to graze and the shins
    turn, and either would show it as a painted line."""
    return (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2 - (p.nz > 0.5) * 0.5


def clumps(p, size=2.6):
    """-1, 0 or 1 per texel: calm clumps of 2 to 6 texels with uneven edges, running on from box to box."""
    at = np.stack([p.x, p.y, p.z]) / size
    cell, best, tone = np.floor(at), np.full(len(p), np.inf), np.zeros(len(p))
    for step in np.ndindex(3, 3, 3):
        near = cell + np.array(step)[:, None] - 1
        place = near + np.stack([hash_noise(SEED + axis, *near) for axis in range(3)])
        distance = ((at - place) ** 2).sum(axis=0)
        closer = distance < best
        best = np.where(closer, distance, best)
        tone = np.where(closer, np.floor(hash_noise(SEED + 3, *near) * 3) - 1, tone)
    return tone


def clumped(rule, top, low=-1, size=2.6):
    """The rule on whole steps, at most `top`, moved up or down a step in clumps."""
    return lambda p: np.clip(np.clip(np.round(rule(p)), 1, top) + np.maximum(clumps(p, size), low), 0, top)


def rules(top, base, hair_base, pale_base):
    """The coat, hair and pale-points rules for one form (its back's height `top`) and coat."""
    leg_dark = LEG_DARK * top

    def coat_rule(p):
        """Darker towards the belly and down the legs to near black above the hooves."""
        height = np.where(starts(p, "neck", "skull"), 0.9 * top, p.y)    # neck and head one tone
        b = base + light(p) * 0.8 + np.clip((height - 0.75 * top) / (0.4 * top), -0.5, 0.4)
        return b - np.clip((leg_dark - p.y) / 5, 0, 1.6)

    def hair(p):
        """Mane and tail: lighter on top, in small clumps."""
        return hair_base + light(p) * 0.6

    def pale(p):
        """The mealy points: the front half of the muzzle and the belly (chest's and rump's undersides)."""
        muzzle = starts(p, "muzzle")
        if muzzle.any():
            z = p.z[muzzle]
            muzzle &= p.z < (z.min() + z.max()) / 2
        belly = starts(p, "chest", "rump") & (p.ny < -0.5)
        return np.where(muzzle, pale_base + light(p) * 0.6, np.where(belly, pale_base - 1, np.nan))

    return coat_rule, hair, pale


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.5, np.nan)


def ear_tip(p):
    """The ear's dark tip: its top row and the end."""
    return np.where((p.fy < 1) & (np.abs(p.ny) < 0.5) | (p.ny > 0.5), 1.0 + (p.ny > 0.5), np.nan)


def inner_ear(p):
    """The ear's front pale inside a coat rim on its outer side."""
    outer = p.fx == np.where(p.x > 0, 0, p.fw - 1)
    return np.where((p.nz < -0.5) & ~outer & (p.fy >= 1), 1.0 + (p.fy < p.fh - 2), np.nan)


def paint(model, blink=False, form=None, coat=None):
    fur, base, hair_base, pale_ramp, pale_base = COATS[coat]
    sheet = Sheet(model.read())
    texels = sheet.texels
    coat_rule, hair, pale = rules(float(np.round(texels.y[texels.cube == "chest"].max())), base, hair_base, pale_base)
    cubes = sorted(set(texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    sheet.shade(fur, clumped(coat_rule, top=len(fur) - 1))
    sheet.shade(fur, clumped(hair, top=int(np.floor(hair_base + 1.6)), size=1.8), cubes=["mane", "forelock"] + pick("tail"))
    sheet.shade(pale_ramp, clumped(pale, top=3, size=1.8), cubes=pick("muzzle", "chest", "rump"))
    sheet.shade(pale_ramp, inner_ear, cubes=pick("ear"))
    sheet.shade(DARK, ear_tip, cubes=pick("ear"))
    sheet.shade(DARK, hoof, cubes=pick("front_shin", "hind_shin"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    # The eye 2 behind the skull's front, whatever the skull's length.
    eye = int(texels.fw[(texels.cube == "skull") & (texels.face == "east")][0]) - 4
    lid = [fur[max(0, int(np.round(base)) - 1)]]    # a step darker than the coat round the eye
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "l": lid, "p": pale_ramp}, at=(eye, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
