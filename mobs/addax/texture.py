"""The addax's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: lynx_cream (5 shades, 0 dark .. 4 light) for the sandy-white summer coat; bear_fur
(7 shades) for the brown forehead tuft, the nose and the inner ears; panda_brown
(4 shades) for horns, hooves, nose, eyes and the tail's tuft; squirrel_grey (7 shades) for the
winter coat's grey-brown. The calf (form "young") is sand all over, without the face's markings.
Tops lighter, bottoms and backs darker; a little darker towards the belly and down the legs. The coat lies in calm clumps
of three neighbouring tones that run on across the seams, so a leg and the flank it lies in are painted alike.
The horns carry a ridge on every second texel.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("lynx_cream")
SAND = ramp("squirrel_cream")   # the warmer sandy front: head, neck and shoulders (note 5)
BROWN = ramp("bear_fur")
DARK = ramp("panda_brown")
GREY = ramp("squirrel_grey")    # the winter coat: grey-brown, darker brown on head, neck and shoulders

HORNS = [f"{piece}_{side}" for piece in ("horn", "horn_mid", "horn_tip") for side in ("right", "left")]
SHINS = ("front_shin_right", "front_shin_left", "hind_shin_right", "hind_shin_left")
THIGHS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LEGS = THIGHS + SHINS
HOOF_TOP = 2      # the lowest 2 rows of each leg are hoof

# Skull front (6 x 6, row 0 at the top, under the horns): the muzzle covers rows 2..5 of the middle
# four columns, so only the forehead and the cheeks show. The brown tuft on the forehead, the white
# band at the cheeks (the face grid in build.py).
FACE = """
    b3 b4 b4 b4 b4 b3
    c4 b3 b4 b4 b3 c4
    c4 .. .. .. .. c4
    c4 .. .. .. .. c4
"""
# Muzzle top (4 x 4), from the skull to the nose: the white band crosses under the eyes and runs down
# the edges, the brown nose between.
BRIDGE = """
    c4 c4 c4 c4
    c4 b3 b3 c4
    b4 b3 b3 b4
    b3 b3 b3 b3
"""
# Muzzle front (4 x 4): the brown nose, the dark nose pad and nostrils, the white lips.
NOSE = """
    b3 b2 b2 b3
    d2 d1 d1 d2
    c4 d0 d0 c4
    c3 c4 c4 c3
"""


def crown(p):
    """The tuft carries on over the skull's top between the horns: its front half, the middle four columns."""
    front = (p.z - p.z.min()) / max(p.z.max() - p.z.min(), 1e-6)
    return np.where((p.ny > 0.3) & (front < 0.5) & (np.abs(p.x) < 2), 3.4 - front * 1.6 + (p.ny > 0.8) * 0.3, np.nan)


# The calf's muzzle front (4 x 3): no X yet, the nose pad and nostrils.
NOSE_YOUNG = """
    s2 s3 s3 s2
    d2 d1 d1 d2
    .. d0 d0 ..
"""
# Skull side, from its front edge back: the brow, the eye, the pale ring under it.
EYE_RIGHT = """
    b3 b3 ..
    d0 d2 ..
    c4 c4 ..
"""
# Shut: the lid in the coat's own colour, a step darker, over the lash line.
SHUT_RIGHT = """
    {lid} {lid} ..
    b2 b2 ..
    c4 c4 ..
"""
LID = {(None, None): "s1", ("young", None): "s1", (None, "winter"): "g1", ("young", "winter"): "g3"}


def clumps(rule, spread=0.65, scale=1.7, seed=0):
    """A rule for Sheet.shade that paints `rule` in calm clumps: about half of the texels at its own step, the rest a
    step lighter or darker in patches some texels across, uneven and without single dots."""
    def clumped(p):
        value = np.asarray(rule(p), dtype=np.float64)
        return np.floor(value + 0.5 + np.clip((p.noise(scale, seed) - 0.5) / 0.17 * spread, -1, 1))
    return clumped


def coat(p):
    base = 3.2
    base += (p.ny > 0.5) * 0.5                       # tops
    base -= (p.ny < -0.5) * 0.7                      # bottoms
    base -= (p.nz > 0.5) * 0.3                       # backs
    base += np.clip((p.y - 13) / 12, -0.5, 0.3)      # a little lighter up the back, darker to the belly
    base -= np.isin(p.cube, LEGS) * np.clip((8 - p.y) / 10, 0, 1) * 0.5   # legs a little darker towards the hooves
    return np.clip(base, 1.6, 3.7)


def ear_inside(p):
    """The ear's front face is its inside: brown in the middle, pale at the rim."""
    return np.where((p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1), 3.0, np.nan)


def horn(p):
    """Ridges across the horn, every second row; the tips smooth and a step darker."""
    tip = np.char.startswith(p.cube.astype(str), "horn_tip")
    ridge = (p.fy % 2 == 0) & ~tip
    return np.clip(1.0 + ridge * 1.0 + (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - tip * 0.6, 0, 3)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.6 + (p.nz < -0.5) * 0.6 + p.y * 0.3, np.nan)


def tail_tuft(p):
    return 0.7 + (p.ny > 0.5) * 0.6


def side_template(sheet, cube, grid, at_row):
    """A template on the right side face, placed from its front edge, and its mirror on the left."""
    east = [i for i in range(len(sheet.texels.x)) if sheet.texels.cube[i] == cube and sheet.texels.face[i] == "east"]
    front = min(east, key=lambda i: sheet.texels.z[i])
    width = int(sheet.texels.fw[front])
    first = sheet.texels.fx[front] == 0
    cols = len(grid.strip().splitlines()[0].split())
    if not first:
        grid = "\n".join(" ".join(reversed(line.split())) for line in grid.strip().splitlines())
    return grid, (0 if first else width - cols, at_row)


FRONT_CUBES = ("neck", "skull", "muzzle", "ear_right", "ear_left")
SHOULDER = -1.5   # z: the sandy or, in winter, brown front reaches back to here at mid height, further over the withers


def in_front(p):
    """Head, neck and shoulders, with a ragged border across the chest that runs back over the withers; the forelegs
    carry it on only where they lie in the chest."""
    border = SHOULDER + 5 * (p.noise(2.2, 21) - 0.5) + (p.y - 13) * 0.35
    return np.isin(p.cube, FRONT_CUBES) | ((p.cube != "tail") & (p.z < border) & (p.y > 8 + 2.5 * (p.noise(2, 5) - 0.5)))


def sandy(p):
    """Head, neck and shoulders a warmer sand, still light: the coat's shading on the sand ramp (4 shades)."""
    return np.where(in_front(p), np.clip(coat(p) * 0.8 - 0.6, 1.0, 2.4), np.nan)


WHITE_FROM = 4.0   # z: in winter the hindquarters behind this stay white, with a ragged border
BESIDE_LEGS = 0.0  # z: in winter the chest's sides are brown down to the belly in front of this
KNEES = 5.3        # y: the calf's winter coat runs down its legs to here


def winter(p, young=False):
    """Grey-brown over the body, darker brown on head, neck and shoulders; legs, belly line and hindquarters stay white
    (nan: left as painted), but for the top of the forelegs and the chest beside
    them, brown as far down as they swing past each other. The calf's is a lighter grey-brown all over, down its legs to the knees and hocks."""
    base, ragged = coat(p) * 1.1 + 0.2, 2.5 * (p.noise(2, 5) - 0.5)
    if young:
        return np.where(p.y > KNEES + ragged, np.clip(base + 0.8, 2.2, 4.8), np.nan)
    foreleg = np.char.startswith(p.cube.astype(str), "front_leg")
    beside = (p.cube == "chest") & (p.z < BESIDE_LEGS) & (p.ny > -0.5)
    white = (p.y < np.where(foreleg, 5.5 + 0.5 * ragged, np.where(beside, 0, 8.5 + ragged))) | (p.z > WHITE_FROM + 4 * (p.noise(2.5, 33) - 0.5)) | (p.cube == "tail")
    return np.where(white & ~np.isin(p.cube, FRONT_CUBES), np.nan, np.clip(base - in_front(p) * 1.3, 0.8, 4.0))


def paint(model, blink=False, form=None, coat=None):
    """Paint the main texture or a form's, in the summer coat or the winter one; with blink=True the
    same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())       # the calf has no horns
    young = form == "young"
    if young:
        sheet.shade(SAND, clumps(lambda p: np.clip(globals()["coat"](p) * 0.8 - 0.6, 1.0, 2.4)))
    else:
        sheet.shade(COAT, clumps(lambda p: globals()["coat"](p)))
        sheet.shade(SAND, clumps(sandy))
    if coat == "winter":
        sheet.shade(GREY, clumps(lambda p: winter(p, young), spread=0.9))
    sheet.shade(BROWN, ear_inside, cubes=["ear_right", "ear_left"])
    horns = [c for c in HORNS if c in have]
    if horns:
        sheet.shade(DARK, break_up(horn, shift=0.2, speckle=0.02), cubes=horns)
    sheet.shade(DARK, break_up(hoof, shift=0.5, speckle=0.02), cubes=list(SHINS))
    sheet.shade(DARK, clumps(tail_tuft, scale=1.8), cubes="tuft")
    ramps = {"b": BROWN, "c": COAT, "d": DARK, "g": GREY, "s": SAND}
    if young:
        sheet.feature("muzzle", "north", NOSE_YOUNG, ramps)
    else:
        sheet.shade(BROWN, break_up(crown, shift=0.5, speckle=0.0), cubes="skull", faces="up")
        sheet.feature("skull", "north", FACE, ramps)
        sheet.feature("muzzle", "up", BRIDGE, ramps)
        sheet.feature("muzzle", "north", NOSE, ramps)
    grid, at = side_template(sheet, "skull", SHUT_RIGHT.format(lid=LID[form, coat]) if blink else EYE_RIGHT, 1)
    sheet.feature("skull", "east", grid, ramps, at=at, mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
