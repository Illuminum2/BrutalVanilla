"""The European herring gull (the main model).

Size: card 0.6 x 0.5 x 0.25 blocks (length x height x width) -> about 10 long, 8 high, 4 wide texels.
The real gull is 0.55-0.65 m long; at the golden eagle's scale (0.85 m real -> 0.93 blocks) that is
about 0.6 blocks, as the card says. The folded wings lie outside the 4-wide torso, so the model is
6 wide.

The body is built level and tipped up PERCH degrees about the hips at rest (a gull stands with its
back sloping gently down to the tail, far flatter than the eagle's 45); the head turns back by the
same angle so it sits level.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     leg 1x2x1, 1 into the body; webbed foot 2x1x3 under it, toes forward
  body               torso 4x4x5
    head             skull 4x3x3; beak (upper mandible) 2x1x2
      bill           lower mandible 2x1x2 under the beak, hinged at its back: opens in the call
    tail             a slab 4x1x3 from the torso's back, 1 of it inside
    wing_right/left  inner wing 4 span (1 into the shoulder) x 4 chord x 1 thick, from the shoulder at the torso's top edge
      wing_tip_right/left  hand 4 span x 2 chord x 1: the narrow black tips, reaching 1 past the tail when folded
  Wings are modelled spread (span along x, chord along z) and folded at rest by the part rotation FOLD,
  as the golden eagle's. 13 boxes (golden eagle 20, vanilla chicken 8, parrot 11).

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3; golden eagle:
skull 4x5x4 on a torso 6x5x9, legs 2x6x2):
  head 4 wide = the torso, 0.67 of the 6-wide body with the folded wings (chicken 0.67, eagle 0.67)
  skull 3 long + beak 2 = 5 = 0.83 of the 5-long torso: long for the eagle's rule, kept so the yellow bill reads (chicken 0.83, eagle 0.78)
  legs: 3 from hip to ground of a ~9 height (chicken 5 of 16): a gull stands on short legs
  folded wing 8 long from 1 in front of the shoulder: the tips cross 1 past the tail's end
  spread span 2 x (3 + 4) x SPAN + 4 = 22.9 texels = 1.4 blocks, 2.1 x the length (real gull 1.4 m / 0.6 m = 2.3)

Signature features: the long wings with black tips past the tail, the yellow bill with the red spot
(texture), the white head on a pale grey back (texture), the level, horizontal stance.

Face (front of the skull, 4 wide x 3 high, top row first; E eye at the front corners on the skull's
sides, K beak, L lower mandible; centred columns 1-2):
  E . . E   row 0   eye, columns 0 and 3 (texture; pale yellow iris)
  . K K .   row 1   beak 2x1x2, 1 above the skull's bottom
  . L L .   row 2   bill 2x1x2, level with the skull's bottom (red spot near its tip, texture)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 15            # degrees the body is tipped up about the hips at rest
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank
SPAN = 1.35           # spread wings stretched along the span (the animation stage)


def build(form=None):
    mob = Model("european_herring_gull")

    # Legs at the root, as the golden eagle's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(1, 3, 0))
    leg.add(Box("leg_right", (1, 2, 1))).at((1, 1, 0))
    leg.add(Box("foot_right", (2, 1, 3))).at((1, 0, -2))
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 3, 0), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (4, 4, 5))).at((-2, 2, -3))

    head = body.add(Part("head", pivot=(0, 6, -3), rotation=(-PERCH, 0, 0)))   # the neck, at the chest's top
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 5, -5))
    head.add(Box("beak", (2, 1, 2))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    bill = head.add(Part("bill", pivot=(0, 6, -5)))
    bill.add(Box("bill", (2, 1, 2))).attach(skull, "front", align=["bottom"])

    tail = body.add(Part("tail", pivot=(0, 5, 1)))
    tail.add(Box("tail", (4, 1, 3))).at((-2, 4, 1))   # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top; the shoulder pivot is on the torso's top edge.
    wing = Part("wing_right", pivot=(2, 6, -2), rotation=FOLD)
    wing.add(Box("wing_right", (4, 1, 4))).at((1, 5, -2))   # 1 into the shoulder
    tip = wing.add(Part("wing_tip_right", pivot=(5, 6, -2)))
    tip.add(Box("wing_tip_right", (4, 1, 2))).at((5, 5, -2))
    body.add(wing)
    body.add(mirror(wing))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
