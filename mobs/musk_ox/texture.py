"""The musk ox's texture, painted by rules in model space (docs/texturing.md).

Ramps: boar_bristle (7 shades, 0 near-black brown .. 6 mid brown) for the coat, the paler saddle,
the muzzle, eyes, nose and hooves; boar_tusk (4 shades of cream) for the boss, the horns with their tips and the
pale stockings below the skirt. Light from the top left; tops lighter, bottoms and backs darker;
darker towards the belly; one shade darker where boxes meet. The head is a shade darker than the
body, the saddle across the middle of the back two shades lighter, as on the real animal.
The skirt and the throat hair hang in strands of their own shade, with a ragged lower edge.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("boar_bristle")
CREAM = ramp("boar_tusk")

HEAD = ("skull", "muzzle")
HORNS = ("horn_right", "horn_left")
TIPS = ("horn_tip_right", "horn_tip_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
PLANES = ("skirt_right", "skirt_left", "beard")
STOCKING = 4    # the legs are cream below this height, under the skirt
HOOF = 1        # the lowest row is hoof
SADDLE = (-1, 9, 17)   # the saddle's middle (z), half its length and its lowest edge (y)

# Skull front, from the model stage's face grid: the eye in columns 0 and 7 at y 14, a lighter
# brow row above it so it reads on the dark face; shut, the lid in the brow's shade.
EYE = """
    b4 b4
    b0 b2
"""
SHUT = """
    b4 b4
    b3 b3
"""
# Muzzle front, 6 x 5: the dark nose pad with the nostrils on row 2 (y 11), the mouth on the lowest row.
NOSE = """
    .. b1 b1 b1 b1 ..
    .. b0 b1 b1 b0 ..
    .. .. b1 b1 .. ..
    .. .. .. .. .. ..
    .. .. b1 b1 .. ..
"""


def coat(p):
    """The coat everywhere: orientation, height, the darker head, the saddle, joints."""
    base = 2.6
    base += (p.ny > 0.5) * 0.5                       # tops
    base -= (p.ny < -0.5) * 2.0                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4               # sides
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 14) / 8                           # lighter up the back, darker to the belly
    base -= np.isin(p.cube, HEAD) * 0.6
    middle, half, low = SADDLE
    along = np.clip(1 - np.abs(p.z - middle) / half, 0, 1)
    base += along * np.clip(p.y - low, 0, 2) * 1.1   # the saddle, fading at its ends and down the flanks
    base -= p.joint < 1                              # occlusion where boxes meet
    return np.clip(base, 0.6, 5.6)                   # inside the ramp, so break_up still varies it


def muzzle(p):
    """The muzzle paler than the face, the nose pad comes on top from NOSE."""
    return np.where(p.cube == "muzzle", 3.6 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) * 1.5, np.nan)


def strands(p, seed):
    """A shade per column of a hanging plane, the same down its length: strands of hair."""
    along = np.where(p.cube == "beard", p.x, p.z)
    column = np.floor(along).astype(int) + 100
    return ((column * 7919 + seed * 104729) % 5 - 2) * 0.35


def hair(p):
    """The hanging planes: darker roots, a shade per strand, a little lighter at the tips."""
    down = p.fy / np.maximum(p.fh - 1, 1)            # 0 at the root, 1 at the lowest row
    seed = np.where(p.x < 0, 3, 7)
    base = 1.8 + down * 1.0 + strands(p, seed) - (p.cube == "beard") * 0.5
    return np.clip(base, 0.6, 4.6)


def ragged(p):
    """The planes' lowest rows thinned, other holes on each plane."""
    up = p.fh - 1 - p.fy                             # 0 on the plane's lowest row
    return (up == 0) & (p.noise(0.7, 7) < 0.45) | (up == 1) & (p.noise(0.7, 8) < 0.2)


def stocking(p):
    """The pale lower legs below the skirt, the hoof under them."""
    cream = 2.2 + (p.ny > 0.5) * 0.6 - (p.nz > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.3 + (p.y - 2) / 4
    return np.where((p.y < STOCKING) & (p.y >= HOOF), np.clip(cream, 0.6, 3.4), np.nan)


def hoof(p):
    return np.where(p.y < HOOF, 0.8 + (p.ny > 0.5), np.nan)


def horn(p):
    """The boss dull, the horns and their tips smoother and lighter on top (note 2: the tips in the horns' colour)."""
    boss = p.cube == "boss"
    return np.where(boss, 1.8, 2.4) + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 0.8 - (p.nz > 0.5) * 0.5


def eye_side(p):
    """The eye's texels on each side face of the skull, in its front column, on the eye's row (y 14)."""
    skull_front = -20
    return np.where((np.abs(p.nx) > 0.5) & (p.z < skull_front + 1) & (np.floor(p.y) == 14), 0.0, np.nan)


def paint(model, blink=False):
    """Paint the texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(COAT, break_up(coat, shift=0.8, scale=4, speckle=0.03))
    sheet.shade(COAT, break_up(muzzle, shift=0.5, speckle=0.02), cubes="muzzle")
    sheet.shade(COAT, break_up(hair, shift=0.3, scale=4, speckle=0.0), cubes=list(PLANES))
    sheet.shade(CREAM, break_up(stocking, shift=0.5, speckle=0.03), cubes=list(LEGS))
    sheet.shade(COAT, hoof, cubes=list(LEGS))          # small and dark: a step on top is enough
    sheet.shade(CREAM, break_up(horn, shift=0.4, speckle=0.02), cubes=["boss", *HORNS, *TIPS])
    sheet.feature("muzzle", "north", NOSE, {"b": COAT})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"b": COAT}, at=(0, 1), mirror=True)
    if not blink:
        sheet.shade(COAT, eye_side, cubes="skull")
    sheet.clear(cubes=list(PLANES), where=ragged)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
