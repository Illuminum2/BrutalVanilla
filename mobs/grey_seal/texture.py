"""The grey seal's texture: the coat, painted by rules and hand-drawn blotch maps in model space.

Ramps: badger_grey (0 dark cool charcoal .. 6 pale warm grey) for the coat, badger_dark (0 .. 4,
near-black) for the eyes, nostrils, mouth line and claws, badger_white (0 .. 4) for the pup's coat.

The bull is dark: back and flanks at step 2, the belly lighter (3), with a few pale blotches (1 step
lighter, BULL_SIDE and BULL_BACK) in clumps of 2 to 4 texels, few on the neck and none on the face.
Undersides a step darker; tops a little lighter, light from above. The flippers are a step darker than
the body.

The cow (form female) is the other way round: silver-grey (steps 3 to 4) with more and larger dark
blotches (COW_SIDE, COW_BACK), the belly paler still. The pup (form young) wears the white woolly
lanugo: badger_white with a soft woolly break-up, the flippers greyer, and large dark eyes.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

COAT = ramp("badger_grey")
WHITE = ramp("badger_white")
DARK = ramp("badger_dark")

HEAD = ("skull", "muzzle", "jaw")
FLIPPERS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def mottled(rule, spread=2.0, scale=2.4, speckle=0.03, seed=41):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    plain faces so get no patch of one colour, and no fine noise either."""
    def painted(p):
        at = np.stack([p.x, p.y, p.z]) / scale
        nearest, tone = np.full(at.shape[1:], np.inf), np.zeros(at.shape[1:])
        for step in product((-1, 0, 1), repeat=3):
            cell = [(np.floor(c) + s).astype(np.int64) for c, s in zip(at, step)]
            away = sum((c + hash_noise(seed + i, *cell) - a) ** 2 for i, (c, a) in enumerate(zip(cell, at)))
            tone = np.where(away < nearest, hash_noise(seed + 3, *cell), tone)
            nearest = np.minimum(away, nearest)
        dots = p.grain(seed + 1)
        value = np.asarray(rule(p) if callable(rule) else rule, dtype=float)
        return np.floor(value + spread * (tone - 0.5) + 0.5) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return painted


def _in(p, names):
    return np.isin(p.cube, names)


# The blotches, a texel a character, the nose end on the left: a flank from the back's edge down, and the
# back from the right side to the left. The left flank wears the same map from another column on.
BULL_SIDE = """
    ..............##......................
    ....##.......####..........##.........
    ...###........##..........####....#...
    ....#..............#.......##.........
    ..............................#.......
    .........##..........#...........##...
    ........####........###.........###...
    .........#...........##...#...........
    ......................................
    ......................................
"""
BULL_BACK = """
    ..............##......................
    ......#.................##............
    .....###...............####......#....
    ......##......#.........#.............
    .............###......................
    ............###.....#.........##......
    .............#.................##.....
    ......................##..............
    ...##................###........#.....
    ..###.........#.......#...............
    ...#.........##............##.........
    ..........................##..........
"""
COW_SIDE = """
    ...##........###.........##.......#...
    ..####......#####.......####.....##...
    ...###.......###....#....##...........
    .........#.........###........##......
    ......#.###.........#.......####......
    .........##...##.............##...#...
    ..##.........####......##.........##..
    ...#..........##......###..#..........
    .......#...............#..............
    ......................................
"""
COW_BACK = """
    ...##........###.........##.......#...
    ....#.........##........###......##...
    ........##...............#............
    .......####........##.........#.......
    ..#.....###.......####.......###......
    .##................###........#.......
    .............##...............#...##..
    ......#.....####.......##..........#..
    .....###.....##.......####............
    ......#................##.....##......
    ..#.........#.....#..........####.....
    .###.......###...##...........#.......
"""
MAP_FRONT = -15                                       # the z of a map's first column


class Frame:
    """The neck's own axes, read from the model: its blotches run on from the body's at any rest angle."""

    def __init__(self, model):
        self.neck = model.part("neck")

    def cells(self, p):
        """Each texel's x, y and z cell, the neck's rest rotation undone."""
        angle = np.radians(self.neck.rotation[0])
        dy, dz = p.y - self.neck.pivot[1], p.z - self.neck.pivot[2]
        on_neck = p.cube == "neck"
        y = np.where(on_neck, self.neck.pivot[1] + np.cos(angle) * dy + np.sin(angle) * dz, p.y)
        z = np.where(on_neck, self.neck.pivot[2] - np.sin(angle) * dy + np.cos(angle) * dz, p.z)
        return _cell(p.x), _cell(y), _cell(z)


def _cell(v):
    return np.floor(v + 1e-6).astype(int)


def blotches(p, frame, side, back, top):
    """The blotched texels of the trunk and neck; top is the y of the flank map's first row."""
    side, back = (np.array([[c == "#" for c in line] for line in rows.split()]) for rows in (side, back))
    x, y, z = frame.cells(p)
    column = z - MAP_FRONT
    flank = side[np.clip(top - y, 0, len(side) - 1), (column + np.where(p.x < 0, 11, 0)) % side.shape[1]]
    over = back[np.clip(x + 6, 0, len(back) - 1), column % back.shape[1]]
    on_trunk = _in(p, ("neck", "chest", "loin"))
    return on_trunk & np.where(p.ny > 0.5, over, flank & (np.abs(p.nx) > 0.5))


def shaded(p, belly):
    """The light on the coat, in steps: tops lighter, undersides and flippers darker, and the paler
    belly along the ground, its edge uneven."""
    edge = belly + np.where(p.noise(3.0, seed=5) > 0.5, 1, 0)
    v = 1.0 * ((p.y < edge) & (p.ny < 0.5) & _in(p, ("chest", "loin")))
    v = v + 0.4 * (p.ny > 0.5) - 0.55 * (p.ny < -0.5) - 0.4 * (p.nz > 0.5)
    v = v - 0.4 * (p.joint < 1) * ~_in(p, HEAD + ("neck",))    # where boxes meet
    return np.where(_in(p, FLIPPERS), v - 0.6 - 0.5 * (p.fy >= p.fh - 2) * _in(p, FLIPPERS[:2]), v)


def calm(rule):
    """A sleek coat: the rule in broad clumps, the muzzle calmer than the rest."""
    body, muzzle = mottled(rule), mottled(rule, spread=1.0)
    return lambda p: np.where(_in(p, ("muzzle", "jaw")), muzzle(p), body(p))


def bull_coat(p, frame):
    """Ramp index of the bull's coat before calm(): dark, with pale blotches."""
    v = 2.0 + shaded(p, belly=2)
    v = np.where(_in(p, ("muzzle", "jaw")), v + 1.0, v)   # the muzzle a shade greyer
    v = v + blotches(p, frame, BULL_SIDE, BULL_BACK, top=9)
    # The head keeps to four coat steps, so a face with its eyes stays within 7 colours.
    return np.where(_in(p, HEAD), np.clip(v, 1.3, 3.6), np.clip(v, 0.3, 4.0))


def cow_coat(p, frame):
    """The cow: silver-grey, paler towards the belly, with dark blotches."""
    v = 3.3 + shaded(p, belly=1)
    v = v - 1.6 * blotches(p, frame, COW_SIDE, COW_BACK, top=7)
    return np.where(_in(p, HEAD), np.clip(v, 1.5, 4.4), np.clip(v, 0.5, 5.0))


def pup_coat(p):
    """The pup's white lanugo: steps 2 to 4 of badger_white, shaded like the adults' coat."""
    v = 3.0 + 0.1 * p.y
    v = v + 0.6 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5)
    v = v - 0.5 * (p.nz > 0.5)
    v = v - 0.8 * (p.joint < 1)
    v = np.where(_in(p, FLIPPERS), v - 1.2, v)            # the flippers' fur thinner, greyer
    v = np.where(_in(p, ("muzzle", "jaw")), v - 0.6, v)
    return np.clip(v, 0.8, 3.4)


def paint(model, blink=False, form=None):
    sheet = Sheet(model.read())
    frame = Frame(model)
    if form == "young":
        sheet.shade(WHITE, calm(pup_coat))   # woolly
    elif form == "female":
        sheet.shade(COAT, calm(lambda p: cow_coat(p, frame)))
    else:
        sheet.shade(COAT, calm(lambda p: bull_coat(p, frame)))   # note 13: calm
    _face(sheet, blink, form)
    _claws(sheet, WHITE if form == "young" else DARK, 0 if form == "young" else 2)
    sheet.match_flush()
    return sheet.image


# The eyes are dark with a faint glint from their own ramp; a lid is the coat, a step darker than round
# the eye, over a dark lash line.
EYE_FRONT = """
    c1
    c0
"""
EYE_SIDE = """
    c3 c1
    c0 c0
"""
LID_FRONT = """
    b1
    c3
"""
LID_SIDE = """
    b1 b1
    c3 c3
"""
LID_SIDE_COW = """
    b2 b2
    c3 c3
"""
LID_FRONT_COW = """
    b2
    c3
"""
# The bull's muzzle front: a small dark nose on its upper part, and the mouth line above the jaw.
NOSE = """
    .. b1 c0 c0 b1 ..
    .. .. b1 b1 .. ..
"""
MOUTH = """
    .. c4 c3 c3 c4 ..
"""
# The cow's muzzle, 4 wide and 4 high; the pup's, 4 wide and 3 high, a dark button nose and a soft grey
# mouth (a dark mouth line on the small white face read as a bar).
NOSE_COW = """
    b2 c0 c0 b2
"""
MOUTH_COW = """
    b2 c3 c3 b2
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
    c4 ..
"""
LID_PUP_SIDE = """
    w2 w2
    c4 c4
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
    sheet.feature("skull", "north", (LID_FRONT_COW if form else LID_FRONT) if blink else EYE_FRONT, ramps, at=(0, 1), mirror=True)
    # The skull's sides: the eye continues round the corner, the two front columns.
    sheet.feature("skull", "east", (LID_SIDE_COW if form else LID_SIDE) if blink else EYE_SIDE, ramps, at=side_at, mirror=True)
    if form == "female":
        sheet.feature("muzzle", "north", NOSE_COW, ramps, at=(0, 1))
        sheet.feature("muzzle", "north", MOUTH_COW, ramps, at=(0, 3))
    else:
        sheet.feature("muzzle", "north", NOSE, ramps, at=(0, 1))
        sheet.feature("muzzle", "north", MOUTH, ramps, at=(0, 4))


def _claws(sheet, horn, step):
    """Short claws on each fore flipper's tip: a uniform horn colour (claws are), dark, the pup's grey."""
    claw = lambda p: (p.fy == p.fh - 1) & (np.abs(p.ny) < 0.5) & (p.fx % 2 == 0)
    sheet.shade(horn, lambda p: np.where(claw(p), step, np.nan), cubes=list(FLIPPERS[:2]))
