"""The wild boar's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: boar_bristle (7 shades, 0 dark .. 6 light) for the coat, boar_snout (5 shades)
for the skin of the nose (the snout behind it is haired), boar_tusk (4 shades) for the tusks. Light from the top left;
tops lighter, bottoms and backs darker; darker towards the belly and the legs, the
lower legs nearly black as on the animal; one shade darker where boxes meet; clumped
noise for the bristles, different on the two sides. The crest of the mane has the back's own
shades; the bristles on it are darker with grizzled clumps and run out before it does.

The coat winter is a texture of its own in every model: darker, its ridge a row taller (the
plane ridge_winter). The form old has a grizzled snout: its coat paler on the
snout and the lower face. The form female has the same coat on her own boxes: no tusks, the
eyes at the edges of her narrower face, and a nose disc of three rows on her lower snout.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

BRISTLE = ramp("boar_bristle")
SNOUT = ramp("boar_snout")
TUSK = ramp("boar_tusk")

# Skull front, from the model stage's grid: eyes at row 1 (y 9), columns 1 and 6.
EYE = """
    a0
"""
LID = """
    a2
"""
LID_WINTER = """
    a1
"""
# Snout front, 4 x 4: the flat nose disc, two nostrils on the second row, darker lip below.
NOSE = """
    c3 c3 c3 c3
    c0 c2 c2 c0
    c2 c2 c2 c2
    c1 c1 c1 c1
"""
# The sow's snout front, 4 x 3: the same disc on her lower snout, without the pale top row.
NOSE_SOW = """
    c0 c2 c2 c0
    c2 c2 c2 c2
    c1 c1 c1 c1
"""
# Inner ear (front face of each ear, 2 x 3): darker towards the opening.
EAR = """
    a3 a2
    a1 a1
    a1 a2
"""


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


SEED = 119     # of the clumps: chosen so that no patch of one colour grows large


def clumps(p, size=2.4, seed=None):
    """-1, 0 or 1 per texel: calm clumps of 2 to 6 texels with uneven edges, running on from box to box."""
    seed = SEED if seed is None else seed
    at = np.stack([p.x, p.y, p.z]) / size
    cell, best, tone = np.floor(at), np.full(len(p), np.inf), np.zeros(len(p))
    for step in np.ndindex(3, 3, 3):
        near = cell + np.array(step)[:, None] - 1
        place = near + np.stack([hash_noise(seed + axis, *near) for axis in range(3)])
        distance = ((at - place) ** 2).sum(axis=0)
        closer = distance < best
        best = np.where(closer, distance, best)
        tone = np.where(closer, np.floor(hash_noise(seed + 3, *near) * 3) - 1, tone)
    return tone


def clumped(rule, low=1, top=5):
    """The rule's shade, with clumps a shade lighter and darker in it."""
    return lambda p: np.clip(np.round(rule(p)), low, top) + clumps(p)


def bristles(p):
    """The bristles everywhere: orientation, height, joints."""
    base = 3.5
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4               # sides a little down
    base -= (p.nz > 0.5) * 1.0                       # backs
    base += (p.y - 10) / 8                           # lighter along the back, darker to the belly
    legs = is_(p, "leg")
    base -= legs * ((6 - p.y) / 6 * 2.2 - 0.4)       # legs darken downwards, the trotters nearly black
    plain = is_(p, "neck") | (legs & (p.y > 5)) | (p.ny > 0.5)
    base -= (p.joint < 1) & ~plain                   # occlusion where boxes meet, not on the legs' top rows nor the back
    base += is_(p, "skull") * (p.ny < 0.5) * 0.3     # the face a touch paler than the flanks
    return base


def ridge(p):
    """The bristles along the withers: darker than the back, clumps of them with light tips."""
    return 2.2 + (p.noise(1.5, seed=9) > 0.55) * 1.2


def tail(p):
    """A thin dark tail, its tassel at the end darkest."""
    up = p.fh - 1 - p.fy
    return 2.5 - (up <= 1) * 1.5


def snout(p):
    """The naked skin behind the nose disc."""
    return 2.5 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5


def tusk(p):
    # Smooth ivory: no break_up, only top lighter and the root darker.
    return 2.0 + (p.ny > 0.5) - (p.y < 8) * 1.0


def winter(p):
    """Longer, darker winter coat: the whole coat 0.7 of a shade darker."""
    return bristles(p) - 0.7


def muzzle(p):
    """The snout is haired up to the nose disc: skin on its front texel only."""
    return p.z < p.z.min() + 1


def grizzled(p):
    """The old boar's grey face: the coat a shade or two paler over the snout and the cheeks behind it."""
    return bristles(p) + is_(p, "snout") * 1.0 + 1.0


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BRISTLE, clumped(winter if coat == "winter" else bristles))
    sow = form == "female"
    sheet.shade(BRISTLE, break_up(ridge, shift=1.0), cubes="ridge_winter")
    sheet.shade(BRISTLE, break_up(2.0 if coat == "winter" else ridge, shift=1.0), cubes="ridge")   # winter: its top row is ridge_winter
    sheet.shade(BRISTLE, break_up(tail, shift=1.0), cubes="tail")
    if form == "old":
        sheet.shade(BRISTLE, clumped(grizzled), where=lambda p: is_(p, "snout") | (is_(p, "skull") & (p.y < 8.5) & (p.z < -9)))
    sheet.shade(SNOUT, break_up(snout, shift=0.8, speckle=0.03), cubes="snout", where=muzzle)
    if not sow:
        sheet.shade(TUSK, tusk, cubes=["tusk_right", "tusk_left"] + (["tusk_tip_right", "tusk_tip_left"] if form == "old" else []))
    sheet.feature("snout", "north", NOSE_SOW if sow else NOSE, {"c": SNOUT})
    # the eyes one column in from the edges of the boar's face; at the edges of the sow's, which is 6 wide
    sheet.feature("skull", "north", (LID_WINTER if coat == "winter" else LID) if blink else EYE, {"a": BRISTLE}, at=(0 if sow else 1, 1), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": BRISTLE}, mirror=True)
    # The bristles stand uneven: gaps in their top row, wider in the longer winter ones.
    top, gaps = ("ridge_winter", (0, 4, 5)) if coat == "winter" else ("ridge", (0, 5) if not sow else (0,))
    sheet.clear(cubes=top, where=lambda p: (p.fy < 1) & np.isin(np.floor(p.z.max() - p.z), gaps))
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
