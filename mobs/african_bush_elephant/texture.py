"""The African bush elephant's texture, painted by rules in model space (docs/texturing.md).

Ramps: rhino_hide_old (7 shades, 0 dark .. 6 light), a near-neutral grey, for the hide;
boar_tusk (4) for the tusks and toenails; boar_bristle (7) for the eye, the trunk's nostrils,
the temporal gland and the tail tuft. Light from the top; darker to the belly and feet. The
body is a few whole boxes, so the elephant's skin is painted on them: a net of deep wrinkles
everywhere, the folds behind the shoulder and in front of the thigh, rings round the trunk and
the legs, the toenails, the veins on the inner side of the ears.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

HIDE = ramp("rhino_hide_old")
IVORY = ramp("boar_tusk")
DARK = ramp("boar_bristle")
RAMPS = {"h": HIDE, "t": IVORY, "d": DARK}

TRUNK = [f"trunk_{i}" for i in range(1, 5)]
TUSKS = ["tusk_right", "tusk_left", "tusk_tip_right", "tusk_tip_left"]
EARS = ["ear_upper_right", "ear_lobe_right", "ear_upper_left", "ear_lobe_left"]
LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]

# The eye on the skull's sides (build.py: z -38..-36, y 40..41), by (z, y) of a texel's front
# bottom corner -> shade. Front is the lower z. Elephants' eyes are small and dark, under a
# heavy brow, with a fold below.
EYE = {(-38, 41): "d1", (-37, 41): "h4",        # the glint behind
       (-38, 40): "d0", (-37, 40): "d1"}
SHUT = {(-38, 41): "h2", (-37, 41): "h2", (-38, 40): "h1", (-37, 40): "h1"}
AROUND = {(-39, 42): "h2", (-38, 42): "h1", (-37, 42): "h1", (-36, 42): "h2",   # the brow
          (-38, 39): "h2", (-37, 39): "h2", (-36, 40): "h2",                     # the fold under it
          (-33, 39): "d1", (-33, 38): "d1", (-32, 38): "h1"}                     # the temporal gland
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


def fold(p, heights, places):
    """A skin crease down the flank at z = places over y = heights: dark, with a lit lip behind it."""
    off = p.z - np.interp(p.y, heights, places) + 0.01
    on = (np.abs(p.nx) > 0.5) & (p.y > heights[0]) & (p.y < heights[-1])
    return on * (-1.5 * (np.abs(off) < 0.6) + 0.5 * ((off >= 0.6) & (off < 1.6)))


def hide(p):
    value = 3.4 + (p.y - 30) / 18
    # Tops and the belly sit between two steps, so break_up mixes them instead of one flat shade.
    value += 0.1 * (p.ny > 0.5) - 0.6 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    value -= 0.9 * (p.joint < 1)
    body = np.isin(p.cube, ["chest", "rump", "belly"])
    value += body * fold(p, [26, 32, 40, 47], [-5, -5, -6, -8])       # behind the shoulder
    value += body * fold(p, [24, 30, 36, 42], [8, 7, 7, 9])          # in front of the thigh
    # The ear's shadow on the shoulder, along its back edge.
    value -= 1.0 * (body & (np.abs(p.nx) > 0.5) & (p.z > -9) & (p.z < -7) & (p.y > 27) & (p.y < 51))
    # Rings round the trunk and the legs, broken here and there.
    trunk = np.isin(p.cube, TRUNK)
    value -= 1.0 * (trunk & (np.floor(p.y) % 2 == 0) & (p.noise(2, 5) > 0.3) & (np.abs(p.ny) < 0.5))
    leg = np.isin(p.cube, LEGS)
    value -= 0.9 * (leg & (np.floor(p.y) % 3 == 0) & (p.y < 22) & (p.noise(2, 8) > 0.4))
    value -= 0.8 * (leg & (p.y < 1.5))                                 # the foot's pad
    # The net of deep wrinkles over the whole hide, mottled with dust.
    # Calmer since note 4: a sparser net and broad, soft dust patches instead of fine mottling.
    value -= 1.0 * (np.abs(p.noise(5, 21) - 0.5) < 0.018)
    value += 0.9 * (p.noise(6, 33) - 0.5)
    # The head: a narrower range, so its sides keep to five shades with the eye's two darks.
    skull = p.cube == "skull"
    return np.where(skull, np.clip(value, 2, 5.0), np.clip(value, 0.8, 5.6))


def ear(p):
    """The ear stands apart from the body (note 3): its outer side smooth and a step lighter, with
    no wrinkle net, rimmed dark all round; the inner side (towards the body) paler, with dark veins."""
    value = 4.9 + (p.y - 40) / 20 + 0.4 * (p.ny > 0.5) + 0.8 * (p.noise(3, 47) - 0.5)
    inner = (p.nx * np.sign(p.x) < -0.5)
    vein = inner & (np.abs(p.noise(2, 44) - 0.5) < 0.06)
    # The rim: the back and lower edges of the outer side, where the ear lies off the shoulder,
    # and its top edge a little.
    rim = (p.z > -10.5) | (p.y < 28) | ((p.y < 38) & (p.z > -19.5))
    top = p.y > 50
    return np.clip(value - 0.4 * inner - 1.3 * vein - 2.2 * (~inner & rim) - 1.0 * (~inner & top), 0.8, 5.6)


def tusk(p):
    """Stained where it leaves the lip, worn pale towards the tip."""
    tip = np.char.find(p.cube.astype(str), "tip") >= 0
    root = ~tip & (p.y > 28.5)
    return 2.2 + 0.8 * tip - 1.2 * root + 0.4 * (p.ny > 0.5)


def spots(sheet, cells):
    """Paint single texels on both sides of the skull."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            return (np.abs(p.nx) > 0.5) & (np.floor(p.y) == y) & (np.floor(p.z) == z)
        sheet.shade(RAMPS[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["skull"], where=here)


def paint(model, blink=False, form=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(HIDE, break_up(hide, shift=0.65, scale=6, speckle=0.01))
    # The head carries the eye and the gland: a calmer break-up keeps its sides to seven colours.
    sheet.shade(HIDE, break_up(hide, shift=0.4, scale=6, speckle=0.0), cubes=["skull"])
    sheet.shade(HIDE, break_up(ear, shift=0.65, scale=5, speckle=0.01), cubes=EARS)
    if form != "young":                 # the calf has no tusks
        sheet.shade(IVORY, break_up(tusk, shift=0.3, speckle=0.02), cubes=TUSKS)
    if form == "old":
        # Sunken temples, a hollow above and behind the eye; the ears torn at the back and lower
        # edge, a few notches through the ear (different on each side).
        sheet.shade(HIDE, lambda p: np.where((np.abs(p.nx) > 0.5) & (p.z > -36) & (p.z < -31) & (p.y > 42) & (p.y < 47), 2, np.nan),
                    cubes=["skull"])
        sheet.clear(cubes=EARS, where=lambda p: (((p.z > -11) & (p.y < 40) & (p.y > 33)) | ((p.y < 29) & (p.z > -22)))
                    & (p.noise(1.2, 61 + (p.x > 0)) < 0.45))
    if form == "young":
        # A calf's sparse dark hair, on the head and along the back.
        sheet.shade(DARK, lambda p: np.where((p.ny > 0.5) & (p.grain(71) < 0.12), 4, np.nan),
                    cubes=["skull", "chest", "rump"])
    sheet.shade(DARK, break_up(lambda p: 1.5 + 0 * p.y, shift=0.8), cubes=["tail_tuft"])
    sheet.clear(cubes="tail_tuft", where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, 3) < 0.5))
    sheet.feature("trunk_4", "down", NOSTRILS, RAMPS)
    spots(sheet, AROUND | (SHUT if blink else EYE))
    for leg in LEGS:
        sheet.feature(leg, "north", NAILS, RAMPS, at=(0, 28))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
