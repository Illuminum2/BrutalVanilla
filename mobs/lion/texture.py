"""The lion's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: lion_fur (7 shades, 0 dark .. 6 light) for the tawny coat, bear_fur (7) for the mane, darker
and browner towards its back and underside, lynx_cream (5) for the belly, the insides of the legs,
the muzzle, chin and the pale marks round the eyes, lynx_dark (4) for the tail tuft, the ear backs,
the nose, the mouth line and the pupils, goblin_eye (3, amber) for the eyes. Light from the top left;
tops lighter, bottoms and backs darker, lighter along the back; one shade darker where boxes meet;
clumped noise everywhere, different on the two flanks. A lion's coat is plain: no spots on the
adult, only a soft mottling in broad clumps. The mane is shaggy: noise drawn out into locks along the
hair; the coat under it is plain.
"""

import numpy as np

from brutalvanilla.modelspace import value_noise
from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lion_fur")
MANE = ramp("bear_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
MANES = ["mane", "chest_mane"]
BELLY = [9]   # the chest's underside of the model being painted (paint() sets it)
EARS = ["ear_right", "ear_left"]

# Skull front, 8 x 7, from the model's face grid: rows 0-2 (y 18..16), the eyes on row 1 (y 17), columns 1-2 and 5-6,
# amber with the pupil on the inner side; the pale mark under each eye and the dark brown line (not the
# pupil's black: the shut eye would keep a pupil) from its inner corner down beside the nose bridge (lions have both).
EYE = """
    c3 c3
    e1 d1
    c3 f1
"""
LID = """
    c3 c3
    f2 f2
    c3 f1
"""
# Muzzle front, 6 x 3: the broad dark nose on the tawny bridge, pale whisker pads with dark
# whisker-spot rows, the mouth line at the bottom.
NOSE = """
    f4 f4 d1 d1 f4 f4
    c3 c4 d2 d2 c4 c3
    c2 d2 d1 d1 d2 c2
"""
# The narrower muzzles: the lioness's (4 x 3) and the cub's (4 x 2).
NOSE_NARROW = """
    f4 d1 d1 f4
    c3 d2 d2 c3
    c4 c3 c3 c4
"""
NOSE_CUB = """
    f4 d1 d1 f4
    c3 c4 c4 c3
"""
NOSES = {6: NOSE, 4: NOSE_NARROW}
# Ear back: its top row shows above the mane (the row below lies against the mane), black as a lion's.
EAR_BACK = """
    d1 d1
"""
EAR_INNER = """
    c3 c3
    f2 c2
"""


def within(rule, low, high):
    """Keep a rule's steps between low and high: the whole texture stays within 16 colours."""
    return lambda p: np.clip(rule(p), low, high + 0.5)


GRAIN = 33   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.3, seed=GRAIN)
    fine = p.noise(1.7, seed=GRAIN + 50)             # smaller ones in the plain ground between them
    step = 1.0 * (n > 0.56) - 1.0 * (n < 0.44)
    return step + (step == 0) * (1.0 * (fine > 0.6) - 1.0 * (fine < 0.4))


def fur(p, grain=0.9):
    """The tawny coat everywhere: orientation, height, joints."""
    base = 3.7
    base += (p.ny > 0.5) * 0.6                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += (p.y - 12) / 8                           # lighter along the back, darker towards the paws
    neck = np.isin(p.cube, ["neck", "skull"]) | ((p.cube == "chest") & (p.nz < -0.5))
    base -= (p.joint < 1) & (p.y > 1) & ~neck        # occlusion where boxes meet (not at the feet, nor round the neck)
    base += grain * clumps(p)
    return base


def mane(p):
    """The mane: lightest framing the face and on top, darker and browner backwards and downwards."""
    base = 3.6
    base += (p.ny > 0.5) * 0.9
    base -= (p.ny < -0.5) * 1.2
    base += (p.y - 15) / 7
    base -= np.clip((p.z + 13) / 6, 0, 1.2)          # darker towards the shoulders
    base -= (p.joint < 1) * 0.5
    base -= (p.cube == "chest_mane") * (p.nz < -0.5) * 1.2   # seen only when the head goes down: no lighter than the rest
    # Shaggy locks: noise drawn out along the hair, downwards on the sides and backwards on top.
    top = np.abs(p.ny) > 0.5
    base += 2.6 * (value_noise(p.x, np.where(top, p.y, p.y / 4), np.where(top, p.z / 4, p.z), 1.3, 5) - 0.5)
    return base + 1.0 * clumps(p)


def mane_light(p):
    """The golden rim of the mane round the face: its front, near the skull."""
    return (p.cube == "mane") & (p.nz < -0.5) & (np.abs(p.x) < 5.5) & (p.y > 10)


def cream_area(p):
    """The pale underside and face: belly, the legs' insides and paws, the muzzle, the chin."""
    body = np.isin(p.cube, ["chest", "rump"])
    belly = body & (p.ny < -0.5)
    belly |= body & (p.nz > 0.5) & (p.y < BELLY[0] + 1)   # the chest's back face below the rump: belly (note 8)
    flank_low = body & (np.abs(p.nx) > 0.5) & (p.y < BELLY[0] + 1.5) & (p.noise(1.5, seed=11) > 0.45)
    leg = np.isin(p.cube, LEGS)
    inside = leg & (((p.x > 0) & (p.nx < -0.5)) | ((p.x < 0) & (p.nx > 0.5)))   # facing the other legs
    paws = leg & (p.y < 1.5) & (p.ny < 0.5)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    jaw = p.cube == "jaw"
    chin = (p.cube == "skull") & (p.ny < -0.5)
    return belly | flank_low | inside | paws | muzzle | jaw | chin


def cream(p, grain=1.0):
    return 3.0 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.4 - (p.joint < 1) * 0.5 + (p.y - 8) / 10 + grain * clumps(p)


def tail_dark(p):
    """The tail darkens towards the tuft: the last texels of the tip."""
    return (p.cube == "tail_tip") & (p.y < 6.5)


# Per coat: the ramps of the coat, the mane, the pale parts, and the lowest step of each (coat, mane,
# pale parts). The white lion (pale) is cream-white all over (note 8): the coat and the mane on
# lynx_cream without its darkest shade, the belly and the other pale parts in the three lightest
# whites of eagle_white; the tuft, ear backs and nose stay dark. Rules are written for the main ramps
# (lion_fur and bear_fur 7 shades, lynx_cream 5) and stretched onto a shorter ramp by on().
COAT_RAMPS = {None: (FUR, MANE, CREAM, (1, 2, 2)), "pale": (CREAM, CREAM, ramp("eagle_white"), (2, 2, 2))}


def on(rule, ramp_, base=7):
    """A rule written for a ramp of `base` shades, stretched onto `ramp_`."""
    return lambda p: rule(p) * (len(ramp_) - 1) / (base - 1)


def scars(p):
    """The old male's healed scars: a slash down each cheek and one over the bridge of the nose;
    pale, a texel wide."""
    side = (p.cube == "skull") & (np.abs(p.nx) > 0.5)
    right = side & (p.x > 0) & (np.abs((p.y - 14.5) + (p.z + 17.5)) < 0.5)
    left = side & (p.x < 0) & (np.abs(p.z + 17.5) < 0.5) & (np.abs(p.y - 15) < 1.5)
    bridge = (p.cube == "muzzle") & (p.ny > 0.5) & (np.abs(p.x - 1 + 0.5 * (p.z + 20)) < 0.5)
    return right | left | bridge


# The cub's rosettes, drawn: a flank from the shoulder (left) to the rump, the back's edge on top.
CUB_FLANK = (
    "..XX...X...XX.",
    "...X..XX....X.",
    "X.......X.....",
    "XX..XX.....XX.",
    ".....X..X...X.",
    "..X.....XX....",
)


def cub_spots(p):
    """The cub's faint rosettes on the flanks, a few on the back and the legs' outsides, none on the pale parts."""
    row = np.clip((12 - p.y).astype(int), 0, 5)
    column = np.clip((p.z + 7 + np.where(p.x < 0, 2, 0)).astype(int) % 14, 0, 13)   # the flanks differ
    drawn = np.array([list(line) for line in CUB_FLANK]) == "X"
    flank = np.isin(p.cube, ["chest", "rump"]) & (np.abs(p.nx) > 0.5) & drawn[row, column]
    rest = np.isin(p.cube, ["chest", "rump"] + LEGS) & ~flank & (np.abs(p.nx) < 0.5) & (p.ny > -0.5)
    rest |= np.isin(p.cube, LEGS) & (np.abs(p.nx) > 0.5)
    return (flank | rest & (p.noise(1.0, seed=13) > 0.7)) & ~cream_area(p)


def patches(sheet, where):
    """The one-colour patches of the texels `where` holds, each within one face: arrays of indices into sheet.texels."""
    p = sheet.texels
    left = {(p.cube[i], p.face[i], int(p.fx[i]), int(p.fy[i])): i for i in np.flatnonzero(where)}
    colour = {i: tuple(sheet.pixels[p.v[i], p.u[i]]) for i in left.values()}
    while left:
        key, start = left.popitem()
        found, edge = [start], [key]
        while edge:
            cube, face, x, y = edge.pop()
            for near in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                i = left.get((cube, face, *near))
                if i is not None and colour[i] == colour[start]:
                    del left[(cube, face, *near)]
                    found.append(i)
                    edge.append((cube, face, *near))
        yield np.array(found)


def break_patches(sheet, limit=24, turns=4, tries=12):
    """Split the plain patches of more than `limit` texels the grain left: in each turn clumps of a face's largest patch
    take the face's nearest other tone, by the noise that leaves the face's patches smallest."""
    p = sheet.texels
    for cube, side in sorted({(p.cube[q[0]], p.face[q[0]]) for q in patches(sheet, ~p.hidden) if len(q) > limit}):
        face = (p.cube == cube) & (p.face == side) & ~p.hidden
        for turn in range(turns):
            patch = max(patches(sheet, face), key=len)
            before = sheet.pixels[p.v[patch], p.u[patch]].copy()
            tones = np.unique(sheet.pixels[p.v[face], p.u[face]].astype(int), axis=0)
            if len(patch) <= limit or len(tones) == 1:
                break
            other = tones[np.argsort(np.abs(tones - before[0].astype(int)).sum(axis=1))[1]]

            def split(seed):
                noise = p.noise(1.8, seed=seed)[patch]
                sheet.pixels[p.v[patch], p.u[patch]] = np.where((noise > np.quantile(noise, 0.6))[:, None], other, before)
                return max(len(q) for q in patches(sheet, face))

            first = GRAIN + 70 + turn * tries
            split(min(range(first, first + tries), key=split))


def paint(model, blink=False, coat=None, form=None):
    """Paint a model's texture for a form and a coat; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    boxes = {box.name: box for part in model.parts for box in part.boxes()}
    sizes = {name: box.size for name, box in boxes.items()}
    BELLY[0] = boxes["chest"].from_[1]   # the chest's underside: the pale flank patches sit just above it
    manes = [name for name in MANES if name in sizes]   # the lioness and the cub have none
    fur_ramp, mane_ramp, cream_ramp, (fur_low, mane_low, cream_low) = COAT_RAMPS[coat]
    old = form == "old"
    grain = 1.2 if coat == "pale" else 0.6                      # the pale ramps are shorter: on() presses the steps together
    coat_rule = lambda p: fur(p, grain) - 0.3 * old             # the old male's coat a little duller
    if form == "young":   # its short legs and low back would sit at the dark end of the height shading
        coat_rule = lambda p: fur(p, grain * 0.7) + 0.6
    top = 5 if old else 6                                       # and without the brightest shade
    # Steps used: lion_fur 1-6, bear_fur 2-5 (old 1-4), lynx_cream 2-4, lynx_dark 1-2, goblin_eye 1: 16 colours.
    sheet.shade(fur_ramp, on(within(break_up(coat_rule, shift=0.3, speckle=0.0), fur_low, top), fur_ramp))
    # The face carries the features' colours: its fur varies less.
    sheet.shade(fur_ramp, on(within(break_up(lambda p: fur(p, grain=0.0) + 0.6, shift=0.8, speckle=0.0), 1, top), fur_ramp),
                cubes="skull", faces=["north", "east", "west", "up"])
    if form == "young":   # a step below the coat: faint spots
        sheet.shade(fur_ramp, on(within(lambda p: fur(p, grain=0.0) - 0.5, 2, top), fur_ramp), where=cub_spots)
    sheet.shade(cream_ramp, on(within(break_up(lambda p: cream(p, 1.1 if coat == "pale" else 0.7), shift=0.3, speckle=0.0), cream_low, 4), cream_ramp, base=5), where=cream_area)
    mane_rule = (lambda p: mane(p) - 1.0) if old else mane     # the old male's mane darker
    low, high = (1, 4) if old else (mane_low, 5)
    if manes:
        sheet.shade(mane_ramp, on(within(break_up(mane_rule, shift=0.4, speckle=0.0), low, high), mane_ramp), cubes=manes)
    if "beard" in sizes:   # the beard tuft: mane colours, darker at its tips, a ragged lower edge
        sheet.shade(mane_ramp, on(within(break_up(lambda p: mane_rule(p) + (p.y - 9) / 3, shift=0.6, speckle=0.0),
                                                 low, high), mane_ramp), cubes="beard")
        sheet.clear(cubes="beard", where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, seed=21) < 0.5))
        sheet.shade(fur_ramp, on(within(break_up(lambda p: 4.2 + (p.y - 15) / 6, shift=0.8, speckle=0.0), 3, 5), fur_ramp),
                    where=mane_light)
    sheet.shade(fur_ramp, on(within(break_up(lambda p: fur(p) - 0.8, shift=0.6, speckle=0.0), 1, top), fur_ramp),
                where=tail_dark)
    sheet.shade(DARK, within(break_up(lambda p: 1.5 + (p.ny > 0.5) * 0.6, shift=0.6, speckle=0.0), 1, 2), cubes="tuft")
    sheet.shade(fur_ramp, on(break_up(lambda p: 4 + (p.ny > 0.5), shift=0.5, speckle=0.0), fur_ramp), cubes=EARS)
    sheet.shade(DARK, break_up(1.4, shift=0.5, speckle=0.0), cubes="jaw", faces="up")   # the inside of the mouth, seen when it opens
    if old:
        sheet.shade(CREAM, 2, where=scars)   # one flat step: thin lines
    if not old:   # the old male's fuller mane reaches the ear tips: their backs lie against it
        sheet.feature("ear_right", "south", EAR_BACK, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "f": fur_ramp}, mirror=True)
    skull_w, muzzle_w, muzzle_h = sizes["skull"][0], sizes["muzzle"][0], sizes["muzzle"][1]
    lid = LID.replace("f2", "f1") if coat == "pale" else LID   # the pale face is as light as f2: a lid there would vanish
    sheet.feature("skull", "north", lid if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": fur_ramp},
                  at=((skull_w - 8) // 2 + 1, 0), mirror=True)
    nose = NOSE_CUB if muzzle_h == 2 else NOSES[muzzle_w]
    sheet.feature("muzzle", "north", nose, {"c": CREAM, "d": DARK, "f": fur_ramp})
    break_patches(sheet)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    for warning in sheet.warnings:
        print("texture:", warning)
    return sheet.image
