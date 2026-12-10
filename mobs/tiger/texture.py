"""The tiger's texture, painted by rules in model space (docs/texturing.md).

The boxes are few; the tiger is in the paint: the black stripes running down the flanks from the
back, closer on the rump, bands on the outside of the legs and rings on the tail with a black tip;
the white belly, throat, inner legs, cheeks, cheek ruffs, chin and the spots over the eyes; the
black ear backs with their white spot.

Ramps: tiger_fur (7 shades, 0 dark .. 6 light) for the orange coat, lynx_dark (4, warm near-black)
for the stripes, ear backs and pupils, badger_white (5) for the white parts, goblin_eye (3, amber)
for the eyes, crocodile_tongue (4) for the pink nose pad.

Forms and coats (build.py, BODY and COATS): every rule reads the model's measures from G, so it fits
the old tiger and the cub. The old tiger: the coat on lynx_fur (greyer, faded), hip bones and a
hollow flank, pale scars on the face, the belly skin white. The cub: a looser, fluffier coat. The
pale coat (the white tiger): lynx_cream fur, panda_brown stripes, heron_plumage blue-grey eyes. The
snow coat (the Amur tiger): the orange a step paler, the stripes wider apart and shorter, the long
cheek and throat fringe (coat_snow_ruff) white with a ragged edge. Light from the top left; tops lighter,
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
FRINGE = "coat_snow_ruff"
LYNX = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
BROWN = ramp("panda_brown")
BLUE = ramp("heron_plumage")[1:4]   # 454c59 5b6371 707b89: the white tiger's grey-blue eye

# The model's measures (build.py passes them; these are the adult's): the back line, half the body's
# width, the chest's and the rump's undersides, the skull's front and underside, the tail's pivot
# (y, z) and its segments' pivot-to-pivot lengths.
ADULT = dict(back=15, half=5, belly=7, rump_belly=8, skull_front=-16, skull_bottom=8, tail_pivot=(13, 9),
             tail_steps=(6, 5, 5), neck=11)
G = dict(ADULT)
STYLE = dict(form=None, coat=None)

# The tail's segments in the rest pose (build.py: pivots, and pitches 65, -30, -35): each segment's
# pivot in model space, its direction, and the arc length along the tail where it starts.
_DIRS = [65, 35, 0]                    # each segment's total pitch, degrees


def _segments():
    out, pivot, arc = {}, np.array(G["tail_pivot"], dtype=float), 0.0
    for cube, total, length in zip(TAIL, _DIRS, G["tail_steps"]):
        d = np.array([-np.sin(np.radians(total)), np.cos(np.radians(total))])
        out[cube] = (pivot, d, arc)
        pivot, arc = pivot + length * d, arc + length
    return out


SEGMENTS = _segments()


def _tail_length():
    return float(sum(G["tail_steps"]))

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
    base += (p.y - G["back"] * 2 / 3) / (G["back"] * 0.6)   # lighter along the back, darker towards the paws
    if STYLE["coat"] == "snow":
        base += 0.7                                  # the Amur's paler orange
    if STYLE["form"] == "old":
        body = np.isin(p.cube, ["chest", "rump"]) & (np.abs(p.nx) > 0.5)
        base -= 0.8 * (body & (np.abs(p.z - 0.5) < 1.5) & (p.y > G["belly"] + 2))   # the hollow flank before the hip
        base += 0.8 * ((p.cube == "rump") & (np.abs(p.x) > G["half"] - 2) & (p.y > G["back"] - 2)
                       & (np.abs(p.z - 3) < 1.5))    # the hip bones, under the skin
        base += 0.6 * ((p.ny > 0.5) & np.isin(p.cube, ["chest", "rump"]) & (np.abs(p.x) < 1))   # the spine
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += 0.7 * (p.noise(5.0, seed=3) - 0.5)       # broad soft clouds
    return base


def white_area(p):
    """The white underside and face: belly, throat, inner legs, cheeks, ruffs, chin, muzzle sides."""
    body = np.isin(p.cube, ["chest", "rump"])
    edge = np.where(p.cube == "rump", G["rump_belly"], G["belly"]) + 1
    belly = body & ((p.ny < -0.5) | ((p.y < edge) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < G["belly"] + 4)
    inner_leg = np.isin(p.cube, LEGS) & (p.nx * np.sign(p.x) < -0.5)        # the faces towards the other leg
    leg_back = (np.isin(p.cube, ["front_leg_right", "front_leg_left"]) & (p.nz > 0.5)
                & (p.y < (G["belly"] + 1) * 5 / 8))
    skull = p.cube == "skull"
    cheeks = skull & (np.abs(p.nx) > 0.5) & (p.y < G["skull_bottom"] + 3)  # the lower sides of the head
    chin = skull & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (np.abs(p.nx) > 0.5)
    return (belly | throat | inner_leg | leg_back | cheeks | chin | muzzle
            | np.isin(p.cube, RUFFS + ["jaw", "belly", FRINGE]))


def white(p):
    value = 2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.6 + (p.y - 8) / 10
    if STYLE["form"] == "old":
        value -= 0.5                                 # greyer with age
    return value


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
    half, gap = G["half"], 4.0 if STYLE["coat"] == "snow" else 3.0   # the Amur's stripes wider apart
    around = np.where(p.ny > 0.5, np.abs(p.x), half + (G["back"] - p.y))
    down = np.maximum(around - half, 0)              # 0 at the back's edge, 7 at the belly
    # Curved like ribs (note 8): nearly straight down from the back, sweeping forward towards the
    # belly, about 3 texels in all; straight across the back.
    wave = 0.8 * (p.noise(6.0, seed=11) - 0.5) * np.minimum(down / 2, 1)   # none across the back: no steps
    t0 = p.z + 0.065 * down ** 2 + wave                                     # there (notes 9, 11)
    t = t0 + 0.35 * np.sin(t0 * 0.83)                # slightly uneven gaps between the bands, 2.5 to 3.5 texels
    stretch = 1 + 0.35 * 0.83 * np.cos(t0 * 0.83)    # dt/dz: how much the gaps are squeezed here
    k = np.floor(t / gap)
    # Each band 1.05 texels wide along the body wherever the gaps are squeezed or stretched: one texel
    # on every row and every column, no holes (note 7) and no double rows (note 9).
    band = (t / gap) % 1 < 1.05 * stretch / gap
    # 'around' 10..12 on the adult: down to 10 to 8 texels high, near the white belly (note 7); the
    # Amur's 2 shorter
    ends = half + (G["back"] - G["belly"]) - 3 + 2 * _hash(k, 1) - 2 * (STYLE["coat"] == "snow")
    return body & band & (around < ends)


def leg_stripes(p):
    """Bands round the outside of the legs, more and longer on the hind legs' thighs."""
    legs = np.isin(p.cube, LEGS) & (p.nx * np.sign(p.x) > -0.5) & (p.ny < 0.5) & (p.ny > -0.5)
    hind = p.z > 0
    k = (G["belly"] + 1) / 8                         # the legs' length against the adult's
    t = p.y / k + 1.2 * p.noise(3.0, seed=21)
    band = (t / np.where(hind, 2.6, 3.4)) % 1 < 0.33
    return legs & band & (p.y > np.where(hind, 3, 4) * k) & ~(p.joint < 1)


def head_stripes(p):
    """Two dark lines on each side of the head running back from the eye, and the stripes over the
    crown."""
    skull = p.cube == "skull"
    yb, zf = p.y - G["skull_bottom"], p.z - G["skull_front"]   # above the skull's underside, behind its front
    side = skull & (np.abs(p.nx) > 0.5) & (yb >= 2)
    slope = yb - zf * 0.5                            # lower towards the back of the head
    lines = side & ((np.abs(slope - 4.5) < 0.5) | (np.abs(slope - 2.5) < 0.5))
    crown = skull & (p.ny > 0.5) & (((zf + 0.5 * np.abs(p.x)) % 2.5) < 0.8) & (np.abs(p.x) < 3.5)
    ruff = np.isin(p.cube, RUFFS) & (np.abs(p.nx) > 0.5) & (np.abs(yb - zf * 0.5 + 2.5) < 0.5)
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
    return np.isin(p.cube, TAIL) & (tail_arc(p) > _tail_length() - 3)


def scars(p):
    """The old tiger's scars: a few pale lines over the muzzle side and the cheek, and a nick across
    the right brow, different on each side."""
    yb, zf = p.y - G["skull_bottom"], p.z - G["skull_front"]
    skull = (p.cube == "skull") & (np.abs(p.nx) > 0.5)
    cheek = skull & (np.abs(yb + zf - np.where(p.x > 0, 4, 5)) < 0.5) & (zf < 3)
    muzzle = (p.cube == "muzzle") & (p.nx > 0.5) & (np.abs(p.z - G["skull_front"] + 1.5) < 0.5)
    brow = (p.cube == "skull") & (p.ny > 0.5) & (np.abs(p.x - 2) < 0.5) & (zf < 3)
    return cheek | muzzle | brow


def paint(model, geo=None, form=None, coat=None, blink=False):
    """Paint the texture of a model (the measures geo from build.py; None for the adult's), its form
    and coat; with blink=True the same with the eyes shut."""
    global SEGMENTS
    G.clear()
    G.update(geo or ADULT)
    STYLE.update(form=form, coat=coat)
    SEGMENTS = _segments()
    fur_ramp = FUR
    if coat == "pale":
        fur_ramp = CREAM
    elif form == "old":
        fur_ramp = LYNX                              # faded, greyer
    dark = BROWN if coat == "pale" else DARK
    eye = BLUE if coat == "pale" else EYE_RAMP
    steps = len(fur_ramp) - 1
    on_ramp = lambda rule: (lambda p: rule(p) * steps / 6)   # fur() is written for 7 shades
    shift = 1.3 if form == "young" else 1.0         # the cub's fluffier coat

    sheet = Sheet(model.read())
    sheet.shade(fur_ramp, break_up(on_ramp(fur), shift=shift))
    # The flanks a little calmer: with the stripes and the white belly edge they stay within 7 colours.
    sheet.shade(fur_ramp, break_up(on_ramp(fur), shift=0.9 * shift, speckle=0.0), cubes=["chest", "rump"],
                faces=["east", "west"])
    sheet.shade(WHITE, break_up(white, shift=0.5, speckle=0.0), where=white_area)
    stripe = lambda p: (body_stripes(p) | leg_stripes(p) | head_stripes(p) | tail_rings(p) | tail_tip(p))
    # The stripes are one flat step on the sides and one lighter on tops: thin bands, the coat varies around them.
    sheet.shade(dark, lambda p: 1 + (p.ny > 0.5), where=stripe)
    sheet.shade(dark, break_up(1.4, shift=0.5, speckle=0.0), cubes=["ear_right", "ear_left"],
                faces=["up", "east", "west"])
    if form == "old":
        sheet.shade(WHITE, lambda p: 1.0 + 0 * p.y, where=scars)
    # The snow coat's fringe (in every model, shown with that coat only): its lower edge ragged, long
    # fur and not a cut edge.
    sheet.clear(cubes=[FRINGE], where=lambda p: (p.y < G["skull_bottom"] - 1) & (p.noise(1.0, seed=41) > 0.55))
    sheet.feature("ear_right", "north", EAR_FRONT, {"c": WHITE, "d": dark}, mirror=True)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": WHITE, "d": dark}, mirror=True)
    sheet.feature("skull", "north", FACE_BLINK if blink else FACE,
                  {"e": eye, "d": dark, "c": WHITE, "f": fur_ramp if steps == 6 else _seven(fur_ramp)}, mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": WHITE, "d": dark, "n": NOSE_RAMP})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image


def _seven(colours):
    """A ramp of fewer shades read with the face template's 0..6 digits: each digit the nearest shade."""
    n = len(colours) - 1
    return [colours[round(i * n / 6)] for i in range(7)]
