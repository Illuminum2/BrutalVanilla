"""The skunk's texture, painted by rules in model space (docs/texturing.md).

Ramps: skunk_black (6 shades, 0 dark .. 5 light) for the coat, eyes and nose; heron_plumage's
four light shades (4 .. 7, grey to cream white) for the white fur. Light from the top
left; tops lighter, bottoms and backs darker; darker towards the paws; one shade darker where boxes
meet; clumped noise, different on the two sides.

The markings of a striped skunk: a thin white blaze between the eyes, a white cap on the head that
widens into a white patch over the nape and shoulders (the chest's top), splitting there into two
stripes that run back along the sides of the back (waist and rump), the black gap between them
widening towards the rump; the tail black with white streaks, whiter towards the tip.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

BLACK = ramp("skunk_black")
WHITE = ramp("heron_plumage")       # only its light end, 4 .. 7
TAIL = ["tail", "tail_mid", "tail_tip"]

# Skull front, 4 x 3, from the model stage's face grid: the eyes in row 0 (y 4.5), columns 0 and 3,
# wrapping round to the front column of each side face; the blaze in columns 1 and 2 of row 0.
EYE = """
    a0
"""
LID = """
    a3
"""
# Snout front, 2 x 2: the nose across its top row, the coat below.
NOSE = """
    a0 a0
    a2 a2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def coat(p):
    """The black fur everywhere: orientation, height, joints."""
    base = 2.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.4                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += (p.y - 3) / 5                            # lighter along the back, darker to the paws
    legs = is_(p, "leg")
    base -= legs * (2 - np.minimum(p.y, 2)) / 2 * 0.8    # paws a shade darker
    base -= (p.joint < 1) & ~(legs & (p.y > 2))      # occlusion where boxes meet, not on the legs' top rows
    return base


def tail_coat(p):
    """The tail's black: bushy clumps, the fringe along its edges catching the light."""
    base = 2.6 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.8
    base += (p.noise(2.5, seed=12) - 0.5) * 1.4
    return base


def white(p):
    """Where the fur is white: blaze, cap, nape patch, the two stripes and the tail's streaks."""
    top = p.ny > 0.5
    side = np.abs(p.nx) > 0.5
    front = p.nz < -0.5
    blaze = is_(p, "skull") & front & (np.abs(p.x) < 1) & (p.y > 4)
    cap = is_(p, "skull") & top
    nose_ridge = is_(p, "snout") & top & (p.z > -7)          # the blaze running onto the snout
    nape = is_(p, "chest") & (top | side & (p.y > 4))        # the patch over the shoulders
    back = is_(p, "waist") | is_(p, "rump")
    # note 5: the stripes' edges mirror across the middle (noise at |x|), so both match
    gap = 0.7 + 0.7 * p.noise(2, seed=3, mirror=True) + np.maximum(p.z + 2, 0) * 0.15   # widening to the rump
    stripes = back & (top & (np.abs(p.x) > gap) | side & (p.y > 5) & (p.z < 3.5))
    tail = np.isin(p.cube, TAIL)
    tip = (p.cube == "tail_tip") * 0.15 + (p.cube == "tail_mid") * 0.05
    # notes 5, 8: the first two sections' streaks mirror across the middle; the tip is free
    streak = np.where(np.isin(p.cube, ["tail", "tail_mid"]), p.noise(1.6, seed=5, mirror=True), p.noise(1.6, seed=5))
    side_less = (np.abs(p.nx) > 0.5) * 0.14                  # notes 7, 8: fewer streaks on the sides
    # note 9: none inside the overlap with the section before (hidden at rest, it shows and hides as
    # the tail sways) or on the face turned towards it: those stay dark
    # The sections' first texel along the tail is the overlap: tail_mid starts at z 5.7, tail_tip
    # at 8.9 at rest (measure).
    first = (p.cube == "tail_mid") & (p.z < 7) | (p.cube == "tail_tip") & (p.z < 10)
    tucked = p.hidden | (p.face == "north") | first
    streaks = tail & ~tucked & ~(p.ny < -0.5) & (streak + top * 0.15 + tip - side_less > 0.62)
    return blaze | cap | nose_ridge | nape | stripes | streaks


def white_shade(p):
    """The white fur: cream on tops, greyer on the sides and in the joints."""
    base = 6.4 + (p.ny > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.6 - (p.joint < 1) * 0.8
    base -= (p.nz < -0.5) * 1.2                      # fronts (the blaze between the eyes) greyer: softer by the dark eyes
    return base


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BLACK, break_up(coat))
    sheet.shade(BLACK, break_up(tail_coat, shift=1.2), cubes=TAIL)
    sheet.shade(BLACK, 1.5, cubes=["ear_right", "ear_left"])   # one texel each: no room for noise
    sheet.shade(WHITE, break_up(white_shade, shift=1.0, mirror=True), where=white)   # note 5: symmetric markings
    sheet.feature("snout", "north", NOSE, {"a": BLACK})
    # note 6: no pale claws; the feet stay black, darker to the ground
    eye_side = lambda p: is_(p, "skull") & (np.abs(p.nx) > 0.5) & (p.y > 4) & (p.z < -5)
    if blink:
        sheet.feature("skull", "north", LID, {"a": BLACK}, at=(0, 0), mirror=True)
        sheet.shade(BLACK, 3, where=eye_side)
    else:
        sheet.feature("skull", "north", EYE, {"a": BLACK}, at=(0, 0), mirror=True)
        sheet.shade(BLACK, 0, where=eye_side)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
