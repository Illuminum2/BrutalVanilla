"""The domestic cat's textures, painted by rules in model space (docs/mobs/texturing.md).

The main coat is the brown tabby (mackerel): a grizzled grey-brown ground with narrow dark stripes
running down the flanks from a broken line along the spine and fading towards the belly, bars on the
legs, rings on the tail, a dark tail tip, the forehead lines of the "M" and a soft line back and down
from each eye; the chin, throat, belly and the whisker pads pale. The stripes and the calico's patches
are drawn by hand as maps, different on the two flanks.

Ramps, all reused: marmot_fur (8 shades, 0 dark .. 7 light) for the agouti ground, skunk_black
(6, brown-black) for the stripes, lynx_cream (5) for the pale underside and face, goblin_eye (3,
amber) for the eyes, crocodile_tongue (4, pink) for the nose and the inner ears. Light from the
top left; tops lighter, bottoms and backs darker, lighter along the back; one shade darker where
boxes meet; broad quiet clumps between the markings.

Every coat is a Coat: the ground ramp, the stripes (or none), the pale areas, patches of other
ramps over the ground (the calico's, the tuxedo's white, the Siamese points). The rules read the
form's own boxes (Frame), so the kitten is painted by the same rules as the adult.
"""

from dataclasses import dataclass, field

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

GROUND = ramp("marmot_fur")
STRIPE = ramp("skunk_black")
CREAM = ramp("lynx_cream")
EYE_RAMP = ramp("goblin_eye")
PINK = ramp("crocodile_tongue")
GINGER = ramp("squirrel_fur")
GINGER_PALE = ramp("squirrel_cream")
WHITE = ramp("badger_white")
BLUE_GREY = ramp("heron_plumage")[:6]   # its six cool steps; the two lightest turn warm
POINTS = ramp("panda_brown")
EYE_BLUE = ramp("cat_eye_blue")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
BODY = ["chest", "rump"]
EARS = ["ear_right", "ear_left"]
TAILS = ["tail", "tail_tip"]


@dataclass(frozen=True)
class Frame:
    """Where the rules look, read from the form's boxes (texels, the model at rest)."""
    belly: float            # the body's underside
    back: float             # the body's top
    half_width: float       # half the body's width
    eye_row: float          # the middle of the eyes' row
    face: float             # the skull's front
    tail_root: tuple        # (y, z) of the tail's top front edge
    tip: float              # how far along the tail its dark tip starts
    front: int              # the body's front end, z
    head: tuple             # the skull's left, top and front edges (x, y, z)
    k: float                # the form's size against the adult's (the body's depth / 4)

    @classmethod
    def of(cls, model):
        box = {b.name: b for b in model.boxes()}
        chest, skull, tail = box["chest"], box["skull"], box["tail"]
        return cls(belly=chest.from_[1], back=chest.to[1], half_width=chest.size[0] / 2,
                   eye_row=skull.to[1] - 1.5, face=skull.from_[2], tail_root=(tail.to[1], tail.from_[2]), tip=tail.size[2] + box["tail_tip"].size[2] - 1 - chest.size[1] / 2,
                   front=chest.from_[2], head=(skull.from_[0], skull.to[1], skull.from_[2]),
                   k=chest.size[1] / 4)

    @property
    def middle(self):
        return (self.belly + self.back) / 2

    def period(self, adult):
        """A pattern's period scaled to the form, never under 2 texels (finer only flickers)."""
        return max(2.0, adult * self.k)


@dataclass(frozen=True)
class Coat:
    ground: list                 # the coat's ramp, dark to light
    ground_mid: float            # the ground's middle step on a side face
    stripes: list | None = None  # the stripes' ramp, or None for a plain coat
    stripe_step: float = 4.0     # the stripes' step in their ramp
    soft: int = 2                # the ground's step where a stripe fades out, and of the line behind the eye
    pale: list | None = field(default_factory=lambda: CREAM)   # the pale underside and face, or None: the ground all over
    eyes: list = field(default_factory=lambda: EYE_RAMP)
    nose: list = field(default_factory=lambda: PINK[1:])
    patches: tuple = ()          # (ramp, middle step, where(p, frame)) painted over the ground in order
    face: list | None = None     # the cheeks and chin of the face features; None: the pale, else the ground
    ears: list | None = None     # the ears' outer hair where a patch covers them; None: the ground
    clouds: float = 1.0          # how strong the ground's mottling and broken borders are; a plain coat less


# The markings, drawn by hand, for the adult and the kitten: "#" a dark stripe, "+" a stripe fading out
# (a dark step of the ground); "g" ginger, "b" black. The flanks run from the back down and from the
# shoulders to the rump, the backs from the right edge to the left, the legs from the hip down.
@dataclass(frozen=True)
class Maps:
    flanks: dict        # by the side's sign: 1 the right
    back: tuple
    legs: dict          # the sides of the front and the hind legs
    cheek: tuple        # the head's sides, from the face back
    crown: tuple = ()   # the head's top from the front back, from the left edge to the right
    face: tuple = ()    # the skull's front and back, from the left edge to the right


TABBY = {
    False: Maps(
        flanks={1: (".#.#..#.#",
                    ".##...#.#",
                    "..#...##.",
                    "..+...+.."),
                -1: (".#..#.#..",
                     ".#..#.#.#",
                     ".##.#..#.",
                     "..+.+..+.")},
        back=(".+.+..+.+",
              "##.##.###",
              ".#.###.##",
              ".+..+.+.."),
        legs={"front": ("..", "+#", "..", ".+", ".."), "hind": ("..", "#+", "..", "#.", "..")},
        cheek=("....",
               "+#..",
               "c.+.",
               "cc..")),
    True: Maps(
        flanks={1: (".#..#", ".+..#"), -1: (".#.#.", ".+..+")},
        back=(".#.##",
              "##.#."),
        legs={"front": (".", "+", "."), "hind": (".", "+", ".")},
        cheek=("...",
               "+#.",
               "c..")),
}
CALICO = {
    False: Maps(
        flanks={1: ("ggg...bbb",
                    "gg....bbb",
                    ".g....bbb",
                    ".......bb"),
                -1: ("bb...ggg.",
                     "b...gggg.",
                     ".....gg..",
                     ".........")},
        back=("ggg...bbb",
              "gg...bbbb",
              "bb..gggbb",
              "bb...ggg."),
        legs={"front": ("..",) * 5, "hind": ("bb", "bb", "b.", "..", "..")},
        cheek=("####",
               "###.",
               ".#..",
               "...."),
        crown=("bb..gg",
               "bbb.gg",
               "bb..gg",
               "b..ggg"),
        face=("bb..gg",
              "bb..gg",
              "......",
              "......")),
    True: Maps(
        flanks={1: ("gg.bb", "g..bb"), -1: ("b..gg", "...g.")},
        back=("gg.bb",
              "b..gg"),
        legs={"front": (".",) * 3, "hind": ("b", "b", ".")},
        cheek=("###",
               "##.",
               "..."),
        crown=("b..g",
               "b.gg",
               "b..g"),
        face=("b..g",
              "b..g",
              "....")),
}


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def drawn(rows, letters, row, column):
    """The texels of a map that hold one of the letters, at these rows and columns; nothing beyond its edges."""
    grid = np.array([[ch in letters for ch in line] for line in rows])
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def on_body(p, f, m, letters):
    """A map's markings on the flanks and the back."""
    down, along = cell(f.back - p.y), cell(p.z) - f.front
    flank = np.where(p.nx > 0, drawn(m.flanks[1], letters, down, along), drawn(m.flanks[-1], letters, down, along))
    top = drawn(m.back, letters, cell(f.half_width - p.x), along)
    return np.isin(p.cube, BODY) & np.select([np.abs(p.nx) > 0.5, p.ny > 0.5], [flank, top], False)


def on_leg(p, f, m, letters, which):
    """A map's markings on the front or the hind legs, all round but the front."""
    down = cell(f.belly + 1 - p.y)
    legs = np.isin(p.cube, [f"{which}_leg_right", f"{which}_leg_left"]) & (np.abs(p.ny) < 0.5) & (p.nz > -0.5)
    return legs & drawn(m.legs[which], letters, down, p.fx)


def on_cheek(p, f, m, letters):
    left, top, front = f.head
    return (p.cube == "skull") & (np.abs(p.nx) > 0.5) & drawn(m.cheek, letters, cell(top - p.y), cell(p.z) - front)


def _calico(letter):
    """The calico's patches of one colour: ginger over the right eye, black over the left, their ears and tail."""
    def where(p, f):
        m, (left, top, front) = CALICO[f.k < 1], f.head
        across = cell(p.x) - left
        head = (p.cube == "skull") & np.select(
            [np.abs(p.nz) > 0.5, p.ny > 0.5],
            [drawn(m.face, letter, cell(top - p.y), across), drawn(m.crown, letter, cell(p.z) - front, across)], False)
        own_side = p.x > 0 if letter == "g" else p.x < 0
        ears = p.cube == ("ear_right" if letter == "g" else "ear_left")
        tail = p.cube == "tail" if letter == "g" else (p.cube == "tail_tip")
        leg = on_leg(p, f, m, letter, "hind") & (p.cube == "hind_leg_right") & ((p.nx > 0.5) | (p.nz > 0.5) & (p.x > f.half_width / 2))
        return on_body(p, f, m, letter) | head | on_cheek(p, f, m, "#") & own_side | ears | tail | leg
    return where


def _tuxedo_white(p, f):
    """The shirt front: chest front, throat, belly, the paws, the muzzle and the chin."""
    shirt = (p.cube == "chest") & (p.nz < -0.5)
    paws = np.isin(p.cube, LEGS) & (p.y < 1) & (np.isin(p.cube, LEGS[:2]) | (p.nz < 0.5))   # white toes behind
    stockings = np.isin(p.cube, LEGS[:2]) & (f.k < 1)       # the kitten's legs are too short for paws of another colour
    nape = (p.cube == "skull") & (p.nz > 0.5) & (p.fy > 1) & (f.k < 1)       # which those legs reach in the run
    return pale_area(p, f) | shirt | paws | stockings | nape


def _points(p, f):
    """The Siamese points: the mask over the face, the ears, the legs from the elbow down, the tail."""
    skull = p.cube == "skull"
    mask = skull & ((p.nz < -0.5) | ((np.abs(p.nx) > 0.5) & (p.z < f.face + 1.5)))
    legs = np.isin(p.cube, LEGS) & (p.y < f.belly * 0.5)
    return mask | (p.cube == "muzzle") | np.isin(p.cube, EARS + TAILS) | legs


COATS = {
    None: Coat(GROUND, 4.2, STRIPE),
    "black": Coat(STRIPE, 2.6, pale=None, nose=STRIPE),
    "red": Coat(GINGER, 4.2, GINGER, stripe_step=2.4, soft=3, pale=GINGER_PALE),
    "white": Coat(WHITE, 3.2, pale=None, clouds=0.5),
    "calico": Coat(WHITE, 3.2, pale=None, patches=((GINGER, 4.0, _calico("g")), (STRIPE, 2.4, _calico("b"))), clouds=0.5),
    "tuxedo": Coat(STRIPE, 2.6, pale=None, nose=STRIPE, patches=((WHITE, 3.0, _tuxedo_white),), face=WHITE),
    "siamese": Coat(GINGER_PALE, 1.6, pale=None, eyes=EYE_BLUE, nose=POINTS, patches=((POINTS, 1.6, _points),),
                    face=POINTS, ears=POINTS),
    "grey": Coat(BLUE_GREY, 2.8, pale=None, nose=BLUE_GREY, clouds=0.4),   # even slate blue-grey, grey nose
}

# Skull fronts by size (w, h), top row first: the forehead lines of the "M" above the eyes (m, only on
# a tabby; a dark step of the ground rather than a stripe so they stay soft, notes 3 and 19), the eyes
# (e), the pale cheeks beside the muzzle (c). The adult's 6 x 4 has the eyes on row 1 (columns 1 and
# 4) and the muzzle in front of columns 2-3 of rows 2-3; the kitten's 4 x 3 its eyes wide apart on
# row 1 (columns 0 and 3, larger for its face) and the muzzle in front of columns 1-2 of row 2.
FACES = {
    (6, 4): """
        .. m .. .. m ..
        .. e1 .. .. e1 ..
        c2 c3 .. .. c3 c2
        c1 c2 .. .. c2 c1
    """,
    (4, 3): """
        m .. .. m
        e1 .. .. e1
        c2 .. .. c2
    """,
}
# Muzzle fronts by size: the nose leather (a middle pink, or the dark coats' own dark step), the pale mouth and chin under it.
# The kitten's muzzle is a single row: pale in front, the nose leather on its top.
NOSES = {(2, 2): "t1 t1\nc2 c2", (2, 1): "c3 c3"}
NOSE_TOPS = {(2, 1): "t1 t1"}
# Ear fronts by size (w, h): the adult's 2 x 2 has the coat at the top, the inner ear below: pale hair
# outside, light pink inside, as a darker one
# read as a sore patch over the eyes (notes 5 to 18: kept after trying an upright pink column, flat ears, a flat tip
# and small vanilla-like ears); the kitten's 1 x 1 nub is all opening (notes 25 and 26).
EARS_FRONT = {
    (2, 2): """
        f4 f3
        c3 t3
    """,
    (1, 1): "t3",
}


def ear_front(colours, size):
    """The ear's front for its size and an ear ramp of any length: the top a step lighter than the
    ear's middle."""
    top = len(colours) - 1
    return EARS_FRONT[size].replace("f4", f"f{min(4, top)}").replace("f3", f"f{min(3, top - 1)}")


GRAIN = 20   # the seed of the clumps, the one with the smallest plain patches


def clumps(p, f):
    """The coat's grain: calm clumps of 2-5 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.2, seed=GRAIN)
    return (1.0 * (n > 0.6) - 1.0 * (n < 0.4)) * ~hip_row(p, f)


def hip_row(p, f):
    """Where the legs, which share their paint, lie in the body's sides: the same shade on both flanks."""
    return (np.abs(p.nx) > 0.5) & (np.abs(p.y - f.belly - 0.5) < 0.5) & np.isin(p.cube, BODY + LEGS)


def fur(p, f, coat, mid=None):
    """The ground everywhere: orientation, height, joints, a soft mottling."""
    base = coat.ground_mid if mid is None else mid
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - f.middle) / (6 * f.k)             # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (p.y > 1)                # occlusion where boxes meet (not at the feet)
    base += 0.8 * coat.clouds * (p.noise(4.0, seed=3) - 0.5) * ~hip_row(p, f)   # broad soft clouds
    return base + 0.8 * clumps(p, f)


def pale_area(p, f):
    """The pale underside and face: belly, throat, chin, the muzzle but its top."""
    body = np.isin(p.cube, BODY)
    belly = body & (p.ny < -0.5)
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < f.back - 1)
    chin = (p.cube == "skull") & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    return belly | throat | chin | muzzle


def pale(p, f):
    return np.maximum(1.5, 2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.6 - (p.joint < 1) * 0.5 + (p.y - f.middle) / (6 * f.k))


def tabby(p, f, letters):
    """The mackerel map's markings on the body, the legs and the cheeks, none on the pale areas."""
    m = TABBY[f.k < 1]
    return (on_body(p, f, m, letters) | on_leg(p, f, m, letters, "front") | on_leg(p, f, m, letters, "hind")
            | on_cheek(p, f, m, letters)) & ~pale_area(p, f)


def tail_rings(p, f):
    """Dark rings along the tail and its dark tip."""
    along = np.hypot(p.y - f.tail_root[0], p.z - f.tail_root[1])   # distance along the tail from its root, near enough
    rings = np.isin(p.cube, TAILS) & (along / f.period(2.5) % 1 < 0.45)
    return rings | (p.cube == "tail_tip") & (along > f.tip)


def head_lines(p, f):
    """The forehead's "M" lines running on back over the top of the head, in line with the marks above
    the eyes (|x| 1.5 on both faces), the same on both sides (note 4)."""
    return (p.cube == "skull") & (p.ny > 0.5) & (np.abs(np.abs(p.x) - 1.5) < 0.5)


def same_tone(sheet, where, source, at):
    """Each texel of `where` takes the colour of the texel of the boxes `source` that looks the same way and lies nearest
    to at(x, y, z) of its own place. Swinging legs come before and behind the body's faces and each other's: where both
    have one colour, that does not show."""
    p = sheet.texels
    places = np.stack([p.x, p.y, p.z], axis=1)
    own = np.flatnonzero(np.isin(p.cube, source))
    colours = sheet.pixels[p.v, p.u].copy()
    for i in np.flatnonzero(where(p)):
        there = own[p.face[own] == p.face[i]]
        nearest = there[np.argmin(np.linalg.norm(places[there] - at(*places[i]), axis=1))]
        sheet.pixels[p.v[i], p.u[i]] = colours[nearest]


def calm_joints(sheet, f):
    """One tone per column where the legs meet the body in front and behind and where they come through the kitten's
    back, the tail's root in the rump's, and the same inner edge on the left and the right leg."""
    reach = max(1, 2 * f.k)
    ends = {"front": ("chest", -1), "hind": ("rump", 1)}
    for which, (box, way) in ends.items():
        legs = [f"{which}_leg_right", f"{which}_leg_left"]
        same_tone(sheet, lambda p: np.isin(p.cube, [box, *legs]) & (p.nz * way > 0.5) & (np.abs(p.y - f.belly) < reach),
                  legs, lambda x, y, z: (x, f.belly + 0.5, z))
        same_tone(sheet, lambda p: (p.cube == legs[1]) & (np.abs(p.nz) > 0.5) & (p.x > -1), legs[:1], lambda x, y, z: (-x, y, z))
    if f.k < 1:
        same_tone(sheet, lambda p: np.isin(p.cube, ["rump", *legs]) & (p.ny > 0.5), ["rump"], lambda x, y, z: (0.5, y, 2.5))
        same_tone(sheet, lambda p: (p.cube == "tail") & (p.z < p.z[p.cube == "tail"].min() + 2), ["rump"],
                  lambda x, y, z: (x, y, z))          # the tail's root, which swings in and out of the narrow rump


def shut_eyes(sheet, f, coat, face):
    """The lids over the eyes' texels: the colour of the coat around them, two steps darker."""
    eyes = [[name.startswith("e") for name in row.split()] for row in face.split("\n") if row.strip()]
    rows = ["".join(".e"[eye] for eye in row) for row in eyes]
    lid = lambda p: (p.cube == "skull") & (p.nz < -0.5) & drawn(rows, "e", p.fy, p.fx)
    sheet.shade(coat.ground, max(0, round(coat.ground_mid) - 2), where=lid)
    for colours, mid, where in coat.patches:
        sheet.shade(colours, max(0, round(mid) - 2), where=lambda p, where=where: lid(p) & where(p, f))


def paint(model, blink=False, coat=None, young=False):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut. A kitten
    (young=True) has blue eyes whatever its coat, as real kittens until 7 to 12 weeks (note 27)."""
    sheet = Sheet(model.read())
    f, c = Frame.of(model), COATS[coat]
    box = {b.name: b for b in model.boxes()}
    if c.stripes is None:
        sheet.shade(c.ground, break_up(lambda p: fur(p, f, c), shift=0.3, speckle=0.0))
    else:
        sheet.shade(c.ground, lambda p: np.round(fur(p, f, c)))   # quiet clumps: dithered they were a checker among the stripes
    for colours, mid, where in c.patches:
        sheet.shade(colours, break_up(lambda p, mid=mid: fur(p, f, c, mid), shift=0.3, speckle=0.0),
                    where=lambda p, where=where: where(p, f))
    if coat == "siamese":               # the points fade into the leg; a kitten's are still pale
        sheet.shade(c.ground, 0, where=lambda p: np.isin(p.cube, LEGS) & (np.abs(p.y - 3.5) < 0.6) & (not young))
        sheet.shade(POINTS, 2, where=lambda p: np.isin(p.cube, LEGS) & (np.abs(p.y - 1.5) < 0.6) & (not young))
        sheet.shade(POINTS, 3, where=lambda p: np.isin(p.cube, LEGS) & (np.abs(p.y - f.belly * (0.5 if young else 0.625)) < 0.6))
    if c.pale is not None:
        sheet.shade(c.pale, break_up(lambda p: pale(p, f), shift=0.6, speckle=0.0), where=lambda p: pale_area(p, f))
    if c.stripes is not None:
        dark = lambda p: c.stripe_step + (p.ny > 0.5) * 0.8 - (p.ny < -0.5)
        sheet.shade(c.stripes, lambda p: np.round(dark(p)), where=lambda p: (tabby(p, f, "#") & (p.cube != "skull")))
        sheet.shade(c.stripes, break_up(dark, shift=0.8, speckle=0.0), where=lambda p: tail_rings(p, f))
        sheet.shade(c.ground, c.soft, where=lambda p: tabby(p, f, "+"))
        sheet.shade(c.ground, c.soft - 1, where=lambda p: tabby(p, f, "#") & (p.cube == "skull"))   # a black line there read as a mask
        sheet.shade(c.ground, break_up(3.0, shift=0.6, speckle=0.0), where=lambda p: head_lines(p, f))   # soft, as the forehead marks
    face_pale = c.face or c.pale or c.ground
    face = FACES[box["skull"].size[:2]].replace("m", "f3" if c.stripes is not None else "..")
    sheet.shade(face_pale, 2, where=lambda p: on_cheek(p, f, TABBY[young], "c") & (c.face is not None or c.pale is not None))
    if blink:
        shut_eyes(sheet, f, c, face)
    face = face.replace("e1", "..") if blink else face
    sheet.feature("skull", "north", face, {"f": c.ground, "c": face_pale, "e": EYE_BLUE if young else c.eyes})
    sheet.feature("muzzle", "north", NOSES[box["muzzle"].size[:2]], {"c": face_pale, "t": c.nose})
    if box["muzzle"].size[:2] in NOSE_TOPS:
        sheet.feature("muzzle", "up", NOSE_TOPS[box["muzzle"].size[:2]], {"t": c.nose})
    ears = c.ears or c.ground
    sheet.feature("ear_right", "north", ear_front(ears, box["ear_right"].size[:2]),
                  {"f": ears, "c": face_pale, "t": PINK}, mirror=True)
    if coat == "calico":                # the ears' tips take their patch's colour
        for colours, mid, where in c.patches:
            sheet.shade(colours, mid, faces=["north"], where=lambda p, where=where: np.isin(p.cube, EARS) & where(p, f) & (p.fy == 0) & (not young))
    for _ in range(2):                  # the legs' top rows lie in the sides of chest and rump, those in each other's
        sheet.match_flush()             # same colours, no flicker
    calm_joints(sheet, f)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError(f"coat {coat}: " + "\n".join(sheet.warnings))
    return sheet.image
