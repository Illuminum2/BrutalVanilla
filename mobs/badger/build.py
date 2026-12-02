"""The European badger (the main model).

Size: card 0.9 x 0.4 x 0.4 blocks -> about 14 long, 6 high, 6 wide texels. Taken as
23 long (nose to rump; 26 with the tail), 10 high (with the ears), 10 wide: at the card's size a 1-texel
step is a seventh of the height, too coarse for the smooth outline and the striped
wedge of a head the notes ask for (notes 1 to 3; option B against A at card size).

Approach: a smooth outline in 1-texel steps, read from the side reference
(refs/side.jpg on a grid): the back nearly level, a steep rounded rump, the belly fur
hanging low between the legs, a long low head with no visible neck whose nose
sits a texel up the snout's front; proportions from the owner's concept image (head about half the
height, legs about 0.3 of it).

Side view (z from the nose tip, -15, to the rump, 8; y up):
  top line      nose 6, snout 6, muzzle 7, skull 8, torso 8, back 9 (z -6..5), torso 8 to z 7, rump 7..3
                (note 7: the body a texel lower, 8 -> 7 deep)
  underside     nose 4, snout, muzzle and skull 3 (no throat or chin box: notes 8, 9), belly 2 between
                the legs, flanks 3
                (the flank fringe hangs to 1)
Top view, the width from the nose: nose 2, snout 4, muzzle 6, skull 8, torso 10, rump 8;
  the back's top 6 wide.

Part list (texels, w x h x l; at() corners are the left, bottom, front corner):
  body              torso 10x5x13 (y 3..8), back 6x1x11 on it (y 8..9, z -6..5): a rounded top;
                    belly 8x1x9 under it (y 2..3); rump 8x4x1 behind it
    head            skull 8x5x5 (1 in the torso), muzzle 6x4x2, snout 4x3x2,
                    nose 2x2x1 (up, at y 4..6, the black lip below it)
      ear_right/left  2x2x1 each, on the skull's top corners, a texel in front of the body
    fringe_right/left  planes 0x2x3 hanging from the torso's lower side edges between the
                       legs: the long flank fur
    front_leg_right/left  leg 4x4x4 (1 texel sunk in, 3 showing), claws 4x1x1 in front of
                          its foot: the long digging claws
    hind_leg_right/left   leg 4x4x4, flush with the torso's back
    tail            2x2x4 out of the rump, hanging 25 degrees
  19 boxes.

Proportion sheet (against the torso length 13):
  head 9 out in front of the torso (skull 4 + muzzle 2 + snout 2 + nose 1); 9/13 = 0.69
  head height 5 (y 3..8) of 9 = 0.56 (concept about 0.5); width 8/10 = 0.8
  legs 3 showing of 9 = 0.33 (concept about 0.28); 4 thick, centred pivots
  body 7 deep (y 2..9) of 13 = 0.54; width 10

Signature features: the striped face, the long low wedge of a head, the low wide body
with fur hanging low, the long front claws.

Face (fronts from the skull forward, top row first; W white, B black stripe, E eye in
the stripe, . covered by the box in front):
  skull 8 x 5, x -4..4, y 3..8   W B E W W E B W   y 7   eyes x -2 and +1, in the stripes
                                 W . . . . . . W   y 3..6, muzzle in front
  muzzle 6 x 4, x -3..3, y 3..7  B B W W B B       y 6   the stripes run on, 2 wide
                                 B . . . . B       y 3..5, snout in front
  snout 4 x 3, x -2..2, y 3..6   B W W B           y 5   the white centre stripe x -1..1
                                 B . . B           y 4, nose in front; y 3 the lip, black
  nose 2 x 2, x -1..1, y 4..6    the black pad
Stripes: x -3..-1 and 1..3 on the skull's top, over the eyes to the ears.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

TAIL_DROOP = 25   # degrees the tail hangs at rest (+x lowers a part reaching backwards)


def leg(name, front):
    """A leg on the right side: 4x4x4, its top a texel inside the torso (y 3); the front
    pair with claws reaching a texel forward along the ground."""
    part = Part(name)
    z = -4 if front else 3
    box = part.add(Box(name, (4, 4, 4))).at((1, 0, z))
    if front:
        part.add(Box(name.replace("leg", "claws"), (4, 1, 1))).at((1, 0, z - 1))
    part.pivot = box.point("top", offset={"bottom": 1})   # the hip, at the torso's underside
    return part


def build(variant=None):
    mob = Model("badger")

    body = mob.add(Part("body", pivot=(0, 6, 0)))
    body.add(Box("torso", (10, 5, 13))).at((-5, 3, -6))
    body.add(Box("back", (6, 1, 11))).at((-3, 8, -6))     # rounds the top; ends 2 before the rump (note 12)
    body.add(Box("belly", (8, 1, 9))).at((-4, 2, -4))     # hanging fur between the legs
    body.add(Box("rump", (8, 4, 1))).at((-4, 3, 7))       # rounds the rear off

    head = body.add(Part("head", pivot=(0, 6, -5)))     # the neck, a texel inside the torso
    head.add(Box("skull", (8, 5, 5))).at((-4, 3, -10))
    head.add(Box("muzzle", (6, 4, 2))).at((-3, 3, -12))
    head.add(Box("snout", (4, 3, 2))).at((-2, 3, -14))
    head.add(Box("nose", (2, 2, 1))).at((-1, 4, -15))
    ear = head.add(Part("ear_right", pivot=(3, 8, -7)))
    ear.add(Box("ear_right", (2, 2, 1))).at((2, 8, -8))   # a texel clear of the body: free to nod (note 11: kept here)
    head.add(mirror(ear))

    fringe = body.add(Part("fringe_right", pivot=(5, 3, 2)))
    fringe.add(Box("fringe_right", (0, 2, 3))).at((5, 1, 0))
    body.add(mirror(fringe))

    for name, front in (("front_leg_right", True), ("hind_leg_right", False)):
        right = body.add(leg(name, front))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 6, 8), rotation=(TAIL_DROOP, 0, 0)))
    tail.add(Box("tail", (2, 2, 4))).at((-1, 4, 7))   # 4 long (note 13)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
