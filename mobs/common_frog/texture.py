"""The common frog's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: frog_skin (7 shades, 0 dark .. 6 light) for the orange-brown skin, its dark blotches,
the bars on the hind legs, the dark mask behind the eye and the pupils; lynx_cream for the
pale throat, belly and upper lip; goblin_eye for the golden iris; crocodile_tongue for the
tongue and the inside of the mouth (hidden at rest, seen when the jaw opens).

Light from the top left; tops lighter, bottoms and backs darker, lighter with height; one
shade darker where boxes meet; clumped blotches, different on the two sides, as on the animal.
Smooth, damp skin: a smaller break_up shift than fur.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("frog_skin")
COAT_SKIN = {None: SKIN, "warm": ramp("frog_skin_warm"), "cold": ramp("frog_skin_cold")}
TADPOLE = ramp("tadpole_skin")
CREAM = ramp("lynx_cream")
IRIS = ramp("goblin_eye")
MOUTH = ramp("crocodile_tongue")

SKIN_CUBES = ["torso", "skull", "jaw", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left",
              "hind_foot_right", "hind_foot_left"]
EYES = ["eye_right", "eye_left"]

# Skull front, 6 x 2 (model stage's face grid): the nostrils on the top row, columns 1 and 4.
NOSTRIL = """
    s0
"""
# An eye box's front, 2 x 1: the golden iris, the pupil on the inner texel (the eyes look forward and out).
EYE = """
    i1 s0
"""
# An eye box's outer side, 2 x 1 (front texel first as ascii prints it for the right eye): iris, pupil behind.
EYE_SIDE = """
    s0 i1
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def skin(p):
    """The orange-brown skin: orientation, height, joints, blotches, leg bars and the mask."""
    base = 3.4
    base += (p.ny > 0.5) * 0.9                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4               # sides
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 3) / 4                            # lighter up the back, darker to the ground
    base -= (p.joint < 1) * 1.0                      # occlusion where boxes meet
    base -= is_(p, "jaw") * 0.8                      # the lower jaw a shade darker, in the head's shadow
    blotch = (p.noise(2.2, seed=5) > 0.7) & ~is_(p, "leg") & ~is_(p, "foot") & (p.ny > -0.5)
    base -= blotch * 1.6                             # dark blotches on the back, flanks and head
    hind = is_(p, "hind")
    bars = hind & ((((p.z + 1.2 * p.noise(3.0, seed=11)) / 2.2) % 1) < 0.4) & (p.ny > -0.5)
    base -= bars * 1.8                               # dark cross-bars on the thighs and feet
    # The mask: a dark patch on the side of the head from the eye back to the eardrum, above the lip.
    mask = is_(p, "skull") & (np.abs(p.nx) > 0.5) & (p.z > -3) & (p.y > 3)
    base = np.where(mask, 0.6 + (p.y > 4) * 0.4, base)
    return base


def belly(p):
    """The pale throat and belly, darker into the joints, with a few grey speckles."""
    return 2.6 - (p.joint < 1) * 1.0 + (p.y > 1.5) * 0.3


def lip(p):
    """The pale upper lip: the skull's lowest row on its sides, under the dark mask."""
    return is_(p, "skull") & (p.y < 4) & (np.abs(p.nx) > 0.5)


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's (warm: pale grey-white, cold: green; the same rules on the coat's skin
    ramp); with blink=True the same with the eyes shut (lids of skin over the iris). The pupils and nostrils keep
    frog_skin's darkest shade in every coat."""
    sheet = Sheet(model.read())
    sheet.shade(COAT_SKIN[coat], break_up(skin, shift=1.0, speckle=0.04), cubes=SKIN_CUBES + EYES)
    # Underside: the belly and the jaw's bottom, which is the throat.
    sheet.shade(CREAM, break_up(belly, shift=0.8, speckle=0.05), cubes=["torso", "jaw"], faces="down")
    sheet.shade(CREAM, break_up(lambda p: 2.8 - (p.ny < -0.5) * 1.0, shift=0.6, speckle=0.03), where=lip)
    # Inside the mouth (the jaw's top and the skull's bottom, hidden while it is shut) and the tongue.
    sheet.shade(MOUTH, lambda p: 0.5, cubes="jaw", faces="up")
    sheet.shade(MOUTH, lambda p: np.where(p.hidden, 0.0, np.nan), cubes="skull", faces="down")   # the roof, above the jaw
    sheet.shade(CREAM, lambda p: np.where(p.hidden, np.nan, 1.0), cubes="skull", faces="down")    # the lip's underside beside it
    sheet.shade(MOUTH, break_up(lambda p: 2.2 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.5, shift=0.5, speckle=0), cubes="tongue")
    # The eyes: golden iris and dark pupil, or shut.
    if not blink:
        sheet.feature("eye_right", "north", EYE, {"i": IRIS, "s": SKIN}, mirror=True)
        sheet.feature("eye_right", "east", EYE_SIDE, {"i": IRIS, "s": SKIN}, mirror=True)
    sheet.feature("skull", "north", NOSTRIL, {"s": SKIN}, at=(1, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image


def paint_tadpole(model, coat=None):
    """The tadpole (the young form): near-black brown all over, a little paler below, with a few golden flecks, and
    the tail fin a shade lighter and tapering to a rounded tip (transparent corners). Real tadpoles of the species
    look alike wherever they live, so every coat paints it the same. Its eyes are dark beads: no blink."""
    sheet = Sheet(model.read())
    body = lambda p: 2.2 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 + (p.y - 1.5) / 3 - (p.joint < 1) * 0.6
    sheet.shade(TADPOLE, break_up(body, shift=0.8, speckle=0.05), cubes="torso")
    sheet.shade(TADPOLE, lambda p: 0.0, cubes=["eye_right", "eye_left"])
    sheet.shade(IRIS, lambda p: np.where((p.grain(seed=3) > 0.93) & (p.ny > -0.5), 0.0, np.nan), cubes="torso")
    sheet.shade(TADPOLE, break_up(lambda p: 2.6 + (p.y - 1.5) / 4, shift=0.6, speckle=0.04), cubes="fin")
    back = lambda p: p.z - 1                       # 0 at the tail's root, 5 at its tip
    edge = lambda p: np.abs(p.y - 1.5)             # 0 at the fin's middle, 1.5 at its top and bottom edges
    sheet.clear(cubes="fin", where=lambda p: (edge(p) > 0.9) & (back(p) > 4))   # the tip rounded
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
