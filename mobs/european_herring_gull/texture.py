"""The European herring gull's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (all existing, none new):
  badger_white (5, cool grey .. cream white)   head, breast, belly, tail
  heron_plumage (8, slate .. off-white)        the pale silver-grey back and wings (steps 3-5)
  skunk_black (6, near-black)                  the wing tips
  heron_bill (5, olive .. yellow)              the bill
  capercaillie_red (4)                         the red spot on the lower mandible
  crocodile_tongue (4, pink)                   legs and webbed feet
  heron_black (3)                              the eye
Light from the top left; tops lighter, bottoms and backs darker; one step darker where boxes meet;
break_up everywhere, sides differ.

Positions: the body is tipped up and the wings folded at rest, so the regions on the wings are
placed by the texel's place on its own box (p.fx, p.fy), which stays with the box when it moves.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")
GREY = ramp("heron_plumage")
BLACK = ramp("skunk_black")
BILL = ramp("heron_bill")
RED = ramp("capercaillie_red")
PINK = ramp("crocodile_tongue")
EYE = ramp("heron_black")

WINGS = ["wing_right", "wing_left"]
HANDS = ["wing_tip_right", "wing_tip_left"]
LEGS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]

# The skull's side (east/west face, 3 long x 3 high): the eye in the front column, top row
# (face grid in build.py). The front column of the east face is its last.
EYE_SIDE = """
    .. .. e0
"""
SHUT_SIDE = """
    .. .. w2
"""


def within(rule, low, high):
    """A rule kept to the ramp steps low..high, so the texture stays at 16 colours in all."""
    return lambda p: np.clip(rule(p), low, high + 0.99)


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def white(p):
    """The white head, breast, belly and tail: light, greyer underneath and where boxes meet."""
    return 3.4 + lit(p) * 0.7 - (p.joint < 1) * 0.8


def mantle(p):
    """The pale grey back: the torso's top only."""
    return 4.4 + (p.nz < -0.5) * 0.3 - (p.joint < 1) * 0.6


def wing(p):
    """The folded inner wing, pale grey; its trailing edge (the last chord row on the big faces, the
    folded wing's lower edge) is painted a darker grey on top of it."""
    return 4.2 + (p.ny > 0.5) * 0.5 - (p.joint < 1) * 0.7


def trailing_edge(p):
    big = np.isin(p.face, ["up", "down"])
    return big & (p.fy == p.fh - 1)


def tip(p):
    """The black hand, one step lighter towards the wrist."""
    return 1.5 + (p.fx < 1) * 0.6


def mirror_spot(p):
    """The white 'mirror' near the tip of the outermost primary: one texel on each big face, and the
    white feather tips on the end face."""
    big = np.isin(p.face, ["up", "down"])
    return (big & (p.fx == p.fw - 2) & (p.fy == 0))


def gonys(p):
    """The red spot on the lower mandible's sides, the front texel (the front column is the east
    face's last and the west face's first)."""
    return ((p.face == "east") & (p.fx == p.fw - 1)) | ((p.face == "west") & (p.fx == 0))


def paint(model, blink=False, coat=None):
    sheet = Sheet(model.read())
    sheet.shade(WHITE, within(break_up(white, shift=1.0), 2, 4), cubes=["torso", "skull", "tail"])
    sheet.shade(GREY, within(break_up(mantle, shift=1.0), 3, 5), cubes="torso", where=lambda p: p.ny > 0.5)
    # The back of the neck: white on the back's front row, fading through mid grey (note 2). The top
    # face's rows run from the tail (row 0) to the neck (row 4, under the skull).
    sheet.shade(WHITE, 3, cubes="torso", faces="up", where=lambda p: (p.fy == 3) & (p.fx >= 1) & (p.fx <= 2))
    sheet.shade(GREY, 4, cubes="torso", faces="up",
                where=lambda p: ((p.fy == 3) & ((p.fx == 0) | (p.fx == 3))) | ((p.fy == 2) & (p.fx >= 1) & (p.fx <= 2)))
    sheet.shade(GREY, within(break_up(wing, shift=1.0), 3, 5), cubes=WINGS + HANDS)
    sheet.shade(GREY, 2, cubes=WINGS, where=trailing_edge)   # the darker grey lower edge of the folded wing (note 2)
    sheet.shade(BLACK, within(break_up(tip, shift=0.5, speckle=0.0), 1, 2), cubes=HANDS)
    sheet.shade(WHITE, 3, cubes=HANDS, where=mirror_spot)
    # The bill is smooth horn: a small shift; the lower mandible a step darker, the red gonys spot
    # on its sides one texel behind the tip.
    sheet.shade(BILL, break_up(lambda p: 3.5 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) * 0.5, shift=0.4, speckle=0.0), cubes="beak")
    sheet.shade(BILL, break_up(lambda p: 3.3, shift=0.4, speckle=0.0), cubes="bill")
    sheet.shade(RED, 3, cubes="bill", where=gonys)
    sheet.shade(PINK, break_up(lambda p: 2.3 + lit(p) * 0.4 - (p.joint < 1) * 0.6, shift=0.6, speckle=0.0), cubes=LEGS + FEET)
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, {"e": EYE, "w": WHITE}, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
