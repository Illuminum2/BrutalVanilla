"""The domestic cat (the main model, a brown tabby tom-sized adult): the rework of vanilla's cat and
the base the small wild cats (the sand cat first) and the kitten are derived from. Every measure is
a name in SIZES, so a derived cat changes numbers, not code.

Size (concept, about twice life): a real cat is 46 cm nose to rump and 25 cm at the shoulder;
here the back is at 8 texels (0.5 block), nose to rump 13 (0.81 block), the body 4 wide.
The closest mobs: our lynx (back 13, body 8x7x12, 13 boxes) and the skunk (back 6, 14 boxes).

Part list (texels, w x h x l):
  body                    pivot at the waist
    chest       4x4x5     y 4..8; the front legs and the head hang from it
    head                  pivot at the neck, inside the chest's front
      skull     6x4x4     y 6..10, 1 into the chest; wider than the body, as a cat's round head
      muzzle    2x2x1     the nose and mouth, at the bottom middle of the face
      ear_right/left 2x2x1 on the skull's top outer corners, 1 behind its front
    rump                  pivot at the waist: bends for sitting, curling up and the gallop
      rump      4x4x5     y 4..8, 1 into the chest
      hind_leg_right/left 2x5x2, flush with the rump's sides and back
      tail                1x1x5 from the rump's top back edge, hanging 35 deg; its own pivot row
        tail_tip  1x1x4   curving up 30 deg from the tail's end
    front_leg_right/left  2x5x2, flush with the chest's sides and front
  12 boxes.

The tail is 1 wide and so sits half a texel right of the middle (sizes and corners are whole
texels): a 2x2 tail would be half the body's width, a lynx's stub rather than a cat's whip.

Proportion sheet (against the body length 9, chest and rump with their 1 overlap):
  head 4 + muzzle 1 = 5 long = 0.56 of the body; 6 wide on the 4-wide body (1.5; vanilla heads are large)
  legs 4 below the body = 0.44 of it, 2x2 = half the body's width each, the pair fills it
  tail 9 long = 1.0 of the body (a real cat's tail is 0.65 of its head and body)
  back 8, head top 10, ear tips 12

Signature features: the round head wider than the body with the two upright ears, the long thin
tail, the slim body on straight legs; the tabby stripes are painted.

Face (front of the skull, 6 wide x 4 high, top row first; E eye, M muzzle in front of the face):
      . . . . . .     y 9
      . E . . E .     y 8   eyes 1 wide, 2 apart, x -2..-1 and 1..2
      . . M M . .     y 7   muzzle 2 wide, centred, rows y 6..7, sticking out 1; whisker pads painted beside it
      . . M M . .     y 6
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


SIZES = {
    "chest": (4, 4, 5),       # w, h, l
    "rump": (4, 4, 5),
    "belly": 4,               # height of the body's underside: the legs show this much
    "skull": (6, 4, 4),
    "head_raise": 2,          # the skull's bottom sits this far above the body's bottom
    "muzzle": (2, 2, 1),
    "ear": (2, 2, 1),
    "ear_back": 1,            # the ears stand this far behind the face
    "front_leg": (2, 2),      # w, l; the height follows from the belly
    "hind_leg": (2, 2),
    "tail": (1, 1, 5),
    "tail_tip": (1, 1, 4),
    "tail_droop": 35,         # degrees the tail hangs at rest
    "tail_curl": -30,         # degrees the tip curves back up
}


def build(form=None, sizes=SIZES):
    mob = Model("domestic_cat")
    s = sizes

    chest_w, chest_h, chest_l = s["chest"]
    belly = s["belly"]
    back = belly + chest_h
    body = mob.add(Part("body", pivot=(0, belly + chest_h // 2, 0)))
    chest = body.add(Box("chest", s["chest"])).at((-chest_w // 2, belly, -chest_l + 1))

    head = body.add(Part("head"))
    skull = head.add(Box("skull", s["skull"])).attach(chest, "front", align=["bottom"], inset=1,
                                                      offset={"top": s["head_raise"]})
    head.pivot = (0, back - 1, chest.from_[2])   # the neck: at the chest's front face, a texel below the back
    head.add(Box("muzzle", s["muzzle"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", s["ear"])).attach(skull, "top", align=["right", "front"],
                                                         offset={"back": s["ear_back"]})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (s["front_leg"][0], belly + 1, s["front_leg"][1])))
    column.attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = column.point("top")
    body.add(front)
    body.add(mirror(front))

    rump = body.add(Part("rump"))
    rump_box = rump.add(Box("rump", s["rump"])).attach(chest, "back", align=["bottom"], inset=1)
    rump.pivot = (0, belly + chest_h // 2, rump_box.from_[2])   # the waist, in the middle of the overlap's front

    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (s["hind_leg"][0], belly + 1, s["hind_leg"][1])))
    column.attach(rump_box, "bottom", align=["right", "back"], inset=1)
    hind.pivot = column.point("top")
    rump.add(hind)
    rump.add(mirror(hind))

    tail = rump.add(Part("tail", rotation=(s["tail_droop"], 0, 0)))
    tail_box = tail.add(Box("tail", s["tail"])).attach(rump_box, "back", align=["top", "left"],
                                                       offset={"right": rump_box.size[0] // 2})
    tail.pivot = tail_box.point("top", "front", "left")
    tip = tail.add(Part("tail_tip", rotation=(s["tail_curl"], 0, 0)))
    tip_box = tip.add(Box("tail_tip", s["tail_tip"])).attach(tail_box, "back", align=["top"])
    tip.pivot = tip_box.point("top", "front", "left")

    for coat in texture.COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob
