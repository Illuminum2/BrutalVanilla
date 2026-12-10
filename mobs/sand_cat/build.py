"""The sand cat (the main model, an adult): started from the domestic cat's build script (branch
mob/domestic_cat, its SIZES table) and changed where the sand cat differs: lower on shorter legs, a
flat broad head, large ears set low and wide, a shorter tail carried low. Every measure is a name in
SIZES, so the kitten (the form young) changes numbers, not code.

Size (concept, note 1: about twice life, as the domestic cat, and a little smaller than it): a real
sand cat is 39 to 52 cm nose to rump and 24 to 36 cm at the shoulder, a domestic cat 46 and 25; here
the back is at 7 texels (0.44 block) against the domestic cat's 8, nose to rump 12 (0.75 block)
against 13, the body 4 wide as the domestic cat's.
The closest mobs: the domestic cat (back 8, chest and rump 4x4x5, 13 boxes) and our lynx (back 13).

Part list (texels, w x h x l):
  body                    pivot at the waist
    chest       4x4x5     y 3..7; the front legs and the head hang from it
    head                  pivot at the neck, inside the chest's front
      skull     6x3x4     y 5..8, 1 into the chest; as wide as the domestic cat's but a texel lower:
                          the flat, broad skull
      muzzle    2x1x1     the short nose, at the bottom middle of the face
      ear_right/left 3x3x1 on the skull's top, reaching 1 past its side, tipped 25 deg outwards
                          about their bottom inner edge, so the outer corner of the base comes down
                          beside the skull: the large, broad ears set low and wide (10 across the tips)
    rump                  pivot at the waist
      rump      4x4x4     y 3..7, 1 into the chest
      hind_leg_right/left 2x4x2, flush with the rump's sides and back
      tail                1x1x3 from the rump's top back edge, hanging 50 deg
        tail_mid  1x1x2   10 deg back up
          tail_tip 1x1x2  10 deg further up: carried low, nearly straight
    front_leg_right/left  2x4x2, flush with the chest's sides and front
  13 boxes, as the domestic cat.

Proportion sheet (against the body length 8, chest and rump with their 1 overlap):
  head 4 + muzzle 1 = 5 long = 0.63 of the body (domestic cat 0.56); 6 wide on the 4-wide body
  (1.5), 3 high against the domestic cat's 4: wider than high, 2.0 against 1.5
  legs 3 below the body = 0.38 of it (domestic cat 0.44): the belly near the ground
  tail 7 long = 0.88 of the body (a real sand cat's tail is 0.6 of its head and body; domestic 1.0)
  back 7, head top 8, ear tips 10.7; 17 long with the tail, 10 wide across the ears

Signature features: the flat head wider than high with the ears sticking out low to the sides, the
low body on short legs, the tail held low; the pale fur, faint leg bands, ringed tail and furred
soles are painted.

Face (front of the skull, 6 wide x 3 high, top row first; E eye, M muzzle in front of the face):
      . . . . . .     y 7   the ears' bases at the top corners, outside this face
      . E . . E .     y 6   eyes 1 wide, 2 apart, x -2..-1 and 1..2
      . . M M . .     y 5   muzzle 2 wide, centred, sticking out 1; the cheeks beside it
"""

from brutalvanilla.build import Box, Model, Part, mirror


SIZES = {
    "chest": (4, 4, 5),       # w, h, l
    "rump": (4, 4, 4),
    "belly": 3,               # height of the body's underside: the legs show this much
    "skull": (6, 3, 4),
    "head_raise": 2,          # the skull's bottom sits this far above the body's bottom
    "muzzle": (2, 1, 1),
    "ear": (3, 3, 1),
    "ear_back": 1,            # the ears stand this far behind the face
    "ear_out": 25,            # degrees the ears tip outwards at rest
    "ear_over": 1,            # texels each ear's base reaches out past the side of the skull
    "front_leg": (2, 2),      # w, l; the height follows from the belly
    "hind_leg": (2, 2),
    "tail": (("tail", 3, 50), ("tail_mid", 2, -10), ("tail_tip", 2, -10)),   # name, length, bend
}
FORMS = {None: SIZES}


def _hip(box):
    """The middle of a leg's top; where the leg is an odd number of texels wide or long, half a texel
    towards the mob's middle and the front, as pivots are whole texels."""
    return (box.from_[0] + box.size[0] // 2, box.to[1], box.from_[2] + box.size[2] // 2)


def body(s):
    """The form's parts and boxes, from its sizes; no animations or textures."""
    mob = Model("sand_cat")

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
    # The ear tips outwards about its bottom inner edge (+z lifts the right side, so the right ear
    # takes a negative roll); its outer bottom corner sinks into the side of the skull.
    ear = head.add(Part("ear_right", rotation=(0, 0, -s["ear_out"])))
    ear_box = ear.add(Box("ear_right", s["ear"])).attach(skull, "top", align=["right", "front"],
                                                         offset={"back": s["ear_back"], "right": s["ear_over"]})
    ear.pivot = (ear_box.from_[0], ear_box.from_[1], ear_box.to[2])   # its bottom inner back corner
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (s["front_leg"][0], belly + 1, s["front_leg"][1])))
    column.attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    body.add(front)
    body.add(mirror(front))

    rump = body.add(Part("rump"))
    rump_box = rump.add(Box("rump", s["rump"])).attach(chest, "back", align=["bottom"], inset=1)
    rump.pivot = (0, belly + chest_h // 2, rump_box.from_[2])   # the waist, in the middle of the overlap's front

    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (s["hind_leg"][0], belly + 1, s["hind_leg"][1])))
    column.attach(rump_box, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    rump.add(hind)
    rump.add(mirror(hind))

    parent, start = rump, rump_box.to[2]
    for i, (name, length, bend) in enumerate(s["tail"]):
        section = parent.add(Part(name, rotation=(bend, 0, 0)))
        box = section.add(Box(name, (1, 1, length))).at((0, rump_box.to[1] - 1, start))
        # Each turns about the edge on the outside of its bend, so the sections stay joined there and
        # the inside of the bend sinks into the section before: the root hangs down about its top
        # front edge on the rump, the others bend up about their bottom front edge.
        section.pivot = box.point("top", "front", "left") if i == 0 else box.point("bottom", "front", "left")
        parent, start = section, start + length
    return mob


def build(form=None):
    """The main model (form None) or a form."""
    return body(FORMS[form])
