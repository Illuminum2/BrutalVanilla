"""The armadillo's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: marmot_fur (8 shades, 0 dark .. 7 light) for the yellow-brown armour: the shell, the
head shield and the tail's rings; rhino_hide (7 shades) for the dark grey-brown skin: the
face below the head shield, the snout, ears, legs and the belly; lynx_dark (4 shades) for the
eyes and the nose; capercaillie_horn (4 shades) for the long front claws.

Light from the top left; tops lighter, bottoms and backs darker; one shade darker where boxes
meet. The shields are a mosaic of small scutes: irregular darker seams from fine noise. The
bands are raised and read as three: the middle one a shade darker than the two beside it.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

ARMOUR = ramp("marmot_fur")
SKIN = ramp("rhino_hide")
DARK = ramp("lynx_dark")
CLAW = ramp("capercaillie_horn")

SHELL = ["bands", "shoulder_shield", "hip_shield"]
SKIN_CUBES = ["snout", "ear_right", "ear_left", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]

# Snout front, 2 x 2: the dark nose pad on the top row, skin below. The pup's snout is 2 x 1: the nose pad only.
NOSE = """
    d1 d1
    s1 s1
"""
NOSE_YOUNG = """
    d1 d1
"""


def light(p):
    """The shading every surface shares: orientation, height, occlusion at joints."""
    value = (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.5 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.8
    return value + (p.y - 3) / 4 - (p.joint < 1) * 1.0


def armour(p, young=False):
    """The shell: yellow-brown with darker seams between the scutes; the middle band darker. The pup's is soft
    and pale, the seams faint."""
    value = 4.2 + light(p) + young * 1.6
    seam = p.noise(0.8, seed=5) < 0.3
    value -= seam * (0.6 if young else 1.5)
    band = np.floor(p.z + 1)                         # bands z -1..2: 0, 1, 2 front to back
    on_bands = p.cube == "bands"
    if young:
        return value + on_bands * 0.4 - on_bands * (band == 1) * 0.8   # two bands only on the pup's short middle
    value += on_bands * (0.6 - (band == 1) * 1.6)    # raised, and three of them
    return value


def head_shield(p):
    """The plated top of the skull and its upper rim; the face below it is skin."""
    return 4.0 + light(p) - (p.noise(0.8, seed=6) < 0.3) * 1.2


def skin(p):
    """Grey-brown skin: darker towards the feet."""
    return 2.6 + light(p) * 0.8 - (p.y < 1) * 0.8


def tail(p):
    """The armoured tail: rings, darker towards the tip."""
    ring = np.floor(p.z * 1.4) % 2
    return 3.6 + light(p) - ring * 1.0 - np.clip(p.z - 4, 0, 2) * 0.5


def within(rule, low, high):
    """The rule kept inside a few steps of its ramp, so the whole texture stays at 16 colours or fewer."""
    return lambda p: np.clip(rule(p), low, high - 0.01)


def paint(model, blink=False, coat=None, form=None):
    """Paint the main texture, or the young's (form="young": a pale soft shell); with blink=True the eyes shut."""
    sheet = Sheet(model.read())
    young = form == "young"
    sheet.shade(ARMOUR, within(break_up(lambda p: armour(p, young), shift=1.0, speckle=0.04), 1, 7), cubes=SHELL)
    sheet.shade(SKIN, break_up(lambda p: 2.2 - (p.joint < 1), shift=0.8), cubes=SHELL, faces="down")   # the hairy belly
    sheet.shade(SKIN, within(break_up(skin, shift=0.8, speckle=0.03), 0, 4), cubes=SKIN_CUBES + ["skull"])
    sheet.shade(ARMOUR, within(break_up(lambda p: head_shield(p) + young * 1.6, shift=0.8, speckle=0.03), 1, 7), cubes="skull",
                where=lambda p: (p.ny > 0.5) | (p.y > 3))
    sheet.shade(ARMOUR, within(break_up(lambda p: tail(p) + young * 1.6, shift=0.6), 1, 7), cubes="tail")
    # The front claws: the long middle claws the animal walks on, the bottom row of the front legs.
    sheet.shade(CLAW, lambda p: 2 - (np.abs(p.nx) > 0.5), cubes=["front_leg_right", "front_leg_left"],
                where=lambda p: (p.y < 1) & (p.ny > -0.5))
    # The ears' inner side, facing forward: a shade darker.
    sheet.shade(SKIN, lambda p: 1.2, cubes=["ear_right", "ear_left"], faces="north")
    sheet.feature("snout", "north", NOSE_YOUNG if young else NOSE, {"d": DARK, "s": SKIN})
    # The eyes: small, dark, on the skull's sides at the front, in the skin row under the head shield.
    eye = lambda p: (np.abs(p.nx) > 0.5) & (p.z < -4) & (p.y > 2) & (p.y < 3)
    if blink:
        sheet.shade(SKIN, lambda p: 1.5, cubes="skull", where=eye)
    else:
        sheet.shade(DARK, lambda p: 0, cubes="skull", where=eye)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
