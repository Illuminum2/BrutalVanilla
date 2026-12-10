"""The golden eagle's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (all existing, none new):
  bear_fur (7, 0 dark .. 6 light)        the dark-brown plumage, the tawny wing coverts and trousers
  bear_muzzle (5)                        a trace of the golden nape
  goblin_eye (3, ochre .. pale yellow)   the cere at the beak's base and the feet
  goblin_skin_black (6, near-black grey) the beak and its hook (one grey), talons and eye
  eagle_white (4, cool grey .. cream)    the juvenile coat's white wing patches and tail base
Light from the top left; tops lighter, bottoms and backs darker; one step darker where boxes meet;
break_up everywhere, sides differ.

Positions: the parts are rotated at rest (the body tipped up, the wings folded), so the regions on
the wings, tail and head are placed by the texel's place on its own box (p.fx, p.fy on the face),
which stays with the box when it moves.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
GOLD = ramp("bear_muzzle")
YELLOW = ramp("goblin_eye")
HORN = ramp("goblin_skin_black")
WHITE = ramp("eagle_white")

WINGS = ["wing_right", "wing_left"]
HANDS = ["wing_tip_right", "wing_tip_left"]
FINGERS = [f"finger_{n}_{s}" for n in range(3) for s in ("right", "left")]
LEGS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]

# The skull's side (east/west face, 4 long x 5 high): the eye in the front column, row 2, under a
# dark brow; the eye continues round the corner onto the front face (face grid in build.py).
# The front column of the east face is its last; feature(mirror=True) puts the same on the west face.
EYE_SIDE = """
    .. .. a1 a1
    .. .. .. e0
"""
EYE_FRONT = """
    a1
    e0
"""
# The back of the skull (south face, 4 wide x 5 high, top row first): the golden nape, a centred
# patch in three shades of gold over the lower three rows, the head's full width (notes 8, 9).
NAPE = """
    .. .. .. ..
    .. a2 a3 ..
    b0 b1 b0 b1
    b1 b2 b1 b0
    b0 b1 b0 b1
"""
SHUT_SIDE = """
    .. .. a1 a1
    .. .. .. a1
"""
SHUT_FRONT = """
    a1
    a1
"""


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def plumage(p):
    """The dark-brown body: shaded by orientation and joints, a little lighter on the back."""
    return 2.2 + lit(p) - (p.joint < 1) * 1.0


def wing(p):
    """The wings, by the texel's place on the spread wing: the large faces (the box's up and down)
    run along the span in fx and the chord in fy, row 0 the leading edge. Tawny coverts along the
    leading edge of the inner wing, dark flight feathers behind them, the hand darker still."""
    big = np.isin(p.face, ["up", "down"])
    inner = np.isin(p.cube, WINGS)
    coverts = big & inner & (p.fy < 2)
    value = 1.8 + coverts * 1.3 - np.isin(p.cube, HANDS) * 0.5
    return value + (p.ny > 0.5) * 0.7 - (p.joint < 1) * 1.0


def tail(p):
    """Dark tail with faint lighter bars across it."""
    along = p.fy                                    # the up and down faces: rows run along the tail
    bars = (along % 3 == 1)
    return 1.7 + bars * 0.8 + (p.ny > 0.5) * 0.5 - (p.joint < 1) * 0.5


def feathers(p):
    """The tail's feather ends (a plane; row 0 is the tip on both faces): four feathers by column,
    alternately a little lighter, the tip row darker (the adult's dark terminal band)."""
    column = np.floor(p.x + 2)
    return 1.6 + (column % 2) * 0.7 - (p.fy == 0) * 0.8 + (p.ny > 0.5) * 0.4


def ragged_tail(p):
    """The outer two feathers end a row short: a rounded, ragged fan."""
    column = np.floor(p.x + 2)
    return (p.fy == 0) & ((column == 0) | (column == 3))


def head(p):
    """The head: the body's brown, shaded the same way."""
    return 2.0 + lit(p) - (p.joint < 1)


def trousers(p):
    """Feathered legs, a lighter tawny brown than the body."""
    return 3.3 + lit(p) - (p.joint < 1)


def wing_patch(p):
    """The juvenile's white patches at the base of the flight feathers, near the wrist, on the wing's
    upper side only (the face towards the body when folded: hidden when perched, seen when soaring).
    At rest the span runs back along z (the wrist near z 3) and the chord down (leading edge on top)."""
    upper = p.face == "up"
    hand = np.isin(p.cube, HANDS) & (p.z < 4.6) & (p.y < 7.0)
    inner = np.isin(p.cube, WINGS) & (p.z > -0.2) & (p.y < 9.6)
    return upper & (hand | inner)


def juvenile(sheet):
    """The juvenile coat: white wing patches (seen in flight) and a white tail base with a broad
    dark end band (the feather plane), as the real juvenile."""
    sheet.shade(WHITE, break_up(lambda p: 2.3 - (p.joint < 1) * 0.8, shift=1.0), cubes=WINGS + HANDS, where=wing_patch)
    sheet.shade(WHITE, break_up(lambda p: 2.4 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) - (p.fy == 0) * 1.2 - (p.joint < 1),
                                shift=1.0), cubes="tail")
    sheet.shade(FUR, break_up(lambda p: 0.9 + (p.ny > 0.5) * 0.5, shift=0.8), cubes="tail_feathers")


def paint(model, blink=False, coat=None):
    sheet = Sheet(model.read())
    body = ["torso"]
    sheet.shade(FUR, break_up(plumage), cubes=body)
    sheet.shade(FUR, break_up(wing), cubes=WINGS + HANDS)
    # Fingers: the dark primary tips, one step darker at the very end
    sheet.shade(FUR, break_up(lambda p: 1.2 - (p.fx >= p.fw - 1) * 0.5, shift=0.8), cubes=FINGERS)
    sheet.shade(FUR, break_up(tail), cubes="tail")
    sheet.shade(FUR, break_up(feathers, shift=0.8), cubes="tail_feathers")
    sheet.clear(cubes="tail_feathers", where=ragged_tail)
    sheet.shade(FUR, break_up(head), cubes="skull")
    # The head is the body's brown; only a few dark-gold texels on the back of the neck (notes 3, 6, 7)
    sheet.feature("skull", "south", NAPE, {"a": FUR, "b": GOLD})
    sheet.shade(FUR, break_up(trousers), cubes=LEGS)
    # Feet: yellow scaled toes; talons dark on the front row (claws are uniform, so no break_up)
    sheet.shade(YELLOW, break_up(lambda p: 1.2 - (p.ny < -0.5), shift=0.6, speckle=0.03), cubes=FEET)
    sheet.shade(HORN, 0, cubes=FEET, faces="north")
    # Beak: grey horn; the yellow cere where it meets the skull
    # The beak is smooth horn, uniform as the animal's: one shade, its underside darker; the hook the same grey (note 11).
    sheet.shade(HORN, lambda p: 3 - (p.ny < -0.5) * 2, cubes="beak")
    sheet.shade(HORN, 3, cubes="hook")
    sheet.shade(YELLOW, 1, cubes="beak", where=lambda p: (p.joint < 1) & (p.ny > -0.5))
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, {"a": FUR, "e": HORN}, at=(0, 1), mirror=True)
    sheet.feature("skull", "north", SHUT_FRONT if blink else EYE_FRONT, {"a": FUR, "e": HORN}, at=(0, 1), mirror=True)
    if coat == "juvenile":
        juvenile(sheet)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
