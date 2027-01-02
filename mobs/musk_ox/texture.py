"""The musk ox's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: boar_bristle (7 shades, 0 near-black brown .. 6 mid brown) for the coat, the paler saddle,
the muzzle, eyes, nose and hooves; boar_tusk (4 shades of cream) for the boss, the horns (their
points dark, in boar_bristle) and the pale stockings below the skirt. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the belly; one shade darker where boxes meet. The head is a shade
darker than the body, the saddle across the middle of the back two shades lighter, as on the real
animal. The guard hair hangs down the sides in locks of three shades (locks), which the skirt and the throat hair
carry on: they hang in strands of their own shade, with a ragged lower edge.

Heights and places are read from the model being painted (measures), so the same rules fit the
bull, the cow and the calf. The calf's short coat is a shade darker, without the saddle.
The season coats go round the year: winter, the fresh full coat, darkest; moult in spring, the
change between them: clumps of the dark winter coat still on, the lighter summer coat where it has
come off, and the shed underwool in a few pale tatters over the back, flanks and skirts
(boar_tusk), the calf, in its first spring, keeping its own coat; summer, the guard hair bleached by
the sun, lightest. The main coat lies between winter and summer.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("boar_bristle")
CREAM = ramp("boar_tusk")

HEAD = ("skull", "muzzle")
HUMP = ("neck", "chest", "rump")   # they grow out of each other: no dark line round them
HORNS = ("boss", "horn")   # how the names of their boxes start
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
PLANES = ("skirt_right", "skirt_left", "beard")
HOOF = 1        # the lowest row is hoof
# Each coat's shift of the coat and the hanging hair on the boar_bristle ramp, in shades; the moult
# is a mix of the two (season())
SEASON = {None: 0.0, "winter": -0.8, "summer": 0.9}
SEED = 1267   # of the clumps, chosen so that no patch of one shade grows large
BULL_TOP = 21   # the bull's shoulder height: the gradients are written for it

# Skull front, from the model stage's face grid: the eye in columns 0 and 1 (and 6, 7), the third row below
# the skull's top (the bull's y 14): the pupil outside, a pale texel inside it and a lighter brow, so it reads
# on the dark face; shut, the lid over both texels, darker than the brow and as light as the coat.
EYE = """
    b4 b4 b4
    b0 c1 b4
"""
SHUT = """
    b4 b4 b4
    b2 b2 b4
"""
EYE_YOUNG = """
    b4 b4
    b0 c1
"""
SHUT_YOUNG = """
    b4 b4
    b2 b2
"""
# Muzzle front, 6 x 5: the dark nose pad with the nostrils on row 2 (y 11), the mouth on the lowest
# row; the calf's 4 x 3.
NOSE = """
    .. .. .. .. .. ..
    .. b2 b2 b2 b2 ..
    .. b0 b1 b1 b0 ..
    .. .. .. .. .. ..
    .. .. b2 b2 .. ..
"""
NOSE_YOUNG = """
    .. b1 b1 ..
    .. b0 b0 ..
    .. .. .. ..
"""


def measures(sheet):
    """Where things are on this model: shoulder top, the saddle, the stockings' top, the skull."""
    t = sheet.texels
    chest, rump, skull = t.cube == "chest", t.cube == "rump", t.cube == "skull"
    top = float(np.ceil(t.y[chest].max()))
    front, back = float(np.floor(t.z[chest].min())), float(np.ceil(t.z[rump].max()))
    return dict(k=top / BULL_TOP, top=top, front=front, saddle=((front + back) / 2, (back - front) * 0.35, top - 4 * top / BULL_TOP),
                stocking=float(np.floor(t.y[t.cube == "skirt_right"].min())) + 1,
                skull_front=float(np.floor(t.z[skull].min())), skull_back=float(np.ceil(t.z[skull].max())),
                skull_top=float(np.ceil(t.y[skull].max())))


def season(p, coat, young):
    """The coat's shift at each texel: the moult in clumps of winter coat over the summer coat
    (the calf keeps its own coat); the hanging hair's clumps run down its strands."""
    if coat != "moult":
        return SEASON[coat]
    if young:
        return 0.0
    winter = np.where(np.isin(p.cube, PLANES), strands(p, 31) > 0, p.noise(2.5, 31) > 0.5)
    return np.where(winter, SEASON["winter"], SEASON["summer"])


def lottery(*keys):
    """A number 0..1 for each set of whole keys, the same every time."""
    value = np.sin(sum(k * f for k, f in zip(keys, (127.1, 311.7, 74.7)))) * 43758.5453
    return value - np.floor(value)


def locks(p):
    """The long guard hair in locks of three neighbouring shades, -1, 0 or 1: about two texels wide and
    twice as long, hanging down the sides, lying along the back on top; they run across the boxes' seams."""
    flat = np.abs(p.ny) > 0.5
    at = np.stack([p.x / 1.7, p.y / np.where(flat, 1.7, 3.2), p.z / np.where(flat, 2.7, 1.7)])
    cell, best, tone = np.floor(at), np.full(len(p), np.inf), np.zeros(len(p))
    for step in np.ndindex(3, 3, 3):
        near = cell + np.array(step)[:, None] - 1
        place = near + np.stack([hash_noise(SEED + axis, *near) for axis in range(3)])
        distance = ((at - place) ** 2).sum(axis=0)
        closer = distance < best
        best = np.where(closer, distance, best)
        tone = np.where(closer, np.floor(hash_noise(SEED + 3, *near) * 3) - 1, tone)
    return tone


def coat_rule(m, form, coat_name):
    young = form == "young"

    def coat(p):
        """The coat everywhere: orientation, height, the darker head, the saddle, joints, the locks."""
        k, hump, head = m["k"], np.isin(p.cube, HUMP), np.isin(p.cube, HEAD)
        base = 2.7 - young * 0.4 + season(p, coat_name, young)
        base += (p.ny > 0.5) * 0.5                       # tops
        base -= (p.ny < -0.5) * 2.0                      # bottoms
        base -= (np.abs(p.nx) > 0.5) * 0.4               # sides
        base -= (p.nz > 0.5) * 0.8                       # backs
        base += (p.y - 14 * k) / (8 * k)                 # lighter up the back, darker to the belly
        base -= head * 0.5
        if not young:
            middle, half, low = m["saddle"]
            along = np.clip(1 - np.abs(p.z - middle) / half, 0, 1)
            base += along * np.clip(p.y - low, 0, 2) * 1.1   # the saddle, fading at its ends and down the flanks
        base -= (p.joint < 1) & ~hump & ~head            # occlusion where boxes meet
        low = np.where(p.ny < -0.5, 1, 1.8 + season(p, coat_name, young))
        value = np.clip(np.round(np.maximum(base, low)), 1, 5)
        if young:
            # its neck is as wide as its skull: one plain shade over both where they overlap, so they do not flicker
            nape = (p.cube == "neck") | (p.cube == "skull") & (p.z > m["skull_back"] - 3)
            value = np.where(nape & (np.abs(p.nx) > 0.5), 1.5 + season(p, coat_name, young), value)
        return value + locks(p)
    return coat


def muzzle(p):
    """The muzzle paler than the face, the nose pad comes on top from NOSE."""
    return np.where(p.cube == "muzzle", 4.4 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) * 1.5, np.nan)


def strands(p, seed):
    """A shade per column of a hanging plane, the same down its length: strands of hair."""
    along = np.where(p.cube == "beard", p.x, p.z)
    column = np.floor(along).astype(int) + 100
    return ((column * 7919 + seed * 104729) % 5 - 2) * 0.35


def hair_rule(coat, young):
    def hair(p):
        """The hanging planes: darker roots, a shade per strand, a little lighter at the tips."""
        down = p.fy / np.maximum(p.fh - 1, 1)            # 0 at the root, 1 at the lowest row
        seed = np.where(p.x < 0, 3, 7)
        base = 1.8 + season(p, coat, young) + down * 1.0 + strands(p, seed) - (p.cube == "beard") * 0.5
        return np.clip(base, 0.6, 5.0)
    return hair


def ragged(p):
    """The planes' lowest rows thinned, other holes on each plane."""
    up = p.fh - 1 - p.fy                             # 0 on the plane's lowest row
    return (up == 0) & (p.noise(0.7, 7) < 0.45) | (up == 1) & (p.noise(0.7, 8) < 0.2)


def stocking_rule(m):
    def stocking(p):
        """The pale lower legs below the skirt, the hoof under them."""
        cream = 2.2 + (p.ny > 0.5) * 0.6 - (p.nz > 0.5) * 0.6 - (np.abs(p.nx) > 0.5) * 0.3 + (p.y - 2) / 4
        return np.where((p.y < m["stocking"]) & (p.y >= HOOF), np.clip(cream, 0.6, 3.4), np.nan)
    return stocking


def hoof(p):
    return np.where(p.y < HOOF, 0.8 + (p.ny > 0.5), np.nan)


def horn(p):
    """The boss darker where its halves part, the horns smooth and a shade darker each segment
    towards the point; lit tops, darker undersides, both sides alike."""
    name = np.asarray(p.cube, dtype=str)
    boss = np.char.startswith(name, "boss")
    groove = 1.9 + 1.6 * lottery(np.floor(np.where(np.abs(p.ny) > 0.5, p.z, p.y) + 0.01), 3)   # its ragged edge
    base = np.where(boss, 2.1 - (np.abs(p.x) < groove) * 0.9, 2.3)
    base -= np.char.startswith(name, "horn_2") * 0.3
    return np.round(base + (p.ny > 0.5) * 0.7 - (p.ny < -0.5) * 1.2 - (p.nz > 0.5) * 0.7)


def horn_point(p):
    """The horn's dark point."""
    return 1.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.6


def eye_side_rule(m, shade):
    def eye_side(p):
        """The eye's texels on each side face of the skull, in its front column, on the eye's row."""
        row = (np.abs(p.nx) > 0.5) & (p.z < m["skull_front"] + 1) & (np.floor(p.y) == m["skull_top"] - 3)
        return np.where(row, shade, np.nan)
    return eye_side


def moult(p):
    """The shed underwool: pale tatters hanging down in locks over the back, flanks and skirts, in clumps,
    none on the head, neck, legs, chest front, underside or behind the hind legs."""
    body = np.isin(p.cube, ("chest", "rump", "skirt_right", "skirt_left")) & (p.ny > -0.5) & (p.nz > -0.5) & (p.nz < 0.5)
    patch = p.noise(4, 21)
    return np.where(body & (patch > 0.77), np.round(np.clip((patch - 0.77) * 6 + (p.ny > 0.5) * 0.4, 0, 1.6)), np.nan)


def forelock(m):
    def hair(p):
        """The cow's pale woolly hair between the halves of her small boss."""
        tuft = (p.ny > 0.5) & (np.abs(p.x) < 3 + (lottery(np.floor(p.z), 3) > 0.5)) & (p.z > m["skull_front"] + 2 + (lottery(np.floor(p.x), 4) > 0.5))
        return np.where(tuft, np.round(5.4 + locks(p)), np.nan)
    return hair


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    m, young = measures(sheet), form == "young"
    have = set(sheet.texels.cube.tolist())
    sheet.shade(COAT, coat_rule(m, form, coat))
    if form == "female":
        sheet.shade(COAT, forelock(m), cubes="skull")
    sheet.shade(COAT, break_up(muzzle, shift=0.5, speckle=0.02), cubes="muzzle")
    sheet.shade(COAT, break_up(hair_rule(coat, young), shift=0.3, scale=4, speckle=0.0), cubes=list(PLANES))
    if coat == "moult" and not young:
        sheet.shade(CREAM, moult)
    sheet.shade(CREAM, break_up(stocking_rule(m), shift=0.5, speckle=0.03), cubes=list(LEGS))
    sheet.shade(COAT, hoof, cubes=list(LEGS))          # small and dark: a step on top is enough
    sheet.shade(CREAM, horn, cubes=[c for c in have if c.startswith(HORNS)])
    if not young:
        sheet.shade(COAT, horn_point, cubes=["horn_3_right", "horn_3_left"])
    sheet.feature("muzzle", "north", NOSE_YOUNG if young else NOSE, {"b": COAT})
    eye = (SHUT_YOUNG if blink else EYE_YOUNG) if young else (SHUT if blink else EYE)
    sheet.feature("skull", "north", eye, {"b": COAT, "c": CREAM}, at=(0, 1), mirror=True)
    sheet.shade(COAT, eye_side_rule(m, 2.0 if blink else 0.0), cubes="skull")
    sheet.clear(cubes=list(PLANES), where=ragged)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
