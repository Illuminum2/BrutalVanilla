"""The common ostrich's texture (the adult male), painted by rules in model space
(docs/texturing.md).

Ramps: skunk_black (6 shades) for the body plumage and the wing coverts, eagle_white
(4 shades, grey to cream) for the wing and tail plumes and the bristles on the crown,
crocodile_tongue (4 shades) for the bare pinkish skin of neck, thighs and shanks,
boar_tusk (4 shades) for the horn-coloured beak, panda_brown for the eye.

The real male: black body plumage, white plumes at the wing's end and edge and in the
tail, a bare pinkish neck and thighs (the Masai and North African look: the card's
pinkish neck, concept note 1), scaled shanks and two toes, a flat horn-coloured beak, a
small pinkish head with large brown eyes under dark lashes.
Light from the top left; tops lighter, bottoms and backs darker; one shade darker where
boxes meet; clumped noise, different on the two sides.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

BLACK = ramp("skunk_black")
WHITE = ramp("eagle_white")
SKIN = ramp("crocodile_tongue")
HORN = ramp("boar_tusk")
EYE = ramp("panda_brown")

NECK_FEATHERS = 23   # below this height the neck's base is in the body's black feathers

# The head's side (4 long, 3 high) as seen from the mob's right (`ascii --cube skull --face
# east`: the front on the right): black lashes over a large brown eye at the front top.
FACE = """
    .. k2 k2 ..
    .. e3 e1 ..
"""
FACE_BLINK = """
    .. k2 k2 ..
    .. c2 c2 ..
"""


def within(rule, low, high):
    """A broken-up rule kept to the steps low..high: 4 of the 6 blacks and 2 of the 4 horns,
    so the texture keeps to 16 colours in all."""
    return lambda p: np.clip(rule(p), low, high)


def has(p, word):
    return np.char.find(p.cube, word) >= 0


def orient(p, top=0.7, side=-0.3, bottom=-1.5, back=-0.8):
    """The step offset of a face from its orientation, light from the top left."""
    return ((p.ny > 0.5) * top + (np.abs(p.nx) > 0.5) * side + (p.ny < -0.5) * bottom
            + (p.nz > 0.5) * back + (p.nx < -0.5) * 0.3)   # the mob's left faces the light


def along(p):
    """Texels behind the front edge on a wing's outer and inner face."""
    return np.where(p.face == "east", p.fw - 1 - p.fx, p.fx)


def plumage(p):
    """The black body feathers, darker towards the belly and where boxes meet."""
    return 2.8 + (p.y - 19) / 8 + orient(p, top=0.1, bottom=-0.9) - (p.joint < 1) * 0.8


def plume(p):
    """The white plumes: on a wing its lower three rows and back four columns, ragged; the
    wing's back and bottom faces all white."""
    side = np.abs(p.nx) > 0.5
    rag = (p.fx * 7 + p.fy * 3) % 5 == 0
    edge = (p.fy >= p.fh - 3 + rag) | (along(p) >= p.fw - 4 + rag)
    return (side & edge) | (p.ny < -0.5) | (p.nz > 0.5)


def wing(p):
    return (2.8 + orient(p, side=0) + (np.abs(p.nx) > 0.5) * (p.fy == 0) * 0.8)


def white(p):
    return 2.3 + orient(p, top=0.6, side=-0.2, bottom=-1.2, back=-0.4) - (p.joint < 1) * 0.6


def skin(p):
    """Bare pinkish skin, a smooth material: little noise, a gradient from the ground up and
    darker where it goes into the feathers."""
    return 1.6 + (p.y - 8) / 14 + orient(p, top=0.6, side=-0.2, bottom=-1.0, back=-0.6) - (p.joint < 1) * 0.6


def shank(p):
    """The scaled shank and toes: a step darker, the front's scales as lighter rows."""
    front = p.nz < -0.5
    return 0.9 + (p.y - 4) / 12 + orient(p, top=0.8, side=-0.2, bottom=-1.0, back=-0.5) + front * (p.fy % 2 == 0) * 0.9


def head(p):
    """The small head: the neck's bare pinkish skin, a step lighter (note 2: grey read as a skull)."""
    return 2.4 + orient(p, top=0.3, side=0, bottom=-1.0, back=-0.5)


def bristles(p):
    """A few brown-grey bristles on the crown and the back of the head."""
    return ((p.ny > 0.5) | (p.nz > 0.5)) & (p.noise(1.5) > 0.6)


def beak(p):
    """The flat horn-coloured beak: smooth, little noise."""
    return (1.8 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz < -0.5) * 0.6)


def paint(model, blink=False, form=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(BLACK, within(break_up(plumage, shift=1.4, speckle=0.05), 1, 4), cubes="torso")
    wings = ["wing_right", "wing_left"]
    sheet.shade(BLACK, within(break_up(wing, shift=1.2, speckle=0.05), 1, 4), cubes=wings)
    sheet.shade(WHITE, break_up(white, shift=1.0, speckle=0.04), cubes=wings, where=plume)
    sheet.shade(WHITE, break_up(white, shift=1.2, speckle=0.05), cubes="tail")

    necks = ["neck_lower", "neck_upper"]
    sheet.shade(SKIN, break_up(skin, shift=0.5, speckle=0.02), cubes=necks)
    sheet.shade(BLACK, within(break_up(lambda p: plumage(p) - 0.3, shift=1.2), 1, 4), cubes="neck_lower",
                where=lambda p: p.y < NECK_FEATHERS + (p.noise(2) > 0.5))
    sheet.shade(SKIN, break_up(head, shift=0.5, speckle=0.03), cubes="skull")
    sheet.shade(WHITE, 0, cubes="skull", where=bristles)
    sheet.shade(HORN, within(break_up(beak, shift=0.3, speckle=0.01), 1, 2), cubes="beak")

    sheet.shade(SKIN, break_up(skin, shift=0.5, speckle=0.02), where=lambda p: has(p, "thigh"))
    sheet.shade(SKIN, break_up(shank, shift=0.3, speckle=0.01), where=lambda p: has(p, "shank") | has(p, "toes"))

    ramps = {"k": BLACK, "e": EYE, "c": SKIN}
    sheet.feature("skull", "east", FACE_BLINK if blink else FACE, ramps, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
