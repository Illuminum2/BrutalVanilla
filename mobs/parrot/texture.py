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

Positions: the body is tipped up and the wings folded at rest, so the wing is painted from the
hand-drawn map WING, looked up along the tipped body's own line (on_wing): red shoulder, yellow band,
blue flight feathers.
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
SHANKS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]
CREST = ["crest"]

# The skull's side (east face, 4 long x 4 high, the front column last; feature(mirror=True) puts the
# same on the west face): the bare white face from the bill to behind the dark eye, the red cheek
# feathers closing under it. Blinking: the lid, two steps darker than the bare skin round it.
FACE_SIDE = """
    .. .. .. ..
    .. w2 e0 w3
    .. w2 w3 w3
    .. .. .. w2
"""
SHUT_SIDE = FACE_SIDE.replace("e0", "w1")
# The skull's front (north face): the bare face round the corners, either side of the bill.
FACE_FRONT = """
    .. .. .. ..
    w3 .. .. w3
    w3 .. .. w3
    w2 .. .. w2
"""
# The wing (span from the shoulder left to right, chord from the leading edge down): r the shoulder, y the
# coverts, b the flight feathers, each a step of that region's ramp. Drawn as a macaw's: the bands run
# slanting, so they show in order along the folded wing and as leading edge, bar and trailing edge spread.
WING = """
    r3 r4 r3 y1 b3 b2
    r3 r3 y1 y2 b2 b2
    r3 y1 y2 b3 b2 b1
    b3 b3 b2 b3 b2 b1
"""
WING_BANDS = np.array([[cell[0] for cell in row.split()] for row in WING.strip().splitlines()])
WING_STEPS = np.array([[int(cell[1]) for cell in row.split()] for row in WING.strip().splitlines()])


def within(rule, lo, hi):
    """A broken-up rule kept to the steps lo..hi of its ramp, so the texture stays under 16 colours
    (the clip outside break_up: inside it the noise would add steps again)."""
    return lambda p: np.clip(rule(p), lo, hi)


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def feathers(p):
    """Clumps of a few texels, a tone up or down."""
    return (p.noise(2.0, seed=7) - 0.5) * 3.0


def plumage(p):
    """The scarlet body and head: the midtone, shaded by orientation, darker at the joints."""
    return 3.3 + lit(p) - (p.joint < 1) * 1.0 + feathers(p)


def rump(p, perch):
    """The blue rump: the torso's back end and the lower half of its back, the middle columns further up."""
    along = down_body(p, perch)
    along = along - along.min()
    return (p.nz > 0.5) & (along > np.where(np.abs(p.x) < 1, 3, 4))


def down_body(p, perch):
    """How far along the tipped body's line a texel lies, from the shoulder towards the tail."""
    return p.z * np.cos(np.radians(perch)) - p.y * np.sin(np.radians(perch))


def on_wing(p, perch, grid):
    """The cell of a WING grid each texel of the folded wings lies in: the span runs down the tipped
    body's line from the shoulder, the chord across it."""
    span, chord = down_body(p, perch), down_body(p, perch - 90) * -1
    cell = lambda along, count: np.clip(np.floor(along - along.min() + 0.01), 0, count - 1).astype(int)
    return grid[cell(chord, grid.shape[0]), cell(span, grid.shape[1])]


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
             "coverts": (WHITE, 1), "flights": (GREY, -0.6), "tail": (GREY, -0.8), "tip": (GREY, -0.8),
             "upper": (WHITE, -1.0), "lower": (WHITE, -2.0), "hook": (WHITE, -1.0), "hook_tip": (WHITE, -2.0), "face": None},
}
# The face of the coats without the bare white face: indigo a yellow eye ring and a yellow strip at the
# lower bill; grey an orange cheek under the eye on the yellow head (cockatiel).
RING_SIDE = """
    .. .. .. ..
    .. y1 e0 ..
    .. .. .. ..
    .. .. .. y1
"""
RING_SHUT = RING_SIDE.replace("e0", "b1")
CHEEK_SIDE = """
    .. .. .. ..
    .. .. e0 ..
    .. o5 o4 ..
    .. .. .. ..
"""
CHEEK_SHUT = CHEEK_SIDE.replace("e0", "y0")


def chest(p):
    """The torso's underside and front: the blue-and-yellow macaw's yellow breast and belly."""
    return ((p.ny < -0.5) | (p.nz < -0.5)) & (p.z < 2.5) & (p.y < 8)


def paint(model, perch, blink=False, coat=None):
    c = COATS[coat]
    tone = lambda key, rule: (c[key][0], lambda p: rule(p) + c[key][1])
    sheet = Sheet(model.read())
    ramp_, rule = tone("body", plumage)
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="torso")
    ramp_, rule = tone("head", lambda p: 3.3 + lit(p))
    sheet.shade(ramp_, within(break_up(lambda p: rule(p) + feathers(p), speckle=0), 1, 4), cubes="skull")
    ramp_, rule = tone("rump", lambda p: 3.0 + lit(p) - (p.joint < 1))
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="torso", where=lambda p: rump(p, perch))

    for letter, key in (("r", "shoulder"), ("y", "coverts"), ("b", "flights")):
        ramp_, rule = tone(key, lambda p: on_wing(p, perch, WING_STEPS))
        sheet.shade(ramp_, rule, cubes=WINGS, where=lambda p: on_wing(p, perch, WING_BANDS) == letter)

    # The tail: scarlet, blue over its last three texels (the long feathers' blue tips)
    tip = lambda p: p.z > 8.5
    ramp_, rule = tone("tail", lambda p: 3.0 + lit(p) * 0.6 - (p.joint < 1))
    sheet.shade(ramp_, within(break_up(rule), 1, 4), cubes="tail")
    ramp_, rule = tone("tip", lambda p: 2.8 + lit(p) * 0.5)
    sheet.shade(ramp_, within(break_up(rule, shift=1.0), 1, 4), cubes="tail", where=tip)

    # The bill: pale horn above, a step darker where it meets the face, the lower mandible's bottom row and
    # underside black; the hook pale, its tip black. Smooth horn, no speckle.
    lower = lambda p: (p.face == "down") | ((p.face != "up") & (p.fy == p.fh - 1))
    ramp_, rule = tone("upper", lambda p: 2.0 + (p.ny > 0.5) * 1.0)
    sheet.shade(ramp_, rule, cubes="bill")
    sheet.shade(c["lower"][0], 1 + c["lower"][1], cubes="bill", where=lower)
    ramp_, rule = tone("hook", lambda p: 3.0 - (p.fy >= 1) * (p.ny < 0.5) * 1.0)
    sheet.shade(ramp_, rule, cubes="hook")
    sheet.shade(c["hook_tip"][0], 1 + c["hook_tip"][1], cubes="hook", where=lower)

    # Legs: dark grey scaled skin, the feet a step lighter
    sheet.shade(BLACK, 0, cubes=SHANKS)
    sheet.shade(BLACK, within(break_up(lambda p: 1.0 - (p.ny < 0) * 1.0, shift=0.6, speckle=0.03), 0, 1), cubes=FEET)

    # The cockatiel's crest (a part of the grey coat only; painted yellow in every texture)
    sheet.shade(YELLOW, break_up(lambda p: 1.3 + (p.fy < 1) * 0.6, shift=0.6), cubes=CREST)

    if coat == "green":       # the red forehead: the skull's front row and the front of its top
        sheet.shade(RED, within(break_up(lambda p: 3.0 + lit(p) * 0.5, shift=0.8), 2, 4), cubes="skull",
                    where=lambda p: ((p.face == "north") & (p.fy < 1)) | ((p.face == "up") & (p.z < p.z.min() + 1)))
    if coat == "cyan":        # yellow below, a green crown, a black throat
        sheet.shade(YELLOW, within(break_up(lambda p: 1.5 + lit(p) * 0.4 + feathers(p) * 0.7, shift=1.0), 0, 2), cubes="torso", where=chest)
        sheet.shade(GREEN, within(break_up(lambda p: 3.0 + feathers(p), shift=0.8), 2, 4), cubes="skull", where=lambda p: p.face == "up")
        sheet.shade(BLACK, 1, cubes="skull", where=lambda p: p.face == "down")

    if c["face"] is WHITE:
        sheet.feature("skull", "east", SHUT_SIDE if blink else FACE_SIDE, {"w": WHITE, "e": BLACK}, at=(0, 0), mirror=True)
        sheet.feature("skull", "north", FACE_FRONT, {"w": WHITE}, at=(0, 0), mirror=True)
    elif coat == "indigo":
        sheet.feature("skull", "east", RING_SHUT if blink else RING_SIDE, {"y": YELLOW, "b": BLUE, "e": BLACK}, at=(0, 0), mirror=True)
    else:
        sheet.feature("skull", "east", CHEEK_SHUT if blink else CHEEK_SIDE, {"y": YELLOW, "o": RED, "e": BLACK},
                      at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
