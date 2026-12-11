"""The parrot's texture (a scarlet macaw), painted by rules in model space (docs/mobs/texturing.md).

Ramps:
  parrot_red (6, new)                    the scarlet body, head, tail and the wing's shoulder
  goblin_eye (3, ochre .. pale yellow)   the yellow band across the wing coverts
  parrot_blue (5, new)                   the flight feathers, the rump and the tail's tip
  eagle_white (4, cool grey .. cream)    the bare face and the pale upper bill
  heron_black (3)                        the lower bill, the hook's tip, the eye and the legs
Light from the top left; tops lighter, bottoms and backs darker; one step darker where boxes meet;
break_up everywhere, sides differ.

Positions: the body is tipped up and the wings folded at rest, so the wing and tail are painted by
the texel's place on its own box (p.fx, p.fy), which stays with the box when it moves.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

RED = ramp("parrot_red")
YELLOW = ramp("goblin_eye")
BLUE = ramp("parrot_blue")
WHITE = ramp("eagle_white")
BLACK = ramp("heron_black")

WINGS = ["wing_right", "wing_left"]
LEGS = ["leg_right", "leg_left"]

# The skull's side (east face, 4 long x 4 high, the front column last; feature(mirror=True) puts the
# same on the west face): the bare white face over the front two columns, rows 1-3, the dark eye in
# its front column at row 1 (face grid in build.py). Blinking: the white eyelid over the eye.
FACE_SIDE = """
    .. .. .. ..
    .. w2 w3 e0
    .. w2 w3 w3
    .. .. w2 w2
"""
SHUT_SIDE = """
    .. .. .. ..
    .. w2 w3 w2
    .. w2 w3 w3
    .. .. w2 w2
"""
# The skull's front (north face, 4 wide x 4 high): the bare face round the corners, the bill below
# in the middle two columns, rows 2-3 (hidden behind it).
FACE_FRONT = """
    .. .. .. ..
    w3 .. .. w3
    w3 .. .. w3
    w2 .. .. w2
"""


def within(rule, lo, hi):
    """A broken-up rule kept to the steps lo..hi of its ramp, so the texture stays under 16 colours
    (the clip outside break_up: inside it the noise would add steps again)."""
    return lambda p: np.clip(rule(p), lo, hi)


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def plumage(p):
    """The scarlet body and head: the midtone, shaded by orientation, darker at the joints."""
    return 3.3 + lit(p) - (p.joint < 1) * 1.0


def rump(p):
    """The pale blue rump: the torso's back end, where the tail starts."""
    return (p.nz > 0.5) | (p.ny < -0.5) & (p.z > 2.5)


def wing_band(p):
    """Which band of the spread wing a texel is in, on its large faces (span along fx from the
    shoulder, chord along fy, row 0 the leading edge): 0 red shoulder, 1 yellow coverts, 2 blue
    flight feathers. The outer half of the span is all flight feathers."""
    big = np.isin(p.face, ["up", "down"])
    down = p.face == "down"                          # the outer face when folded: it runs tip to shoulder, trailing to leading edge
    edge = np.where(down, p.fh - 1 - p.fy, p.fy)
    span = np.where(down, p.fw - 1 - p.fx, p.fx)
    band = np.where(edge < 1, 0, np.where(edge < 2, 1, 2))
    band = np.where(span >= 4, 2, band)
    band = np.where(span < 1, 0, band)               # the shoulder, 1 of it inside the body
    return np.where(big, band, 2)                    # the edges: the flight feathers' blue


def paint(model, blink=False, coat=None):
    sheet = Sheet(model.read())
    sheet.shade(RED, within(break_up(plumage), 1, 4), cubes=["torso", "skull"])
    sheet.shade(BLUE, within(break_up(lambda p: 3.0 + lit(p) - (p.joint < 1)), 1, 4), cubes="torso", where=rump)

    band = wing_band
    sheet.shade(RED, within(break_up(lambda p: 3.0 + lit(p) * 0.5 - (p.joint < 1)), 1, 4), cubes=WINGS, where=lambda p: band(p) == 0)
    sheet.shade(YELLOW, break_up(lambda p: 1.5 + lit(p) * 0.5, shift=1.0), cubes=WINGS, where=lambda p: band(p) == 1)
    sheet.shade(BLUE, within(break_up(lambda p: 2.4 + lit(p) * 0.5 - (np.where(p.face == "down", p.fx == 0, p.fx >= p.fw - 1)) * 0.8), 1, 4), cubes=WINGS,
                where=lambda p: band(p) == 2)

    # The tail: scarlet, blue over its last three texels (the long feathers' blue tips)
    tip = lambda p: p.z > 8.5
    sheet.shade(RED, within(break_up(lambda p: 3.0 + lit(p) * 0.6 - (p.joint < 1)), 1, 4), cubes="tail")
    sheet.shade(BLUE, within(break_up(lambda p: 2.8 + lit(p) * 0.5, shift=1.0), 1, 4), cubes="tail", where=tip)

    # The bill: pale horn above, the black lower mandible on its bottom row and underside; the
    # hook's tip dark at the bottom front. Smooth horn: a small shift and no speckle.
    sheet.shade(WHITE, within(break_up(lambda p: 2.4 + (p.ny > 0.5) * 0.6 - (p.joint < 1) * 0.8, shift=0.6, speckle=0), 2, 3),
                cubes="bill")
    sheet.shade(BLACK, 1, cubes="bill", where=lambda p: (p.face == "down") | ((p.face != "up") & (p.fy == p.fh - 1)))
    # The hook: pale horn, its tip (the bottom row) dark
    sheet.shade(WHITE, within(break_up(lambda p: 2.5 + (p.ny > 0.5) * 0.6, shift=0.6, speckle=0), 2, 3), cubes="hook")
    sheet.shade(BLACK, 1, cubes="hook", where=lambda p: (p.face == "down") | ((p.face != "up") & (p.fy == p.fh - 1)))

    # Legs: dark grey scaled skin, the toes one step lighter at the bottom row
    sheet.shade(BLACK, within(break_up(lambda p: 0.6 + (p.fy >= p.fh - 1) * 0.6 - (p.joint < 1), shift=0.6, speckle=0.03), 0, 1),
                cubes=LEGS)

    sheet.feature("skull", "east", SHUT_SIDE if blink else FACE_SIDE, {"w": WHITE, "e": BLACK}, at=(0, 0), mirror=True)
    sheet.feature("skull", "north", FACE_FRONT, {"w": WHITE}, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
