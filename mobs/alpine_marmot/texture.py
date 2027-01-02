"""The marmot's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: marmot_fur (8 shades, 0 dark .. 7 light) for the grizzled coat, the dark cap, the paws,
the tail's tip, the eyes and the nose; bear_muzzle (5 shades) for the pale muzzle and cheeks
and the tawny belly. Light from the top left; tops lighter, bottoms and backs darker; the
back lighter than the flanks; one shade darker where boxes meet; clumped grizzled tips,
different on the two sides. The tail darkens to a near-black tip at the back.

Coats: pale and dark shift the coat to the ramp's light or dark half; autumn is painted as the
main coat, its wider belly (coat_autumn_belly) by the same rules.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("marmot_fur")
PALE = ramp("bear_muzzle")

# Muzzle front, 2 x 2: the dark nose on the top row, the pale chin below.
NOSE = """
    f1 f1
    m3 m3
"""


def clumped(rule, scale=1.6, seed=13, share=0.32):
    """The rule in calm clumps of fur two to six texels across: on every face a shade lighter on `share` of its
    texels, a shade darker on as many, no dither; the rule's own steps get a wavy border."""
    def painted(p):
        value, clump = rule(p) + np.zeros(len(p.x)), p.noise(scale, seed)
        value = np.floor(value + 0.5 + 0.8 * (p.noise(2.5, seed + 9) - 0.5))
        for cube, face in set(zip(p.cube, p.face)):
            on = (p.cube == cube) & (p.face == face)
            low, high = np.quantile(clump[on], [share, 1 - share])
            value[on] += (clump[on] > high) * 1.0 - (clump[on] < low)
        return value
    return painted


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def main_coat(p):
    """The fur everywhere: light from above, the back paler with grizzled tips, the dark cap on the head, dark paws."""
    head = is_(p, "skull") | is_(p, "ear")
    legs = is_(p, "leg")
    v = 3.9 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.6 - (np.abs(p.nx) > 0.5) * 0.2
    v = v - (p.nz > 0.5) * np.where(head, 0.0, 0.5)
    v = v + (p.y - 4) / 4                            # lighter along the back, darker to the belly
    v = v - (legs & (p.y < 1)) * 0.9                 # paws dark, as on the animal; above them the flank's colour
    v = v - (head & (p.ny > 0.5)) * 2.0 - is_(p, "ear") * 1.0      # the dark crown and ears
    return v


def belly(p):
    """The tawny underside: the pale ramp's darker half, in shadow."""
    return 1.0 - (p.ny < -0.5) * 0.6


def underside(p):
    """The bellies' bottoms, and the chest between the forelegs, seen when it stands up."""
    return (p.ny < -0.5) | (p.nz < -0.5) & (np.abs(p.x) < 2) & (p.y < 4)


def muzzle(p):
    return 3.0 + (p.ny > 0.5) * 0.3 - (p.ny < -0.5) * 1.5 - (np.abs(p.nx) > 0.5) * 0.4


def eyes(p):
    """The eye texel on each side, and its corner on the skull's front."""
    return is_(p, "skull") & (p.y > 6) & (p.y < 7) & (p.z < -4) & ((np.abs(p.nx) > 0.5) | (p.nz < -0.5) & (np.abs(p.x) > 1))


def pale(p):
    """Paler, greyer-blond coat for high slopes near the snow: the ramp's light half, less contrast."""
    return main_coat(p) * 0.6 + 2.6


def dark(p):
    """Dark chocolate-brown coat: the ramp's dark half, the grizzled tips kept."""
    return main_coat(p) * 0.8 - 0.9


COATS = {"pale": pale, "dark": dark}
BELLY_SHIFT = {"pale": 1.5, "dark": -0.5}
LID = {"pale": 4, "dark": 1}       # the shut lid, a step darker than the coat round the eye


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    fur = COATS.get(coat, main_coat)
    sheet.shade(FUR, clumped(fur))
    shift = BELLY_SHIFT.get(coat, 0)
    sheet.shade(PALE, clumped(lambda p: belly(p) + shift), cubes=["torso", "belly"], where=underside)
    sheet.shade(FUR, clumped(lambda p: fur(p) - np.clip(p.z - 5, 0, 2) * 1.2), cubes="tail")
    sheet.shade(PALE, muzzle, cubes="muzzle")
    sheet.feature("muzzle", "north", NOSE, {"f": FUR, "m": PALE})
    sheet.shade(FUR, lambda p: LID.get(coat, 2) if blink else (p.nz < -0.5) * 2.0, where=eyes)
    sheet.match_flush()                 # legs' outer sides lie in the body's sides, the belly's bottom in the torso's: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
