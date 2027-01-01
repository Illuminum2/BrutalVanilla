"""The white hen's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white plumage; chicken_comb (new, 5 shades) for the comb,
the wattle and the bare red skin of the face around the eye; heron_bill for the yellow beak, shanks
and feet; heron_black for the eye.
The rooster (form male) is painted by the same rules, the eye and face placed from his own head box.
The chick (form young) is in chick_down (new, 5 yellows), without red skin. The coat dark is the
brown hen in lynx_fur_red, the rooster in it with a black tail (heron_black), and a buff-brown chick.

Light from the top left: tops a step lighter, bottoms and backs darker, lighter higher up, one step
darker where boxes meet. The wings' lower rows are the flight feathers, a step greyer; the tail
darkens towards its tip. The face (from the face grid in build.py): the eye is one dark texel on each
side of the head at y 9, 1 texel behind the front edge, in a patch of red skin reaching to the
beak. The feet's front faces carry the dark claws. Blink texture: the same sheet with the eye texel in the face's red.
"""

import numpy as np

from brutalvanilla.build import Box
from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")
RED = ramp("chicken_comb")
YELLOW = ramp("heron_bill")
BLACK = ramp("heron_black")
BROWN = ramp("lynx_fur_red")
CHICK = ramp("chick_down")

WINGS = ["wing_right", "wing_left"]
FEET = ["foot_right", "foot_left"]
LEGS = ["leg_right", "leg_left"] + FEET


def plumage(p, top=8):
    """The plumage: orientation, height, joints. top: the body's top (8 on the hen), from which the
    height shading is scaled, so a taller rooster and a small chick shade alike. White stays mostly
    in the upper three shades; only undersides and joints reach the grey ones."""
    base = 3.5
    base -= (p.ny > 0.5) * 0.3
    base -= (p.ny < -0.5) * 1.6
    base -= (p.nz > 0.5) * 0.6
    base += (p.y - (top - 1)) / top
    base -= (p.joint < 1) * 0.8
    return base + (p.noise(1.8, 21) - 0.5) * 2.2


def comb(p):
    """Comb, wattle and face skin: lighter on top, darker below and at the back."""
    return 2.6 + (p.ny > 0.5) * 0.9 - (p.ny < -0.5) * 1.2 - (p.nz > 0.5) * 0.6


def horn(p):
    """Beak and legs: smooth yellow, lighter on top, the shanks darker where they enter the body."""
    return 2.6 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (p.nx * np.sign(p.x) < -0.5) * 0.6 \
        - (p.joint < 1) * 0.8


def head_marks(model):
    """The eye and the bare face from the head box (the face grid in build.py): the eye one texel on
    each side, its row the second from the top, its column 1 behind the front edge; the red skin
    the two front columns from the eye's row down one."""
    head = next(b for b in model.part("head").boxes() if b.name == "head")
    eye_y, front = head.to[1] - 2, head.from_[2]
    side = lambda p: (np.abs(p.nx) > 0.5) & (p.cube == "head")
    eye = lambda p: side(p) & (p.y > eye_y) & (p.y < eye_y + 1) & (p.z > front + 1) & (p.z < front + 2)
    face = lambda p: side(p) & (p.y > eye_y - 1) & (p.y < eye_y + 1) & (p.z < front + 2)
    return eye, face


def claws(p):
    """The claws: the front face of each foot box."""
    return p.nz < -0.5


# Plumage per form and coat: (ramp, offset added to the plumage rule, the tail's ramp and offset).
# The brown hen's 7-shade ramp sits half a step higher; the brown rooster has the black tail of a
# red rooster; the brown coat's chick is a buff-brown one.
PLUMAGE = {
    (None, None): (WHITE, 0.0, WHITE, 0.0),
    ("male", None): (WHITE, 0.0, WHITE, 0.0),
    ("young", None): (CHICK, 0.0, CHICK, 0.0),
    (None, "dark"): (BROWN, 0.5, BROWN, 0.5),
    ("male", "dark"): (BROWN, 1.0, BLACK, -1.3),
    ("young", "dark"): (BROWN, 2.3, BROWN, 2.3),
}


def paint(model, blink=False, form=None, coat=None):
    """Paint the texture of the main model (the hen) or a form, in the main coat or a coat; with
    blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    top = max(b.to[1] for b in model.part("body").children if isinstance(b, Box))
    coat_ramp, lift, tail_ramp, tail_lift = PLUMAGE[(form, coat)]
    cubes = {b.name for b in model.part("body").boxes()} | {b.name for b in model.part("neck").boxes()} | {b.name for b in model.part("head").boxes()}
    soft = dict(shift=1.0, speckle=0.04)
    sheet.shade(coat_ramp, break_up(lambda p: plumage(p, top) + lift, **soft))
    sheet.shade(coat_ramp, break_up(lambda p: plumage(p, top) + lift - (p.y < top - 2.5) * 0.9
                                    + (p.ny < -0.5) * 2.2, **soft),
                cubes=WINGS)
    sheet.shade(coat_ramp, lambda p: 3.1 + lift, cubes="neck")      # slides out of the body to peck: calm, no joint shade
    sheet.shade(tail_ramp, break_up(lambda p: plumage(p, top) + tail_lift
                                    - (p.fy < 1) * 0.5 * (np.abs(p.ny) < 0.5), **soft), cubes="tail")
    red = [c for c in cubes if c.startswith("comb") or c == "wattle"]
    if red:
        sheet.shade(RED, break_up(comb, shift=0.6, speckle=0.03), cubes=red)
    eye, face = head_marks(model)
    if form != "young":                 # the chick's face is downy, without the bare red skin
        sheet.shade(RED, break_up(comb, shift=0.4, speckle=0.0), cubes="head", where=face)
    sheet.shade(YELLOW, break_up(horn, shift=0.4, speckle=0.0), cubes=["beak"] + LEGS)
    if form == "young":                 # downy thighs: the shanks' tops lie in the body's sides
        sheet.shade(coat_ramp, lambda p: 2.0 + lift, cubes=["leg_right", "leg_left"], where=lambda p: p.y > 1)
    sheet.shade(YELLOW, lambda p: 0.0 if form != "young" else 2.4, cubes=FEET, where=claws)
    shut = (RED, 2.0) if form != "young" else (coat_ramp, 2.0)
    sheet.shade(shut[0] if blink else BLACK, lambda p: shut[1] if blink else 0.0, cubes="head", where=eye)
    sheet.match_flush()                 # the shanks lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
