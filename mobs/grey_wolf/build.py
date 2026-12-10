"""The grey wolf (the main model): a rework of vanilla's wolf, its silhouette kept (a deep maned
chest, a slimmer body behind it, a square head with a long muzzle, upright ears, a hanging tail),
built from a few clean boxes with the detail painted.

Size: a real grey wolf is 1.05-1.6 m head and body, 0.6-0.85 m at the shoulder; the card says
1.3 x 0.85 x 0.4 blocks -> about 21 long (head and body, no tail), 14 to the shoulder, 8 wide
(the mane). Larger than the lynx (body 12, back 13), as in life.

Part list (texels, w x h x l):
  body              chest 8x7x7, y 7..14, z -8..-1 (the mane, the vanilla wolf's "mane" box);
                    rump 6x6x7, y 7..13, z -1..6, a texel lower and narrower behind
    head            a cube 6x6x5, its top at 16, 1 into the chest; muzzle 4x3x3 at its bottom
      ear_right/left  2x3x1 on the head's top outer corners, upright
    front_leg_right/left, hind_leg_right/left  plain columns 2x8x3, 7 below the body, 1 inside it,
                    flush with the chest's and rump's sides and ends (hind legs 2 apart, front 4)
    tail            2x9x3 hanging from the rump's top back edge, swung back 25 deg
  11 boxes.

Proportion sheet (against the body length 14; the closest mobs: lynx 13 boxes, vanilla wolf 10):
  head 5 + muzzle 3 = 8 long = 0.57 of the body (lynx 0.58); 6 wide on the 8-wide chest (vanilla 6 on 8)
  legs 7 below the body = 0.5 of it, 2x3 = 2/8 of the chest's width (vanilla wolf 2/8, lynx 3/8)
  back 14 at the shoulder, 13 at the rump, head top 16, ear tips 19

Signature features: the long muzzle, the upright ears, the deep maned chest over a slim rump, the
low hanging bushy tail; the mask, saddle and pale belly are painted.

Face (front of the head, 6 wide x 6 high, top row first; E eye, B brow, M muzzle, C pale cheek):
      . . . . . .     y 15
      . B . . B .     y 14   pale brows over the eyes
      E E . . E E     y 13   eyes 2 wide on the outer columns, 2 apart
      C M M M M C     y 12   muzzle 4 wide, centred, rows y 10..12, 3 long; the cheeks beside it pale
      C M M M M C     y 11
      C M M M M C     y 10
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


LEG = (2, 8, 3)   # slim from the front, as a wolf's legs are; 3 deep from the side
TAIL = (2, 9, 3)   # 2 wide so it turns about the middle; 3 deep, bushy from the side
TAIL_HANG = -25   # degrees: the tail's tip swung back from hanging straight down


def _hip(box):
    """The top middle of a 3-deep leg box has no whole-texel z: the pivot sits half a texel towards
    the front."""
    return ((box.from_[0] + box.to[0]) // 2, box.to[1], (box.from_[2] + box.to[2]) // 2)


def build(form=None):
    mob = Model("grey_wolf")

    body = mob.add(Part("body", pivot=(0, 10, 0)))
    chest = body.add(Box("chest", (8, 7, 7))).at((-4, 7, -8))
    rump = body.add(Box("rump", (6, 6, 7))).at((-3, 7, -1))

    head = body.add(Part("head", pivot=(0, 12, -8)))   # the neck, at the chest's front face inside the head
    skull = head.add(Box("head", (6, 6, 5))).attach(chest, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", (4, 3, 3))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 3, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, torso, end in (("front_leg_right", chest, "front"), ("hind_leg_right", rump, "back")):
        leg = Part(name)
        column = leg.add(Box(name, LEG)).attach(torso, "bottom", align=["right", end], inset=1)
        leg.pivot = _hip(column)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    tail.add(Box("tail", TAIL)).at((-1, 12 - TAIL[1], 5))   # hangs from just under the rump's top back edge, 1 into it
    tail.pivot = (0, 12, 6)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
