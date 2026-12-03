"""The grey heron's texture, painted by rules in model space (docs/texturing.md).

Ramps: heron_plumage (8 shades, 0 slate .. 5 pale grey, 6 and 7 the cream whites),
heron_black (3 shades) for the plume, the eye stripe and the wing tips,
heron_bill (5 shades, 0 olive .. 4 yellow) for the beak, the lore, the legs and feet.

The real bird: blue-grey back and folded wings, whitish neck, breast and belly, a dotted
black streak down the front of the neck (left out: note 2), a white head with a black stripe from above the
eye back to the plume, black wing tips, a yellow dagger bill, yellowish-ochre legs.
Light from the top left; tops lighter, bottoms and backs darker; one shade darker where
boxes meet; clumped noise, different on the two sides.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

PLUMAGE = ramp("heron_plumage")
BLACK = ramp("heron_black")
BILL = ramp("heron_bill")

# The head's side (5 long, 3 high) as seen from the mob's right (`ascii --cube skull --face
# east`: the front is on the right): the black stripe from above the eye back to the plume, the
# yellow iris, the black pupil in front (note 6). Mirrored onto the left side. The blink shuts
# both under the white lid.
FACE = """
    k1 k0 k1 k0 ..
    .. .. .. b3 k0
"""
FACE_BLINK = """
    k1 k0 k1 k0 ..
    .. .. .. p6 p6
"""


def has(p, word):
    return np.char.find(p.cube, word) >= 0


def orient(p, top=0.7, side=-0.3, bottom=-1.5, back=-0.8):
    """The step offset of a face from its orientation, light from the top left."""
    return ((p.ny > 0.5) * top + (np.abs(p.nx) > 0.5) * side + (p.ny < -0.5) * bottom
            + (p.nz > 0.5) * back + (p.nx < -0.5) * 0.3)   # the mob's left faces the light


def along(p):
    """Texels behind the front edge on a wing's outer and inner face (the front is right on the
    east face, left on the west one)."""
    return np.where(p.face == "east", p.fw - 1 - p.fx, p.fx)


def body(p):
    """Grey back, whitish breast and belly: the white is the front face, comes round onto the
    sides' front texel and runs under the body."""
    grey = 3.6 + (p.y - 11) / 6
    pale = 6.0 + (p.y - 9) / 8
    side = np.abs(p.nx) > 0.5
    white = (p.nz < -0.5) | (p.ny < -0.5) | (side & ((p.fy >= p.fh - 1) | (along(p) < 1)))
    return np.where(white, pale, grey) + orient(p, side=-0.6, bottom=-0.5) - (~white & (p.joint < 1)) * 0.6


def wing(p):
    """Coverts blue-grey, a step lighter along the upper edge."""
    side = np.abs(p.nx) > 0.5
    return 3.2 + orient(p, top=0.8, side=0) + (side & (p.fy == 0)) * 0.9 - (side & (p.fy == p.fh - 1)) * 0.6


def shoulder(p):
    """The black shoulder patch at the bend of the folded wing: its front, two texels long on
    top and one below."""
    side = np.abs(p.nx) > 0.5
    return (side & (p.fy >= 1) & (along(p) < np.where(p.fy == 1, 2, 1)) & (p.fy < 3)) | ((p.nz < -0.5) & (p.fy >= 1) & (p.fy < 3))


def neck(p):
    """White neck, the sides a step greyer, the back greyer still."""
    return 6.2 + (p.y - 15) / 10 + orient(p, top=-0.6, side=-0.6, bottom=0, back=-0.9)


def streak(p):
    """The streaks down the front of the neck: soft grey dashes, left and right in turn (low
    contrast: note 2)."""
    front = p.nz < -0.5
    return front & ((p.fy + (p.fx == 1) * 2) % 4 < 2)


def head(p):
    return 6.5 + orient(p, top=0.6, side=-0.4, back=-0.6, bottom=-1.2)


def bill(p):
    """The beak: yellow, darker along its underside, lighter on top. A bare, smooth
    material: little noise."""
    return 3.0 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.3


def leg(p):
    """The bare ochre leg, shaded as a smooth round leg (note 8): no noise, the face towards the
    light (the mob's left) and the front lighter, the right side and the back darker, a
    gradient from dark at the ground to light at the top. Bare skin: uniform by design."""
    face = ((p.nx < -0.5) * 0.7 + (p.nz < -0.5) * 0.3 - (p.nx > 0.5) * 0.5 - (p.nz > 0.5) * 0.8
            + (p.ny > 0.5) * 0.9 - (p.ny < -0.5) * 1.2)
    return 2.1 + (p.y - 1) / 6 + face


def toes(p):
    """The toes painted on the foot (note 9): the two columns a step apart, dark claws in front."""
    outer = np.abs(p.x) > 2
    top = p.ny > 0.5
    return 2.2 + top * np.where(outer, -0.2, 1.0) - (p.ny < -0.5) * 1.5 - (p.nz < -0.5) * 1.4


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(PLUMAGE, break_up(body, shift=1.2, speckle=0.05), cubes="torso")
    sheet.shade(PLUMAGE, break_up(lambda p: 2.4 + orient(p) - (p.joint < 1) * 0.6, shift=1.0), cubes="tail")
    sheet.shade(PLUMAGE, break_up(neck, shift=0.4, speckle=0.01), cubes=["neck_lower", "neck_upper"])
    # The neck's two boxes cross at the bend, their sides in one plane: one even shade there.
    sheet.shade(PLUMAGE, 6, cubes=["neck_lower", "neck_upper"], faces=["east", "west"])
    sheet.shade(PLUMAGE, break_up(lambda p: np.where(streak(p), 4.5, np.nan), shift=0.4, speckle=0),
                cubes=["neck_lower", "neck_upper"])
    sheet.shade(PLUMAGE, break_up(head, shift=0.6, speckle=0.03), cubes="skull")
    sheet.shade(BILL, break_up(bill, shift=0.4, speckle=0.02), cubes="bill")

    coverts, tips = ["wing_right", "wing_left"], ["wing_tip_right", "wing_tip_left"]
    sheet.shade(PLUMAGE, break_up(wing, shift=1.2, speckle=0.05), cubes=coverts)
    sheet.shade(BLACK, break_up(lambda p: 1.2, shift=0.8), cubes=coverts, where=shoulder)
    # The primaries black, slate where they come out from under the coverts.
    sheet.shade(BLACK, break_up(lambda p: 1.4 + orient(p, side=0, top=0.5), shift=0.8, speckle=0.04), cubes=tips)
    sheet.shade(PLUMAGE, break_up(lambda p: 1.2, shift=0.8), cubes=tips,
                where=lambda p: (np.abs(p.nx) > 0.5) & (along(p) < 2 - p.fy % 2))

    # Legs: the top under the belly feathered pale grey, the rest bare.
    sheet.shade(BILL, leg, where=lambda p: has(p, "shank"))
    sheet.shade(PLUMAGE, break_up(lambda p: 4.6 + orient(p), shift=0.8), where=lambda p: has(p, "shank") & (p.y > 5))
    sheet.shade(BILL, toes, cubes=["foot_right", "foot_left"])

    # The plume one even black (note 11): a thin plane of a single black feather, too small to shade.
    sheet.shade(BLACK, 1, cubes=["plume", "plume_tip"])
    sheet.shade(BLACK, lambda p: p.fx % 2, cubes="skull", faces="south", where=lambda p: p.fy == 0)
    ramps = {"b": BILL, "k": BLACK, "p": PLUMAGE}
    sheet.feature("skull", "east", FACE_BLINK if blink else FACE, ramps, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
