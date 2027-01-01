"""Paints the crocodile: olive scales on top, a pale belly and jaw, dark tail bands.

Every colour is a step of crocodile_scales, bear_muzzle (belly, mouth, eye),
crocodile_tooth (teeth, claws) or crocodile_tongue. Run by build.py.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SCALES = ramp("crocodile_scales")   # 0 .. 6, dark to light
PALE = ramp("bear_muzzle")          # 0 .. 4
TOOTH = ramp("crocodile_tooth")     # 0 .. 3
TONGUE = ramp("crocodile_tongue")   # 0 .. 3
RAMPS = {"s": SCALES, "p": PALE, "t": TOOTH}

TEETH = ["upper_teeth_right", "upper_teeth_left", "upper_teeth_front",
         "lower_teeth_right", "lower_teeth_left", "lower_teeth_front"]
SCUTES = ["scutes_right", "scutes_left", "tail_crest_right", "tail_crest_left"]
CRESTS = ["tail_mid_crest", "tail_tip_crest"]

EYE = "p4 s0 p4"          # on the eye bump's side: yellow, a dark slit, yellow
EYE_SHUT = "s2 s1 s2"     # the lid
NOSTRILS_TOP = "s0 .. .. s0"
CLAWS = "t0 .. t0 .. t0"

# The dark cross bands of the back, drawn by hand: one row a texel of length from the shoulders (z -10)
# to the hips (z 9), one column a texel of width (x -6 to 5). They break, fork and differ in width.
BACK_BANDS = """
    ............
    ..##........
    .####..###..
    ##.######.##
    ....###....#
    ............
    #.....##....
    ###..####.##
    .######.####
    ...##....#..
    ............
    ............
    ##..###.....
    ########..##
    #..######.##
    .....#..###.
    ............
    .....##....#
    ##.######.##
    .####..####.
""".split()
# How far each band runs down the right and the left flank from the back's edge, a texel of length each.
FLANK_BANDS = "00232001330002331022", "01133002321003310232"
TAIL_BANDS = (11, 13), (16, 19), (22, 24), (27, 28), (30, 33)       # from z to z, wider and closer to the tip


def in_band(p):
    """The texels of the dark cross bands on the back, the flanks and the tail."""
    row = np.clip(np.floor(p.z + 10), 0, 19).astype(int)
    back = np.array([[c == "#" for c in line] for line in BACK_BANDS])
    top = back[row, np.clip(np.floor(p.x + 6), 0, 11).astype(int)]
    down = np.array([[int(c) for c in side] for side in FLANK_BANDS])[(p.x < 0).astype(int), row]
    body = np.where(p.ny > 0.5, top, (down > 0) & (p.y > 10 - down)) & (p.z < 10) & np.isin(p.cube, ["torso", "back"])
    z = p.z + 1.6 * (p.noise(3, seed=3) - 0.5)
    tail = np.any([(z >= a) & (z < b) for a, b in TAIL_BANDS], axis=0) & (p.z > 10) & (p.y > 5)
    return (body | tail) & ~is_leg(p)


def is_leg(p):
    return np.char.find(p.cube, "leg") >= 0


def scales(p):
    """Lighter with height, tops lighter, undersides and joints darker, dark bands on the tail."""
    value = 1.9 + 0.21 * p.y + 0.5 * (p.ny > 0.5) - 0.6 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    value = np.where(is_leg(p), 2.2 + 0.18 * p.y + 0.3 * (p.nz < -0.5), value)
    value = value - 1.7 * in_band(p) + (p.noise(2.0, seed=11) - 0.5) * 2.4
    value = np.clip(value - 0.7 * (p.joint < 1), 1.6, 5.2)
    flank = (p.cube == "torso") & (np.abs(p.nx) > 0.5)      # fewer steps: the pale belly shares this face
    return np.where(flank, np.clip(value, 1.9, 3.1), value)


def beside_leg(p):
    """The torso's skin a swinging leg covers and uncovers: scales like the leg, not belly."""
    along = (p.z > -11) & (p.z < -2) | (p.z > 2)
    return (p.cube == "torso") & (np.abs(p.x) > 2.9) & along


def is_pale(p):
    """The belly and the jaw: everything below a ragged line, but not the legs and the skin beside them."""
    line = 5.3 + 1.4 * (p.noise(2, seed=5) - 0.5)
    line = np.where(p.z > 16, 4.4, line)                                # the tail's pale side runs out
    jaw = np.char.find(p.cube, "jaw") >= 0
    mouth = (p.cube == "snout") & (p.ny < -0.5) | (p.cube == "skull") & (p.ny < -0.5)
    under = (p.ny < -0.5) & (p.z < 29)
    return ~is_leg(p) & ~beside_leg(p) & (jaw | mouth | under | (p.y < line) & (p.z > -16) & (p.z < 24))


def pale(p):
    value = np.clip(3.1 + (p.noise(2.0, seed=12) - 0.5) * 2.6 + 0.25 * (p.y - 4) + 0.1 * (p.ny < -0.5) - 0.5 * (p.joint < 1), 1.8, 4.0)
    gum = (p.cube == "jaw_front") & (np.abs(p.ny) < 0.5) & (p.y > 4)     # dark behind the upper teeth, so they show
    return np.where(gum, 1.6, value)


def old_scales(p):
    """The old form: the same scales about a shade darker, with a few pale scars on the flanks and back."""
    value = np.clip(scales(p) - 0.9, 0.6, 4.6)
    scar = (np.floor(p.z + p.y) % 9 == 0) & (p.noise(5, seed=23) > 0.62) & (p.z > -10) & (p.z < 10)
    return np.where(scar & ~is_leg(p) & (p.y > 5), 4.6, value)


def in_jaw_joint(p):
    """The undersides of the torso's front edge and the jaw's back edge, where the two overlap."""
    return (p.ny < -0.5) & (p.z > -11) & (p.z < -8)


def paint(model, blink=False, old=False):
    sheet = Sheet(model.read())
    sheet.shade(SCALES, break_up(old_scales if old else scales, shift=1.1, scale=3.5, speckle=0.015))
    sheet.shade(PALE, break_up(pale, shift=0.8, speckle=0.015), where=is_pale)

    # The jaw's back end passes through the belly's plane as the crocodile sinks: one plain shade on both undersides.
    sheet.shade(PALE, lambda p: 2.6 + 0 * p.y, cubes=["torso", "jaw_back"], where=in_jaw_joint)

    # The raised rows catch the light; every second texel of the edge is cut away.
    sheet.shade(SCALES, break_up(lambda p: 4.2 - 0.6 * (p.y < 10), shift=1.0), cubes=SCUTES + CRESTS)
    notch = lambda p: np.floor(p.z) % 2 == 0
    sheet.clear(cubes=SCUTES, where=notch)
    sheet.clear(cubes=CRESTS, where=lambda p: notch(p) & (p.fy == 0))

    # The tongue: pink, darker towards the throat.
    sheet.shade(TONGUE, break_up(lambda p: 1.9 - 0.13 * (p.z + 18), shift=0.8, speckle=0), cubes=["tongue"])

    # Teeth are one texel each, so they stay plain.
    sheet.shade(TOOTH, lambda p: 2 + (p.grain(4) > 0.4), cubes=TEETH)
    sheet.clear(cubes=[c for c in TEETH if not c.endswith("front")], where=notch)
    # The front teeth stand one by one, never two side by side in the middle: the upper ones on the odd
    # texels from the middle, the lower ones only the large outer pair.
    sheet.clear(cubes=["upper_teeth_front"], where=lambda p: np.floor(np.abs(p.x)) % 2 == 0)
    sheet.clear(cubes=["lower_teeth_front"], where=lambda p: np.abs(p.x) < (3 if old else 2))

    sheet.feature("eye_right", "east", EYE_SHUT if blink else EYE, RAMPS, at=(0, 0), mirror=True)
    sheet.feature("nostrils", "up", NOSTRILS_TOP, RAMPS, at=(0, 1))
    sheet.feature("front_leg_right", "north", CLAWS, RAMPS, at=(0, 5), mirror=True)
    sheet.feature("hind_leg_right", "north", CLAWS, RAMPS, at=(0, 6), mirror=True)

    sheet.match_flush()
    if sheet.warnings:
        print("\n".join(sheet.warnings))
    return sheet.image
