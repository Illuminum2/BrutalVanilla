"""The African bush elephant's texture, painted by rules in model space (docs/texturing.md).

Ramps: rhino_hide_old (7 shades, 0 dark .. 6 light), a near-neutral grey, for the hide;
boar_tusk (4) for the tusks and toenails; boar_bristle (7) for the eye, the trunk's nostrils,
the temporal gland and the tail tuft. Light from the top; darker to the belly and feet. The
body is a few whole boxes, so the elephant's skin is painted on them: a net of deep wrinkles
everywhere, the folds behind the shoulder and in front of the thigh, rings round the trunk and
the legs, the toenails, the veins on the inner side of the ears.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

HIDE = ramp("rhino_hide_old")
IVORY = ramp("boar_tusk")
DARK = ramp("boar_bristle")
RAMPS = {"h": HIDE, "t": IVORY, "d": DARK}

TRUNK = [f"trunk_{i}" for i in range(1, 5)]
EARS = [f"ear_{part}{side}" for part in ("", "lobe_", "fan_", "fan_lobe_") for side in ("right", "left")]
HEAD = ["skull", "crown", "cheeks", "trunk_root"]
LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]

# The eye on the skull's sides (build.py: z -38..-36, y 40..41), by (z, y) of a texel's front
# bottom corner -> shade. Front is the lower z. Elephants' eyes are small and dark, amber behind the
# pupil, under a heavy brow, with a fold below. Shut: a lid as the hide, the lash line below.
EYE = {(-38, 41): "d0", (-37, 41): "d3",
       (-38, 40): "d0", (-37, 40): "d0"}
SHUT = {(-38, 41): "h3", (-37, 41): "h3", (-38, 40): "h0", (-37, 40): "h0"}
AROUND = {(-39, 42): "h2", (-38, 42): "h1", (-37, 42): "h1", (-36, 42): "h2",   # the brow
          (-38, 39): "h2", (-37, 39): "h2", (-36, 40): "h2",                     # the fold under it
          (-34, 41): "h2", (-34, 40): "h2", (-34, 39): "h2", (-35, 38): "h2"}   # the temporal gland's streak
# The trunk's tip from below: the two nostrils.
NOSTRILS = """
    h1 h2 h2 h1
    d0 h1 h1 d0
    d1 h1 h1 d1
    h1 h2 h2 h1
"""
# The bottom rows of a leg's front, 10 wide: three toenails (four on the front feet show three
# from the front, the hind feet three).
NAILS = """
    .. t2 t2 .. t2 t2 .. t2 t2 ..
    h1 t1 t1 h1 t1 t1 h1 t1 t1 h1
"""


def mottled(rule, spread=3.2, scale=2.0, speckle=0.1, seed=0):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    plain faces so get no patch of one colour, and no fine noise either."""
    def painted(p):
        at = np.stack([p.x, p.y, p.z]) / scale
        nearest, tone = np.full(at.shape[1:], np.inf), np.zeros(at.shape[1:])
        for step in product((-1, 0, 1), repeat=3):
            cell = [(np.floor(c) + s).astype(np.int64) for c, s in zip(at, step)]
            away = sum((c + hash_noise(seed + i, *cell) - a) ** 2 for i, (c, a) in enumerate(zip(cell, at)))
            tone = np.where(away < nearest, (hash_noise(seed + 3, *cell) + sum(cell) % 3) / 3, tone)    # cells side by side differ
            nearest = np.minimum(away, nearest)
        dots = p.grain(seed + 1)
        value = np.asarray(rule(p) if callable(rule) else rule, dtype=float)
        return np.floor(value + spread * (tone - 0.5) + 0.5) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return painted


def fold(p, heights, places):
    """A skin crease down the flank at z = places over y = heights: dark, with a lit lip behind it."""
    off = p.z - np.interp(p.y, heights, places) + 0.01
    on = (np.abs(p.nx) > 0.5) & (p.y > heights[0]) & (p.y < heights[-1])
    return on * (-1.5 * (np.abs(off) < 0.6) + 0.5 * ((off >= 0.6) & (off < 1.6)))


def hide(p):
    value = 3.4 + (p.y - 30) / 18
    value += 0.1 * (p.ny > 0.5) - 0.6 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    value -= 0.9 * (p.joint < 1)
    body = np.isin(p.cube, ["chest", "rump"])
    value += body * fold(p, [26, 32, 40, 47], [-5, -5, -6, -8])       # behind the shoulder
    value += body * fold(p, [24, 30, 36, 42], [8, 7, 7, 9])          # in front of the thigh
    # Rings round the trunk and the legs, broken here and there.
    trunk = np.isin(p.cube, TRUNK) & (p.cube != "trunk_1")           # the first segment swings through the root
    value -= 0.7 * (trunk & (np.floor(p.y) % 2 == 0) & (p.noise(2, 5) > 0.3) & (np.abs(p.ny) < 0.5))
    # The first folds already cross the root on the forehead, low down.
    value -= 0.7 * ((p.cube == "trunk_root") & (p.y < 38) & (p.y > 34) & (np.floor(p.y) % 2 == 0) & (p.noise(2, 5) > 0.3))
    leg = np.isin(p.cube, LEGS)
    value -= 0.9 * (leg & (np.floor(p.y) % 3 == 0) & (p.y < 22) & (p.noise(2, 8) > 0.4))
    value -= 0.8 * (leg & (p.y < 1.5))                                 # the foot's pad
    # The head: a narrower range, so its sides keep to five shades with the eye's two darks.
    skull = np.isin(p.cube, HEAD)
    return np.select([skull, leg], [np.clip(value, 2, 4.2), np.clip(value, 1.4, 3.0)], np.clip(value, 1.4, 4.2))


def ear(p):
    """The ear stands apart from the body (note 3): its outer side smooth and a step lighter, with no
    wrinkle net, the rim a shade darker against its own shadow on the shoulder (hide); the inner side
    (towards the body) paler, with dark veins."""
    value = 5.0 + (p.y - 40) / 25 + 0.4 * (p.ny > 0.5)
    inner = (p.nx * np.sign(p.x) < -0.5)
    vein = inner & (np.abs(p.noise(2, 44) - 0.5) < 0.06)
    # The rim: the back and lower edges of the outer side, where the ear lies off the shoulder,
    # and its top edge a little.
    fan, corner = np.char.startswith(p.cube.astype(str), "ear_fan"), np.char.find(p.cube.astype(str), "lobe") >= 0
    rim = np.select([fan & ~corner, fan, corner], [(p.z > -14.2) | ((p.y < 38) & (p.z > -17.5)), (p.y < 30) | (p.z > -18.2), p.y < 27], False)
    top = p.y > 49.5
    return np.clip(value - 0.4 * inner - 1.3 * vein - 0.8 * (~inner & rim) - 1.0 * (~inner & top), 0.8, 5.6)


def tusk(p):
    """Stained where it leaves the lip, worn paler segment by segment to the tip."""
    out = -p.z - 40                      # how far in front of the lip
    return np.clip(1.0 + out / 7, 0.6, 3) + 0.4 * (p.ny > 0.5) - 0.3 * (p.ny < -0.5)


def temple(p):
    """The old bull's sunken temple, above and behind the eye: a soft hollow, darkest in its middle."""
    away = np.hypot((p.z + 33.5) / 2.8, (p.y - 45) / 2.4)
    return np.where((np.abs(p.nx) > 0.5) & (away < 1), np.where(away < 0.5, 2, 3), np.nan)


def torn(p):
    """Notches in the fan's back edge of the old bull's ears, unlike on the two sides."""
    deep, small = np.where(p.x > 0, 44, 40) + 0.5, np.where(p.x > 0, 39, 46) + 0.5
    return (p.z > -14.3 - 1.0 * (np.abs(p.y - deep) < 1)) & ((np.abs(p.y - deep) < 2) | (np.abs(p.y - small) < 1))


def calf_hair(p):
    """Short tufts lying backwards along the crown and spine, thinning out to the sides."""
    lane, tuft = np.floor(p.x), np.floor((p.z + 3 * np.sin(np.floor(p.x) * 2.4)) / 4)
    chance = np.abs(np.sin(lane * 12.9898 + tuft * 78.233) * 43758.5453) % 1
    drawn = (p.ny > 0.5) & (chance < 0.55 - 0.07 * np.abs(p.x)) & (p.z % 4 < 3)
    return np.where(drawn, 3 + (chance > 0.2), np.nan)


def spots(sheet, cells):
    """Paint single texels on both sides of the skull."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            return (np.abs(p.nx) > 0.5) & (np.floor(p.y) == y) & (np.floor(p.z) == z)
        sheet.shade(RAMPS[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["skull"], where=here)


def paint(model, blink=False, form=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(HIDE, mottled(hide, spread=3.4, scale=2.6, speckle=0.04))
    # The head carries the eye and the gland: narrower clumps keep its sides to seven colours.
    sheet.shade(HIDE, mottled(hide, spread=2.7, scale=2.4, speckle=0.0), cubes=["skull", "neck"])
    sheet.shade(HIDE, mottled(ear, spread=3.1, scale=2.6, speckle=0.02), cubes=EARS)
    if form != "young":                 # the calf has no tusks
        segments = 4 if form == "old" else 3
        tusks = [f"tusk_{i}{side}" for i in ("", *(f"{n}_" for n in range(2, segments + 1))) for side in ("right", "left")]
        sheet.shade(IVORY, break_up(tusk, shift=0.25, speckle=0.0), cubes=tusks)
    if form == "old":
        sheet.shade(HIDE, temple, cubes=["skull"])
        for side in ("right", "left"):
            sheet.clear(cubes=[f"ear_fan_{side}"], where=torn)
    if form == "young":
        sheet.shade(HIDE, calf_hair, cubes=["skull", "crown", "chest", "rump"])
    sheet.shade(DARK, break_up(lambda p: 1.5 + 0 * p.y, shift=0.8), cubes=["tail_tuft"])
    sheet.feature("trunk_4", "down", NOSTRILS, RAMPS)
    spots(sheet, AROUND | (SHUT if blink else EYE))
    for leg in LEGS:
        sheet.feature(leg, "north", NAILS, RAMPS, at=(0, 28))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
