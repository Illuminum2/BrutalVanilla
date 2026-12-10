"""The spotted hyena (the main model; the sexes look alike).

Size: a real hyena stands about 0.8 m at the shoulder and is 1.3 m long (head and body). Our lynx (real
shoulder 0.65 m) stands 13 texels at the back and is 20.5 long; the hyena, larger in life, keeps that
relation: shoulders at 14, rump at 12, 25 long from the nose to the rump, 8 wide.

Part list (texels, w x h x l):
  body              chest 8x7x9, y 7..14; rump 8x5x6, y 7..12 behind it: the back drops 2 from the
                    shoulders to the rump, the hyena's slope (the ibex's chest-and-rump build)
    head            pivot at the top front of the chest, so the neck and the head go down together
      neck          a thick neck 6x5x5, 1 into the chest, at rest tipped 25 deg nose down about its top back edge
      skull 6x6x5 with the muzzle 4x3x2 at its bottom front, the head carried low, its top 2 below the shoulders
      ear_right/left  round ears 2x3x1 on the skull's top outer corners, 1 in from its back (the roundness painted)
    front_leg_right/left, hind_leg_right/left  plain columns 3x8x3, 1 into the body, flush with its
                    sides and ends: 7 below the body
    tail            2x2x6 from the rump's top back edge (clear of the hind legs), hanging 60 deg down; the black brush painted
  12 boxes, none of them planes.

Proportion sheet (against the body length 15 = chest 9 + rump 6; the closest mobs: the lynx, 13 boxes,
legs 3x3, head 7/12 = 0.58 of the body; the vanilla wolf):
  head 5 + muzzle 2 = 7 long = 0.47 of the body, 6 wide on the 8-wide body; the neck 3 to 4 more
  legs 7 below the body = 0.47 of it, 3x3 = 3/8 of the body's width (as the lynx)
  shoulders 14, rump 12, skull y 6..12, ear tips 15

Signature features: the back sloping from high shoulders to the low rump, the big head on the thick
neck carried low, the round ears; the spots, the dark muzzle and the black tail brush are painted.

Face (front of the skull, 6 wide x 6 high, top row first; E eye, M muzzle, N nose, m mouth):
      . . . . . .     y 11   brow
      . E . . E .     y 10   eyes 1 texel each at x -2 and x 1 (columns 1 and 4), 2 apart
      . . . . . .     y  9   above the muzzle's top
      . N N N N .     y  8   muzzle 4 wide, centred, rows y 6..8, 2 long; nose across its top row
      . M M M M .     y  7
      . m m m m .     y  6   the mouth line
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_TILT = -25     # degrees; the neck at rest, nose down
TAIL_HANG = 60      # degrees; the tail at rest, hanging back and down
LEG = (3, 8, 3)


def _hip(box):
    """The pivot of a 3-wide leg: the top middle has no whole texel, so half a texel towards the
    mob's middle and front, the same on both sides through the mirror."""
    return (box.from_[0] + 1, box.to[1], (box.from_[2] + box.to[2]) // 2)


def build(form=None):
    mob = Model("spotted_hyena")

    body = mob.add(Part("body", pivot=(0, 10, 0)))
    chest = body.add(Box("chest", (8, 7, 9))).at((-4, 7, -7))
    rump = body.add(Box("rump", (8, 5, 6))).attach(chest, "back", align=["bottom"])

    head = body.add(Part("head", pivot=(0, 12, -7)))   # the neck's root, inside the chest's front
    neck = head.add(Part("neck", rotation=(NECK_TILT, 0, 0)))
    neck_box = neck.add(Box("neck", (6, 5, 5))).attach(chest, "front", align=["top"], inset=1)
    neck.pivot = neck_box.point("top", "back")   # tipped about its top: its underside stays clear of the front legs
    skull = head.add(Box("skull", (6, 6, 5))).at((-3, 6, -14))   # 1 into the tipped neck's front, its top 2 below the shoulders
    head.add(Box("muzzle", (4, 3, 2))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 3, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", LEG)).attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", LEG)).attach(rump, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    stub = tail.add(Box("tail", (2, 2, 6))).attach(rump, "back", align=["top"])
    tail.pivot = stub.point("top", "front")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
