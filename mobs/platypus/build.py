"""The platypus (the main model).

Size: the real animal is about 0.40 m from bill tip to rump and 0.12 m more of tail (Wikipedia: males
about 50 cm in all, females 43). Built at about 1.7 times life, as a small animal may be (style guide,
size), so the bill, the flat tail and the feet have texels at all: 11 texels (0.69 blocks) from bill
to rump, 12.9 (0.81) with the tail. The body is the Eurasian beaver's at three quarters of its scale
(torso 8x4x8, back 6x2x6, skull 6x4x4 there), so it reads as a low rounded barrel; next to the
beaver (16.8 long, 8 high) it is still clearly the smaller animal (12.9 long, 6 high).

Part list (texels, w x h x l):
  body              torso 6x3x6, belly 1 texel off the ground; back 4x2x5 on it, the dome, a texel
                    in from the torso's sides and back, from its front edge
    head            skull 4x3x3 (1 inside the torso), narrower than the body, carried with no neck
                    bill 4x1x3, flat, on the skull's lower front
    front_leg_right/left  2x2x3 each, half outside the torso and a texel ahead of it: the broad
                          webbed paddles it swims with, pivot at the shoulder (the box's back)
    hind_leg_right/left   2x2x2 each, under the hip, flush with the torso's side: smaller, for steering
    tail            flat paddle 4x1x3 (1 inside the torso), resting on the ground behind
  9 boxes.

Proportion sheet (against the torso length 6):
  height 6 over length 12.9 = 0.47 (beaver 8 over 16.8 = 0.48)
  head + bill 5 long in front of the torso = 0.83 (beaver 0.62); the bill alone 3 = 0.5, the signature
  skull width 4 = 0.67 of the torso's 6 (beaver 0.75); bill as wide as the skull, as in the photos
  body section 6 wide x 5 high above the belly (beaver 8 x 6): rounded; only the bill and tail are flat
  legs 2 high, 1 visible under the belly = 0.17 (beaver 3 high): very low
  back top 6, head top 4: the back rises behind the head, as on the beaver
  tail 4 wide x 2 free = 0.67 of the torso's width
  from the front and back the outline is the body's 6, only the front paddles reach out to 8

Signature features: the broad flat bill, the flat paddle tail, the low round body on sprawled feet.

Face (front of the head, 4 wide, top row first; E eye on the skull's side, B bill):
  # # # #     y 3   skull 4 wide and 3 high
  E # # E     y 2   eyes on its outer columns, in the groove just above the bill
  B B B B     y 1   bill 4 wide and 1 high, 3 long in front of the skull
"""

from brutalvanilla.build import Box, Model, Part, mirror

# Measures a form may change (the young: a slightly shorter bill).
BILL_LENGTH = 3


def build(form=None):
    mob = Model("platypus")

    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (6, 3, 6))).at((-3, 1, -3))
    # The domed back, the beaver's at three quarters: 2 high, a texel in from the torso's sides
    # and back. It starts at the torso's front edge, so it also covers the strip where the
    # skull's top meets the torso's top.
    body.add(Box("back", (4, 2, 5))).attach(torso, "top", align=["front"])

    head = body.add(Part("head", pivot=(0, 2, -3)))   # the head's back edge, at the torso's front
    skull = head.add(Box("skull", (4, 3, 3))).attach(torso, "front", align=["bottom"], inset=1)
    head.add(Box("bill", (4, 1, BILL_LENGTH))).attach(skull, "front", align=["bottom"])

    # The front feet are the broad webbed paddles it swims with: half outside the torso (the
    # sprawl) and a texel ahead of it, pivot at the shoulder (the box's back). The hind feet are
    # smaller, under the hip, flush with the torso's side (that strip is painted alike).
    front = Part("front_leg_right")
    box = front.add(Box("front_leg_right", (2, 2, 3))).attach(
        torso, "bottom", align=["right", "front"], inset=1, offset={"right": 1, "front": 1})
    front.pivot = box.point("top", "back")
    hind = Part("hind_leg_right")
    box = hind.add(Box("hind_leg_right", (2, 2, 2))).attach(
        torso, "bottom", align=["right", "back"], inset=1, offset={"front": 1})
    hind.pivot = box.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 2, 2), rotation=(15, 0, 0)))   # the tip rests on the ground
    tail.add(Box("tail", (4, 1, 3))).attach(torso, "back", align=["bottom"], inset=1)
    return mob
