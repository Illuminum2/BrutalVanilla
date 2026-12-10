"""The green sea turtle (the main model: the adult female, the one that nests).

Size: card 1.3 x 0.4 x 1.1 blocks -> 21 long, 6 high, 18 wide texels. The shell is 16 long and 14
wide (1.0 x 0.88 m; a large adult's carapace is about 1.0 x 0.85 m); the head adds 5 in front.
The front flippers, swept back at rest, reach past the card's width (see measure).

Part list (texels, w x h x l):
  body                  belly 12x2x14 (the plastron), shell 14x3x16 (the carapace), dome 10x1x12 on it
    head                head 6x4x6, 5 in front of the shell, 1 inside it
    front_leg_right/left  flipper 8x1x4, from the shoulder out, swept back 55 degrees, flat on the sand
    hind_leg_right/left   flipper 4x1x5, from the hip back, turned out 25 degrees
  8 boxes. A common mob; the vanilla cow has 10.

Proportion sheet (against the shell length 16):
  head 6 long = 0.38, 5 of it in front; 6 wide = 0.43 of the shell's width 14: a vanilla-large head
  front flipper 8 = 0.5 (real: about 0.5 of the carapace)
  hind flipper 5 = 0.31, 2 of it past the shell's back
  height 6 = 0.38: low and flat; the shell's top at y 6, the head's top at y 5

Signature features: the low, wide shell with its dome, the long swept-back front flippers, the
blunt head with a short beak (painted).

Face (front, 6 wide, top row first; E eye, B beak, M mouth line):
  # # # # # #   y 4   head top
  E # # # # E   y 3   eyes on the outer columns, 4 apart
  # B B B B #   y 2   beak 4 wide
  # M M M M #   y 1   mouth line under the beak
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHELL = (14, 3, 16)
FRONT_FLIPPER = (8, 1, 4)
FRONT_SWEEP = -55     # yaw: the tip swept back
HIND_FLIPPER = (4, 1, 5)
HIND_TURN = 25        # yaw: the tip turned out


def build(form=None):
    mob = Model("green_sea_turtle")
    body = mob.add(Part("body", pivot=(0, 3, 0)))
    body.add(Box("belly", (12, 2, 14))).at((-6, 0, -7))
    body.add(Box("shell", SHELL)).at((-7, 2, -8))
    body.add(Box("dome", (10, 1, 12))).at((-5, 5, -6))

    head = body.add(Part("head", pivot=(0, 3, -8)))
    head.add(Box("head", (6, 4, 6))).at((-3, 1, -13))

    front = Part("front_leg_right", pivot=(6, 1, -4), rotation=(0, FRONT_SWEEP, 0))
    front.add(Box("front_leg_right", FRONT_FLIPPER)).at((5, 0, -6))
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", pivot=(4, 1, 6), rotation=(0, HIND_TURN, 0))
    hind.add(Box("hind_leg_right", HIND_FLIPPER)).at((2, 0, 5))
    body.add(hind)
    body.add(mirror(hind))
    mob.add_texture("green_sea_turtle", texture.paint(mob))
    mob.add_texture("green_sea_turtle_blink", texture.paint(mob, blink=True))
    return mob
