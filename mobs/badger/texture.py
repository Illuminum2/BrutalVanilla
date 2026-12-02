"""The badger's texture, painted by rules in model space (docs/texturing.md).

Ramps: badger_grey (7 shades, 0 dark .. 6 light) for the grizzled back and flanks,
badger_dark (5) for the legs, belly, chest, throat (the skull's underside) and the face stripes, badger_white
(5) for the face, the ear tips and the claws. Light from the top left: tops lighter,
bottoms and backs darker, a shade darker where boxes meet; every area broken up.

The face (build.py's face grid): two black stripes run from beside the nose over the
eyes to the ears, white between them (the centre stripe) and below them (the cheeks).
The stripe's lower edge rises from y 4 at the snout to y 6.5 at the ears:
lower(z) = 4 + (z + 14) * 2.5 / 7. On the top and front faces a stripe texel lies at
1 <= |x| < 3 and above that edge; on the side faces, in a band 2.5 texels high above it
(note 5: the face mostly white, the stripes narrow). Throat and lip are black.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

GREY = ramp("badger_grey")
DARK = ramp("badger_dark")
WHITE = ramp("badger_white")

HEAD = ["skull", "muzzle", "snout", "nose", "ear_right", "ear_left"]
EARS = ["ear_right", "ear_left"]
CLAWS = ["front_claws_right", "front_claws_left"]
FRINGES = ["fringe_right", "fringe_left"]

# Eyes: the skull front's top row (y 7..8), in the outer column of each stripe (x 2..3),
# on the front only (note 5). One texel each, the darkest shade; closed, the stripe's shade.
EYE = """
    d0
"""
SHUT = """
    d2
"""
# Nose pad, the nose's front (2 x 2): black, the top edge a step lighter (wet shine).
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
    """The face stripes, from the nose over the eyes to the ears (the docstring's rule)."""
    lower = 4 + (p.z + 14) * 2.5 / 7
    side = np.abs(p.nx) > 0.5
    across = (np.abs(p.x) >= 1) & (np.abs(p.x) < 3) & (p.y >= lower)
    band = (p.y >= lower) & (p.y < lower + 2.5)
    return has(p, HEAD) & np.where(side, band, across) & ~has(p, EARS)


def head_dark(p):
    """Black on the head: the stripes, the nose, the throat (the skull's underside and its
    lowest row), the lip under the
    nose, and the ears except their tips."""
    lip = (p.cube == "snout") & (p.y < 4)
    ear = has(p, EARS) & ~((p.ny > 0.5) | (p.fy == 0))
    throat = (p.cube == "skull") & ((p.ny < -0.5) | (p.y < 4))
    return stripe(p) | (p.cube == "nose") | throat | lip | ear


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
    sheet.shade(DARK, break_up(dark, shift=0.8, speckle=0.03, seed=3, mirror=True), where=head_dark)
    # The claws are horn, smooth: one pale shade per claw, the tips a step darker, with
    # black gaps between them (every other column across the paw).
    sheet.shade(WHITE, lambda p: 1 - (p.nz < -0.5) * 1.0, cubes=CLAWS)
    sheet.shade(DARK, 1, cubes=CLAWS, where=lambda p: (np.floor(np.abs(p.x)) % 2 == 0) & (np.abs(p.nx) < 0.5))
    sheet.feature("nose", "north", NOSE, {"d": DARK})
    eye = SHUT if blink else EYE
    sheet.feature("skull", "north", eye, {"d": DARK}, at=(1, 0), mirror=True)
    # The flank fur: a ragged lower edge, different on the two sides.
    up = lambda p: p.fh - 1 - p.fy
    sheet.clear(cubes=FRINGES, where=lambda p: (up(p) == 0) & (p.noise(0.7, seed=7) < 0.45))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
