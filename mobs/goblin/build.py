"""The goblin (the main model).

Size: card 0.6 x 1.1 x 0.5 blocks -> about 10 wide, 18 high, 8 long texels.

Part list (texels, w x h x l):
  leg_right/left    2x6x2 each, thin, at the root (the body leans, the legs stand)
  body              torso 6x6x4, belly 4x3x1 on its front, loincloth plane 4x3 hanging in front
    head            skull 8x7x6, nose 2x2x1
      ear_right/left  planes 5x4, from the skull's sides, swept back and up
    arm_right/left  3x9x2 each (3 wide so the club shaft sits centred), hanging to the knees
      club          (in arm_right) shaft 1x1x5 through the hand, end 3x3x5, both centred on the hand
  10 boxes.

Proportion sheet (against the zombie: head 8, body 12, legs 12, arms 12 = 32 high):
  legs 6 = 0.33 of the height (zombie 0.38): short and bent-looking
  torso 6 = 0.33 (zombie 0.38); head 7 = 0.39 (zombie 0.25): the head is big
  arms 9 = 1.5 x the torso (zombie 1.0): hands at the knees
  head 8 wide against the torso's 6 (zombie 8 against 8)
  the body leans 20 degrees forward about the hips; head and arms turn back against it

Signature features: the big head with large swept-back ears, the forward
hunch, the long arms and the club.

Face (front of the skull, 8 wide x 7 high, top row first; B brow, E eye, N nose, M mouth):
  . . . . . . . .   row 0
  . B B . . B B .   row 1   heavy brow over the eyes (texture)
  . E E . . E E .   row 2   eyes 2 wide, columns 1-2 and 5-6, 2 apart
  . . . N N . . .   row 3   nose box 2x2x1, rows 3-4, centred
  . . . N N . . .   row 4
  . M M M M M M .   row 5   wide mouth 6 wide (texture)
  . . . . . . . .   row 6
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

LEAN = 20   # the hunch: degrees the body tips forward about the hips


def build(variant=None):
    mob = Model("goblin")

    leg = Part("leg_right")
    leg_box = leg.add(Box("leg_right", (2, 6, 2))).at((1, 0, -1))
    leg.pivot = leg_box.point("top")
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 0), rotation=(-LEAN, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 4))).at((-3, 6, -2))
    body.add(Box("belly", (4, 3, 1))).attach(torso, "front", align=["bottom"])
    loincloth = body.add(Part("loincloth"))
    cloth = loincloth.add(Box("loincloth", (4, 3, 0))).attach(torso, "front", align=["bottom"], offset={"bottom": 2},
                                                              inset=-1)
    loincloth.pivot = cloth.point("top")

    head = body.add(Part("head", rotation=(LEAN - 5, 0, 0)))
    skull = head.add(Box("skull", (8, 7, 6))).attach(torso, "top", align=["front"], inset=1, offset={"front": 2})
    head.pivot = skull.point("bottom")
    head.add(Box("nose", (2, 2, 1))).attach(skull, "front", align=["top"], offset={"bottom": 3})
    ear = Part("ear_right", rotation=(0, -55, 15))
    ear_plane = ear.add(Box("ear_right", (5, 4, 0))).attach(skull, "right", align=["top"], offset={"bottom": 1})
    ear.pivot = ear_plane.point("left")
    head.add(ear)
    head.add(mirror(ear))

    arm = Part("arm_right", rotation=(LEAN + 5, 0, 0))
    arm_box = arm.add(Box("arm_right", (3, 9, 2))).attach(torso, "right", align=["top"], offset={"bottom": 1})
    arm.pivot = arm_box.point("top", "left")   # the shoulder, at the torso
    left_arm = mirror(arm)
    club = arm.add(Part("club", rotation=(20, 0, 0)))
    shaft = club.add(Box("club_shaft", (1, 1, 5))).attach(arm_box, "bottom", align=["back"], inset=2,
                                                         offset={"front": 1})
    club.pivot = arm_box.point("bottom", "left")
    club.add(Box("club_end", (3, 3, 5))).attach(shaft, "front", inset=1)
    body.add(arm)
    body.add(left_arm)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
