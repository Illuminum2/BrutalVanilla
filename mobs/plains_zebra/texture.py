"""The plains zebra's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white of the coat, skunk_black (6) for the stripes, the muzzle,
the mane and the tail tuft, badger_dark (5) for the hooves and the eyes; the young form swaps the
white and the black for squirrel_cream and squirrel_dark; the coat shadow's faint bands on the rump
are squirrel_cream on the adult and squirrel_dark on the foal.
White with near-black stripes drawn by hand (the maps below): upright on the barrel, fanning out over
the haunch and level on the legs, rings round the neck into the mane, lines down the forehead; dark
lines along the spine and the belly that the stripes run into; a black nose, black ear tips, a black tail.
Tops lighter, bottoms and backs darker; within the white and the black calm clumps of neighbouring shades.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

WHITE = ramp("badger_white")[1:]   # 4 steps; the darkest is kept for the shading's underside
BLACK = ramp("skunk_black")[:3]    # 3 steps of the stripes, so a striped face stays at 7 colours
DARK = ramp("badger_dark")[:3]     # hooves and eyes
CREAM = ramp("squirrel_cream")     # the young form's coat ground, a warm pale brown (4 steps)
BROWN = ramp("squirrel_dark")      # the young form's brown-black stripes and the coat's shadow stripes

SEED = 343          # picked over every form and coat for the smallest one-colour patches
COATS = (None, "shadow")
LID = {False: WHITE, True: CREAM}   # the shut eyelid's ramp, its darkest step: adult, foal


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation, for every part: tops lighter, bottoms and backs darker. No shade where boxes meet: the neck slides
    out of the chest to graze and the shins turn, and either would show it as a painted line."""
    return (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.9 - (np.abs(p.nx) > 0.5) * 0.2 - (p.nz > 0.5) * 0.5


def clumps(p, size=2.6):
    """-1, 0 or 1 per texel: calm clumps of 2 to 6 texels with uneven edges, running on from box to box."""
    at = np.stack([p.x, p.y, p.z]) / size
    cell, best, tone = np.floor(at), np.full(len(p), np.inf), np.zeros(len(p))
    for step in np.ndindex(3, 3, 3):
        near = cell + np.array(step)[:, None] - 1
        place = near + np.stack([hash_noise(SEED + axis, *near) for axis in range(3)])
        distance = ((at - place) ** 2).sum(axis=0)
        closer = distance < best
        best = np.where(closer, distance, best)
        tone = np.where(closer, np.floor(hash_noise(SEED + 3, *near) * 3) - 1, tone)
    return tone


def clumped(rule, top, low=-1, size=2.6):
    """The rule on whole steps, at most `top`, moved up or down a step in clumps."""
    return lambda p: np.clip(np.clip(np.round(rule(p)), 1, top) + np.maximum(clumps(p, size), low), 0, top)


def white(p):
    """The coat's white: a shade darker towards the belly and down the legs."""
    base = 2.3 + light(p) + np.clip((p.y - 12) / 16, -0.5, 0.7)
    return np.clip(base, 0.4, 3.4)


def leg(p):
    return starts(p, "front_", "hind_")


def head(p):
    return starts(p, "skull", "muzzle")


def unturn(y, z, pivot, angle):
    """A point's y and z in a part's own frame: the part's rest rotation about x undone."""
    a = np.radians(angle)
    dy, dz = y - pivot[1], z - pivot[2]
    return (pivot[1] + np.cos(a) * dy + np.sin(a) * dz,
            pivot[2] - np.sin(a) * dy + np.cos(a) * dz)


class Frames:
    """The neck's and the head's own axes, read from the model, so their stripes run across them
    whatever angle they rest at (notes 10, 12)."""

    def __init__(self, model):
        self.neck = model.part("neck")
        self.head = model.part("head")
        box = next(b for b in self.neck.children if b.name == "neck")
        self.shorter = NECK_TOP - box.to[1]              # rows the foal's neck is shorter, taken off its foot

    def in_neck(self, p):
        return unturn(p.y, p.z, self.neck.pivot, self.neck.rotation[0])

    def in_head(self, p):
        y, z = self.in_neck(p)
        return unturn(y, z, self.head.pivot, self.head.rotation[0])

    def head_front(self):
        """The skull's front, along the head's own z."""
        return min(box.from_[2] for box in self.head.children if getattr(box, "name", "") == "skull")


# The stripes, drawn by hand as maps of whole texels ("#" dark), in the coordinates neighbouring
# faces share, so a stripe meets its continuation at every edge. Left and right mirror. As on the
# animal: 1 to 3 texels wide, forking on the shoulder and the neck, upright on the barrel, then
# fanning out over the haunch, wider and flatter towards the tail, until they lie level on the legs.

# The flank, seen from the side with the head to the left: rows y 21 down to 13, columns z -12 to 9
# (chest and rump both read it; the foal's shorter boxes leave out its ends).
FLANK = (".##..##..###" "...###..##",
         ".##..##..###" "...###..##",
         ".##..##..##." "..###..###",
         ".##..##..##." "..###..###",
         ".##..##..##." "..##..###.",
         ".##.####.##." ".###..##..",
         "##..#..#.##." ".##..###..",
         "##.##..#.##." ".##..##..#",
         "##.##..#.##." "##..###.##")
FLANK_TOP, FLANK_FRONT = 21, -12
# The breast, one half of the chest's front from its edge to the middle, rows y 21 down to 12:
# chevrons that hang from the neck.
BREAST = ("..###", "...##", "#....", "###..", ".####", "...##", "##...", "####.", "..###", ".....")
# The buttocks, one half of the rump's back from its edge to the middle, rows y 21 down to 13: the
# flank's bands go on round the corner and rise to the tail.
BUTTOCK = ("#....", "##...", "#####", "#.###", ".....", "...##", "..###", "####.", "##...")
# The legs from the side, front to back, rows y 12 down to the hoof (rows 1 and 0, painted there):
# wide bands above, thin ones at the cannon. White on both sides of the knee (y 7) and the hock (y 9): a band there
# would jump as the joint bends.
FRONT_LEG = ("...", "...", ".##", "###", "...", "...", "...", "###", "...", "###", "...", "...", "...")
HIND_LEG = ("###", ".##", "...", "...", "...", "###", "##.", "...", "...", "###", "...", "...", "...")
# Neck: rings across its own length (its rows, up to NECK_TOP at the head), on the box and the mane alike. White
# where the skull lies over it, as the back of the cheek, for the two change places when the head turns; the mane there is
# black as the forelock.
RINGS = (15, 16, 19, 20, 21, 24, 25)
NECK_TOP = 30
# Where the neck stands in the back, both are black: neck and mane on top up to this row, and the back behind it, or their stripes
# would trade places at every nod.
ROOT = 19
WITHERS = (7, 8)     # columns of FLANK
# The skull's side, front to back, top row first (". " round the eye, see EYE_RING), and its top,
# front row first, from edge to edge: two lines that part on the forehead and meet under the mane.
CHEEK = ("#.......",
         "#.......",
         "#.......",
         "##...##.",
         ".#...#..",
         ".##.##..")
FOREHEAD = ("#.##.#", ".#..#.", ".#..#.", ".#..#.", "..##..", "..##..", "#.##.#", "#.##.#")
# The eye, two texels long, one texel below the skull's top: (rows from the skull's front, texels
# down). The stripes stop a texel short of it all round, the corners too, or the dark eye joins
# them in the game's side shade (#347).
EYE = ((3, 4), (1,))
EYE_RING = ((2, 5), (0, 1, 2))


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def drawn(rows, row, column):
    """The dark texels of a map at these rows and columns; beyond its edges the edge repeats."""
    grid = np.array([[ch == "#" for ch in line] for line in rows])
    return grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def edge(p):
    """Texels in from the flank: 0 at the body's sides, 4 beside its middle line."""
    x = cell(p.x - 0.5 * p.nx)
    return np.minimum(x + 5, 4 - x)


def flank(p):
    """Each body texel as a row and column of FLANK. On the rump's top the stripes turn a
    texel towards the tail beside the spine."""
    y, z = cell(p.y - 0.5 * p.ny), cell(p.z - 0.5 * p.nz)
    z = np.where((p.face == "up") & (z >= 0) & (edge(p) >= 3), z - 1, z)
    return FLANK_TOP - y, z - FLANK_FRONT


def body_stripes(p):
    """The barrel, the haunch and the breast, with the dark lines along the rump's spine and the belly."""
    row, column = flank(p)
    side = drawn(FLANK, row, column)
    breast = drawn(BREAST, row, edge(p))
    buttock = drawn(BUTTOCK, row, edge(p))
    belly = np.where(edge(p) == 3, False, side | (edge(p) == 4))
    return np.select([p.face == "up", p.face == "down", p.face == "north", p.face == "south"],
                     [side | ((edge(p) == 4) & (p.z > 0)) | (np.isin(column, WITHERS) & (edge(p) > 1)), belly, breast, buttock], side)


def neck_stripes(p, frames):
    along, _ = frames.in_neck(p)
    row = cell(along - 0.5 * (p.face == "up")) + frames.shorter
    return np.isin(row, RINGS) | starts(p, "forelock") | (starts(p, "mane") & (row > 26)) | ((starts(p, "mane") | (p.face == "south")) & (row < ROOT))


def face_stripes(p, frames):
    _, along = frames.in_head(p)
    back = cell(along - frames.head_front())               # rows behind the skull's front
    back = np.clip(back, 0, len(FOREHEAD) - 1)
    x = cell(p.x - 0.5 * p.nx) + 3
    front = np.where((p.fx == 0) | (p.fx == p.fw - 1), drawn(CHEEK, p.fy, 0),
                     (p.fy == 0) & drawn(FOREHEAD, 0, x))
    return np.select([p.face == "north", p.face == "up", p.face == "down"],
                     [front, drawn(FOREHEAD, back, x), drawn(CHEEK, 5, back)], drawn(CHEEK, p.fy, back))


def nose(p):
    """The black of the muzzle; its hindmost row is still striped, as the face."""
    behind = np.select([p.face == "up", p.face == "down"], [p.fy, p.fh - 1 - p.fy], 9)
    behind = np.where(p.face == "east", p.fx, np.where(p.face == "west", p.fw - 1 - p.fx, behind))
    return starts(p, "muzzle") & ((behind > 0) | ((p.face == "up") & (np.abs(p.x) < 1)))


def leg_stripes(p):
    front = starts(p, "front_")
    column = np.zeros(len(p), dtype=int)
    for legs in (front, ~front & leg(p)):
        if legs.any():
            column[legs] = cell(p.z - 0.5 * p.nz)[legs] - cell(p.z[legs].min())
    row = 12 - cell(p.y - 0.5 * p.ny)
    column = np.clip(column, 0, 2)
    return np.where(front, drawn(FRONT_LEG, row, column), drawn(HIND_LEG, row, column))


def stripes(p, frames):
    """The dark bands everywhere but the muzzle, the hooves, the ears and the tail."""
    return np.select([leg(p), starts(p, "neck", "mane", "forelock"), starts(p, "skull"), starts(p, "muzzle")],
                     [leg_stripes(p), neck_stripes(p, frames), face_stripes(p, frames), False], body_stripes(p))


def shadow(p):
    """The coat shadow, the hinder texel of the white bands on the haunch's sides only, as on the
    southern herds (Burchell's and Chapman's zebra)."""
    row, column = flank(p)
    dark = lambda step: drawn(FLANK, row, column + step)
    pale = ~dark(-1) & ~dark(0) & dark(1)
    return starts(p, "rump") & (np.abs(p.nx) > 0.5) & (column > 11) & pale


def hoof(p):
    return leg(p) & (p.y < 1.6)


def ear(p):
    """Dark tips and rims, the inside pale."""
    rim = (p.fy == 0) | (p.fx == 0) | (p.fx == p.fw - 1)
    return np.where(rim | ~ear_inside(p), 1.6 + light(p) * 0.4, np.nan)


def ear_inside(p):
    return (p.nz < -0.5) & (p.fy > 0)


def eye_cells(p, frames, rows, down):
    """Texels of the skull's sides at these rows from its front and these texels down from its top.
    Counted along the head, not across the face: the two sides' columns run opposite ways."""
    _, along = frames.in_head(p)
    return ((np.abs(p.nx) > 0.5) & np.isin(p.fy, down)
            & np.isin(cell(along - frames.head_front()), rows))


def paint(model, blink=False, form=None, coat=None):
    # The young form wears a warm pale brown ground with brown-black stripes, as the foals of the plains zebra do.
    foal = form == "young"
    ground = CREAM if foal else WHITE
    ink = BROWN if foal else BLACK
    frames = Frames(model)
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    ground_shade = (lambda p: 1.7 + light(p) * 0.8 + np.clip((p.y - 12) / 16, -0.5, 0.7)) if foal else white
    sheet.shade(ground, clumped(ground_shade, top=3))
    sheet.shade(ground, clumped(ground_shade, top=3, low=0), where=head)      # calm round the eye
    if coat == "shadow":
        # Subtle: the adult's a pale warm tan, the foal's a brown a little darker than its ground.
        sheet.shade(BROWN if foal else CREAM, lambda p: (5.0 if foal else 1.2) + light(p) * 0.3, where=shadow)
    # The black: every other clump a shade lighter, so a broad stripe is not one flat colour.
    sheet.shade(ink, clumped(lambda p: 1.2 + light(p) * 0.6, top=2, low=0), where=lambda p: stripes(p, frames))
    sheet.shade(ink, clumped(lambda p: 1.1 + light(p) * 0.5, top=2, size=1.8), where=nose)
    sheet.shade(ink, clumped(lambda p: 1.2 + light(p) * 0.4, top=2, size=1.8), cubes=["tail", "tuft"])
    sheet.shade(ink, lambda p: 0.4 + light(p) * 0.3, where=hoof)
    sheet.shade(ink, lambda p: 1.4 + light(p) * 0.4, cubes=pick("ear"), where=ear)
    sheet.shade(ground, lambda p: 2.6 + light(p) * 0.4, cubes=pick("ear"), where=ear_inside)
    sheet.shade(ground, lambda p: np.where(eye_cells(p, frames, *EYE_RING), 3.0, np.nan), cubes=pick("skull"))
    # Open near black, shut a lid in the coat's own shade: darker than the ring, far lighter than the eye.
    sheet.shade(LID[foal] if blink else DARK, lambda p: np.where(eye_cells(p, frames, *EYE), 0.0, np.nan),
                cubes=pick("skull"))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
