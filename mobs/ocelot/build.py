"""The ocelot: a slender, low cat with a long tail held low; the detail (blotch chains, pale ear
spots, the pale chin and belly, the dark tail rings) is painted.

Size: card 1 x 0.55 x 0.35 blocks (length without the tail x height to the back x width)
-> about 16 long, 9 high, 6 wide texels. A real ocelot is about 0.65 of a lynx (body 70-90 cm
against 80-130, shoulder 40-50 cm against 60-75); our lynx is 18 long (head and body), back at 13,
so the ocelot's back at 9 and 16 long fit that.

Part list (texels, w x h x l):
  body              one box 6x5x11, y 4..9, a level back
    head            6x5x4, y 6..11, 1 into the body's front, its top 2 above the back; muzzle 4x2x1 at its bottom
      ear_right/left  2x2x1 on the head's top outer corners, short and rounded (the corners painted)
    front_leg_right/left, hind_leg_right/left  plain columns 2x5x2, 4 below the body, flush with its sides and ends
    tail            2x2x9, from the body's top back edge, hanging back and down 45 deg
  10 boxes.

Proportion sheet (against the body length 11; the closest mobs: lynx, badger):
  head 4 + muzzle 1 = 5 long = 0.45 of the body (lynx 0.58: the ocelot's head is smaller, its body longer)
  head 6 wide as the 6-wide body (lynx 6 on 8): the round cat head
  legs 4 below the body = 0.36 of it, 2x2 = 1/3 of the body's width (lynx 6 = 0.5, 3/8): long, low body
  tail 9 = 0.8 of the body (real: 26-45 cm on 70-90 cm, about half; longer here so it reads as the ocelot's)
  back 9, head top 11, ear tips 13

Signature features: the long low body with the long low tail, the round head with short rounded
ears, the chained blotches (painted).

Face (front of the head, 6 wide x 5 high, top row first; E eye, P pupil, W pale, M muzzle, N nose):
      . . . . . .     y 10   the dark forehead stripes (painted)
      E P . . P E     y 9    eyes 2 wide on the outer columns, pupils inside, 2 apart
      W . . . . W     y 8    pale rims under the eyes, the dark cheek stripe beside them
      . M N N M .     y 7    muzzle 4 wide, centred, rows y 6..7, 1 long; the nose on top of it
      . M M M M .     y 6    the pale chin
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build():
    mob = Model("ocelot")

    body = mob.add(Part("body", pivot=(0, 7, 0)))
    torso = body.add(Box("body", (6, 5, 11))).at((-3, 4, -5))

    head = body.add(Part("head", pivot=(0, 8, -5)))   # the neck, at the body's front face inside the head
    skull = head.add(Box("head", (6, 5, 4))).attach(torso, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    # Plain column legs 2x2, flush with the body's sides and ends, 1 into it.
    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (2, 5, 2))).attach(torso, "bottom", align=["right", "front"], inset=1)
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (2, 5, 2))).attach(torso, "bottom", align=["right", "back"], inset=1)
    hind.pivot = column.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(45, 0, 0)))   # held low, back and down
    rod = tail.add(Box("tail", (2, 2, 9))).attach(torso, "back", align=["top"], inset=1)
    tail.pivot = rod.point("top", "front")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
