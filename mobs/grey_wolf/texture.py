"""The grey wolf's textures, every model in every coat, painted by rules in model space
(docs/mobs/texturing.md).

Ramps (all reused): badger_grey (7 shades, 0 dark .. 6 light) for the grey coat, lynx_cream (5) for
the pale mask, throat, belly and inner legs, wolf_fur (7) for the buff wash on the lower legs,
lynx_dark (4) for the nose, the lips, the ear tips and the tail tip, goblin_eye (3, amber) for the
eyes. Light from the top left; tops lighter, bottoms and backs darker; darker where boxes meet; soft
clumps, no scattered texels. The saddle is a darker cape over the back and the top of the tail, its
lower edge drawn by hand (SADDLE_DEPTH), deepest behind the shoulders.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("badger_grey")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
GREY = ramp("ibex_grey")   # the old wolf's greyed muzzle and brows
SCAR = ramp("crocodile_tongue")   # the old wolf's healed skin

# The coats (the card's [coats]): the coat's ramp, a shift of the whole coat in its steps (on the
# 7-step scale), how much darker the saddle is, how much lighter the pale fur is (None: none, the
# coat's own ramp instead), the ramp and step of the wash on the lower legs, whether the tail's tip is
# dark, and the lid's two steps on the coat's ramp (the outer and the inner texel of the shut
# eye; on black, g: the grey ramp, or it would vanish).
COATS = {
    None: dict(fur="badger_grey", shift=0.6, saddle=-1.7, cream=0.0, wash=("wolf_fur", 4.4), tip=True, lid="f1 f0"),
    "black": dict(fur="badger_dark", shift=0.0, saddle=None, cream=None, wash=None, tip=False, lid="g2 g1"),
    "snow": dict(fur="badger_white", shift=0.5, saddle=None, cream=0.9, wash=None, tip=False, lid="f1 f0"),
    "rusty": dict(fur="lynx_fur", shift=0.0, saddle=-1.5, cream=0.0, wash=("lynx_fur", 4.4), tip=True, lid="f1 f0"),
    "winter": dict(fur="badger_grey", shift=1.3, saddle=-1.4, cream=0.4, wash=("wolf_fur", 5.0), tip=True, lid="f2 f1"),
}
# How far the saddle hangs down each flank, texels, from the chest's front to the rump's end.
SADDLE_DEPTH = {1: (1, 2, 3, 4, 3, 3, 2, 2, 3, 2, 1, 2, 1, 1), -1: (2, 2, 3, 3, 4, 2, 2, 3, 2, 2, 2, 1, 1, 2)}
# The forms: the pup is darker all over, without the saddle and the tawny legs; the old wolf has a
# greyed muzzle, cheeks and brows and two scars on the right side of its head.
FORMS = {None: dict(shift=0.0, plain=False), "old": dict(shift=0.0, plain=False), "young": dict(shift=-1.0, plain=True)}

GRAIN = 0   # the seed of the clumps, the one with the smallest plain patches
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
    {lid}
"""
# Muzzle front, 4 x 3 (the pup's 4 x 2): the black nose pad at the top, the pale lips, the mouth line.
NOSE = """
    f4 d0 d0 f4
    c3 c2 c2 c3
    c2 d2 d2 c2
"""
NOSE_SHORT = """
    f3 d0 d0 f3
    c2 c1 c1 c2
"""
# Ear front (the inner ear, 2 x 3; the pup's 2 x 2): pale fur inside a dark tip; row 0 at the top.
EAR_INNER = """
    d2 d2
    f2 c1
    c2 c3
"""
EAR_INNER_SHORT = """
    d2 d2
    c2 c3
"""
# The old wolf's scar on the right side of the head (6 x 6): one thin line of healed skin, aslant.
SCARS = """
    .. .. .. .. .. ..
    .. .. s2 .. .. ..
    .. .. .. s2 .. ..
    .. .. .. .. s2 ..
"""


class Shape:
    """Where this model's parts are, read once from the texels: the forms' bodies differ."""

    def __init__(self, p):
        chest, rump, head, tail = (p.cube == name for name in ("chest", "rump", "head", "tail"))
        tail |= p.cube == "tail_tip"
        self.drop = p.y[chest].min()                 # the body's underside
        self.rump_top = p.y[rump].max()
        self.chest_top = p.y[chest].max()
        self.front, self.back = p.z[chest].min(), p.z[rump].max()
        self.head_front, self.head_bottom = p.z[head].min(), p.y[head].min()
        self.half_width = p.x[chest].max() + 0.5
        self.ear_top = p.y[np.isin(p.cube, EARS)].max() + 0.5
        self.nose = p.z[p.cube == "muzzle"].min()
        self.tail_pivot = (self.rump_top + 0.5, p.z[rump].max() + 0.5)
        reach = np.hypot(p.y[tail] - self.tail_pivot[0], p.z[tail] - self.tail_pivot[1]).max()
        self.tail_tip = 0.75 * reach                # the outer quarter is the dark tip


def clumped(rule, shift=0.5):
    """A rule in soft clumps: shifted by broad noise (up to shift / 2 a step each way), then rounded."""
    return lambda p: np.round((rule(p) if callable(rule) else rule) + shift * (p.noise(3.5, seed=0) - 0.5))


def fur(p, mottle=1.0):
    """The grey coat everywhere: orientation, height, joints."""
    base = 3.3
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 9) / 10                           # lighter up, darker towards the belly
    base -= 0.6 * ((p.joint < 1) & (p.y > 2) & (p.cube != "neck"))  # occlusion where boxes meet (not at the feet)
    base -= 0.6 * ((p.cube == "head") & (p.ny > 0.5))  # the crown, darker than the brows
    base += mottle * (p.noise(4.0, seed=3) - 0.5)    # broad clouds about a step apart
    return base


def clumps(p, more=0):
    """The grizzle: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.4, seed=GRAIN + more)
    return 1.0 * (n > 0.6) - 1.0 * (n < 0.4)


def saddle(p, g):
    """The dark cape: the back's tops, down each flank to its drawn depth, the nape of the neck and the
    tail's upper side."""
    column = np.clip((p.z - g.front) / (g.back - g.front) * 13, 0, 13).round().astype(int)
    depth = np.where(p.x > 0, np.array(SADDLE_DEPTH[1])[column], np.array(SADDLE_DEPTH[-1])[column])
    top = np.where(p.cube == "rump", g.rump_top, g.chest_top) + 0.5
    torso = np.isin(p.cube, ["chest", "rump"]) & (p.y > top - depth) & (p.ny > -0.5)
    neck = (p.cube == "neck") & (p.ny > 0.5)
    tail = (p.cube == "tail") & (p.face == "up")   # the tail's upper side
    return torso | neck | tail


def tail_root(p, g):
    """The dark mark on the rump's top, narrowing towards the tail."""
    behind = g.back - p.z
    return (p.cube == "rump") & (p.ny > 0.5) & (behind < 4) & (np.abs(p.x) < np.where(behind < 2, 1, 2))


def cheeks(p, g):
    """The pale cheek, stepping down towards the throat."""
    behind = p.z - g.head_front
    return (p.cube == "head") & (np.abs(p.nx) > 0.5) & ((p.y < g.head_bottom + 2) & (behind < 2) | (p.y < g.head_bottom + 1) & (behind < 4))


def cream_area(p, g):
    """The pale underside and mask: belly, throat, the muzzle's sides and chin, the cheeks, inner legs."""
    torso = np.isin(p.cube, ["chest", "rump"])
    belly = torso & ((p.ny < -0.5) | ((p.y < g.drop + 1) & (np.abs(p.nx) > 0.5) & (p.z > g.front + 3) & (p.z < g.back - 3)))
    # The breast: pale between the shoulders, the coat goes round its edges and over its top.
    throat = np.isin(p.cube, ["chest", "neck"]) & (p.nz < -0.5) & (np.abs(p.x) < g.half_width - 1) & (p.y < g.chest_top - 1.5)
    throat &= p.y > g.drop + 2.5   # above the legs, which come through the breast in the run
    throat |= (p.cube == "neck") & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    chin = (p.cube == "head") & (p.ny < -0.5)
    inner_legs = np.isin(p.cube, LEGS) & (np.abs(p.nx) > 0.5) & (np.sign(p.nx) != np.sign(p.x))
    return belly | throat | muzzle | cheeks(p, g) | chin | inner_legs


def cream(p):
    return np.clip(2.8 + (p.ny > 0.5) - (p.ny < -0.5) * 0.4 - (p.joint < 1) * 0.5 + (p.y - 8) / 8 + 0.8 * clumps(p, more=100), 1.8, 3.2)


def wash(p, g):
    """The buff wash on the outer sides of the lower legs, its upper edge uneven."""
    return np.isin(p.cube, LEGS) & (p.y < g.drop - 3 + 2 * p.noise(1.5, seed=9)) & ~cream_area(p, g)


def grey_face(p, g):
    """The old wolf's greyed muzzle (all but its front, which carries the nose), cheeks and brows."""
    muzzle = (p.cube == "muzzle") & (p.nz > -0.5)
    brows = (p.cube == "head") & (p.nz < -0.5) & (p.y > g.head_bottom + 3) & (p.y < g.head_bottom + 5)
    return muzzle | cheeks(p, g) | brows


def nose_top(p, g):
    """The nose pad wraps onto the muzzle's top."""
    return (p.cube == "muzzle") & (p.ny > 0.5) & (p.z < g.nose + 1) & (np.abs(p.x) < 1)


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
    top = min(5, len(coat_ramp) - 1)
    on_coat = lambda rule, grain=0.9: (lambda p: np.clip((rule(p) + shift) * steps + grain * clumps(p), 1, top))   # five steps a coat
    pale = CREAM if c["cream"] is not None else coat_ramp

    sheet.shade(coat_ramp, clumped(on_coat(fur), shift=1.0))
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(coat_ramp, clumped(on_coat(lambda p: fur(p, mottle=0.0), grain=0.5), shift=0.4), cubes="head",
                faces=["north", "east", "west"])
    if c["saddle"] is not None and not f["plain"]:
        sheet.shade(coat_ramp, clumped(on_coat(lambda p: fur(p) + c["saddle"] - 0.7 * (p.ny > 0.5) - 1.2 * tail_root(p, g)), shift=1.3), where=lambda p: saddle(p, g))
    if c["cream"] is not None:
        sheet.shade(CREAM, clumped(lambda p: cream(p) + c["cream"] + f["shift"] * 0.5, shift=0.4),
                    where=lambda p: cream_area(p, g))
    else:   # no pale fur: the underside and mask a step lighter in the coat's own ramp
        sheet.shade(coat_ramp, clumped(on_coat(lambda p: fur(p, mottle=0.0) + 1.2), shift=0.6),
                    where=lambda p: cream_area(p, g))
    if c["wash"] and not f["plain"]:
        name, step = c["wash"]
        sheet.shade(ramp(name), clumped(lambda p: np.clip(step - (p.nz > 0.5) * 0.7 + 0.8 * clumps(p), step - 0.8, step + 0.4), shift=0.2), where=lambda p: wash(p, g))
    if form == "old":
        greyed, step = (FUR, 3.0) if coat == "black" else (GREY, 1.6)
        sheet.shade(greyed, clumped(lambda p: step + (p.ny > 0.5) - (p.ny < -0.5), shift=0.5),
                    where=lambda p: grey_face(p, g))
        sheet.feature("head", "east", SCARS, {"s": SCAR})
    if c["tip"]:
        sheet.shade(DARK, clumped(1.4, shift=0.6), cubes=["tail", "tail_tip"],
                    where=lambda p: np.hypot(p.y - g.tail_pivot[0], p.z - g.tail_pivot[1]) > g.tail_tip)
    sheet.shade(coat_ramp, on_coat(lambda p: 2.4 + (p.nz > 0.5) * 0.4), cubes=EARS)
    sheet.shade(DARK, 2, cubes=EARS, where=lambda p: p.y > g.ear_top - 1)
    sheet.shade(DARK, 0, where=lambda p: nose_top(p, g))
    short = form == "young"
    sheet.feature("ear_right", "north", EAR_INNER_SHORT if short else EAR_INNER, {"c": pale, "d": DARK, "f": coat_ramp}, mirror=True)
    sheet.feature("head", "north", LID.format(lid=c["lid"]) if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": pale, "f": coat_ramp, "g": FUR},
                  at=(0, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE_SHORT if short else NOSE, {"c": pale, "d": DARK, "f": coat_ramp})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
