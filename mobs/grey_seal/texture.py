"""The grey seal's texture: the bull's coat, painted by rules in model space.

Ramps: badger_grey (0 dark cool charcoal .. 6 pale warm grey) for the coat, badger_dark (0 .. 4,
near-black) for the eyes, nostrils, mouth line and claws.

The bull is dark: back and flanks at steps 1 to 2, the belly lighter (3), with pale blotches
(1 step lighter) in clumps about 2 texels across, fewer on the head. Bottoms and joints a step
darker; tops a step lighter, light from above. The flippers are a step darker than the body.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("badger_grey")
DARK = ramp("badger_dark")

HEAD = ("skull", "muzzle", "jaw")
FLIPPERS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def _in(p, names):
    return np.isin(p.cube, names)


def coat(p):
    """Ramp index of the coat before break_up."""
    v = 2.1 + 0.08 * p.y                                  # a little lighter up the flanks
    v = v + 1.4 * (p.y < 2.5) * (p.ny < 0.5)              # the paler belly band along the ground
    v = v + 0.4 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5)      # light from above; undersides dark
    v = v - 0.5 * (p.nz > 0.5)                            # faces looking back a little darker
    v = v - 1.0 * (p.joint < 1)                           # where boxes meet
    v = np.where(_in(p, FLIPPERS), v - 0.8, v)            # flippers darker
    v = np.where(_in(p, ("muzzle",)), v + 0.6, v)         # the muzzle a shade greyer
    # Pale blotches on the dark coat, larger on the body than on the head and flippers.
    blotch = p.noise(2.0, seed=11)
    small = _in(p, HEAD + FLIPPERS)
    v = v + np.where(blotch > np.where(small, 0.78, 0.7), 1.0, 0.0)    # note 13: subtler (was 1.7 steps)
    # The head keeps to four coat steps, so a face with its eyes stays within 7 colours.
    return np.where(_in(p, HEAD), np.clip(v, 1.2, 4.0), np.clip(v, 0, 4.0))


def paint(model, blink=False):
    sheet = Sheet(model.read())
    sheet.shade(COAT, break_up(coat, shift=0.9, speckle=0.03))   # note 13: calmer (was 1.2 and 0.05)
    _face(sheet, blink)
    _claws(sheet)
    sheet.match_flush()
    return sheet.image


EYE_FRONT = """
    c1
    c0
"""
EYE_SIDE = """
    c0 c1
    c1 c1
"""
LID_FRONT = """
    b1
    b1
"""
LID_SIDE = """
    b1 b1
    b1 b2
"""
NOSTRILS = """
    .. c1 .. .. c1 ..
    .. .. c0 c0 .. ..
"""
MOUTH = """
    .. c3 c2 c2 c3 ..
"""


def _face(sheet, blink):
    ramps = {"b": COAT, "c": DARK}
    # Front of the skull: an eye in the outer column on each side of the muzzle, rows 1-2.
    sheet.feature("skull", "north", LID_FRONT if blink else EYE_FRONT, ramps, at=(0, 1), mirror=True)
    # The skull's sides: the eye continues round the corner, the two front columns.
    sheet.feature("skull", "east", LID_SIDE if blink else EYE_SIDE, ramps, at=(4, 1), mirror=True)
    sheet.feature("muzzle", "north", NOSTRILS, ramps, at=(0, 1))
    sheet.feature("muzzle", "north", MOUTH, ramps, at=(0, 4))


def _claws(sheet):
    """Five short dark claws on each fore flipper's tip: a uniform horn colour (claws are)."""
    claw = lambda p: (p.fy == p.fh - 1) & (np.abs(p.ny) < 0.5) & (p.fx % 2 == 0)
    sheet.shade(DARK, lambda p: np.where(claw(p), 2, np.nan), cubes=list(FLIPPERS[:2]))
