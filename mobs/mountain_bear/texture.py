"""The mountain bear's texture, painted by rules in model space (docs/texturing.md).

Ramps, all reused: bear_fur (7 shades, 0 dark .. 6 light) for the coat, a step paler than the
forest bear's, its two lightest shades also for the grizzled tips: single light hairs on the back,
shoulders, collar and head (no white: note 17); bear_muzzle (5) for the snout, and for the body
of the pale coat; boar_tusk (4, ivory) for the long pale claws; eagle_white (3 of 4) for the old
form's grey muzzle.
Light from the top left; tops lighter, bottoms and backs darker; the legs darken downwards to
near-black paws, as a grizzly's do; one shade darker where boxes meet. The fur planes get ragged
free edges of transparent texels.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
MUZZLE = ramp("bear_muzzle")
CLAW = ramp("boar_tusk")
GREY = ramp("eagle_white")      # the old form's grey muzzle

HANGING = ["ruff", "flank_fur_right", "flank_fur_left", "fringe_right", "fringe_left", "fringe_short_right", "fringe_short_left",
           "collar_right", "collar_left", "cheek_right", "cheek_left"]
LYING = ["shoulder_fur"]          # its free edge is its top row
CLAWS = [f"{kind}_{i}_{side}" for kind in ("claw", "hind_claw") for i in (1, 2, 3) for side in ("right", "left")]

# Face of the skull (8 x 7, row 0 at y 16), from the model stage's grid: the brow covers rows 0-1,
# the eyes at row 2, columns 1 and 6, under it.
EYE = """
    a0
"""
SHUT = """
    a2
"""
# Nose front (2 x 3): the dark pad.
NOSE = """
    a0 a0
    a0 a1
    a1 a1
"""
# Ear front (3 x 2): darker inside, the rim lighter.
EAR = """
    a3 a1 a3
    a2 a1 a2
"""


def legs(p):
    """True for the texels of the legs' parts (paws, thighs and tufts included)."""
    return np.char.find(p.part.astype(str), "_leg_") >= 0


def fur(p):
    """The fur everywhere: orientation, height, joints; break_up adds the clumps."""
    leg = legs(p)
    base = 3.6                                        # a step paler than the forest bear
    base += (p.ny > 0.5) * 1.0                        # tops
    base -= (p.ny < -0.5) * 1.5                       # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.4                # sides
    base -= (p.nz > 0.5) * 0.8                        # backs
    base += (p.y - 13) / 10                           # lighter up the back, darker to the belly
    base -= leg * np.clip((10 - p.y) / 10, 0, 1) * 2.6  # legs darken downwards to dark paws
    base -= (p.joint < 1) & ~(leg & (p.y > 8))        # where boxes meet, not on the legs' top rows
    return np.maximum(base, 0.8)                      # the soles stay above the ramp's end, not flat


def grizzled(p):
    """Where the pale tips grow: dense on the shoulders, back, collar and the top of the head,
    thinning down the flanks, none on the legs below the body or the face's front."""
    leg = legs(p)
    height = np.clip((p.y - 11) / 7, 0, 1)
    shoulders = np.clip((4 - p.z) / 10, 0.4, 1)       # thickest over the shoulders, thinner on the rump
    density = height * shoulders * 0.3
    ruff = np.isin(p.cube, ["collar_right", "collar_left", "cheek_right", "cheek_left", "shoulder_fur"])
    density = np.where(ruff, 0.25, density)
    clumps = p.grain(seed=32)                         # single hairs, no clumps (note 17)
    face = np.isin(p.cube, ["snout", "nose", "jaw"]) | ((p.cube == "skull") & (p.face == "north"))
    return (clumps < density) & ~leg & ~face & (p.ny > -0.5)


def tips(p):
    return 5 + (p.ny > 0.5)                           # the coat's two lightest shades


def plane(p):
    """Planes: the coat at their place, a half step lighter, with lighter tips on the free edge."""
    edge = np.where(np.isin(p.cube, LYING), p.fy == 0, p.fh - 1 - p.fy == 0)
    return fur(p) + 0.5 + edge * 0.6


def snout(p):
    return np.clip(2.4 + (p.ny > 0.5) - (p.ny < -0.5) - (np.abs(p.nx) > 0.5) * 0.5 - (p.joint < 1), 1, 3.4)


def claw(p):
    # Smooth horn: only orientation and a darker root, no clumps.
    return np.clip(2 + (p.ny > 0.5) - (p.ny < -0.5) - (p.joint < 1), 1, 3)


def within(rule, low, high):
    """`rule` broken up, kept to the steps low..high of its ramp (16 colours in all)."""
    broken = break_up(rule, shift=1.0, speckle=0.03)
    return lambda p: np.clip(broken(p), low, high)


def ragged(sheet):
    """Transparent gaps along each fur plane's free edge, different on the two sides of the mob."""
    up = lambda p: np.where(np.isin(p.cube, LYING), p.fy, p.fh - 1 - p.fy)   # 0 on the free edge
    gap = lambda p, seed: p.noise(0.7, seed)
    sheet.clear(cubes=HANGING + LYING,
                where=lambda p: (up(p) == 0) & (gap(p, 7) < 0.4) | (up(p) == 1) & (gap(p, 8) < 0.2))


def scars(p):
    """The old form's scars: a slash down the right cheek and two over the left shoulder, a
    texel wide, healed lighter than the fur."""
    cheek = (p.cube == "skull") & (p.x > 3.9) & (np.abs(p.y - (0.8 * (p.z + 15) + 11)) < 0.5) & (p.z < -11)
    shoulder = (p.x < -6.9) & (p.z > -10) & (p.z < -3) & (p.y > 10) & (p.y < 16)
    shoulder &= (np.abs(p.y - 0.6 * p.z - 17) < 0.5) | (np.abs(p.y - 0.6 * p.z - 14.5) < 0.5)
    return cheek | shoulder


def patches(p):
    """The old form's patchier coat: clumps of thin, darker fur and of faded, lighter fur."""
    thin = p.noise(2.2, seed=41) > 0.72
    faded = p.noise(2.2, seed=42) > 0.76
    return np.where(thin, fur(p) - 1.5, np.where(faded, fur(p) + 1, np.nan))


def pale(p):
    """Where the pale coat is blond: the body, and the legs down to a ragged line between y 4
    and y 8, so the blond fades into the dark legs as on real blond grizzlies (note 24)."""
    fade = 4 + 4 * (0.6 * p.noise(1.5, seed=51) + 0.4 * p.grain(seed=52))
    return ~legs(p) | (p.y > fade)


def paint(model, blink=False, coat=None, old=False):
    """Paint a texture: the main coat or `coat` ("pale"), of the main model or the old form;
    with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    body = MUZZLE if coat == "pale" else FUR      # the pale coat: blond-tan body over the dark legs
    lift = -1.2 if coat == "pale" else 0           # bear_fur's steps 1..5 onto bear_muzzle's 0..4
    sheet.shade(FUR, break_up(fur))
    if coat == "pale":
        sheet.shade(FUR, break_up(lambda p: fur(p) + 1.5), where=legs)   # lighter brown legs: no hard step
        sheet.shade(MUZZLE, break_up(lambda p: fur(p) + lift), where=pale)
    sheet.shade(body, break_up(lambda p: plane(p) + lift), cubes=HANGING + LYING)
    if old:
        sheet.shade(body, lambda p: patches(p) + lift, where=lambda p: ~legs(p))
    sheet.shade(body, (lambda p: 4) if coat == "pale" else tips, where=grizzled)
    sheet.shade(MUZZLE, within(snout, 1, 3), cubes=["snout", "jaw"])
    if old:
        sheet.shade(GREY, within(lambda p: 1 + (p.ny > 0.5) - (p.ny < -0.5), 0, 2), cubes=["snout", "jaw"])
        sheet.shade(GREY, 1, where=lambda p: np.isin(p.cube, ["brow", "skull", "cheek_right", "cheek_left"])
                    & (p.y < 15.5) & (p.grain(seed=43) < 0.35))        # grey hairs round the eyes and cheeks
        sheet.shade(MUZZLE, 3, where=scars)
    sheet.shade(FUR, lambda p: 0.6 + (p.ny > 0.5), cubes="nose")
    sheet.shade(CLAW, claw, cubes=CLAWS)
    sheet.feature("nose", "north", NOSE, {"a": FUR})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"a": FUR}, at=(1, 2), mirror=True)
    sheet.feature("ear_right", "north", EAR, {"a": FUR}, mirror=True)
    ragged(sheet)
    sheet.match_flush()                 # faces in one plane (legs' tops in the body's sides): same colours
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
