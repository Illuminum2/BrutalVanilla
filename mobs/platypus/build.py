"""The platypus (the main model).

Size: the real animal is about 0.40 m from bill tip to rump and 0.12 m more of tail (Wikipedia: males
about 50 cm in all, females 43). Built at about 1.8 times life, as a small animal may be (style guide,
size), so the bill, the flat tail and the feet have texels at all: 12 texels (0.75 blocks) from bill
to rump, 13.9 (0.87) with the tail (the owner asked for the body one texel longer). The body follows the Eurasian beaver's build (a torso with a
smaller back box on it, feet under its corners) at a lower section: the owner found a single slab too
flat and a 2-high back not flat enough, so the back is 1 high. Next to the beaver (16.8 long, 8 high)
it is clearly the smaller animal (13.9 long, 5 high).

Part list (texels, w x h x l):
  body              torso 6x3x7, belly 1 texel off the ground; back 4x1x6 on it, a texel in from the
                    torso's sides and back, from its front edge
    head            skull 4x3x3 (1 inside the torso), narrower than the body, carried with no neck
                    bill 4x1x3, flat, on the skull's lower front
    front_leg_right/left  2x2x2 each, under the torso's front corners, flush with its sides and front
    hind_leg_right/left   2x2x2 each, under its back corners: all four feet alike (the owner: two
                          sizes of foot looked jarring); the webbed front paddles are painted and animated
    tail            flat paddle 4x1x3 (1 inside the torso), resting on the ground behind
  9 boxes.

Proportion sheet (against the torso length 7):
  height 5 over length 13.9 = 0.36 (beaver 8 over 16.8 = 0.48): lower than the beaver, not a slab
  head + bill 5 long in front of the torso = 0.71 (beaver 0.62); the bill alone 3 = 0.43, the signature
  skull width 4 = 0.67 of the torso's 6 (beaver 0.75); bill as wide as the skull, as in the photos
  body section 6 wide x 4 high above the belly (beaver 8 x 6)
  legs 2 high, 1 visible under the belly = 0.14 (beaver 3 high): very low
  back top 5, head top 4: the back rises 1 behind the head
  tail 4 wide x 2 free = 0.67 of the torso's width
  from the front and back the outline is the body's 6: nothing reaches past it

Signature features: the broad flat bill, the flat paddle tail, the low rounded body on short feet.

Face (front of the head, 4 wide, top row first; E eye on the skull's side, B bill):
  # # # #     y 3   skull 4 wide and 3 high
  E # # E     y 2   eyes on its outer columns, in the groove just above the bill
  B B B B     y 1   bill 4 wide and 1 high, 3 long in front of the skull
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures a form may change (the young: a slightly shorter bill).
BILL_LENGTH = 3


def build(form=None):
    mob = Model("platypus")

    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (6, 3, 7))).at((-3, 1, -3))
    # The rounded back: 1 high (the owner: 2 is not flat enough), a texel in from the torso's
    # sides and back. It starts at the torso's front edge, so it also covers the strip where the
    # skull's top meets the torso's top.
    body.add(Box("back", (4, 1, 6))).attach(torso, "top", align=["front"])

    head = body.add(Part("head", pivot=(0, 2, -3)))   # the head's back edge, at the torso's front
    skull = head.add(Box("skull", (4, 3, 3))).attach(torso, "front", align=["bottom"], inset=1)
    head.add(Box("bill", (4, 1, BILL_LENGTH))).attach(skull, "front", align=["bottom"])

    # Four feet alike, as the beaver's sit: under the torso's corners, flush with its sides and
    # ends, the top texel inside it. That the front feet are the broad webbed paddles is painted
    # and animated, not built: two sizes of foot on a body this small read as a mistake (the owner).
    for name, end in (("front_leg", "front"), ("hind_leg", "back")):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (2, 2, 2))).attach(torso, "bottom", align=["right", end], inset=1)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 2, 3), rotation=(15, 0, 0)))   # the tip rests on the ground
    tail.add(Box("tail", (4, 1, 3))).attach(torso, "back", align=["bottom"], inset=1)

    mob.add_texture("platypus", texture.paint(mob))
    mob.add_texture("platypus_blink", texture.paint(mob, blink=True))
    return mob
