"""The ocelot's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (the lynx's, they fit): lynx_fur (7 shades, 0 dark .. 6 light) for the golden-tawny coat,
lynx_cream (5) for the belly, throat, chin, muzzle and the rims under the eyes, lynx_dark (4) for the
blotch rims, stripes, spots, tail rings and ear backs, goblin_eye (3, amber) for the eyes.

The markings: along the upper flank a chain of open rosettes drawn out lengthwise (a dark rim round a
centre a step darker than the coat, open at the back end), small solid spots below them towards the
belly; lines of short dashes along the back; solid spots down the legs and on the crown;
two dark stripes running back from each eye over the cheek and lines on the forehead; even dark rings
along the whole tail and a dark tip; black ear backs with the pale spot. Light from the top left; tops lighter,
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
# The kitten's body lies lower: its heights are lifted to the adult's before the rules read them
# (the body 2 lower, the head 3), its head sits 1 further back, and its tail starts at y 6, z 4 (the
# adult's at y 9, z 5). Its markings are blurred: the blotch rims and spots a step paler (dark 3 for
# 2), the blotch centres a step nearer the coat.
FORMS = {False: {"body_lift": 0, "head_lift": 0, "head_back": 0, "tail_root": (9, 5), "tail_tip": 7.5, "body_top": 9, "mark": 2, "centre": 2},
         True: {"body_lift": 2, "head_lift": 3, "head_back": 1, "tail_root": (6, 4), "tail_tip": 4, "body_top": 8, "mark": 3, "centre": 3}}
form = FORMS[False]   # set by paint()
HEAD = ["head", "muzzle", "ear_right", "ear_left"]


def height(p):
    """The texel's height as on the adult."""
    return p.y + np.where(np.isin(p.cube, HEAD), form["head_lift"], form["body_lift"])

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
    base += (height(p) - 7) / 8                            # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (height(p) > 2)                # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(5.0, seed=3) - 0.5)    # broad soft clouds about a step apart
    return base


def cream_area(p):
    """The pale underside and face: belly, throat, chin, muzzle, the legs' insides."""
    body = p.cube == "body"
    belly = body & ((p.ny < -0.5) | ((height(p) < 5) & (np.abs(p.nx) > 0.5)))   # the bottom and the lowest row of the flanks
    throat = body & (p.nz < -0.5) & (height(p) < 8)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    chin = (p.cube == "head") & (p.ny < -0.5)
    inner_legs = np.isin(p.cube, LEGS) & (p.nx * p.x < -0.1)               # the faces towards the mob's middle
    return belly | throat | muzzle | chin | inner_legs


def cream(p):
    return np.maximum(2.0, 2.7 + (p.ny > 0.5) - (p.ny < -0.5) * 0.7 - (p.joint < 1) * 0.5 + (height(p) - 6) / 6)


def flank(p):
    return (p.cube == "body") & (np.abs(p.nx) > 0.5) & ~cream_area(p)


def flank_grid(p):
    """The flank texel's row counted down from the body's top (0 = top row) and its place in the
    rosette chain: column within a period of 5 texels along the length, the two flanks shifted by 2
    so they differ, as on the animal."""
    row = np.floor(form["body_top"] - height(p))
    u = np.mod(np.floor(p.z) + np.where(p.x > 0, 2, 0), 5)
    return row, u


def chains(p):
    """The centres of the rosettes: one chain of open rosettes, 3 texels high and 4 long, drawn out
    lengthwise along the upper flank (rows 0 to 2); the centre row a step darker than the coat."""
    row, u = flank_grid(p)
    return flank(p) & (row == 1) & (u >= 1) & (u <= 3)


def blotch_rim(p):
    """The dark rims: a dash above and a shorter one below each rosette, closed at the front end and
    open at the back, so the rosettes run on into each other as a chain; below the chain, on the
    lowest coat row, small solid spots set between the rosettes (the flank's pattern breaks into
    spots towards the belly)."""
    row, u = flank_grid(p)
    top = (row == 0) & (u >= 1) & (u <= 3)
    front_end = (row == 1) & (u == 0)
    bottom = (row == 2) & (u >= 1) & (u <= 2)
    spots_low = (row == 3) & (u == 4)
    return flank(p) & (top | front_end | bottom | spots_low)


def spots(p):
    """Solid spots: on the back short dashes along the length in two staggered lines either side of
    the spine; on the legs' outsides, fronts and backs small spots set diagonally down the leg; on
    the crown from the noise."""
    back = (p.cube == "body") & (p.ny > 0.5) & (np.abs(np.abs(p.x) - 1.5) < 0.1) \
        & (np.mod(np.floor(p.z) + np.where(p.x > 0, 2, 0), 4) < 2)
    crown = (p.cube == "head") & (p.ny > 0.5) & (p.noise(1.3, seed=7) > 0.68)
    across = np.where(np.abs(p.nx) > 0.5, np.floor(p.z), np.floor(p.x))
    legs = np.isin(p.cube, LEGS) & (np.abs(p.ny) < 0.5) & (p.y > 1) \
        & ~cream_area(p) & (np.mod(np.floor(height(p)) + across, 3) == 0)
    return back | crown | legs


def face_stripes(p):
    """Two dark stripes from each eye back over the cheek, and the forehead lines."""
    head = p.cube == "head"
    cheek = head & (np.abs(p.nx) > 0.5) & ((np.abs(height(p) - 8.5) < 0.5) | (np.abs(height(p) - 6.5) < 0.5)) & (p.z - form["head_back"] < -5)
    forehead = head & (p.nz < -0.5) & (height(p) > 9.5) & (np.abs(p.x) < 2) & (np.abs(p.x) > 0.5)
    crown = head & (p.ny > 0.5) & (np.abs(p.x) < 2) & (np.abs(p.x) > 0.5) & (p.z - form["head_back"] < -6)
    return cheek | forehead | crown


def tail_rings(p):
    """Dark rings one texel wide, every second texel from 2 out from the root, and a dark tip."""
    d = np.hypot(p.y - form["tail_root"][0], p.z - form["tail_root"][1])
    return (d > 2) & ((np.mod(np.floor(d), 2) == 1) | (d > form["tail_tip"]))


def paint(model, blink=False, young=False):
    """Paint the main texture, or the kitten's with young=True; with blink=True the same with the
    eyes shut."""
    global form
    form = FORMS[young]
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(fur, shift=1.0))
    # The face carries the features' colours: its fur varies less, so it stays within 7 colours.
    sheet.shade(FUR, break_up(lambda p: fur(p, mottle=0.0), shift=0.8, speckle=0.0), cubes="head",
                faces=["north", "east", "west"])
    sheet.shade(CREAM, break_up(cream, shift=0.6, speckle=0.0), where=cream_area)
    sheet.shade(FUR, form["centre"], where=chains)             # the blotch centres: one flat step, the flank keeps its 7 colours
    sheet.shade(DARK, form["mark"], where=blotch_rim)        # one flat step: thin rims, the centres around them vary
    sheet.shade(DARK, form["mark"], where=spots)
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
