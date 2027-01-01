"""The sand cat's texture, painted by rules in model space (docs/mobs/texturing.md); started from the
domestic cat's texture.py (branch mob/domestic_cat) and changed to the sand cat's coat.

The coat is pale orange sand, lighter along the back and greyer below, almost unmarked: faint darker
bars on the flanks, a bar of dark sand high on each front leg, the tail's rings fading from its black tip
towards the root (a dark ring, then a faint one), a tawny streak back from each eye. The chin, throat,
belly, the feet, the inside of the ears and the face round the eyes are cream; the ears carry no
black (texture, note 3). The soles are thickly furred: no pads, a darker sandy hair under every foot.

Ramps: sand_cat_fur (new, 7 shades, 0 dark .. 6 light) for the ground, lynx_cream (5) for the pale
areas, lynx_dark (4, warm near-black) for the markings, goblin_eye (3, amber) for the eyes,
crocodile_tongue (4, pink) for the nose. Light from the top left; tops lighter, bottoms and backs
darker, lighter along the back; one shade darker where boxes meet; broad quiet clumps; the
faint bars are drawn by hand (BARS), different on the two flanks. The rules read the form's own boxes (Frame), so the kitten is painted by
the same rules, with its darker, clearer markings (young=True).
"""

from dataclasses import dataclass

import numpy as np

from brutalvanilla.modelspace import flush_pairs
from brutalvanilla.texture import Sheet, break_up, ramp

GROUND = ramp("sand_cat_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
PINK = ramp("crocodile_tongue")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
BODY = ["chest", "rump"]
EARS = ["ear_right", "ear_left"]
RUFFS = ["ruff_right", "ruff_left"]
TAILS = ["tail", "tail_tip"]
GROUND_MID = 4.3      # the ground's step on a side face: pale sand


@dataclass(frozen=True)
class Frame:
    """Where the rules look, read from the form's boxes (texels, the model at rest)."""
    belly: float            # the body's underside
    back: float             # the body's top
    half_width: float       # half the body's width
    eye_row: float          # the middle of the eyes' row
    face: float             # the skull's front
    front: float            # the body's front end, z
    tail_root: tuple        # (y, z) of the tail's top front edge
    tail_length: float      # the tail's length along it
    k: float                # the form's size against the adult's (the body's depth / 4)

    @classmethod
    def of(cls, model):
        box = {b.name: b for b in model.boxes()}
        chest, skull, tail = box["chest"], box["skull"], box["tail"]
        length = sum(box[name].size[2] for name in TAILS)
        return cls(belly=chest.from_[1], back=chest.to[1], half_width=chest.size[0] / 2,
                   eye_row=skull.to[1] - 1.5, face=skull.from_[2], front=chest.from_[2], tail_root=(tail.to[1], tail.from_[2]),
                   tail_length=length, k=chest.size[1] / 4)

    @property
    def middle(self):
        return (self.belly + self.back) / 2


# The skull's front by size (w, h), top row first: the eyes (e), one amber texel each with cream
# beside them, on the middle row (texture, note 8: as first made); the cream cheeks beside the muzzle
# on the bottom row. The adult's 6 x 3 has the eyes in columns 1 and 4 of row 1; the muzzle covers
# columns 2-3 of rows 1 and 2.
FACES = {
    (6, 3): """
        .. .. .. .. .. ..
        c3 e1 .. .. e1 c3
        c3 c4 .. .. c4 c3
    """,
    # the kitten's 4 x 3: its eyes wide apart on row 1 (columns 0 and 3, larger for its face), the
    # muzzle in front of columns 1-2 of row 2
    (4, 3): """
        .. .. .. ..
        e1 c4 c4 e1
        c3 .. .. c3
    """,
}
# The muzzle's front: the small pink nose on the top row, the cream mouth under it; its other faces
# are cream too (pale_area).
NOSES = {(2, 2): "t1 t1\nc4 c4", (2, 1): "c4 c4"}
NOSE_TOPS = {(2, 1): "t1 t1"}   # the kitten's single-row muzzle: the nose on its top
# The ear's opening by size, for the right ear seen from the front (column 0 is its outer side): a rim
# of the coat round the cream hair inside; the ear tipped outwards has its highest point at the top
# inner corner, the lightest. The bottom row's inner two texels are sunk into the skull.
EARS_FRONT = {
    (3, 3): """
        f4 f4 f5
        f3 c3 c3
        f3 .. ..
    """,
    (2, 2): """
        f4 f5
        f3 ..
    """,
}


# The faint bars down the flanks ("+"), from the back down and from the shoulders to the rump, by the
# side's sign (1 the right): few and broken on the adult, clearer on the kitten.
BARS = {
    False: {1: ("..+..+.+",
                "..+..+.+",
                ".....+..",
                "........"),
            -1: ("...+.+..",
                 "..+..+.+",
                 "..+....+",
                 "........")},
    True: {1: (".+.+.",
               ".+..+"),
           -1: ("..+.+",
                ".+..+")},
}
# The back, from the shoulders to the rump and from the right edge to the left: "+" a step darker, "o"
# lighter; a loose saddle rather than stripes.
BACK = {
    False: ("....o...",
            "..++.oo.",
            ".o.+++..",
            ".oo...+."),
    True: (".+.o.",
           ".o.+."),
}


GRAIN = 23   # the seed of the clumps, the one with the smallest plain patches


def clumps(p, f):
    """The coat's grain: calm clumps of 2-5 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.2, seed=GRAIN)
    return (1.0 * (n > 0.6) - 1.0 * (n < 0.4)) * ~hip_row(p, f)


def hip_row(p, f):
    """Where the legs, which share their paint, lie in the body's sides: the same shade on both flanks."""
    return (np.abs(p.nx) > 0.5) & (np.abs(p.y - f.belly - 0.5) < 0.5) & np.isin(p.cube, BODY + LEGS)


def fur(p, f):
    """The ground everywhere: orientation, height, joints, a soft mottling."""
    base = GROUND_MID
    base += (p.ny > 0.5) * 0.7                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - f.middle) / (5 * f.k)             # lighter along the back, darker towards the paws
    crown = (p.cube == "skull") & (p.ny > 0.5)
    base -= crown * 0.4                              # one even shade, no band across the head
    base -= (p.joint < 1) & (p.y > 1) & ~crown       # occlusion where boxes meet (not at the feet)
    base += 0.8 * (p.noise(4.0, seed=3) - 0.5) * ~hip_row(p, f)       # broad soft clouds
    return base + 0.8 * clumps(p, f)


def pale_area(p, f):
    """The cream underside and face: belly, throat, chin, the muzzle's underside."""
    body = np.isin(p.cube, BODY)
    belly = body & (p.ny < -0.5)
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < f.back - 1)
    chin = (p.cube == "skull") & (p.ny < -0.5)
    muzzle = p.cube == "muzzle"
    ruffs = np.isin(p.cube, RUFFS)
    feet = np.isin(p.cube, LEGS) & (p.y < 1.5 * f.k) & (p.ny > -0.5) & (f.k == 1)
    return belly | throat | chin | muzzle | ruffs | feet


def pale(p, f):
    return np.maximum(1.5, 2.8 + (p.ny > 0.5) - (p.ny < -0.5) * 0.6 - (p.joint < 1) * 0.5)


def soles(p):
    """The furred soles: the bottom of every foot, hair rather than pads."""
    return np.isin(p.cube, LEGS) & (p.ny < -0.5)


def drawn(rows, letter, row, column):
    """The texels of a map that hold the letter, at these rows and columns (texels from its corner)."""
    grid = np.array([[ch == letter for ch in line] for line in rows])
    row, column = (np.clip(np.floor(v).astype(int), 0, n - 1) for v, n in zip((row, column), grid.shape))
    return grid[row, column]


def faint_bars(p, f, young):
    """Faint darker bars down the flanks and over the rump, a step of the ground rather than the dark
    ramp: the adult is nearly plain; the kitten's are clearer."""
    down, along = f.back - p.y, p.z - f.front
    flank = np.where(p.nx > 0, drawn(BARS[young][1], "+", down, along), drawn(BARS[young][-1], "+", down, along))
    return np.isin(p.cube, BODY) & (np.abs(p.nx) > 0.5) & flank


def on_back(p, f, young, letter):
    """The back map's texels of one letter."""
    return np.isin(p.cube, BODY) & (p.ny > 0.5) & drawn(BACK[young], letter, f.half_width - p.x, p.z - f.front)


def leg_bars(p, f):
    """A bar high on each front leg (below the body, on the outer side); a dark step of
    the sand, not the black (animated, note 9). None on the front, which comes through the chest in the run."""
    return (np.isin(p.cube, LEGS[:2]) & (np.abs(p.y - (f.belly - 0.5 * f.k)) < 0.5) & (p.nx * p.x > 0.5))


def dark_marks(p, f):
    """The black mark: the tail's tip."""
    return np.isin(p.cube, TAILS) & (from_tip(p, f) < 1.2)


def from_tip(p, f):
    """Distance along the tail from its tip, near enough."""
    return f.tail_length - np.hypot(p.y - f.tail_root[0], p.z - f.tail_root[1])


def tail_ring(p, f, at):
    """A ring of the tail `at` texels from its tip (scaled to the form)."""
    return np.isin(p.cube, TAILS) & (np.abs(from_tip(p, f) - at * f.k) < 0.5)


def cheek_streak(p, f):
    """The tawny streak back from the outer corner of each eye along the side of the head."""
    return (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.abs(p.y - f.eye_row) < 0.5) & (p.z < f.face + 2.5 * f.k)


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
    back, and the same inner edge on the left and the right leg."""
    reach = max(1, 2 * f.k)
    for legs, box, way in ((LEGS[:2], "chest", -1), (LEGS[2:], "rump", 1)):
        same_tone(sheet, lambda p: np.isin(p.cube, [box, *legs]) & (p.nz * way > 0.5) & (np.abs(p.y - f.belly) < reach),
                  legs, lambda x, y, z: (x, f.belly + 0.5, z))
        same_tone(sheet, lambda p: (p.cube == legs[1]) & (np.abs(p.nz) > 0.5) & (p.x > -1), legs[:1], lambda x, y, z: (-x, y, z))
    if f.k < 1:
        same_tone(sheet, lambda p: np.isin(p.cube, ["rump", *LEGS[2:]]) & (p.ny > 0.5), ["rump"], lambda x, y, z: (0.5, y, 2.5))


def paint(model, blink=False, young=False):
    """Paint the texture; with blink=True the same with the eyes shut. A kitten (young=True) has
    darker, clearer markings."""
    sheet = Sheet(model.read())
    f = Frame.of(model)
    box = {b.name: b for b in model.boxes()}
    sheet.shade(GROUND, lambda p: np.round(fur(p, f)))   # quiet clumps, no dither
    sheet.shade(GROUND, break_up(lambda p: 1.5 + (p.joint >= 1) * 0.5, shift=0.6, speckle=0.08), where=soles)
    sheet.shade(GROUND, lambda p: np.round(fur(p, f)) - 1, where=lambda p: faint_bars(p, f, young) | on_back(p, f, young, "+"))
    sheet.shade(GROUND, lambda p: np.round(fur(p, f)) + 1, where=lambda p: on_back(p, f, young, "o"))
    sheet.shade(GROUND, 2, where=lambda p: cheek_streak(p, f))
    sheet.shade(CREAM, break_up(lambda p: pale(p, f) + 0.7 * clumps(p, f), shift=0.3, speckle=0.0), where=lambda p: pale_area(p, f))
    if young:                           # sandy feet: cream ones changed places with the other leg's fur in the run
        sheet.shade(GROUND, 4, where=lambda p: np.isin(p.cube, LEGS) & (p.y < 1) & (p.ny > -0.5))
    sheet.shade(DARK, break_up(lambda p: 2.4 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5), shift=0.8, speckle=0.0),
                where=lambda p: dark_marks(p, f))
    sheet.shade(GROUND, break_up(lambda p: 1.0 - young * 0.5, shift=0.4, speckle=0.0), where=lambda p: leg_bars(p, f))
    # the tail's rings fade towards the root (texture, note 3): a dark one next to the black tip, a faint
    # one, a step of the ground, further up
    sheet.shade(GROUND, break_up(lambda p: 0.8 + young, shift=0.4, speckle=0.0), where=lambda p: tail_ring(p, f, 2.5))
    sheet.shade(GROUND, break_up(lambda p: fur(p, f) - (2.0 if young else 1.3), shift=0.4, speckle=0.0),
                where=lambda p: tail_ring(p, f, 4.5))
    face = FACES[box["skull"].size[:2]].replace("e1", "f2" if blink else "e1")
    sheet.feature("skull", "north", face, {"f": GROUND, "c": CREAM, "e": EYE_RAMP})
    # the cheek tufts' outer top corner is open, so each reads as a tuft of hair, not a card
    sheet.clear(cubes=RUFFS, where=lambda p: (p.fy == 0) & (np.abs(p.x) > f.half_width + 2.0))
    sheet.feature("muzzle", "north", NOSES[box["muzzle"].size[:2]], {"t": PINK, "c": CREAM})
    if box["muzzle"].size[:2] in NOSE_TOPS:
        sheet.feature("muzzle", "up", NOSE_TOPS[box["muzzle"].size[:2]], {"t": PINK})
    sheet.feature("ear_right", "north", EARS_FRONT[box["ear_right"].size[:2]],
                  {"f": GROUND, "c": CREAM}, mirror=True)
    for _ in range(2):                  # the legs' top rows lie in the sides of chest and rump, those in each other's
        sheet.match_flush()             # same colours, no flicker
    p = sheet.texels
    for i, j in flush_pairs(sheet.model, p):   # and the kitten's hip, whose hind leg texel finds the rump's but not the other way
        if str(p.cube[i]).startswith("hind_leg") and p.cube[j] == "rump":
            sheet.pixels[p.v[j], p.u[j]] = sheet.pixels[p.v[i], p.u[i]]
    calm_joints(sheet, f)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
