"""The grey seal's texture: the bull's coat, painted by rules in model space.

Ramps: badger_grey (0 dark cool charcoal .. 6 pale warm grey) for the coat, badger_dark (0 .. 4,
near-black) for the eyes, nostrils, mouth line and claws, badger_white (0 .. 4) for the pup's coat.

The bull is dark: back and flanks at steps 1 to 2, the belly lighter (3), with pale blotches
(1 step lighter) in clumps about 2 texels across, fewer on the head. Bottoms and joints a step
darker; tops a step lighter, light from above. The flippers are a step darker than the body.

The cow (form female) is the other way round: silver-grey (steps 3 to 4) with dark blotches, the
belly paler still. The pup (form young) wears the white woolly lanugo: badger_white with a soft
woolly break-up, the flippers greyer, and large dark eyes.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("badger_grey")
WHITE = ramp("badger_white")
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


def cow_coat(p):
    """The cow: silver-grey, paler towards the belly, with dark blotches."""
    v = 3.2 + 0.05 * p.y
    v = v + 1.0 * (p.y < 2) * (p.ny < 0.5)                # the cream-grey belly
    v = v + 0.4 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5)
    v = v - 0.5 * (p.nz > 0.5)
    v = v - 1.0 * (p.joint < 1)
    v = np.where(_in(p, FLIPPERS), v - 0.8, v)
    blotch = p.noise(2.0, seed=23)
    small = _in(p, HEAD + FLIPPERS)
    v = v - np.where(blotch > np.where(small, 0.78, 0.68), 1.6, 0.0)    # dark blotches on the pale coat
    return np.where(_in(p, HEAD), np.clip(v, 1.5, 4.4), np.clip(v, 0.5, 5.0))


def pup_coat(p):
    """The pup's white lanugo: steps 2 to 4 of badger_white, shaded like the adults' coat."""
    v = 3.0 + 0.1 * p.y
    v = v + 0.6 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5)
    v = v - 0.5 * (p.nz > 0.5)
    v = v - 0.8 * (p.joint < 1)
    v = np.where(_in(p, FLIPPERS), v - 1.2, v)            # the flippers' fur thinner, greyer
    v = np.where(_in(p, ("muzzle", "jaw")), v - 0.6, v)
    return np.clip(v, 0, 4)


def paint(model, blink=False, form=None):
    sheet = Sheet(model.read())
    if form == "young":
        sheet.shade(WHITE, break_up(pup_coat, shift=1.0, scale=1.5, speckle=0.04))   # woolly
    elif form == "female":
        sheet.shade(COAT, break_up(cow_coat, shift=0.9, speckle=0.03))
    else:
        sheet.shade(COAT, break_up(coat, shift=0.9, speckle=0.03))   # note 13: calmer (was 1.2 and 0.05)
    _face(sheet, blink, form)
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


# The cow's muzzle, 4 wide and 4 high; the pup's, 4 wide and 3 high, a dark button nose and a soft grey
# mouth (a dark mouth line on the small white face read as a bar).
NOSTRILS_4 = """
    c1 .. .. c1
    .. c0 c0 ..
"""
MOUTH_4 = """
    c3 c2 c2 c3
"""
NOSE_PUP = """
    .. c0 c0 ..
    .. .. .. ..
    .. w1 w1 ..
"""
# The pup's large eyes: three texels on the skull's front corner (the muzzle covers the third row
# below the first), round the corner two by two.
EYE_PUP_FRONT = """
    c0 c1
    c0 ..
"""
LID_PUP_FRONT = """
    w2 w2
    w1 ..
"""
LID_PUP_SIDE = """
    w2 w2
    w1 w2
"""


def _face(sheet, blink, form=None):
    ramps = {"b": COAT, "c": DARK, "w": WHITE}
    side_at = {None: (4, 1), "female": (3, 1), "young": (3, 1)}[form]   # the two front columns of the side
    if form == "young":
        sheet.feature("skull", "north", LID_PUP_FRONT if blink else EYE_PUP_FRONT, ramps, at=(0, 1), mirror=True)
        sheet.feature("skull", "east", LID_PUP_SIDE if blink else EYE_SIDE, ramps, at=side_at, mirror=True)
        sheet.feature("muzzle", "north", NOSE_PUP, ramps, at=(0, 0))
        return
    # Front of the skull: an eye in the outer column on each side of the muzzle, rows 1-2.
    sheet.feature("skull", "north", LID_FRONT if blink else EYE_FRONT, ramps, at=(0, 1), mirror=True)
    # The skull's sides: the eye continues round the corner, the two front columns.
    sheet.feature("skull", "east", LID_SIDE if blink else EYE_SIDE, ramps, at=side_at, mirror=True)
    if form == "female":
        sheet.feature("muzzle", "north", NOSTRILS_4, ramps, at=(0, 1))
        sheet.feature("muzzle", "north", MOUTH_4, ramps, at=(0, 3))
    else:
        sheet.feature("muzzle", "north", NOSTRILS, ramps, at=(0, 1))
        sheet.feature("muzzle", "north", MOUTH, ramps, at=(0, 4))


def _claws(sheet):
    """Five short dark claws on each fore flipper's tip: a uniform horn colour (claws are)."""
    claw = lambda p: (p.fy == p.fh - 1) & (np.abs(p.ny) < 0.5) & (p.fx % 2 == 0)
    sheet.shade(DARK, lambda p: np.where(claw(p), 2, np.nan), cubes=list(FLIPPERS[:2]))
