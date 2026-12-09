"""The Alpine chamois (the main model: an adult in the summer coat).

Size: card 1.2 x 0.8 x 0.4 blocks -> about 19 long, 13 high at the back, 6 wide texels.
Real: shoulder 70-80 cm, head and body 110-130 cm; the head and horns stand above the back.

Part list (texels, w x h x l):
  body              chest 6x6x7, rump 6x5x6
    neck            4x6x4, slender and carried up
      head          skull 4x5x5, muzzle 2x3x3
        horn_right/left  3 boxes each: upright 1x4x1, hook back 1x1x2, tip down 1x1x1
        ear_right/left   1x3x1, pointed, leaning out
    front_leg_right/left  2x9x2 each
    hind_leg_right/left   2x9x2 each
    tail            2x2x1
  18 boxes, 6 of them the horns.

Proportion sheet (against the body length 13 = chest 7 + rump 6):
  head 8 long (skull + muzzle) = 0.62; vanilla heads are large against the body
  leg 7 visible under the chest = 0.54, against a body only 6 deep: leggier than the ibex
  (leg 9 / body 10 deep), the thin legs (2x2 against the ibex's 3x3) are a signature
  back top y 13 (card 0.8 block); skull y 16..21, horn tips y 25

Closest mobs: alpine_ibex (25 boxes, legs 3x3x9, head/body length 0.57, back 17),
red_deer. The chamois stays as blocky with fewer, slimmer boxes.

Signature features: the short upright horns hooked back at the tip, the slender neck and head
held high, the thin long legs. The white face with a black stripe through each eye is painted.

Face (front of the skull, 4 wide x 5 high, top row first; H horn base, E eye, M muzzle):
  H . . H   y 20   horn bases at x 1 and -2 (columns 3 and 0)
  . . . .   y 19
  E . . E   y 18   eyes on the skull's sides at y 18..19, the stripe runs from them to the muzzle
  . M M .   y 17   muzzle 2 wide (x -1..1), y 16..19, 3 long
  . M M .   y 16
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The horn's steps from the skull up, then back and down (size, corner of the right one).
HORN = (((1, 4, 1), (1, 21, -9)), ((1, 1, 2), (1, 24, -8)), ((1, 1, 1), (1, 23, -7)))
LEG = (2, 9, 2)


def build(form=None):
    mob = Model("alpine_chamois")

    body = mob.add(Part("body", pivot=(0, 10, 1)))
    body.add(Box("chest", (6, 6, 7))).at((-3, 7, -6))
    body.add(Box("rump", (6, 5, 6))).at((-3, 8, 1))

    neck = body.add(Part("neck", pivot=(0, 12, -5)))
    neck.add(Box("neck", (4, 6, 4))).at((-2, 11, -8))

    head = neck.add(Part("head", pivot=(0, 17, -7)))
    head.add(Box("skull", (4, 5, 5))).at((-2, 16, -10))
    head.add(Box("muzzle", (2, 3, 3))).at((-1, 16, -13))

    horn = head.add(Part("horn_right", pivot=(1, 21, -9), rotation=(0, 0, -8)))
    for i, (size, corner) in enumerate(HORN, 1):
        horn.add(Box(f"horn_{i}_right", size)).at(corner)
    head.add(mirror(horn))

    ear = head.add(Part("ear_right", rotation=(0, 0, -50)))
    ear_box = ear.add(Box("ear_right", (1, 3, 1))).at((1, 20, -7))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides; the legs reach a texel into the chest and rump.
    for name, z in (("front_leg", -5), ("hind_leg", 4)):
        leg = Part(f"{name}_right", pivot=(2, 8, z + 1))
        leg.add(Box(f"{name}_right", LEG)).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 12, 7)))
    tail.add(Box("tail", (2, 2, 1))).at((-1, 10, 7))

    mob.add_texture("alpine_chamois", texture.paint(mob))
    mob.add_texture("alpine_chamois_blink", texture.paint(mob, blink=True))
    return mob
