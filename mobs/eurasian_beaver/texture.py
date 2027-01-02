"""The beaver's texture, painted by rules on the model (docs/mobs/texturing.md).

Ramps: bear_fur for the coat, panda_brown for the tail, feet, nose and eyes,
bear_muzzle for the snout and the teeth.
Tops are lighter, undersides darker. Nothing is one flat colour.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("panda_brown")
MUZZLE = ramp("bear_muzzle")

# Snout front, 4 x 2: the nose in the middle of the top row.
NOSE = """
    .. b0 b0 ..
    .. b1 b1 ..
"""
# Two teeth: the left one a shade lighter, so they read as two.
TEETH = """
    c3 c2
"""
# The tail's top and bottom from its root back, 6 x 6: scales a shade apart.
TAIL = np.array([[int(shade) for shade in row] for row in ("112211", "211221", "221122", "122112", "112211", "211221")])


def coat(p):
    """The shade falls from the back to the belly."""
    base = 2.5 + (p.y - 5) / 4                  # darker towards the belly
    base += (p.ny > 0.5) * 0.7     # tops
    base -= (p.ny < -0.5) * 1.2                 # undersides
    base -= (p.nz > 0.5) * 0.4                  # the back end
    base -= np.char.startswith(p.cube, "ear") * 1.6          # small dark ears
    return np.clip(base, 1.0, 4.4)


def clumped(rule, scale=1.6, seed=5, share=0.32):
    """The rule in calm clumps of fur two to six texels across: on every face a shade lighter on `share` of its
    texels, a shade darker on as many, no dither; the rule's own steps get a wavy border."""
    def painted(p):
        value, clump = rule(p) + np.zeros(len(p.x)), p.noise(scale, seed)
        value = np.floor(value + 0.5 + 0.8 * (p.noise(2.5, seed + 9) - 0.5))
        for cube, face in set(zip(p.cube, p.face)):
            on = (p.cube == cube) & (p.face == face)
            low, high = np.quantile(clump[on], [share, 1 - share])
            value[on] += (clump[on] > high) * 1.0 - (clump[on] < low)
        return value
    return painted


def eyes(p):
    """1 on the eyes: the front corner texels of the skull at y 5, wrapped one texel onto each side; 2 on the
    lighter fur round them; 0 elsewhere."""
    y, z = np.floor(p.y), np.floor(p.z)
    front = (p.cube == "skull") & (p.nz < -0.5)
    side = (p.cube == "skull") & (np.abs(p.nx) > 0.5)
    eye = (y == 5) & ((front & (np.abs(p.x) > 2)) | (side & (z == -7)))
    ring = (front & (np.abs(p.x) > 1) & (y >= 5)) | (side & (z <= -6) & (y >= 5)) | (side & (z == -7) & (y == 4))
    return np.where(eye, 1, np.where(ring, 2, 0))


def on_eyes(shade, part):
    """The rule that paints one part of eyes() in one shade."""
    return lambda p: np.where(eyes(p) == part, shade, np.nan)


def snout(p):
    return 1.6 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.4


def feet(p):
    """The lowest row of each leg and the soles: dark skin."""
    return np.where(p.y < 1, 1.5 - (p.ny < -0.5) * 0.5, np.nan)


def scales(p):
    """The tail: dark bare skin with scales; its edges one plain dark shade."""
    row = np.clip(np.floor(p.z).astype(int) - 3, 0, 5)
    col = np.clip(np.floor(p.x).astype(int) + 3, 0, 5)
    return np.where(np.abs(p.ny) > 0.5, TAIL[row, col], 1)


def dark_coat(p):
    """The dark coat: the same shading, squeezed into the darkest shades of panda_brown."""
    return np.clip(0.4 + (coat(p) - 1.0) / 3.4 * 1.8, 0, 1.8)


def paint(model, blink=False, coat_name=None):
    """Paint the texture; with blink=True the same with the eyes shut."""
    dark = coat_name == "dark"
    sheet = Sheet(model.read())
    if dark:
        sheet.shade(DARK, clumped(dark_coat))
    else:
        sheet.shade(FUR, clumped(coat))
    sheet.shade(MUZZLE, break_up(snout, shift=0.8), cubes="snout")
    sheet.shade(DARK, feet, cubes=[f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")])
    sheet.shade(DARK, scales, cubes="tail")
    ramps = {"b": DARK, "c": MUZZLE}
    sheet.feature("snout", "north", NOSE, ramps)
    fur = DARK if dark else FUR
    sheet.shade(fur, on_eyes(2 if dark else 3, part=2))
    sheet.shade(fur if blink else DARK, on_eyes(1 if blink else 0, part=1))   # shut: a lid darker than the fur round it
    sheet.feature("teeth", "north", TEETH, ramps)
    sheet.feature("teeth", "south", TEETH, ramps)
    sheet.match_flush()                         # legs and body share a plane: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
