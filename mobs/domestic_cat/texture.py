"""The domestic cat's textures, painted by rules in model space (docs/mobs/texturing.md).

The main coat is the brown tabby (mackerel): a grizzled grey-brown ground with narrow dark stripes
running down the flanks from a dark line along the spine, rings on the legs and the tail, a dark
tail tip, the forehead lines of the "M" and a dark line back from each eye; the chin, throat,
belly and the whisker pads pale.

Ramps, all reused: marmot_fur (8 shades, 0 dark .. 7 light) for the agouti ground, skunk_black
(6, brown-black) for the stripes, lynx_cream (5) for the pale underside and face, goblin_eye (3,
amber) for the eyes, crocodile_tongue (4, pink) for the nose and the inner ears. Light from the
top left; tops lighter, bottoms and backs darker, lighter along the back; one shade darker where
boxes meet; clumped noise everywhere, different on the two flanks.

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
TAILS = ["tail", "tail_mid", "tail_tip"]


@dataclass(frozen=True)
class Frame:
    """Where the rules look, read from the form's boxes (texels, the model at rest)."""
    belly: float            # the body's underside
    back: float             # the body's top
    half_width: float       # half the body's width
    eye_row: float          # the middle of the eyes' row
    face: float             # the skull's front
    tail_root: tuple        # (y, z) of the tail's top front edge
    tip: float              # where the tail's tip box starts, z: it is dark behind that (as bent at rest)
    k: float                # the form's size against the adult's (the body's depth / 4)

    @classmethod
    def of(cls, model):
        box = {b.name: b for b in model.boxes()}
        chest, skull, tail = box["chest"], box["skull"], box["tail"]
        return cls(belly=chest.from_[1], back=chest.to[1], half_width=chest.size[0] / 2,
                   eye_row=skull.to[1] - 1.5, face=skull.from_[2], tail_root=(tail.to[1], tail.from_[2]), tip=box["tail_tip"].from_[2],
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
    stripe_width: float = 0.35   # share of each stripe period that is dark
    pale: list | None = field(default_factory=lambda: CREAM)   # the pale underside and face, or None: the ground all over
    eyes: list = field(default_factory=lambda: EYE_RAMP)
    nose: list = field(default_factory=lambda: PINK)
    patches: tuple = ()          # (ramp, middle step, where(p, frame)) painted over the ground in order
    face: list | None = None     # the cheeks and chin of the face features; None: the pale, else the ground
    ears: list | None = None     # the ears' outer hair where a patch covers them; None: the ground
    clouds: float = 1.0          # how strong the ground's mottling and broken borders are; a plain coat less


def _calico_ginger(p, f):
    return _furred(p) & (p.noise(3.0, seed=11) > 0.6)


def _calico_black(p, f):
    return _furred(p) & (p.noise(3.0, seed=17) > 0.63) & ~(p.noise(3.0, seed=11) > 0.6)


def _tuxedo_white(p, f):
    """The shirt front: chest front, throat, belly, the paws, the muzzle and the chin."""
    shirt = (p.cube == "chest") & (p.nz < -0.5)
    paws = np.isin(p.cube, LEGS) & (p.y < f.belly * 0.4)
    return pale_area(p, f) | shirt | paws


def _points(p, f):
    """The Siamese points: the mask over the face, the ears, the legs from the elbow down, the tail."""
    skull = p.cube == "skull"
    mask = skull & ((p.nz < -0.5) | ((np.abs(p.nx) > 0.5) & (p.z < f.face + 1.5)))
    legs = np.isin(p.cube, LEGS) & (p.y < f.belly - 0.5)
    return mask | (p.cube == "muzzle") | np.isin(p.cube, EARS + TAILS) | legs


COATS = {
    None: Coat(GROUND, 4.2, STRIPE),
    "black": Coat(STRIPE, 2.6, pale=None, nose=STRIPE),
    "red": Coat(GINGER, 4.2, GINGER, stripe_step=2.6, pale=GINGER_PALE),
    "white": Coat(WHITE, 2.6, pale=None),
    "calico": Coat(WHITE, 2.6, pale=None, patches=((GINGER, 4.0, _calico_ginger), (STRIPE, 2.4, _calico_black))),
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
        .. e .. .. e ..
        c2 c3 .. .. c3 c2
        c1 c2 .. .. c2 c1
    """,
    (4, 3): """
        m .. .. m
        e .. .. e
        c2 .. .. c2
    """,
}
# Muzzle fronts by size: the brick-pink nose leather (a dark step of the pink, the inner ears' lower
# one, so the texture keeps to 16 colours), the pale mouth and chin under it.
# The kitten's muzzle is a single row: pale in front, the nose leather on its top.
NOSES = {(2, 2): "t1 t1\nc2 c2", (2, 1): "c3 c3"}
NOSE_TOPS = {(2, 1): "t1 t1"}
# Ear fronts by size (w, h): the adult's 2 x 2 has the coat at the top, the inner ear below: pale hair
# outside, pink inside (notes 5 to 18: kept after trying an upright pink column, flat ears, a flat tip
# and small vanilla-like ears); the kitten's 1 x 1 nub is all opening (notes 25 and 26).
EARS_FRONT = {
    (2, 2): """
        f4 f3
        c3 t1
    """,
    (1, 1): "t1",
}


def ear_front(colours, size):
    """The ear's front for its size and an ear ramp of any length: the top a step lighter than the
    ear's middle."""
    top = len(colours) - 1
    return EARS_FRONT[size].replace("f4", f"f{min(4, top)}").replace("f3", f"f{min(3, top - 1)}")


def fur(p, f, coat, mid=None):
    """The ground everywhere: orientation, height, joints, a soft mottling."""
    base = coat.ground_mid if mid is None else mid
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - f.middle) / (6 * f.k)             # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (p.y > 1)                # occlusion where boxes meet (not at the feet)
    base += 0.8 * coat.clouds * (p.noise(4.0, seed=3) - 0.5)   # broad soft clouds
    return base


def _furred(p):
    """Everything but the face features' boxes: where patches may lie."""
    return ~np.isin(p.cube, ["muzzle"])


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


def stripe_mask(p, f, coat):
    """The mackerel pattern: stripes down the flanks from the dark spine line, rings on the legs and
    the tail, the dark tail tip, a line back from each eye; none on the pale areas."""
    wobble = 1.1 * (p.noise(2.5, seed=5) - 0.5)
    period = f.period(2.5)
    body = np.isin(p.cube, BODY) & (p.ny > -0.5)
    spine_half = f.half_width / 2
    flank = body & (np.abs(p.nx) > 0.5) & ((p.z + wobble) / period % 1 < coat.stripe_width) & (p.y > f.belly + 0.5)
    spine = body & (p.ny > 0.5) & (np.abs(p.x) <= spine_half) & ((p.z + wobble) / period % 1 < 0.55)   # a dashed dorsal line (note 2)
    back = body & (p.ny > 0.5) & (np.abs(p.x) > spine_half) & ((p.z + wobble) / period % 1 < coat.stripe_width)
    legs = (np.isin(p.cube, LEGS) & (p.y > 0.5) & (p.y < f.belly + 0.5) & ((p.y + wobble) / 2.0 % 1 < 0.3)
            & (p.nz > -0.5))
    along = np.hypot(p.y - f.tail_root[0], p.z - f.tail_root[1])   # distance along the tail from its root, near enough
    tail = np.isin(p.cube, TAILS) & ((along + wobble) / period % 1 < 0.45)
    tip = (p.cube == "tail_tip") & (p.z > f.tip)
    cheek = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.abs(p.y - f.eye_row) < 0.5) & (p.z < f.face + 2)
    return (flank | spine | back | legs | tail | tip | cheek) & ~pale_area(p, f)


def head_lines(p, f):
    """The forehead's "M" lines running on back over the top of the head, in line with the marks above
    the eyes (|x| 1.5 on both faces), the same on both sides (note 4)."""
    return (p.cube == "skull") & (p.ny > 0.5) & (np.abs(np.abs(p.x) - 1.5) < 0.5)


def paint(model, blink=False, coat=None, young=False):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut. A kitten
    (young=True) has blue eyes whatever its coat, as real kittens until 7 to 12 weeks (note 27)."""
    sheet = Sheet(model.read())
    f, c = Frame.of(model), COATS[coat]
    box = {b.name: b for b in model.boxes()}
    sheet.shade(c.ground, break_up(lambda p: fur(p, f, c), shift=c.clouds, speckle=0.06 * c.clouds))
    for colours, mid, where in c.patches:
        sheet.shade(colours, break_up(lambda p, mid=mid: fur(p, f, c, mid), shift=0.8),
                    where=lambda p, where=where: where(p, f))
    if c.pale is not None:
        sheet.shade(c.pale, break_up(lambda p: pale(p, f), shift=0.6, speckle=0.0), where=lambda p: pale_area(p, f))
    if c.stripes is not None:
        sheet.shade(c.stripes, break_up(lambda p: c.stripe_step + (p.ny > 0.5) * 0.8 - (p.ny < -0.5),
                                        shift=0.8, speckle=0.0), where=lambda p: stripe_mask(p, f, c))
        sheet.shade(c.ground, break_up(3.0, shift=0.6, speckle=0.0), where=lambda p: head_lines(p, f))   # soft, as the forehead marks
    face_pale = c.face or c.pale or c.ground
    face = FACES[box["skull"].size[:2]].replace("m", "f3" if c.stripes is not None else "..")
    face = face.replace("e", "f3" if blink else "e1")
    sheet.feature("skull", "north", face, {"f": c.ground, "c": face_pale, "e": EYE_BLUE if young else c.eyes})
    sheet.feature("muzzle", "north", NOSES[box["muzzle"].size[:2]], {"c": face_pale, "t": c.nose})
    if box["muzzle"].size[:2] in NOSE_TOPS:
        sheet.feature("muzzle", "up", NOSE_TOPS[box["muzzle"].size[:2]], {"t": c.nose})
    ears = c.ears or c.ground
    sheet.feature("ear_right", "north", ear_front(ears, box["ear_right"].size[:2]),
                  {"f": ears, "c": face_pale, "t": PINK}, mirror=True)
    sheet.match_flush()                 # the legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError(f"coat {coat}: " + "\n".join(sheet.warnings))
    return sheet.image
