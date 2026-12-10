"""The cattle texture, painted by rules in model space (docs/mobs/texturing.md).

The main coat, as the vanilla cow's character, drawn from scratch: brown with irregular white
patches on the flanks, a white belly, white socks and a white blaze down the face; a pink muzzle
and udder, pale horns with darker tips, dark hooves and eyes.

Ramps (existing ones): bear_fur (7 shades, 0 dark .. 6 light) for the brown coat, steps 1..5;
badger_white (5) for the white and the pale horns, steps 1..4; crocodile_tongue (4) for the pink
skin of muzzle and udder, steps 1..3; badger_dark (5) for hooves, horn tips, eyes and nostrils,
steps 0..2. 15 colours in all (check warns above 16). Light from the top left; tops lighter,
bottoms and backs darker, darker towards the belly and the hooves, a shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp


def within(rule, lo, hi, **kw):
    """break_up, kept to the steps lo..hi of the ramp: its speckle and dither may not reach past
    them, so the texture keeps to 15 colours."""
    broken = break_up(rule, **kw)
    return lambda p: np.clip(broken(p), lo, hi)

COAT = ramp("bear_fur")
WHITE = ramp("badger_white")
PINK = ramp("crocodile_tongue")
DARK = ramp("badger_dark")

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HORNS = ("horn_right", "horn_left", "horn_tip_right", "horn_tip_left")
HOOF_TOP = 2      # the lowest 2 rows of each leg are hoof
SOCK_TOP = 6      # white up to here on the legs, a ragged edge
PATCH = 0.60      # noise above this is a white patch on the body
BELLY = 10        # the barrel's underside (build.py): the height rules are measured from it


def shading(p):
    """Orientation, height and joints, as a ramp offset around 0."""
    s = 0.0
    s += (p.ny > 0.5) * 0.8                     # tops
    s -= (p.ny < -0.5) * 1.5                    # bottoms
    s -= (np.abs(p.nx) > 0.5) * 0.3             # sides
    s -= (p.nz > 0.5) * 0.8                     # backs
    s += (p.y - BELLY - 5) / 12                        # lighter up the back, darker to the belly
    legs = np.isin(p.cube, LEGS)
    s -= legs * np.clip((10 - p.y) / 10, 0, 1) * 0.8   # legs darken downwards
    s -= (p.joint < 1) & ~(legs & (p.y > 10))   # occlusion where boxes meet, not on the legs' top rows
    return s


def brown(p):
    return np.clip(3.2 + shading(p), 1.6, 4.6)


def white(p):
    return np.clip(3.0 + shading(p) * 0.8, 1.6, 3.6)


def is_white(p):
    """Where the coat is white: patches on the flanks, the belly, the socks, the blaze."""
    body = np.isin(p.cube, ("barrel", "neck", "dewlap"))
    patch = body & (p.noise(4.5, seed=7) > PATCH)
    belly = body & ((p.ny < -0.5) | (p.y < BELLY + 1 + 1.5 * p.noise(2.0, seed=11)))
    legs = np.isin(p.cube, LEGS) & (p.y < SOCK_TOP + 2 * p.noise(1.5, seed=13))
    # the blaze: down the middle of the face and over the forehead, a wobbly edge
    blaze = (p.cube == "skull") & (np.abs(p.x) < 2.2 + 1.2 * p.noise(1.5, seed=17)) & ((p.nz < -0.5) | (p.ny > 0.5))
    switch = p.cube == "switch"
    return patch | belly | legs | blaze | switch


def muzzle(p):
    """The pink muzzle: lighter on top, darker under."""
    return np.clip(2.0 + (p.ny > 0.5) - (p.ny < -0.5) * 1.5 - (p.nz > 0.5), 1.3, 3.4)


def udder(p):
    return np.clip(2.2 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.5, 1.3, 3.4)


def horn(p):
    """Smooth and pale, on the white ramp; the tip's top texel is painted dark (horn_tip)."""
    return np.clip(3.0 + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 1.0, 1.6, 3.6)


def horn_tip(p):
    tip = np.char.startswith(p.cube.astype(str), "horn_tip") & (p.y > 20)
    return np.where(tip, 2.0 - (np.abs(p.nx) > 0.5) * 0.6, np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, np.clip(2.2 - (np.abs(p.nx) > 0.5) * 0.6 - (p.nz > 0.5) * 0.6, 1.1, 2.9), np.nan)


# check warns that the skull's front has 8 colours: brown, the white blaze and the dark eye
# meet there, as they do on the animal's face.
# Skull front, 8 wide x 7 high, from the model stage's face grid: the muzzle covers the middle
# six columns of the lowest four rows, so the eye sits in the corner column, rows 1 and 2.
EYE = """
    c1
    d0
    d1
"""
SHUT = """
    c1
    c1
    c2
"""
# Muzzle front, 6 x 4: nostrils at columns 1 and 4 (x -2 and +1), row 1; the mouth line below.
NOSE = """
    .. .. .. .. .. ..
    .. d1 .. .. d1 ..
    .. .. .. .. .. ..
    .. p0 p0 p0 p0 ..
"""


def eye_side(top, front):
    """The eye on each side face of the skull too, its front column at the eye's rows."""
    def rule(p):
        return np.where((np.abs(p.nx) > 0.5) & (p.z < front + 1) & np.isin(np.floor(p.y), (top - 3, top - 2)),
                        0.0, np.nan)
    return rule


def paint(model, blink=False, form=None, coat=None):
    """Paint the texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    calm = dict(shift=0.6, scale=4, speckle=0.02)
    sheet.shade(COAT, within(brown, 1, 5, **calm))
    sheet.shade(WHITE, within(lambda p: np.where(is_white(p), white(p), np.nan), 1, 4, **calm))
    sheet.shade(PINK, within(muzzle, 1, 3, shift=0.5, speckle=0.01), cubes="muzzle")
    sheet.shade(PINK, within(udder, 1, 3, shift=0.5, speckle=0.01), cubes="udder")
    sheet.shade(WHITE, within(horn, 1, 4, shift=0.4, speckle=0.0), cubes=list(HORNS))
    sheet.shade(DARK, horn_tip, cubes=list(HORNS))
    sheet.shade(DARK, within(hoof, 0, 2, shift=0.4, speckle=0.0), cubes=list(LEGS))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK, "p": PINK})
    face = SHUT if blink else EYE
    sheet.feature("skull", "north", face, {"d": DARK, "c": COAT}, at=(0, 1), mirror=True)
    if not blink:
        skull = sheet.texels.cube == "skull"
        top = int(np.ceil(sheet.texels.y[skull].max()))
        front = int(np.floor(sheet.texels.z[skull].min()))
        sheet.shade(DARK, eye_side(top, front), cubes="skull")
    sheet.match_flush()   # the legs' top rows lie in the barrel's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
