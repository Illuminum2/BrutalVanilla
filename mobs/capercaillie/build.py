"""The capercaillie cock, the main model (the hen would need a smaller body of its own).

Size: the card's 0.8 x 0.7 x 0.45 blocks. The body is 6 high on 3-texel legs
and the head tops out at 11 (0.69 blocks); the tail fan behind the rump makes
the model longer than the card (see measure).

Part list (texels, w x h x l):
  body              6 x 6 x 5
    breast          4 x 3 x 4 on its front, up to y 6, 1 texel in from each side
                    and 1 forward: the big chest
    belly           2 x 1 x 4 under the body, between the legs: the little big belly
  head              4 x 4 x 3 at the body's front top, the neck inside the body
    beak            2 x 2 x 2 on its front
  tail              base 2 x 1 x 1 at the rump, and four plates 2 x 0 x 6
                    radiating from it: tail_outer_left -34, tail_left -11,
                    tail_right +11, tail_outer_right +34 degrees, each in its
                    own part so a display can close or spread them
  wing_right/left   1 x 4 x 6 along the flanks, flush with the body's sides
  leg_right/left    1 x 3 x 2 under the breast, flush with the body's sides
  11 boxes in 9 parts.

Proportion sheet (against the body length 6, breast front to rump):
  head 3 long + beak 2 = 5, 0.83 of the body; vanilla parrots and chickens
  carry large heads, and the capercaillie's head reads small, so the skull is
  3 long and the heavy beak adds 2.
  leg 3 high, 2 texels of it below the body: the bird sits low, as a grouse does.
  body 6 high + the knees inside it: the back stands at 8, the head 3 above it.
  tail: four flat feather plates 6 x 9 radiating from the rump (-34, -11, +11,
  +34 degrees), the whole fan tilted 12 degrees up; the fan is longer and wider
  than the body, as the photographs of the displaying cock show, and it sets
  the model's size.

Signature features: the deep chest, the small head on a thick neck, the fan
tail behind, the red brow above the eye.

Face (front of the head, 4 wide x 4 high, top row first; R red brow,
K beak; the eyes sit on the side faces, 1 texel behind the front edge):
  R  .  .  R    y 10
  .  K  K  .    y 9
  .  K  K  .    y 8
  .  .  .  .    y 7
"""
from brutalvanilla.build import Box, Model, Part, mirror

import texture

TILT = 12   # degrees the whole tail fan stands up from the horizontal


def build(variant=None):
    mob = Model("capercaillie")

    body = mob.add(Part("body", pivot=(0, 3, 0)))
    body.add(Box("body", (6, 6, 5))).at((-3, 2, -3))
    body.add(Box("breast", (4, 3, 4))).at((-2, 3, -4))
    body.add(Box("belly", (2, 1, 4))).at((-1, 1, -2))

    head = body.add(Part("head", pivot=(0, 7, -3)))
    head.add(Box("head", (4, 4, 3))).at((-2, 7, -6))
    head.add(Box("beak", (2, 2, 2))).at((-1, 8, -8))

    tail = body.add(Part("tail", pivot=(0, 7, 2), rotation=(-TILT, 0, 0)))
    tail.add(Box("tail_base", (2, 1, 1))).at((-1, 7, 2))
    for name, angle in (("tail_outer_left", -34), ("tail_left", -11), ("tail_right", 11), ("tail_outer_right", 34)):
        plate = tail.add(Part(name, pivot=(0, 7, 2), rotation=(0, angle, 0)))
        plate.add(Box(name, (6, 0, 9))).at((-3, 7, 2))

    wing = Part("wing_right", pivot=(3, 8, -2))
    wing.add(Box("wing_right", (1, 4, 6))).at((3, 4, -2))
    body.add(wing)
    body.add(mirror(wing))

    leg = Part("leg_right", pivot=(2, 3, 0))
    leg.add(Box("leg_right", (1, 3, 2))).at((2, 0, -1))
    body.add(leg)
    body.add(mirror(leg))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
