"""The dire wolf's texture, painted by rules in model space (docs/mobs/texturing.md).

The main coat is white (note 4, the contributor's reference): an off-white coat shaded with cool
grey, no saddle and no dark tail tip; the black nose and the dark eyes stand out of it, and
the ears carry a faint warm tinge. Nobody knows the real animal's colour.

Ramps: badger_white (5 shades, 0 cool grey .. 4 warm off-white) for the coat, lynx_cream (5) for the
warm tinge on the ears' backs and the inner ears, lynx_dark (4) for the nose and eye lines,
goblin_eye (dark amber) for the eyes, crocodile_tooth and crocodile_tongue for the mouth that shows
when the jaw opens (warn, attack, howl). wolf_fur (note 3, grey-brown) is kept for a coat of the
variants step. Light from the top left: tops lighter, bottoms and backs darker, darker towards the
paws; one shade darker where boxes meet; clumped noise everywhere, different on the two flanks.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
TOOTH = ramp("crocodile_tooth")
TONGUE = ramp("crocodile_tongue")

EARS = ["ear_right", "ear_left"]
MUZZLE_FRONT = -18     # z of the muzzle's and the jaw's front faces

# Head front, 8 x 6 (the model's face grid): the dark amber eye on row 1 (y 15) at columns 1 and 6,
# a dark line at its inner corner; a soft grey brow over it.
EYE = """
    w2 w2
    e0 d1
"""
LID = """
    w2 w2
    w1 d1
"""
# Muzzle front, 6 x 2: the broad black nose on the top row, the lip under it, its middle dark.
NOSE = """
    w3 d1 d0 d0 d1 w3
    w2 w3 d1 d1 w3 w2
"""
# Ear front (the inner ear, 2 x 3, row 0 at the top): a white rim round the warm inner ear.
EAR_INNER = """
    w3 w3
    c2 c1
    w3 c2
"""


def coat(p):
    """The white coat everywhere: orientation, height, joints."""
    base = 2.8
    base += (p.ny > 0.5) * 0.5                       # tops (kept under 4, the ramp's end, so they vary)
    base -= (p.ny < -0.5) * 1.3                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides a little down
    base -= (p.nz > 0.5) * 0.6                       # backs
    base += (p.y - 10) / 12                          # lighter with height, greyer towards the paws
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += 0.6 * (p.noise(4.0, seed=5) - 0.5)       # soft clumps of the long coat
    return base


def ear_tinge(p):
    """The warm tinge on the ears' backs, sides and tops."""
    return np.isin(p.cube, EARS) & (p.nz > -0.5)


def nose_top(p):
    """The nose pad wraps onto the muzzle's top, its front row."""
    return (p.cube == "muzzle") & (p.ny > 0.5) & (p.z < MUZZLE_FRONT + 1) & (np.abs(p.x) < 2)


def mouth(p):
    """Inside the mouth, seen only when the jaw opens: the muzzle's underside and the jaw's top, and
    the throat behind the jaw on the head's front."""
    roof = (p.cube == "muzzle") & (p.ny < -0.5) & (np.abs(p.x) < 2)
    floor = (p.cube == "jaw") & (p.ny > 0.5)
    throat = (p.cube == "head") & (p.nz < -0.5) & (p.y < 12) & (np.abs(p.x) < 2)
    return roof | floor | throat


def teeth(p):
    """The fangs at the front corners and the side teeth along the edges of the mouth."""
    inside = mouth(p) & (p.cube != "head")
    return inside & (np.abs(p.x) > 1) & (p.z < MUZZLE_FRONT + 3)


def paint(model, blink=False):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(WHITE, break_up(coat, shift=1.0))
    # The face carries the features' colours: its coat varies less, so it stays within 7 colours.
    sheet.shade(WHITE, break_up(coat, shift=0.6, speckle=0.0), cubes="head", faces="north")
    sheet.shade(CREAM, break_up(lambda p: 2.6 + (p.ny > 0.5) * 0.6, shift=0.5, speckle=0.0), where=ear_tinge)
    sheet.shade(DARK, 1, where=nose_top)
    sheet.shade(TONGUE, 0, where=mouth)       # flat: a dark cavity, seen in a moment of the bite or the howl
    sheet.shade(TOOTH, 2, where=teeth)        # flat: small white teeth
    ramps = {"w": WHITE, "c": CREAM, "d": DARK, "e": EYE_RAMP}
    sheet.feature("ear_right", "north", EAR_INNER, ramps, mirror=True)
    sheet.feature("head", "north", LID if blink else EYE, ramps, at=(1, 0), mirror=True)
    sheet.feature("muzzle", "north", NOSE, ramps)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
