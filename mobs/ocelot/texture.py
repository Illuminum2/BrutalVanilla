"""The ocelot's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (the lynx's, they fit): lynx_fur (7 shades, 0 dark .. 6 light) for the golden-tawny coat,
lynx_cream (5) for the belly, throat, chin, muzzle and the rims under the eyes, lynx_dark (4) for the
blotch rims, stripes, spots, tail rings and ear backs, goblin_eye (3, amber) for the eyes.

The markings: on the flanks chains of open blotches (a dark rim round a centre a step darker than the
coat), drawn out lengthwise in two bands; solid spots on the legs, the top of the back and the crown;
two dark stripes running back from each eye over the cheek and lines on the forehead; dark rings on
the tail and a dark tip; black ear backs with the pale spot. Light from the top left; tops lighter,
bottoms and backs darker; one shade darker where boxes meet; clumped noise everywhere, different on
the two flanks.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left"]
TAIL_ROOT = (9, 5)   # y, z of the tail's pivot

# Head front, 6 x 5, from the model's face grid: eyes on row 1 (y 9), columns 0-1 and 4-5, amber
# with the pupil inside; the pale rim under the eye.
EYE = """
    e2 d1
    c3 f3
"""
LID = """
    f2 f1
    c3 f3
"""
# Muzzle front, 4 x 2: the dark nose on the bridge, pale whisker pads beside it; the pale chin with
# the dark mouth line.
NOSE = """
    c3 d2 d2 c3
    c4 c2 c2 c4
"""
# Ear front (the inner ear, 2 x 2): pale fur inside a darker rim; row 0 at the top.
EAR_INNER = """
    d2 d2
    c2 c3
"""
# Ear back (2 x 2): black with the pale spot ocelots have there.
EAR_BACK = """
    d1 d1
    c3 d1
"""


def fur(p, mottle=0.8):
    """The golden coat everywhere: orientation, height, joints."""
    base = 3.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 7) / 8                            # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(5.0, seed=3) - 0.5)    # broad soft clouds about a step apart
    return base


def cream_area(p):
    """The pale underside and face: belly, throat, chin, muzzle, the legs' insides."""
    body = p.cube == "body"
    belly = body & ((p.ny < -0.5) | ((p.y < 5) & (np.abs(p.nx) > 0.5)))   # the bottom and the lowest row of the flanks
    throat = body & (p.nz < -0.5) & (p.y < 8)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    chin = (p.cube == "head") & (p.ny < -0.5)
    inner_legs = np.isin(p.cube, LEGS) & (p.nx * p.x < -0.1)               # the faces towards the mob's middle
    return belly | throat | muzzle | chin | inner_legs


def cream(p):
    return np.maximum(2.0, 2.7 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (p.y - 6) / 6)


def flank(p):
    return (p.cube == "body") & (np.abs(p.nx) > 0.5) & ~cream_area(p)


def chains(p):
    """The blotches on the flanks: two bands (y 5..7 and 7..9), the noise stretched lengthwise by
    sampling it at a third of the length, so the blotches run together into chains."""
    n = p.noise(1.8, seed=11)
    band = np.where(p.y < 7, 0.0, 0.17)              # the two bands differ, so the chains do not line up
    return flank(p) & ((n + band + np.sin(p.z * 0.9 + p.y * 2.2) * 0.12) > 0.55)


def blotch_rim(p):
    """The dark rim: the chain texels with a non-chain texel above, below or at either end."""
    inside = chains(p)
    edge = (p.y < 4.5) | (p.y > 8.5) | (np.sin(p.z * 1.6 + (p.y > 7) * 1.3) > 0.55)
    return inside & edge


def spots(p):
    """Solid spots on the back, the crown and the legs' outsides."""
    back = (p.cube == "body") & (p.ny > 0.5)
    crown = (p.cube == "head") & (p.ny > 0.5)
    legs = np.isin(p.cube, LEGS) & (p.y > 0.5) & ~cream_area(p)
    return (back | crown | legs) & (p.noise(1.3, seed=7) > 0.68)


def face_stripes(p):
    """Two dark stripes from each eye back over the cheek, and the forehead lines."""
    head = p.cube == "head"
    cheek = head & (np.abs(p.nx) > 0.5) & ((np.abs(p.y - 8.5) < 0.5) | (np.abs(p.y - 6.5) < 0.5)) & (p.z < -5)
    forehead = head & (p.nz < -0.5) & (p.y > 9.5) & (np.abs(p.x) < 2) & (np.abs(p.x) > 0.5)
    crown = head & (p.ny > 0.5) & (np.abs(p.x) < 2) & (np.abs(p.x) > 0.5) & (p.z < -6)
    return cheek | forehead | crown


def tail_rings(p):
    """Rings along the tail, closer towards the dark tip; the tail's underside stays pale between them."""
    d = np.hypot(p.y - TAIL_ROOT[0], p.z - TAIL_ROOT[1])
    return (d > 2) & ((np.sin(d * 1.45) > 0.6) | (d > 7.5))


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(fur, shift=1.0))
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(FUR, break_up(lambda p: fur(p, mottle=0.0), shift=0.8, speckle=0.0), cubes="head",
                faces=["north", "east", "west"])
    sheet.shade(CREAM, break_up(cream, shift=0.6, speckle=0.0), where=cream_area)
    sheet.shade(FUR, 2, where=chains)               # the blotch centres: one flat step, the flank keeps its 7 colours
    sheet.shade(DARK, 2, where=blotch_rim)          # one flat step: thin rims, the centres around them vary
    sheet.shade(DARK, 2, where=spots)
    sheet.shade(DARK, 1, where=face_stripes)
    sheet.shade(DARK, break_up(1.6, shift=0.5, speckle=0.0), cubes="tail", where=tail_rings)
    sheet.shade(DARK, break_up(1.6, shift=0.6, speckle=0.0), cubes=EARS, faces=["up", "east", "west"])
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("head", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": FUR},
                  at=(0, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
