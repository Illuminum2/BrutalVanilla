"""Cattle: the vanilla cow reworked. The main model is the cow (with udder); the forms male (the
bull) and young (the calf) come in the variants step.

Size: card 2.0 x 1.4 x 0.7 blocks -> about 32 long, 22 high, 11 wide texels. Against the bison
(real 3.0 m head and body, 1.88 m at the withers; model 42 x 29, so 0.87 and 0.96 of life),
a cow of about 2.4 m and 1.40 m at the withers comes to 33 x 21: kept at 32 x 22, the vanilla
cow's height. 12 wide, as vanilla's body, so the legs and the head turn about whole texels.

Part list (texels, w x h x l):
  body              barrel 12x11x22 (y 11..22), the udder 4x2x5 under its back half
                    (the hip bones are painted: a hips box was removed, note 3)
    neck            6x7x6, its back half inside the barrel's front; shows 3 texels, reaches down to graze;
                    the dewlap 2x3x4 under it
    head            skull 8x7x5, muzzle 6x4x3 on the skull's front, bottom flush;
                    horn 2x1x1 out of each top corner, horn_tip 1x2x1 up from its end (boxes of the head)
      ear_right/left  3x2x1 each, out of the skull's sides below the horns
    front_leg_right/left  4x12x4, flush with the barrel's sides, one texel in from its front
    hind_leg_right/left   4x12x4, flush with the sides, one texel in from its back
    tail            2x12x1 from the barrel's top back edge down to the hocks; the switch 2x3x2 at its end
  18 boxes (vanilla cow 10, bison 23, musk ox 18).

Proportion sheet (against the barrel's length 22):
  head 8 long (skull 5 + muzzle 3) = 0.36; vanilla cow 6/18 = 0.33, bison 0.37
  head 8 wide / barrel 12 = 0.67 (vanilla 8/12); head 7 high / barrel 11 = 0.64 (vanilla 8/10)
  leg 11 under the barrel = 0.50 of its length; vanilla 12/18 = 0.67, bison 0.35: a cow stands
    on longer legs than a bison; real cow: chest about half the withers height, so 11 of 22
  back 22 above the ground, skull top 19: the head hangs just below the back line
  legs 4x4 as vanilla's (bison 6x6 fore, musk ox 4x4)

Signature features: the long, level box of a back on four straight legs; the large blunt
head with a broad muzzle; short horns curving up and the ears out sideways below them;
the udder.

Face (front of the head, 8 wide, top row first; E eye on the skull's front corner, H horn
beside it, M muzzle, N nostril):
  H . . . . . . . . H   y 18   horns stick out sideways at y 18..19, tips up to y 21
    . . . . . . . .     y 17   forehead (curls painted)
    E . . . . . . E     y 16   eyes at x -4 and +3 (columns 0 and 7), on the skull's front corners
    . M M M M M M .     y 15   muzzle 6 wide, centred, y 12..16, 3 long
    . M N M M N M .     y 14   nostrils at x -2 and +1
    . M M M M M M .     y 13
    . M M M M M M .     y 12
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


# The body (texels). Sizes w x h x l; a form changes these.
COW = dict(
    barrel=(12, 11, 22), belly=11,
    neck=(6, 7, 6), neck_up=2,
    skull=(8, 7, 5), muzzle=(6, 4, 3), skull_up=1,
    horn=(2, 1, 1), horn_tip=(1, 2, 1),
    ear=(3, 2, 1),
    leg=(4, 12, 4),
    udder=(4, 2, 5),
    dewlap=(2, 3, 4),
    tail=(2, 12, 1), switch=(2, 3, 2),
)
BODY = {None: COW}


def build(form=None):
    """The main model, the cow."""
    mob = Model("cattle")
    size = BODY[form]
    barrel_w, barrel_h, barrel_l = size["barrel"]
    belly = size["belly"]
    front = -barrel_l // 2

    body = mob.add(Part("body", pivot=(0, belly + barrel_h // 2, 0)))
    barrel = body.add(Box("barrel", size["barrel"])).at((-barrel_w // 2, belly, front))

    # The neck: its own part, half inside the barrel at rest; grazing tips it down.
    neck_w, neck_h, neck_l = size["neck"]
    neck_y = belly + size["neck_up"]
    neck = body.add(Part("neck", pivot=(0, neck_y + neck_h // 2, front + neck_l // 2)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, neck_y, front - neck_l // 2))
    # The dewlap: the fold of skin under the throat, down to the brisket (note 2).
    dewlap_w, dewlap_h, dewlap_l = size["dewlap"]
    neck.add(Box("dewlap", size["dewlap"])).at((-dewlap_w // 2, neck_y - dewlap_h, front - neck_l // 2))

    # The head hangs from the neck's front end.
    skull_w, skull_h, skull_l = size["skull"]
    neck_front = front - neck_l // 2
    head = body.add(Part("head", pivot=(0, neck_y + neck_h // 2 + 1, neck_front + 1)))
    skull = head.add(Box("skull", size["skull"])).at((-skull_w // 2, belly + size["skull_up"], neck_front + 1 - skull_l))
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    half, top, face = skull_w // 2, skull.to[1], skull.from_[2]
    horn_w, horn_h, horn_l = size["horn"]
    for side, sign in (("right", 1), ("left", -1)):
        x = half if sign > 0 else -half - horn_w
        tip_x = x + horn_w - 1 if sign > 0 else x
        head.add(Box(f"horn_{side}", size["horn"])).at((x, top - horn_h, face + 2))
        head.add(Box(f"horn_tip_{side}", size["horn_tip"])).at((tip_x, top, face + 2))
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", size["ear"])).at((half, top - 4, face + 3))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # The udder under the barrel's back half, in front of the hind legs.
    udder_w, udder_h, udder_l = size["udder"]
    leg_w, leg_h, leg_l = size["leg"]
    back = front + barrel_l
    body.add(Box("udder", size["udder"])).at((-udder_w // 2, belly - udder_h, back - 1 - leg_l - udder_l))

    for name, end in (("front_leg", "front"), ("hind_leg", "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}
        box = leg.add(Box(f"{name}_right", size["leg"])).attach(barrel, "bottom", align=["right", end], inset=1,
                                                               offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail_w, tail_h, tail_l = size["tail"]
    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", size["tail"])).at((-tail_w // 2, belly + barrel_h - 1 - tail_h, back))
    # The switch: the tuft at the tail's end, thicker than the tail (note 2).
    switch_w, switch_h, switch_l = size["switch"]
    tail.add(Box("switch", size["switch"])).at((-switch_w // 2, tail_box.from_[1] - 1, back))
    tail.pivot = tail_box.point("top", "front")

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
