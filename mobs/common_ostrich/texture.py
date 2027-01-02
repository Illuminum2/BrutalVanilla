"""The common ostrich's texture (the adult male), painted by rules in model space
(docs/texturing.md).

Ramps: skunk_black (6 shades) for the body plumage and the wing coverts, eagle_white
(4 shades, grey to cream) for the wing and tail plumes,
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
GREY = ramp("rhino_hide")    # the female: grey-brown body (steps 1-4), grey neck and legs (3-6)
BUFF = ramp("bear_muzzle")   # the chick's buff down

# The plumage and the bare skin per form: (body, skin); the plumes are white in both adults.
ADULT = {None: (BLACK, SKIN), "female": (GREY, GREY[3:])}
BRISTLES = {None: 4, "female": 2}   # the shade of the body's ramp for the bristles on the crown

NECK_FEATHERS = 24   # below this height the neck's base is in the body's black feathers

# The head's side (4 long, 3 high) as seen from the mob's right (`ascii --cube skull --face
# east`: the front on the right): black lashes over a large brown eye at the front top. Shut, the
# lid comes down in the skin's darker shade and the lashes lie along its lower edge.
FACE = """
    .. k2 k2 ..
    .. e3 e1 ..
"""
FACE_BLINK = """
    .. c1 c1 ..
    .. k2 k2 ..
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
    return 2.3 + (p.y - 19) / 12 + orient(p, top=0.1, bottom=0) - (p.joint < 1) * 0.6 + (p.noise(2.0, 11) - 0.5) * 4.5


def plume(p):
    """The white plumes: on a wing its lower three rows and back four columns, ragged; the
    wing's back and bottom faces all white."""
    side = np.abs(p.nx) > 0.5
    rag = (p.fx * 7 + p.fy * 3) % 5 == 0
    edge = (p.fy >= p.fh - 3 + rag) | (along(p) >= p.fw - 4 + rag)
    return (side & edge) | (p.ny < -0.5) | (p.nz > 0.5)


def wing(p):
    return (2.6 + orient(p, side=0) + (np.abs(p.nx) > 0.5) * (p.fy == 0) * 0.6 + (p.noise(2.0, 12) - 0.5) * 4)


def white(p):
    return 2.3 + orient(p, top=0.6, side=-0.2, bottom=-1.2, back=-0.4) - (p.joint < 1) * 0.6


def skin(p):
    """Bare pinkish skin, a smooth material: little noise, a gradient from the ground up, no
    shadow at the joints: it would cut the neck into rings."""
    return 1.6 + (p.y - 8) / 14 + orient(p, top=0.6, side=-0.2, bottom=-1.0, back=-0.6)


def shank(p):
    """The scaled shank and toes: a step darker, the front's scales as lighter rows."""
    front = p.nz < -0.5
    return 0.9 + (p.y - 4) / 12 + orient(p, top=0.8, side=-0.2, bottom=-1.0, back=-0.5) + front * (p.fy % 2 == 0) * 0.9


def head(p):
    """The small head: the neck's bare pinkish skin, a step lighter (note 2: grey read as a skull)."""
    return 2.4 + orient(p, top=0.3, side=0, bottom=-1.0, back=-0.5)


def bristles(p):
    """A tuft of brown-grey bristles at the back of the crown, two texels wide."""
    behind = p.z > p.z[p.cube == "skull"].max() - 1
    return (np.abs(p.x) < 1) & (((p.ny > 0.5) & behind) | ((p.nz > 0.5) & (p.fy == 0)))


def beak(p):
    """The flat horn-coloured beak: smooth, little noise."""
    return (1.8 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.3 - (p.nz < -0.5) * 0.6)


def paint(model, blink=False, form=None):
    """Paint the texture of the male, or of a form; with blink=True the same with the eyes shut."""
    if form == "young":
        return chick(model, blink)
    BLACK, SKIN = ADULT[form]
    sheet = Sheet(model.read())
    sheet.shade(BLACK, within(break_up(plumage, shift=1.4, speckle=0.05), 1, 4), cubes="torso")
    wings = ["wing_right", "wing_left"]
    sheet.shade(BLACK, within(break_up(wing, shift=1.2, speckle=0.05), 1, 4), cubes=wings)
    sheet.shade(WHITE, break_up(white, shift=1.0, speckle=0.04), cubes=wings, where=plume)
    sheet.shade(WHITE, break_up(white, shift=1.2, speckle=0.05), cubes="tail")

    necks = ["neck_lower", "neck_upper"]
    sheet.shade(SKIN, break_up(skin, shift=0.5, speckle=0.02), cubes=necks)
    sheet.shade(BLACK, within(break_up(lambda p: plumage(p) - 0.3, shift=1.2), 1, 4), cubes=["neck_base", "neck_lower"],
                where=lambda p: (p.cube == "neck_base") | (p.y < NECK_FEATHERS + (p.noise(2) > 0.5)))
    sheet.shade(SKIN, break_up(head, shift=0.5, speckle=0.03), cubes="skull")
    sheet.shade(BLACK, BRISTLES[form], cubes="skull", where=bristles)
    sheet.shade(HORN, within(break_up(beak, shift=0.3, speckle=0.01), 1, 2), cubes="beak")

    sheet.shade(SKIN, break_up(skin, shift=0.5, speckle=0.02), where=lambda p: has(p, "thigh"))
    sheet.shade(SKIN, break_up(shank, shift=0.3, speckle=0.01), where=lambda p: has(p, "shank") | has(p, "toes"))

    ramps = {"k": BLACK, "e": EYE, "c": SKIN}
    sheet.feature("skull", "east", FACE_BLINK if blink else FACE, ramps, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image


# The chick's head side (as FACE): a large dark eye, the down around it buff.
CHICK_FACE = """
    .. e0 e1 ..
"""
CHICK_BLINK = """
    .. b2 b2 ..
"""


def down(p):
    """The chick's buff down: lighter on top, darker below, with dark brown flecks (below)."""
    return 2.4 + (p.y - 8) / 8 + orient(p, top=0.6, side=-0.2, bottom=-1.2, back=-0.5) - (p.joint < 1) * 0.6


def flecks(p):
    """Dark flecks in the down of the back and wings, the spiky tips."""
    return (p.ny > -0.5) & (p.grain(3) > 0.9)


def neck_stripes(p):
    """The dark stripes down the chick's neck: one along the back of each side, broken once; the
    throat and the nape stay buff."""
    behind = np.where(p.face == "east", p.fw - 1 - p.fx, p.fx)   # texels behind the front edge
    return (np.abs(p.nx) > 0.5) & (behind == p.fw - 1) & ~((p.cube == "neck_lower") & (p.fy == 1))


def chick(model, blink=False):
    """The chick: buff spiky down flecked dark brown, a striped neck, a large dark eye, pale legs."""
    sheet = Sheet(model.read())
    feathered = ["torso", "wing_right", "wing_left", "tail", "neck_lower", "neck_upper", "skull"]
    sheet.shade(BUFF, break_up(down, shift=1.4, speckle=0.06), cubes=feathered)
    sheet.shade(BUFF, 0, cubes=feathered[:4], where=flecks)   # single dark tips: no shading
    sheet.shade(EYE, break_up(lambda p: 0.6 + orient(p, side=0, top=0.5), shift=0.4), cubes=["neck_lower", "neck_upper"],
                where=neck_stripes)
    sheet.shade(EYE, 1, cubes="skull", where=lambda p: (p.ny > 0.5) & (p.fx == 1) & (p.fy % 2 == 0))   # a line of spots on the crown
    sheet.shade(HORN, within(break_up(beak, shift=0.3, speckle=0.01), 1, 2), cubes="beak")
    legs = lambda p: has(p, "thigh") | has(p, "shank") | has(p, "toes")
    sheet.shade(HORN, break_up(lambda p: 1.8 + (p.y - 3) / 6 + orient(p, top=0.6, side=-0.2, bottom=-1.0, back=-0.5),
                               shift=0.4, speckle=0.02), where=legs)
    sheet.feature("skull", "east", CHICK_BLINK if blink else CHICK_FACE, {"e": EYE, "b": BUFF}, at=(0, 1), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
