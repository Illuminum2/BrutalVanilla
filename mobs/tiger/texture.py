"""The tiger's texture, painted by rules in model space (docs/texturing.md).

The boxes are few; the tiger is in the paint: the black stripes running down the flanks from the
back, closer on the rump, bands on the outside of the legs and rings on the tail with a black tip;
the white belly, throat, inner legs, cheeks, cheek ruffs, chin and the spots over the eyes; the
black ear backs with their white spot.

Ramps: tiger_fur (7 shades, 0 dark .. 6 light) for the orange coat, lynx_dark (4, warm near-black)
for the stripes, ear backs and pupils, badger_white (5) for the white parts, goblin_eye (3, amber)
for the eyes, crocodile_tongue (4) for the pink nose pad. Light from the top left; tops lighter,
bottoms and backs darker, darker towards the belly; one shade darker where boxes meet; clumped
noise everywhere, different on the two flanks.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("tiger_fur")
DARK = ramp("lynx_dark")
WHITE = ramp("badger_white")
EYE_RAMP = ramp("goblin_eye")
NOSE_RAMP = ramp("crocodile_tongue")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
TAIL = ["tail", "tail_mid", "tail_tip"]
RUFFS = ["ruff_right", "ruff_left"]
BACK = 15

# The tail's segments in the rest pose (build.py: pivots, and pitches 65, -30, -35): each segment's
# pivot in model space, its direction, and the arc length along the tail where it starts.
_DIRS = [65, 35, 0]                    # each segment's total pitch, degrees
_P0 = np.array([13.0, 9.0])            # (y, z) of the tail's pivot


def _segments():
    out, pivot, arc = {}, _P0, 0.0
    for cube, total, length in zip(TAIL, _DIRS, (6, 5, 5)):
        d = np.array([-np.sin(np.radians(total)), np.cos(np.radians(total))])
        out[cube] = (pivot, d, arc)
        pivot, arc = pivot + length * d, arc + length
    return out


SEGMENTS = _segments()

# The face: the left half of the skull's front (columns 0..3, rows y 13..8, top first), mirrored to
# the right. f the coat, d black, c white, e the amber eye; '..' is left as the rule painted it
# (hidden behind the muzzle and jaw). From the face grid in build.py.
FACE = """
    f3 d1 f4 d1
    f3 c4 c4 f4
    c3 e2 d1 f4
    c3 c4 .. ..
    d1 c3 .. ..
    c3 c3 .. ..
"""
FACE_BLINK = """
    f3 d1 f4 d1
    f3 c4 c4 f4
    c3 f2 f2 f4
    c3 c4 .. ..
    d1 c3 .. ..
    c3 c3 .. ..
"""
# The muzzle's front, 4 x 2: the pink nose pad between white whisker pads, the dark mouth line.
NOSE = """
    c4 n1 n1 c4
    c3 d1 d1 c3
"""
# The ears: white fur inside a dark rim at the front; black behind with the white spot (the back's
# lower row lies against the chest's front and is hidden: the spot goes on the top row).
EAR_FRONT = """
    d1 c3
    c3 c4
"""
EAR_BACK = """
    c4 d1
"""


def fur(p):
    """The orange coat everywhere: orientation, height, joints."""
    base = 3.6
    base += (p.ny > 0.5) * 0.6                       # tops (calm, so the stripes read: note 5)
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 10) / 9                           # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += 0.7 * (p.noise(5.0, seed=3) - 0.5)       # broad soft clouds
    return base


def white_area(p):
    """The white underside and face: belly, throat, inner legs, cheeks, ruffs, chin, muzzle sides."""
    body = np.isin(p.cube, ["chest", "rump"])
    belly = body & ((p.ny < -0.5) | ((p.y < 8 + (p.cube == "rump")) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < 11)
    inner_leg = np.isin(p.cube, LEGS) & (p.nx * np.sign(p.x) < -0.5)        # the faces towards the other leg
    leg_back = np.isin(p.cube, ["front_leg_right", "front_leg_left"]) & (p.nz > 0.5) & (p.y < 5)
    skull = p.cube == "skull"
    cheeks = skull & (np.abs(p.nx) > 0.5) & (p.y < 11)                      # the lower sides of the head
    chin = skull & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (np.abs(p.nx) > 0.5)
    return belly | throat | inner_leg | leg_back | cheeks | chin | muzzle | np.isin(p.cube, RUFFS + ["jaw"])


def white(p):
    return 2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.6 + (p.y - 8) / 10


def _hash(k, seed):
    """A fixed random number in [0, 1) per stripe index."""
    return (np.sin(k * 12.9898 + seed * 78.233) * 43758.5453) % 1


def body_stripes(p):
    """The flank stripes (note 5): clean bands, one texel wide and three apart, that run from the
    spine over the back and down the flanks, leaning a little forward as they go down, with a gentle
    wave. Each stripe has a length of its own: it ends 8 to 10 texels high, just above the white belly.
    Across the back they run straight, so no band steps a row at the back's edges (note 6)."""
    body = np.isin(p.cube, ["chest", "rump"]) & (p.nz < 0.5) & (p.nz > -0.5)   # sides and top, not the ends
    # The distance round the body from the spine (across the top, then down the flank), so a stripe
    # runs on unbroken from one flank over the back to the other (note 3).
    around = np.where(p.ny > 0.5, np.abs(p.x), 5 + (BACK - p.y))
    down = np.maximum(around - 5, 0)                 # 0 at the back's edge, 7 at the belly
    # Curved like ribs (note 8): nearly straight down from the back, sweeping forward towards the
    # belly, about 3 texels in all; straight across the back.
    wave = 0.8 * (p.noise(6.0, seed=11) - 0.5) * np.minimum(down / 2, 1)   # none across the back: no steps
    t0 = p.z + 0.065 * down ** 2 + wave                                     # there (notes 9, 11)
    t = t0 + 0.35 * np.sin(t0 * 0.83)                # slightly uneven gaps between the bands, 2.5 to 3.5 texels
    stretch = 1 + 0.35 * 0.83 * np.cos(t0 * 0.83)    # dt/dz: how much the gaps are squeezed here
    k = np.floor(t / 3.0)
    # Each band 1.05 texels wide along the body wherever the gaps are squeezed or stretched: one texel
    # on every row and every column, no holes (note 7) and no double rows (note 9).
    band = (t / 3.0) % 1 < 1.05 * stretch / 3.0
    ends = 10 + 2 * _hash(k, 1)                      # 'around' 10..12: down to 10 to 8 texels high, near the white belly (note 7)
    return body & band & (around < ends)


def leg_stripes(p):
    """Bands round the outside of the legs, more and longer on the hind legs' thighs."""
    legs = np.isin(p.cube, LEGS) & (p.nx * np.sign(p.x) > -0.5) & (p.ny < 0.5) & (p.ny > -0.5)
    hind = p.z > 0
    t = p.y + 1.2 * p.noise(3.0, seed=21)
    band = (t / np.where(hind, 2.6, 3.4)) % 1 < 0.33
    return legs & band & (p.y > np.where(hind, 3, 4)) & ~(p.joint < 1)


def head_stripes(p):
    """Two dark lines on each side of the head running back from the eye, and the stripes over the
    crown."""
    skull = p.cube == "skull"
    side = skull & (np.abs(p.nx) > 0.5) & (p.y >= 10)
    slope = p.y - (p.z + 16) * 0.5                   # lower towards the back of the head
    lines = side & ((np.abs(slope - 12.5) < 0.5) | (np.abs(slope - 10.5) < 0.5))
    crown = skull & (p.ny > 0.5) & (((p.z + 16 + 0.5 * np.abs(p.x)) % 2.5) < 0.8) & (np.abs(p.x) < 3.5)
    ruff = np.isin(p.cube, RUFFS) & (np.abs(p.nx) > 0.5) & (np.abs(p.y - (p.z + 24) * 0.5 - 1.5) < 0.5)
    return lines | crown | ruff


def tail_arc(p):
    """The texel's distance along the tail from its root, from the segments' rest pose."""
    arc = np.full(p.y.shape, np.nan)
    for cube, (pivot, d, start) in SEGMENTS.items():
        on = p.cube == cube
        s = (p.y - pivot[0]) * d[0] + (p.z - pivot[1]) * d[1]
        arc = np.where(on, start + s, arc)
    return arc


def tail_rings(p):
    arc = tail_arc(p)
    return np.isin(p.cube, TAIL) & (((arc + 0.4 * p.noise(2.0, seed=31)) / 2.4) % 1 < 0.4)


def tail_tip(p):
    return np.isin(p.cube, TAIL) & (tail_arc(p) > 13.0)


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, break_up(fur, shift=1.0))
    # The flanks a little calmer: with the stripes and the white belly edge they stay within 7 colours.
    sheet.shade(FUR, break_up(fur, shift=0.9, speckle=0.0), cubes=["chest", "rump"], faces=["east", "west"])
    sheet.shade(WHITE, break_up(white, shift=0.5, speckle=0.0), where=white_area)
    stripe = lambda p: (body_stripes(p) | leg_stripes(p) | head_stripes(p) | tail_rings(p) | tail_tip(p))
    # The stripes are one flat step on the sides and one lighter on tops: thin bands, the coat varies around them.
    sheet.shade(DARK, lambda p: 1 + (p.ny > 0.5), where=stripe)
    sheet.shade(DARK, break_up(1.4, shift=0.5, speckle=0.0), cubes=["ear_right", "ear_left"],
                faces=["up", "east", "west"])
    sheet.feature("ear_right", "north", EAR_FRONT, {"c": WHITE, "d": DARK}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": WHITE, "d": DARK}, mirror=True)
    sheet.feature("skull", "north", FACE_BLINK if blink else FACE,
                  {"e": EYE_RAMP, "d": DARK, "c": WHITE, "f": FUR}, mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": WHITE, "d": DARK, "n": NOSE_RAMP})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
