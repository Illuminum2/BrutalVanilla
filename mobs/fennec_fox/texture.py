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
    f4
    f1
    c3
"""
# Muzzle front, 2 x 2: the black nose on top, the pale chin and lips below.
NOSE = """
    d0 d1
    c3 c2
"""
def fur(p, mottle=0.6, paler=0.0):
    """The sandy coat everywhere: orientation, height, joints; paler lifts it for the kit's lighter, softer coat."""
    base = 3.6 + paler
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.8                       # backs
    base += (p.y - 6) / 6                            # lighter along the back, darker towards the belly
    base -= (p.joint < 1) & (p.y > 1)                # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(4.0, seed=3) - 0.5)    # soft mottling, broad clouds
    return base


def cream_area(p):
    """The pale underside and lower face: belly, the lowest row of the flanks, throat, lower legs and feet, the
    skull's lower rows and chin, the muzzle but its top."""
    body = np.isin(p.cube, BODY)
    bottom = np.where(p.cube == "chest", 3, 4)       # each body box's lowest y
    belly = body & ((p.ny < -0.5) | ((p.y < bottom + 1) & (np.abs(p.nx) > 0.5)))
    throat = (p.cube == "chest") & (p.nz < -0.5) & (p.y < 6)
    legs = np.isin(p.cube, LEGS) & ((p.y < 2.5 + p.noise(1.5, seed=5)) | (p.nz < -0.5) & (p.y < 3.5))
    skull = p.cube == "skull"
    face = skull & (((p.nz < -0.5) & (p.y < 7)) | (p.ny < -0.5) | ((np.abs(p.nx) > 0.5) & (p.y < 6)))
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    under_tail = np.isin(p.cube, ["tail", "tail_tip"]) & (p.ny < -0.5)
    return belly | throat | legs | face | muzzle | under_tail


def cream(p):
    return np.clip(2.6 + (p.ny > 0.5) - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.5 + (p.y - 4) / 8, 1.0, 4.0)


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
    paler = 0.6 if young else 0.0                     # the kit's coat: paler and softer (kit.jpg)
    sheet.shade(FUR, break_up(lambda p: fur(p, paler=paler), shift=0.8 if young else 1.0))
    # The face carries the features' colours: its fur varies less.
    sheet.shade(FUR, break_up(lambda p: fur(p, mottle=0.0, paler=paler), shift=0.8, speckle=0.0), cubes="skull",
                faces=["north", "east", "west"])
    sheet.shade(CREAM, break_up(cream, shift=0.6, speckle=0.03), where=cream_area)
    sheet.shade(FUR, break_up(1.2, shift=0.4, speckle=0.0), where=stripe)
    sheet.shade(DARK, break_up(lambda p: 1.2 + (p.ny > 0.5) * 0.8, shift=0.5, speckle=0.0), where=tail_tip)
    sheet.shade(DARK, 2, where=gland)                 # one flat step: a small patch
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
