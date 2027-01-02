"""The badger's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_grey (7 shades, 0 dark .. 6 light) for the grizzled back and flanks and the
lower head, badger_dark (5) for the legs, belly, chest and the face stripes, badger_white
(5) for the face, the ear tips and the claws. Light from the top left: tops lighter,
bottoms and backs darker, a shade darker where boxes meet; every area broken up.

The face (note 27, from the owner's painted sketch): two black stripes run from beside the
nose over the eyes to the ears. On the tops they lie from |x| 1 out to the edges, white
between them (the centre stripe); they turn down the skull's front corners over the eyes
(its top two rows) and onto the sides at the eye, two rows deep (the skull's front column;
notes 29, 31), white behind it under the ears. Below them the cheek is white, then light grey down to
the jaw, as on the body; the undersides are grey. The muzzle's sides are black in their top
row and white below, its front white with the black nose.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

GREY = ramp("badger_grey")
DARK = ramp("badger_dark")
WHITE = ramp("badger_white")

HEAD = ["skull", "muzzle", "ear_right", "ear_left"]
EARS = ["ear_right", "ear_left"]
FOREFEET = ["front_leg_right", "front_leg_left"]

# Eyes: the skull front's top row (y 5..6), in the inner column of each stripe (|x| 1..2),
# on the front only (note 5). One texel each, the darkest shade; closed, the stripe's shade.
EYE = """
    d0
"""
SHUT = """
    d2
"""
# Nose, 2 x 2 at the top of the muzzle's front: black, the top edge a step lighter (wet shine).
NOSE = """
    d2 d1
    d0 d0
"""


def clumped(rule, scale=1.6, seed=10, share=0.32):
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


def has(p, names):
    return np.isin(p.cube, names)


def nape(p):
    """The skull's hidden back, in the coat's grey: it shows when the head curls round to sleep."""
    return (p.cube == "skull") & (p.nz > 0.5)


def light(p):
    """Orientation and joints, shared by every ramp: tops up, bottoms and backs down."""
    return (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.5 - (p.nz > 0.5) * 0.7 \
        - (np.abs(p.nx) > 0.5) * 0.3 - (p.joint < 1) * 0.7


def stripe(p):
    """The face stripes (notes 27, 29): on the tops from |x| 1 to the edge, down the skull's front
    corners over the eyes (its top two rows) and on the skull's sides in the front column, two
    rows deep (the eye), white behind it under the ears; on the muzzle its top row."""
    top = (p.ny > 0.5) & (np.abs(p.x) >= 1)
    skull_front = (p.cube == "skull") & (p.nz < -0.5) & (np.abs(p.x) >= 1) & (p.y >= 4)
    skull_side = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (p.z < -7) & (p.y >= 4)   # notes 29, 31
    muzzle = (p.cube == "muzzle") & (np.abs(p.ny) < 0.5) & (p.fy == 0)
    return has(p, HEAD) & ~has(p, EARS) & (top | skull_front | skull_side | muzzle)


def head_grey(p):
    """Grey on the head, like the body (note 27): the skull's sides below the white cheek band
    (y < 4) and its front below the muzzle, the undersides."""
    skull = (p.cube == "skull") & (np.abs(p.ny) < 0.5) & (p.y < 3 + (np.abs(p.nx) > 0.5))
    under = has(p, ["skull", "muzzle"]) & (p.ny < -0.5)
    return skull | under


def head_grey_shade(p):
    """Light grey, darker towards the throat."""
    return 4.2 + (p.y - 3) * 0.6 - (p.ny < -0.5) * 1.0


def head_dark(p):
    """Black on the head: the stripes, and the ears except their tips (their tops)."""
    ear = has(p, EARS) & ~(p.ny > 0.5)
    return stripe(p) | ear


def body_dark(p):
    """Black on the body: legs, belly, chest under the head, and the lower flanks, whose
    border rises towards the shoulders and is ragged (clumped noise)."""
    border = 3.2 + np.maximum(0, -1 - p.z) * 0.45 + (p.noise(1.5, seed=5) - 0.5) * 1.1
    legs = np.char.find(p.cube.astype(str), "leg") >= 0
    chest = (p.cube == "torso") & (p.nz < -0.5) & (p.y < 5.5)
    return ~has(p, HEAD + ["tail"]) & (legs | (p.ny < -0.5) | chest | (p.y < border))


def grey(p):
    """The grizzled coat: lighter on the back, darker down the flanks."""
    return 3.3 + light(p) + (p.y - 5.5) / 2.7 + (p.cube == "tail") * 0.8


def dark(p):
    """Near-black: a step lighter at the tops of the legs and on top faces, darkest at the feet."""
    return 2.2 + light(p) * 0.7 + np.clip((p.y - 1.5) / 3, -0.5, 1) - (p.y < 1) * 0.6


def white(p):
    return 3.0 + light(p) * 0.8 - (p.y < 3) * 0.5


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    # The coat uses badger_grey 1..6: its darkest shade fell on 6 texels only, and the
    # texture keeps to 16 colours.
    sheet.shade(GREY[1:], clumped(lambda p: grey(p) - 1))
    sheet.shade(DARK, clumped(dark, seed=1), where=body_dark)
    sheet.shade(WHITE, break_up(white, shift=1.0, speckle=0.04, seed=2, mirror=True), cubes=HEAD)
    sheet.shade(GREY[1:], break_up(head_grey_shade, shift=1.0, seed=4, mirror=True), where=head_grey)
    sheet.shade(GREY[1:], clumped(lambda p: 2.8), where=nape)
    # The skull's front below the muzzle: one grey, as the face already carries white, black and the eyes.
    sheet.shade(GREY[1:], 4, where=lambda p: head_grey(p) & (p.cube == "skull") & (p.nz < -0.5))
    sheet.shade(DARK, break_up(dark, shift=0.8, speckle=0.03, seed=3, mirror=True), where=head_dark)
    # The long claws of the forefeet, pale horn: the outer two columns of the foot's front.
    sheet.shade(WHITE, 1, cubes=FOREFEET, where=lambda p: (p.nz < -0.5) & (p.y < 1) & (np.floor(np.abs(p.x)) % 2 == 1))
    sheet.feature("muzzle", "north", NOSE, {"d": DARK}, at=(1, 0))
    eye = SHUT if blink else EYE
    sheet.feature("skull", "north", eye, {"d": DARK}, at=(1, 0), mirror=True)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
