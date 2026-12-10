"""The griffon vulture's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (all existing, none new):
  marmot_fur (8, 0 dark .. 7 sandy)      the plumage: sandy-buff body and coverts, dark flight feathers and tail
  badger_white (5, cool grey .. cream)   the white down of the head and neck, the neck greyer (bare skin)
  lynx_cream (5)                         the pale ruff round the neck's base
  boar_tusk (4)                          the pale horn bill
  badger_grey (7)                        the grey legs and feet, the cere, the eye and the claws
  red_deer_coat (7)                      the juvenile coat's darker rufous-brown plumage
Light from the top left; tops lighter, bottoms and backs darker; one step darker where boxes meet;
break_up everywhere, sides differ.

Positions: the body is tipped up and the wings folded at rest, so regions on the wings and tail are
placed by the texel's place on its own face (p.fx, p.fy), which stays with the box when it moves.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

# Only the steps used, so the sheet keeps to 16 colours (check): step 0 of each list is the first named.
FUR = ramp("marmot_fur")[1:7]          # marmot_fur 1..6
WHITE = ramp("badger_white")[2:5]      # badger_white 2..4
RUFF = ramp("lynx_cream")[3:5]         # lynx_cream 3..4
HORN = ramp("boar_tusk")[1:3]          # boar_tusk 1..2
GREY = [ramp("badger_grey")[i] for i in (0, 3, 4)]   # dark claws and eye; mid grey; light grey
RUFOUS = ramp("red_deer_coat")

WINGS = ["wing_right", "wing_left"]
HANDS = ["wing_tip_right", "wing_tip_left"]
FINGERS = ["fingers_right", "fingers_left"]
LEGS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]

# Where the neck leaves the torso, at rest: (0, 10, -7) in the body's level frame, turned up 30 degrees
# about the hips (0, 6, 1).
_a = np.radians(30)
NECK_BASE = np.array([0.0, 6 + 4 * np.cos(_a) + 8 * np.sin(_a), 1 + 4 * np.sin(_a) - 8 * np.cos(_a)])
RUFF_RADIUS = 3.6     # the ruff: torso texels this close to the neck's base

# The skull's side (east/west face, 4 long x 4 high, the front column last): brow in row 0, the eye in row 1, front
# column, continuing round the corner onto the front face (face grid in build.py); a grey brow above it.
EYE_SIDE = """
    .. .. a0 a0
    .. .. .. e0
"""
EYE_FRONT = """
    a0
    e0
"""
SHUT_SIDE = """
    .. .. a0 a0
    .. .. .. a0
"""
SHUT_FRONT = """
    a0
    a0
"""


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def ruff(p):
    """The torso texels round the neck's base."""
    d = np.sqrt((p.x - NECK_BASE[0]) ** 2 + (p.y - NECK_BASE[1]) ** 2 + (p.z - NECK_BASE[2]) ** 2)
    return d < RUFF_RADIUS + 0.8 * p.noise(2, 7)


def plumage(p, base=4.0):
    """The sandy body: shaded by orientation and height, darker towards the belly, darker at joints."""
    return base + lit(p) * 0.8 + (p.y - 12) / 6 - (p.joint < 1) * 1.0


def wing(p, light=4.4, dark=0.6):
    """The wings by the texel's place on the spread wing: the large faces (up and down) run along the
    span in fx and the chord in fy, row 0 the leading edge. Sandy coverts on the front half of the
    inner wing, the dark flight feathers behind them, the hand dark."""
    big = np.isin(p.face, ["up", "down"])
    inner = np.isin(p.cube, WINGS)
    coverts = inner & (~big | (p.fy < p.fh * 0.5 + 1.5 * p.noise(2, 3) - 0.7))
    value = np.where(coverts, light, dark + 0.6 * inner)
    return value + (p.ny > 0.5) * 0.6 - (p.joint < 1) * 1.0


def finger_gap(p):
    """The finger plane: five separate primaries, 1 wide with 1-texel gaps across the chord, the
    outer ones shorter, the middle ones longest; transparent elsewhere."""
    row = p.fy                                   # across the chord, row 0 the leading edge
    length = np.select([row == 0, row == 2, row == 4, row == 6], [3, 4, 4, 3], 0)   # symmetric across the chord, so both faces of the plane clear the same texels
    out = np.where(p.face == "down", p.fw - 1 - p.fx, p.fx)   # along the span from the hand: the underside runs the other way (note 4)
    return (row % 2 == 1) | (out >= length)


def head(p, base=1.3):
    """White down, a little greyer under the chin and where it meets the neck."""
    return base + lit(p) * 0.6 - (p.joint < 1) * 0.7


def neck(p, base=0.4):
    """The long neck: sparse white down over grey skin, greyer than the head."""
    return base + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.8


def paint(model, blink=False, coat=None):
    sheet = Sheet(model.read())
    young = coat == "juvenile"
    body_ramp = RUFOUS if young else FUR
    sheet.shade(body_ramp, break_up(lambda p: plumage(p, 3.2 if young else 4.0)), cubes="torso")
    # The ruff round the neck's base: pale cream (the young bird's brown, of long pointed feathers)
    if young:
        sheet.shade(FUR, break_up(lambda p: 2.6 + lit(p) * 0.6, shift=1.2), cubes="torso", where=ruff)
    else:
        sheet.shade(RUFF, break_up(lambda p: 0.6 + lit(p) * 0.6, shift=1.0), cubes="torso", where=ruff)
    sheet.shade(body_ramp, break_up(lambda p: wing(p, 3.6 if young else 4.4, 1.2 if young else 0.6)), cubes=WINGS + HANDS)
    sheet.shade(FUR, break_up(lambda p: 0.2 + (p.ny > 0.5) * 0.5 - (p.fx >= 2) * 0.4, shift=0.8), cubes=FINGERS)
    sheet.clear(cubes=FINGERS, where=finger_gap)
    # The tail: short and dark, a little lighter on top
    sheet.shade(FUR, break_up(lambda p: 0.5 + (p.ny > 0.5) * 0.7 - (p.joint < 1) * 0.6, shift=0.8), cubes="tail")
    sheet.shade(WHITE, break_up(lambda p: head(p, 0.6 if young else 1.3), shift=0.7), cubes="skull")
    sheet.shade(WHITE, break_up(lambda p: neck(p, 0.2 if young else 0.4), shift=0.7), cubes="neck")
    # Legs: grey, the thigh feathers sandy on the top rows; feet grey, claws dark on the front
    sheet.shade(GREY, break_up(lambda p: 1.6 + lit(p) * 0.5, shift=0.6, speckle=0.03), cubes=LEGS)
    sheet.shade(body_ramp, break_up(lambda p: plumage(p, 3.0)), cubes=LEGS, where=lambda p: (p.fy < 2) & (np.abs(p.ny) < 0.5))
    sheet.shade(GREY, break_up(lambda p: 1.3 - (p.ny < -0.5) * 0.5, shift=0.6, speckle=0.03), cubes=FEET)
    sheet.shade(GREY, 0, cubes=FEET, faces="north")       # the claws: uniform dark horn
    # The bill: smooth pale horn, uniform as the animal's (the young bird's dark grey); underside darker;
    # the grey cere where it meets the skull
    bill = GREY if young else HORN
    sheet.shade(bill, lambda p: (0 if young else 1) - (p.ny < -0.5), cubes="beak")
    sheet.shade(bill, 0 if young else 1, cubes="hook")
    sheet.shade(GREY, 1, cubes="beak", where=lambda p: (p.joint < 1) & (p.ny > -0.5))
    eye = {"a": WHITE, "e": GREY}
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, eye, at=(0, 0), mirror=True)
    sheet.feature("skull", "north", SHUT_FRONT if blink else EYE_FRONT, eye, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
