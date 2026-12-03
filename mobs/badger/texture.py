"""The badger's texture, painted by rules in model space (docs/texturing.md).

Ramps: badger_grey (7 shades, 0 dark .. 6 light) for the grizzled back and flanks and the
lower head, badger_dark (5) for the legs, belly, chest and the face stripes, badger_white
(5) for the face, the ear tips and the claws. Light from the top left: tops lighter,
bottoms and backs darker, a shade darker where boxes meet; every area broken up.

The face (note 27, from the owner's painted sketch): two black stripes run from beside the
nose over the eyes to the ears. On the tops they lie from |x| 1 out to the edges, white
between them (the centre stripe); they turn down the skull's front corners over the eyes
(its top two rows) and run back along the sides in the top row, white under the ears
(z -8..-6), two rows deep at the eye (the skull's front column; notes 29, 31). Below them the cheek is white, then light grey down to
the jaw, as on the body; the undersides are grey. The muzzle's sides are black in their top
row and white below; the snout's sides grey, white in the middle row. The nose pad and the
lip under it are black, on the snout's front.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

GREY = ramp("badger_grey")
DARK = ramp("badger_dark")
WHITE = ramp("badger_white")

HEAD = ["skull", "muzzle", "snout", "ear_right", "ear_left"]
EARS = ["ear_right", "ear_left"]
CLAWS = ["front_claws_right", "front_claws_left", "hind_claws_right", "hind_claws_left"]
FRINGES = ["fringe_right", "fringe_left"]

# Eyes: the skull front's top row (y 7..8), in the outer column of each stripe (x 2..3),
# on the front only (note 5). One texel each, the darkest shade; closed, the stripe's shade.
EYE = """
    d0
"""
SHUT = """
    d2
"""
# Nose pad, on the snout's front, its top two rows in the middle (2 x 2): black, the top edge a
# step lighter (wet shine). Painted, not a box (note 21).
NOSE = """
    d2 d1
    d0 d0
"""


def has(p, names):
    return np.isin(p.cube, names)


def light(p):
    """Orientation and joints, shared by every ramp: tops up, bottoms and backs down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.5 - (p.nz > 0.5) * 0.7 \
        - (np.abs(p.nx) > 0.5) * 0.3 - (p.joint < 1) * 1.0


def stripe(p):
    """The face stripes (notes 27, 29): on the tops from |x| 1 to the edge, down the skull's front
    corners over the eyes (its top two rows) and along the skull's sides in the top row, white
    under the ears (z -8..-6), two rows deep at the eye (its front column); on the muzzle its top row; on the snout's
    front beside the pad."""
    top = (p.ny > 0.5) & (np.abs(p.x) >= 1)
    skull_front = (p.cube == "skull") & (p.nz < -0.5) & (np.abs(p.x) >= 1) & (p.y >= 6)
    skull_side = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & ((p.z < -9) & (p.y >= 6) | (p.y >= 7) & ((p.z < -8) | (p.z >= -6)))   # notes 29, 31: the top row, white under the ear (z -8..-6)
    muzzle = (p.cube == "muzzle") & (np.abs(p.ny) < 0.5) & (p.fy == 0)
    snout_front = (p.cube == "snout") & (p.nz < -0.5) & (np.abs(p.x) >= 1)
    return has(p, HEAD) & ~has(p, EARS) & (top | skull_front | skull_side | muzzle | snout_front)


def head_grey(p):
    """Grey on the head, like the body (note 27): the skull's sides below the white cheek band
    (y < 6) and its front below the muzzle, the undersides, and the snout's sides above and
    below their white middle row."""
    skull = (p.cube == "skull") & (np.abs(p.ny) < 0.5) & (p.y < 5 + (np.abs(p.nx) > 0.5))
    under = has(p, ["skull", "muzzle", "snout"]) & (p.ny < -0.5)
    snout_side = (p.cube == "snout") & (np.abs(p.nx) > 0.5) & (p.fy != 1)
    return skull | under | snout_side


def head_grey_shade(p):
    """Light grey, darker towards the throat; the snout's upper row a mid grey."""
    snout_top = (p.cube == "snout") & (np.abs(p.nx) > 0.5) & (p.fy == 0)
    return np.where(snout_top, 2.5, 4.2 + (p.y - 4.5) * 0.6 - (p.ny < -0.5) * 1.0)


def head_dark(p):
    """Black on the head: the stripes, the lip under the nose, and the ears except their tips."""
    lip = (p.cube == "snout") & (p.fy == p.fh - 1) & (p.nz < -0.5)   # the front's lowest row
    ear = has(p, EARS) & ~((p.ny > 0.5) | (p.fy == 0))
    return stripe(p) | lip | ear


def body_dark(p):
    """Black on the body: legs, belly, chest under the head, and the lower flanks, whose
    border rises towards the shoulders and is ragged (clumped noise)."""
    border = 4.6 + np.maximum(0, -1 - p.z) * 0.45 + (p.noise(1.5, seed=5) - 0.5) * 1.4
    legs = np.char.find(p.cube.astype(str), "leg") >= 0
    chest = (p.cube == "torso") & (p.nz < -0.5) & (p.y < 7.5)
    return ~has(p, HEAD + ["tail"] + CLAWS) & (legs | has(p, ["belly"] + FRINGES) | chest | (p.y < border))


def grey(p):
    """The grizzled coat: lighter on the back, darker down the flanks."""
    return 3.3 + light(p) + (p.y - 7) / 3.5 + (p.cube == "tail") * 0.8


def dark(p):
    """Near-black: a step lighter at the tops of the legs and on top faces, darkest at the feet."""
    return 2.2 + light(p) * 0.7 + np.clip((p.y - 2) / 4, -0.5, 1) - (p.y < 1) * 0.6


def white(p):
    return 3.0 + light(p) * 0.8 - (p.y < 4) * 0.5


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    # The coat uses badger_grey 1..6: its darkest shade fell on 6 texels only, and the
    # texture keeps to 16 colours.
    sheet.shade(GREY[1:], break_up(lambda p: grey(p) - 1))
    sheet.shade(DARK, break_up(dark, shift=1.0, seed=1), where=body_dark)
    sheet.shade(WHITE, break_up(white, shift=1.0, speckle=0.04, seed=2, mirror=True), cubes=HEAD)
    sheet.shade(GREY[1:], break_up(head_grey_shade, shift=1.0, seed=4, mirror=True), where=head_grey)
    # The skull's front below the muzzle: one grey, as the face already carries white, black and the eyes.
    sheet.shade(GREY[1:], 4, where=lambda p: head_grey(p) & (p.cube == "skull") & (p.nz < -0.5))
    sheet.shade(DARK, break_up(dark, shift=0.8, speckle=0.03, seed=3, mirror=True), where=head_dark)
    # The claws are horn, smooth: one pale shade per claw, the tips a step darker, with
    # black gaps between them (every other column across the paw).
    sheet.shade(WHITE, lambda p: 1 - (p.nz < -0.5) * 1.0, cubes=CLAWS)
    sheet.shade(DARK, 1, cubes=CLAWS, where=lambda p: (np.floor(np.abs(p.x)) % 2 == 0) & (np.abs(p.nx) < 0.5))
    sheet.feature("snout", "north", NOSE, {"d": DARK}, at=(1, 0))
    eye = SHUT if blink else EYE
    sheet.feature("skull", "north", eye, {"d": DARK}, at=(1, 0), mirror=True)
    # The flank fur: a ragged lower edge, different on the two sides.
    up = lambda p: p.fh - 1 - p.fy
    sheet.clear(cubes=FRINGES, where=lambda p: (up(p) == 0) & (p.noise(0.7, seed=7) < 0.45))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
