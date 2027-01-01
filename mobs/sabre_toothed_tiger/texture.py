"""The sabre-toothed tiger's texture, painted by rules in model space (docs/mobs/texturing.md).

Nobody knows Smilodon's colour, so the main coat is plain (idea.md): tawny brown, lighter along
the back where the light falls and darker towards the paws, the cream belly, throat, inner legs,
lower cheeks and chin, the ivory sabres, amber eyes, a dark nose and the bob's dark tip. Starts
from the tiger's texture (mob/tiger, PR #124) without its stripes.

Ramps: lynx_fur (7 shades, 0 dark .. 6 light) for the coat, lynx_cream (5) for the pale parts,
lynx_dark (4, warm near-black) for the nose, mouth, pupils, ear rims and the tail tip, boar_tusk (4)
for the sabres, goblin_eye (3, amber) for the eyes. Light from the top left; tops lighter, bottoms
and backs darker; one shade darker where boxes meet; calm clumps of a few texels over all of it. The spots of the spotted coat and the cub are drawn by hand as maps.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lynx_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
TUSK = ramp("boar_tusk")
EYE_RAMP = ramp("goblin_eye")
GREY = ramp("lynx_fur_grey")   # the winter coat; the old animal's muzzle

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
NECK = ["neck"]
SABRES = ["sabre_right", "sabre_left"]

# The model's measures (build.py passes them; these are the adult's): the withers, half the chest's
# width, the chest's and the rump's undersides, the skull's front and underside, the tail's pivot
# (y, z) and its rest pitch.
ADULT = dict(withers=16, half=5, belly=7, rump_belly=8, fore_front=-10, chest_front=-12, skull_front=-18, skull_bottom=9, tail_pivot=(12, 8),
             tail_hang=40, tail_len=4, muzzle_h=3)
G = dict(ADULT)
STYLE = dict(form=None, coat=None)

# The spots, drawn by hand ("#" dark, "o" fainter), front to back and from the withers down: the right
# flank, then the left, over chest and rump in one (the rump's top lies 2 below the withers).
FLANKS = {1: ("..##.....o.         ",
              ".##o..##...         ",
              "......#o...o#..##...",
              "#..o#.....#...o#..#.",
              "##..##..#oo#......#.",
              "......#......##.....",
              "..o#...##..o.#...#o.",
              "...#....#...........",
              "...................."),
          -1: (".....##....         ",
               ".#o..#..o#.         ",
               ".##.....##...##...o.",
               "....#o......o#...##.",
               "o#..##..##........#.",
               ".#......#o..##..o...",
               "....##.......#..##..",
               ".#...#..#o..........",
               "....................")}
CUB_FLANKS = {1: ("..#..o#      ",
                  "#...#...##..#",
                  ".#o....#...o#",
                  "...##..#.#...",
                  "............."),
              -1: (".#...#.      ",
                   "..#o...#..##.",
                   "#...##...#...",
                   "#.#....o#..#.",
                   ".............")}
# Neck and head sides (front to back, from the skull's top row down), and the legs' outer sides and ends
# (front to back, from the belly down).
CHEEKS = ("......", "..#...", "...o..", "......")
NECK_SPOTS = (".....", "..o..", ".....", "...#.", ".....")
LEG_SIDE = ("....", ".#..", ".#o.", "...#", "o...", "....", "....")
LEG_END = ("....", "..#.", "....", ".o..", "....", "....", "....")

# The face: the left half of the skull's front (columns 0..3, rows y 14..9, top first), mirrored to
# the right. f the coat, c cream, e the amber eye, d dark; '..' is left as the rule painted it
# (hidden behind the muzzle, the jaw and the sabre). From the face grid in build.py.
FACE = """
    f3 f4 f4 f4
    f3 e1 d1 f4
    f3 f4 .. ..
    c2 c3 .. ..
    c2 c3 .. ..
    c1 c2 .. ..
"""
FACE_BLINK = """
    f3 f4 f4 f4
    f3 f2 f2 f4
    f3 f4 .. ..
    c2 c3 .. ..
    c2 c3 .. ..
    c1 c2 .. ..
"""
# The muzzle's front, 4 x 3 (y 12..10): the dark nose pad on top, cream whisker pads, the dark mouth
# corners over the sabres (note 3: they hang out of the mouth; note 4: not a bar across).
NOSE = """
    c3 d1 d1 c3
    c3 c2 c2 c3
    d1 c2 c2 d1
"""
NOSE_CUB = """
    c3 d1 d1 c3
    d1 c2 c2 d1
"""   # the cub's 2-high muzzle
# The ears' fronts: a dark rim at the outer top, cream inside.
EAR_FRONT = """
    d1 c2
    c2 c3
"""


GRAIN = 27   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-6 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.3, seed=GRAIN)
    fine = p.noise(1.7, seed=GRAIN + 50)             # smaller ones in the plain ground between them
    step = 1.0 * (n > 0.56) - 1.0 * (n < 0.44)
    return step + (step == 0) * (1.0 * (fine > 0.6) - 1.0 * (fine < 0.4))


def fur(p):
    """The tawny coat everywhere: orientation, height, joints."""
    base = 3.5
    base += (p.ny > 0.5) * 0.3                       # tops, a step up with clouds of the coat left
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.2               # sides a little down
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += (p.y / G["withers"] - 0.65) * 1.5        # lighter along the back, darker to the paws
    base -= 0.6 * ((p.joint < 1) & np.isin(p.cube, LEGS) & (p.y > 2))   # under the belly
    base += 1.0 * clumps(p)
    if STYLE["coat"] == "snow":
        base += 0.8                                  # paler for snowy steppe
    if STYLE["coat"] == "spotted" or STYLE["form"] == "young":
        base = base - 1.0 * spots(p, "#o") - 0.8 * spots(p, "#")
    return base


def cell(v):
    return np.floor(v + 1e-6).astype(int)


def drawn(rows, letters, row, column):
    """The texels of a map that hold one of the letters, at these rows and columns; nothing beyond its edges."""
    grid = np.array([[ch in letters for ch in line] for line in rows])
    inside = (row >= 0) & (row < grid.shape[0]) & (column >= 0) & (column < grid.shape[1])
    return inside & grid[np.clip(row, 0, grid.shape[0] - 1), np.clip(column, 0, grid.shape[1] - 1)]


def spots(p, letters):
    """The drawn spots on the flanks, shoulders, haunches, neck, cheeks and upper legs; none on the back's
    top or the belly."""
    maps = CUB_FLANKS if STYLE["form"] == "young" else FLANKS
    side, end = np.abs(p.nx) > 0.5, np.abs(p.nz) > 0.5
    down, along = G["withers"] - 1 - cell(p.y), cell(p.z) - G["chest_front"]
    flank = np.where(p.nx > 0, drawn(maps[1], letters, down, along), drawn(maps[-1], letters, down, along))
    body = np.isin(p.cube, ["chest", "rump"]) & side & flank
    neck = np.isin(p.cube, NECK) & side & drawn(NECK_SPOTS, letters, down, along + 4)
    cheek = (p.cube == "skull") & side & drawn(CHEEKS, letters, G["skull_bottom"] + 5 - cell(p.y), cell(p.z) - G["skull_front"])
    down = G["belly"] - 1 - cell(p.y)
    leg = np.isin(p.cube, LEGS) & np.where(side, drawn(LEG_SIDE, letters, down, cell(p.z) % 4),
                                           end & drawn(LEG_END, letters, down, p.fx))
    return body | neck | cheek | leg


def scars(p):
    """The old animal's scars: two or three pale lines raking down and back over each shoulder, different
    on the two sides."""
    shoulder = (p.cube == "chest") & (np.abs(p.nx) > 0.5) & (p.z < -5) & (p.y > G["belly"] + 2)
    line = p.y + 0.8 * p.z
    first = np.where(p.x > 0, 2.0, 1.0)
    return shoulder & ((np.abs(line - first) < 0.45) | (np.abs(line - first - 3) < 0.45)
                       | ((p.x > 0) & (np.abs(line - first + 3) < 0.45)))


def grey_muzzle(p):
    """The old animal's grey: the muzzle, the jaw and the lower cheeks."""
    cheeks = (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (p.y < G["skull_bottom"] + 2)
    return np.isin(p.cube, ["muzzle", "jaw"]) | cheeks | ((p.cube == "skull") & (p.nz < -0.5) & (p.y < G["skull_bottom"] + 3))


def cream_area(p):
    """The pale underside and face: belly, inner legs and lower cheeks."""
    body = np.isin(p.cube, ["chest", "rump"])
    edge = np.where(p.cube == "rump", G["rump_belly"], G["belly"]) + 1
    belly = body & ((p.ny < -0.5) | ((p.y < edge) & (np.abs(p.nx) > 0.5) & (p.z > G["fore_front"])))   # not in front of the forelegs
    inner_leg = np.isin(p.cube, LEGS) & (p.nx * np.sign(p.x) < -0.5)        # the faces towards the other leg
    skull = p.cube == "skull"
    cheeks = skull & (np.abs(p.nx) > 0.5) & (p.y < G["skull_bottom"] + 2)
    muzzle = (p.cube == "muzzle") & (np.abs(p.nx) > 0.5) & (p.y < G["skull_bottom"] + 3)
    return belly | inner_leg | cheeks | muzzle   # jaw, chin and throat tawny: the sabres stand out (note 3)


def cream(p):
    return 2.5 + 0.7 * clumps(p) + (p.ny > 0.5) - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.6 + (p.y - 8) / 10


def sabre(p):
    """Ivory, darker at the root in the gum and on the back and inner sides, lightest down the front."""
    root = p.y > G["skull_bottom"]                  # the top texel row, next to the muzzle
    return 3.0 - 0.8 * root + 0.3 * (p.nz < -0.5) - 0.6 * (p.nz > 0.5) - 0.4 * (p.nx * np.sign(p.x) < -0.5)


def tail_tip(p):
    """The bob's dark tip: the last texel and a half along the tail, on its top and sides."""
    y0, z0 = G["tail_pivot"]
    a = np.radians(G["tail_hang"])
    arc = (p.y - y0) * -np.sin(a) + (p.z - z0) * np.cos(a)
    return (p.cube == "tail") & (arc > G["tail_len"] - 1.5) & (p.ny > -0.5)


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


def paint(model, geo=None, form=None, coat=None, blink=False):
    """Paint the texture of a model (the measures geo from build.py; None for the adult's), its form
    and coat; with blink=True the same with the eyes shut."""
    G.clear()
    G.update(geo or ADULT)
    STYLE.update(form=form, coat=coat)
    coat_ramp = GREY if coat == "winter" else FUR    # winter: thicker and greyer
    low, high = (2, 6) if coat == "snow" else (1, 5)
    sheet = Sheet(model.read())
    # Whole steps, not dithered: broad patches instead of a checker. 5 coat shades, 14 colours in all.
    sheet.shade(coat_ramp, lambda p: np.clip(np.round(fur(p)), low, high))
    sheet.shade(CREAM, lambda p: np.clip(np.round(cream(p)), 1, 3), where=cream_area)
    # The inside of the mouth, hidden at rest and seen when the jaw opens (warn, attack, roar, the yawn).
    sheet.shade(DARK, lambda p: 1.0 + 0 * p.y, where=lambda p: ((p.cube == "jaw") & (p.ny > 0.5))
                | ((p.cube == "muzzle") & (p.ny < -0.5)))
    sheet.shade(TUSK, sabre, cubes=SABRES)          # smooth ivory: no fur noise
    sheet.shade(DARK, break_up(lambda p: 1.4 + 0.6 * (p.ny > 0.5), shift=0.5, speckle=0.0), where=tail_tip)
    sheet.feature("ear_right", "north", EAR_FRONT, {"c": CREAM, "d": DARK}, mirror=True)
    face = GREY[2:] if form == "old" else CREAM      # the old animal's muzzle grey (8b857e .. d4d0c9)
    if form == "old":
        sheet.shade(face, lambda p: np.clip(np.round(cream(p)), 1, 3), where=grey_muzzle)
        sheet.shade(CREAM, lambda p: 2.0 + 0 * p.y, where=scars)
    sheet.feature("skull", "north", FACE_BLINK if blink else FACE, {"e": EYE_RAMP, "d": DARK, "c": face, "f": coat_ramp},
                  mirror=True)
    sheet.feature("muzzle", "north", NOSE if G["muzzle_h"] == 3 else NOSE_CUB, {"c": face, "d": DARK})
    break_patches(sheet)
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
