"""The bear's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, bear_muzzle
(5 shades) for the snout. Light from the top left; tops lighter, bottoms
and backs darker; darker towards the belly and the paws; one shade darker
where boxes meet; clumped noise for the fur, different on the two sides (note 7).

The coastal coat (river mouths, salmon streams and shores; from the former coastal_bear) is
the same rule a step lighter and warmer on bear_fur, with short sleek fur: fainter clumps, a
light sheen along the back and shoulders, and horn-brown claws (bear_muzzle) painted on the front paws.

The dark coat (from the former coastal_bear) bends the same rule, clumps and all, towards
bear_fur's dark end with grain against flat areas: a near-black chocolate body and legs, rare
lighter tips on the back and shoulders, the muzzle a warm brown. The old form adds a grey muzzle
(eagle_white), grey hairs round the eyes, three healed scars a texel wide (a cheek slash, two
over the left shoulder) and a patchier coat: clumps of thin darker and of faded lighter fur.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
MUZZLE = ramp("bear_muzzle")
GREY = ramp("eagle_white")      # the old form's grey muzzle and hairs (its 2 darkest shades)

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")

# Face of the skull, from the model stage's grid: eyes at row 2 (y 14), columns 1 and 6.
EYE = """
    a0
"""
LID = """
    c0
"""
LID_SHADE = {None: 1, "coastal": 2, "dark": 1}   # per coat, a step under the fur round the eye (dark has none left)
# Snout front, 4 x 4: the nose on the top two rows, the mouth below it darker.
NOSE = """
    .. a0 a0 ..
    .. a1 a1 ..
    .. .. .. ..
    .. .. .. ..
"""
# Inner ear (front face of each ear, 2 x 2): darker.
EAR = """
    a2 a2
    a1 a2
"""
# The coastal coat's claws: three horn-brown tips on the lowest row of each front paw's front face (6 wide).
CLAWS = """
    .. b1 .. b1 .. b1
"""
COASTAL_LIGHTER = 0.8    # shades lighter than the main coat: the warm mid-brown of the coastal bears
SLEEK = 2.4              # the spread of the short coastal fur's clumps, calmer than the main coat's


BACK = 19                # the rump's top: the shoulders above it stay in the back's own shade


def mottled(rule, spread=2.5, scale=2.2, speckle=0.06, seed=5):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    plain faces so get no patch of one colour, and no fine noise either."""
    def painted(p):
        at = np.stack([p.x, p.y, p.z]) / scale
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


def fur(p, coastal=False):
    """The fur everywhere: orientation, height, joints, clumped noise; with coastal=True the
    coastal coat's lighter, sleeker fur."""
    base = 3.0 + coastal * COASTAL_LIGHTER
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.5               # sides a half step down
    base -= (p.nz > 0.5) * 1.0                       # backs (faces looking back)
    base += (np.minimum(p.y, BACK) - 13) / 9         # lighter towards the back, darker towards belly and paws
    legs = np.char.find(p.cube.astype(str), "leg") >= 0
    # Legs darken gradually downwards (note 8); their upper half keeps the flank's shade, which it crosses in a climb.
    base += legs * (-0.25 - (np.minimum(p.y, BACK) - 13) / 9 - np.clip(6 - p.y, 0, None) / 6 * 0.9)
    base -= (p.y < 2.5) * legs * 0.5                 # paws darker still
    base -= legs * (p.ny > 0.5) * 1.5                # their tops show only when it lies: the flank's shade
    base += legs * (p.noise(1.0, seed=11, mirror=False) - 0.5) * 1.4   # ragged band edges on the legs (note 9)
    back = np.isin(p.cube, ["chest", "rump"]) & (p.y > 9)     # the shoulders run on into the back: no dark line between them
    base -= (p.joint < 1) & ~(legs & (p.y > 8)) & ~back        # occlusion where boxes meet, but not on the legs' top rows
    base += coastal * ((p.ny > 0.5) & (p.y > 18)) * 0.3          # sleek fur: a sheen along the back
    return np.clip(base, 1.0, 4.8)                   # room above and below for the clumps


def snout(p):
    base = 2.0 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)
    return base


DARK_CURVE = 2.4     # the power that bends the main rule towards bear_fur's dark end
DARK_LIFT = 0.9      # keeps the darkest fur off one flat step 0
DARK_GRAIN = 0.9     # single-texel grain, in shades, so the near-black stays broken up


def dark(rule):
    """The dark coat: the main rule with the same clumps, bent towards bear_fur's dark end by a
    power curve, so most fur lies on steps 0..2 while the lighter steps stay for the rare
    highlights (back, shoulders, clump tips); a grain of single texels keeps the darkest areas
    from going flat (owner's note: the squeezed rule looked too uniform)."""
    def darkened(p):
        r = rule(p) + (p.grain(seed=51, mirror=False) - 0.5) * DARK_GRAIN
        return DARK_LIFT + (6 - DARK_LIFT) * (np.clip(r, 0, None) / 6) ** DARK_CURVE
    return darkened


def scars(p):
    """The old form's scars: a slash down the right cheek and two over the left shoulder."""
    cheek = (p.cube == "skull") & (p.x > 3.9) & (np.abs(p.y - (0.8 * (p.z + 17) + 11)) < 0.5) & (p.z < -12)
    shoulder = (p.cube == "chest") & (p.x < -6.9) & (p.z > -10) & (p.z < -3) & (p.y > 11)
    shoulder &= (np.abs(p.y - 0.6 * p.z - 19.5) < 0.5) | (np.abs(p.y - 0.6 * p.z - 17.3) < 0.5)
    return cheek | shoulder


def patches(rule):
    """The old form's patchier coat: clumps of thin, darker fur and of faded, lighter fur; NaN
    (left as painted) elsewhere."""
    def patched(p):
        thin = p.noise(2.2, seed=41) > 0.72
        faded = p.noise(2.2, seed=42) > 0.76
        return np.where(thin, rule(p) - 1.5, np.where(faded, rule(p) + 1, np.nan))
    return patched


def paint(model, blink=False, coat=None, old=False):
    """Paint a texture: the main coat or `coat` ("coastal", "dark"), of the main model or the old
    form; with blink=True the same with the eyes shut."""
    coastal = coat == "coastal"
    body = lambda p: fur(p, coastal)
    muzzle = snout
    if coat == "dark":
        body = dark(body)   # the muzzle keeps the main coat's warm brown
    sheet = Sheet(model.read())
    coated = mottled(body, spread=SLEEK) if coastal else mottled(body)
    sheet.shade(FUR, coated)
    sheet.shade(FUR, break_up(0.8, shift=1.0, speckle=0.08), cubes=list(LEGS), faces="down")   # soles: dark, not one flat colour
    if old:
        sheet.shade(FUR, patches(body), where=lambda p: (np.char.find(p.cube.astype(str), "leg") < 0)
                    )
    sheet.shade(MUZZLE, muzzle, cubes="snout")
    if old:
        sheet.shade(GREY, lambda p: np.clip(np.floor(1 + (p.ny > 0.5) - (p.ny < -0.5) + p.grain(seed=44) - 1), 0, 1),
                    cubes="snout")
        sheet.shade(GREY, 1, where=lambda p: (p.cube == "skull") & (p.y < 15.5) & (p.grain(seed=43) < 0.35))
        sheet.shade(MUZZLE, 3, where=scars)
    sheet.feature("snout", "north", NOSE, {"a": FUR})
    sheet.feature("skull", "north", LID if blink else EYE, {"a": FUR, "c": FUR[LID_SHADE[coat]:]}, at=(1, 2), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": FUR}, mirror=True)
    if coastal:
        sheet.feature("front_leg_right", "north", CLAWS, {"b": MUZZLE}, at=(0, 9), mirror=True)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
