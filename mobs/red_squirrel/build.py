"""The red squirrel (the main model).

Size: card 0.5 x 0.35 x 0.25 blocks -> about 8 long, 5.6 high, 4 wide texels. Nose to rump 9
(head 4 overhanging the body 6, 1 overlap), 4 wide; the head's top at 7 and the ears to 9
stand above the card's height so the head and tufts read at vanilla scale, as the rabbit's do.
The tail, standing up behind, comes on top of the height.

Part list (texels, w x h x l):
  body              torso 4x3x6 (slim, belly 2 above the ground)
    head            skull 4x3x3 (a texel inside the torso's front), muzzle 2x2x1
      ear_right/left  plane 1x2x0 on the skull's top corners, a texel in from its back (note 2);
                      the tuft is painted on its top texel
    front_leg_right/left  2x3x2, flush with the torso's sides, 2 texels showing
    hind_leg_right/left   2x3x3, flush with the torso's sides at its back: thigh and long foot
    tail, tail_mid, tail_tip  4x3x3, 4x3x4, 4x3x3 (notes 3 to 7), each a texel inside the one
                    before, bent -70, -25, +45: straight up behind the back, the tip flipping back
  12 boxes (with the two ear planes).

Proportion sheet (against the body length 6):
  head 4 long (skull 3 + muzzle 1) = 0.67 of the body; vanilla fox 6/11 = 0.55, rabbit 5/10 = 0.5;
    a squirrel's head is large and round for its body
  head 4 wide of the body's 4 = 1.0 (fox 8/6 > 1): the head as wide as the slim body
  legs 3 high, 2 texels showing below the belly = 0.33 of the body: crouched, short-looking legs
  hind legs 3 long against the front's 2: the long hind feet and big thighs
  tail 3+3+2 = 8 along its curve (to 12.6 high), nearly nose to rump; 4 wide, as the body: the signature

Signature features: the big bushy tail standing up behind in an S; the tufted ears; the round
head with large dark eyes held high.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front):
  E . . E   y 6    eyes at x -2 and +1 (columns 0 and 3), wrapping round to the skull's sides
  . M M .   y 5    muzzle 2 wide, centred, rows y 4..5, 1 long, nose on its top front
  . M M .   y 4
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The tail's sections from the rump out: name, length, bend from the one before (degrees, -x lifts
# the far end). All 4 wide and 3 thick, each overlapping the one before by a texel. Note 7 took the
# S-curve: straight up close behind the back, the tip flipping backwards.
TAIL = (("tail", 3, -70), ("tail_mid", 4, -25), ("tail_tip", 3, 45))


def build(variant=None):
    mob = Model("red_squirrel")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    torso = body.add(Box("torso", (4, 3, 6))).at((-2, 2, -3))

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, at the torso's front top
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 4, -5))
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])
    for side in ("right", "left"):
        ear = head.add(Part(f"ear_{side}"))
        x = 1 if side == "right" else -2
        ear.add(Box(f"ear_{side}", (1, 2, 0))).at((x, 7, -3))   # note 2: a plane, the tuft painted on its tip
        ear.pivot = (x + (0 if side == "right" else 1), 7, -3)   # its inner bottom edge

    for name, size, z in (("front_leg", (2, 3, 2), -3), ("hind_leg", (2, 3, 3), 0)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", size)).at((0, 0, z))
        leg.pivot = (1, 3, z + 1)
        body.add(leg)
        body.add(mirror(leg))

    parent, z = body, 3
    for i, (name, length, bend) in enumerate(TAIL):
        section = parent.add(Part(name, pivot=(0, 4, z + (1 if i else 0)), rotation=(bend, 0, 0)))
        section.add(Box(name, (4, 3, length))).at((-2, 3, z))
        parent, z = section, z + length - 1

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob
