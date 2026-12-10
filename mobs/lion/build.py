"""The lion (the main model: the adult male).

Size: card 2 x 1.2 x 0.7 blocks -> about 32 long, 19 high, 11 wide texels. A real male lion is
about 1.7-2.5 m head and body (tail not counted), 1.2 m at the shoulder; the bear (2 m real) is 33
long here, so the lion stays near 32. Measured: 12 wide (the mane), 20 to the mane top (21 to the
ear tips), 33 long without the tail.

Part list (texels, w x h x l):
  body              chest 10x9x12 (y 9..18), rump 10x8x11 (y 10..18: the belly tucked up 1 at the
                    loins); chest_mane 12x11x7 over the shoulders and down the chest (y 9..20)
    head            skull 8x7x6 (y 12..19), muzzle 6x3x3 (the broad nose), carried low at the shoulder line
      jaw           the lower jaw 4x2x3 under the muzzle, visible at rest; opens for roar, bite, yawn
      mane          12x12x5 round the back of the skull: the face sticks out 3 + the muzzle 3; it hangs
                    1 below the chest as a throat beard (y 8..20)
      ear_right/left  2x2x1 round ears on the skull's top corners, in front of the mane
    front_leg_right/left  plain columns 4x10x4, flush with the body's sides
    hind_leg_right/left   plain columns 4x11x4 (1 into the tucked rump)
    tail            2x2x8, hanging back and down from the rump's top back edge
      tail_tip      2x2x8, 2 into the tail and bending further down about the middle of that
                    overlap, so the bend shows no gap (note 2); the dark tuft 2x3x4 at its end,
                    as wide as the tail and 1 fuller below (note 4: the 4x4x3 tuft looked bulky)
  16 boxes, as the bear.

Proportion sheet (against the body length 23 = chest 12 + rump 11; the closest mobs: bear, lynx):
  head 9 long (skull 6 + muzzle 3) = 0.39 of the body (bear 0.38, lynx 0.58); skull 8 wide on the 10-wide body
  legs 10 below the body = 0.43 of its length (bear 0.40, lynx 0.5); 4x4 = 0.4 of the body width
    (bear 6/14 = 0.43, lynx 3/8 = 0.38)
  back 18; the mane 2 above it at the shoulders; head top 19, ears 21

Signature features: the mane round head, neck and chest; the long, level, low body on straight
legs; the tail with its dark tuft. Spots, the pale belly and the black ear backs are painted.

Face (front of the skull, 8 wide x 7 high, top row first; E eye, M muzzle, J jaw below it):
  . . . . . . . .   y 18
  . E . . . . E .   y 17   eyes at x -3 and +2 (columns 1 and 6), 4 apart
  . . . . . . . .   y 16   (the muzzle's top row in front: the nose bridge)
  . M M M M M M .   y 15   muzzle 6 wide, centred, rows y 13..15, 3 long
  . M M M M M M .   y 14
  . M M M M M M .   y 13
  . . . . . . . .   y 12   the skull's bottom row; the jaw 4 wide below it, y 11..12, in front of the skull
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so a form can change them (female: no mane; young: a big head on short legs).
BODY_W = 10
CHEST = (BODY_W, 9, 12)
RUMP = (BODY_W, 8, 11)
LEG_FRONT = (4, 10, 4)
LEG_HIND = (4, 11, 4)
SKULL = (8, 7, 6)
MUZZLE = (6, 3, 3)
JAW = (4, 2, 3)
MANE = (12, 12, 5)
CHEST_MANE = (12, 11, 7)
EAR = (2, 2, 1)
TAIL, TAIL_TIP, TUFT = (2, 2, 8), (2, 2, 8), (2, 3, 4)
TIP_OVERLAP = 2   # texels of the tip inside the tail: the bend's pivot is in the middle of them
TAIL_DROOP, TIP_BEND = 48, 12   # note 5: a flatter bend, so the boxes' corners barely show at it
TAIL_ROOT_DROP = 2   # note 5: the root 2 below the rump's top edge   # degrees: the tail hangs back and down, its tip bends further


def build(form=None):
    mob = Model("lion")

    body = mob.add(Part("body", pivot=(0, 14, 0)))
    chest = body.add(Box("chest", CHEST)).at((-BODY_W // 2, 9, -12))
    rump = body.add(Box("rump", RUMP)).attach(chest, "back", align=["top"])
    body.add(Box("chest_mane", CHEST_MANE)).at((-CHEST_MANE[0] // 2, 9, -13))

    head = body.add(Part("head", pivot=(0, 16, -12)))   # the neck, at the chest's front face
    skull = head.add(Box("skull", SKULL)).at((-SKULL[0] // 2, 12, -19))
    muzzle = head.add(Box("muzzle", MUZZLE)).attach(skull, "front", offset={"top": -1})
    jaw = head.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", JAW)).attach(muzzle, "bottom", align=["front"], inset=0)
    jaw.pivot = jaw_box.point("top", "back")

    mane = head.add(Part("mane"))
    mane_box = mane.add(Box("mane", MANE)).at((-MANE[0] // 2, 8, -16))
    mane.pivot = mane_box.point("top", "back")

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", EAR)).attach(skull, "top", align=["right", "front"], offset={"back": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", LEG_FRONT)).attach(chest, "bottom", align=["right", "front"],
                                                                 inset=1, offset={"back": 1})
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", LEG_HIND)).attach(rump, "bottom", align=["right", "back"],
                                                              inset=1, offset={"front": 1})
    hind.pivot = column.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_DROOP, 0, 0)))
    root = tail.add(Box("tail", TAIL)).attach(rump, "back", align=["top"], inset=1, offset={"bottom": TAIL_ROOT_DROP})
    tail.pivot = root.point("top", "front")
    tip = tail.add(Part("tail_tip", rotation=(TIP_BEND, 0, 0)))
    tip_box = tip.add(Box("tail_tip", TAIL_TIP)).attach(root, "back", inset=TIP_OVERLAP)
    front = tip_box.point("front")
    tip.pivot = (front[0], front[1], front[2] + TIP_OVERLAP // 2)
    tip.add(Box("tuft", TUFT)).attach(tip_box, "back", align=["top"], inset=2)   # as wide as the tail, 1 fuller below (note 4)

    mob.add_texture("lion", texture.paint(mob))
    mob.add_texture("lion_blink", texture.paint(mob, blink=True))
    return mob
