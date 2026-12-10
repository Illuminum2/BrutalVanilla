"""An item as it is held: its sprite one texel thick in a right arm, as a model the review page can show.

The pose is the game's own (26.3): the arm of the humanoid model, the hand transform of ItemInHandLayer and
the third-person display transform of the item model's parent, with the arm raised as the game raises an
arm that holds something. The model is for looking at, not for the game:
it is scaled so that a texel of the sprite is one unit, and the arm is grey.
"""
import io
import math

import numpy as np
from PIL import Image

from . import bbwrite, sprite
from .geometry import rotation

# The third-person right-hand display transform of the game's three flat item models: rotation in degrees,
# translation in sixteenths of a block, scale.
DISPLAY = {"generated": ((0, 0, 0), (0, 3, 1), 0.55),
           "handheld": ((0, -90, 55), (0, 4, 0.5), 0.85),
           "handheld_rod": ((0, 90, 55), (0, 4, 2.5), 0.85)}
ARM_PIVOT = (-5, 2, 0)                    # the right arm's pivot in the game's model space (y down), sixteenths
ARM_BOX = ((-8, 0, -2), (-4, 12, 2))      # the arm's box there
HAND = (1, 2, -10)                        # ItemInHandLayer's offset into the hand, after its two turns
ARM_GREY, HAND_GREY = (150, 150, 150, 255), (175, 175, 175, 255)
CELL = (4, 2)                             # the texture cell of a 1x1x1 box-UV cube
ARM_RAISE = 18                            # degrees forward: the game turns a holding arm by -pi/10 about x
HOLD, ITEM, ARM = "hold", "item", "arm"


def _game(rx: float, ry: float, rz: float) -> np.ndarray:
    """The game's rotationXYZ: about x, then y, then z, each in the turned frame (Rx . Ry . Rz)."""
    return (rotation(rx, 0, 0) @ rotation(0, ry, 0) @ rotation(0, 0, rz))[:3, :3]


def _euler(r: np.ndarray) -> tuple:
    """The Blockbench angles (R = Rz . Ry . Rx) of a rotation matrix, in degrees."""
    ry = -math.asin(max(-1.0, min(1.0, r[2, 0])))
    if abs(math.cos(ry)) < 1e-6:                     # looking along y: rx and rz turn the same way, rz takes it
        return 0.0, math.degrees(ry), math.degrees(math.atan2(-r[0, 1], r[1, 1]))
    return (math.degrees(math.atan2(r[2, 1], r[2, 2])), math.degrees(ry), math.degrees(math.atan2(r[1, 0], r[0, 0])))


def pose(held: str) -> tuple:
    """Where the item's centre is and how it is turned, in Blockbench coordinates scaled to the sprite's texels:
    (origin, rotation in degrees, the scale the arm takes)."""
    turn, shift, scale = DISPLAY[held]
    to_bb = np.diag([-1.0, -1.0, 1.0])               # the game's model space to Blockbench's, up to the height
    hand = _game(-90, 0, 0) @ _game(0, 180, 0)
    centre = np.array(ARM_PIVOT, float) + hand @ (np.array(HAND, float) + np.array(shift, float))
    origin = (to_bb @ centre + (0, 24, 0)) / scale
    return origin, _euler(to_bb @ hand @ _game(*turn)), 1 / scale


def _png(image: Image.Image) -> bytes:
    out = io.BytesIO()
    image.save(out, format="PNG")
    return out.getvalue()


def model(name: str, image: Image.Image, held: str) -> bytes:
    """The .bbmodel of the sprite (RGBA, 16x16) held as the preset says: a group `item` with a cube per texel,
    named t_<x>_<y> (x from the left, y from the top of the sprite), and a group `arm`, both in the group `hold`."""
    origin, turn, grow = pose(held)
    pixels = np.array(image.convert("RGBA"))
    lo = np.array([-ARM_BOX[1][0], 24 - ARM_BOX[1][1], ARM_BOX[0][2]], float) * grow
    hi = np.array([-ARM_BOX[0][0], 24 - ARM_BOX[0][1], ARM_BOX[1][2]], float) * grow
    w, h, d = hi - lo
    arm_v = sprite.SIZE * CELL[1]
    sheet = np.zeros((arm_v + math.ceil(d + h) + 1, max(sprite.SIZE * CELL[0], math.ceil(2 * (w + d)) + 1), 4), np.uint8)
    sheet[arm_v:] = ARM_GREY
    sheet[arm_v + math.floor(d + h * 0.75):] = HAND_GREY
    elements, children = [], []
    for y in range(sprite.SIZE):
        for x in range(sprite.SIZE):
            if pixels[y, x, 3] == 0:
                continue
            u, v = x * CELL[0], y * CELL[1]
            sheet[v:v + CELL[1], u:u + CELL[0]] = pixels[y, x]
            corner = origin + (x - sprite.SIZE / 2, sprite.SIZE / 2 - 1 - y, -0.5)
            elements.append(bbwrite.element(name, f"t_{x}_{y}", corner, corner + 1, (u, v), 0, len(elements) % 8))
            children.append(elements[-1]["uuid"])
    arm = bbwrite.element(name, ARM, lo, hi, (0, arm_v), 0, 0)
    shoulder = np.array([-ARM_PIVOT[0], 24 - ARM_PIVOT[1], ARM_PIVOT[2]], float) * grow
    groups = [bbwrite.group(name, HOLD, shoulder, (ARM_RAISE, 0, 0)), bbwrite.group(name, ITEM, origin, turn),
              bbwrite.group(name, ARM, shoulder, (0, 0, 0))]
    outliner = [bbwrite.outliner_node(groups[0]["uuid"], [bbwrite.outliner_node(groups[1]["uuid"], children),
                                                           bbwrite.outliner_node(groups[2]["uuid"], [arm["uuid"]])])]
    texture = bbwrite.texture(name, 0, name, _png(Image.fromarray(sheet)), sheet.shape[1], sheet.shape[0])
    return bbwrite.dumps(bbwrite.document(name, sheet.shape[1::-1], elements + [arm], groups, outliner, [texture], []))
