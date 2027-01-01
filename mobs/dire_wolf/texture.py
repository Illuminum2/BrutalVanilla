"""The dire wolf's texture, painted by rules in model space (docs/mobs/texturing.md).

The main coat is white (note 4, the contributor's reference): an off-white coat shaded with cool
grey, no saddle and no dark tail tip; the black nose and the dark eyes stand out of it, and
the ears carry a faint warm tinge. Nobody knows the real animal's colour.

Ramps: badger_white (5 shades, 0 cool grey .. 4 warm off-white) for the coat, lynx_cream (5) for the
warm tinge on the ears' backs and the inner ears, lynx_dark (4) for the nose and eye lines,
goblin_eye (dark amber) for the eyes, crocodile_tooth and crocodile_tongue for the mouth that shows
when the jaw opens (warn, attack, howl). wolf_fur (note 3, grey-brown) is kept for a coat of the
variants step. Light from the top left: tops lighter, bottoms and backs darker, darker towards the
paws and where boxes meet; soft clumps, no scattered texels, different on the two flanks. The winter
coat's cape has a lower edge drawn by hand (CAPE_DEPTH).
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

WHITE = ramp("badger_white")
GREY_BROWN = ramp("wolf_fur")
BLACK = ramp("skunk_black")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")
TOOTH = ramp("crocodile_tooth")
TONGUE = ramp("crocodile_tongue")

GRAIN = 30   # the seed of the clumps, the one with the smallest plain patches
EARS = ["ear_right", "ear_left", "ear_tip_right", "ear_tip_left"]
LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
# Per coat: the coat's ramp, how much darker the cape over the back and how much lighter the muzzle, throat,
# belly and inner legs (in steps of a 5-shade ramp), the lightest-grey ramp and step of the old wolf's muzzle,
# and the shut eye's two steps (k: wolf_fur, warm on white and visible on black). The main coat is white; winter
# (note 1) the grizzled grey-brown of wolf_fur (note 3), thicker and greyer; dark a near-black coat for woodland.
COATS = {None: dict(fur=WHITE, cape=0.0, pale=0.0, old=(WHITE, 1.3), lid="w1 k4"),
         "winter": dict(fur=GREY_BROWN, cape=1.1, pale=1.0, old=(WHITE, 1.0), lid="w2 w1"),
         "dark": dict(fur=BLACK, cape=0.0, pale=0.6, old=(GREY_BROWN, 2.6), lid="k2 k1")}
# How far the cape hangs down each flank, texels, from the chest's front to the rump's end.
CAPE_DEPTH = {1: (2, 3, 4, 4, 3, 3, 2, 2, 3, 3, 2, 2, 1, 1, 2, 1, 1), -1: (3, 3, 4, 3, 3, 2, 2, 3, 3, 2, 1, 2, 2, 2, 1, 1, 1)}
# Per form: z of the muzzle's front face, the jaw's top (the throat below it on the head's front), the
# half the jaw's width (the mouth inside it) and the top of the back.
FORMS = {None: dict(front=-18, jaw_top=12, jaw_half=2, back=(15, 14)),
         "old": dict(front=-18, jaw_top=12, jaw_half=2, back=(15, 14)),
         "young": dict(front=-12, jaw_top=6, jaw_half=1, back=(9, 9))}

# Head front, 8 x 6 (the model's face grid): the dark amber eye on row 1 (y 15) at columns 1 and 6,
# a dark line at its inner corner; a soft grey brow over it.
EYE = """
    w2 w2
    e0 d1
"""
LID = """
    w2 w2
    {lid}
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
# The pup's ear front, 2 x 2: the warm inner ear under a white rim.
EAR_INNER_PUP = """
    w3 w3
    c2 c1
"""
# The old wolf's torn left ear, the 2 x 2 rows under its tip.
EAR_INNER_TORN = """
    c1 c2
    c2 w3
"""
# Ear front (the inner ear, 2 x 3, row 0 at the top): a white rim round the warm inner ear.
EAR_INNER = """
    w3 w3
    c2 c1
    w3 c2
"""


def clumped(rule, shift=0.5):
    """A rule in soft clumps: shifted by broad noise (up to shift / 2 a step each way), then rounded; never
    the ramp's darkest shade, on white a blue grey."""
    return lambda p: np.maximum(1, np.round((rule(p) if callable(rule) else rule) + shift * (p.noise(3.5, seed=0) - 0.5)))


def clumps(p):
    """The grizzle: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.2, seed=GRAIN)
    return 1.0 * (n > 0.57) - 1.0 * (n < 0.43)


def cape(p, back):
    """The darker cape: the back's tops, down each flank to its drawn depth, the neck's, head's and tail's tops."""
    chest, rump = back
    column = np.clip(p.z + 9, 0, 16).astype(int)
    depth = np.where(p.x > 0, np.array(CAPE_DEPTH[1])[column], np.array(CAPE_DEPTH[-1])[column]) * chest / 15
    torso = np.isin(p.cube, ["chest", "rump"]) & (p.y > np.where(p.cube == "rump", rump, chest) - depth) & (p.ny > -0.5) & (p.nz > -0.5)
    return torso | np.isin(p.cube, ["neck", "head", "tail", "tail_tip"]) & (p.face == "up")


def pale_area(p):
    """The muzzle and jaw, the throat, the belly and the legs' inner sides."""
    belly = np.isin(p.cube, ["chest", "rump", "neck", "head"]) & (p.ny < -0.5)
    throat = np.isin(p.cube, ["chest", "neck"]) & (p.nz < -0.5) & (np.abs(p.x) < 3)
    inner_legs = np.isin(p.cube, LEGS) & (np.abs(p.nx) > 0.5) & (np.sign(p.nx) != np.sign(p.x))
    return belly | throat | inner_legs | np.isin(p.cube, ["muzzle", "jaw"]) & (p.ny < 0.5)


def coat_rule(p, coat, back):
    """The coat everywhere, in steps of a 5-shade ramp: orientation, height, joints, cape and pale fur."""
    base = 2.6
    base += (p.ny > 0.5) * 0.3                       # tops
    base -= (p.ny < -0.5) * 1.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.6                       # backs
    base += np.maximum(p.y * 15 / back[0] - 10, -5) / 14   # lighter with height, greyer towards the paws
    base -= 0.4 * ((p.joint < 1) & (p.y > 2) & (p.cube != "neck") & (p.nz > -0.5))   # where boxes meet (not at the feet)
    base -= coat["cape"] * cape(p, back)
    base += coat["pale"] * pale_area(p)
    return base


def scars(p):
    """The old wolf's scars: a slanting line over the right side of the head and a short one aslant
    on the muzzle's top."""
    head = (p.cube == "head") & (p.nx > 0.5) & (np.abs((p.y - 15) + 0.8 * (p.z + 11)) < 0.5) & (p.z > -13.5) & (p.z < -9.5)
    muzzle = (p.cube == "muzzle") & (p.ny > 0.5) & (np.abs(p.x + p.z + 14) < 0.5) & (p.x > 0) & (p.x < 2)
    return head | muzzle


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
    c, f = COATS[coat], FORMS[form]
    fur = c["fur"]
    steps = (len(fur) - 1) / 4                       # the rules are written on a 5-step ramp
    rule = lambda p: coat_rule(p, c, f["back"]) * steps
    sheet.shade(fur, clumped(lambda p: rule(p) + clumps(p), shift=0.5 * steps))
    # The face carries the features' colours: its coat varies less, so it stays within 7 colours.
    sheet.shade(fur, clumped(lambda p: rule(p) + 0.5 * clumps(p), shift=0.4 * steps), cubes="head", faces="north")
    if form == "old":
        greyed, step = c["old"]
        sheet.shade(greyed, clumped(lambda p: step + (p.ny > 0.5) * 0.8 + 0.6 * clumps(p), shift=0.6), cubes=["muzzle", "jaw"])
    if coat is None:   # the warm tinge on the white ears
        sheet.shade(CREAM, clumped(lambda p: 2.6 + (p.ny > 0.5) * 0.6), where=ear_tinge)
    sheet.shade(DARK, 1, where=lambda p: nose_top(p, f["front"]))
    sheet.shade(TONGUE, 0, where=lambda p: mouth(p, f["jaw_top"], f["jaw_half"]))   # flat: a dark cavity, seen in a moment of the bite or the howl
    sheet.shade(TOOTH, 2, where=lambda p: teeth(p, f["jaw_top"], f["front"], f["jaw_half"]))   # flat: small white teeth
    if form == "old":
        sheet.shade(TONGUE, 2, where=scars)   # flat: thin pink lines of healed skin
    w = {"w": fur, "c": CREAM if coat is None else fur, "d": DARK, "e": EYE_RAMP, "k": GREY_BROWN}
    sheet.feature("ear_right", "north", EAR_INNER_PUP if form == "young" else EAR_INNER, w, mirror=form != "old")
    if form == "old":
        sheet.feature("ear_left", "north", EAR_INNER_TORN, w)
    eye = LID.format(lid=c["lid"]) if blink else PUP_EYE if form == "young" else EYE_BRIGHT if coat == "dark" else EYE
    sheet.feature("head", "north", eye, w, at=(0 if form == "young" else 1, 0), mirror=True)
    sheet.feature("muzzle", "north", NOSE if form != "young" else NOSE_PUP, w)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
