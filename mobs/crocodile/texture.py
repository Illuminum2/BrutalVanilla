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

EYE = "p3 s0 p3"          # on the eye bump's side: yellow, a dark slit, yellow
EYE_SHUT = "s2 s1 s2"     # the lid
NOSTRILS_TOP = "s0 .. .. s0"
CLAWS = "t0 .. t0 .. t0"


def is_leg(p):
    return np.char.find(p.cube, "leg") >= 0


def scales(p):
    """Lighter with height, tops lighter, undersides and joints darker, dark bands on the tail."""
    value = 1.9 + 0.21 * p.y + 0.5 * (p.ny > 0.5) - 0.6 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    value = np.where(is_leg(p), 2.2 + 0.18 * p.y + 0.3 * (p.nz < -0.5), value)
    bands = ((p.z + 1.5 * p.noise(4, seed=3)) / 6) % 1 < 0.4
    value = value - 1.4 * (bands & (p.z > 10) & (p.y > 5))
    value = value - 0.9 * ((p.noise(4, seed=11) > 0.66) & (p.z < 10) & (p.y > 6))   # blotches on the back
    value = np.clip(value - 0.7 * (p.joint < 1), 1.6, 5.2)
    flank = (p.cube == "torso") & (np.abs(p.nx) > 0.5)      # fewer steps: the pale belly shares this face
    return np.where(flank, np.clip(value, 2.7, 3.1), value)


def is_pale(p):
    """The belly and the jaw: everything below a ragged line, but not the legs."""
    line = 5.3 + 1.4 * (p.noise(2, seed=5) - 0.5)
    line = np.where(p.z > 16, 4.4, line)                                # the tail's pale side runs out
    jaw = np.char.find(p.cube, "jaw") >= 0
    mouth = (p.cube == "snout") & (p.ny < -0.5) | (p.cube == "skull") & (p.ny < -0.5)
    under = (p.ny < -0.5) & (p.z < 29)
    return ~is_leg(p) & (jaw | mouth | under | (p.y < line) & (p.z > -16) & (p.z < 24))


def pale(p):
    return np.clip(3.1 + 0.25 * (p.y - 4) - 0.5 * (p.ny < -0.5) - 0.5 * (p.joint < 1), 2.6, 4.0)


def old_scales(p):
    """The old form: the same scales about a shade darker, with a few pale scars on the flanks and back."""
    value = np.clip(scales(p) - 0.9, 0.6, 4.6)
    scar = (np.floor(p.z + p.y) % 9 == 0) & (p.noise(5, seed=23) > 0.62) & (p.z > -10) & (p.z < 10)
    return np.where(scar & ~is_leg(p) & (p.y > 5), 4.6, value)


def paint(model, blink=False, old=False):
    sheet = Sheet(model.read())
    sheet.shade(SCALES, break_up(old_scales if old else scales, speckle=0.04))
    sheet.shade(PALE, break_up(pale, shift=1.0, speckle=0.03), where=is_pale)

    # The raised rows catch the light; every second texel of the edge is cut away.
    sheet.shade(SCALES, break_up(lambda p: 4.2 - 0.6 * (p.y < 10), shift=1.0), cubes=SCUTES + CRESTS)
    notch = lambda p: np.floor(p.z) % 2 == 0
    sheet.clear(cubes=SCUTES, where=notch)
    sheet.clear(cubes=CRESTS, where=lambda p: notch(p) & (p.fy == 0))

    # The tongue: pink, darker towards the throat.
    sheet.shade(TONGUE, break_up(lambda p: 1.9 - 0.13 * (p.z + 18), shift=0.8, speckle=0), cubes=["tongue"])

    # Teeth are one texel each, so they stay plain.
    sheet.shade(TOOTH, lambda p: 2 + (p.grain(4) > 0.6), cubes=TEETH)
    sheet.clear(cubes=[c for c in TEETH if not c.endswith("front")], where=notch)
    # The front teeth interlock: the upper ones on the even texels from the middle, the lower ones between them.
    sheet.clear(cubes=["upper_teeth_front"], where=lambda p: np.floor(np.abs(p.x)) % 2 == 1)
    sheet.clear(cubes=["lower_teeth_front"], where=lambda p: np.floor(np.abs(p.x)) % 2 == 0)

    sheet.feature("eye_right", "east", EYE_SHUT if blink else EYE, RAMPS, at=(0, 0), mirror=True)
    sheet.feature("nostrils", "up", NOSTRILS_TOP, RAMPS, at=(0, 1))
    sheet.feature("front_leg_right", "north", CLAWS, RAMPS, at=(0, 5), mirror=True)
    sheet.feature("hind_leg_right", "north", CLAWS, RAMPS, at=(0, 6), mirror=True)

    sheet.match_flush()
    if sheet.warnings:
        print("\n".join(sheet.warnings))
    return sheet.image
