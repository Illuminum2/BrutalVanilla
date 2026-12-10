"""The common pipistrelle (the main model).

Size: card 0.3 x 0.3 x 0.3 blocks -> about 5 texels each way. The real bat is 4 cm head and body,
far below one texel; like vanilla's bat (a rework, idea.md) it is made at the card's size: 6 long
(head 2 + torso 4), 4 wide, 4 high without the ears. Spread wings span 2 x 6 + 4 = 16 texels,
1.0 block (idea: about 0.9).

The body is built level, as in flight and in the crawl. At rest the bat is on the ground: the wings
are folded down along the flanks (the forearm is the front leg, the wrist on the ground) and the
hands fold back up against them. Hanging is a pose of the animations (behaviour.md).

Part list (texels, w x h x l):
  body               torso 4x3x4, its bottom 1 above the ground
    head             skull 4x3x2 in front of the torso, top flush (the muzzle is painted)
      muzzle         2x2x1 on the skull's front, bottom flush, centred (note 1)
      ear_right/left ear plane 2x3, on the skull's top, 1 from its front, tipped 20 out
    wing_right/left  arm wing plane 3 span x 4 chord, from the shoulder at the torso's side, 3 above the ground
      wing_tip_right/left  hand wing plane 3 x 4 from the wrist
  leg_right/left     foot 1x1x1 under the torso's back corner
  11 boxes (vanilla's bat about 10: head, 2 ears, body, 2 wings, 2 wing tips, feet).

Proportion sheet (against vanilla's bat, whose head is as wide as its body):
  head 4 wide = torso 4 wide; head 2 long of 6 = 0.33 (a short-faced bat)
  ears 3 high on a 3-high head: the big rounded ears are the mark
  arm wing 3 = height of the shoulder above the ground, so the folded wrist stands on the ground

Signature features: the big ears, the dark face and wings against the brown fur (texture), the
wide skin wings in flight.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M the muzzle box, N nostrils painted
on its front top row, D its dark mouth line below):
  E . . E   row 0   eyes at the front corners, columns 0 and 3, above the muzzle
  . N N .   row 1   muzzle box 2x2x1, columns 1-2, 1 in front of the skull
  . D D .   row 2
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHOULDER = 3          # height of the wing's shoulder above the ground
ARM, HAND, CHORD = 3, 3, 4
FOLD = (0, 0, -80)    # the right arm wing at rest: hanging down along the flank, 10 out so it clears the torso
HAND_FOLD = (0, 0, 160)   # the hand folded back up against the arm
EAR_TILT = (0, 0, -20)


def build(form=None):
    mob = Model("common_pipistrelle")
    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (4, 3, 4))).at((-2, 1, -2))

    head = body.add(Part("head", pivot=(0, 3, -2)))
    skull = head.add(Box("skull", (4, 3, 2))).attach(torso, "front", align=["top"])
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])   # note 1: the face reads with a snout
    ear = head.add(Part("ear_right", rotation=EAR_TILT))
    plane = ear.add(Box("ear_right", (2, 3, 0))).attach(skull, "top", align=["right", "front"], offset={"back": 1})
    ear.pivot = plane.point("bottom")
    head.add(mirror(ear))

    wing = body.add(Part("wing_right", pivot=(2, SHOULDER, -2), rotation=FOLD))
    wing.add(Box("wing_right", (ARM, 0, CHORD))).at((2, SHOULDER, -2))
    tip = wing.add(Part("wing_tip_right", pivot=(2 + ARM, SHOULDER, -2), rotation=HAND_FOLD))
    tip.add(Box("wing_tip_right", (HAND, 0, CHORD))).at((2 + ARM, SHOULDER, -2))
    body.add(mirror(wing))

    leg = mob.add(Part("leg_right"))
    foot = leg.add(Box("leg_right", (1, 1, 1))).attach(torso, "bottom", align=["right", "back"])
    leg.pivot = (2, 1, 1)   # the foot's top outer front edge, under the hip
    mob.add(mirror(leg))
    mob.add_texture(mob.name, texture.paint(mob))
    return mob
