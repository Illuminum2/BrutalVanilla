"""The skunk's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: skunk_black (6 shades, 0 dark .. 5 light) for the coat, eyes and nose; heron_plumage's
four light shades (4 .. 7, grey to cream white) for the white fur. Light from the top
left; tops lighter, bottoms and backs darker; darker towards the paws; one shade darker where boxes
meet; clumped noise, different on the two sides.

The markings of a striped skunk: a thin white blaze between the eyes, a white cap on the head and a
white patch over the nape, which parts into two stripes along the sides of the back
(the BACK map); on the tail the stripes run on along its top edges, black between
them and underneath, into the white end.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

BLACK = ramp("skunk_black")
WHITE = ramp("heron_plumage")       # only its light end, 4 .. 7
TAIL = ["tail", "tail_tip"]
EARS = ["ear_right", "ear_left"]

# Skull front, 4 x 3, from the model stage's face grid: the eyes in row 0 (y 4.5), columns 0 and 3,
# wrapping round to the front column of each side face; the blaze in columns 1 and 2 of row 0.
EYE = """
    a0
"""
LID = """
    a2
"""
# Snout front, 2 x 2: the nose across its top row, the coat below.
NOSE = """
    a0 a0
    a2 a2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def clumped(rule, scale=1.6, seed=1, share=0.32):
    """The rule in calm clumps of fur two to six texels across: on every face a shade lighter on `share` of its
    texels, a shade darker on as many, no dither; the rule's own steps get a wavy border."""
    def painted(p):
        value, clump = rule(p) + np.zeros(len(p.x)), p.noise(scale, seed)
        value = np.floor(value + 0.5 + 0.8 * (p.noise(2.5, seed + 9) - 0.5))
        for cube, face in set(zip(p.cube, p.face)):
            on = (p.cube == cube) & (p.face == face)
            low, high = np.quantile(clump[on], [share, 1 - share])
            value[on] += (clump[on] > high) * 1.0 - (clump[on] < low)
        return value
    return painted


def coat(p):
    """The black fur everywhere, legs and tail alike: orientation, height, joints."""
    base = 2.6
    base += (p.ny > 0.5) * 0.6                       # tops
    base -= (p.ny < -0.5) * 0.9                      # bottoms
    base -= ((p.y < 1) & (np.abs(p.ny) < 0.5)) * 0.6     # paws a shade darker
    return base


def tail_white(p):
    """The tail's white, in whole texels: the back's two stripes run on along its top edges, with black between
    them, into the white end. The sides stay black but for the top row and the upper rows of the end."""
    top, side, edge = p.ny > 0.5, np.abs(p.nx) > 0.5, np.abs(p.x) > 1
    tip = p.cube == "tail_tip"
    stripes = np.isin(p.cube, TAIL) & (top & edge | (tip & side | (p.face == "north")) & (p.fy == 0) & edge)
    end = tip & ((top | side & (p.fy < 2)) & (p.z > 10) | (p.face == "south") & (p.fy < 3))
    return stripes | end


# The back's white, one half (the other is its mirror): columns are |x| 0, 1, 2 from the middle out, rows from the
# nape (z -4) to the tail (z 4). The nape's patch parts into the two stripes, which move out to the edge of the
# back and in again to the tail. They stay on the top: carried onto the flank they read as slabs laid on the back.
BACK = """
    # # .
    # # .
    # # .
    . # .
    . # #
    . . #
    . # #
    . # .
"""
BACK_WHITE = np.array([[c == "#" for c in row.split()] for row in BACK.split("\n") if row.strip()])


def back_white(p):
    """The white of the torso's top: the BACK map."""
    row = np.clip(np.floor(p.z + 4).astype(int), 0, 7)
    column = np.clip(np.floor(np.abs(p.x)).astype(int), 0, 2)
    return (p.cube == "torso") & (p.ny > 0.5) & BACK_WHITE[row, column]


def white(p):
    """Where the fur is white: blaze, cap, nape patch, the two stripes and the tail's white."""
    top = p.ny > 0.5
    middle = np.abs(p.x) < 1
    blaze = is_(p, "skull") & (p.nz < -0.5) & middle & (p.y > 4)
    cap = is_(p, "skull") & top
    nose_ridge = is_(p, "snout") & top & (p.z > -7)          # the blaze running onto the snout
    return blaze | cap | nose_ridge | back_white(p) | tail_white(p)


def white_shade(p):
    """The white fur: cream on tops, greyer on the sides and in the joints."""
    return 6.0 + (p.ny > 0.5) * 0.6


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BLACK, clumped(coat))
    sheet.shade(BLACK, 1, cubes=EARS)                 # one texel a face: no room for noise
    sheet.shade(BLACK, 4, cubes=EARS, where=lambda p: p.nz < -0.5)
    sheet.shade(WHITE, clumped(white_shade), where=white)
    # Between cap and nape the joint opens a little as the head nods: white there too, not a dark line.
    sheet.shade(WHITE, 6, where=lambda p: (p.cube == "torso") & (p.face == "north") & (p.fy == 0) & (np.abs(p.x) < 2))
    sheet.feature("snout", "north", NOSE, {"a": BLACK})
    # note 6: no pale claws; the feet stay black, darker to the ground
    # The eyes are black beads in black fur: the fur round them is lighter, so they show and the lids do too.
    front_column = lambda p: is_(p, "skull") & (np.abs(p.nx) > 0.5) & (p.z < -5)
    sheet.shade(BLACK, 3, where=lambda p: front_column(p) & (p.y > 3))
    sheet.shade(BLACK, 3, where=lambda p: is_(p, "skull") & (p.nz < -0.5) & (np.abs(p.x) > 1) & (p.y > 3) & (p.y < 4))
    sheet.feature("skull", "north", LID if blink else EYE, {"a": BLACK}, at=(0, 0), mirror=True)
    sheet.shade(BLACK, 2 if blink else 0, where=lambda p: front_column(p) & (p.y > 4))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
