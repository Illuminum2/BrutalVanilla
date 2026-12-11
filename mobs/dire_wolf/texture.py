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
GREY_BROWN = ramp("wolf_fur")
BLACK = ramp("skunk_black")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
TOOTH = ramp("crocodile_tooth")
TONGUE = ramp("crocodile_tongue")

EARS = ["ear_right", "ear_left"]
# Per coat: the coat's ramp and its darker saddle over the back (in steps of a 5-shade ramp). The main
# coat is white; winter (note 1) the grizzled grey-brown of wolf_fur (note 3) with a darker back,
# thicker and greyer; dark a near-black coat (skunk_black) for woodland.
COATS = {None: (WHITE, 0.0), "winter": (GREY_BROWN, 1.2), "dark": (BLACK, 0.0)}
# Per form: z of the muzzle's front face, the jaw's top (the throat below it on the head's front), the
# half the jaw's width (the mouth inside it) and the top of the back (the saddle above it).
FORMS = {None: dict(front=-18, jaw_top=12, jaw_half=2, back=12.5),
         "old": dict(front=-18, jaw_top=12, jaw_half=2, back=12.5),
         "young": dict(front=-12, jaw_top=6, jaw_half=1, back=7.5)}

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
# The pup's muzzle front, 4 x 2: the nose takes most of it.
NOSE_PUP = """
    w3 d0 d0 w3
    w2 d1 d1 w2
"""
# On the dark coat the eye is the bright amber, so it reads against the black.
EYE_BRIGHT = """
    w2 w2
    e1 d1
"""
# The pup's eyes on its 6-wide face (notes 8, 9): at the outer columns 0 and 5, the amber outside and
# the dark line inside it, two texels of coat between the eyes.
PUP_EYE = """
    w2 w2
    e0 d1
"""
PUP_LID = """
    w2 w2
    w1 d1
"""
# The pup's ear front, 2 x 2: the warm inner ear under a white rim (its outer top corner is cleared:
# a round ear).
EAR_INNER_PUP = """
    w3 w3
    c2 c1
"""
# Ear front (the inner ear, 2 x 3, row 0 at the top): a white rim round the warm inner ear.
EAR_INNER = """
    w3 w3
    c2 c1
    w3 c2
"""


def coat_rule(p, saddle=0.0, back=12.5, grey_muzzle=False):
    """The coat everywhere, in steps of a 5-shade ramp: orientation, height, joints; a darker saddle on
    the back where the coat has one; the old wolf's muzzle greyer."""
    base = 2.8
    base += (p.ny > 0.5) * 0.5                       # tops (kept under 4, the ramp's end, so they vary)
    base -= (p.ny < -0.5) * 1.3                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides a little down
    base -= (p.nz > 0.5) * 0.6                       # backs
    base += (p.y - 10) / 12                          # lighter with height, greyer towards the paws
    base -= (p.joint < 1) & (p.y > 2)                # occlusion where boxes meet (not at the feet)
    base += 0.6 * (p.noise(4.0, seed=5) - 0.5)       # soft clumps of the long coat
    on_back = np.isin(p.cube, ["chest", "rump", "tail"]) & (p.y > back) | (p.cube == "head") & (p.ny > 0.5)
    base -= saddle * on_back
    if grey_muzzle:
        base -= 1.2 * np.isin(p.cube, ["muzzle", "jaw"])
    return base


def scars(p):
    """The old wolf's scars: a slanting line over the right side of the head and one across the
    muzzle's top."""
    head = (p.cube == "head") & (p.nx > 0.5) & (np.abs((p.y - 15) + 0.8 * (p.z + 11)) < 0.5) & (p.z > -13.5) & (p.z < -8.5)
    muzzle = (p.cube == "muzzle") & (p.ny > 0.5) & (np.abs(p.x - 1.5) < 0.5) & (p.z > -17) & (p.z < -14.5)
    return head | muzzle


def torn(p):
    """The old wolf's torn ear: the left ear's outer top corner gone."""
    return (p.cube == "ear_left") & (p.y > 19) & (p.x < -3)


def round_ears(p):
    """The pup's round ears: the outer top corner of each left out."""
    return np.isin(p.cube, EARS) & (p.y > 12) & (np.abs(p.x) > 2)


def ear_tinge(p):
    """The warm tinge on the ears' backs, sides and tops."""
    return np.isin(p.cube, EARS) & (p.nz > -0.5)


def nose_top(p, front):
    """The nose pad wraps onto the muzzle's top, its front row."""
    return (p.cube == "muzzle") & (p.ny > 0.5) & (p.z < front + 1) & (np.abs(p.x) < 2)


def mouth(p, jaw_top, jaw_half=2):
    """Inside the mouth, seen only when the jaw opens: the muzzle's underside and the jaw's top, and
    the throat behind the jaw on the head's front."""
    roof = (p.cube == "muzzle") & (p.ny < -0.5) & (np.abs(p.x) < jaw_half)
    floor = (p.cube == "jaw") & (p.ny > 0.5)
    throat = (p.cube == "head") & (p.nz < -0.5) & (p.y < jaw_top) & (np.abs(p.x) < jaw_half)
    return roof | floor | throat


def teeth(p, jaw_top, front, jaw_half=2):
    """The fangs at the front corners and the side teeth along the edges of the mouth (the pup's
    narrow jaw has only the fangs at the front)."""
    inside = mouth(p, jaw_top, jaw_half) & (p.cube != "head")
    return inside & (np.abs(p.x) > 0.5) & (p.z < front + 3)


def paint(model, blink=False, form=None, coat=None):
    """Paint the texture of a form (None: the adult) in a coat (None: the white main coat); with
    blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    fur, saddle = COATS[coat]
    f = FORMS[form]
    n = len(fur) - 1
    rule = lambda p: coat_rule(p, saddle, f["back"], grey_muzzle=form == "old") * n / 4   # 0 .. 4 onto the ramp
    sheet.shade(fur, break_up(rule, shift=1.0 * n / 4))
    # The face carries the features' colours: its coat varies less, so it stays within 7 colours.
    sheet.shade(fur, break_up(rule, shift=0.6 * n / 4, speckle=0.0), cubes="head", faces="north")
    if coat is None:   # the warm tinge on the white ears
        sheet.shade(CREAM, break_up(lambda p: 2.6 + (p.ny > 0.5) * 0.6, shift=0.5, speckle=0.0), where=ear_tinge)
    sheet.shade(DARK, 1, where=lambda p: nose_top(p, f["front"]))
    sheet.shade(TONGUE, 0, where=lambda p: mouth(p, f["jaw_top"], f["jaw_half"]))   # flat: a dark cavity, seen in a moment of the bite or the howl
    sheet.shade(TOOTH, 2, where=lambda p: teeth(p, f["jaw_top"], f["front"], f["jaw_half"]))   # flat: small white teeth
    if form == "old":
        sheet.shade(TONGUE, 2, where=scars)   # flat: thin pink lines of healed skin
    w = {"w": fur, "c": CREAM if coat is None else fur, "d": DARK, "e": EYE_RAMP}
    if coat is not None:   # the templates' steps of the white ramp, onto the coat's
        w = {**w, "w": fur}
    sheet.feature("ear_right", "north", EAR_INNER if form != "young" else EAR_INNER_PUP, w, mirror=True)
    if form == "young":
        sheet.feature("head", "north", PUP_LID if blink else PUP_EYE, w, at=(0, 0), mirror=True)
    else:
        sheet.feature("head", "north", LID if blink else (EYE if coat != "dark" else EYE_BRIGHT), w, at=(1, 0), mirror=True)
    sheet.feature("muzzle", "north", NOSE if form != "young" else NOSE_PUP, w)
    if form == "old":
        sheet.clear(where=torn)
    if form == "young":
        sheet.clear(where=round_ears)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
