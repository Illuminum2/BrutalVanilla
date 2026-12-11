"""The dromedary's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: camel_coat (7 shades, new) for the coat (lynx_cream for the pale coat, bear_fur for the dark); rhino_hide (7) for the bare grey skin of the foot
pads, the knee calluses and the chest pad; lynx_dark (4) for eyes, nostrils and the lip groove.
A sandy coat, darker towards the belly and on the throat's shaggy hair, the hump's top and the
muzzle and lower legs paler, as on the real animal; a darker tuft at the tail's end. Tops lighter,
bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("camel_coat")
SKIN = ramp("rhino_hide")
DARK = ramp("lynx_dark")
CREAM = ramp("lynx_cream")     # the pale coat: near-white cream
BROWN = ramp("bear_fur")       # the dark coat: dark brown

# Per coat: its ramp, a step on the coat rule (in camel_coat's 7 shades) and how the rule's 0..6
# maps onto the ramp (a 5-shade ramp takes 4/6 of it).
COATS = {None: (FUR, 0.0, 1.0), "pale": (CREAM, 0.6, 4 / 6), "dark": (BROWN, -0.6, 1.0)}

# Per form, from build.py's SHAPES: the chest pad's z range, the knee heights, the tail's tuft, the
# eye's place on the skull's side (its front two columns), the coat a step paler and woollier.
FORMS = {
    None: dict(pad_z=(-11, -3), knee={"front": 10, "hind": 11}, tuft=20, eye_at=(5, 0), step=0.0, wool=0.02),
    "young": dict(pad_z=(-7, -2), knee={"front": 6, "hind": 7}, tuft=14, eye_at=(3, 1), step=0.7, wool=0.03),
}

# Skull side (east; mirrored onto west), its two front columns (fx 5, 6), rows 0 to 3 (head-local
# y 41 to 38, the face grid in build.py): a heavy dark brow with the lashes, the eye 2 x 2 with a
# lighter back corner, paler fur under it.
EYE_SIDE = """
    f1 f1
    d0 d1
    d0 d0
    f5 f5
"""
SHUT_SIDE = """
    f1 f1
    f2 f2
    f1 f1
    f5 f5
"""
# Skull front, the outer column beside the muzzle, rows 0 to 3: the eye's front edge.
EYE = """
    f1
    d1
    d0
    f5
"""
SHUT = """
    f1
    f2
    f1
    f5
"""
# Muzzle front, 4 x 4, y 41 (top) to y 37: slit nostrils at the upper corners, the split upper
# lip's groove down the middle of the bottom row.
NOSE = """
    .. .. .. ..
    d2 .. .. d2
    d3 .. .. d3
    .. d2 d2 ..
"""
# The calf's eye (note 5: the adult's was too large on its 4-high skull): one texel at the
# skull's front corner, on the side's front column and the front's outer column, under a lighter brow.
CALF_EYE_SIDE = """
    .. f2
    .. d0
    .. f5
"""
CALF_SHUT_SIDE = """
    .. f2
    .. f2
    .. f5
"""
CALF_EYE = """
    f2
    d0
    f5
"""
CALF_SHUT = """
    f2
    f2
    f5
"""
# The calf's muzzle front, 2 x 3: only the lip groove at the bottom (note 7: no dark top row).
CALF_NOSE = """
    .. ..
    .. ..
    d3 d3
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat(p, f):
    """Fur: darker towards the belly and on the throat, the hump's top, muzzle and lower legs paler."""
    middle = 24 if f["tuft"] == 20 else 15
    base = 3.5 + light(p) + np.clip((p.y - middle) / 12, -0.8, 0.6)
    base += starts(p, "hump") * 0.3
    base += starts(p, "muzzle", "jaw") * 0.8
    base += starts(p, "front_shin", "hind_shin") * 0.7
    base -= starts(p, "neck") * (p.ny < -0.5) * 0.6          # the shaggy throat
    base -= starts(p, "tail") * (p.y < f["tuft"]) * 1.6        # the tail's tuft
    return np.clip(base, 0.4, 6.0)


def calm(rule, shift, scale, edge=0.35, speckle=0.01, seed=0):
    """break_up for the short, even coat (owner's gallery note: too speckled): the rule shifted by
    broad clumped noise and rounded, so each step is a solid soft area; only a band `edge` steps
    wide at each border is dithered, and a share `speckle` of single texels goes a step either way."""
    def broken(p):
        value = rule(p) + shift * (p.noise(scale, seed) - 0.5) + edge * (p.grain(seed) - 0.5)
        dots = p.grain(seed + 1)
        return np.floor(value + 0.5) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return broken


def pad(p):
    """The broad foot pad: bare grey skin, palest at its top edge."""
    return 2.2 + light(p) * 0.6


def callus(p, f):
    """Bare grey calluses on the front of the knees and under the chest, where it kneels."""
    front = starts(p, "front_leg", "front_shin")
    hind = starts(p, "hind_leg", "hind_shin")
    knee = np.where(front, f["knee"]["front"], f["knee"]["hind"])
    on_knee = (front | hind) & (p.nz < -0.5) & (np.abs(p.y - knee) < 1.5)
    on_chest = starts(p, "chest") & (p.ny < -0.5) & (p.z > f["pad_z"][0]) & (p.z < f["pad_z"][1]) & (np.abs(p.x) < 3)
    return np.where(on_knee | on_chest, 3.0 + light(p) * 0.5, np.nan)


def foot(p):
    """The calf's foot (no pad box): the shin's bottom row, bare grey skin."""
    return np.where(p.y < 1, 2.6 + light(p) * 0.5, np.nan)


def inner_ear(p):
    """The ear's front face inside its rim: darker."""
    inside = (p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0)
    return np.where(inside, 1.6, np.nan)


def paint(model, blink=False, form=None, coat_name=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur, step, span = COATS[coat_name]
    f = FORMS[form]
    step += f["step"]
    sheet.shade(fur, calm(lambda p: np.clip(coat(p, f) + step, 0.4, 6.0) * span, shift=0.7 * span, scale=6, speckle=f["wool"]))
    sheet.shade(SKIN, break_up(lambda p: callus(p, f), shift=0.6, speckle=0.0), cubes=pick("front_leg", "front_shin", "hind_leg", "hind_shin", "chest"))
    if pick("front_pad", "hind_pad"):
        sheet.shade(SKIN, break_up(pad, shift=0.5, speckle=0.02), cubes=pick("front_pad", "hind_pad"))
    else:
        sheet.shade(SKIN, break_up(foot, shift=0.4, speckle=0.0), cubes=pick("front_shin", "hind_shin"))
    sheet.shade(fur, break_up(lambda p: inner_ear(p) * span, shift=0.4 * span, speckle=0.0), cubes=pick("ear"))
    # The face's fur shades on the coat's own ramp: the 7-shade indices of the templates scaled.
    face = {"d": DARK, "f": fur if span == 1.0 else [fur[min(len(fur) - 1, round(i * span))] for i in range(7)]}
    sheet.feature("muzzle", "north", NOSE if form is None else CALF_NOSE, {"d": DARK})
    if form == "young":
        front, side = (CALF_SHUT, CALF_SHUT_SIDE) if blink else (CALF_EYE, CALF_EYE_SIDE)
    else:
        front, side = (SHUT, SHUT_SIDE) if blink else (EYE, EYE_SIDE)
    sheet.feature("skull", "north", front, face, at=(0, f["eye_at"][1]), mirror=True)   # the same rows as the side
    sheet.feature("skull", "east", side, face, at=f["eye_at"], mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
