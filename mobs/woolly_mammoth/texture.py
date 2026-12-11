"""The woolly mammoth's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps, shared with the woolly rhinoceros on the same steppe (the idea): bear_fur (7 shades, 0
dark .. 6 light) for the coat; boar_bristle (7) for the eyes and the tail's tuft; rhino_hide (7)
for the bare skin of the trunk's tip and the toenails; boar_tusk (4) for the ivory.
Light from the top; darker to the belly and the feet, one shade darker where boxes meet.

The coat covers the whole animal, trunk and legs included, painted as long hair: vertical strands
of their own shade running across the boxes, a ragged fringe on the skirt's lowest rows, lighter
on the hump and the dome where the long guard hair catches the light, darker on the legs.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
DARK = ramp("boar_bristle")
SKIN = ramp("rhino_hide")
IVORY = ramp("boar_tusk")
RAMPS = {"f": FUR, "d": DARK, "s": SKIN}

LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
TUSKS = [f"tusk{seg}_{side}" for seg in ("", "_mid", "_tip") for side in ("right", "left")]
TRUNK = ["trunk_1", "trunk_2", "trunk_3", "trunk_4"]
GUARD = ["back", "dome"]              # the long guard hair over the hump and the head

# The eye on each side of the skull (z -38..-37, y 43..44): dark with a glint in its upper front
# texel and a dark lid of fur over it; shut, the lid's fur closes over it.
EYE = {(-38, 44): "s4", (-37, 44): "d0", (-38, 43): "d0", (-37, 43): "d0",
       (-38, 45): "f1", (-37, 45): "f1"}
SHUT = {(-38, 44): "f1", (-37, 44): "f1", (-38, 43): "f2", (-37, 43): "f2",
        (-38, 45): "f1", (-37, 45): "f1"}
# The bottom row of each leg's front (12 wide): four toenails.
NAILS = "f0 s3 s4 f0 s3 s4 f0 s4 s3 f0 s4 s3"


def hashed(column, seed):
    """A fixed random value in [0, 1) per whole-texel column."""
    v = np.sin(column * 12.9898 + seed * 78.233) * 43758.5453
    return v - np.floor(v)


def strand(p):
    """The shade of the hair strand a texel lies on, -1 .. 1: strands hang down the sides, so a
    column runs along z on the flanks and along x on the front and back."""
    side = np.abs(p.nx) > 0.5
    column = np.floor(np.where(side, p.z, p.x)) + 100 * np.sign(p.x) * side
    tone = (hashed(column, 3) - 0.5) * 2
    return tone * (p.noise(6, 11) > 0.35)        # a strand fades in and out along its length


def fur(p):
    value = 3.0
    value += 0.6 * (p.ny > 0.5) - 1.8 * (p.ny < -0.5) - 0.3 * (np.abs(p.nx) > 0.5) - 0.7 * (p.nz > 0.5)
    value += (p.y - 30) / 14                     # lighter up the back, darker to the belly
    value += 0.6 * np.isin(p.cube, GUARD)
    value += 0.55 * strand(p)
    value += 0.7 * (p.noise(1.5, 71) > 0.64) - 0.5 * (p.noise(1.5, 73) < 0.3)   # lit curls, shadows between
    legs = np.isin(p.cube, LEGS)
    value -= legs * np.clip((12 - p.y) / 10, 0, 1) * 1.4
    value -= 1.0 * (p.joint < 1)
    value -= 0.5 * np.isin(p.cube, TRUNK)        # the trunk's shorter hair, darker
    return np.clip(value, 0.8, 4.6)


def fringe(p):
    """The skirt's lowest rows: strands ending at different lengths, light tips against the dark
    gaps between them."""
    row_up = p.fh - 1 - p.fy                     # 0 on a face's lowest row
    side = (np.abs(p.nx) > 0.5) | (np.abs(p.nz) > 0.5)
    column = np.floor(np.where(np.abs(p.nx) > 0.5, p.z, p.x)) + 50 * np.sign(p.x)
    length = np.floor(hashed(column, 7) * 3)     # 0, 1 or 2 rows longer than its neighbours
    tip = side & (row_up <= 1) & (p.cube == "skirt")
    shade = np.where(row_up < 2 - length, -1.6, 0.6)
    return np.where(tip, fur(p) + shade, np.nan)


def ivory(p):
    """Yellowed at the root, cleaner towards the tip, lit on top."""
    step = {"": 1.0, "mid": 1.7, "tip": 2.4}
    seg = np.char.replace(np.char.replace(np.char.replace(p.cube.astype(str), "_right", ""), "_left", ""), "tusk", "")
    value = np.vectorize(lambda s: step[s.strip("_")])(seg).astype(float)
    return np.clip(value + 0.5 * (p.ny > 0.5) - 0.5 * (p.ny < -0.5), 0, 3.99)


def spots(sheet, cells, ramps):
    """Paint single texels on both sides of the skull."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            return (np.abs(p.nx) > 0.5) & (np.floor(p.y + 1e-6) == y) & (np.floor(p.z + 1e-6) == z)
        sheet.shade(ramps[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["skull"], where=here)


def within(rule, low, high):
    """A broken-up rule kept to the ramp's steps low .. high, so the texture keeps to 16 colours."""
    return lambda p: np.clip(rule(p), low, high + 0.99)


def paint(model, blink=False, form=None):
    """Paint the texture of the main model; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(FUR, within(break_up(fur, shift=0.9, scale=3, speckle=0.05), 0, 5))
    sheet.shade(FUR, within(break_up(fringe, shift=0.4, speckle=0.0), 0, 5))
    sheet.shade(IVORY, break_up(ivory, shift=0.4, speckle=0.02), cubes=TUSKS)
    # The trunk's tip: bare dark skin, the two finger-like lips at its end.
    sheet.shade(SKIN, within(break_up(lambda p: 3.4 + 0.6 * (p.ny > 0.5) - 0.6 * (p.ny < -0.5), shift=0.4, speckle=0.02), 3, 4),
                cubes=["trunk_4"], where=lambda p: p.y < 6)
    sheet.shade(DARK, within(break_up(lambda p: 0.9 + 0.5 * (p.ny > 0.5) + 0 * p.y, shift=0.4), 0, 1), cubes=["tail_tuft"])
    sheet.clear(cubes="tail_tuft", where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, 3) < 0.5))
    spots(sheet, SHUT if blink else EYE, RAMPS)
    for leg in LEGS:
        sheet.feature(leg, "north", NAILS, RAMPS, at=(0, 24))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
