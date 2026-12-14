"""The otter's texture, painted by rules on the model (docs/texturing.md).

Ramps: bear_fur for the dark brown coat, lynx_cream for the pale lips, chin, throat and chest,
badger_dark for the nose pad and the eyes. The cub (form "young"): its coat from squirrel_grey,
greyer, and mixed more (a larger shift and more speckle) for fluffier fur.
Tops are lighter, undersides, the back end and joints darker. Nothing is one flat colour.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

FUR = ramp("bear_fur")
CUB = ramp("squirrel_grey")
CREAM = ramp("lynx_cream")
DARK = ramp("badger_dark")

HEAD = ["neck", "skull", "muzzle"]
LEGS = [f"{end}_leg_{side}" for end in ("front", "hind") for side in ("right", "left")]

# Muzzle front, 4 x 2, from the face grid in build.py: the nose pad in the middle of the top row,
# framed by lighter fur so it does not run into the eyes above its corners.
NOSE = """
    a3 b0 b1 a3
"""


def coat(p):
    base = 2.3 + (p.y - 4) / 3                  # darker towards the belly and paws
    base += (p.ny > 0.5) * 0.9                  # tops
    base -= (p.ny < -0.5) * 1.0                 # undersides
    base -= (p.nz > 0.5) * 0.5                  # the back end
    base -= (p.joint < 1) * 0.6                 # where boxes meet
    return np.clip(base, 0.6, 4.4)


def pale(p):
    """The pale bib: lips and chin, the throat under the head, the chest's middle below the head."""
    lips = np.isin(p.cube, HEAD) & (p.y < 4) & (p.ny < 0.5)
    centre = np.abs(p.x) < 1.5 + p.noise(1.5, seed=3)        # the bib's ragged sides; the shoulders stay brown
    chest = (p.cube == "torso") & (p.nz < -0.5) & (p.y < 4) & centre
    belly = (p.cube == "torso") & (p.ny < -0.5) & (p.z < -3 + 2 * p.noise(2, seed=4)) & centre
    return lips | chest | belly


def bib(p):
    return 2.4 + (p.y - 4) / 2 - (p.ny < -0.5) * 0.8 - (p.joint < 1) * 0.5


def eyes(p, shut):
    """One texel at the skull's front top corner, seen from the front and the side."""
    front = np.min(p.z[p.cube == "skull"])      # the skull's front face, wherever the form puts the head
    at = (p.cube == "skull") & (p.y > 5) & (p.z < front + 1) & (np.abs(p.x) > 1) & (p.ny < 0.5)
    return np.where(at, 1 if shut else 0, np.nan)


def feet(p):
    """The lowest row of each leg and the soles: dark brown webbed feet."""
    return np.where(p.y < 1, 1 - (p.ny < -0.5), np.nan)


def paint(model, blink=False, form=None):
    """Paint the texture; with blink=True the same with the eyes shut."""
    sheet = Sheet(model.read())
    young = form == "young"
    fur = CUB if young else FUR
    sheet.shade(fur, break_up(coat, shift=2.2, speckle=0.12) if young else break_up(coat))
    sheet.shade(CREAM, break_up(bib, shift=1.0), where=pale)
    sheet.shade(fur, feet, cubes=LEGS)
    if blink:
        sheet.shade(fur, lambda p: np.where(np.isnan(eyes(p, True)), np.nan, 1), cubes="skull")
    else:
        sheet.shade(DARK, lambda p: eyes(p, False), cubes="skull")
    sheet.feature("muzzle", "north", NOSE, {"a": fur, "b": DARK})
    sheet.match_flush()                         # legs and body share a plane: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
