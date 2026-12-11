"""The European rabbit's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps, all reused:
  marmot_fur (8 shades, 0 dark .. 7 light): the agouti grey-brown coat, finely ticked; the dark
    ear tips and scut top; the eyes and nose
  badger_white (5): the white belly, throat, chin and scut underside, the pale eye ring and the
    paler inner ears
  skunk_black (6): the dark coat and the spotted coat's patches
  sand_cat_fur (7): the gold coat
  badger_grey (7): the salt coat, grey flecked with skunk_black
Light from the top left: tops lighter, bottoms and backs darker, the back lighter than the flanks,
one shade darker where boxes meet.

Face (from the model stage's grid): the eyes on the skull's sides at y 5..6, z -4..-3, the front
column, wrapping onto the skull's front corners; the pale ring below and behind each; the muzzle's
top row the nose, its bottom row the white chin.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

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


def is_(p, word):
    return np.char.find(p.cube.astype(str), word) >= 0


def shape(p):
    """Light and shadow from orientation, height and joints, around 0: the same for every coat."""
    v = (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 2.0 - (np.abs(p.nx) > 0.5) * 0.4 - (p.nz > 0.5) * 0.8
    v = v + (p.y - 4) / 4                                  # lighter along the back, darker to the feet
    return v - (p.joint < 1)                               # occlusion where boxes meet


def ear_tip(p):
    return is_(p, "ear") & (p.y > 9.2)


def belly(p):
    """The white underside: the body's and head's bottoms, the throat under the skull, the scut's underside."""
    under = (is_(p, "rump") | is_(p, "chest") | is_(p, "skull")) & (p.ny < -0.5)
    throat = is_(p, "chest") & (p.nz < -0.5) & (p.y < 3.5)
    scut = is_(p, "tail") & (p.ny < 0.3)
    return under | throat | scut


def agouti(p):
    """The main coat: grey-brown, finely ticked with pale tips; the ears' tips and the scut's top dark."""
    v = 5.0 + shape(p)
    v += (p.noise(1.2, seed=5) > 0.72) * 1.0               # the pale ticking, in small clumps
    v -= is_(p, "leg") * 0.4
    v += is_(p, "skull") * (p.nz > 0.5) * 1.5               # the warm, paler nape
    return np.where(ear_tip(p) | is_(p, "tail") & (p.ny >= 0.3), 1.0 + (p.ny > 0.5), v)


def snow(p):
    """All white; the ears' tips too."""
    return 2.6 + shape(p) * 0.6


def dark(p):
    """Near-black, the faint ticking kept."""
    return 2.6 + shape(p) * 0.7 + (p.noise(1.2, seed=5) > 0.8) * 0.8


def gold(p):
    """Sandy golden, the ears' tips and the scut's top a little darker."""
    v = 3.8 + shape(p)
    return np.where(ear_tip(p) | is_(p, "tail") & (p.ny >= 0.3), 1.5 + (p.ny > 0.5), v)


def salt(p):
    """Grey, ticked darker and lighter."""
    return 3.4 + shape(p) + (p.noise(1.0, seed=6) > 0.7) * 1.2


def patches(p):
    """The spotted coat's black: the ears, a patch round each eye, a stripe down the spine, spots on the flanks."""
    eye = is_(p, "skull") & (p.y > 4) & (p.z < -2.5) & (np.abs(p.x) > 0.9)
    spine = (is_(p, "rump") | is_(p, "chest")) & (np.abs(p.x) < 1.1) & (p.ny > 0.5)
    spots = (is_(p, "rump") | is_(p, "chest") | is_(p, "thigh")) & (p.noise(1.6, seed=11) > 0.62) & (p.y > 2.5)
    return is_(p, "ear") | eye | spine | spots


# coat: (ramp, rule, the belly's ramp and value)
COATS = {
    None: (FUR, agouti, WHITE, 2.8),
    "dark": (BLACK, dark, BLACK, 3.2),
    "snow": (WHITE, snow, WHITE, 2.4),
    "spotted": (WHITE, snow, WHITE, 2.4),
    "gold": (GOLD, gold, WHITE, 2.8),
    "salt": (GREY, salt, WHITE, 2.8),
}


def eyes(p):
    """The eye texel on each side, and its corner on the skull's front."""
    return is_(p, "skull") & (p.y > 5) & (p.z < -3) & ((np.abs(p.nx) > 0.5) | (p.nz < -0.5) & (np.abs(p.x) > 1))


def ring(p):
    """The pale ring below and behind the eye, on the side."""
    side = is_(p, "skull") & (np.abs(p.nx) > 0.5)
    return side & (((p.y > 4) & (p.y < 5) & (p.z < -3)) | ((p.y > 5) & (p.z > -3) & (p.z < -2)))


def paint(model, blink=False, coat=None):
    """Paint the main texture or a coat's; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    coat_ramp, rule, belly_ramp, belly_value = COATS[coat]
    sheet.shade(coat_ramp, break_up(rule, speckle=0.08))
    if coat == "spotted":
        sheet.shade(BLACK, break_up(lambda p: 2.4 + shape(p) * 0.6, shift=0.8), where=patches)
    if coat == "salt":
        sheet.shade(BLACK, lambda p: 1.0, where=lambda p: (p.grain(seed=4) > 0.9) & ~belly(p))
    sheet.shade(belly_ramp, break_up(lambda p: belly_value - (p.joint < 1), shift=1.0), where=belly)
    sheet.shade(WHITE, break_up(lambda p: 2.6 + (p.ny < -0.5) * -1.0, shift=0.6), cubes="muzzle", faces=["east", "west", "down"])
    sheet.feature("muzzle", "north", NOSE, {"f": BLACK if coat == "dark" else FUR, "w": WHITE})
    if coat not in ("snow", "dark"):
        sheet.shade(WHITE, lambda p: 3.0, where=ring)
        inner = lambda p: is_(p, "ear") & (p.nz < -0.5) & ~ear_tip(p)        # the ears' fronts, paler inside
        sheet.shade(WHITE, break_up(lambda p: 1.4, shift=0.8), where=inner)
    lid = coat_ramp if coat in ("snow", "dark", "spotted") else FUR
    if blink:
        sheet.shade(BLACK if coat == "spotted" else lid, lambda p: 2.0, where=eyes)
    else:
        sheet.shade(FUR, lambda p: 0.0, where=eyes)
    sheet.match_flush()             # the thighs' and legs' tops lie in the body's planes: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
