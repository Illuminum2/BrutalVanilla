"""The European rabbit (the main model): a rework of vanilla's rabbit, a model of our own.

Size: card 0.5 x 0.4 x 0.3 blocks -> 8 long, 6.4 high, 4.8 wide texels. The real rabbit is about
0.4 m nose to rump; the marmot (0.5 m in life) is 10 texels here, 1.25 times life, so the rabbit
gets 9 (0.56 m, 1.4 times; 8 left the head no texel inside the chest): smaller than
the marmot, as in life. Its back stands 6 high (0.38 blocks); the ears come on top.

Part list (texels, w x h x l):
  body              rump 4x4x4 (high, round haunch end), chest 4x3x2 a texel lower in front:
                    the hunched back sloping down to the shoulders
    head            skull 4x3x3, a texel inside the chest's front, muzzle 2x2x1
      ear_right/left  2x4x1 each, side by side on the skull's back top row, resting tipped back
                      10 degrees and splayed out 8: the signature
    front_leg_right/left  2x3x2 under the chest, side by side, the slim forelegs
    hind_leg_right/left   thigh 2x3x3 on the rump's side, a texel outside it (the haunch), over a
                          foot 2x1x4 lying flat on the ground and reaching a texel forward of it
    tail            2x2x2 on the rump's back, tipped up 25 degrees: the white scut
  13 boxes (squirrel 14, marmot 11).

Proportion sheet (against the body length 6, chest and rump):
  head 4 long (skull 3 + muzzle 1) = 0.67 of the body; squirrel 0.67, marmot 0.57; vanilla heads
    are large, and a rabbit's head is large with big eyes
  head 4 wide of the body's 4 = 1.0, with the haunches 6 wide behind it
  ears 4 high = the head's length, 1.3 times the skull's height: long, as on the real rabbit
  front legs 3 high, 2 showing under the chest = 0.33 of the body; hind foot 4 = 0.67 of the body:
    the long hind feet
  back 6 high at the rump, 5 at the shoulders; the belly 2 above the ground

Signature features: the long upright ears; the high round haunches over long flat hind feet; the
white scut tipped up at the back.

Face (front of the skull, 4 wide x 3 high, top row first; E eye on the side, M muzzle in front):
  E . . E   y 5    eyes on the skull's sides, the front column (z -4), wrapping a texel onto the front
  . M M .   y 4    muzzle 2 wide, centred, rows y 3..4, 1 long; the nose on its top front
  . M M .   y 3
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

EAR = (2, 4, 1)           # width, height, depth
EAR_TILT = (10, 0, -8)    # right ear: tipped back, splayed out
HIND_FOOT = 4             # length of the flat hind foot


def build(form=None):
    mob = Model("european_rabbit")

    body = mob.add(Part("body", pivot=(0, 4, 1)))
    rump = body.add(Box("rump", (4, 4, 4))).at((-2, 2, 0))
    body.add(Box("chest", (4, 3, 2))).at((-2, 2, -2))

    head = body.add(Part("head", pivot=(0, 5, -2)))            # the neck, at the chest's front top
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 3, -4))
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])

    ear = head.add(Part("ear_right", pivot=(1, 6, -2), rotation=EAR_TILT))
    ear.add(Box("ear_right", EAR)).at((0, 6, -2))
    head.add(mirror(ear))

    front = Part("front_leg_right", pivot=(1, 3, -2))
    front.add(Box("front_leg_right", (2, 3, 2))).at((0, 0, -3))
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", pivot=(2, 4, 2))           # the hip, high in the haunch
    hind.add(Box("thigh_right", (2, 3, 3))).at((1, 1, 0))
    hind.add(Box("hind_foot_right", (2, 1, HIND_FOOT))).at((1, 0, -1))
    body.add(hind)
    body.add(mirror(hind))

    tail = body.add(Part("tail", pivot=(0, 5, 4), rotation=(-25, 0, 0)))
    tail.add(Box("tail", (2, 2, 2))).at((-1, 4, 3))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
