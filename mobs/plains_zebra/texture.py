"""The plains zebra's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white of the coat, skunk_black (6) for the stripes, the muzzle,
the mane and the tail tuft, badger_dark (5) for the hooves and the eyes; the young form swaps the
white and the black for squirrel_cream and squirrel_dark; the coat shadow's faint bands on the rump
are squirrel_cream on the adult and squirrel_dark on the foal.
White with bold near-black stripes drawn by hand (the lists below): upright bars on the barrel and
straight across the back, diagonals leaning back over the rump and the haunch that meet in Vs over
the black tail, rings round the neck into the mane, round the legs and round the head, a line down
the forehead; a black muzzle and jaw, black ear tips, a black tail.
Tops lighter, bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")[1:]   # 4 steps; the darkest is kept for the shading's underside
BLACK = ramp("skunk_black")[:3]    # 3 steps of the stripes, so a striped face stays at 7 colours
DARK = ramp("badger_dark")[:3]     # hooves and eyes
CREAM = ramp("squirrel_cream")     # the young form's coat ground, a warm pale brown (4 steps)
BROWN = ramp("squirrel_dark")      # the young form's brown-black stripes and the coat's shadow stripes

LID = {False: ramp("badger_white"), True: CREAM}   # the shut eyelid's ramp, its darkest step: adult, foal


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part: tops lighter, bottoms and backs darker."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.9 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def white(p):
    """The coat's white: a shade darker towards the belly and down the legs."""
    base = 2.3 + light(p) + np.clip((p.y - 12) / 16, -0.5, 0.7)
    return np.clip(base, 0.4, 3.4)


def leg(p):
    return starts(p, "front_leg", "hind_leg", "thigh")


def head(p):
    return starts(p, "skull", "muzzle", "jaw")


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
        boxes = {b.name: b for b in model.part("body").children if hasattr(b, "from_")}
        self.chest_front = boxes["chest"].from_[2]
        self.rump_front = boxes["rump"].from_[2]
        self.rump_length = boxes["rump"].size[2]

    def in_neck(self, p):
        return unturn(p.y, p.z, self.neck.pivot, self.neck.rotation[0])

    def in_head(self, p):
        y, z = self.in_neck(p)
        return unturn(y, z, self.head.pivot, self.head.rotation[0])

    def head_front(self):
        """The skull's front, along the head's own z."""
        return min(box.from_[2] for box in self.head.children if getattr(box, "name", "") == "skull")


# The stripes, drawn by hand on graph paper (the owner's round 3): few, bold, whole-texel bands,
# about half black and half white, each 2 texels wide with 2 of white between. Every list below
# names the dark texel rows or columns of a face in the coordinates it shares with its
# neighbours, so a stripe meets its continuation at every edge. Left and right mirror.

# Barrel: upright bars, counted in texel columns from the chest's front, the same on both sides
# and straight across the back.
BARREL = (1, 2, 5, 6, 9, 10)
# The chest's front face: two bars each side of the middle (x cells, 0 is just right of it).
CHEST_FRONT = (-3, -2, 1, 2)
# Rump, haunch and the rump's back: the bars lean back into diagonals, one texel forward for every
# two down. One tile of the flank, rows from the back's edge (y 21) down, columns z 0..3 from the
# rump's front, repeated; the back face carries it on round the corner, so the diagonals meet in
# Vs over the tail.
RUMP = (".##.",
        ".##.",
        "##..",
        "##..",
        "#..#",
        "#..#",
        "..##",
        "..##")
# The shadow coat's faint brown: the back texel of each white pair on the rump's flank.
RUMP_SHADOW = ("...#",
               "...#",
               "..#.",
               "..#.",
               ".#..",
               ".#..",
               "#...",
               "#...")
# Legs: rings up from the hoof (rows 0 and 1, painted as the hoof), darker towards it.
LEG = (3, 4, 7, 8, 11, 12)
# Neck and mane: rings along the neck's own length (its rows, y 16 at its base).
NECK = (18, 19, 22, 23, 26, 27)
# Head: rings round the skull, counted in rows from its front (behind them the muzzle is black);
# on the forehead a lengthwise line down the middle as well (x cells -1 and 0).
FACE = (1, 2, 5, 6)
# The eye, two texels long in the white between the head's rings, one texel below the skull's top:
# (rows from the skull's front, texels down). The stripes stop a texel short of it all round, the
# corners too, or the dark eye joins them in the game's side shade (#347).
EYE = ((3, 4), (1,))
EYE_RING = ((2, 5), (0, 1, 2))


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def tile(rows, z, y):
    """The RUMP-style tile's dark texels at flank cells (z from the rump's front, y)."""
    out = np.zeros(z.shape, dtype=bool)
    for r, line in enumerate(rows):
        for c, ch in enumerate(line):
            if ch == "#":
                out |= ((21 - y) % len(rows) == r) & (z % 4 == c)
    return out


def flank(p, frames):
    """Each rump or haunch texel as a cell of its flank: the back face folded out behind the rump's
    last column, the top face at the back's edge."""
    inside = lambda v, n: v - 0.5 * n                     # a face's texel to the cell behind it
    x = cell(inside(p.x, p.nx))
    z = cell(inside(p.z, p.nz) - frames.rump_front)
    y = cell(inside(p.y, p.ny))
    rump = starts(p, "rump")
    edge = np.minimum(x + 4, 3 - x)                       # 0 at the back face's outer columns
    z = np.where(rump & (p.face == "south"), frames.rump_length + edge, z)
    y = np.where(rump & (p.face == "up"), 21, y)
    return z, y


def body_stripes(p, frames):
    chest, rump, thigh = starts(p, "chest"), starts(p, "rump"), starts(p, "thigh")
    bars = np.isin(cell(p.z - frames.chest_front), BARREL)
    front = np.isin(cell(p.x), CHEST_FRONT)
    z, y = flank(p, frames)
    diagonal = tile(RUMP, z, y)
    side = p.face != "down"                                # the belly stays white
    return side & ((chest & np.where(p.face == "north", front, bars))
                   | ((rump | thigh) & diagonal))


def neck_stripes(p, frames):
    along, _ = frames.in_neck(p)
    return np.isin(cell(along), NECK)


def face_stripes(p, frames):
    _, along = frames.in_head(p)
    rings = np.isin(cell(along - frames.head_front()), FACE)
    line = np.abs(p.x) < 1
    return np.where(p.face == "north", line, np.where(p.face == "up", rings | line, rings))


def leg_stripes(p):
    return np.isin(cell(p.y), LEG)


def stripes(p, frames):
    """The dark bands everywhere but the muzzle, the hooves, the ears and the tail."""
    return np.where(starts(p, "front_leg", "hind_leg"), leg_stripes(p),
                    np.where(starts(p, "neck", "mane"), neck_stripes(p, frames),
                             np.where(head(p), face_stripes(p, frames),
                                      body_stripes(p, frames))))


def shadow(p, frames):
    """The coat shadow, on the rump's flanks only, as on the southern herds (Burchell's and
    Chapman's zebra)."""
    z, y = flank(p, frames)
    return starts(p, "rump") & (np.abs(p.nx) > 0.5) & tile(RUMP_SHADOW, z, y)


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
    # The young form wears a warm pale brown ground with brown-black stripes and a fuzzier coat (a
    # coarser break-up of the shade, more speckle), as the foals of the plains zebra do.
    foal = form == "young"
    ground = CREAM if foal else WHITE
    ink = BROWN if foal else BLACK
    fuzz = dict(shift=0.8, scale=2, speckle=0.14) if foal else dict(shift=0.6, scale=3, speckle=0.0)
    frames = Frames(model)
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    ground_shade = (lambda p: 1.7 + light(p) * 0.8 + np.clip((p.y - 12) / 16, -0.5, 0.7)) if foal else white
    sheet.shade(ground, break_up(ground_shade, **fuzz))
    if coat == "shadow":
        # Subtle: the adult's a pale warm tan, the foal's a brown a little darker than its ground.
        sheet.shade(BROWN if foal else CREAM, break_up(lambda p: (5.0 if foal else 0.6) + light(p) * 0.3,
                                                       shift=0.3, speckle=0.0), where=lambda p: shadow(p, frames))
    sheet.shade(ink, break_up(lambda p: 1.6 + light(p) * 0.8, shift=0.4, scale=2, speckle=0.0),
                where=lambda p: stripes(p, frames))
    sheet.shade(ink, break_up(lambda p: 1.5 + light(p) * 0.5, shift=0.4, speckle=0.0),
                cubes=pick("muzzle", "jaw"))   # the black muzzle, all round
    sheet.shade(ink, break_up(lambda p: 1.4 + light(p) * 0.4, shift=0.4, speckle=0.0),
                cubes=pick("tail"))   # the black tail and its tuft
    sheet.shade(ink, break_up(lambda p: 0.4 + light(p) * 0.3, shift=0.2, speckle=0.0), where=hoof)
    sheet.shade(ink, break_up(lambda p: 1.4 + light(p) * 0.4, shift=0.3, speckle=0.0),
                cubes=pick("ear"), where=ear)
    sheet.shade(ground, break_up(lambda p: 2.6 + light(p) * 0.4, shift=0.3, speckle=0.0),
                cubes=pick("ear"), where=ear_inside)
    sheet.shade(ground, lambda p: np.where(eye_cells(p, frames, *EYE_RING), 3.0, np.nan), cubes=pick("skull"))
    # Open near black, shut a lid in the coat's own shade: darker than the ring, far lighter than the eye.
    sheet.shade(LID[foal] if blink else DARK, lambda p: np.where(eye_cells(p, frames, *EYE), 0.0, np.nan),
                cubes=pick("skull"))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
