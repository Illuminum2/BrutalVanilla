"""The three-banded armadillo (the main model).

Size: twice life (note 2). The real animal is about 25 cm head and body and 15 cm high, so the
model aims at about 8 long, 6 high and 6 wide texels; nose to rump comes to 10 with the head out in front.

No box rests at an angle except the drooping tail and the splayed ears: the dome is two
axis-aligned steps (the shields a texel lower on top than the bands; the underside level), so no faces lie skewed across
each other (owner's feedback on the first model: tilted shields read as bent and crumpled).

Part list (texels, w x h x l):
  body              bands 6x5x3: the three movable bands, the shell's high middle
    shell_front     shoulder shield 6x4x2 in front of the bands, its top a texel lower; hinged
                    at the bands' top front edge, level at rest, turns down to roll up
    shell_rear      hip shield 6x4x2 behind the bands, the same; hinged at their top back edge
    head            skull 4x3x2 (the head shield on top), snout 2x2x1; hangs low, flush in front
                    of the shoulder shield, its top a texel under the shield's
      ear_right/left  1x2x1, on the skull's front top corners, laid back 35 degrees and
                      splayed 15 degrees outward (note 7)
    front_leg_right/left  1x2x1, a texel in from the shell's side and front, under the shoulder
                    shield, 1 texel inside the shell and 1 showing: slim and mostly hidden, as in life
    hind_leg_right/left   1x2x1, a texel in from the side and from the hip shield's back
    tail            short armoured cone 2x1x2 on the hip shield's back, drooping 25 degrees
  12 boxes.

Proportion sheet (against the shell length 7):
  head 3 long (skull 2 + snout 1), all of it out of the shell's front, = 0.43 of the shell; the head is
  low and narrow: 4 of the shell's 6 wide = 0.67, the snout 2 wide
  shell 5 high in the middle, 4 at the ends, on 1 texel of leg
  legs 1 x 1 (the marmot's are 2 x 2 under a 6-wide body): the real legs are slim and short
  next to the marmot (#24: nose to rump 10, 8 high with ears, 11 boxes): the armadillo nose to
  rump 10, 6 high, 12 boxes; real marmot about 50 cm, real three-banded armadillo about 25 cm

Signature features: the high domed shell with the bands raised between the shields; the
narrow, low, plated head with a pointed snout; the round ears standing up before the shell.

Face (front of the skull, 4 wide x 3 high, top row first; E eye on the skull's side, S snout):
  . . . .   y 3    head shield, painted
  E . . E   y 2    eyes on the side faces at the front, small and dark
  . S S .   y 2    snout 2 wide, centred, rows y 1..2, 1 long
  . S S .   y 1
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHELL_WIDTH = 6
BANDS_HEIGHT = 5          # a texel higher than the shields: the dome's step; the underside level (note 4)
SHIELD_HEIGHT = 4
SHELL_BOTTOM = 1          # the shell's flat underside; the legs show 1 texel below it (note 3)
BANDS_LENGTH = 3
SHIELD_LENGTH = 2
LEG = (1, 2, 1)           # 1 texel showing below the shields (note 3: legs were a texel too high)
EAR_SPLAY = 15            # degrees each ear leans outward
EAR_BACK = 35             # degrees each ear lies back (note 7)
TAIL_DROOP = 25


def leg(name, x, z):
    """A slim leg column, its top a texel inside the shell; pivot at its top front edge."""
    part = Part(name, pivot=(x, LEG[1], z))
    part.add(Box(name, LEG)).at((x, 0, z))
    return part


def build(form=None):
    mob = Model("three_banded_armadillo")
    half = SHELL_WIDTH // 2
    shield_top = SHELL_BOTTOM + SHIELD_HEIGHT

    body = mob.add(Part("body", pivot=(0, SHELL_BOTTOM + 2, 0)))
    bands = body.add(Box("bands", (SHELL_WIDTH, BANDS_HEIGHT, BANDS_LENGTH))).at((-half, SHELL_BOTTOM, -1))

    front = body.add(Part("shell_front", pivot=(0, shield_top, -1)))
    shoulder = front.add(Box("shoulder_shield", (SHELL_WIDTH, SHIELD_HEIGHT, SHIELD_LENGTH))).attach(bands, "front", align=["bottom"])
    rear = body.add(Part("shell_rear", pivot=(0, shield_top, BANDS_LENGTH - 1)))
    hip = rear.add(Box("hip_shield", (SHELL_WIDTH, SHIELD_HEIGHT, SHIELD_LENGTH))).attach(bands, "back", align=["bottom"])

    head = body.add(Part("head", pivot=(0, 3, -3)))
    skull = head.add(Box("skull", (4, 3, 2))).attach(shoulder, "front", align=["bottom"])   # flush: no coplanar overlap
    head.add(Box("snout", (2, 2, 1))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(1, 4, -5), rotation=(EAR_BACK, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", (1, 2, 1))).attach(skull, "top", align=["right", "front"])
    head.add(mirror(ear))

    for right in (leg("front_leg_right", 1, -2), leg("hind_leg_right", 1, 2)):
        body.add(right)
        body.add(mirror(right))

    tail = body.add(Part("tail", rotation=(TAIL_DROOP, 0, 0)))
    tail_box = tail.add(Box("tail", (2, 1, 2))).attach(hip, "back", align=["bottom"], offset={"top": 1})   # note 3: 2 -> 1 high
    tail.pivot = tail_box.point("front", "top")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
