"""The griffon vulture's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (all existing, none new):
  marmot_fur (8, 0 dark .. 7 sandy)      the plumage: sandy-buff body and coverts, dark flight feathers and tail; the iris
  badger_white (5, cool grey .. cream)   the white down of the head and neck, the neck greyer (bare skin); the eyelids
  lynx_cream (5)                         the pale ruff round the neck's base
  boar_tusk (4)                          the pale horn bill
  badger_grey (7)                        the grey legs and feet, the cere, the eye and the claws
  red_deer_coat (7)                      the juvenile coat's darker rufous-brown plumage
Light from the top left; tops lighter, bottoms and backs darker; one step darker where boxes meet;
the coat in calm clumps, the wings' feathers from hand-drawn maps.

Positions: the body is tipped up and the wings folded at rest, so regions on the wings and tail are
placed by the texel's place on its own face (p.fx, p.fy), which stays with the box when it moves.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

# Only the steps used, so the sheet keeps to 16 colours (check): step 0 of each list is the first named.
FUR = ramp("marmot_fur")[1:7]          # marmot_fur 1..6
WHITE = ramp("badger_white")[1:5]      # badger_white 1..4
RUFF = ramp("lynx_cream")[3:5]         # lynx_cream 3..4
HORN = ramp("boar_tusk")[1:3]          # boar_tusk 1..2
GREY = [ramp("badger_grey")[i] for i in (0, 3)]      # dark claws and eye; mid grey
RUFOUS = ramp("red_deer_coat")

WINGS = ["wing_right", "wing_left"]
HANDS = ["wing_tip_right", "wing_tip_left"]
LEGS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]

# Where the neck leaves the torso, at rest: (0, 10, -7) in the body's level frame, turned up 30 degrees
# about the hips (0, 6, 1).
_a = np.radians(30)
NECK_BASE = np.array([0.0, 6 + 4 * np.cos(_a) + 8 * np.sin(_a), 1 + 4 * np.sin(_a) - 8 * np.cos(_a)])
RUFF_RADIUS = 3.0     # the ruff's down on the torso: texels this close to the neck's base

# The skull's side (east/west face, 5 long x 3 high, the front column last): the pupil in row 1, front column, going
# round the corner onto the front face (face grid in build.py), the brown iris behind it, a grey brow above.
EYE_SIDE = """
    .. .. .. a1 a1
    .. .. a2 f5 e0
"""
EYE_FRONT = """
    a1
    e0
"""
SHUT_SIDE = """
    .. .. .. a1 a1
    .. .. a2 a0 a0
"""
SHUT_FRONT = """
    a1
    a0
"""

# The wings' large faces, steps of FUR: a row per texel of the chord from the leading edge, a column per texel of the
# span from the shoulder out. ABOVE is seen in flight, BELOW lies outside on the folded wing, its leading edge on top:
# sandy coverts with paler tips, then the dark flight feathers.
ARM_ABOVE = """
    334433
    444543
    545444
    454554
    344543
    324332
    222312
    121211
"""
HAND_ABOVE = """
    332211
    432110
    322101
    211010
    110100
    101010
    010000
"""
ARM_BELOW = """
    444334
    455443
    445454
    344543
    453434
    233342
    112221
    101110
"""
HAND_BELOW = """
    332211
    432110
    321101
    211010
    110100
    101010
    010000
"""


def drawn(p, rows):
    """A map's step at each texel of a wing's large face, both wings alike (a face's row 0 is the trailing edge)."""
    grid = np.array([[int(step) for step in row] for row in rows.split()])
    right = np.char.endswith(p.cube.astype(str), "right")
    return grid[(p.fh - 1 - p.fy).astype(int), np.where(right, p.fw - 1 - p.fx, p.fx).astype(int)]


def calm(rule, shift=1.4, scale=2.5, seed=0):
    """A rule in quiet clumps: the noise moves the borders between steps, no texel is scattered."""
    return lambda p: np.floor(rule(p) + shift * (p.noise(scale, seed) - 0.5) + 0.5)


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def ruff(p):
    """The torso texels round the neck's base."""
    d = np.sqrt((p.x - NECK_BASE[0]) ** 2 + (p.y - NECK_BASE[1]) ** 2 + (p.z - NECK_BASE[2]) ** 2)
    return d < RUFF_RADIUS + 0.8 * p.noise(2, 7)


def plumage(p, base=4.0):
    """The sandy body: shaded by orientation and height; the breast, the box's underside tipped to the front, keeps its colour."""
    return base + np.maximum(lit(p), -0.3) * 0.4 + np.minimum((p.y - 12) / 8, 0) + (p.noise(2.0, 5) - 0.5) * (2.2 + (p.ny < -0.5) * 1.8)


def wing(p):
    """The wings: the maps on the two large faces, the thin edges in the step of the feathers beside them."""
    shoulder = np.isin(p.cube, WINGS) & np.isin(p.face, ["east", "west"])
    value = np.where(shoulder | (p.face == "north"), 3.0, 1.0)
    for cubes, above, below in ((WINGS, ARM_ABOVE, ARM_BELOW), (HANDS, HAND_ABOVE, HAND_BELOW)):
        for face, rows in (("up", above), ("down", below)):
            here = np.isin(p.cube, cubes) & (p.face == face)
            value[here] = drawn(p[here], rows)
    return value


def head(p, base):
    """White down, greyer under the chin and on the nape."""
    return base + lit(p) * 0.6 - (p.nz > 0.5) * 0.3


def neck(p, base):
    """The long neck: sparse white down over grey skin, greyer than the head."""
    return base + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8


def cere(p):
    """The beak's hind texel, on its top and sides."""
    hind = {"up": p.fy == 0, "east": p.fx == 0, "west": p.fx == p.fw - 1}
    return np.any([(p.face == face) & row for face, row in hind.items()], axis=0)


def paint(model, blink=False, coat=None):
    sheet = Sheet(model.read())
    young = coat == "juvenile"
    fur = [RUFOUS[i] for i in (0, 1, 2, 2, 3, 4)] if young else FUR      # the young bird's plumage: rufous, a step darker
    ruff_ramp = FUR if young else RUFF
    sheet.shade(fur, calm(plumage), cubes="torso")
    # The ruff: pale cream (the young bird's brown, of long pointed feathers), its down spread onto the chest round it
    ruff_base = 3.0 if young else 0.6
    sheet.shade(ruff_ramp, calm(lambda p: ruff_base + lit(p) * 0.5, shift=1.4, scale=1.5), cubes="ruff")
    sheet.shade(ruff_ramp, calm(lambda p: ruff_base - 0.4 + lit(p) * 0.5), cubes="torso", where=ruff)
    sheet.shade(fur, wing, cubes=WINGS + HANDS)
    # The tail: short and dark, a little lighter on top
    sheet.shade(fur, calm(lambda p: 0.7 + (p.ny > 0.5) * 0.7, shift=1.0), cubes="tail")
    sheet.shade(WHITE, calm(lambda p: head(p, 2.0 if young else 2.6), shift=0.8), cubes="skull")
    sheet.shade(WHITE, calm(lambda p: neck(p, 0.9 if young else 1.4), shift=0.9, scale=2.0), cubes="neck")
    # Legs: the thighs feathered, grey below; feet grey, claws dark on the front
    sheet.shade(GREY, 1, cubes=LEGS + FEET)
    sheet.shade(fur, calm(lambda p: 3.0 - (p.fy == 2) * 0.6), cubes=LEGS, where=lambda p: (p.fy < 3) & (np.abs(p.ny) < 0.5))
    sheet.shade(GREY, 0, cubes=FEET, faces="north")
    # The bill: smooth pale horn (the young bird's dark grey), its underside and the hook's tip darker; the grey cere
    # where it meets the skull
    bill, pale = (GREY, 0) if young else (HORN, 1)
    sheet.shade(bill, lambda p: pale - (p.ny < -0.5), cubes="beak")
    sheet.shade(bill, lambda p: pale - (p.ny < -0.5) - ((np.abs(p.ny) < 0.5) & (p.fy == 1)), cubes="hook")
    sheet.shade(GREY, 1, cubes="beak", where=cere)
    eye = {"a": WHITE, "e": GREY, "f": FUR}
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, eye, at=(0, 0), mirror=True)
    sheet.feature("skull", "north", SHUT_FRONT if blink else EYE_FRONT, eye, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
