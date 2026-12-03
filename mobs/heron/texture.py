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

# The cheek's side face (3 long, 1 high, z -9..-6) as seen from the mob's right
# (`ascii --cube cheeks --face east`, read back to front: the front is on the right):
# white, the yellow iris, then the black pupil in front (note 6: swapped). Mirrored onto
# the left side. The blink shuts both under the white lid.
EYE = ".. b3 k0"
EYE_BLINK = ".. p6 p6"


def has(p, word):
    return np.char.find(p.cube, word) >= 0


def orient(p, top=0.7, side=-0.3, bottom=-1.5, back=-0.8):
    """The step offset of a face from its orientation, light from the top left."""
    return ((p.ny > 0.5) * top + (np.abs(p.nx) > 0.5) * side + (p.ny < -0.5) * bottom
            + (p.nz > 0.5) * back + (p.nx < -0.5) * 0.3)   # the mob's left faces the light


def body(p):
    """Grey back and wing tops, whitish breast and belly: the white comes up the front
    of the body (z < -3) and under it (y < 9)."""
    grey = 3.6 + (p.y - 11) / 6
    pale = 5.4 + (p.y - 9) / 8
    white = (p.z < -3.2) | (p.y < 9) | (p.ny < -0.5)
    return np.where(white, pale, grey) + orient(p) - (p.joint < 1) * 0.8


def wing(p):
    """Coverts blue-grey, a step lighter along their upper edge and at the wrist's
    leading edge (the pale shoulder of the folded wing)."""
    base = 3.4 + (p.y - 10) / 5 + orient(p, top=0.8, side=0)
    base += (p.nz < -0.5) * 1.2
    return base - (p.joint < 1) * 0.6


def neck(p):
    """White neck, the sides a step greyer, the back greyer still."""
    base = 6.2 + (p.y - 15) / 10 + orient(p, top=0.5, side=-0.6, back=-0.9)
    return base - (p.joint < 1) * 0.5


def head(p):
    return 6.5 + orient(p, top=0.6, side=-0.4, back=-0.6, bottom=-1.2)


def bill(p):
    """The beak: yellow, darker along its underside, lighter on top. A bare, smooth
    material: little noise."""
    return 3.0 + (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.3


def leg(p):
    """Bare ochre shank and toes, shaded as a smooth round leg (note 8): no noise, the
    face towards the light (the mob's left) and the front lighter, the right side and
    the back darker, a gradient from dark at the ground to light under the thigh, one
    step darker where shank and toes meet. Bare skin: uniform by design."""
    face = ((p.nx < -0.5) * 0.7 + (p.nz < -0.5) * 0.3 - (p.nx > 0.5) * 0.5 - (p.nz > 0.5) * 0.8
            + (p.ny > 0.5) * 0.9 - (p.ny < -0.5) * 1.2)
    ankle = (p.y > 2) & (p.y < 5) & has(p, "shank")   # the shank's two boxes meet unseen
    return 2.1 + (p.y - 1) / 5 + face - ((p.joint < 1) & ~ankle) * 0.7


def thigh(p):
    return 4.6 + orient(p) - (p.joint < 1) * 0.8


def paint(model, blink=False, variant=None):
    """Paint the main texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    sheet.shade(PLUMAGE, break_up(lambda p: np.where(has(p, "covert") | has(p, "arm"), wing(p), body(p)), shift=1.2, speckle=0.05))
    sheet.shade(PLUMAGE, break_up(lambda p: 2.4 + orient(p) - (p.joint < 1) * 0.6, shift=1.0),
                cubes=["tail"])
    sheet.shade(PLUMAGE, break_up(neck, shift=0.4, speckle=0.01),   # soft: little contrast between neighbours (note 2)
                cubes=["neck_lower", "neck_bulge", "neck_upper"])
    sheet.shade(PLUMAGE, break_up(head, shift=0.6, speckle=0.03), cubes=["skull", "cheeks"])
    sheet.shade(BILL, break_up(bill, shift=0.4, speckle=0.02), cubes=["beak_base", "beak_tip"])

    # Wing tips: the first primaries slate, the rest black.
    sheet.shade(PLUMAGE, break_up(lambda p: 1.6 + orient(p, side=0) - (p.joint < 1) * 0.5, shift=1.0),
                where=lambda p: has(p, "primaries1"))
    sheet.shade(BLACK, break_up(lambda p: 1.4 + orient(p, side=0, top=0.5), shift=0.8, speckle=0.04),
                where=lambda p: has(p, "primaries") & ~has(p, "primaries1"))

    # Legs: the feathered thigh pale grey, the bare shank and toes ochre.
    sheet.shade(PLUMAGE, break_up(thigh, shift=0.8), where=lambda p: has(p, "thigh"))
    sheet.shade(BILL, leg, where=lambda p: has(p, "shank"))   # smooth: note 8
    # The toes a little irregular (note 9): the middle toe a third of a step lighter,
    # small noise, so the three read as separate toes.
    sheet.shade(BILL, break_up(lambda p: leg(p) + has(p, "toe_mid") * 0.35 - has(p, "hind") * 0.3,
                               shift=0.6, speckle=0.06), where=lambda p: has(p, "toe"))

    # Black: the plume and the stripe from above the eye to the nape.
    # The plume one even black (note 11): a thin plane of a single black feather, too
    # small to shade.
    sheet.shade(BLACK, 1, cubes=["plume", "plume_tip"])
    stripe = lambda p: (((np.abs(p.nx) > 0.5) & (p.y > 20)) | ((p.ny > 0.5) & (np.abs(p.x) > 1))) & (p.z > -8)
    sheet.shade(BLACK, lambda p: 1.0 + (p.ny > 0.5) * 0.8, cubes=["skull", "cheeks"], where=stripe)

    ramps = {"b": BILL, "k": BLACK, "p": PLUMAGE}
    sheet.feature("cheeks", "east", EYE_BLINK if blink else EYE, ramps, at=(0, 0), mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
