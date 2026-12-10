"""The brown-throated sloth (the main model: the female).

Size: card 0.7 x 0.4 x 0.35 blocks -> about 11 long, 6 high, 6 wide texels. Checked against the
closest mobs: the badger (real about 0.75 m nose to rump, model 18 long) gives about 13 texels for the
sloth's 0.55 m; the model is 12 long (0.75 blocks), 6 high, 8 wide over the arms (0.5 blocks).

Closest mobs we have: eurasian_beaver (12 boxes, legs 2x3x2, head/body width 0.75) and badger
(21 boxes, legs 3x3x3, head/body width 0.75). This model has 10 boxes.

Part list (texels, w x h x l; at() corners are the left, bottom, front corner):
  body              torso 6x4x8 (y 1..5, the belly a texel off the ground), back 4x1x6 on it:
                    the round hunched back; the long hanging fur is painted
    head            skull 4x4x4 (a texel inside the torso), muzzle 2x2x1: the short blunt face
    front_leg_right/left  arm 2x5x2, a texel inside the torso's side; claws 2x1x1 in front of the
                          hand: the three long hooked claws, one box, the toes painted
    hind_leg_right/left   leg 2x3x2, under the torso's side; claws painted
  10 boxes. No ears and no tail: both are hidden in the fur, so they are painted.

Proportion sheet (against the body length 8):
  head 5 long (skull + muzzle) = 0.62; beaver 0.62, vanilla heads are large
  head width 4 = 0.67 of the body's 6 (beaver, badger 0.75): the small round head of a sloth
  arm 5 = 0.62 of the body length, hind leg 3 = 0.38: the long arms, the arm 1.7 times the leg
  back top 6, head top 6: the head is carried at the shoulder, with no neck to see

Signature features: the long arms with the hooked claws, the round shaggy body, the pale face with
the dark stripe through each eye.

Face (front of the skull, 4 wide x 4 high, top row first; E eye in its dark stripe, M muzzle):
  . . . .   y 5..6
  E . . E   y 4..5   eyes at x -2 and +1 (columns 0 and 3), the stripes run back along the sides
  . M M .   y 3..4   muzzle 2 wide (x -1..1), rows y 2..4, 1 long
  . M M .   y 2..3   (painted: the dark nose on the muzzle's top row, the pale lip below)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

ARM = 6         # the arm's length, shoulder to wrist, lying forward on the ground
LEG = 4         # the hind leg's length, hip to heel, lying back on the ground
SPLAY = 15      # degrees the limbs turn out from the body at rest (note 4: the sprawl)


def build(form=None):
    mob = Model("brown_throated_sloth")

    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (6, 4, 8))).at((-3, 0, -4))      # the belly on the ground
    body.add(Box("back", (4, 1, 6))).at((-2, 4, -3))

    head = body.add(Part("head", pivot=(0, 3, -4)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (4, 4, 4))).at((-2, 1, -7))
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])

    # The arm lies forward along the ground from the shoulder, turned out by SPLAY; the claws
    # hook down in front of the hand.
    arm = Part("front_leg_right", pivot=(3, 1, -2), rotation=(0, -SPLAY, 0))
    arm_box = arm.add(Box("front_leg_right", (2, 2, ARM))).at((2, 0, -2 - ARM))
    arm.add(Box("claws_right", (2, 1, 1))).attach(arm_box, "front", align=["bottom"])
    body.add(arm)
    body.add(mirror(arm))

    # The hind leg lies back along the ground from the hip, turned out the same way.
    leg = Part("hind_leg_right", pivot=(2, 1, 3), rotation=(0, SPLAY, 0))
    leg.add(Box("hind_leg_right", (2, 2, LEG))).at((1, 0, 2))
    body.add(leg)
    body.add(mirror(leg))

    mob.add_texture("brown_throated_sloth", texture.paint(mob))
    mob.add_texture("brown_throated_sloth_blink", texture.paint(mob, blink=True))
    return mob
