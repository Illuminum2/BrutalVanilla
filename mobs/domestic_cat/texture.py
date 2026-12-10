"""The domestic cat's texture, painted by rules in model space (docs/mobs/texturing.md).

The main coat is the brown tabby (mackerel): a grizzled grey-brown ground with narrow dark stripes
running down the flanks from a dark line along the spine, rings on the legs and the tail, a dark
tail tip, the forehead lines of the "M" and a dark line back from each eye; the chin, throat,
belly and the whisker pads pale.

Ramps, all reused: marmot_fur (8 shades, 0 dark .. 7 light) for the agouti ground, skunk_black
(6, brown-black) for the stripes, lynx_cream (5) for the pale underside and face, goblin_eye (3,
amber) for the eyes, crocodile_tongue (4, pink) for the nose and the inner ears. Light from the
top left; tops lighter, bottoms and backs darker, lighter along the back; one shade darker where
boxes meet; clumped noise everywhere, different on the two flanks.

Every coat is a Coat: the ground ramp, the stripes (or none), the pale areas; the coats of the
card are added in the variants step, the sand cat and the other small cats start from here.
"""

from dataclasses import dataclass

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

GROUND = ramp("marmot_fur")
STRIPE = ramp("skunk_black")
CREAM = ramp("lynx_cream")
EYE_RAMP = ramp("goblin_eye")
PINK = ramp("crocodile_tongue")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
BODY = ["chest", "rump"]
EARS = ["ear_right", "ear_left"]
TAILS = ["tail", "tail_mid", "tail_tip"]


@dataclass(frozen=True)
class Coat:
    ground: list                 # the coat's ramp, dark to light
    ground_mid: float            # the ground's middle step on a side face
    stripes: list | None         # the stripes' ramp, or None for a plain coat
    stripe_step: float = 4.0     # the stripes' step in their ramp
    stripe_width: float = 0.35   # share of each stripe period that is dark


COATS = {None: Coat(GROUND, 4.2, STRIPE)}

# Skull front, 6 x 4, from the model's face grid (row 0 at y 9): the forehead lines of the "M" above
# the eyes, a dark step of the ground rather than a stripe so they stay soft (notes 3, 19); the amber eyes
# on row 1 (columns 1 and 4), the dark line back from them on the skull's sides;
# the pale cheeks beside the muzzle (columns 2-3 of rows 2-3 lie behind the muzzle).
FACE = """
    .. f3 .. .. f3 ..
    .. e1 .. .. e1 ..
    c2 c3 .. .. c3 c2
    c1 c2 .. .. c2 c1
"""
FACE_SHUT = """
    .. f3 .. .. f3 ..
    .. f3 .. .. f3 ..
    c2 c3 .. .. c3 c2
    c1 c2 .. .. c2 c1
"""
# Muzzle front, 2 x 2: the brick-pink nose leather (a dark step of the pink, the inner ears' lower one,
# so the texture keeps to 16 colours), the pale mouth and chin under it.
NOSE = """
    t1 t1
    c2 c2
"""
# Ear front, 2 x 2: the coat at the top, the inner ear below: pale hair outside, pink inside (notes 5 to
# 18: kept after trying an upright pink column, flat ears, a flat tip and small vanilla-like ears).
EAR_INNER = """
    f4 f3
    c3 t1
"""


def fur(p, coat):
    """The ground everywhere: orientation, height, joints, a soft mottling."""
    base = coat.ground_mid
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 6) / 6                            # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (p.y > 1)                # occlusion where boxes meet (not at the feet)
    base += 0.8 * (p.noise(4.0, seed=3) - 0.5)       # broad soft clouds
    return base


def pale_area(p):
    """The pale underside and face: belly, throat, chin, the muzzle but its top, the inner legs' lowest row."""
    body = np.isin(p.cube, BODY)
    belly = body & (p.ny < -0.5)
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < 7)
    chin = (p.cube == "skull") & (p.ny < -0.5)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    return belly | throat | chin | muzzle


def pale(p):
    return np.maximum(1.5, 2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.6 - (p.joint < 1) * 0.5 + (p.y - 6) / 6)


def stripe_mask(p, coat):
    """The mackerel pattern: stripes down the flanks from the dark spine line, rings on the legs and
    the tail, the dark tail tip, a line back from each eye; none on the pale areas."""
    wobble = 1.1 * (p.noise(2.5, seed=5) - 0.5)
    body = np.isin(p.cube, BODY) & (p.ny > -0.5)
    flank = body & (np.abs(p.nx) > 0.5) & ((p.z + wobble) / 2.5 % 1 < coat.stripe_width) & (p.y > 4.5)
    spine = body & (p.ny > 0.5) & (np.abs(p.x) < 1) & ((p.z + wobble) / 2.5 % 1 < 0.55)   # a dashed dorsal line, the stripes' tops (note 2)
    back = body & (p.ny > 0.5) & (np.abs(p.x) > 1) & ((p.z + wobble) / 2.5 % 1 < coat.stripe_width)   # the flank stripes reaching over the edge
    legs = np.isin(p.cube, LEGS) & (p.y > 0.5) & (p.y < 4.5) & ((p.y + wobble) / 2.0 % 1 < 0.3) & (p.nz > -0.5)
    along = np.hypot(p.y - 8, p.z - 5)              # distance along the tail from its root, near enough
    tail = np.isin(p.cube, TAILS) & ((along + wobble) / 2.5 % 1 < 0.45)
    tip = (p.cube == "tail_tip") & (p.z > 12)
    cheek = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.abs(p.y - 8.5) < 0.5) & (p.z < -5)
    return (flank | spine | back | legs | tail | tip | cheek) & ~pale_area(p)


def head_lines(p):
    """The forehead's "M" lines running on back over the top of the head, in line with the marks above
    the eyes (columns 1 and 4 of the face), the same on both sides (note 4)."""
    return (p.cube == "skull") & (p.ny > 0.5) & (np.abs(np.abs(p.x) - 1.5) < 0.5)


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    c = COATS[coat]
    sheet.shade(c.ground, break_up(lambda p: fur(p, c), shift=1.0))
    sheet.shade(CREAM, break_up(pale, shift=0.6, speckle=0.0), where=pale_area)
    if c.stripes is not None:
        sheet.shade(c.stripes, break_up(lambda p: c.stripe_step + (p.ny > 0.5) * 0.8 - (p.ny < -0.5),
                                        shift=0.8, speckle=0.0), where=lambda p: stripe_mask(p, c))
    sheet.shade(c.ground, break_up(3.0, shift=0.6, speckle=0.0), where=head_lines)   # soft, as the forehead marks
    ramps = {"f": c.ground, "s": c.stripes or c.ground, "c": CREAM, "e": EYE_RAMP, "t": PINK}
    sheet.feature("skull", "north", FACE_SHUT if blink else FACE, ramps)
    sheet.feature("muzzle", "north", NOSE, ramps)
    sheet.feature("ear_right", "north", EAR_INNER, ramps, mirror=True)
    sheet.match_flush()                 # the legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
