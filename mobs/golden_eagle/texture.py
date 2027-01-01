"""The golden eagle's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps (all existing, none new):
  bear_fur (7, 0 dark .. 6 light)        the dark-brown plumage, the tawny wing coverts and trousers
  bear_muzzle (5)                        a trace of the golden nape
  goblin_eye (3, ochre .. pale yellow)   the cere at the beak's base and the feet
  shark_grey (7, 0 dark .. 6 pale)       the slate horn of the bill, its tip darker; talons and pupils
  eagle_white (4, cool grey .. cream)    the juvenile coat's white wing patches and tail base
Light from the top left; tops lighter, bottoms and backs darker; one step darker where boxes meet;
the coat in calm clumps, the wings' feathers from hand-drawn maps.

Positions: the parts are rotated at rest (the body tipped up, the wings folded), so the regions on
the wings, tail and head are placed by the texel's place on its own box (p.fx, p.fy on the face),
which stays with the box when it moves.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("bear_fur")
GOLD = ramp("bear_muzzle")
YELLOW = ramp("goblin_eye")
HORN = ramp("shark_grey")
WHITE = ramp("eagle_white")

WINGS = ["wing_right", "wing_left"]
HANDS = ["wing_tip_right", "wing_tip_left"]
LEGS = ["leg_right", "leg_left"]
FEET = ["foot_right", "foot_left"]

# The skull's side (east/west face, 4 long x 5 high): the pupil in the front column, row 2, the amber iris
# behind it, under a dark brow; the pupil goes round the corner onto the front face (face grid in build.py). The front column of the east face is its last; feature(mirror=True) puts the same on the west face.
EYE_SIDE = """
    .. a1 a0 a0
    .. a1 y1 e0
"""
EYE_FRONT = """
    a0
    e0
"""
# The back of the skull (south face, 4 wide x 5 high, top row first): the golden nape in pointed feathers of
# uneven length, the head's full width over the lower rows (notes 8, 9).
NAPE = """
    .. .. .. ..
    .. b0 .. ..
    b0 b1 a4 b0
    b1 b2 b0 b1
    b0 b1 b0 b2
"""
# Shut: a lid a step lighter than the brow over it and the cheek under it
SHUT_SIDE = """
    .. a1 a0 a0
    .. a1 a2 a2
"""
SHUT_FRONT = """
    a0
    a2
"""

# The wings' large faces: a row per texel of the chord from the leading edge, a column per texel of the span from
# the shoulder out. ABOVE is seen in flight: tawny coverts, a paler bar, then the flight feathers lying along the
# chord. BELOW lies outside on the folded wing: the feathers run along the span, darker towards the tip.
ARM_ABOVE = """
    334443
    344433
    455443
    344433
    212212
    212211
    101101
"""
HAND_ABOVE = """
    332221
    322211
    222110
    121100
    120100
    010100
"""
ARM_BELOW = """
    444332
    333443
    443322
    332233
    233322
    222112
    112221
"""
HAND_BELOW = """
    222111
    112210
    221110
    112110
    211000
    110010
"""


def drawn(p, rows):
    """A map's step at each texel of a wing's large face, both wings alike (a face's row 0 is the trailing edge)."""
    grid = np.array([[int(step) for step in row] for row in rows.split()])
    right = np.char.endswith(p.cube.astype(str), "right")
    return grid[(p.fh - 1 - p.fy).astype(int), np.where(right, p.fw - 1 - p.fx, p.fx).astype(int)]


def calm(rule, shift=1.6, scale=3.0, seed=0):
    """A rule in quiet clumps: the noise moves the borders between steps, no texel is scattered."""
    return lambda p: np.floor(rule(p) + shift * (p.noise(scale, seed) - 0.5) + 0.5)


def lit(p):
    """Shading by orientation: tops up, bottoms and backs down, sides a little down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.7


def plumage(p):
    """The dark-brown body: shaded by orientation and joints, a little lighter on the back."""
    return 2.4 + lit(p) * 0.8 - (p.joint < 1) * 0.5


def wing(p):
    """The wings: the maps on the two large faces, the thin edges in the step of the feathers beside them."""
    value = np.where(np.isin(p.cube, HANDS), 1.0, 2.0)
    for cubes, above, below in ((WINGS, ARM_ABOVE, ARM_BELOW), (HANDS, HAND_ABOVE, HAND_BELOW)):
        for face, rows in (("up", above), ("down", below)):
            here = np.isin(p.cube, cubes) & (p.face == face)
            value[here] = drawn(p[here], rows)
    return value


def tail_way(p):
    """Texels from the tail's tip towards the root, on every face of its box."""
    return np.select([np.abs(p.ny) > 0.5, p.face == "east", p.face == "west"], [p.fy, p.fx, p.fw - 1 - p.fx], 0)


def tail(p):
    """Dark tail with faint lighter bars across it, its end dark."""
    way = tail_way(p)
    return 1.7 + (way % 3 == 0) * 0.8 - (way < 2) * 1.2 + (p.ny > 0.5) * 0.5 - (p.joint < 1) * 0.5


def head(p):
    """The head: the body's brown, shaded the same way."""
    return 2.0 + lit(p) - (p.joint < 1)


def nape_side(p):
    """The nape's foremost feathers on the skull's sides: the lower two rows of the hind column, one texel more below."""
    back = np.where(p.face == "east", p.fx, p.fw - 1 - p.fx)
    return np.where((p.fy >= 3) & (back <= p.fy - 3), np.where(back == 0, p.fy - 3, 0), np.nan)


def cere(p):
    """The beak's hind texel, on its top and sides."""
    hind = {"up": p.fy == 0, "east": p.fx == 0, "west": p.fx == p.fw - 1}
    return np.any([(p.face == face) & row for face, row in hind.items()], axis=0)


def trousers(p):
    """Feathered legs, a lighter tawny brown than the body."""
    return 3.3 + lit(p) - (p.joint < 1)


# The juvenile's white patches at the base of the flight feathers, on the wing's upper side only (the face towards
# the body when folded: hidden when perched, seen when soaring): steps of eagle_white, a dot leaves the feathers.
ARM_WHITE = """
    ......
    ......
    ......
    ......
    ...121
    ..1232
    ....21
"""
HAND_WHITE = """
    ......
    ......
    12....
    2321..
    321...
    1.....
"""


def white_patch(p):
    value = np.full(len(p.fx), np.nan)
    for cubes, rows in ((WINGS, ARM_WHITE), (HANDS, HAND_WHITE)):
        here = np.isin(p.cube, cubes) & (p.face == "up")
        steps = drawn(p[here], rows.replace(".", "9")).astype(float)
        value[here] = np.where(steps == 9, np.nan, steps)
    return value


def juvenile(sheet, fur):
    """The juvenile's marks: white wing patches (seen in flight) and a white tail base with a broad
    dark end band, as the real juvenile."""
    sheet.shade(WHITE, white_patch, cubes=WINGS + HANDS)
    sheet.shade(WHITE, calm(lambda p: 2.4 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) - (p.joint < 1),
                            shift=1.0), cubes="tail", where=lambda p: (tail_way(p) >= 3) | (p.face == "north"))   # north: the root, seen in flight


def paint(model, blink=False, coat=None):
    sheet = Sheet(model.read())
    fur = FUR if coat is None else FUR[:1] + FUR[:-1]          # the juvenile's plumage is a step darker
    body = ["torso", "throat"]
    sheet.shade(fur, calm(plumage, shift=2.8, scale=2.0), cubes=body)
    # The throat slides out through the breast in flight: where the two pass each other they are one brown.
    sheet.shade(fur, 2, cubes=body, faces="north",
                where=lambda p: (p.cube == "throat") | (p.fx > 0) & (p.fx < 5) & (p.fy < 4))
    sheet.shade(fur, wing, cubes=WINGS)
    sheet.shade(FUR, wing, cubes=HANDS)                        # the young bird's too: a step darker they would run into one
    sheet.shade(fur, calm(tail), cubes="tail")
    sheet.shade(fur, calm(head, shift=1.4, scale=2.0), cubes="skull")
    # The head is the body's brown; only a few dark-gold texels on the back of the neck (notes 3, 6, 7)
    sheet.feature("skull", "south", NAPE, {"a": fur, "b": GOLD})
    sheet.shade(fur, calm(trousers, shift=2.4, scale=2.0), cubes=LEGS)
    # Feet: yellow scaled toes, the talons dark on the front row
    sheet.shade(YELLOW, lambda p: 1 - (p.ny < -0.5), cubes=FEET)
    sheet.shade(HORN, 0, cubes=FEET, faces="north")
    # Bill: smooth slate horn, lighter on top, dark at the hook's tip; the yellow cere where it meets the skull
    sheet.shade(HORN, lambda p: 2 + (p.ny > 0.5) - (p.ny < -0.5), cubes="beak")
    sheet.shade(HORN, lambda p: np.where((np.abs(p.ny) < 0.5) & (p.fy == 0), 1, 0) + (p.ny > 0.5) * 2, cubes="hook")
    sheet.shade(YELLOW, 1, cubes="beak", where=cere)
    eyes = {"a": fur, "e": HORN, "y": YELLOW}
    sheet.feature("skull", "east", SHUT_SIDE if blink else EYE_SIDE, eyes, at=(0, 1), mirror=True)
    sheet.feature("skull", "north", SHUT_FRONT if blink else EYE_FRONT, eyes, at=(0, 1), mirror=True)
    sheet.shade(GOLD, nape_side, cubes="skull", faces=["east", "west"])
    if coat == "juvenile":
        juvenile(sheet, fur)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
