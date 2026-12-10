"""The white hen's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white plumage; chicken_comb (new, 5 shades) for the comb,
the wattle and the bare red skin of the face around the eye; heron_bill for the yellow beak, shanks
and feet; heron_black for the eye.

Light from the top left: tops a step lighter, bottoms and backs darker, lighter higher up, one step
darker where boxes meet. The wings' lower rows are the flight feathers, a step greyer; the tail
darkens towards its tip. The face (from the face grid in build.py): the eye is one dark texel on each
side of the head at y 9, 1 texel behind the front edge, in a patch of red skin reaching to the
beak. The feet's front faces carry the three toes' dark claws, the
back face the hind toe's. Blink texture: the same sheet with the eye texel in the face's red.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")
RED = ramp("chicken_comb")
YELLOW = ramp("heron_bill")
BLACK = ramp("heron_black")

WINGS = ["wing_right", "wing_left"]
LEGS = ["leg_right", "leg_left", "foot_right", "foot_left"]
FEET = ["foot_right", "foot_left"]


def plumage(p):
    """The white plumage: orientation, height, joints. White stays mostly in the upper three
    shades; only undersides and joints reach the grey ones."""
    base = 3.5
    base += (p.ny > 0.5) * 0.3
    base -= (p.ny < -0.5) * 1.6
    base -= (p.nz > 0.5) * 0.6
    base += (p.y - 7) / 8
    base -= (p.joint < 1) * 0.8
    return base


def wing(p):
    """The folded wing: the flight feathers along its lower rows a step greyer."""
    return plumage(p) - (p.y < 5.5) * 0.9


def tail(p):
    """The tail tuft: greyer towards its tip and on its back."""
    return plumage(p) - (p.fy < 1) * 0.5 * (np.abs(p.ny) < 0.5)


def comb(p):
    """Comb, wattle and face skin: lighter on top, darker below and at the back."""
    return 2.6 + (p.ny > 0.5) * 0.9 - (p.ny < -0.5) * 1.2 - (p.nz > 0.5) * 0.6


def horn(p):
    """Beak and legs: smooth yellow, lighter on top, the shanks darker where they enter the body."""
    return 2.6 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (p.nx * np.sign(p.x) < -0.5) * 0.6 \
        - (p.joint < 1) * 0.8


def face_texels(p):
    """The bare red skin on each side of the head: the two front columns (z -5..-3) at y 8..10."""
    side = np.abs(p.nx) > 0.5
    return side & (p.y > 8) & (p.y < 10) & (p.z < -3) & (p.cube == "head")


def eye_texels(p):
    """One texel on each side of the head, 1 behind the front edge, at y 9..10."""
    side = np.abs(p.nx) > 0.5
    return side & (p.y > 9) & (p.y < 10) & (p.z > -3.8) & (p.z < -3.2)


def claws(p):
    """The claws: the front face of each foot, at the three toes' tips; the hind toe's at the back."""
    front = p.nz < -0.5
    back = p.nz > 0.5
    middle = (np.abs(np.abs(p.x) - 2.5) < 0.4)
    return front | (back & middle)


def paint(model, blink=False, form=None):
    """Paint the texture of the main model (the hen); with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(WHITE, break_up(plumage, shift=1.0, speckle=0.04))
    sheet.shade(WHITE, break_up(wing, shift=1.0, speckle=0.04), cubes=WINGS)
    sheet.shade(WHITE, break_up(tail, shift=1.0, speckle=0.04), cubes="tail")
    sheet.shade(RED, break_up(comb, shift=0.6, speckle=0.03), cubes=["comb", "wattle"])
    sheet.shade(RED, break_up(comb, shift=0.4, speckle=0.0), cubes="head", where=face_texels)
    sheet.shade(YELLOW, break_up(horn, shift=0.4, speckle=0.0), cubes=["beak"] + LEGS)
    sheet.shade(YELLOW, lambda p: 0.0, cubes=FEET, where=claws)
    sheet.shade(RED if blink else BLACK, lambda p: 2.0 if blink else 0.0, cubes="head", where=eye_texels)
    sheet.match_flush()                 # the shanks lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
