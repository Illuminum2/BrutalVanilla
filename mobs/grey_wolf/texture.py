"""The grey wolf's texture, painted by rules in model space (docs/mobs/texturing.md).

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

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left"]
TAIL_PIVOT = (12, 6)   # y, z of the tail's pivot: the tip is what lies more than 6.5 from it

# Head front, 6 x 6, from the model's face grid: the pale brow on row 1, the eyes on row 2 (y 13),
# columns 0-1 and 4-5, amber with the dark pupil inside; rows 3-5 beside the muzzle are pale cheek.
EYE = """
    c3 c3
    e2 d0
"""
LID = """
    c3 c3
    f2 f1
"""
# Muzzle front, 4 x 3: the black nose on the grey bridge, the pale lips with the dark mouth line.
NOSE = """
    f3 d0 d0 f3
    c3 d1 d1 c3
    c2 d1 d1 c2
"""
# Ear front (the inner ear, 2 x 3): pale fur inside a dark rim; row 0 at the top.
EAR_INNER = """
    d1 d1
    c3 d2
    c4 c2
"""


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


def saddle(p):
    """The darker grizzle over the back: the top and upper flanks of chest and rump, the tail's top."""
    torso = np.isin(p.cube, ["chest", "rump"]) & (p.y > 11.5 + 1.5 * p.noise(2.0, seed=5))
    tail = (p.cube == "tail") & (p.face == "south")   # the upper side of the hanging tail
    return torso & (p.ny > -0.5) & (p.nz < 0.5) | tail


def cream_area(p):
    """The pale underside and mask: belly, throat, the muzzle's sides and chin, the cheeks, inner legs."""
    torso = np.isin(p.cube, ["chest", "rump"])
    belly = torso & ((p.ny < -0.5) | ((p.y < 8) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5)   # the whole chest front: pale throat and breast
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    head = p.cube == "head"
    cheeks = head & (np.abs(p.nx) > 0.5) & (p.y < 12) & (p.z < -11)
    chin = head & (p.ny < -0.5)
    inner_legs = np.isin(p.cube, LEGS) & (np.abs(p.nx) > 0.5) & (np.sign(p.nx) != np.sign(p.x))
    return belly | throat | muzzle | cheeks | chin | inner_legs


def cream(p):
    return np.maximum(2.0, 2.8 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (p.y - 8) / 8)


def tawny(p):
    """The buff wash on the outer and front legs below the body and on the backs of the ears."""
    legs = np.isin(p.cube, LEGS) & (p.y < 6) & ~cream_area(p)
    ears = np.isin(p.cube, EARS) & (p.nz > 0.5)
    return legs | ears


def tail_tip(p):
    return np.hypot(p.y - TAIL_PIVOT[0], p.z - TAIL_PIVOT[1]) > 6.5


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(fur, shift=1.0))
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(FUR, break_up(lambda p: fur(p, mottle=0.0), shift=0.8, speckle=0.0), cubes="head",
                faces=["north", "east", "west"])
    sheet.shade(FUR, break_up(lambda p: fur(p) - 1.8, shift=1.2), where=saddle)
    sheet.shade(CREAM, break_up(cream, shift=0.6, speckle=0.0), where=cream_area)
    sheet.shade(CREAM, break_up(lambda p: 1.2 + (p.ny > 0.5) - (p.joint < 1) * 0.5, shift=0.8), where=tawny)
    sheet.shade(DARK, break_up(1.4, shift=0.6, speckle=0.0), cubes="tail", where=tail_tip)
    sheet.shade(DARK, break_up(1.8, shift=0.5, speckle=0.0), cubes=EARS, faces=["up", "east", "west"])
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("head", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": FUR},
                  at=(0, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK, "f": FUR})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
