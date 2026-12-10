"""The domestic pig's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: pig_skin (7 shades, 0 dark mauve .. 6 light warm pink) for the skin, the snout, the ears and
the eyes; bear_fur (7 shades of brown) for the trotters' hooves (note 4: brown). Light from the top left; tops
lighter, bottoms and backs darker; a little darker towards the belly and down the legs; one shade
darker where boxes meet; clumped noise for the thin pale bristles over the skin, different on the
two sides. The snout disc is a shade rosier with two dark nostrils; the inner ears are darker;
the tail's curl is cut out of its plane.

Coats, a texture of their own in every model: dark (boar_bristle, near-black skin and bristles, the
snout as dark), spotted (the pink skin with clumped dark patches from boar_bristle, as an Old Spots
pig) and highland (the woolly coat: lynx_cream curls, broken up finer and stronger, with a dark
boar_snout snout and eyes, as a blonde woolly pig). Forms: the boar's tusks are boar_tusk ivory; the
piglet has a two-row nose disc, small two-row inner ears and its eyes at the edges of its narrower
face. The rules scale the height terms by each model's own torso and legs.
"""

import numpy as np

from brutalvanilla.build import Box
from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("pig_skin")
HOOF = ramp("bear_fur")
DARK = ramp("boar_bristle")
WOOL = ramp("lynx_cream")
SNOUT_DARK = ramp("boar_snout")
TUSK = ramp("boar_tusk")
COATS = (None, "dark", "spotted", "highland")

# Skull front, from the model stage's grid: eyes at row 1 (y 11), columns 1 and 6.
EYE = """
    a0
"""
LID = """
    a3
"""
# Snout front, 4 x 3: the flat disc, two nostrils on the middle row, the lower lip a shade darker.
NOSE = """
    a4 a4 a4 a4
    a1 a3 a3 a1
    a3 a3 a3 a2
"""
# Inner ear (front face of each ear, 2 x 3): darker towards the opening at the bottom.
EAR = """
    a4 a4
    a3 a3
    a2 a3
"""
# The piglet's: a nose disc of two rows on its 4 x 2 snout, inner ears of 2 x 2.
NOSE_YOUNG = """
    a1 a3 a3 a1
    a3 a3 a3 a2
"""
EAR_YOUNG = """
    a4 a4
    a2 a3
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def skin_rule(top=14, leg=6):
    """The pink skin everywhere: orientation, height, joints. top: the torso's top, leg: the legs'
    length (the sow's 14 and 6); the height terms scale with them."""
    def skin(p):
        base = 4.6
        base += (p.ny > 0.5) * 1.0                       # tops
        base -= (p.ny < -0.5) * 1.5                      # bottoms (the belly)
        base -= (np.abs(p.nx) > 0.5) * 0.2               # sides a little down
        base -= (p.nz > 0.5) * 0.8                       # backs
        base += (p.y - top * 10 / 14) / top              # lighter along the back, darker to the belly
        legs = is_(p, "leg")
        base -= legs * ((leg - p.y) / leg * 0.8)         # legs darken a little downwards
        base -= (p.joint < 1) & ~(legs & (p.y > leg - 1))   # occlusion where boxes meet, not on the legs' top rows
        base += (p.noise(2.0, seed=5) > 0.82) * 0.8      # thin pale bristles in small clumps
        return base
    return skin


def snout(p):
    return 3.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1)


def tail(p):
    return 3.5 + (p.fy == 0) * 0.5


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    sheet = Sheet(model.read())
    top = max(c.to[1] for c in model.part("body").children if isinstance(c, Box) and c.name == "torso")
    leg = model.part("hind_leg_left").pivot[1]
    skin = skin_rule(top, leg)
    legs = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
    young = form == "young"

    if coat == "dark":
        coat_ramp, face_ramp = DARK, DARK
        sheet.shade(DARK, break_up(lambda p: skin(p) - 1.8, shift=0.9, speckle=0.04))
        sheet.shade(DARK, break_up(lambda p: tail(p) - 1.8, shift=0.6), cubes="tail")
        sheet.shade(DARK, break_up(lambda p: snout(p) - 1.2, shift=0.8, speckle=0.03), cubes="snout")
    elif coat == "highland":
        coat_ramp, face_ramp = WOOL, SNOUT_DARK
        curls = lambda p: skin(p) - 2.2 + (p.noise(0.9, seed=31) > 0.55) * 0.8   # tight curls
        sheet.shade(WOOL, break_up(curls, shift=1.8, scale=1.2, speckle=0.1))
        sheet.shade(WOOL, break_up(lambda p: tail(p) - 1.5, shift=0.6), cubes="tail")
        sheet.shade(SNOUT_DARK, break_up(lambda p: snout(p) - 1.0, shift=0.8, speckle=0.03), cubes="snout")
    else:
        coat_ramp, face_ramp = SKIN, SKIN
        sheet.shade(SKIN, break_up(skin, shift=0.9, speckle=0.04))
        sheet.shade(SKIN, break_up(tail, shift=0.6), cubes="tail")
        sheet.shade(SKIN, break_up(snout, shift=0.8, speckle=0.03), cubes="snout")
        if coat == "spotted":   # clumped dark patches over the body, head and legs; not the snout
            spot = lambda p: p.noise(3.0, seed=21)
            sheet.shade(DARK, break_up(lambda p: skin(p) - 1.6, shift=0.6, speckle=0.02),
                        where=lambda p: (spot(p) > 0.62) & ~is_(p, "snout") & ~is_(p, "tail"))
    # The hooves: the lowest row of each leg, brown horn; smooth, so only the front a shade lighter.
    sheet.shade(HOOF, lambda p: np.where(p.y < 1, 2 + (p.nz < -0.5), np.nan), cubes=legs)
    if form == "male":   # smooth ivory: no break_up, only the top lighter
        sheet.shade(TUSK, lambda p: 2.0 + (p.ny > 0.5), cubes=["tusk_right", "tusk_left"])
    sheet.feature("snout", "north", NOSE_YOUNG if young else NOSE, {"a": face_ramp})
    # the eyes one column in from the edges of the sow's face; at the edges of the piglet's, 6 wide
    eye_ramp = face_ramp if coat == "highland" else coat_ramp
    sheet.feature("skull", "north", LID if blink else EYE, {"a": eye_ramp}, at=(0 if young else 1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR_YOUNG if young else EAR, {"a": coat_ramp}, mirror=True)
    # The curl: the tail plane's middle row cut away on one side, so the rows read as a loop.
    sheet.clear(cubes="tail", where=lambda p: (p.fy == 1) & (p.x < 0))
    sheet.match_flush()                 # legs' top rows lie against the body: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
