"""The polar bear (sea ice, the main model): a rework of vanilla's polar bear.

Note 15: the brown bear's layout (mobs/bear/build.py: chest + rump, skull + snout, ears, legs,
tail, belly fringes; the same part names and pivots at the same joints) about 15% larger, so its
animations carry over; with the polar bear's own features: no shoulder hump, a short neck box,
a muzzle on a jaw, no neck ruff.

Size: card 2.4 x 1.4 x 0.9 blocks -> about 38 long, 22 high, 14 wide texels. A real male is
2.4-2.6 m head and body and 1.3-1.6 m at the shoulder (Wikipedia), larger than the brown bear
(our `bear`: 14 x 23 x 33 texels with its hump, back 21); here 16 x 21 x 37: longer, wider,
the back as high as the brown bear's, without the hump.

Part list (texels, w x h x l; the brown bear's in brackets):
  body              chest 16x11x14 (14x10x13), rump 14x10x13 (14x10x12): 1 narrower each side, 1 lower (note 17); no shoulders, no hump
    head            pivot at the neck's base inside the chest
      neck          neck 10x6x4, a part of its own resting 15 degrees nose down, its end inside the skull
      skull 8x7x6 (8x7x6), muzzle 4x3x3 on a jaw 4x1x2 (snout 4x4x3): the mouth line
      ear_right/left  2x2x1 each, on the skull's top corners (as the bear's)
    front_leg_right/left  6x11x6 (6x10x6): 10 below the belly as the bear's
    hind_leg_right/left   6x11x6
    tail            stub 4x3x2 (4x3x2)
    fringe_right/left  planes 0x2x10 hanging from the belly's side edges between the legs (as the bear's)
  15 boxes (the brown bear has 16: with its shoulders, hump and ruff, without neck and jaw).

Proportion sheet (against the body length 26 = chest 14 + rump 13 - 1 overlap):
  head 9 long (skull + muzzle) = 0.35, plus the neck 4 (about 1-2 showing); brown bear 9/24 = 0.38
  head width 8 / body 16 = 0.5 (brown bear 8/14 = 0.57): the narrower head
  leg 11 high (10 below the belly) = 0.42 of the body length (brown bear 0.42); body depth 11 = 0.42
  legs 6 wide on a 16-wide body, 4 apart (the bear: 6 on 14, 2 apart): slimmer-looking legs (note 15)
  back: chest top 21, rump top 20 (the brown bear's back 21, hump 23); head top 19, below the back

Signature features: the neck carried low, the narrower long head, a level back with no
shoulder hump, the heavy wide body on straight legs with big paws (painted).

Face (front of the skull, 8 wide x 7 high, top row first; M muzzle, E eye), as the brown bear's:
  . . . . . . . .   y 18
  . . . . . . . .   y 17
  . E . . . . E .   y 16   eyes at x -3 and +2 (columns 1 and 6), 4 apart
  . . M M M M . .   y 15   muzzle 4 wide, centred (x -2..2), rows y 13..15, 3 long
  . . M M M M . .   y 14
  . . M M M M . .   y 13
  . . J J J J . .   y 12   jaw (J) under it, 1 shorter: the mouth line
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

CHEST = (16, 11, 14)
RUMP = (14, 10, 13)               # a step smaller than the chest, so the two read apart (notes 11, 17)
LEG = (6, 11, 6)                  # every leg, 1 of it inside the body; 10 below the belly as the brown bear's
NECK = (10, 6, 4)                 # wider than the skull, so no side lies in the skull's plane; its end 1.9 inside the skull
NECK_DROP = -15                   # the neck's rest angle: nose down
SKULL = (8, 7, 6)                 # as the brown bear's; 7 high, so the sloping neck (6.4 high across) ends inside it
MUZZLE = (4, 3, 3)                # note 12
JAW = (4, 1, 2)
EYES = ((-3, 16), (2, 16))        # the eyes' texels on the skull's front (x of the texel's left edge, y)


def build(form=None):
    mob = Model("polar_bear")

    body = mob.add(Part("body", pivot=(0, 15, 0)))
    chest = body.add(Box("chest", CHEST)).at((-8, 10, -13))
    rump = body.add(Box("rump", RUMP)).attach(chest, "back", align=["bottom"], inset=1)

    head = body.add(Part("head", pivot=(0, 17, -11)))   # the neck's base, inside the chest
    neck = head.add(Part("neck", pivot=(0, 19, -12), rotation=(NECK_DROP, 0, 0)))
    neck.add(Box("neck", NECK)).at((-5, 13, -16))   # meets the skull's back at y 12.3..18.5, inside its 12..19; lowest corner 12.16 (notes 4, 5, 7)
    skull = head.add(Box("skull", SKULL)).at((-4, 12, -20))
    head.add(Box("muzzle", MUZZLE)).attach(skull, "front", align=["bottom"], offset={"top": 1})
    head.add(Box("jaw", JAW)).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, hip, end in (("front_leg", chest, "front"), ("hind_leg", rump, "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", LEG)).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", (4, 3, 2))).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front")

    fringe = Part("fringe_right")   # long belly fur between the legs, as the brown bear's flank fringes
    fringe_plane = fringe.add(Box("fringe_right", (0, 2, 10))).at((7, 8, -5))   # under both boxes: the rump is 14 wide
    fringe.pivot = fringe_plane.point("top")
    body.add(fringe)
    body.add(mirror(fringe))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True))
    return mob
