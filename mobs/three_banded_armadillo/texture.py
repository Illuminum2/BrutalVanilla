"""The armadillo's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: marmot_fur (8 shades, 0 dark .. 7 light) for the yellow-brown armour: the shell, the
legs, the head shield and the tail's rings; rhino_hide (7 shades) for the dark grey-brown skin: the
face below the head shield, the snout, ears and the belly; lynx_dark (4 shades) for the
eyes and the nose; capercaillie_horn (4 shades) for the long front claws.

Light from the top left; tops lighter, bottoms and backs darker; one shade darker where boxes
meet. The shell's ends carry calm clumps of scutes. The bands are painted round its middle and count as three:
pale rings with a dark groove between them.
"""

import numpy as np

from brutalvanilla.texture import Sheet, ramp

ARMOUR = ramp("marmot_fur")
SKIN = ramp("rhino_hide")
DARK = ramp("lynx_dark")
CLAW = ramp("capercaillie_horn")

SHELL = ["shell", "shell_crown"]
SKIN_CUBES = ["snout", "ear_right", "ear_left"]
LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]

# Snout front, 2 x 2: the dark nose pad on the top row, skin below. The pup's snout is 2 x 1: the nose pad only.
NOSE = """
    d1 d1
    s1 s1
"""
NOSE_YOUNG = """
    d1 d1
"""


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


def light(p):
    """The shading every surface shares: orientation, height."""
    value = (p.ny > 0.5) * 1.0 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz > 0.5) * 0.4
    return value + (p.y - 3) / 4


def shields(p, young=False):
    """The shell's two ends: yellow-brown in calm clumps of scutes, the pup's soft and pale."""
    return 3.4 + light(p) + young * 1.4


def in_bands(p, young=False):
    """Three pale rings and the two dark grooves between them round the shell's middle (two rings on the pup)."""
    return (np.abs(p.nz) < 0.5) & (p.ny > -0.5) & (p.z > -2) & (p.z < (1 if young else 3))


def bands(p, young=False):
    """The bands: clean, so they count."""
    groove = np.floor(p.z + 2) % 2 == 1                          # the bands begin at z -2
    return np.floor(4.9 + light(p) + young * 0.5) - groove * 2.0


def head_shield(p):
    """The plated top of the skull and its upper rim; the face below it is skin."""
    return 3.8 + light(p)


def skin(p):
    """Grey-brown skin: darker towards the feet."""
    return 2.6 + light(p) * 0.8 - (p.y < 1) * 0.6


def tail(p):
    """The armoured tail: rings, darker towards the tip."""
    ring = np.floor(p.z * 1.4) % 2
    return 3.6 + light(p) - ring * 1.0 - np.clip(p.z - 5, 0, 2) * 0.5


def within(rule, low, high):
    """The rule kept inside a few steps of its ramp, so the whole texture stays at 16 colours or fewer."""
    return lambda p: np.clip(rule(p), low, high - 0.01)


def paint(model, blink=False, coat=None, form=None):
    """Paint the main texture, or the young's (form="young": a pale soft shell); with blink=True the eyes shut."""
    sheet = Sheet(model.read())
    young = form == "young"
    sheet.shade(ARMOUR, within(clumped(lambda p: shields(p, young)), 1, 7), cubes=SHELL)
    sheet.shade(ARMOUR, within(lambda p: bands(p, young), 1, 7), cubes=SHELL, where=lambda p: in_bands(p, young))
    # The legs' tops lie in the shell's sides: its colours there, and the same brown below.
    sheet.shade(ARMOUR, within(clumped(lambda p: shields(p, young) - (p.y < 1) * 0.4), 1, 7), cubes=LEGS)
    sheet.shade(ARMOUR, within(lambda p: bands(p, young), 1, 7), cubes=LEGS,
                where=lambda p: in_bands(p, young) & (np.abs(p.nx) > 0.5) & (p.y > 1))
    sheet.shade(SKIN, clumped(lambda p: 1.6 + 0 * p.x), cubes="shell", faces="down")   # the hairy belly
    sheet.shade(SKIN, within(clumped(skin), 0, 5), cubes=SKIN_CUBES + ["skull"])
    sheet.shade(ARMOUR, within(clumped(lambda p: head_shield(p) + young * 1.4), 1, 7), cubes="skull",
                where=lambda p: (p.ny > 0.5) | (p.y > 3))
    sheet.shade(ARMOUR, within(lambda p: tail(p) + young * 1.4, 1, 7), cubes="tail")
    # The front claws: the long middle claws the animal walks on, the bottom row of the front legs.
    sheet.shade(CLAW, lambda p: 2 - (np.abs(p.nx) > 0.5), cubes=["front_leg_right", "front_leg_left"],
                where=lambda p: (p.y < 1) & (p.ny > -0.5))
    # The ears' inner side, facing forward: a shade darker.
    sheet.shade(SKIN, lambda p: 1.2, cubes=["ear_right", "ear_left"], faces="north")
    sheet.feature("snout", "north", NOSE_YOUNG if young else NOSE, {"d": DARK, "s": SKIN})
    # The eyes: small, dark, on the skull's sides at the front, in the skin row under the head shield.
    eye = lambda p: (np.abs(p.nx) > 0.5) & (p.z < -5) & (p.y > 2) & (p.y < 3)
    if blink:
        sheet.shade(SKIN, lambda p: 1.5, cubes="skull", where=eye)
    else:
        sheet.shade(DARK, lambda p: 0, cubes="skull", where=eye)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
