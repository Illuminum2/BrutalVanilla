"""The common ostrich (the main model: the adult male).

Size: card 1.6 x 2.4 x 0.9 blocks -> 38 high, 26 long from the beak's tip to the tail's
end. A real male stands 2.1 to 2.8 m to the head, the back about 1.4 m, the body about
1 m long without neck and tail: the model's back at 24 texels (1.5 blocks), the torso 16
long (1.0), 12 wide (0.75, the folded wings outside it make 14 = 0.9).

Closest mobs: the grey heron (18 boxes, a long-legged, long-necked bird; legs 1 wide, the
neck two boxes leaning against each other, head and bill) and the golden eagle (20 boxes).
The ostrich keeps the heron's way of building with fewer boxes: 14.

Part list (texels, w x h x l):
  body                torso 12x10x16, the hips inside it
    neck              neck_lower 4x9x4, leaning NECK_LEAN forward from the shoulders
      neck_upper      neck_upper 2x9x2, upright
        head          skull 4x3x4, beak 2x1x3
    wing_right/left   1x8x12 on the flanks, hanging a texel below the belly (the white plumes)
    tail              8x5x3, the plume tuft drooping TAIL_DROOP degrees
  leg_right/left      thigh 4x10x4: the bare drumstick from the hip to the ankle
    foot_right/left   shank 2x8x2 from the ankle down, toes 2x1x4 (the two toes painted)
  14 boxes.

Proportion sheet (of the torso's length 16):
  legs: ankle at 8, belly at 14, hip at 17 -> hip height 1.06 (heron 0.88, a much
        longer-legged look, as the real bird: legs about 1.2 m under a 1 m body)
  neck: 15 high from the shoulders (21) to the head (36) -> 0.94
  head: 4 long + beak 3 = 0.44; 4 wide on a 12-wide body: small, the real bird's look
  thigh 4x4 against the shank 2x2: the thick bare drumstick over the thin shank

Signature features: the long bare neck with the small flat head, the round black body
with the drooping white wing plumes and tail, the thick bare thighs on thin shanks.

Front of the head (x -2..2, y 38 down to 35; E eye, the beak below in the middle):
  . . . .
  E . . E     the eyes large, on the sides, one texel high, at the top front of the skull
  . . . .
  . b b .     the beak, 2 wide, 1 high, in front of the bottom row
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = 14   # degrees the lower neck leans forward at rest
TAIL_DROOP = 20  # degrees the tail tuft hangs down at rest
HIP = (2, 17, 0)      # right hip, inside the torso
ANKLE = (3, 8, 0)     # right ankle


def leg():
    """The right leg: the thick bare thigh from the hip, the thin shank and the toes from the
    ankle, which bends backwards as in every bird."""
    part = Part("leg_right", pivot=HIP)
    part.add(Box("thigh_right", (4, 10, 4))).at((1, 7, -2))
    foot = part.add(Part("foot_right", pivot=ANKLE))
    foot.add(Box("shank_right", (2, 8, 2))).at((2, 0, -1))
    foot.add(Box("toes_right", (2, 1, 4))).at((2, 0, -4))
    return part


def wing():
    """The right wing folded on the flank, hanging a texel below the belly."""
    part = Part("wing_right", pivot=(6, 22, -5))   # the shoulder
    part.add(Box("wing_right", (1, 8, 12))).at((6, 13, -5))
    return part


def build(form=None):
    mob = Model("common_ostrich")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("torso", (12, 10, 16))).at((-6, 14, -8))

    neck = body.add(Part("neck", pivot=(0, 22, -7), rotation=(-NECK_LEAN, 0, 0)))
    neck.add(Box("neck_lower", (4, 9, 4))).at((-2, 20, -9))
    upper = neck.add(Part("neck_upper", pivot=(0, 28, -7), rotation=(NECK_LEAN, 0, 0)))
    upper.add(Box("neck_upper", (2, 9, 2))).at((-1, 27, -8))
    head = upper.add(Part("head", pivot=(0, 35, -7)))
    head.add(Box("skull", (4, 3, 4))).at((-2, 35, -9))
    head.add(Box("beak", (2, 1, 3))).at((-1, 35, -12))

    tail = body.add(Part("tail", pivot=(0, 22, 8), rotation=(TAIL_DROOP, 0, 0)))
    tail.add(Box("tail", (8, 5, 3))).at((-4, 18, 7))

    right_wing = body.add(wing())
    body.add(mirror(right_wing))
    right_leg = mob.add(leg())
    mob.add(mirror(right_leg))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
