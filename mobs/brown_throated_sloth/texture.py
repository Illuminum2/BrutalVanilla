"""The sloth's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: marmot_fur for the shaggy grey-brown coat, the brown throat and the light buff face,
lynx_cream for the claws, lynx_dark for the eye stripes, the eyes and the nose; lynx_fur_grey
for the pale coat and squirrel_fur for the male's back patch.
Tops are lighter, undersides and joints darker; the long fur hangs in vertical streaks.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("marmot_fur")       # 8 shades, 0 darkest
CREAM = ramp("lynx_cream")     # 5 shades
DARK = ramp("lynx_dark")       # 4 shades
PALE = ramp("lynx_fur_grey")   # 7 shades: the pale coat
ORANGE = ramp("squirrel_fur")  # 7 shades: the male's back patch

# Skull front, 4 x 4 (build.py's face grid): the eye at column 0 of row 1, mirrored to column 3.
EYE = """
    b0
"""
EYE_SHUT = """
    b2
"""
# Muzzle front, 2 x 2: the dark nose on the top row, the pale lip below.
NOSE = """
    b0 b1
    a5 a6
"""
# The young's muzzle front, 2 x 1: only the nose.
NOSE_SMALL = """
    b0 b1
"""


def coat_fn(p):
    base = 3.6 + (p.y - 4) / 5                  # darker towards the belly and the hands
    base += (p.ny > 0.5) * 1.0                  # tops
    base -= (p.ny < -0.5) * 1.6                 # undersides
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.7                 # where boxes meet
    # the long fur hangs: on the sides, thin streaks a texel wide and two or three long, a step
    # lighter or darker (note 3: no blotches)
    side = np.abs(p.ny) < 0.5
    h = hash_noise(7, np.floor(p.x), np.floor(p.z), np.floor(p.y / 3))
    base += side * ((h > 0.75) * 1.0 - (h < 0.25) * 1.0)
    return base


def head_fur(p):
    """The crown and the sides of the head: paler than the body, the fur short."""
    return coat_fn(p) + 1.2


def throat(p):
    """The brown throat under the head and on the chest: a darker, warmer patch."""
    return np.where((p.nz < -0.5) | (p.ny < -0.5), 2.2 + (p.y - 3) / 3, np.nan)


def face(p):
    """The light buff mask on the front of the head and the muzzle (note 2: not white)."""
    return 6.0 + (p.y - 3) / 3 - (p.joint < 1) * 0.6


def claws(p):
    """Horn-coloured claws, darker at the tips; truly small and smooth, so little variation."""
    return 1.4 - (p.nz < -0.5) * 0.6 + (p.ny > 0.5) * 0.6


def _box(sheet, name):
    cube = next(c for c in sheet.model.cubes if c.name == name)
    return cube.from_, cube.to


def paint(model, blink=False, form=None, coat=None):
    """Paint the texture; with blink=True the same with the eyes shut. coat "pale" paints the coat from the
    greyer lynx_fur_grey, a shade lower; form "male" adds the orange patch with its dark stripe on the back."""
    sheet = Sheet(model.read())
    fur, off = (PALE, 1) if coat == "pale" else (FUR, 0)

    def coat_rule(rule, lo, hi, **kw):
        return lambda p: np.clip(break_up(rule, **kw)(p) - off, lo - off, hi - off)

    (sx0, sy0, sz0), (sx1, sy1, sz1) = _box(sheet, "skull")       # the face is placed from the skull
    (_, _, tz0), (_, ty1, _) = _box(sheet, "torso")
    sheet.shade(fur, coat_rule(coat_fn, 1, 6, shift=0.8, scale=2.0))
    sheet.shade(fur, coat_rule(head_fur, 2, 7), cubes="skull")
    sheet.shade(fur, coat_rule(throat, 1, 3, shift=1.0), cubes="torso",
                where=lambda p: (p.z < tz0 + 0.5) & (p.y < ty1))
    sheet.shade(fur, coat_rule(throat, 1, 3, shift=1.0), cubes="skull", where=lambda p: p.ny < -0.5)
    sheet.shade(fur, coat_rule(face, 5, 7, shift=1.0, speckle=0.03),
                cubes=["skull", "muzzle"], where=lambda p: p.nz < -0.5)
    # the dark stripe at the eyes (the skull's top side row), running back along the side of the head
    sheet.shade(DARK, 2.0, cubes="skull",
                where=lambda p: (p.y > sy1 - 1) & (p.y < sy1) & (np.abs(p.nx) > 0.5) & (p.z < sz0 + 2))
    if form == "male":
        # the speculum: a bright orange patch between the shoulders with a dark stripe down its middle
        patch = lambda p: (p.ny > 0.5) & (np.abs(p.x) < 3) & (p.z > tz0 + 1) & (p.z < tz0 + 5)
        sheet.shade(ORANGE, lambda p: np.clip(break_up(lambda q: 4.6 - (q.joint < 1) * 0.6, shift=1.0)(p), 3, 6),
                    cubes=["torso", "back"], where=patch)
        sheet.shade(DARK, lambda p: np.clip(break_up(1.6, shift=0.8)(p), 0, 2), cubes=["torso", "back"],
                    where=lambda p: patch(p) & (np.abs(p.x) < 1) & (p.z > tz0 + 1.5) & (p.z < tz0 + 4.5))
    for side in ("right", "left"):
        sheet.shade(CREAM, claws, cubes=f"claws_{side}")
    ramps = {"a": fur, "b": DARK, "c": CREAM}
    sheet.feature("skull", "north", EYE_SHUT if blink else EYE, ramps, at=(0, 1), mirror=True)
    muzzle_rows = int(round(_box(sheet, "muzzle")[1][1] - _box(sheet, "muzzle")[0][1]))
    nose = NOSE if muzzle_rows == 2 else NOSE_SMALL
    if off:
        nose = nose.replace("a5", "a4").replace("a6", "a5")
    sheet.feature("muzzle", "north", nose, ramps)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
