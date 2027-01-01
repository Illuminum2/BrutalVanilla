"""The sloth's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: marmot_fur for the shaggy grey-brown coat, the brown throat and the light buff face,
lynx_cream for the claws at the limbs' ends, lynx_dark for the eye stripes, the eyes and the nose; badger_grey
for the pale coat and squirrel_fur for the male's back patch.
Tops are lighter, undersides darker.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("marmot_fur")       # 8 shades, 0 darkest
CREAM = ramp("lynx_cream")     # 5 shades
DARK = ramp("lynx_dark")       # 4 shades
PALE = ramp("badger_grey")   # 7 shades: the pale coat
ORANGE = ramp("squirrel_fur")  # 7 shades: the male's back patch

LIMBS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]

# Skull front, 4 x 4 (build.py's face grid): the eye at column 0 of row 1, mirrored to column 3.
EYE = """
    b0
"""
# Shut: a lid between the stripe's brown and the face.
EYE_SHUT = """
    a2
"""
# Muzzle front, 2 x 2: the brown nose on the top row, paler than the eyes, the light lip below.
NOSE = """
    b2 b2
    a6 a7
"""
# The young's muzzle front, 2 x 1: only the nose, softer.
NOSE_SMALL = """
    b3 b3
"""
# The young's: its arm covers the lower end.
STRIPE_SHORT = """
    b2 b3
"""
# The male's back patch on the torso's top, 6 wide, front row first: uneven, broken dark stripe.
SPECULUM = """
    ..  o4 o5 o4 ..  ..
    o3 o5 b1 o5 o4 ..
    o4 o5 b0 b1 o5 o3
    ..  o4 o5 b1 o4 ..
    ..  ..  o4 o3 ..  ..
"""
# The stripe from the eye along the side of the head, seen from its side, face to the left: it runs back a texel
# and slants down, the sloth's smile.
STRIPE = """
    b2 ..  ..
    ..  b3 ..
"""


def clumped(rule, scale=1.6, seed=3, share=0.32):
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


def coat_fn(p):
    base = 3.6 + (p.y - 4) / 5                  # darker towards the belly and the hands
    base += (p.ny > 0.5) * 1.0                  # tops
    base -= (p.ny < -0.5) * 0.9                 # undersides
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base += (p.nz < -0.5) * (p.cube == "torso") * 1.0     # the shoulders, seen over the nape
    return base


def head_fur(p):
    """The crown and the sides of the head: paler than the body, the fur short. The back of the head has the crown's
    shade, so no dark line opens at the nape when it nods or turns."""
    return np.where((p.nz > 0.5) & (p.cube == "skull"), 5.2, coat_fn(p) + 1.2)


def throat(p):
    """The brown throat under the head and on the chest: a darker, warmer patch."""
    return np.where((p.nz < -0.5) | (p.ny < -0.5), 2.2 + (p.y - 3) / 3, np.nan)


def face(p):
    """The light buff mask on the front of the head and the muzzle (note 2: not white)."""
    return 6.0 + (p.y - 3) / 3


def claws(p):
    """Horn-coloured claws on the limbs' ends: the last two texels along the ground, one of them on top."""
    out = np.full(len(p.x), np.nan)
    for cube in set(p.cube):
        front = cube.startswith("front")
        for face in set(p.face[p.cube == cube]):
            on = (p.cube == cube) & (p.face == face)
            along = p.z[on] - p.z[on].min() if front else p.z[on].max() - p.z[on]      # from the limb's end
            end = np.abs(p.nz[on]) > 0.5
            tip = np.where(end, p.nz[on] < 0 if front else p.nz[on] > 0, along < np.where(p.ny[on] > 0.5, 0.75, 1.75))
            low = (p.y[on] < 1) | (p.ny[on] > 0.5)
            out[on] = np.where(tip & low, 1.4 - end * 0.4 + (p.ny[on] > 0.5) * 0.6, np.nan)
    return out


def _box(sheet, name):
    cube = next(c for c in sheet.model.cubes if c.name == name)
    return cube.from_, cube.to


def paint(model, blink=False, form=None, coat=None):
    """Paint the texture; with blink=True the same with the eyes shut. coat "pale" paints the coat from the
    greyer lynx_fur_grey, a shade lower; form "male" adds the orange patch with its dark stripe on the back."""
    sheet = Sheet(model.read())
    fur, off = (PALE, 1) if coat == "pale" else (FUR, 0)

    def coat_rule(rule, lo, hi):
        return lambda p: np.clip(clumped(rule)(p) - off, lo - off, hi - off)

    (sx0, sy0, sz0), (sx1, sy1, sz1) = _box(sheet, "skull")       # the face is placed from the skull
    (_, _, tz0), (_, ty1, tz1) = _box(sheet, "torso")
    young = 0.5 if form == "young" else 0       # its low back is as light as the grown one's
    sheet.shade(fur, coat_rule(lambda p: coat_fn(p) + young, 1, 6))
    sheet.shade(fur, coat_rule(head_fur, 2, 7), cubes=["skull", "muzzle"])
    sheet.shade(fur, coat_rule(throat, 1, 3), cubes="torso",
                where=lambda p: (p.z < tz0 + 0.5) & (p.y < ty1 - 2))
    sheet.shade(fur, coat_rule(throat, 1, 3), cubes="skull", where=lambda p: p.ny < -0.5)
    sheet.shade(fur, coat_rule(face, 5, 7),
                cubes=["skull", "muzzle"], where=lambda p: p.nz < -0.5)
    if form == "male":
        # the speculum: a bright orange patch between the shoulders with a dark stripe down its middle
        sheet.feature("torso", "up", SPECULUM, {"o": ORANGE, "b": DARK}, at=(0, 1))
    sheet.shade(CREAM, claws, cubes=LIMBS)
    ramps = {"a": fur, "b": DARK, "c": CREAM}
    sheet.feature("skull", "north", EYE_SHUT if blink else EYE, ramps, at=(0, 1), mirror=True)
    sheet.feature("skull", "west", STRIPE_SHORT if form == "young" else STRIPE, ramps, at=(0, 1), mirror=True)
    muzzle_rows = int(round(_box(sheet, "muzzle")[1][1] - _box(sheet, "muzzle")[0][1]))
    nose = NOSE if muzzle_rows == 2 else NOSE_SMALL
    if off:
        nose = nose.replace("a6", "a5").replace("a7", "a6")
    sheet.feature("muzzle", "north", nose, ramps)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
