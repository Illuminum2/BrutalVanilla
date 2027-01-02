"""The European rabbit's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps, all reused:
  marmot_fur (8 shades, 0 dark .. 7 light): the calm grey-brown coat, the ears paler inside with a
    darker (not black) tip, the dark scut top; the eyes and nose
  badger_white (5): the white belly, the chest between the forelegs, chin and scut underside
  skunk_black (6): the dark coat and the spotted coat's patches, the eyes brown on them
  sand_cat_fur (7): the gold coat
  badger_grey (7): the salt coat
Light from the top left: tops lighter, bottoms and backs darker, the back lighter than the flanks,
one shade darker where boxes meet.

Face (from the model stage's grid): the eyes on the skull's sides, top row, the front
column, wrapping onto the skull's front corners, in the coat's brown all round (note 2: no pale ring); the muzzle's
top row the nose, its bottom row the white chin.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

FUR = ramp("marmot_fur")
WHITE = ramp("badger_white")
BLACK = ramp("skunk_black")
GOLD = ramp("sand_cat_fur")
GREY = ramp("badger_grey")

# Muzzle front, 2 x 2: the nose on the top row, the white chin below.
NOSE = """
    f2 f2
    w3 w3
"""


# The body being painted, set by paint(): heights from build.py's GEOM, so one rule fits the adult and the kit.
G = {}


def clumped(rule, scale=1.6, seed=1, share=0.32):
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


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def shape(p):
    """Light and shadow from orientation and height, around 0: the same for every coat."""
    v = (p.ny > 0.5) * 0.7 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
    height = np.where((p.nz < -0.5) & (is_(p, "torso") | is_(p, "front_leg")), 0.5, p.y - G["mid"])
    return v + height / 5            # lighter along the back, darker to the feet; the chest and the forelegs before it alike


def ear_tip(p):
    return is_(p, "ear") & (p.y > G["ear_top"] - 0.8)


def scut_top(p):
    return is_(p, "tail") & (p.ny >= 0.3)


def belly(p):
    """The white underside: the body's and head's bottoms, the chest between the forelegs, the scut's underside."""
    under = (is_(p, "torso") | is_(p, "skull")) & (p.ny < -0.5)
    throat = is_(p, "torso") & (p.nz < -0.5) & (np.abs(p.x) < 1) & (p.y < G["belly"] + 2)
    return under | throat | is_(p, "tail") & (p.ny < 0.3)


def agouti(p):
    """The main coat: grey-brown; the ears edged darker at the tip (a hare's are black), the scut's top dark."""
    v = 4.6 + shape(p)
    return np.where(ear_tip(p), 2.8 + (p.ny > 0.5) * 0.4, np.where(scut_top(p), 1.6, v))


def snow(p):
    """All white; the ears' tips too."""
    return 2.7 + shape(p) * 0.6


def dark(p):
    """Near-black."""
    return 2.4 + shape(p) * 0.8


def gold(p):
    """Sandy golden, the ears' tips and the scut's top a little darker."""
    return np.where(ear_tip(p) | scut_top(p), 2.0 + (p.ny > 0.5) * 0.5, 3.8 + shape(p))


def salt(p):
    """Grey."""
    return 3.4 + shape(p)


def patches(p):
    """The spotted coat's black: the ears, a patch round each eye, a stripe down the spine, a spot on each haunch and
    two of unlike size on the flanks."""
    skull = is_(p, "skull") & (p.y > G["skull"] + 1) & (p.z < G["front"] + 2) & (np.abs(p.x) > 0.9)
    torso, top = is_(p, "torso"), G["rump_top"]
    spine = torso & (np.abs(p.x) < 1) & (p.ny > 0.5)
    haunch = torso & (np.abs(p.nx) > 0.5) & (p.z > 1) & (p.y > G["belly"] + 1) & (p.y < top - 1)
    right = torso & (p.x > 1) & (p.y > top - 2) & (p.z > 2)
    left = torso & (p.x < -1) & (p.y > top - 1) & (p.z < 1)
    return is_(p, "ear") | skull | spine | haunch | right | left


# coat: (ramp, rule, the belly's ramp and value, the shut lid's shade)
COATS = {
    None: (FUR, agouti, WHITE, 2.8, 3),
    "dark": (BLACK, dark, BLACK, 3.2, 1),
    "snow": (WHITE, snow, WHITE, 2.4, 1),
    "spotted": (WHITE, snow, WHITE, 2.4, 1),
    "gold": (GOLD, gold, WHITE, 2.8, 2),
    "salt": (GREY, salt, WHITE, 2.8, 2),
}

# The ears' fronts, paler inside: (ramp, value) per coat, a step darker at the root.
INNER_EAR = {None: (FUR, 6.2), "spotted": (WHITE, 1.4), "gold": (GOLD, 5.2), "salt": (GREY, 5.2)}


def eyes(p):
    """The eye texel on each side, and its corner on the skull's front."""
    return is_(p, "skull") & (p.y > G["skull"] + 2) & (p.z < G["front"] + 1) & ((np.abs(p.nx) > 0.5) | (p.nz < -0.5) & (np.abs(p.x) > 1))


def paint(model, g, blink=False, coat=None):
    """Paint the main texture or a coat's on the body `g` (build.py's GEOM); with blink=True the eyes shut."""
    (_, ear_height, _), (_, ear_root, _) = g["ear"]
    (_, height, _), (_, belly_y, _) = g["torso"]
    _, (_, skull_y, skull_front) = g["skull"]
    G.update(mid=belly_y + 2, ear_top=ear_root + ear_height, belly=belly_y, skull=skull_y, front=skull_front,
             rump_top=belly_y + height)
    sheet = Sheet(model.read())
    coat_ramp, rule, belly_ramp, belly_value, lid = COATS[coat]
    sheet.shade(coat_ramp, clumped(rule))
    if coat == "spotted":
        sheet.shade(BLACK, clumped(lambda p: 2.4 + shape(p) * 0.6), where=patches)
    sheet.shade(belly_ramp, clumped(lambda p: belly_value - (p.ny < -0.5) * 0.5), where=belly)
    pale = BLACK if coat == "dark" else WHITE          # a black rabbit's muzzle and chin are black too
    sheet.shade(pale, lambda p: 2.4 - (p.ny < -0.5) * 0.8, cubes="muzzle", faces=["east", "west", "down"],
                where=lambda p: (p.ny < -0.5) | (p.fy == 1))
    sheet.feature("muzzle", "north", NOSE, {"f": BLACK if coat == "dark" else FUR, "w": pale})
    if coat in INNER_EAR:
        inner_ramp, value = INNER_EAR[coat]
        inner = lambda p: is_(p, "ear") & (p.nz < -0.5) & ~ear_tip(p)
        sheet.shade(inner_ramp, lambda p: value - (p.y < G["ear_top"] - 3) * 1.0, where=inner)
    if blink:
        sheet.shade(BLACK if coat == "spotted" else coat_ramp, lambda p: lid, where=eyes)
    else:
        sheet.shade(FUR, lambda p: 2.0 if coat in ("dark", "spotted") else 0.0, where=eyes)     # brown, seen on black fur
    sheet.match_flush()             # the legs' tops lie in the body's planes: same colours
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
