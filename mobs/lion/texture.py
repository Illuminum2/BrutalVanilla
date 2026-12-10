"""The lion's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: lion_fur (7 shades, 0 dark .. 6 light) for the tawny coat, bear_fur (7) for the mane, darker
and browner towards its back and underside, lynx_cream (5) for the belly, the insides of the legs,
the muzzle, chin and the pale marks round the eyes, lynx_dark (4) for the tail tuft, the ear backs,
the nose, the mouth line and the pupils, goblin_eye (3, amber) for the eyes. Light from the top left;
tops lighter, bottoms and backs darker, lighter along the back; one shade darker where boxes meet;
clumped noise everywhere, different on the two flanks. A lion's coat is plain: no spots on the
adult, only a soft mottling. The mane is shaggy: a stronger, coarser noise in long clumps.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("lion_fur")
MANE = ramp("bear_fur")
CREAM = ramp("lynx_cream")
DARK = ramp("lynx_dark")
EYE_RAMP = ramp("goblin_eye")

LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
MANES = ["mane", "chest_mane"]
EARS = ["ear_right", "ear_left"]

# Skull front, 8 x 7, from the model's face grid: rows 0-2 (y 18..16), the eyes on row 1 (y 17), columns 1-2 and 5-6,
# amber with the pupil on the inner side; the pale mark under each eye and the dark line from its
# inner corner down beside the nose bridge (lions have both).
EYE = """
    c3 c3
    e1 d1
    c3 d1
"""
LID = """
    c3 c3
    f3 f2
    c3 d1
"""
# Muzzle front, 6 x 3: the broad dark nose on the tawny bridge, pale whisker pads with dark
# whisker-spot rows, the mouth line at the bottom.
NOSE = """
    f4 f5 d1 d1 f5 f4
    c3 c4 d2 d2 c4 c3
    c2 d2 d1 d1 d2 c2
"""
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


def fur(p, mottle=0.4):
    """The tawny coat everywhere: orientation, height, joints."""
    base = 3.7
    base += (p.ny > 0.5) * 1.0                       # tops
    base -= (p.ny < -0.5) * 1.5                      # bottoms
    base -= (np.abs(p.nx) > 0.5) * 0.3               # sides a little down
    base -= (p.nz > 0.5) * 0.7                       # backs
    base += (p.y - 12) / 8                           # lighter along the back, darker towards the paws
    base -= (p.joint < 1) & (p.y > 1)                # occlusion where boxes meet (not at the feet)
    base += mottle * (p.noise(5.0, seed=3) - 0.5)    # broad soft clouds
    return base


def mane(p):
    """The mane: lightest framing the face and on top, darker and browner backwards and downwards."""
    base = 3.6
    base += (p.ny > 0.5) * 0.9
    base -= (p.ny < -0.5) * 1.2
    base -= (p.nz > 0.5) * 0.9
    base += (p.y - 15) / 7
    base -= np.clip((p.z + 13) / 6, 0, 1.2)          # darker towards the shoulders
    base -= (p.joint < 1) * 0.5
    base += 1.4 * (p.noise(1.6, seed=5) - 0.5)       # shaggy locks
    return base


def mane_light(p):
    """The golden rim of the mane round the face: its front, near the skull."""
    return (p.cube == "mane") & (p.nz < -0.5) & (np.abs(p.x) < 5.5) & (p.y > 10)


def cream_area(p):
    """The pale underside and face: belly, the legs' insides and paws, the muzzle, the chin."""
    body = np.isin(p.cube, ["chest", "rump"])
    belly = body & (p.ny < -0.5)
    flank_low = body & (np.abs(p.nx) > 0.5) & (p.y < 10.5) & (p.noise(1.5, seed=11) > 0.45)
    leg = np.isin(p.cube, LEGS)
    inside = leg & (((p.x > 0) & (p.nx < -0.5)) | ((p.x < 0) & (p.nx > 0.5)))   # facing the other legs
    paws = leg & (p.y < 1.5) & (p.ny < 0.5)
    muzzle = (p.cube == "muzzle") & (p.ny < 0.5)
    jaw = p.cube == "jaw"
    chin = (p.cube == "skull") & (p.ny < -0.5)
    return belly | flank_low | inside | paws | muzzle | jaw | chin


def cream(p):
    return 3.0 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.4 - (p.joint < 1) * 0.5 + (p.y - 8) / 10


def tail_dark(p):
    """The tail darkens towards the tuft: the last texels of the tip."""
    return (p.cube == "tail_tip") & (p.y < 6.5)


def paint(model, blink=False, coat=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    # Steps used: lion_fur 1-6, bear_fur 2-5, lynx_cream 2-4, lynx_dark 1-2, goblin_eye 1: 16 colours.
    sheet.shade(FUR, within(break_up(fur, shift=0.8), 1, 6))
    # The face carries the features' colours: its fur varies less.
    sheet.shade(FUR, within(break_up(lambda p: fur(p, mottle=0.0) + 0.6, shift=0.8, speckle=0.0), 1, 6),
                cubes="skull", faces=["north", "east", "west", "up"])
    sheet.shade(CREAM, within(break_up(cream, shift=1.0, speckle=0.05), 2, 4), where=cream_area)
    sheet.shade(MANE, within(break_up(mane, shift=0.8), 2, 5), cubes=MANES)
    sheet.shade(FUR, within(break_up(lambda p: 4.2 + (p.y - 15) / 6, shift=0.8, speckle=0.0), 3, 5), where=mane_light)
    sheet.shade(FUR, within(break_up(lambda p: fur(p) - 0.8, shift=0.6, speckle=0.0), 1, 6), where=tail_dark)
    sheet.shade(DARK, within(break_up(lambda p: 1.5 + (p.ny > 0.5) * 0.6, shift=0.6, speckle=0.0), 1, 2), cubes="tuft")
    sheet.shade(FUR, break_up(lambda p: 4 + (p.ny > 0.5), shift=0.5, speckle=0.0), cubes=EARS)
    sheet.feature("ear_right", "south", EAR_BACK, {"c": CREAM, "d": DARK}, mirror=True)
    sheet.feature("ear_right", "north", EAR_INNER, {"c": CREAM, "f": FUR}, mirror=True)
    sheet.feature("skull", "north", LID if blink else EYE, {"e": EYE_RAMP, "d": DARK, "c": CREAM, "f": FUR},
                  at=(1, 0), mirror=True)
    sheet.feature("muzzle", "north", NOSE, {"c": CREAM, "d": DARK, "f": FUR})
    sheet.match_flush()                 # legs' top rows lie in the body's sides: same colours, no flicker
    for warning in sheet.warnings:
        print("texture:", warning)
    return sheet.image
