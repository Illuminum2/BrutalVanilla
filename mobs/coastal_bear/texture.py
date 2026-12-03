"""The coastal bear's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, a step lighter than the forest
bear's (behaviour.md: a warm mid-brown, lighter than the forest bear); bear_muzzle (5 shades)
for the snout. The fur is short and sleek: smaller, fainter clumps than the forest bear's and
a light sheen along the back. Light from the top left; tops lighter, bottoms and backs darker;
darker towards the belly and the paws; one shade darker where boxes meet. Claws are painted
on the front paws (blocky rule, PR #72), horn-brown from bear_muzzle.

The dark coat squeezes the same rule into bear_fur's darker half (chocolate body, near-black
legs). The old form adds, as the card says, a grey muzzle (eagle_white), grey hairs round the
eyes, three healed scars a texel wide (a cheek slash, two over the left shoulder) and a
patchier coat: clumps of thin darker and of faded lighter fur.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
MUZZLE = ramp("bear_muzzle")
GREY = ramp("eagle_white")      # the old form's grey muzzle and hairs (its 2 darkest shades)

# Face of the skull, from the model stage's grid: eyes 2x2 at rows 2-3 (y 18-17), columns
# 1-2 and 7-8, under a darker brow (note 2: more detailed eyes). The glint sits top left on
# both eyes, towards the light, so the two are painted alike, not mirrored.
EYE = """
    a2 a2
    b4 a0
    a0 a0
"""
BROW = """
    a2 a2
    a3 a3
    a1 a1
"""
EYES_AT = ((1, 1), (7, 1))
# Snout front, 6 x 5: a broad nose on the top two rows, the mouth line below.
NOSE = """
    .. a0 a0 a0 a0 ..
    .. a1 a0 a0 a1 ..
    .. .. .. .. .. ..
    .. .. a1 a1 .. ..
    .. .. .. .. .. ..
"""
# Inner ear (front face of each ear, 2 x 2): darker.
EAR = """
    a2 a2
    a1 a2
"""
# Claws: three horn-brown tips on the lowest row of each front paw's front face (6 wide),
# against the near-black paw.
CLAWS = """
    .. b1 .. b1 .. b1
"""


def coat_rule(p):
    """The fur everywhere: orientation, height, joints."""
    base = 3.8
    base += (p.ny > 0.5) * 0.6                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.5               # sides a half step down
    base -= (p.nz > 0.5) * 1.0                       # backs (faces looking back)
    base += (p.y - 15) / 10                          # lighter towards the back, darker towards belly and paws
    legs = np.char.find(p.cube.astype(str), "leg") >= 0
    base -= legs * (10 - p.y) / 10 * 1.6             # legs darken downwards from the body's shade
    base -= (p.y < 2.5) * legs * 0.6                 # paws darker still
    base += (p.ny < -0.5) * legs * 2.5               # soles: keep them off the ramp's dark end, not flat
    base -= (p.joint < 1) & ~(legs & (p.y > 9))      # occlusion where boxes meet, not on the legs' top rows
    base -= np.isin(p.cube, ["belly"]) * 0.5         # the belly in its own shadow
    base += ((p.ny > 0.5) & (p.y > 22)) * 0.3        # a sheen along the back and shoulders: sleek fur
    return base


def snout(p):
    return 2.2 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)


def dark(rule):
    """The dark coat: the rule's range (about 0.5..6) squeezed into bear_fur's steps 0..2."""
    return lambda p: rule(p) * 0.45


def scars(p):
    """The old form's scars: a slash down the right cheek and two over the left shoulder."""
    cheek = (p.cube == "skull") & (p.x > 4.9) & (np.abs(p.y - (0.8 * (p.z + 21) + 13)) < 0.5) & (p.z < -15)
    shoulder = (p.cube == "chest") & (p.x < -8.9) & (p.z > -12) & (p.z < -4) & (p.y > 14)
    shoulder &= (np.abs(p.y - 0.6 * p.z - 24.2) < 0.5) | (np.abs(p.y - 0.6 * p.z - 21.7) < 0.5)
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
    """Paint a texture: the main coat or `coat` ("dark"), of the main model or the old form;
    with blink=True the same with the eyes shut."""
    fur = dark(coat_rule) if coat == "dark" else coat_rule
    muzzle = (lambda p: snout(p) - 1.2) if coat == "dark" else snout
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(fur, shift=1.2, scale=2.5, speckle=0.04, seed=7))
    if old:
        sheet.shade(FUR, patches(fur), where=lambda p: np.char.find(p.cube.astype(str), "leg") < 0)
    sheet.shade(MUZZLE, break_up(muzzle, shift=0.8, scale=2.0, speckle=0.03, seed=13), cubes="snout")
    if old:
        sheet.shade(GREY, lambda p: np.clip(np.floor(1 + (p.ny > 0.5) - (p.ny < -0.5) + p.grain(seed=44) - 1), 0, 1),
                    cubes="snout")
        sheet.shade(GREY, 1, where=lambda p: (p.cube == "skull") & (p.y < 19.5) & (p.grain(seed=43) < 0.35))
        sheet.shade(MUZZLE, 3, where=scars)
    sheet.feature("snout", "north", NOSE, {"a": FUR})
    for at in EYES_AT:
        sheet.feature("skull", "north", BROW if blink else EYE, {"a": FUR, "b": MUZZLE}, at=at)
    sheet.feature("ear_right", "north", EAR, {"a": FUR}, mirror=True)
    sheet.feature("front_leg_right", "north", CLAWS, {"b": MUZZLE}, at=(0, 11), mirror=True)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
