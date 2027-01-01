"""The horse's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: red_deer_coat (6 shades) for the chestnut coat, its mane and tail a step darker and
clumped; badger_dark (4) for the hooves, the eyes, the nostrils and lips and the inner ears. Tops lighter, bottoms and
backs darker; over everything calm clumps of three neighbouring shades. No markings: vanilla's blaze and socks are the game's
overlay layer (behaviour.md).
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

SEED = 840          # picked over every form and coat for the smallest one-colour patches
COAT = ramp("red_deer_coat")[:6]
COAT_LIFT = -0.8  # the deep chestnut, a step darker (note 11, option C)
# Per coat: body ramp, its lift, the mane's and tail's ramp and their base step, the ramp of the
# dark points (lower legs) or None, and dapples on the flanks. All existing ramps.
COATS = {
    None: (COAT, COAT_LIFT, COAT, 1.6 + COAT_LIFT, None, False),
    "white": (ramp("badger_white"), -0.6, ramp("badger_white"), 2.6, None, False),
    "pale": (ramp("sand_cat_fur")[1:7], -0.2, ramp("squirrel_cream"), 2.2, None, False),
    "bay": (ramp("bear_fur")[1:7], -0.6, ramp("skunk_black"), 1.8, ramp("skunk_black"), False),
    "dark": (ramp("squirrel_dark"), -1.4, ramp("skunk_black"), 1.4, None, False),
    "grey": (ramp("lynx_fur_grey")[2:7], -1.4, ramp("badger_white"), 2.2, ramp("lynx_fur_grey")[:4], True),
}
DARK = ramp("badger_dark")[:4]

HOOF_TOP = 1.6   # the hoof: the lowest row and a half of each shin

# Skull side (east face, 7 wide: the front is the right-hand column), at (3, 1): the eye 2 wide, dark
# with a lighter back corner, 1 below the skull's top and 2 behind its front (the face grid).
EYE = """
    d2 d0
"""
SHUT = """
    l0 l0
"""
# Muzzle front, 4 wide x 5 high, top row first: the nostrils on the top corners, the dark lips at the
# bottom corners only (a full line reads as a bar).
NOSE = """
    .. .. .. ..
    d0 .. .. d0
    .. .. .. ..
    .. .. .. ..
    d2 .. .. d2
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


def coat_rule(p, lift=COAT_LIFT):
    """The coat: darker towards the belly (the neck one tone, for the same reason; the upper legs the
    breast's, which they swing past), the face a little darker."""
    height = np.select([starts(p, "neck"), starts(p, "front_leg", "hind_leg") & (p.y > 8)], [22, 19], p.y)
    base = 3.4 + lift + light(p) * 0.8 + np.clip((height - 18) / 12, -0.4, 0.3)   # a calm, glossy coat (note 9)
    return base - starts(p, "muzzle") * (0.5 + (p.z < -22) * 0.6)   # darker towards the nose, no bare block (note 10)


def hair(p, base=1.6 + COAT_LIFT):
    """Mane and tail: their own step (on the chestnut a step darker than the coat), lighter on top,
    in small clumps."""
    return base + light(p) * 0.7


def points(p):
    """Dark lower legs (the bay's black points, the grey's darker legs), above the hooves."""
    edge = 6 + 1.5 * clumps(p)      # uneven, not a line at the joint
    return np.where((p.y < edge) & (p.y >= HOOF_TOP), 1.6 + light(p) * 0.5, np.nan)


def dapples(p, lift):
    """The dapple grey's lighter rings on the flanks and quarters: a step up in clumps of the noise, over the coat's own."""
    side = (np.abs(p.nx) > 0.5) & (p.y > 15)
    return np.where(side & (p.noise(2.5, 7) > 0.6), np.clip(np.round(coat_rule(p, lift)) + clumps(p, 2.0) + 1, 1, 4), np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.5, np.nan)


def forelock(p, base):
    """The forelock's end, hair falling between the ears onto the forehead."""
    middle = (np.abs(p.fx - (p.fw - 1) / 2) < 1) & (p.ny > 0.5)
    return np.where(middle & (p.fy < 4), base, np.nan)


def inner_ear(p):
    """The ear's front face inside a coat rim."""
    front = p.nz < -0.5
    rim = (p.fx == 0) | (p.fx == p.fw - 1) | (p.fy == 0)
    return np.where(front & ~rim, 1.0, np.nan)


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, lift, mane, mane_base, dark_points, dappled = COATS[coat]
    top = len(fur) - 1
    sheet.shade(fur, clumped(lambda p: np.minimum(coat_rule(p, lift), top - 1), top=top))
    if dappled:
        sheet.shade(fur, lambda p: dapples(p, lift), cubes=["chest", "rump", "neck"])
    if dark_points is not None:
        sheet.shade(dark_points, clumped(points, top=3), cubes=pick("front_leg", "hind_leg", "front_shin", "hind_shin"))
    hair_top = int(min(len(mane) - 1, mane_base + 1.8))
    sheet.shade(mane, clumped(lambda p: hair(p, mane_base), top=hair_top, size=1.8),
                cubes=["mane", "forelock", "tail", "tail_end"])
    sheet.shade(mane, lambda p: forelock(p, np.round(mane_base + 0.5)), cubes=["skull"])
    sheet.shade(DARK, hoof, cubes=pick("front_shin", "hind_shin"))
    sheet.shade(DARK, inner_ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    # The shut lid: a step darker than the coat round the eye.
    lid = [fur[max(0, int(np.round(3.4 + lift)) - 1)]]
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "l": lid}, at=(3, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
