"""The woolly mammoth's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps, shared with the woolly rhinoceros on the same steppe (the idea): bear_fur (7 shades, 0
dark .. 6 light) for the coat; boar_bristle (7) for the eyes and the tail's tuft; rhino_hide (7)
for the bare skin of the trunk's tip, the toenails and the old cow's grey face; boar_tusk (4) for
the ivory. Light from the top; darker to the belly and the feet.

The coat covers the whole animal, trunk and legs included, painted as long hair: hanging clumps of one
shade (mottled), running on across the boxes with no line where they meet, down into the fringe's
planes, which end in tips of different lengths; lighter on the hump and the dome.
"""

from itertools import product

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

DARK = ramp("boar_bristle")
SKIN = ramp("rhino_hide")
IVORY = ramp("boar_tusk")
PATCH = ramp("bear_muzzle")

# The coats (card): the ramp the coat is painted with. moult: the main coat with the pale winter
# wool hanging from it in ragged patches. The calf's own coat is redder (red_deer_coat).
COATS = {"dark": "boar_bristle", "pale": "lynx_fur", "moult": None}
CALF_FUR = "red_deer_coat"
LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]
TRUNK = ["trunk_1", "trunk_2", "trunk_3", "trunk_4"]
HEAD = ["skull", "dome", "cheeks", "trunk_root", *TRUNK]
SKIRT = ["skirt_right", "skirt_left", "skirt_back_right", "skirt_back_left"]
FLANKS = ["chest", "rump", "hump", *SKIRT]
GUARD = ["hump", "dome"]      # the long guard hair over the hump and the head

# The eye on each side of the skull (z -37..-36, y 42..43), by (z, y) of a texel's front bottom corner:
# dark, a paler texel behind the pupil, under a brow and over a fold of the coat. Shut: a lid of
# the coat, a shade darker, with the lash line below.
EYE = {(-37, 43): "d0", (-36, 43): "d3", (-37, 42): "d0", (-36, 42): "d0"}
SHUT = {(-37, 43): "c4", (-36, 43): "c4", (-37, 42): "d0", (-36, 42): "d0"}
AROUND = {(-38, 44): "c2", (-37, 44): "c1", (-36, 44): "c1", (-35, 44): "c2",
          (-38, 43): "c3", (-38, 42): "c3", (-35, 43): "c3", (-35, 42): "c3",
          (-37, 41): "c2", (-36, 41): "c2"}
# The bottom rows of each leg's front (10 wide): three toenails.
NAILS = """
    .. s3 s3 .. s3 s3 .. s3 s3 ..
    f0 s2 s2 f0 s2 s2 f0 s2 s2 f0
"""
# The trunk's tip from below: the two nostrils.
NOSTRILS = """
    s2 s3 s2
    d0 s2 d0
    s2 s3 s2
"""


def mottled(rule, spread=4.0, scale=2.0, tall=2.4, speckle=0.1, seed=71):
    """`rule` in clumps of hair or hide `scale` texels and more across: each clump keeps one tone of about
    `spread` neighbouring ones, single texels differ. Clumps run on round edges and across boxes; large
    (`tall` times as high, hanging hair); plain faces so get no patch of one colour, and no fine noise either."""
    def painted(p):
        at = np.stack([p.x, p.y / tall, p.z]) / scale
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


def lottery(*keys):
    """A number 0..1 for each set of whole keys, the same every time."""
    value = np.sin(sum(k * f for k, f in zip(keys, (127.1, 311.7, 74.7)))) * 43758.5453
    return value - np.floor(value)


def columns(p):
    """The lock each texel lies in: one to two texels wide, across the hang of the hair."""
    across = np.floor(np.where(np.abs(p.nx) > 0.5, p.z, p.x) + 1e-6).astype(int) + 200
    side = (np.abs(p.nx) > 0.5) * (1 + (p.x > 0))
    return np.where(lottery(across // 2, side) < 0.55, across // 2 * 2, across), side


def locks(p):
    """The long hair: locks of one shade, -1 to 1, that hang down the sides (on top they lie along
    the back), each 6 to 13 texels long at its own height."""
    column, side = columns(p)
    down = np.floor(np.where(np.abs(p.ny) > 0.5, p.z, p.y) + 1e-6).astype(int) + 200
    length = 6 + np.floor(lottery(column, side, 5) * 8)
    along = down + np.floor(lottery(column, side, 9) * length)
    return (lottery(column, np.floor(along / length), side) - 0.5) * 2


def fur(p):
    value = 3.0 + (p.y - 30) / 15                # lighter up the back, darker to the belly
    ledge = np.isin(p.cube, ["chest", "rump", "skull"])      # its top shows as a narrow strip beside the hump or dome
    value += 0.15 * ((p.ny > 0.5) & ~ledge) - 1.4 * (p.ny < -0.5) - 0.2 * (np.abs(p.nx) > 0.5) - 0.5 * (p.nz > 0.5)
    value += 0.3 * np.isin(p.cube, GUARD)
    # The legs as light as the flank's low hair, darker only at the foot: a leg laid beside the belly stands out little.
    legs = np.isin(p.cube, LEGS)
    value = np.where(legs, 2.1 - np.clip((6 - p.y) / 6, 0, 1) * 0.5, value)
    low = np.isin(p.cube, ["chest", "rump"]) & (np.abs(p.nx) > 0.5)
    value = np.where(low, np.maximum(value, 2.1), value)
    value -= 0.4 * (np.isin(p.cube, TRUNK) & (p.cube != "trunk_1"))      # the trunk's shorter hair, darker below the root
    return np.clip(value, 1.4, 4.2)


def ear(p):
    """The ear set off from the head: lighter on its outer side, its rim dark."""
    rim = (p.fx == 0) | (p.fx == p.fw - 1) | (p.fy == p.fh - 1)
    return 4.2 - 1.6 * rim - 0.8 * (p.nx * np.sign(p.x) < -0.5) + 0.3 * locks(p)


def ragged(p):
    """The skirt's planes end in tips of different lengths."""
    column, side = columns(p)
    return p.fh - 1 - p.fy < np.floor(lottery(column, side + 3 * (p.z > 0), 7) * 4)


def tusk_segment(p):
    """1 at the lip, 2, 3 .. towards the tip."""
    return np.vectorize(lambda c: int(c.split("_")[1]) if c.split("_")[1].isdigit() else 1)(p.cube.astype(str))


def ivory(p):
    """Stained where it leaves the lip, cleaner segment by segment to the tip, lit on top; a few
    long streaks of stain along it."""
    along = np.floor(p.fx) + 10 * p.nx + 5 * (p.x > 0)
    streak = lottery(np.floor(along), tusk_segment(p)) < 0.3
    value = 0.8 + 0.6 * tusk_segment(p) + 0.6 * (p.ny > 0.5) - 0.7 * (p.ny < -0.5) - 0.5 * streak
    return np.clip(value, 0, 3.4)


def spots(sheet, cells, ramps):
    """Paint single texels on both sides of the skull."""
    for (z, y), shade in cells.items():
        def here(p, z=z, y=y):
            return (np.abs(p.nx) > 0.5) & (np.floor(p.y + 1e-6) == y) & (np.floor(p.z + 1e-6) == z)
        sheet.shade(ramps[shade[0]], lambda p, i=int(shade[1:]): i + 0 * p.y, cubes=["skull"], where=here)


def moult(p):
    """Where the winter wool still hangs: a few large tatters on the flanks and back, drawn out
    downwards along the locks."""
    low = (np.abs(p.nx) > 0.5) & (p.y < 34) & (p.z > -4)          # where a leg folds past the flank
    return np.isin(p.cube, FLANKS) & (p.ny > -0.5) & ~low & (p.noise(6, 91) + 0.12 * locks(p) > 0.63)


def grey_face(p):
    """The old cow's face: grey from the forehead down the trunk's root and round the eyes, its edge
    ragged with the locks."""
    front = np.isin(p.cube, ["dome", "trunk_root", "trunk_1"]) & (p.nz < -0.5) & (np.abs(p.x) < 6 + 2 * locks(p)) & (p.y < 50 + 2 * locks(p))
    eye = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.hypot((p.z + 37) / 5, (p.y - 41) / 7) < 1 + 0.25 * locks(p))
    cheek = np.isin(p.cube, ["cheeks", "trunk_root", "trunk_1"]) & (np.abs(p.nz) < 0.5) & (p.z < -35 + 2 * locks(p))
    brow = (p.cube == "skull") & (p.nz < -0.5)
    return (front | eye | cheek | brow | (p.cube == "trunk_1")) & (p.y > 26 + 3 * locks(p))


def worn(p):
    """The old cow's patchy coat: thin, dark places on the flanks."""
    return np.isin(p.cube, FLANKS) & (np.abs(p.nx) > 0.5) & (p.noise(6, 57) + 0.1 * locks(p) > 0.66)


def paint(model, blink=False, form=None, coat=None):
    """Paint the main model or a form, in its own coat or one of the card's; with blink=True the
    same with the eyes shut."""
    sheet = Sheet(model.read())
    have = set(sheet.texels.cube.tolist())
    fur_ramp = ramp(COATS.get(coat) or (CALF_FUR if form == "young" else "bear_fur"))
    ramps = {"f": fur_ramp, "d": DARK, "s": SKIN, "c": fur_ramp}      # c: the coat round the eye
    sheet.shade(fur_ramp, mottled(fur))
    sheet.shade(fur_ramp, mottled(fur, spread=2.6, speckle=0.0), cubes=["skull", "neck"])
    sheet.shade(fur_ramp, mottled(fur, spread=2.8), cubes=LEGS)
    if coat == "moult":
        sheet.shade(PATCH, mottled(lambda p: 1.9 + 0.5 * (p.ny > 0.5) + (p.y - 34) / 25, spread=3.4), where=moult)
    if form == "old":
        sheet.shade(fur_ramp, mottled(lambda p: np.clip(fur(p) - 1.1, 0.6, 5), spread=2.9), where=worn)
        sheet.shade(SKIN, mottled(lambda p: np.clip(4.4 + (p.y - 38) / 20 - 1.2 * (p.ny < -0.5), 2.8, 5), spread=2.5, speckle=0.0), where=grey_face)
        ramps["c"] = SKIN[1:]              # the lid as grey as the face round it
    sheet.shade(fur_ramp, ear, cubes=["ear_right", "ear_left"])
    tusks = [c for c in have if c.startswith("tusk")]     # the calf has none, the old cow a broken one
    if tusks:
        sheet.shade(IVORY, ivory, cubes=tusks)
    if form == "old":                                     # the break: its dark core
        sheet.shade(DARK, lambda p: 4 - 2 * ((np.minimum(p.fx, p.fw - 1 - p.fx) > 0) & (np.minimum(p.fy, p.fh - 1 - p.fy) > 0)),
                    cubes=["tusk_2_left"], where=lambda p: p.face == "down")
    # The trunk's tip: bare dark skin.
    sheet.shade(SKIN, lambda p: np.clip(2.8 + 0.6 * (p.ny > 0.5) + 0.8 * (p.noise(2, 5) - 0.5), 2, 4), cubes=["trunk_4"],
                where=lambda p: (p.ny < -0.5) | ((p.ny < 0.5) & (p.fy > 1)))      # its top in the coat, as trunk_3's end round it
    sheet.feature("trunk_4", "down", NOSTRILS, ramps)
    sheet.shade(DARK, break_up(lambda p: 0.9 + 0 * p.y, shift=0.4), cubes=["tail_tuft"])
    sheet.clear(cubes=SKIRT, where=ragged)
    eye_z = -2 if form == "young" else 0          # the calf's skull reaches 2 further forward
    spots(sheet, {(z + eye_z, y): c for (z, y), c in (AROUND | (SHUT if blink else EYE)).items()}, ramps)
    for leg in LEGS:
        sheet.feature(leg, "north", NAILS, ramps, at=(0, 23))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
