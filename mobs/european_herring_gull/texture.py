"""The European herring gull's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (all existing, none new):
  badger_white (5, cool grey .. cream white)   head, neck, breast, belly, tail; the winter coat's streaks; the chick's down
  heron_plumage (8, slate .. off-white)        the pale silver-grey back and wings (steps 3-5)
  skunk_black (6, near-black)                  the wing tips
  heron_bill (5, olive .. yellow)              the bill
  capercaillie_red (4)                         the red spot on the lower mandible
  crocodile_tongue (4, pink)                   legs and webbed feet
  heron_black (3)                              the eye
  bear_muzzle (5, brown .. buff)               the juvenile coat's ground
  bear_fur (7, dark brown)                     the juvenile coat's feather centres and wing tips, the chick's spots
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
BUFF = ramp("bear_muzzle")
BROWN = ramp("bear_fur")

WINGS = ["wing_right", "wing_left"]
HANDS = ["wing_tip_right", "wing_tip_left"]
LEGS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]

# The skull's side (east face, 3 long x 3 high, its last column is the front; mirrored to the west): the eye in the
# front column, top row (face grid in build.py). Shut, the lid is a step darker than the head round it.
EYE_SIDE = """
    .. .. e0
"""
SHUT_SIDE = """
    .. .. l0
"""

# The juvenile's feathers: pale edges (b) round dark centres (d), in rows across the wing and the back.
JUVENILE_WING = """
    d3 b1 d2 b1
    b2 d3 b1 d3
    d2 b2 d3 b2
    d3 d2 d2 d3
"""
JUVENILE_BACK = """
    b2 d3 d3 b1
    d3 b1 b2 d3
    b2 d3 d3 b2
    d3 b2 b1 d3
    b2 b1 b2 b2
"""
JUVENILE_FLANK = """
    b1 d3 b1 b2 b1
    b2 b1 b2 d3 b2
    b2 b2 b1 b2 b2
    b2 b3 b2 b2 b3
"""
JUVENILE_CROWN = """
    b1 b2 b1 b1
    b2 b1 b2 b1
    b2 b2 b2 b2
"""
JUVENILE_CHEEK = """
    b2 b3 ..
    b2 b3 b3
    b2 b2 b3
"""

# The winter coat's fine grey streaks (s), drawn along the feathers: they run down the crown, nape and neck.
WINTER_CROWN = """
    s1 .. s2 ..
    .. s2 .. s1
    .. s1 .. ..
"""
WINTER_CHEEK = """
    s1 .. ..
    .. s1 ..
    s1 .. ..
"""
WINTER_NAPE = """
    .. s1 .. s1
    s1 .. s2 ..
    s1 .. s1 ..
"""

# The chick's dark spots (s) on its down: a few big ones on the head, smaller on the back.
CHICK_CROWN = """
    .. s1 .. ..
    .. .. .. s1
    s1 .. .. ..
"""
CHICK_CHEEK = """
    .. .. ..
    s1 .. ..
    .. .. ..
"""
CHICK_BACK = """
    .. s1 .. ..
    .. .. .. s1
    s1 .. .. ..
    .. .. s1 ..
"""
CHICK_FLANK = """
    .. s1 .. ..
    .. .. .. ..
    .. .. .. ..
"""


def within(rule, low, high):
    """A rule kept to the ramp steps low..high, so the texture stays at 16 colours in all."""
    return lambda p: np.clip(rule(p), low, high + 0.99)


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def white(p):
    """The white head, neck, breast, belly and tail: calm and light, greyer underneath only."""
    return 3.4 + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 1.0


def mantle(p):
    """The pale grey back: the torso's top only."""
    return 4.4


def wing(p):
    """The folded inner wing, pale grey; its trailing edge (the last chord row on the big faces, the
    folded wing's lower edge) is painted a darker grey on top of it."""
    return 4.2 + (p.ny > 0.5) * 0.3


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


def markings(sheet, cube, face, grid, ramps, mirror=False):
    """A drawn map on a whole face, also where the folded wing or the neck covers it at rest: it shows in flight."""
    known = len(sheet.warnings)
    sheet.feature(cube, face, grid, ramps, mirror=mirror)
    del sheet.warnings[known:]


def juvenile(sheet):
    """The juvenile coat: mottled brown all over, a buff ground with dark feather centres in rows, the head paler,
    the wing tips dark brown, the bill dark; no red spot (it comes with the adult bill)."""
    body = ["torso", "neck", "skull", "tail"] + WINGS
    maps = {"b": BUFF, "d": BROWN}
    sheet.shade(BUFF, within(break_up(lambda p: 2.4 + lit(p) * 0.5, shift=0.8, speckle=0.0), 1, 3), cubes=body)
    for face in ("up", "down"):
        markings(sheet, "wing_right", face, JUVENILE_WING, maps, mirror=True)
    markings(sheet, "torso", "up", JUVENILE_BACK, maps)
    markings(sheet, "torso", "east", JUVENILE_FLANK, maps, mirror=True)
    markings(sheet, "skull", "up", JUVENILE_CROWN, maps)
    markings(sheet, "skull", "east", JUVENILE_CHEEK, maps, mirror=True)
    sheet.shade(BROWN, 2, cubes="tail", where=lambda p: np.isin(p.face, ["up", "down"]) & (p.fy == 0))   # the dark tail band
    sheet.shade(BROWN, within(break_up(lambda p: 1.4 + (p.fx < 1) * 0.6, shift=0.6, speckle=0.0), 1, 2), cubes=HANDS)
    sheet.shade(BLACK, 1, cubes=["beak", "bill"])


def winter(sheet):
    """The winter coat: grey streaks on the white head and neck."""
    streak = {"s": WHITE}
    markings(sheet, "skull", "up", WINTER_CROWN, streak)
    markings(sheet, "skull", "east", WINTER_CHEEK, streak, mirror=True)
    markings(sheet, "skull", "south", WINTER_NAPE, streak)
    sheet.shade(WHITE, 1, cubes="neck", faces="up", where=lambda p: (p.fx + 2 * p.fy) % 4 == 1)


def chick(sheet, blink):
    """The young form: a downy chick, warm grey down, paler below, with a few dark spots, a dark bill, dull pink
    legs. A chick has its down whatever the coat, so every coat paints the same."""
    body = ["torso", "neck", "skull", "tail"] + WINGS + HANDS
    spot = {"s": BROWN[1:]}
    sheet.shade(WHITE, within(break_up(lambda p: 1.5 + (p.ny > 0.5) * 0.3 - (p.ny < -0.5) * 0.8, shift=0.6, speckle=0.0), 0, 2), cubes=body)
    sheet.shade(WHITE, 1, cubes=["torso", "neck", "skull"], faces=["east", "west"])
    markings(sheet, "skull", "up", CHICK_CROWN, spot)
    markings(sheet, "skull", "east", CHICK_CHEEK, spot, mirror=True)
    markings(sheet, "torso", "up", CHICK_BACK, spot)
    markings(sheet, "torso", "east", CHICK_FLANK, spot, mirror=True)
    sheet.shade(BLACK, 3, cubes="beak")
    sheet.shade(BLACK, 1, cubes="bill")
    sheet.shade(PINK, break_up(lambda p: 1.6 + lit(p) * 0.4, shift=0.6, speckle=0.0), cubes=LEGS + FEET)
    eyes(sheet, blink, WHITE[0])


def eyes(sheet, blink, lid):
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, {"e": EYE, "l": [lid]}, mirror=True)


def paint(model, blink=False, coat=None, form=None):
    sheet = Sheet(model.read())
    if form == "young":
        chick(sheet, blink)
        return finish(sheet)
    sheet.shade(WHITE, within(break_up(white, shift=0.6, speckle=0.0), 2, 4), cubes=["torso", "neck", "skull", "tail"])
    sheet.shade(WHITE, 3, cubes=["neck", "skull"], faces=["east", "west"])   # one shade where they overlap: no seam, no flicker
    sheet.shade(GREY, within(break_up(mantle, shift=0.6, speckle=0.0), 4, 5), cubes="torso", where=lambda p: p.ny > 0.5)
    sheet.shade(GREY, within(break_up(wing, shift=0.6, speckle=0.0), 4, 5), cubes=WINGS + HANDS)
    sheet.shade(GREY, 3, cubes=WINGS, where=trailing_edge)   # the darker grey lower edge of the folded wing (note 2)
    sheet.shade(BLACK, within(break_up(tip, shift=0.5, speckle=0.0), 1, 2), cubes=HANDS)
    sheet.shade(WHITE, 3, cubes=HANDS, where=mirror_spot)
    # The bill is smooth horn: a small shift; the lower mandible a step darker, the red gonys spot
    # on its sides one texel behind the tip.
    sheet.shade(BILL, break_up(lambda p: 3.5 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) * 0.5, shift=0.4, speckle=0.0), cubes="beak")
    sheet.shade(BILL, break_up(lambda p: 3.3, shift=0.4, speckle=0.0), cubes="bill")
    sheet.shade(RED, 3, cubes="bill", where=gonys)
    sheet.shade(PINK, break_up(lambda p: 2.3 + lit(p) * 0.4 - (p.joint < 1) * 0.6, shift=0.6, speckle=0.0), cubes=LEGS + FEET)
    if coat == "juvenile":
        juvenile(sheet)
    elif coat == "winter":
        winter(sheet)
    # The neck stands a hair wider than the skull: its front end is dark at the sides,
    # or it draws a pale line down the cheek.
    sheet.shade(BUFF if coat == "juvenile" else WHITE, 1, cubes="neck", faces="north", where=lambda p: np.abs(p.x) > 1)
    eyes(sheet, blink, BROWN[3] if coat == "juvenile" else WHITE[1])
    return finish(sheet)


def finish(sheet):
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
