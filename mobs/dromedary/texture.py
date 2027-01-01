"""The dromedary's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: camel_coat (7 shades) for the coat (lynx_cream for the pale coat, bear_fur for the dark); rhino_hide (7) for the
bare grey skin of the foot pads, the knee calluses and the chest pad; lynx_dark (4) for eyes, nostrils and the lip groove.
A sandy coat, darker towards the belly, the hump's top, the muzzle and the lower legs paler, the tail's tuft dark, as on
the real animal. Every surface has the same calm clumps of three neighbouring tones, which run on from box to box; no line
is drawn where boxes meet, because the neck and the legs turn and would show it.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp


def clumps(p, size=2.3):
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


def clumped(rule, lo, hi, low=-1, size=2.3):
    """The rule on whole steps of the ramp, moved up or down a step in clumps (down at most `low`), kept to lo..hi."""
    def painted(p):
        base = rule(p)
        return np.where(np.isnan(base), np.nan, np.clip(np.round(base) + np.maximum(clumps(p, size), low), lo, hi))
    return painted


SEED = 231
FUR = ramp("camel_coat")
SKIN = ramp("rhino_hide")
DARK = ramp("lynx_dark")
CREAM = ramp("lynx_cream")     # the pale coat: near-white cream
BROWN = ramp("bear_fur")       # the dark coat: dark brown

# Per coat: its ramp and the step of its middle tone; the clumps go a step up and down from the rule.
COATS = {None: (FUR, 4.0), "pale": (CREAM, 2.9), "dark": (BROWN, 2.4)}

# Per form, from build.py's SHAPES: the back's and the belly's height, the chest pad's z range, the knee's height, the
# eye's place on the skull's side (its front two columns), and how much paler the coat is.
FORMS = {
    None: dict(back=30, belly=18, pad_z=(-11, -3), knee=9, eye_at=(5, 0), paler=0.0),
    "young": dict(back=19, belly=12, pad_z=(-7, -2), knee=6, eye_at=(3, 1), paler=0.4),
}
LEGS = tuple(f"{end}_{part}_{side}" for end in ("front", "hind") for part in ("leg", "shin") for side in ("right", "left"))

# Skull side (east; mirrored onto west), its two front columns (fx 5, 6), rows 0 to 3 (head-local
# y 41 to 38, the face grid in build.py): a heavy dark brow with the lashes, the eye 2 x 2 with a
# lighter back corner, paler fur under it. Shut: a lid a step darker than the coat, the lash line below.
EYE_SIDE = """
    f1 f1
    d0 d1
    d0 d0
    f5 f5
"""
SHUT_SIDE = """
    f1 f1
    f2 f2
    f0 f0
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
    f0
    f5
"""
# Muzzle front, 4 x 3, y 40 (top) to y 37: slit nostrils at the upper corners, the split upper
# lip's groove down the middle of the bottom row.
NOSE = """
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
    .. f1
    .. f5
"""
CALF_EYE = """
    f2
    d0
    f5
"""
CALF_SHUT = """
    f2
    f1
    f5
"""
# The calf's muzzle front, 2 x 2: only the lip groove at the bottom (note 7: no dark top row), in a
# dark fur shade, else it reads with the eyes as one band across the face.
CALF_NOSE = """
    .. ..
    f3 f3
"""


def light(p):
    """Orientation only, for every part alike."""
    return (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2 - (p.nz > 0.5) * 0.5


def coat(p, f):
    """Fur: darker towards the belly; the hump's top, the muzzle and the lower legs paler, the tuft dark."""
    turning = np.isin(p.cube, ("neck", "neck_upper", "tail"))         # one tone along a part that swings past others
    height = np.where(turning, (f["back"] + f["belly"]) / 2, p.y)
    step = light(p) + np.clip((height - (f["back"] + f["belly"]) / 2) / (f["back"] - f["belly"]), -0.4, 0.5)
    step += np.isin(p.cube, LEGS) * np.clip(1 - p.y / f["belly"], 0, 1) * 1.0
    step += np.isin(p.cube, ("muzzle", "jaw")) * 0.8
    skull = p.cube == "skull"
    step -= skull * (p.ny > 0.5) * (p.z > p.z[skull].max() - 2) * (np.abs(p.x) < 2) * 0.9   # the woolly crown between the ears
    return step + f["paler"]


def callus(p, f):
    """Bare grey calluses on the front of the knees and under the chest, where it kneels. The knee's lies on the thigh's
    lowest rows and on the shin's top, which turns to the front in their place when the leg folds."""
    names = p.cube.astype(str)
    knee = np.char.startswith(names, "front_leg") & (p.nz < -0.5) & (p.y < f["knee"] + 2)
    knee |= np.char.startswith(names, "front_shin") & (p.ny > 0.5) & (p.z < 3 + p.z[np.char.startswith(names, "front_shin")].min())
    pad = (p.cube == "chest") & (p.ny < -0.5) & (p.z > f["pad_z"][0]) & (p.z < f["pad_z"][1]) & (np.abs(p.x) < 3)
    return np.where(knee | pad, 3.0 + light(p) * 0.5, np.nan)


def foot(p):
    """The foot pad: the shin's bottom row, bare grey skin."""
    return np.where(np.isin(p.cube, LEGS) & (p.y < 1), 2.6 + light(p) * 0.5, np.nan)


def paint(model, blink=False, form=None, coat_name=None):
    sheet = Sheet(model.read())
    fur, middle = COATS[coat_name]
    f, last = FORMS[form], len(fur) - 1
    sheet.shade(fur, clumped(lambda p: np.clip(middle + coat(p, f), 1, last - 0.6), 0, last))
    sheet.shade(fur, clumped(lambda p: np.where(p.cube == "tuft", 1.0 + light(p) * 0.5, np.nan), 0, 2))
    inner_ear = lambda p: np.where((p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0), 1.6, np.nan)
    sheet.shade(fur, inner_ear, cubes=["ear_right", "ear_left"])
    paler = 1 if coat_name == "pale" else 0       # the pale coat's skin too, or the knees flash dark as they fold
    for skin in (lambda p: callus(p, f), foot):
        sheet.shade(SKIN, clumped(lambda p: skin(p) + paler, 1 + paler, len(SKIN) - 1 if paler else 4))
    # The face's fur shades on the coat's own ramp: the 7-shade indices of the templates scaled.
    face = {"d": DARK, "f": [fur[round(i * last / 6)] for i in range(7)]}
    sheet.feature("muzzle", "north", NOSE if form is None else CALF_NOSE, face)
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
