"""The musk ox's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: boar_bristle (7 shades, 0 near-black brown .. 6 mid brown) for the coat, the paler saddle,
the muzzle, eyes, nose and hooves; boar_tusk (4 shades of cream) for the boss, the horns with their
tips and the pale stockings below the skirt. Light from the top left; tops lighter, bottoms and
backs darker; darker towards the belly; one shade darker where boxes meet. The head is a shade
darker than the body, the saddle across the middle of the back two shades lighter, as on the real
animal. The skirt and the throat hair hang in strands of their own shade, with a ragged lower edge.

Heights and places are read from the model being painted (measures), so the same rules fit the
bull, the cow and the calf. The calf's short coat is a shade darker, without the saddle.
The season coats go round the year: winter, the fresh full coat, darkest; moult in spring, the
change between them: clumps of the dark winter coat still on, the lighter summer coat where it has
come off, and the shed underwool in a few pale ragged patches over the back, flanks and skirts
(boar_tusk), the calf, in its first spring, keeping its own coat; summer, the guard hair bleached by
the sun, lightest. The main coat lies between winter and summer.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("boar_bristle")
CREAM = ramp("boar_tusk")

HEAD = ("skull", "muzzle")
HORNS = ("boss_right", "boss_left", "horn_right", "horn_left", "horn_tip_right", "horn_tip_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
PLANES = ("skirt_right", "skirt_left", "beard")
HOOF = 1        # the lowest row is hoof
# Each coat's shift of the coat and the hanging hair on the boar_bristle ramp, in shades; the moult
# is a mix of the two (season())
SEASON = {None: 0.0, "winter": -0.8, "summer": 0.9}
BULL_TOP = 21   # the bull's shoulder height: the gradients are written for it

# Skull front, from the model stage's face grid: the eye in columns 0 and 7, the third row below
# the skull's top (the bull's y 14), a lighter brow row above it so it reads on the dark face; shut,
# the lid in the brow's shade. The calf's is one texel wide.
EYE = """
    b4 b4
    b0 b2
"""
SHUT = """
    b4 b4
    b3 b3
"""
EYE_YOUNG = """
    b4
    b0
"""
SHUT_YOUNG = """
    b4
    b3
"""
# Muzzle front, 6 x 5: the dark nose pad with the nostrils on row 2 (y 11), the mouth on the lowest
# row; the calf's 4 x 3.
NOSE = """
    .. b1 b1 b1 b1 ..
    .. b0 b1 b1 b0 ..
    .. .. b1 b1 .. ..
    .. .. .. .. .. ..
    .. .. b1 b1 .. ..
"""
NOSE_YOUNG = """
    b1 b1 b1 b1
    b0 b1 b1 b0
    .. b1 b1 ..
"""


def measures(sheet):
    """Where things are on this model: shoulder top, the saddle, the stockings' top, the skull."""
    t = sheet.texels
    chest, rump, skull = t.cube == "chest", t.cube == "rump", t.cube == "skull"
    top = float(np.ceil(t.y[chest].max()))
    front, back = float(np.floor(t.z[chest].min())), float(np.ceil(t.z[rump].max()))
    return dict(k=top / BULL_TOP, top=top, saddle=((front + back) / 2, (back - front) * 0.35, top - 4 * top / BULL_TOP),
                stocking=float(np.floor(t.y[t.cube == "skirt_right"].min())) + 1,
                skull_front=float(np.floor(t.z[skull].min())), skull_top=float(np.ceil(t.y[skull].max())))


def season(p, coat, young):
    """The coat's shift at each texel: the moult in clumps of winter coat over the summer coat
    (the calf keeps its own coat); the hanging hair's clumps run down its strands."""
    if coat != "moult":
        return SEASON[coat]
    if young:
        return 0.0
    winter = np.where(np.isin(p.cube, PLANES), strands(p, 31) > 0, p.noise(2.5, 31) > 0.5)
    return np.where(winter, SEASON["winter"], SEASON["summer"])


def coat_rule(m, young, coat_name):
    def coat(p):
        """The coat everywhere: orientation, height, the darker head, the saddle, joints."""
        k = m["k"]
        base = 2.6 - young * 0.4 + season(p, coat_name, young)
        base += (p.ny > 0.5) * 0.5                       # tops
        base -= (p.ny < -0.5) * 2.0                      # bottoms
        base -= (np.abs(p.nx) > 0.5) * 0.4               # sides
        base -= (p.nz > 0.5) * 0.8                       # backs
        base += (p.y - 14 * k) / (8 * k)                 # lighter up the back, darker to the belly
        base -= np.isin(p.cube, HEAD) * 0.6
        if not young:
            middle, half, low = m["saddle"]
            along = np.clip(1 - np.abs(p.z - middle) / half, 0, 1)
            base += along * np.clip(p.y - low, 0, 2) * 1.1   # the saddle, fading at its ends and down the flanks
        base -= p.joint < 1                              # occlusion where boxes meet
        return np.clip(base, 0.6, 5.6)                   # inside the ramp, so break_up still varies it
    return coat


def muzzle(p):
    """The muzzle paler than the face, the nose pad comes on top from NOSE."""
    return np.where(p.cube == "muzzle", 3.6 + (p.ny > 0.5) * 0.5 - (p.ny < -0.5) * 1.5, np.nan)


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
    """The boss dull, the horns and their tips smoother and lighter on top (note 2: the tips in the horns' colour)."""
    boss = np.char.startswith(np.asarray(p.cube, dtype=str), "boss")
    return np.where(boss, 1.8, 2.4) + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 0.8 - (p.nz > 0.5) * 0.5


def eye_side_rule(m):
    def eye_side(p):
        """The eye's texels on each side face of the skull, in its front column, on the eye's row."""
        row = (np.abs(p.nx) > 0.5) & (p.z < m["skull_front"] + 1) & (np.floor(p.y) == m["skull_top"] - 3)
        return np.where(row, 0.0, np.nan)
    return eye_side


def moult(p):
    """The shed underwool: pale ragged patches over the back, flanks and skirts, clumped and
    broken up, none on the head, legs or underside."""
    body = np.isin(p.cube, ("chest", "rump", "skirt_right", "skirt_left")) & (p.ny > -0.5)
    patch = p.noise(2.5, 21)
    return np.where(body & (patch > 0.76), 0.3 + (patch - 0.76) * 6 + (p.ny > 0.5) * 0.5, np.nan)   # mostly the two darker steps


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    m, young = measures(sheet), form == "young"
    have = set(sheet.texels.cube.tolist())
    sheet.shade(COAT, break_up(coat_rule(m, young, coat), shift=0.8, scale=4, speckle=0.03))
    sheet.shade(COAT, break_up(muzzle, shift=0.5, speckle=0.02), cubes="muzzle")
    sheet.shade(COAT, break_up(hair_rule(coat, young), shift=0.3, scale=4, speckle=0.0), cubes=list(PLANES))
    if coat == "moult" and not young:
        sheet.shade(CREAM, break_up(moult, shift=0.6, scale=2, speckle=0.05))
    sheet.shade(CREAM, break_up(stocking_rule(m), shift=0.5, speckle=0.03), cubes=list(LEGS))
    sheet.shade(COAT, hoof, cubes=list(LEGS))          # small and dark: a step on top is enough
    sheet.shade(CREAM, break_up(horn, shift=0.4, speckle=0.02), cubes=[c for c in HORNS if c in have])
    sheet.feature("muzzle", "north", NOSE_YOUNG if young else NOSE, {"b": COAT})
    eye = (SHUT_YOUNG if blink else EYE_YOUNG) if young else (SHUT if blink else EYE)
    sheet.feature("skull", "north", eye, {"b": COAT}, at=(0, 1), mirror=True)
    if not blink:
        sheet.shade(COAT, eye_side_rule(m), cubes="skull")
    sheet.clear(cubes=list(PLANES), where=ragged)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
