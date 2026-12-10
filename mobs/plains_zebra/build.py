"""The plains zebra: the main model (the adult stallion).

Size: card 2.3 x 1.4 x 0.6 blocks -> 35.3 long overall (body 22, the muzzle 13 in front of the
chest), 22 high at the withers, 26 at the poll, 28 at the ears, 10 wide texels. The head is
carried low and relaxed, the poll 4 texels above the withers (the contributor's choice, note 4).

Approach: blocky, as the style guide asks. One box per part, the body two shaped boxes as the
ibex's (a deep chest, a slightly shallower rump), the neck one box set at its lean, the head
skull + muzzle + jaw as the badger's, so the nose bridge slopes instead of stepping. The mane,
the stripes, the black muzzle, the hooves and the tail tuft are painted; no box for them.

Part list (texels, w x h x l):
  body              chest 8x9x12 (the withers), rump 8x8x10: the belly rises a texel to the flank
    neck            6x10x6, rests leaning forward 25 degrees about its base's middle
      mane          a block 4 wide x 10 long x 1 proud on the crest, the hair painted along it (notes 3, 5, 7, 8)
      head          skull 6x6x8; rests 7 degrees nose-down against the neck (tilt 18, lean 25)
        muzzle      4x4x4, tipped 6 degrees further nose-down about the skull's front (MUZZLE_TIP)
          jaw       4x1x4 under the muzzle; only it opens
        ear_right/left      2x4x1 each, standing up from the skull's top, splayed 10 degrees out
    front_leg_right/left   3x13x3 columns, pivot at the shoulder (y 13)
    hind_leg_right/left    3x14x3 columns, pivot at the hip (y 14); thigh 4x7x6 on top
    tail            2x8x1 column with a tuft plane 4x5x0 at its end
  17 boxes in 14 groups (bison 23, red deer 31); the mane is the one flat plane.

Proportion sheet (against the body length 22 = chest 12 + rump 10):
  head 12 long (skull 8 + muzzle 4) = 0.55; red deer 11/21 = 0.52, bison 11/30 = 0.37
  leg 13 under the chest = 0.59 of the body length; bison 12/30 = 0.4, red deer 0.57
  leg / withers height 13/22 = 0.59 (a real plains zebra about 0.55 to 0.6)
  body 8 wide and 9 deep; a real zebra is 0.5 m wide to 0.6: 8 to 10 texels
  withers 22, rump 22 (one back line), belly 13 at the chest, 14 at the flank
  head/body measured 6.93/9 = 0.77 high, 6/8 = 0.75 wide, 8.67/22 = 0.39 long

Signature features: the stripes (painted), the erect striped mane and the black muzzle (painted),
the horse-like build: a deep barrel, a thick neck carried at about withers height, long slim
legs and a tufted tail.

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  the ears sit on the top row's outer texels, the mane on the neck behind them
  . . . . . .
  E . . . . E   eyes on the sides of the skull, one texel below its top
  E M M M M E   muzzle 4 wide (x -2..2) in front of the skull
  . M M M M .
  . M M M M .
  . J J J J .   jaw 4 wide under the muzzle
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -25   # the neck's top forward: flatter, so the head is carried low and relaxed
HEAD_TILT = 18    # the head back against the neck: net 7 degrees nose-down, the face near level
MUZZLE_TIP = 0    # muzzle and jaw level with the skull (note 2: angled forward, not hanging)


def build(form=None):
    mob = Model("plains_zebra")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("chest", (8, 9, 12))).at((-4, 13, -12))
    body.add(Box("rump", (8, 8, 10))).at((-4, 14, 0))

    # The neck turns about the middle of its base, not its front, so its base stays inside the
    # chest from the alert (neck up) to the graze (neck down).
    neck = body.add(Part("neck", pivot=(0, 20, -7), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (6, 11, 6))).at((-3, 16, -11))

    # The erect mane: a flat plate in the mob's middle plane, along the neck's crest from the
    # withers to the poll (note 3). Painted black and white in the texture stage.
    mane = neck.add(Part("mane", pivot=(0, 16, -5)))
    mane.add(Box("mane", (4, 11, 1))).at((-2, 16, -5))

    head = neck.add(Part("head", pivot=(0, 23, -11), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, 8))).at((-3, 22, -19))
    muzzle = head.add(Part("muzzle", pivot=(0, 26, -19), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (4, 4, 4))).at((-2, 23, -23))
    jaw = muzzle.add(Part("jaw", pivot=(0, 23, -19)))
    jaw.add(Box("jaw", (4, 1, 4))).at((-2, 22, -23))

    ear = head.add(Part("ear_right", pivot=(2, 27, -13), rotation=(-18, 0, -10)))
    ear.add(Box("ear_right", (2, 4, 1))).at((2, 27, -14))
    head.add(mirror(ear))

    # Legs: the pivot at the real joint, near the column's top, so its top stays in the body.
    front = Part("front_leg_right", pivot=(3, 13, -8))
    front.add(Box("front_leg_right", (3, 13, 3))).at((1, 0, -10))
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", pivot=(3, 14, 7))
    hind.add(Box("hind_leg_right", (3, 14, 3))).at((1, 0, 6))
    hind.add(Box("thigh_right", (4, 7, 6))).at((1, 7, 3))
    body.add(hind)
    body.add(mirror(hind))

    tail = body.add(Part("tail", pivot=(0, 21, 10)))
    tail.add(Box("tail", (2, 8, 1))).at((-1, 13, 10))
    tuft = tail.add(Part("tail_tuft", pivot=(-2, 13, 11)))
    tuft.add(Box("tail_tuft", (4, 5, 0))).at((-2, 8, 11))

    mob.add_texture("plains_zebra", texture.paint(mob))
    mob.add_texture("plains_zebra_blink", texture.paint(mob, blink=True))
    return mob
