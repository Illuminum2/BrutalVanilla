"""The reindeer's texture, painted by rules in model space (docs/texturing.md).

Ramps, all existing: marmot_fur (its steps 1-6) for the grey-brown coat, badger_white (1-3) for the
pale neck mane, belly, rump patch, tail and the band above the hooves, boar_bristle (0-1) for the
hooves, eyes and nostrils and (4-5) for the antlers' brown-grey, boar_tusk (1-2) for the antler tips.
The summer and autumn bull: grey-brown body, darker legs and face, the pale neck with the long pale
mane on the throat, a white belly and rump patch around the short tail, a pale band just above the
dark hooves. Tops lighter, bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("marmot_fur")[1:7]
WINTER = ramp("marmot_fur")[2:8]   # the paler winter coat, a step up the same ramp
PALE = ramp("badger_white")[1:4]
DARK = ramp("boar_bristle")[:2]
ANTLER = ramp("boar_bristle")[4:6]
BONE = ramp("boar_tusk")[1:3]

HOOF_TOP = 1.6
BAND_TOP = 3.0   # the pale band above the hooves

# Skull side (east face; the front is the right-hand column), at (4, 1): the eye 2 wide, dark with a
# lighter back corner; the blink closes it with coat.
EYE = """
    d1 d0 ..
"""
SHUT = """
    c1 c1 ..
"""
# Muzzle front, 6 x 5: the furred muzzle, only the nostrils dark, the pale lip and chin below.
NOSE = """
    .. .. .. .. .. ..
    .. .. .. .. .. ..
    d1 d0 .. .. d0 d1
    .. .. .. .. .. ..
    p0 p1 p1 p1 p1 p0
"""
# The calf's muzzle front, 4 x 4.
CALF_NOSE = """
    .. .. .. ..
    d1 d0 d0 d1
    .. .. .. ..
    p0 p1 p1 p0
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat_rule(p, lift=0.0):
    """Grey-brown fur: darker towards the belly, down the legs and on the face; the neck lighter."""
    base = 2.8 + lift + light(p) + np.clip((p.y - 15) / 8, -0.7, 0.7)
    leg = starts(p, "front_leg", "hind_leg")
    base -= leg * np.clip((11 - p.y) / 7, 0, 1) * 1.4              # dark legs
    base = np.where(leg & (p.y < 10), np.clip(base, 0.4, 2.2), base)   # few steps on the legs: 7 colours a face at most
    base -= starts(p, "skull", "muzzle") * 0.7
    base += starts(p, "neck") * 1.6
    return np.clip(base, 0.4, 5.0)


def belly(p):
    """The white belly under chest and rump."""
    under = (p.ny < -0.5) & (np.abs(p.x) < 3)
    return np.where(under, 1.0 - (p.joint < 1) * 0.6, np.nan)


def mane(p, reach=2, low=13):
    """The long pale mane on the neck's throat face and the `reach` columns of its sides next to it,
    running on down the chest's front as a bib to y `low`."""
    throat = (p.face == "north") & starts(p, "neck")
    side = ((p.face == "east") & (p.fx >= p.fw - reach)) | ((p.face == "west") & (p.fx < reach))
    bib = (p.face == "north") & starts(p, "chest") & (np.abs(p.x) < 3) & (p.y > low)
    return np.where(throat | side & starts(p, "neck") | bib, 1.8 + light(p) * 0.6, np.nan)


def rump_patch(p):
    """The white patch on the rump's back around the tail."""
    rear = (p.nz > 0.5) & (p.y > 12)
    inside = rear & (np.abs(p.x) < 3.2) & starts(p, "rump")
    return np.where(inside, 1.0 + (p.y > 15) * 0.6 - (p.joint < 1) * 0.6, np.nan)


def tail(p):
    """White underneath and behind, the coat's brown on top."""
    return np.where(p.ny > 0.5, np.nan, 1.2 + light(p) * 0.4)


def band(p):
    """The pale band just above the hoof."""
    return np.where((p.y >= HOOF_TOP) & (p.y < BAND_TOP), 1.5 + (p.nz > 0.5) * -0.6, np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.8 + light(p) * 0.5, np.nan)


def tip_share(p):
    """Along an antler segment (a 1x1 column built upwards): 0 at its tip, 1 at its base."""
    return np.where(p.face == "up", 0.0, np.where(p.face == "down", 1.0, (p.fy + 0.5) / p.fh))


def antler(p):
    """Brown-grey bone, darker at the skull and along the beams."""
    return np.clip(1.6 + light(p) * 0.5 - tip_share(p) * 0.8 - starts(p, "beam_1") * 0.4, 0.0, 1.0)


def antler_tip(p):
    """The polished tips of the tines: pale bone on the outer third."""
    end = ~starts(p, "beam_1") & ~starts(p, "beam_2") & (tip_share(p) < 0.34)
    return np.where(end, 1.4 + light(p) * 0.5 - tip_share(p) * 2, np.nan)


def ear(p):
    """Coat outside, a paler inside on the front face."""
    front = (p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0)
    return np.where(front, 0.6, np.nan)


# Per form and coat: the mane's reach up the neck's sides (columns from the throat; 0: none) and
# how far down the chest its bib runs. The bull's mane; the cow's neck only pale in winter; the
# winter mane longer and whiter, further up the neck and lower on the chest. The calf is plain
# brown: no mane, rump patch or pale band (it keeps the paler belly).
MANE = {(None, None): (2, 13), (None, "winter"): (3, 11), ("female", None): (0, 0), ("female", "winter"): (2, 13),
        ("young", None): (0, 0), ("young", "winter"): (0, 0)}


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur = WINTER if coat == "winter" else COAT
    young = form == "young"
    sheet.shade(fur, break_up(lambda p: coat_rule(p, 0.3 * young), shift=1.2 if coat else 1.0, scale=3, speckle=0.04))
    sheet.shade(PALE, break_up(belly, shift=0.4, speckle=0.03), cubes=["chest", "rump"])
    reach, low = MANE[form, coat]
    if reach:
        sheet.shade(PALE, break_up(lambda p: mane(p, reach, low), shift=0.8, scale=2, speckle=0.04), cubes=["neck", "chest"])
    if not young:
        sheet.shade(PALE, break_up(rump_patch, shift=0.6, speckle=0.03), cubes="rump")
    sheet.shade(PALE, break_up(tail, shift=0.5, speckle=0.0), cubes="tail")
    legs = pick("front_leg", "hind_leg")
    if not young:
        sheet.shade(PALE, band, cubes=legs)   # one row: uniform, so the leg keeps to 7 colours a face
    sheet.shade(DARK, break_up(hoof, shift=0.4, speckle=0.0), cubes=legs)
    antlers = pick("beam", "brow", "bez", "back", "crown")
    sheet.shade(ANTLER, break_up(antler, shift=0.5, speckle=0.03), cubes=antlers)
    sheet.shade(BONE, break_up(antler_tip, shift=0.3, speckle=0.0), cubes=antlers)
    sheet.shade(PALE, ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", CALF_NOSE if young else NOSE, {"d": DARK, "p": PALE})
    # The eye a texel behind the skull's front, two texels on the calf's shorter skull.
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "c": fur}, at=(3 if young else 4, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
