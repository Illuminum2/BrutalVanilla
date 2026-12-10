"""The skunk's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: skunk_black (6 shades, 0 dark .. 5 light) for the coat, eyes and nose; heron_plumage's
four light shades (4 .. 7, grey to cream white) for the white fur. Light from the top
left; tops lighter, bottoms and backs darker; darker towards the paws; one shade darker where boxes
meet; clumped noise, different on the two sides.

The markings of a striped skunk: a thin white blaze between the eyes, a white cap on the head that
widens into a white patch over the nape and shoulders (the chest's top), splitting there into two
stripes that run back along the sides of the back (waist and rump), the black gap between them
widening towards the rump; on the tail the stripes run on along its top edges, black between
them and underneath, and end right before a white tip.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

BLACK = ramp("skunk_black")
WHITE = ramp("heron_plumage")       # only its light end, 4 .. 7
TAIL = ["tail", "tail_mid", "tail_tip"]

# Skull front, 4 x 3, from the model stage's face grid: the eyes in row 0 (y 4.5), columns 0 and 3,
# wrapping round to the front column of each side face; the blaze in columns 1 and 2 of row 0.
EYE = """
    a0
"""
LID = """
    a3
"""
# Snout front, 2 x 2: the nose across its top row, the coat below.
NOSE = """
    a0 a0
    a2 a2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def coat(p):
    """The black fur everywhere: orientation, height, joints."""
    base = 2.6
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.4                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += (p.y - 3) / 5                            # lighter along the back, darker to the paws
    legs = is_(p, "leg")
    base -= legs * (2 - np.minimum(p.y, 2)) / 2 * 0.8    # paws a shade darker
    base -= (p.joint < 1) & ~(legs & (p.y > 2))      # occlusion where boxes meet, not on the legs' top rows
    return base


def tail_coat(p):
    """The tail's black: one shade lighter on top, darker underneath and where the sections meet."""
    return 2.6 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.8


def tail_white(p):
    """The tail's white, in whole texels, no streaks from noise (owner's gallery pass, notes 18, 19).

    The back's two stripes run on along the top edges of the first two sections (the outer top
    column and the top row of each side, as on the rump), black between them, and end right before
    the white tip: the tip's top, its sides' upper two rows and its end's upper three rows. The
    overlap between tail_mid and the tip (below) is black. Sides and underside black.
    """
    top = p.ny > 0.5
    side = np.abs(p.nx) > 0.5
    end = p.face == "south"
    tip = p.cube == "tail_tip"
    stripes = np.isin(p.cube, ["tail", "tail_mid"]) & (top & (np.abs(p.x) > 1) | side & (p.fy == 0))
    tip_white = tip & (top | side & (p.fy < 2) | end & (p.fy < 3))
    # Where two sections overlap, the texels of both show in turn as the tail sways, so they carry
    # the same colour (notes 9, 19). The overlap is the later section's first texel along the tail
    # (tail_mid starts at z 5.7, tail_tip at 8.9 at rest, measure) and the earlier one's last:
    # tail/tail_mid keep the stripes' white there, tail_mid/tail_tip are black on both (the black
    # texel before the white tip).
    mid = p.cube == "tail_mid"
    black_overlap = mid & (p.z > 9) | tip & (p.z < 10)
    # note 21: tail_mid's face turned towards the tail shows its two top corners as it bends: white,
    # as the stripes beside them; the rest of the faces turned towards the section before is black
    corners = mid & (p.face == "north") & (p.fy == 0) & (np.abs(p.x) > 1)
    tucked = (p.cube == "tail") & p.hidden | (p.face == "north") & ~corners | black_overlap
    return (stripes | tip_white | corners) & ~tucked & ~(p.ny < -0.5)


def waist_corners(p):
    """Note 22: the waist's face turned towards the chest shows its top row as the body bends: white
    under the two stripes (|x| > 1), as the chest's white beside it."""
    return is_(p, "waist") & (p.face == "north") & (p.fy == 0) & (np.abs(p.x) > 1)


def white(p):
    """Where the fur is white: blaze, cap, nape patch, the two stripes and the tail's white."""
    top = p.ny > 0.5
    side = np.abs(p.nx) > 0.5
    front = p.nz < -0.5
    blaze = is_(p, "skull") & front & (np.abs(p.x) < 1) & (p.y > 4)
    cap = is_(p, "skull") & top
    nose_ridge = is_(p, "snout") & top & (p.z > -7)          # the blaze running onto the snout
    nape = is_(p, "chest") & (top | side & (p.y > 4))        # the patch over the shoulders
    back = is_(p, "waist") | is_(p, "rump")
    # note 5: the stripes' edges mirror across the middle (noise at |x|), so both match
    gap = 0.7 + 0.7 * p.noise(2, seed=3, mirror=True) + np.maximum(p.z + 2, 0) * 0.15   # widening to the rump
    stripes = back & (top & (np.abs(p.x) > gap) | side & (p.y > 5) & (p.z < 3.5))
    return blaze | cap | nose_ridge | nape | stripes | waist_corners(p) | tail_white(p)


def overlap(p):
    """The tail's texels where two sections overlap: the earlier one's last texel along the tail and
    the later one's first (tail ends at z 7, tail_mid spans 5.7 .. 10.4, tail_tip starts at 8.9 at
    rest, measure). Both show in turn as the tail sways."""
    return ((p.cube == "tail") & (p.z > 6) | (p.cube == "tail_mid") & ((p.z < 7) | (p.z > 9))
            | (p.cube == "tail_tip") & (p.z < 10))


def overlap_shade(p, top, side, bottom):
    return np.where(p.ny > 0.5, top, np.where(p.ny < -0.5, bottom, side))


def white_shade(p):
    """The white fur: cream on tops, greyer on the sides and in the joints."""
    base = 6.4 + (p.ny > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.6 - (p.joint < 1) * 0.8
    base -= (p.nz < -0.5) * 1.2                      # fronts (the blaze between the eyes) greyer: softer by the dark eyes
    return base


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BLACK, break_up(coat))
    sheet.shade(BLACK, break_up(tail_coat), cubes=TAIL)
    sheet.shade(BLACK, 1.5, cubes=["ear_right", "ear_left"])   # one texel each: no room for noise
    sheet.shade(WHITE, break_up(white_shade, shift=1.0, mirror=True), where=white)   # note 5: symmetric markings
    # note 20: one flat shade per face direction on the tail's overlaps, the same on both sections,
    # so no texel changes colour as they take turns showing; noise here would differ between them
    sheet.shade(BLACK, lambda p: overlap_shade(p, 3, 2, 1), where=lambda p: overlap(p) & ~white(p))
    sheet.shade(WHITE, lambda p: np.where(p.face == "north", 7, overlap_shade(p, 7, 6, 6)),
                where=lambda p: overlap(p) & white(p))
    sheet.shade(WHITE, 7, where=waist_corners)     # as bright as the stripe's top they continue
    sheet.feature("snout", "north", NOSE, {"a": BLACK})
    # note 6: no pale claws; the feet stay black, darker to the ground
    eye_side = lambda p: is_(p, "skull") & (np.abs(p.nx) > 0.5) & (p.y > 4) & (p.z < -5)
    if blink:
        sheet.feature("skull", "north", LID, {"a": BLACK}, at=(0, 0), mirror=True)
        sheet.shade(BLACK, 3, where=eye_side)
    else:
        sheet.feature("skull", "north", EYE, {"a": BLACK}, at=(0, 0), mirror=True)
        sheet.shade(BLACK, 0, where=eye_side)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
