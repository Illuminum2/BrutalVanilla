"""The ibex's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the coat, panda_brown (4 shades) for horns,
hooves, nose and eyes, bear_muzzle (5 shades) for the pale muzzle and the eye's ring.
Light from the top left; tops lighter, bottoms and backs darker; darker towards the hooves;
in calm clumps that run on across the seams. The horns carry ridges.
"""

import re

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
PALE = ramp("bear_muzzle")
GREY = ramp("ibex_grey")   # only the old form: muzzle, face, beard and eye ring instead of PALE

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HOOF_TOP = 2   # the lowest 2 rows of each leg are hoof

# Skull front (6 x 6, row 0 at y 22): the eye at row 2 in the outer column, a darker brow above it.
EYE = """
    f2
    d0
"""
SHUT = """
    f2
    {lid}
"""
# Skull side, from its front edge back: dark pupil, pale ring, the brow above both.
EYE_RIGHT = """
    f2 f2
    d0 p3
"""
SHUT_RIGHT = """
    f2 f2
    {lid} {lid}
"""
# Muzzle front (4 x 3): nose pad with two nostrils.
NOSE = """
    .. d2 d2 ..
    d0 d1 d1 d0
    .. d1 d1 ..
"""


LID = {None: 3, "female": 4, "old": 3}   # the shut lid's shade by form, a step darker than the coat round the eye


def clumped(rule, steps, spread=0.65):
    """The rule in calm clumps: about half of the texels at its own step, the rest a step lighter or darker in patches
    some texels across, uneven and without single dots."""
    def painted(p):
        value = np.floor(np.asarray(rule(p), dtype=np.float64) + 0.5 + np.clip((p.noise(1.7, 0) - 0.5) / 0.17 * spread, -1, 1))
        return np.clip(value, 0.0, steps - 1.0)
    return painted


def coat(p):
    base = 3.9
    base += (p.ny > 0.5) * 0.6                       # tops
    neck = p.cube == "neck"
    base -= (p.ny < -0.5) * np.where(neck, 0.6, 1.6)   # bottoms; the neck's is the sloping throat
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides
    base -= (p.nz > 0.5) * np.where(p.cube == "chest", -0.6, 0.7)   # backs; the chest's is the low step in the back
    base += np.where(neck, 0.4, np.clip((p.y - 12) / 9, -0.9, 0.6))   # lighter up the back, darker to the belly
    legs = np.isin(p.cube, LEGS)
    base -= legs * np.clip((9 - p.y) / 9, 0, 1) * 1.2   # legs darken down to the hooves
    base -= np.isin(p.cube, ["tail", "beard"]) * 1.6
    base -= np.char.startswith(p.cube.astype(str), "ear") * 0.5
    return np.clip(base, 0.9, 5.3)


def female_coat(p):
    """Lighter: most of a step up the ramp."""
    return np.clip(coat(p) + 0.6, 1.2, 5.0)


def winter_coat(p, base):
    """Darker: a step down the ramp."""
    return np.clip(base(p) - 1.0, 0.6, 4.4)


def ruff_fur(shade):
    """The winter ruff a step darker than the neck, in locks along the throat, their ends staggered."""
    def painted(p):
        lock = np.floor(p.x + 8).astype(int)
        lower = (p.ny < -0.5) | (np.abs(p.nx) > 0.5) & (p.fy == p.fh - 1)
        return shade - (lower & ((np.floor(p.z + 20).astype(int) + 2 * lock) % 5 < 2))
    return painted


def old_coat(p):
    """Worn and patchy: broad lighter and darker patches over the body."""
    return np.clip(coat(p) + (p.noise(3.5, 41) - 0.5) * 2.2, 0.8, 5.4)


def old_face(p):
    """Pale hair on the lower half of the face, running out into the cheek with a ragged border."""
    return np.where((p.y + p.noise(1.5, 43) * 2 < 20.5) & (p.z < -9) & (p.ny > -0.5), 1.7 + p.noise(1.5, 47) * 1.2 - (p.joint < 1) * 0.3, np.nan)


def old_beard(p):
    return np.clip(2.0 + p.fy * 0.3, 0, 3)


FORMS = {None: coat, "female": female_coat, "old": old_coat}


def muzzle(p):
    return np.clip(2.2 + (p.ny > 0.5) * 0.7 - (p.ny < -0.5) * 1.0 - (p.joint < 1) * 0.5
                   - (p.cube == "jaw") * 0.7, 0.6, 3.6)


def horn(p):
    """Ridges across the horn at every other row, brightest on its front edge; the last segment plain and paler."""
    segment = np.array([int(re.search(r"\d+", name)[0]) for name in p.cube])
    tip = segment == segment.max()
    front, back, side = p.face == "north", p.face == "south", np.isin(p.face, ["east", "west"])
    ridge = (p.fy % 2 == 0) * ~tip * (front * 2.0 + side * 1.0)
    return np.clip(1.0 + ridge + (p.face == "up") * 1.0 + tip - back * 1.0, 0, 3)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.8 + (p.nz < -0.5) * 0.5 + p.y * 0.2, np.nan)


def paint(model, blink=False, form=None, coat=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())       # a form may lack some cubes or have more
    fur = FORMS[form] if coat is None else lambda p: winter_coat(p, FORMS[form])
    sheet.shade(FUR, clumped(fur, len(FUR), spread=0.95))
    shade = LID[form] - (coat is not None)
    sheet.shade(FUR, ruff_fur(shade), cubes="coat_winter_ruff")
    light = GREY if form == "old" else PALE
    sheet.shade(light, clumped(muzzle, len(light), spread=0.4), cubes=["muzzle", "jaw"])
    sheet.shade(DARK, horn, cubes=sorted(c for c in have if c.startswith("horn")))
    sheet.shade(DARK, clumped(hoof, len(DARK), spread=0.4), cubes=list(LEGS))
    if form == "old":
        sheet.shade(GREY, old_face, cubes="skull")
        sheet.shade(GREY, clumped(old_beard, len(GREY), spread=0.4), cubes="beard")
    ramps = {"d": DARK, "f": FUR, "p": light}
    sheet.feature("muzzle", "north", NOSE, ramps)
    lid = f"f{shade}"
    sheet.feature("skull", "north", SHUT.format(lid=lid) if blink else EYE, ramps, at=(0, 1), mirror=True)
    # The mob's right side is the east face; seen from outside its front edge is on the left or
    # the right, so find the column by position and not by guess.
    east = [i for i in range(len(sheet.texels.x)) if sheet.texels.cube[i] == "skull" and sheet.texels.face[i] == "east"]
    front = min(east, key=lambda i: sheet.texels.z[i])
    first = sheet.texels.fx[front] == 0
    grid = SHUT_RIGHT.format(lid=lid) if blink else EYE_RIGHT
    if not first:
        grid = "\n".join(" ".join(reversed(line.split())) for line in grid.strip().splitlines())
    sheet.feature("skull", "east", grid, ramps, at=(0 if first else 3, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
