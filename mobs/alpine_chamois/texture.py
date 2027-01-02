"""The chamois's texture, painted by rules in model space (docs/texturing.md).

Ramps: bear_fur (7 shades, 0 dark .. 6 light) for the tawny summer coat, badger_white (5) for the
white face and throat, panda_brown (4) for the dark eye stripes, back stripe, legs and tail,
skunk_black (6) for the horns, hooves, eyes and nose. The winter coat paints the coat in panda_brown
and the dark parts in skunk_black, the face still white; the kid's coat is most of a step paler and
fuzzier (more uneven).
Tops lighter, bottoms and backs darker, in calm clumps that run on across the seams.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
WHITE = ramp("badger_white")
DARK = ramp("panda_brown")
BLACK = ramp("skunk_black")

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")

# The face: E the eye, d the dark stripe from the horn through it to the mouth, w white, .. the coat, which
# starts where the neck covers the skull in some pose. The front's outer column, then the side from its front edge back.
CHEEK = {None: """
    w3 w2 d2 .. ..
    d2 d2 w2 .. ..
    E  w2 w2 .. ..
    d2 .. .. .. ..
    w2 .. .. .. ..
""", "young": """
    w3 w2 .. ..
    d2 d2 .. ..
    E  .. .. ..
    w2 .. .. ..
"""}
FRONT = {None: ("w3", "d2", "E", "d2", "w2"), "young": ("w3", "d2", "E", "w2")}
JOWL = """
    .. .. ..
    d2 .. ..
    d2 d2 ..
"""   # the muzzle's side, from the skull forward (the adult's): the stripe runs out at the corner of the mouth
EYE, SHUT = "b0", "d1"   # the lid: a step darker than the stripe
# Muzzle front (2 x 3): the black nose pad in the lowest two rows.
NOSE = """
    .. ..
    b1 b1
    b0 b0
"""


def clumped(rule, steps, spread=0.65):
    """The rule in calm clumps: about half of the texels at its own step, the rest a step lighter or darker in patches
    some texels across, uneven and without single dots."""
    def painted(p):
        value = np.floor(np.asarray(rule(p), dtype=np.float64) + 0.5 + np.clip((p.noise(1.7, 0) - 0.5) / 0.17 * spread, -1, 1))
        return np.clip(value, 0.0, steps - 1.0)
    return painted


def summer_coat(p):
    neck = p.cube == "neck"
    base = 4.1
    base += (p.ny > 0.5) * 0.7                       # tops
    base -= (p.ny < -0.5) * np.where(neck, 0.5, 1.5)   # bottoms; the neck's is the sloping throat
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += np.where(neck, 0.0, np.clip((p.y - 10) / 8, -0.7, 0.4))   # lighter up the back, darker to the belly
    base -= np.char.startswith(p.cube.astype(str), "ear") * 0.4
    return np.clip(base, 2.0, 5.4)


def face(p):
    """White on the front of the skull and the muzzle, and a white throat patch that narrows down the neck."""
    head = (p.cube == "skull") & ((p.nz < -0.5) | (p.ny < -0.5) | (p.ny > 0.5) & (p.fh - p.fy <= 2)) | (p.cube == "muzzle")
    down = p.y.max(where=p.cube == "neck", initial=0) - p.y   # texels below the neck's top
    throat = (p.cube == "neck") & ((p.nz < -0.5) | (p.ny < -0.5)) & (down < np.where(np.abs(p.x) < 1, 6.5, 5.2))
    light = 2.9 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.9 - (np.abs(p.nx) > 0.5) * 0.4
    return np.where(head | throat, np.clip(light, 2.0, 4.0), np.nan)


def dark_parts(top):
    """Back stripe, dark legs below y `top`, tail and ear tips."""
    def rule(p):
        back = np.isin(p.cube, ["chest", "rump", "neck"]) & (p.ny > 0.5) & (np.abs(p.x) < 1)
        legs = np.isin(p.cube, LEGS) & (p.y < top + p.noise(1.0, 11) * 1.5)
        tail = p.cube == "tail"
        tips = np.char.startswith(p.cube.astype(str), "ear") & (p.fy == 0)
        shade = 2.0 + (p.ny > 0.5) * 0.3 - (p.nz > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.2 - legs * np.clip((4 - p.y) / 4, 0, 1)
        return np.where(back | legs | tail | tips, np.clip(shade, 1.0, 2.9), np.nan)
    return rule


def horn(p):
    """Glossy black: dark and ringed on the upright boxes, paler over the hook to the worn tip."""
    segment = np.array([int(c.split("_")[1]) if c.startswith("horn_") else 0 for c in p.cube.astype(str)])
    ring = (segment == 1) & (p.fy % 2 == 1)
    return np.clip(1.6 + segment * 0.6 - ring * 0.9 - (p.nz > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.4, 1.0, 3.0)


def hoof(p):
    return np.where(p.y < 1, 1.0 + (p.nz < -0.5) * 0.6, np.nan)


def kid_coat(p):
    """Paler: most of a step up the ramp."""
    return np.clip(summer_coat(p) + 0.8, 3.2, 5.6)


def winter_coat(p, base):
    """The same light and shade on the 4-shade dark ramp; the mane's tips a little lighter."""
    mane = p.cube == "coat_winter_mane"
    return np.clip(base(p) * 0.6 - 0.6 + mane * (p.ny > 0.5) * 0.3, 0.6, 2.8)


def winter_dark(rule):
    """The dark parts one ramp darker (skunk_black), at the same steps."""
    return lambda p: rule(p) + 0.6


def paint_face(sheet, form, blink):
    """The stripe, the eye and the white cheek, drawn on the skull's front and sides and the muzzle."""
    eye = SHUT if blink else EYE
    ramps = {"b": BLACK, "d": DARK, "w": WHITE}
    # The mob's right side is the east face; find its front column by position, not by guess.
    p = sheet.texels
    east = [i for i in range(len(p.x)) if p.cube[i] == "skull" and p.face[i] == "east"]
    from_front = p.fx[min(east, key=lambda i: p.z[i])] == 0
    turned = lambda grid: "\n".join(" ".join(reversed(line.split())) for line in grid.strip().splitlines())
    cheek = CHEEK[form].replace("E ", eye)
    sheet.feature("skull", "east", cheek if from_front else turned(cheek), ramps, mirror=True)
    sheet.feature("skull", "north", "\n".join(FRONT[form]).replace("E", eye), ramps, mirror=True)
    if form != "young":
        sheet.feature("muzzle", "east", turned(JOWL) if from_front else JOWL, ramps, mirror=True)
        sheet.feature("muzzle", "north", NOSE, ramps)
    else:
        sheet.feature("muzzle", "north", "\n".join(NOSE.strip().splitlines()[1:]), ramps)   # 2 high: the nose pad alone


def paint(model, blink=False, form=None, coat=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())
    horns = sorted(c for c in have if c.startswith("horn_"))
    base = kid_coat if form == "young" else summer_coat
    dark = dark_parts(3.5 if form == "young" else 5.5)
    if coat == "winter":
        sheet.shade(DARK, clumped(lambda p: winter_coat(p, base), len(DARK), spread=0.5))
        sheet.shade(BLACK, clumped(winter_dark(dark), len(BLACK), spread=0.3))
    else:
        sheet.shade(FUR, clumped(base, len(FUR), spread=1.1 if form == "young" else 0.65))
        sheet.shade(DARK, clumped(dark, len(DARK), spread=0.4))
    sheet.shade(WHITE, clumped(face, len(WHITE), spread=0.4), cubes=["skull", "muzzle", "neck"])
    sheet.shade(BLACK, break_up(horn, shift=0.2), cubes=horns)
    sheet.shade(BLACK, hoof, cubes=list(LEGS))
    paint_face(sheet, form, blink)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
