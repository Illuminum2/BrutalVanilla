"""The Eurasian otter (the main model).

Size: 15 long nose to rump (21 with the tail), 6 high, 6 wide texels: about 0.94 (1.31) x 0.38 x 0.38
blocks. The card has 1.2 x 0.35 x 0.3 with the tail. The real otter is 0.6 to 0.9 m nose to rump with a
0.35 to 0.45 m tail and about 0.3 m at the shoulder; the badger (real 0.75 m nose to rump) is 1.1 blocks
here and the beaver 0.8, so the otter, longer than both in life, stays a little longer than the badger.

Closest mobs (measure): badger 21 cubes, legs 3x4 thick and 2 long, head/body width 0.75, length 0.36;
beaver 12 cubes, legs 2x2 (front) and 2x4 (hind), 3 long, head/body width 0.75, length 0.62. Vanilla fox:
head 8x6x6 on a 6x11x6 body, legs 2x6x2. The otter has 11 cubes, fewer than both.

Signature features, where the boxes go: the long low tube of a body on short legs, the flat broad head
with a blunt muzzle (a step down from the skull), and the thick tail that tapers to a point and is held
low. The pale throat, whiskers, webbed toes and claws are painted.

Proportion sheet (ratios of the torso's length, 10):
  torso         10 long, 4 high (0.4), 6 wide (0.6): an otter is about three times as long as high
  head          skull 3 + muzzle 2 = 5 long (0.5), 3 high, 4 wide: head/body width 0.67
  legs          2 texels below the belly (0.2), 2x2 columns: short, as the badger's
  tail          base 3 + tip 3 out of the body (0.6), 4 then 2 wide: the base as wide as the hips' middle

Part list (texels, w x h x l):
  body              torso 6x4x10 (y 2..6, z -5..5); pivot in its middle
    head            pivot at the torso's front, y 4
      skull         4x3x3 (y 3..6, z -8..-5), flat top level with the back
      muzzle        4x2x2 (y 3..5, z -10..-8), the skull's top row stepping down 1 at the front
      ear_right     1x1x1 on the skull's side, top, 1 in front of its back (x 2..3, y 5..6, z -7..-6); ear_left mirrored.
                    Boxes of the head, not parts: they barely move (behaviour.md)
    front_leg_*     2x3x2 (y 0..3, 1 in the torso), flush with the torso's side; pivot at its top middle
    hind_leg_*      2x3x2, the same at the back
    tail            base 4x2x4 (1 in the torso, y 3..5), hanging 15 degrees; pivot at the rump, y 4
      tail_tip      2x2x3, a further 10 degrees down; pivot at the base's end

Face (the front of the head, x -2..2 from the mob's left to its right, y from 6 down; skull row behind):
  y 5..6   E . . E    skull's front row above the muzzle: eyes at the outer columns
  y 4..5   . N N .    muzzle front: the nose pad, 2 wide, in the middle
  y 3..4   w . . w    lip and whisker pads, pale
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

TORSO = (6, 4, 10)
LEG = (2, 3, 2)
TAIL_DROOP = 15     # degrees the tail base hangs at rest
TIP_DROOP = 10      # further degrees for the tip
INWARD = {"front": "back", "back": "front"}   # legs 1 texel in from the torso's ends


def leg(name, torso, end):
    part = Part(name)
    box = part.add(Box(name, LEG)).attach(torso, "bottom", align=["right", end], inset=1, offset={INWARD[end]: 1})
    part.pivot = box.point("top")
    return part


def build(form=None):
    mob = Model("eurasian_otter")
    body = mob.add(Part("body", pivot=(0, 4, 0)))
    torso = body.add(Box("torso", TORSO)).at((-3, 2, -5))

    head = body.add(Part("head", pivot=(0, 4, -5)))
    skull = head.add(Box("skull", (4, 3, 3))).attach(torso, "front", align=["top"])
    muzzle = head.add(Box("muzzle", (4, 2, 2))).attach(skull, "front", align=["bottom"])
    head.add(Box("ear_right", (1, 1, 1))).attach(skull, "right", align=["top", "back"], offset={"front": 1})
    head.add(Box("ear_left", (1, 1, 1))).attach(skull, "left", align=["top", "back"], offset={"front": 1})

    for end, name in (("front", "front_leg"), ("back", "hind_leg")):
        right = body.add(leg(f"{name}_right", torso, end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 4, 5), rotation=(TAIL_DROOP, 0, 0)))
    base = tail.add(Box("tail", (4, 2, 4))).at((-2, 3, 4))
    tip = tail.add(Part("tail_tip", pivot=(0, 4, 8), rotation=(TIP_DROOP, 0, 0)))
    tip.add(Box("tail_tip", (2, 2, 3))).attach(base, "back")

    mob.add_texture("eurasian_otter", texture.paint(mob))
    mob.add_texture("eurasian_otter_blink", texture.paint(mob, blink=True))
    return mob
