"""The red squirrel's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: squirrel_fur (7 shades, 0 dark .. 6 light) for the coat, eyes and nose; squirrel_cream
(4 shades) for the belly, chest and throat. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the paws; a little darker where boxes meet; calm clumps, no
speckle. The tail is dark down its middle with pale edges and a pale tip, the ear tufts dark.

Coats (docs/mobs/building.md#coats): dark paints the coat from squirrel_dark (6 shades, the coat's
values shifted down to fit), winter from squirrel_grey (7 shades, as the main coat); both keep the
cream belly and the dark eyes from squirrel_fur, the nose is the coat's own dark. The winter coat's tufts are dark in every
texture; only that coat shows them.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("squirrel_fur")
CREAM = ramp("squirrel_cream")
# The coat's ramp per coat (None: the main one), and the shift of the coat's values onto it.
COATS = {None: (FUR, 0.0), "dark": (ramp("squirrel_dark"), -0.9), "winter": (ramp("squirrel_grey"), 0.0)}

# Skull front, 4 x 3: the eyes in row 1 (y 5), columns 0 and 3, beside the snout, wrapping round to
# the front column of each side face.
EYE = "a0"
# Muzzle front, 2 x 2: the dark nose on its top row (note 28: no cream on the face).
NOSE = """
    a1 a1
    .. ..
"""


def clumped(rule, scale=1.6, seed=1, share=0.32):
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


def fur(p):
    """The red fur everywhere: orientation, height, joints."""
    legs, skull = is_(p, "leg") | is_(p, "foot"), is_(p, "skull")
    base = 3.3 + (p.y - 4) / 6                       # lighter along the back, darker to the paws
    base += (p.ny > 0.5) * 0.7                       # tops
    base -= (p.ny < -0.5) * 0.8                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides a little down
    base -= (p.nz > 0.5) * np.where(skull, 0.2, 0.6)      # backs
    base -= legs * (3 - np.minimum(p.y, 3)) / 3 * 0.8     # paws a shade darker
    return base


def tail(p):
    """The tail: long hairs along it, dark down the middle of its outer side and pale at the edges and the tip."""
    rim = (p.fx == 0) | (p.fx == p.fw - 1)
    flat = np.abs(p.ny) > 0.5                        # the wide faces: up looks forward, down is the outer side
    base = np.where(flat, np.where(rim, 3.8, 3.2), 3.4)
    base = base + (is_(p, "tail_tip") & (p.nz > 0.5)) * 1.0
    return base


def ear(p):
    """The ear: red at the root, the tuft on its top texel dark."""
    up = p.fh - 1 - p.fy                             # 0 on the lowest row
    return np.where(up == 0, 3.5, 1.2)


def belly(p):
    """Cream on the underside, the chest's front, the throat and the muzzle's underside; none on the
    face's front and sides (note 28)."""
    under = (p.ny < -0.5) & (is_(p, "torso") | is_(p, "skull") | is_(p, "muzzle"))
    chest = is_(p, "torso") & (p.nz < -0.5) & (np.abs(p.x) < 1)     # between the forelegs
    return under | chest


def paint(model, blink=False, coat=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    COAT, shift = COATS[coat]
    sheet.shade(COAT, clumped(lambda p: fur(p) + shift))
    sheet.shade(COAT, clumped(lambda p: tail(p) + shift), cubes=["tail", "tail_mid", "tail_tip"])
    sheet.shade(COAT, lambda p: ear(p) + shift, cubes=["ear_right", "ear_left"])   # two texels each: no room for noise
    sheet.shade(COAT, 0.8, cubes=["tuft_right", "tuft_left"])
    sheet.shade(CREAM, clumped(lambda p: 2.6 - (p.ny < -0.5) * 0.7), where=belly)
    lid = int(2 + shift)                # a step below the coat round the eye, the front and the side alike
    sheet.feature("muzzle", "north", NOSE, {"a": COAT})
    eye_side = lambda p: is_(p, "skull") & (np.abs(p.nx) > 0.5) & (p.y > 5) & (p.y < 6) & (p.z < -4)
    sheet.feature("skull", "north", f"a{lid}" if blink else EYE, {"a": COAT if blink else FUR}, at=(0, 1), mirror=True)
    sheet.shade(COAT if blink else FUR, lid if blink else 0, where=eye_side)
    sheet.match_flush()                 # legs' top rows lie in the torso's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
