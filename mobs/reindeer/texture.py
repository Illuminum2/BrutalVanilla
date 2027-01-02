"""The reindeer's texture, painted by rules in model space (docs/texturing.md).

Ramps, all existing: marmot_fur (its steps 1-6) for the grey-brown coat, badger_white (1-3) for the
pale neck mane, belly, rump patch, tail and the band above the hooves, boar_bristle (0-1) for the
hooves, eyes and nostrils and (4-5) for the antlers' brown-grey, boar_tusk (1-2) for the antler tips.
The summer and autumn bull: grey-brown body, darker legs and face, the pale neck with the long pale
mane along its underside, a white belly and rump patch around the short tail, a pale band just above the
dark hooves. Tops lighter, bottoms and backs darker. The coat lies in calm clumps of three neighbouring tones
that run on across the seams.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

COAT = ramp("marmot_fur")[1:7]
WINTER = ramp("marmot_fur")[2:8]   # the paler winter coat, a step up the same ramp
PALE = ramp("badger_white")[1:4]
DARK = ramp("boar_bristle")[:2]
ANTLER = ramp("boar_bristle")[4:6]
BONE = ramp("boar_tusk")[1:3]

SPREAD = 0.9     # how far the clumps stray from the coat's own tone
HOOF_TOP = 1.6
BAND_TOP = 3.0   # the pale band above the hooves

# Skull side (east face; the front is the right-hand column), at (4, 1): the eye 2 wide, dark with a
# lighter back corner; the blink closes it with a lid a step darker than the coat round it.
EYE = """
    d1 d0 ..
"""
SHUT = """
    {lid} {lid} ..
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
    """Orientation, for every part."""
    return (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (p.nz > 0.5) * 0.4


def clumps(rule, spread=0.65, scale=1.7, seed=0):
    """A rule for Sheet.shade that paints `rule` in calm clumps: about half of the texels at its own step, the rest a
    step lighter or darker in patches some texels across, uneven and without single dots."""
    def clumped(p):
        value = np.asarray(rule(p), dtype=np.float64)
        return np.floor(value + 0.5 + np.clip((p.noise(scale, seed) - 0.5) / 0.17 * spread, -1, 1))
    return clumped


def coat_rule(p, lift=0.0, pale_neck=1.0):
    """Grey-brown fur: darker towards the belly, down the legs and on the face; the neck lighter."""
    base = 2.8 + lift + light(p) + np.clip((p.y - 15) / 10, -0.5, 0.5)
    base -= starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin") * np.clip((10 - p.y) / 7, 0, 1) * 1.2   # dark legs
    base -= starts(p, "skull", "muzzle") * 0.6
    base += starts(p, "neck") * pale_neck
    return np.clip(base, 0.7, 4.6)


def belly(p):
    """The white belly under chest and rump, with a ragged edge."""
    under = (p.ny < -0.5) & (np.abs(p.x) < 2.4 + 1.6 * (p.noise(1.7, 7) - 0.5))
    return np.where(under, 0.9, np.nan)


def mane(p, reach):
    """The long pale mane: the neck's underside and the `reach` rows of its sides next to it, with a ragged upper
    edge; nothing on the chest, which the neck moves over."""
    side = (np.abs(p.nx) > 0.5) & (p.fh - p.fy <= reach + 2.2 * (p.noise(1.7, 9) - 0.5))
    return np.where((p.ny < -0.5) | (p.nz < -0.5) | side, 1.5 - (p.ny < -0.5) * 0.5, np.nan)


def rump_patch(p):
    """The white patch on the rump's back around the tail."""
    inside = (p.nz > 0.5) & (p.y > 12.6 + 1.2 * (p.noise(1.7, 11) - 0.5)) & (np.abs(p.x) < 3)
    return np.where(inside, 1.2, np.nan)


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
    end = ~starts(p, "beam_1") & ~starts(p, "beam_2") & (tip_share(p) < np.where(starts(p, "brow"), 0.2, 0.34))
    return np.where(end, 1.4 + light(p) * 0.5 - tip_share(p) * 2, np.nan)


def ear(p):
    """Coat outside, a paler inside on the front face."""
    front = (p.nz < -0.5) & (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 0)
    return np.where(front, 0.6, np.nan)


# Per form and coat: how far up the neck's sides the mane reaches (rows from the throat; 0: none). The bull's mane; the
# cow's neck only pale in winter; the winter mane longer and whiter, further up the neck. The calf is plain brown: no
# mane, rump patch or pale band (it keeps the paler belly).
MANE = {(None, None): 4, (None, "winter"): 6, ("female", None): 0, ("female", "winter"): 3,
        ("young", None): 0, ("young", "winter"): 0}


def paint(model, blink=False, form=None, coat=None):
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    fur = WINTER if coat == "winter" else COAT
    young = form == "young"
    sheet.shade(fur, clumps(lambda p: coat_rule(p, 0.3 * young, 0.3 if young else 1.0), spread=SPREAD))
    sheet.shade(PALE, clumps(belly, spread=0.9), cubes=["chest", "rump"])
    reach = MANE[form, coat]
    if reach:
        sheet.shade(PALE, clumps(lambda p: mane(p, reach), spread=1.3), cubes="neck")
    if not young:
        sheet.shade(PALE, clumps(rump_patch, spread=0.6), cubes="rump")
        sheet.shade(PALE, clumps(tail, spread=0.5), cubes="tail")
    legs = pick("front_shin", "hind_shin")
    if not young:
        sheet.shade(PALE, band, cubes=legs)   # one row: uniform, so the leg keeps to 7 colours a face
    sheet.shade(DARK, clumps(hoof, spread=0.4), cubes=legs)
    antlers = pick("beam", "brow", "bez", "crown")
    sheet.shade(ANTLER, clumps(antler, spread=0.5), cubes=antlers)
    sheet.shade(BONE, clumps(antler_tip, spread=0.3), cubes=antlers)
    sheet.shade(PALE, ear, cubes=pick("ear"))
    sheet.feature("muzzle", "north", CALF_NOSE if young else NOSE, {"d": DARK, "p": PALE})
    # The eye a texel behind the skull's front, two texels on the calf's shorter skull.
    sheet.feature("skull", "east", SHUT.format(lid="c1") if blink else EYE, {"d": DARK, "c": fur}, at=(3 if young else 4, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
