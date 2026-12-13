"""The grey wolf's textures, every model in every coat, painted by rules in model space
(docs/mobs/texturing.md).

Ramps (all reused): lynx_fur_grey (7 shades, 0 dark .. 6 light) for the grizzled grey coat,
lynx_cream (5) for the pale mask, throat, belly and inner legs and, in its two darker steps, the
tawny wash on the legs and behind the ears, lynx_dark (4) for the saddle tips, the nose, the lips,
the ear rims and the tail tip, goblin_eye (3, amber) for the eyes. Light from the top left; tops
lighter, bottoms and backs darker; one shade darker where boxes meet; clumped noise everywhere,
different on the two flanks. The saddle is a darker grizzle over the back and the top of the tail,
broken by noise into clumps rather than a hard edge.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur_grey")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
GREY = ramp("ibex_grey")   # the old wolf's greyed muzzle and brows

# The coats (the card's [coats]): the coat's ramp, a shift of the whole coat in its steps (on the
# 7-step scale), and which of the main coat's markings it has.
COATS = {
    None: dict(fur="lynx_fur_grey", shift=0.0, saddle=-1.8, cream=True, tawny=True, tip=True),
    "black": dict(fur="badger_dark", shift=0.0, saddle=None, cream=False, tawny=False, tip=False),
    "snow": dict(fur="badger_white", shift=0.5, saddle=None, cream=True, tawny=False, tip=False),
    "rusty": dict(fur="lynx_fur", shift=0.0, saddle=-1.8, cream=True, tawny=True, tip=True),
    "winter": dict(fur="lynx_fur_grey", shift=0.8, saddle=-1.2, cream=True, tawny=True, tip=True),
}
# The forms: the pup is darker all over, without the saddle and the tawny legs; the old wolf has a
# greyed muzzle, cheeks and brows and two scars on the right side of its head.
FORMS = {None: dict(shift=0.0, plain=False), "old": dict(shift=0.0, plain=False), "young": dict(shift=-1.0, plain=True)}

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left"]

# Head front, from the model's face grid: the pale brow on row 1, the eyes on row 2, columns 0-1
# and 4-5, amber with the dark pupil inside; the rows beside the muzzle are pale cheek.
EYE = """
    c3 c3
    e2 d0
"""
LID = """
    c3 c3
    f2 f1
"""
# Muzzle front, 4 x 3 (the pup's 4 x 2: its first two rows): the black nose on the grey bridge, the
# pale lips with the dark mouth line.
NOSE = """
    f3 d0 d0 f3
    c3 d1 d1 c3
    c2 d1 d1 c2
"""
NOSE_SHORT = """
    f3 d0 d0 f3
    c2 d1 d1 c2
"""
# Ear front (the inner ear, 2 x 3; the pup's 2 x 2): pale fur inside a dark rim; row 0 at the top.
EAR_INNER = """
    d1 d1
    c3 d2
    c4 c2
"""
EAR_INNER_SHORT = """
    d1 d2
    c4 c2
"""
# The old wolf's scars on the right side of the head (6 x 6): two short dark lines, aslant.
SCARS = """
    .. .. d2 .. .. ..
    .. .. .. d2 .. ..
    .. .. .. .. .. ..
    .. d2 .. .. .. ..
    .. .. d2 .. .. ..
"""


class Shape:
    """Where this model's parts are, read once from the texels: the forms' bodies differ."""

    def __init__(self, p):
        chest, rump, head, tail = (p.cube == name for name in ("chest", "rump", "head", "tail"))
        self.drop = p.y[chest].min()                 # the body's underside
        self.rump_top = p.y[rump].max()
        self.head_front, self.head_bottom = p.z[head].min(), p.y[head].min()
        self.tail_pivot = (self.rump_top - 1, p.z[rump].max())
        reach = np.hypot(p.y[tail] - self.tail_pivot[0], p.z[tail] - self.tail_pivot[1]).max()
        self.tail_tip = 0.712 * reach               # the outer 29 % is the dark tip (6.5 of 9.1 on the main model)


def fur(p, mottle=0.8):
    """The grey coat everywhere: orientation, height, joints."""
    base = 3.3
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 9) / 10                           # lighter up, darker towards the belly
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(4.0, seed=3) - 0.5)    # the grizzle: broad clouds about a step apart
    return base


def saddle(p, g):
    """The darker grizzle over the back: the top and upper flanks of chest and rump, the tail's top."""
    torso = np.isin(p.cube, ["chest", "rump"]) & (p.y > g.rump_top - 1.5 + 1.5 * p.noise(2.0, seed=5))
    tail = (p.cube == "tail") & (p.face == "south")   # the upper side of the hanging tail
    return torso & (p.ny > -0.5) & (p.nz < 0.5) | tail


def cheeks(p, g):
    return (p.cube == "head") & (np.abs(p.nx) > 0.5) & (p.y < g.head_bottom + 2) & (p.z < g.head_front + 1)


def cream_area(p, g):
    """The pale underside and mask: belly, throat, the muzzle's sides and chin, the cheeks, inner legs."""
    torso = np.isin(p.cube, ["chest", "rump"])
    belly = torso & ((p.ny < -0.5) | ((p.y < g.drop + 1) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5)   # the whole chest front: pale throat and breast
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    chin = (p.cube == "head") & (p.ny < -0.5)
    inner_legs = np.isin(p.cube, LEGS) & (np.abs(p.nx) > 0.5) & (np.sign(p.nx) != np.sign(p.x))
    return belly | throat | muzzle | cheeks(p, g) | chin | inner_legs


def cream(p):
    return np.maximum(2.0, 2.8 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (p.y - 8) / 8)


def tawny(p, g):
    """The buff wash on the outer and front legs below the body and on the backs of the ears."""
    legs = np.isin(p.cube, LEGS) & (p.y < g.drop - 1) & ~cream_area(p, g)
    ears = np.isin(p.cube, EARS) & (p.nz > 0.5)
    return legs | ears


def grey_face(p, g):
    """The old wolf's greyed muzzle (all but its front, which carries the nose), cheeks and brows."""
    muzzle = (p.cube == "muzzle") & (p.nz > -0.5)
    brows = (p.cube == "head") & (p.nz < -0.5) & (p.y > g.head_bottom + 3) & (p.y < g.head_bottom + 5)
    return muzzle | cheeks(p, g) | brows


def paint(model, blink=False, coat=None, form=None):
    """Paint one model's texture in one coat; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    shape = {}

    def probe(p):
        shape["g"] = Shape(p)
        return np.nan                               # paints nothing
    sheet.shade(FUR, probe)
    g = shape["g"]
    c, f = COATS[coat], FORMS[form]
    coat_ramp = ramp(c["fur"])
    steps = (len(coat_ramp) - 1) / 6                # the rules are written on a 7-step ramp
    shift = c["shift"] + f["shift"]
    on_coat = lambda rule: (lambda p: (rule(p) + shift) * steps)
    pale = CREAM if c["cream"] else coat_ramp

    sheet.shade(coat_ramp, break_up(on_coat(fur), shift=1.0))
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(coat_ramp, break_up(on_coat(lambda p: fur(p, mottle=0.0)), shift=0.8, speckle=0.0), cubes="head",
                faces=["north", "east", "west"])
    if c["saddle"] is not None and not f["plain"]:
        sheet.shade(coat_ramp, break_up(on_coat(lambda p: fur(p) + c["saddle"]), shift=1.2), where=lambda p: saddle(p, g))
    if c["cream"]:
        sheet.shade(CREAM, break_up(lambda p: cream(p) + f["shift"] * 0.5, shift=0.6, speckle=0.0),
                    where=lambda p: cream_area(p, g))
    else:   # no pale fur: the underside and mask a step lighter in the coat's own ramp
        sheet.shade(coat_ramp, break_up(on_coat(lambda p: fur(p, mottle=0.0) + 1.2), shift=0.6, speckle=0.0),
                    where=lambda p: cream_area(p, g))
    if c["tawny"] and not f["plain"]:
        sheet.shade(CREAM, break_up(lambda p: 1.2 + (p.ny > 0.5) - (p.joint < 1) * 0.5, shift=0.8),
                    where=lambda p: tawny(p, g))
    if form == "old":
        sheet.shade(GREY, break_up(lambda p: 1.6 + (p.ny > 0.5) - (p.ny < -0.5), shift=0.6, speckle=0.0),
                    where=lambda p: grey_face(p, g))
        sheet.feature("head", "east", SCARS, {"d": DARK})
    if c["tip"]:
        sheet.shade(DARK, break_up(1.4, shift=0.6, speckle=0.0), cubes="tail",
                    where=lambda p: np.hypot(p.y - g.tail_pivot[0], p.z - g.tail_pivot[1]) > g.tail_tip)
    sheet.shade(DARK, break_up(1.8, shift=0.5, speckle=0.0), cubes=EARS, faces=["up", "east", "west"])
    short = form == "young"
    sheet.feature("ear_right", "north", EAR_INNER_SHORT if short else EAR_INNER, {"c": pale, "d": DARK}, mirror=True)
    sheet.feature("head", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": pale, "f": coat_ramp},
                  at=(0, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE_SHORT if short else NOSE, {"c": pale, "d": DARK, "f": coat_ramp})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
