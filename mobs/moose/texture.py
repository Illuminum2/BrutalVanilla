"""The moose's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: bear_fur (7 shades) for the coat, panda_brown (4) for hooves, nose and eyes, bear_muzzle (5)
for antlers and inner ears. Dark brown body, darker belly, paler lower legs and muzzle, as on the
real animal. Tops lighter, bottoms and backs darker, in calm clumps of three neighbouring
tones that run on across the seams.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
PALE = ramp("bear_muzzle")
BRISTLE = ramp("boar_bristle")   # greyer and darker: the winter and dark coats

# Per coat: its ramp and how many steps lighter or darker it is; a form's own step on top.
COATS = {None: (FUR, 0.0), "winter": (BRISTLE, 2.5), "dark": (BRISTLE, -0.4)}
FORM_STEP = {None: 0.0, "female": 0.6, "old": 0.0}

HOOF_TOP = 2
SPREAD = 0.75            # how far the clumps stray from the coat's own tone
GREY_BACK = -21.5        # the old bull's grey face ends about here, before the poll
EYE_LEVEL = 2.3          # the shade the summer coat has beside the eye
STOCKING_TOP = 14.0        # clear of the knee (10) and the hock (11), so both sides of a joint have one tone
# Skull front, the outer column beside the muzzle, rows 0 to 3 (y 31 to 28): the eye's front edge,
# paler fur above and below it (note 3). The eye itself is on the skull's side (EYE_SIDE).
# p paler fur, l the lid, s its lash line: shades of the face's own coat (eye_fur).
EYE = """
    p0
    d0
    d1
    p0
"""
# Skull side (east; mirrored onto west), its two front columns (fx 6, 7), rows 0 to 3: the eye 2 x 2
# at head-local y 29..31 (face grid in build.py) with a light catchlight at its front top, pale fur
# above and below (note 15: placed by face rows, as the head's tilt moves the side's rows in model space).
EYE_SIDE = """
    p0 p0
    d0 c3
    d0 d0
    p0 p0
"""
SHUT_SIDE = """
    p0 p0
    l0 l0
    s0 s0
    p0 p0
"""
SHUT = """
    p0
    l0
    s0
    p0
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
    """Orientation, for every part."""
    top = (p.ny > 0.5) & ~starts(p, "front_leg", "hind_leg")     # the legs' tops lie against the body's side
    return top * 0.8 - (p.ny < -0.5) * 1.0 - (p.nz > 0.5) * 0.4


def clumps(rule, spread=0.65, scale=1.7, seed=0):
    """A rule for Sheet.shade that paints `rule` in calm clumps: about half of the texels at its own step, the rest a
    step lighter or darker in patches some texels across, uneven and without single dots."""
    def clumped(p):
        value = np.asarray(rule(p), dtype=np.float64)
        return np.floor(value + 0.5 + np.clip((p.noise(scale, seed) - 0.5) / 0.17 * spread, -1, 1))
    return clumped


def fur_shade(p):
    """Fur: darker towards the belly, the hump lighter, the muzzle paler."""
    base = 1.9 + light(p) + np.clip((p.y - 25) / 10, -0.7, 0.7)
    base += starts(p, "muzzle") * 0.6
    base += starts(p, "bell") * 0.5                  # it hangs low, yet in the throat's own tones
    return np.clip(base, 0.7, 5.2)


def antler(p):
    """Bone: tips palest, the base at the skull darker."""
    base = 2.1 + light(p) * 0.8 + starts(p, "tine", "brow_tine") * 0.7
    base -= starts(p, "beam") * 0.6
    return np.clip(base, 0.6, 3.6)


def stocking(p):
    """The pale lower legs (the coat ramp's light end), from the hoof up over the hock and the knee, with a
    ragged top edge."""
    top = STOCKING_TOP + (p.noise(1.7, 9) - 0.5) * 3
    return np.where((p.y >= HOOF_TOP) & (p.y < top), 4.5 + light(p) * 0.4 + np.clip((top - p.y) / 8, 0, 0.8), np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 1.2 + light(p) * 0.6, np.nan)


def inner_ear(p):
    """The ear's front face inside its dark rim (note 11): pale, palest towards the tip."""
    inside = (p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0) & (p.fy < p.fh - 1)
    return np.where(inside, 2.2 + (p.fh - 1 - p.fy) / p.fh * 1.4, np.nan)


def grey_face(p):
    """The old bull's face: grey, palest at the muzzle, running out in a ragged edge towards the poll."""
    grey = np.clip(fur_shade(p) + 1.6 + starts(p, "muzzle") * 0.4, 1.0, 5.4)
    return np.where(p.z < GREY_BACK + (p.noise(1.7, 5) - 0.5) * 5, grey, np.nan)


def eye_fur(ramp, level):
    """The template letters of the fur round the eye and of the shut lid, from the face's own ramp."""
    pick = lambda step: [ramp[int(np.clip(round(level + step), 0, len(ramp) - 1))]]
    return {"p": pick(1.2), "l": pick(-1.0), "s": pick(-2.0)}


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, step = COATS[coat]
    step += FORM_STEP[form]
    sheet.shade(fur, clumps(lambda p: np.clip(fur_shade(p) + step, 0.7, 5.4), spread=SPREAD))
    if form == "old":
        sheet.shade(BRISTLE, clumps(grey_face, spread=SPREAD), cubes=["skull", "muzzle"])
    face = eye_fur(BRISTLE, EYE_LEVEL + 1.6) if form == "old" else eye_fur(fur, EYE_LEVEL + step)
    legs = pick("front_leg", "front_shin", "hind_leg", "hind_shin")
    antlers = pick("beam", "palm", "tine", "brow")       # the female has none
    if antlers:
        sheet.shade(PALE, clumps(antler), cubes=antlers)
    sheet.shade(fur, clumps(stocking), cubes=legs)
    sheet.shade(DARK, clumps(hoof, spread=0.4), cubes=legs)
    sheet.shade(PALE, clumps(inner_ear, spread=0.4), cubes=pick("ear"))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "c": PALE, **face}, at=(0, 0), mirror=True)
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, {"d": DARK, "c": PALE, **face}, at=(6, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
