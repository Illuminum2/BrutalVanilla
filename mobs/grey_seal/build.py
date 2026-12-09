"""The grey seal (the main model: an adult bull).

Size: card 2.6 x 0.8 x 0.8 blocks -> 42 texels nose to tail (the real standard length, flippers not
counted), 13 high with the head raised, 13 wide; the hind flippers add 4 behind the tail.
It lies on its belly: the chest, loin and pelvis rest on y = 0. Seals have no standing pose; the rig's
leg parts are the flippers.

Part list (texels, w x h x l; z grows towards the tail):
  body                  chest 12x10x14: shoulders to the waist, the widest and highest part
    neck                neck 10x8x6, thick (a bull's), 1 inside the chest
      head              skull 8x6x6, muzzle 6x5x5 (the long, nearly straight "Roman" profile)
        jaw             jaw 4x1x5 under the muzzle
    front_leg_right/left  fore flipper 2x6x4, hanging at the chest's side, 1 inside it
    hips                loin 10x8x7, pelvis 8x6x6: the lower back bends here (galumph, swim)
      tail              2x1x3, between the hind flippers' roots
      hind_leg_right/left  hind flipper 2x4x7 each, held together pointing back, soles inward
  10 boxes, 10 groups.

Proportion sheet (against the nose-to-tail length 42):
  head (skull + muzzle) 11 = 0.26; neck 5 visible = 0.12; chest 14 = 0.33; loin + pelvis 12 = 0.29
  height: chest 10 = 0.24, head top 12; width: chest 12, loin 10, pelvis 8 (the spindle tapers back)
  fore flipper 6 high, 4 long; hind flipper 7 long = 0.17
Closest mobs: crocodile (low, belly near the ground; 29 cubes, body 12x8x20, head/body length 0.8) and
eurasian_beaver (aquatic, 12 cubes). The seal has fewer parts that stick out, so fewer boxes.

Signature features: the spindle-shaped body that tapers to the hind flippers, the long straight
head of the bull, the thick neck; the blotched coat is texture.

Face (front, 8 wide, right of the mob on the left; E eye, M muzzle, N nostrils, J jaw):
  # # # # # # # #   y 11   skull top row (forehead)
  E M M M M M M E   y 10   eyes on the skull's front corners and sides, 1 texel beside the muzzle
  E M M M M M M E   y 9
  . M N N N N M .   y 8    nostrils across the muzzle's front
  . M M M M M M .   y 7
  . M M M M M M .   y 6    muzzle bottom; skull bottom at y 6 too
  . . J J J J . .   y 5    jaw 4 wide
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

CHEST = (12, 10, 14)
CHEST_FRONT = -9          # z of the chest's front face
LOIN = (10, 8, 7)
PELVIS = (8, 6, 6)
NECK = (10, 8, 7)
NECK_TILT = 20            # degrees the neck rises forward at rest; the head is turned back level
FORE_REST = -25           # degrees the fore flippers lie back at rest
SKULL = (8, 6, 6)
MUZZLE = (6, 5, 5)
JAW = (4, 1, 5)
FORE_FLIPPER = (2, 6, 4)
HIND_FLIPPER = (2, 4, 7)


def build(form=None):
    mob = Model("grey_seal")

    body = mob.add(Part("body", pivot=(0, 5, -2)))
    cw, ch, cl = CHEST
    chest = body.add(Box("chest", CHEST)).at((-cw // 2, 0, CHEST_FRONT))
    chest_back = CHEST_FRONT + cl

    # The neck leaves the chest's front low, a texel inside it, and rises forward at NECK_TILT; the
    # head on it is turned back level. Children are placed as if the neck were not turned.
    neck = body.add(Part("neck", pivot=(0, 6, CHEST_FRONT + 1), rotation=(NECK_TILT, 0, 0)))
    nw, nh, nl = NECK
    neck_front = CHEST_FRONT + 1 - nl
    neck_box = neck.add(Box("neck", NECK)).at((-nw // 2, 2, neck_front))

    head = neck.add(Part("head", pivot=(0, 6, neck_front + 1), rotation=(-NECK_TILT, 0, 0)))
    skull = head.add(Box("skull", SKULL)).attach(neck_box, "front", inset=1)
    muzzle = head.add(Box("muzzle", MUZZLE)).attach(skull, "front", align=["bottom"])
    jaw = head.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", JAW)).attach(muzzle, "bottom", align=["front"])
    jaw.pivot = jaw_box.point("back", "top")

    # Fore flippers: at the chest's sides, a texel inside, 2 texels behind its front; at rest they
    # lie back along the body (FORE_REST), the tip behind the shoulder.
    fore = Part("front_leg_right", rotation=(FORE_REST, 0, 0))
    flipper = fore.add(Box("front_leg_right", FORE_FLIPPER)).attach(
        chest, "right", align=["bottom", "front"], inset=1, offset={"back": 2, "top": 1})
    fore.pivot = flipper.point("top")
    body.add(fore)
    body.add(mirror(fore))

    # The lower back: loin and pelvis taper towards the tail; the joint is at the chest's back.
    hips = body.add(Part("hips", pivot=(0, 4, chest_back - 1)))
    loin = hips.add(Box("loin", LOIN)).attach(chest, "back", align=["bottom"], inset=1)
    pelvis = hips.add(Box("pelvis", PELVIS)).attach(loin, "back", align=["bottom"], inset=1)
    pelvis_back = chest_back - 1 + LOIN[2] - 1 + PELVIS[2]

    tail = hips.add(Part("tail", pivot=(0, 4, pelvis_back - 1)))
    tail.add(Box("tail", (2, 1, 3))).attach(pelvis, "back", align=["bottom"], inset=1, offset={"top": 4})

    # Hind flippers: side by side behind the pelvis, soles facing each other, resting on the ground.
    hind = Part("hind_leg_right", pivot=(1, 2, pelvis_back - 1))
    hind.add(Box("hind_leg_right", HIND_FLIPPER)).at((0, 0, pelvis_back - 1))
    hips.add(hind)
    hips.add(mirror(hind))

    mob.add_texture("grey_seal", texture.paint(mob))
    mob.add_texture("grey_seal_blink", texture.paint(mob, blink=True))
    return mob
