"""The polar bear's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: polar_fur (7 shades, 0 cool blue-grey .. 6 warm cream) for the coat, badger_dark
(5 warm near-blacks, 0 .. 4) for the bare black skin: the nose, the lips, the eyes and the
paw pads. Light from the top left; tops lighter, bottoms and backs darker, the cool shadow
shades towards the belly and the paws; one shade darker where boxes meet; the coat broken
up by clumped noise (break_up), different on the two flanks. The belly fringes get a ragged
lower edge of transparent texels.

Forms: the old bear's coat is yellowed, the same rule on lynx_cream (5 warm creams, the rule's
0..6 squeezed into 0..4), with healed scars on the muzzle and the right cheek; the cub keeps the
white coat, its short muzzle gets a smaller nose. Heights scale with the model (`scale`, its legs
against the adult's), so the shading falls the same on every form.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("polar_fur")
OLD_FUR = ramp("lynx_cream")     # the old bear's yellowed coat
SKIN = ramp("badger_dark")
S = {"scale": 1.0}               # the model's scale against the adult (build.py's FIT["k"])

PLANES = ("fringe_right", "fringe_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HEAD = ("skull", "muzzle", "jaw")

# Skull front, 8 x 7 (build.py's face grid): the eyes on row 2 (y 16), columns 1 and 6; a
# texel of shadow under each, where the brow overhangs.
EYE = """
    a0
    b2
"""
SHUT = """
    b3
    b2
"""
# Muzzle front, 4 x 3: the big black nose on the top two rows, the fur of the muzzle below.
NOSE = """
    a2 a0 a0 a2
    .. a1 a1 ..
    .. .. .. ..
"""
# The cub's muzzle front, 2 x 2: the nose on the top row.
CUB_NOSE = """
    a0 a0
    .. ..
"""
# Jaw front and sides (the mouth line): black lips.
LIPS_FRONT = """
    a1 a2 a2 a1
"""
CUB_LIPS = """
    a1 a1
"""
# Inner ear (front face of each ear, 2 x 2): the cool shadow shades.
EAR = """
    b2 b1
    b1 b1
"""


def fur(p):
    """The coat everywhere: orientation, height, joints."""
    base = 4.5                                          # creamy white; the cool shades only low down
    base += (p.ny > 0.5) * 0.6                          # tops catch the light (kept inside the ramp: 5..6 mixed, never flat)
    base -= (p.ny < -0.5) * 2.2                         # bottoms in shadow, the cool shades
    base -= (np.abs(p.nx) > 0.5) * 0.4                  # sides a little down
    base -= (p.nx > 0.5) * 0.5                          # the right side, away from the top-left light
    base -= (p.nz > 0.5) * 0.9                          # faces looking back
    k = S["scale"]
    base += (p.y - 15 * k) / (14 * k)                   # lighter towards the back, darker towards belly and paws
    legs = np.isin(p.cube, LEGS)
    base -= legs * np.clip(10 * k - p.y, 0, None) / (10 * k) * 1.3   # legs darken downwards from the body's shade
    base -= p.joint < 1                                 # occlusion where boxes meet
    return base


def head(p):
    """The head a little creamier than the body: the coat rule half a step up."""
    return fur(p) + 0.5


def fringe(p):
    """The belly fringes: the coat at that place, streaked per column, lighter tips."""
    streak = np.where(np.floor(p.z).astype(int) % 3 == 0, 0.6, 0) - np.where(np.floor(p.z).astype(int) % 4 == 1, 0.6, 0)
    up = p.fh - 1 - p.fy                                # 0 on the lowest row
    return fur(p) + 0.6 + streak + (up == 0) * 0.4


def scars(p):
    """The old bear's healed scars, a texel wide: a diagonal across the muzzle's top and a slash
    down the right cheek."""
    x, y, z = np.floor(p.x), np.floor(p.y), np.floor(p.z)
    muzzle = (p.cube == "muzzle") & (p.ny > 0.5) & (x + 2 == z + 23)
    cheek = (p.cube == "skull") & (p.nx > 0.5) & (y - 13 == z + 19) & (z >= -19) & (z <= -16)
    return muzzle | cheek


def squeezed(rule, colours):
    """The rule, written for polar_fur's 7 shades, on a ramp of another length."""
    return lambda p: rule(p) * (len(colours) - 1) / (len(FUR) - 1)


def paint(model, blink=False, form=None, scale=1.0):
    """Paint the coat of the main model or a form ("old", "young"); with blink=True the same with
    the eyes shut."""
    S["scale"] = scale
    coat = OLD_FUR if form == "old" else FUR
    sheet = Sheet(model.read())
    sheet.shade(coat, break_up(squeezed(fur, coat), shift=2.0))         # white fur shows its clumps in the shading
    sheet.shade(coat, break_up(squeezed(head, coat), shift=1.2), cubes=list(HEAD))
    sheet.shade(coat, break_up(squeezed(fringe, coat), shift=1.0), cubes=list(PLANES))
    if form == "old":
        sheet.shade(coat, 1, where=scars)
    # Soles: the black paw pads, with the darker fur round them (not one flat colour).
    sheet.shade(SKIN, break_up(1.5, shift=1.2, speckle=0.08), cubes=list(LEGS), faces="down")
    cub = form == "young"
    sheet.feature("muzzle", "north", CUB_NOSE if cub else NOSE, {"a": SKIN})
    sheet.feature("jaw", "north", CUB_LIPS if cub else LIPS_FRONT, {"a": SKIN})
    sheet.shade(SKIN, lambda p: 1 + (p.grain(seed=5) > 0.6), cubes="jaw", faces=["east", "west"])   # lips along the sides
    sheet.feature("skull", "north", SHUT if blink else EYE, {"a": SKIN, "b": coat}, at=(1, 2), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"b": coat}, mirror=True)
    # Ragged lower edge on the fringes: a few texels of the lowest row cleared, differently on each side.
    up = lambda p: p.fh - 1 - p.fy
    sheet.clear(cubes=list(PLANES), where=lambda p: (up(p) == 0) & (p.noise(0.7, seed=7) < 0.4))
    sheet.match_flush()                 # faces in one plane (legs' top rows, waist and shoulder sides): same colours
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
