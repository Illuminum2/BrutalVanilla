"""The parrot's texture (a scarlet macaw), painted by rules in model space (docs/mobs/texturing.md).

Ramps:
  parrot_red (6, new)                    the scarlet body, head, tail and the wing's shoulder
  goblin_eye (3, ochre .. pale yellow)   the yellow band across the wing coverts
  parrot_blue (5, new)                   the flight feathers, the rump and the tail's tip
  eagle_white (4, cool grey .. cream)    the bare face and the pale upper bill
  heron_black (3)                        the lower bill, the hook's tip, the eye and the legs
  parrot_green (5, new)                  the green coat; the cyan coat's crown
  badger_grey (7)                        the grey coat (cockatiel)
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
GREEN = ramp("parrot_green")
GREY = ramp("badger_grey")

WINGS = ["wing_right", "wing_left"]
LEGS = ["leg_right", "leg_left"]
CREST = ["crest"]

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


# The coats (the card's [coats]): which ramp each region takes, with a step added to the main coat's
# rule (a 3-shade ramp sits lower). Main: the scarlet macaw. indigo: the hyacinth macaw, blue all over
# with a black bill and yellow round the eye and at the lower bill. green: the military macaw, green
# with a red forehead, blue flight feathers and a red tail tipped blue. cyan: the blue-and-yellow
# macaw, blue above, yellow below, a green crown and a black throat. grey: the cockatiel, grey with
# a yellow head and crest, an orange cheek and a white wing patch.
MAIN = {"body": (RED, 0), "rump": (BLUE, 0), "head": (RED, 0), "shoulder": (RED, 0), "coverts": (YELLOW, 0),
        "flights": (BLUE, 0), "tail": (RED, 0), "tip": (BLUE, 0), "upper": (WHITE, 0), "lower": (BLACK, 0),
        "hook": (WHITE, 0), "hook_tip": (BLACK, 0), "face": WHITE}
COATS = {
    None: MAIN,
    "indigo": {**MAIN, "body": (BLUE, 0), "head": (BLUE, 0), "shoulder": (BLUE, 0), "coverts": (BLUE, 0.6),
               "tail": (BLUE, -0.3), "upper": (BLACK, -1.4), "lower": (YELLOW, 0), "hook": (BLACK, -1.4), "face": None},
    "green": {**MAIN, "body": (GREEN, 0), "head": (GREEN, 0), "shoulder": (GREEN, 0), "coverts": (GREEN, 0.3),
              "tail": (RED, -0.5), "upper": (BLACK, -1.4), "hook": (BLACK, -1.4)},
    "cyan": {**MAIN, "body": (BLUE, 0.3), "head": (BLUE, 0.3), "shoulder": (BLUE, 0.3), "coverts": (BLUE, 0.3),
             "tail": (BLUE, 0), "upper": (BLACK, -1.4), "hook": (BLACK, -1.4)},
    "grey": {**MAIN, "body": (GREY, 0), "rump": (GREY, -0.5), "head": (YELLOW, -1.6), "shoulder": (GREY, 0),
             "coverts": (WHITE, -0.5), "flights": (GREY, -0.6), "tail": (GREY, -0.8), "tip": (GREY, -0.8),
             "upper": (WHITE, -1.0), "lower": (WHITE, -2.0), "hook": (WHITE, -1.0), "hook_tip": (WHITE, -2.0), "face": None},
}
# The face of the coats without the bare white face: indigo a yellow eye ring; grey an orange cheek
# under the eye on the yellow head (cockatiel).
RING_SIDE = """
    .. .. .. ..
    .. .. y2 e0
    .. .. .. y2
    .. .. .. ..
"""
RING_SHUT = """
    .. .. .. ..
    .. .. y2 y2
    .. .. .. y2
    .. .. .. ..
"""
CHEEK_SIDE = """
    .. .. .. ..
    .. .. .. e0
    .. .. o5 o4
    .. .. .. ..
"""
CHEEK_SHUT = """
    .. .. .. ..
    .. .. .. y2
    .. .. o5 o4
    .. .. .. ..
"""


def chest(p):
    """The torso's underside and front: the blue-and-yellow macaw's yellow breast and belly."""
    return ((p.ny < -0.5) | (p.nz < -0.5)) & (p.z < 2.5)


def paint(model, blink=False, coat=None):
    c = COATS[coat]
    tone = lambda key, rule: (c[key][0], lambda p: rule(p) + c[key][1])
    sheet = Sheet(model.read())
    ramp_, rule = tone("body", plumage)
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="torso")
    ramp_, rule = tone("head", plumage)
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="skull")
    ramp_, rule = tone("rump", lambda p: 3.0 + lit(p) - (p.joint < 1))
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="torso", where=rump)

    band = wing_band
    ramp_, rule = tone("shoulder", lambda p: 3.0 + lit(p) * 0.5 - (p.joint < 1))
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes=WINGS, where=lambda p: band(p) == 0)
    ramp_, rule = tone("coverts", lambda p: 1.5 + lit(p) * 0.5)
    if c["coverts"][0] is YELLOW:
        sheet.shade(ramp_, break_up(rule, shift=1.0), cubes=WINGS, where=lambda p: band(p) == 1)
    else:
        sheet.shade(ramp_, within(break_up(lambda p: rule(p) + 1.5, shift=1.0), 1, 4), cubes=WINGS, where=lambda p: band(p) == 1)
    ramp_, rule = tone("flights", lambda p: 2.4 + lit(p) * 0.5 - (np.where(p.face == "down", p.fx == 0, p.fx >= p.fw - 1)) * 0.8)
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes=WINGS, where=lambda p: band(p) == 2)

    # The tail: scarlet, blue over its last three texels (the long feathers' blue tips)
    tip = lambda p: p.z > 8.5
    ramp_, rule = tone("tail", lambda p: 3.0 + lit(p) * 0.6 - (p.joint < 1))
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="tail")
    ramp_, rule = tone("tip", lambda p: 2.8 + lit(p) * 0.5)
    sheet.shade(ramp_, within(break_up(rule, shift=1.0), 1, 4), cubes="tail", where=tip)

    # The bill: pale horn above, the black lower mandible on its bottom row and underside; the
    # hook's tip dark at the bottom front. Smooth horn: a small shift and no speckle.
    lower = lambda p: (p.face == "down") | ((p.face != "up") & (p.fy == p.fh - 1))
    ramp_, rule = tone("upper", lambda p: 2.4 + (p.ny > 0.5) * 0.6 - (p.joint < 1) * 0.8)
    sheet.shade(ramp_, within(break_up(rule, shift=0.6, speckle=0), 2, 3), cubes="bill")
    sheet.shade(c["lower"][0], 1 + c["lower"][1], cubes="bill", where=lower)
    # The hook: pale horn, its tip (the bottom row) dark
    ramp_, rule = tone("hook", lambda p: 2.5 + (p.ny > 0.5) * 0.6)
    sheet.shade(ramp_, within(break_up(rule, shift=0.6, speckle=0), 2, 3), cubes="hook")
    sheet.shade(c["hook_tip"][0], 1 + c["hook_tip"][1], cubes="hook", where=lower)

    # Legs: dark grey scaled skin, the toes one step lighter at the bottom row
    sheet.shade(BLACK, within(break_up(lambda p: 0.6 + (p.fy >= p.fh - 1) * 0.6 - (p.joint < 1), shift=0.6, speckle=0.03), 0, 1),
                cubes=LEGS)

    # The cockatiel's crest (a part of the grey coat only; painted yellow in every texture)
    sheet.shade(YELLOW, break_up(lambda p: 1.3 + (p.fy < 1) * 0.6, shift=0.6), cubes=CREST)

    if coat == "green":       # the red forehead: the skull's front row and the front of its top
        sheet.shade(RED, within(break_up(lambda p: 3.0 + lit(p) * 0.5, shift=0.8), 2, 4), cubes="skull",
                    where=lambda p: ((p.face == "north") & (p.fy < 1)) | ((p.face == "up") & (p.z < p.z.min() + 1)))
    if coat == "cyan":        # yellow below, a green crown, a black throat
        sheet.shade(YELLOW, within(break_up(lambda p: 1.4 + lit(p) * 0.5, shift=1.0), 1, 2), cubes="torso", where=chest)
        sheet.shade(GREEN, within(break_up(lambda p: 3.0, shift=0.8), 2, 4), cubes="skull", where=lambda p: p.face == "up")
        sheet.shade(BLACK, 1, cubes="skull", where=lambda p: p.face == "down")

    if c["face"] is WHITE:
        sheet.feature("skull", "east", SHUT_SIDE if blink else FACE_SIDE, {"w": WHITE, "e": BLACK}, at=(0, 0), mirror=True)
        sheet.feature("skull", "north", FACE_FRONT, {"w": WHITE}, at=(0, 0), mirror=True)
    elif coat == "indigo":
        sheet.feature("skull", "east", RING_SHUT if blink else RING_SIDE, {"y": YELLOW, "e": BLACK}, at=(0, 0), mirror=True)
    else:
        sheet.feature("skull", "east", CHEEK_SHUT if blink else CHEEK_SIDE, {"y": YELLOW, "o": RED, "e": BLACK},
                      at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
