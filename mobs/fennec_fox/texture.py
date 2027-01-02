"""The fennec fox's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: fennec_fur (7 shades, 0 dark brown .. 6 pale sand) for the sandy coat on the back, flanks, top of the head,
ear backs and tail; lynx_cream (5) for the belly, throat, lower legs and feet, the lower face, the muzzle and the
inner ears; lynx_dark (4) for the eyes, the nose, the tail's black tip and the dark gland patch on top of the tail
root. The dark eye stripe running down the muzzle's side is fennec_fur's darkest shades.

Light from the top left; tops lighter, bottoms and backs darker, lighter along the back; one shade darker where
boxes meet; clumped noise everywhere, different on the two flanks. The coat is plain (no spots); its only
markings are the face's stripes, the tail tip and the gland patch.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("fennec_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
PINK = ramp("crocodile_tongue")   # note 6: the inner ear's bare pink skin (option D)
PINK_EARS = False

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
EARS = ["ear_right", "ear_left", "ear_tip_right", "ear_tip_left"]
BODY = ["chest", "loin"]
TAIL_ROOT = (6, 3)     # y, z of the tail's pivot (build.py)
TIP = 4.0              # texels from the root's pivot where the black tip starts: about its last 2 texels
GLAND = (1.5, 2.5)     # texels from the tail's pivot along the root's top: the dark gland patch

# Skull front, 4 x 3, from build.py's face grid; the template is its left column (x -2), mirrored to the right.
# Row 0: the eye (dark, wide open); row 1: the dark stripe starting under it, beside the muzzle; row 2: the pale cheek.
EYE = """
    d0
    f1
    c3
"""
LID = """
    f2
    f1
    c3
"""
# Muzzle front, 2 x 2: the black nose on top, the pale chin and lips below.
NOSE = """
    d0 d1
    c3 c2
"""
GRAIN = 20   # the seed of the clumps, the one with the smallest plain patches


def clumps(p):
    """The coat's grain: calm clumps of 2-5 texels a step darker or lighter, over seams and parts alike."""
    n = p.noise(2.0, seed=GRAIN)
    return 1.0 * (n > 0.6) - 1.0 * (n < 0.4)


def nape(p):
    """The hindmost column of the skull's sides: it lies in one plane with the chest and the neck, so it is painted
    as they are."""
    return (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (p.z > -3)


def fur(p, mottle=0.6, paler=0.0):
    """The sandy coat everywhere: orientation, height, joints; paler lifts it for the kit's lighter, softer coat."""
    base = 3.6 + paler * np.where(p.ny > 0.5, 0.6, 1.0)
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base += (np.abs(p.nx) > 0.5) * 0.5               # flanks pale: the desert coat has little contrast
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 6) / 6                            # lighter along the back, darker towards the belly
    trunk = np.isin(p.cube, BODY + ["neck", "skull"])    # one calm coat; the neck's hidden end slides out of the chest
    base -= 0.5 * ((p.joint < 1) & (p.y > 1) & ~trunk)   # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(4.0, seed=3) - 0.5)    # soft mottling, broad clouds
    return base + 0.8 * clumps(p)


def cream_area(p):
    """The pale underside and lower face: belly, the lowest row of the flanks, throat, lower legs and feet, the
    skull's lower rows and chin, the muzzle but its top."""
    body = np.isin(p.cube, BODY)
    bottom = np.where(p.cube == "chest", 3, 4)       # each body box's lowest y
    belly = body & ((p.ny < -0.5) | ((p.y < bottom + 1) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < 6)
    legs = np.isin(p.cube, LEGS) & (p.y < np.where(p.z < 0, 2, 3))     # the front ones lower: they come through the breast in the run
    neck = (p.cube == "neck") & ((p.ny < -0.5) | ((p.nz < -0.5) & (p.y < 5)))
    skull = p.cube == "skull"
    face = skull & (((p.nz < -0.5) & (p.y < 7)) | (p.ny < -0.5) | ((np.abs(p.nx) > 0.5) & (p.y < 6) & ~nape(p)))
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    under_tail = np.isin(p.cube, ["tail", "tail_tip"]) & (p.ny < -0.5)
    return belly | throat | neck | legs | face | muzzle | under_tail


def cream(p):
    return np.clip(2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.5 + (p.y - 4) / 8 + 0.7 * clumps(p), 1.0, 4.0)


def tail_dist(p):
    return np.hypot(p.y - TAIL_ROOT[0], p.z - TAIL_ROOT[1])


def tail_tip(p):
    return np.isin(p.cube, ["tail", "tail_tip"]) & (tail_dist(p) > TIP)


def gland(p):
    d = tail_dist(p)
    return (p.cube == "tail") & (p.ny > 0.5) & (d > GLAND[0]) & (d < GLAND[1])


def stripe(p):
    """The dark stripe from the eye down the muzzle's side: the top row of the muzzle's sides."""
    return (p.cube == "muzzle") & (np.abs(p.nx) > 0.5) & (p.fy == 0)


def inner_ear(p):
    """The ear's front: long pale hairs inside a sandy rim along the outer edge and the tip (the topmost row of the
    ear's top box). On a front face column 0 is the mob's right side, so the outer edge is column 0 on the right ear
    and the last column on the left one."""
    ear = np.isin(p.cube, EARS) & (p.nz < -0.5)
    outer = np.where(p.x > 0, p.fx == 0, p.fx == p.fw - 1)
    tips = ["ear_tip_right", "ear_tip_left"] if np.any(np.char.find(p.cube.astype(str), "ear_tip") >= 0) else EARS
    top = np.isin(p.cube, tips) & (p.fy == 0)
    return ear & ~outer & ~top


def ear_skin(p):
    """The bare skin deep in the ear (option D): its front but the outer column and the top row."""
    return inner_ear(p)


def ear_rim(p):
    """The ear front's rim of long pale hairs (option D): the outer column and the top row."""
    return np.isin(p.cube, EARS) & (p.nz < -0.5) & ~inner_ear(p)


def paint(model, blink=False, pink_ears=PINK_EARS, form=None):
    """Paint the main texture; with blink=True the same with the eyes shut. pink_ears: note 6's cream rim and pink
    skin inside the ear instead of the sandy rim and pale hairs."""
    sheet = Sheet(model.read())
    young = form == "young"
    paler = 1.0 if young else 0.0                     # the kit's coat: paler and softer (kit.jpg)
    sheet.shade(FUR, break_up(lambda p: fur(p, mottle=0.4, paler=paler), shift=0.3))
    # The face carries the features' colours: its fur varies less.
    sheet.shade(FUR, break_up(lambda p: fur(p, mottle=0.0, paler=paler), shift=0.3, speckle=0.0), cubes="skull",
                faces=["north", "east", "west"], where=lambda p: ~nape(p))
    sheet.shade(CREAM, break_up(cream, shift=0.3, speckle=0.0), where=cream_area)
    sheet.shade(FUR, break_up(1.2, shift=0.4, speckle=0.0), where=stripe)
    sheet.shade(DARK, break_up(lambda p: 1.2 + (p.ny > 0.5) * 0.8, shift=0.5, speckle=0.0), where=tail_tip)
    sheet.shade(FUR, 0, where=gland)                  # one flat step: a small patch
    if pink_ears:
        sheet.shade(CREAM, break_up(lambda p: 3.4 + (p.y - 9) / 4, shift=0.4, speckle=0.0), where=ear_rim)
        sheet.shade(PINK, break_up(lambda p: 2.4 + (p.y - 9) / 2, shift=0.4, speckle=0.0), where=ear_skin)
    else:
        sheet.shade(CREAM, break_up(lambda p: 3.2 + (p.y - 9) / 3, shift=0.5, speckle=0.0), where=inner_ear)
    eye_row = 1 if young else 0                       # the kit's skull is a texel higher: the eyes sit a row lower
    sheet.feature("skull", "north", LID if blink else EYE, {"d": DARK, "c": CREAM, "f": FUR}, at=(0, eye_row), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK})
    sheet.match_flush()                 # the legs' top rows lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
