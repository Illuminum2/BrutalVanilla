"""The chamois's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the tawny summer coat, badger_white (5) for the
white face and throat, panda_brown (4) for the dark eye stripes, back stripe, legs and tail,
skunk_black (6) for the horns, hooves, eyes and nose. The winter coat paints the coat in panda_brown
and the dark parts in skunk_black, the face still white; the kid's coat is half a step paler and
fuzzier (more speckle).
Light from the top left; tops lighter, bottoms and backs darker; one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
WHITE = ramp("badger_white")
DARK = ramp("panda_brown")
BLACK = ramp("skunk_black")

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
SIDES = ("east", "west")

# Skull front (4 x 5, row 0 at y 20): the eye in the outer column at row 2, inside the dark stripe.
EYE = "b0"
SHUT = "d1"
# Muzzle front (2 x 3): the black nose pad in the lowest two rows.
NOSE = """
    .. ..
    b1 b1
    b0 b0
"""


def summer_coat(p):
    base = 4.4
    base += (p.ny > 0.5) * 0.7                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += np.clip((p.y - 10) / 8, -0.8, 0.5)       # lighter up the back, darker to the belly
    base -= (p.joint < 1) * 0.8
    base -= np.char.startswith(p.cube.astype(str), "ear") * 0.4
    return np.clip(base, 3.0, 5.4)


def face(p):
    """White on the front half of the skull and the muzzle; white throat under the jaw."""
    head = np.isin(p.cube, ["skull", "muzzle"]) & ((p.z < -6.5) | (p.ny < 0.5)) & (p.nz < 0.5)
    throat = (p.cube == "neck") & (p.nz < -0.5) & (p.y < 15)
    light = 2.9 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.2 - (p.joint < 1) * 0.6 - (np.abs(p.nx) > 0.5) * 0.3
    return np.where(head | throat, np.clip(light, 2.4, 4.0), np.nan)


def stripe(p):
    """The dark band from the horn base through the eye to the corner of the mouth."""
    on_side = np.isin(p.cube, ["skull", "muzzle"]) & np.isin(p.face, SIDES) & (p.z < -7)
    band = on_side & (np.abs(p.y - 18.5 - 1.5 * (p.z + 9.5)) < 1.0)
    front = (p.cube == "skull") & (p.nz < -0.5) & (np.abs(p.x) > 1) & (p.y > 17)
    return np.where(band | front, 1.6 - (p.joint < 1) * 0.5, np.nan)


def dark_parts(p):
    """Back stripe, dark legs from below the elbow, tail and ear tips."""
    back = np.isin(p.cube, ["chest", "rump", "neck"]) & (p.ny > 0.5) & (np.abs(p.x) < 1)
    legs = np.isin(p.cube, LEGS) & (p.y < 6 + p.noise(1.0, 11) * 1.5)
    tail = p.cube == "tail"
    tips = np.char.startswith(p.cube.astype(str), "ear") & (p.fy == 0)
    shade = 2.0 + (p.ny > 0.5) * 0.6 - (p.nz > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.3 - legs * np.clip((4 - p.y) / 4, 0, 1)
    return np.where(back | legs | tail | tips, np.clip(shade, 1.2, 2.9), np.nan)


def horn(p):
    """Glossy black, ringed on the upright box, the tip lightest-worn."""
    ring = (p.cube.astype(str) != "") & np.char.startswith(p.cube.astype(str), "horn_1") & (p.fy % 2 == 1)
    return np.clip(2.2 + (p.ny > 0.5) * 1.5 - ring * 1.0 - (p.nz > 0.5) * 0.8 - (np.abs(p.nx) > 0.5) * 0.4, 1.3, 2.6)


def hoof(p):
    return np.where(p.y < 1, 1.0 + (p.nz < -0.5) * 0.6, np.nan)


def kid_coat(p):
    """Paler: half a step up the ramp."""
    return np.clip(summer_coat(p) + 0.5, 3.2, 5.6)


def winter_coat(p, base):
    """The same light and shade on the 4-shade dark ramp; the mane's tips a little lighter."""
    mane = p.cube == "coat_winter_mane"
    return np.clip(base(p) * 0.6 - 0.6 + mane * p.fy * -0.3, 0.6, 2.8)


def winter_dark(p):
    """The dark parts one ramp darker (skunk_black), at the same steps."""
    return np.where(np.isnan(dark_parts(p)), np.nan, dark_parts(p) + 0.6)


def paint(model, blink=False, form=None, coat=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())
    horns = sorted(c for c in have if c.startswith("horn_"))
    base = kid_coat if form == "young" else summer_coat
    speckle = 0.08 if form == "young" else 0.03
    if coat == "winter":
        sheet.shade(DARK, break_up(lambda p: winter_coat(p, base), shift=0.7, scale=4, speckle=speckle))
        sheet.shade(BLACK, break_up(winter_dark, shift=0.5, speckle=0.02))
    else:
        sheet.shade(FUR, break_up(base, shift=0.9, scale=4, speckle=speckle))
        sheet.shade(DARK, break_up(dark_parts, shift=0.6, speckle=0.02))
    sheet.shade(WHITE, break_up(face, shift=0.6, speckle=0.02), cubes=["skull", "muzzle", "neck"])
    sheet.shade(DARK, stripe, cubes=["skull", "muzzle"])   # a sharp marking: no break_up
    sheet.shade(BLACK, break_up(horn, shift=0.3, speckle=0.02), cubes=horns)
    sheet.shade(BLACK, hoof, cubes=list(LEGS))
    ramps = {"b": BLACK, "d": DARK}
    short = "\n".join(NOSE.strip().splitlines()[1:])   # the kid's muzzle is 2 high: the nose pad alone
    sheet.feature("muzzle", "north", short if form == "young" else NOSE, ramps)
    sheet.feature("skull", "north", SHUT if blink else EYE, ramps, at=(0, 2), mirror=True)
    # The mob's right side is the east face; find its front column by position, not by guess.
    east = [i for i in range(len(sheet.texels.x)) if sheet.texels.cube[i] == "skull" and sheet.texels.face[i] == "east"]
    front = min(east, key=lambda i: sheet.texels.z[i])
    column = 0 if sheet.texels.fx[front] == 0 else max(sheet.texels.fx[i] for i in east)
    sheet.feature("skull", "east", SHUT if blink else EYE, ramps, at=(column, 2), mirror=True)
    # The mane's upper edge is ragged.
    sheet.clear(cubes="coat_winter_mane", where=lambda p: (p.fy == 0) & (p.noise(0.7, 9) < 0.45))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
