"""The walrus's texture, painted by rules in model space (docs/texturing.md).

Ramps: walrus_skin (7 shades, 0 dark .. 6 light) for the skin and the whisker bristles, boar_tusk (4)
for the tusks, boar_bristle for the eyes and nostrils. Light from the top;
darker to the belly, at the joints and on the flippers. The body is a few whole boxes, so the
walrus's skin is painted on them, smooth (note 5): soft creases round the flanks, a few lit bosses
on the bull's neck and shoulders, the bristled whisker pad.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

SKIN = ramp("walrus_skin")
TUSK = ramp("boar_tusk")
DARK = ramp("boar_bristle")

TUSKS = ["tusk_right", "tusk_left"]
TRUNK = ["chest", "rump", "hips", "neck"]
LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
FLIPPERS = ["front_flipper_right", "front_flipper_left", "hind_flipper_right", "hind_flipper_left"]

# Per form, from build.py's tables. eye: one dark texel on each side of the skull, 2 rows below its
# top and 1 behind its front (the bull's skull top 19, front -23), a darker lid row above it;
# nostril: the whisker pad's front row (z) and the slits' x; whisker: the pad's rows below this y;
# base: the skin's shade at y 10; bosses: the bull's lit lumps on neck and shoulders; folds: the creases.
FORMS = {
    None: dict(eye=(16, -22), nostril=(-26, (-3, 2)), whisker=13, bristle=4, base=3.3, low=1.5, high=5.4, bosses=True, folds=True),
    # The cow: the same skin, no bosses.
    "female": dict(eye=(14, -20), nostril=(-24, (-3, 2)), whisker=11, bristle=4, base=3.3, low=1.5, high=5.4, bosses=False, folds=True),
    # The calf: dark brown and smooth (a calf's skin is covered in short hair and not yet creased),
    # 1.5 steps darker; the eye 1 row higher on its small skull.
    "young": dict(eye=(9, -13), nostril=(-16, (-2, 1)), whisker=8, bristle=2, base=1.8, low=0.6, high=3.6, bosses=False, folds=False),
}
F = FORMS[None]          # the form being painted: paint() sets it


def skin(p):
    # Lighter and warmer overall (note 7): the large areas sit on steps 3 and 4, the warm tans.
    value = F["base"] + (p.y - 10) / 12
    value += 0.5 * (p.ny > 0.5) - 1.0 * (p.ny < -0.5) - 0.3 * (p.nz > 0.5)
    value -= 0.8 * (p.joint < 1)
    value -= 0.6 * np.isin(p.cube, LEGS) + 0.9 * np.isin(p.cube, FLIPPERS)
    trunk = np.isin(p.cube, TRUNK)
    # The bull's bosses: a few broad lit lumps on the neck and the front of the chest, no dark rim.
    shoulders = trunk & (p.z < -6) & (p.y > 10)
    value += F["bosses"] * shoulders * 0.5 * (p.noise(2.5, 4) > 0.7)
    # A faint, broad mottling; the skin is smooth, not spotted (notes 5 and 7).
    value += 0.25 * (p.noise(6, 33) - 0.5)
    value += (p.ny > 0.5) * 0.6 * (p.noise(3, 41) - 0.5)
    return np.clip(value, F["low"], F["high"])


def fold(p):
    """Folds running round the body over the flanks and the back, gently wavy, 7 texels apart: a core
    2 texels wide a step darker than the skin under it, and on each side a texel where about half the
    texels take that step, so the fold fades out instead of ending hard (notes 7 and 8). Painted after
    the skin, not dithered by break_up."""
    # Only on faces along the body: a face looking forward or back has one z, so it would be one fold.
    trunk = np.isin(p.cube, TRUNK) & (p.ny > -0.5) & (np.abs(p.nz) < 0.5)
    phase = (p.z + 1.5 * p.noise(6, 11)) % 7
    core = phase < 2
    edge = ((phase >= 2) & (phase < 3)) | (phase >= 6)
    return F["folds"] & trunk & (core | edge & (p.grain(13) < 0.5))


def tusk(p):
    """Yellowed at the root in the muzzle, worn white to the tip."""
    return 3.3 - 0.2 * (p.y - 1) + 0.3 * (p.nz < -0.5)


def whisker(p):
    """The bristles on the whisker pad's front and sides, staggered rows below its top row: skin a step
    lighter, no white (note 6)."""
    grid = (np.floor(p.x) + np.floor(p.y) + np.floor(p.z)) % 2 == 0
    return (p.cube == "muzzle") & (p.ny < 0.5) & (p.y < F["whisker"]) & grid & (p.grain(7) > 0.25)


def eye(p, blink):
    side = np.abs(p.nx) > 0.5
    eye_y, eye_z = F["eye"]
    here = side & (np.floor(p.y) == eye_y) & (np.floor(p.z) == eye_z)
    return here


def lid(p):
    side = np.abs(p.nx) > 0.5
    eye_y, eye_z = F["eye"]
    return side & (np.floor(p.y) == eye_y + 1) & (np.abs(np.floor(p.z) - eye_z) <= 1)


def nostril(p):
    """Two slits on top of the whisker pad, at its front edge."""
    front, xs = F["nostril"]
    return (p.cube == "muzzle") & (p.ny > 0.5) & (p.z < front + 1) & np.isin(np.floor(p.x), xs)


def paint(model, form=None, blink=False):
    """Paint the texture of the main model or a form; with blink=True the same with the eyes shut."""
    global F
    F = FORMS[form]
    sheet = Sheet(model.read())
    sheet.shade(SKIN, break_up(skin, shift=0.4, scale=6, speckle=0.01))
    sheet.shade(SKIN, lambda p: np.floor(skin(p)) - 1, where=fold)
    if form != "young":
        sheet.shade(TUSK, break_up(tusk, shift=0.4, speckle=0.02), cubes=TUSKS)
    sheet.shade(SKIN, lambda p: F["bristle"] + 0 * p.y, where=whisker)
    sheet.shade(DARK, lambda p: 1 + 0 * p.y, where=nostril)
    sheet.shade(SKIN, lambda p: 1.2 + 0 * p.y, cubes=["skull"], where=lid)
    if blink:
        sheet.shade(SKIN, lambda p: 1.8 + 0 * p.y, cubes=["skull"], where=lambda p: eye(p, blink))
    else:
        sheet.shade(DARK, lambda p: 0.5 + 0 * p.y, cubes=["skull"], where=lambda p: eye(p, blink))
    sheet.match_flush()                 # boxes lying in one plane get the same colours: no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
