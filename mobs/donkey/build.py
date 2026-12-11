"""The donkey: the main model (grey-dun adult). Forms and coats come after the animation stage.

Size: card 1.9 x 1.4 x 0.6 blocks. A real donkey is about 1.0 to 1.2 m at the withers and about
2.0 m from nose to rump; our red deer is about 1.1 times life size (withers 22 for a real 1.2 to
1.3 m), so the donkey would stand 19 at the withers; the contributor chose the card's 22 (note 3),
as tall as the deer, and the extra height went into the legs. About 34 long, 10 wide:
stockier than the deer (8 wide).

Approach: blocky, as the style guide asks. One box per body part, the body two shaped boxes as
the deer's and the ibex's, the muzzle tipped nose-down as the badger's. The pale muzzle, belly
and eye rings, the dark cross and the stockings are painted. Only the upright mane is a box of
its own on the neck: it stands proud of the neck's crest and reads from far.

Part list (texels, w x h x l):
  body              chest 10x10x11 (the withers), rump 10x9x10: the belly rises a texel to the flank
    neck            4x13x5, rests leaning forward 30 degrees about its base's middle
                    mane 2x13x3 on the neck's crest: 1 sunk in it, 2 standing out behind it, its
                    top level with the neck's (notes 6, 9, 10)
      head          skull 6x6x6; rests 10 degrees back, so the face is 20 degrees nose-down
        muzzle      4x4x5, tipped 10 degrees further nose-down about its top back edge (MUZZLE_TIP)
          jaw       4x1x5 under the muzzle; only it opens (bray, graze)
        ear_right/left   3x7x1 each: very long, upright, splayed 15 degrees out
    front_leg_right/left   3x15x3 columns, pivot at the shoulder (y 14), 3 inside the chest
    hind_leg_right/left    3x16x4 columns, pivot at the hip (y 15), deeper for the thigh
    tail            2x7x1 hanging from the rump's top back edge
      tail_tuft     2x4x2 the tuft at its end, swings late
  15 boxes (red deer 31 with antlers, 17 for the hind; vanilla cow 10).

Proportion sheet (against the body length 21 = chest 11 + rump 10):
  head 11 long (skull 6 + muzzle 5) = 0.52; red deer 0.52, cow 0.33: a donkey's head is big
  leg 12 visible under the chest = 0.57; red deer 0.57
  leg / withers height 12/22 = 0.55 (a real donkey about 0.5 to 0.55)
  body 10 wide and 10 deep (red deer 8 and 10, cow 12 and 10); legs 3 wide (deer 2, cow 4)
  ears 7 long = 0.64 of the head: the signature (red deer 5 = 0.45)
  withers 22, croup 22: a level back

Signature features: the big head with the very long ears, the short upright mane, the tufted
tail (and the pale muzzle and the dark cross over the withers, painted).

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 30   ears above, at x 1..4 and -4..-1
  E . . . . E   y 29   eyes on the sides of the skull at y 28..29, z -14..-13
  E M M M M E   y 28   muzzle 4 wide (x -2..2), y 24..28, 5 long in front of the skull, tipped
  . M M M M .   y 27
  . M M M M .   y 26
  . M M M M .   y 25
  . J J J J .   y 24   jaw 4 wide under the muzzle
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

WITHERS = 22      # top of the chest (the card, note 3)
NECK_LEAN = -30   # the neck's top forward
HEAD_TILT = 10    # the head back against the neck: net 20 degrees nose-down
MUZZLE_TIP = -10  # muzzle and jaw further nose-down from the skull, about the muzzle's top back
                  # edge, so its back swings into the skull and no notch opens (notes 11, 12)
EAR_SPLAY = 15    # each ear out from upright
EAR_BACK = 0      # each ear tipped back on the head
EAR = (3, 7, 1)   # ear width x length x thickness

CHEST = (10, 10, 11)
RUMP = (10, 9, 10)


def build(form=None):
    mob = Model("donkey")
    top = WITHERS
    chest_bottom = top - CHEST[1]          # 9
    rump_bottom = top - RUMP[1]            # 10

    body = mob.add(Part("body", pivot=(0, top - 4, 0)))
    body.add(Box("chest", CHEST)).at((-5, chest_bottom, -10))
    body.add(Box("rump", RUMP)).at((-5, rump_bottom, 1))

    # The neck turns about the middle of its base, deep in the chest, so its base stays covered
    # from the bray (neck up) to the graze (neck down).
    neck_base = top - 3
    neck = body.add(Part("neck", pivot=(0, neck_base, -7), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (4, 13, 5))).at((-2, neck_base - 2, -10))
    # The upright mane on the neck's crest, 1 sunk in the neck and 2 standing out behind it along
    # its whole length, nothing of the neck beside it (note 9); its top level with the neck's (note 10).
    neck.add(Box("mane", (2, 13, 3))).at((-1, neck_base - 2, -6))

    # The head sits on the neck's top, its back over the neck's top edge.
    poll = neck_base + 9
    head = neck.add(Part("head", pivot=(0, poll, -7), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, 6))).at((-3, poll - 3, -12))
    muzzle = head.add(Part("muzzle", pivot=(0, poll + 2, -12), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (4, 4, 5))).at((-2, poll - 2, -17))
    jaw = muzzle.add(Part("jaw", pivot=(0, poll - 2, -12)))
    jaw.add(Box("jaw", (4, 1, 5))).at((-2, poll - 3, -17))

    # The long ears stand on the skull's top back corners, one row sunk in the skull so no gap
    # opens under an ear when it turns.
    ear = head.add(Part("ear_right", pivot=(2, poll + 3, -8), rotation=(EAR_BACK, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", EAR)).at((1, poll + 2, -8))
    head.add(mirror(ear))

    # Legs: name, column size, pivot height, column front z. The pivot is near the column's top,
    # so its top stays in the body when it swings.
    for name, size, hip, front in (("front_leg", (3, chest_bottom + 3, 3), chest_bottom + 2, -9),
                                   ("hind_leg", (3, rump_bottom + 3, 4), rump_bottom + 2, 6)):
        leg = Part(f"{name}_right", pivot=(3, hip, front + size[2] // 2))
        leg.add(Box(f"{name}_right", size)).at((1, 0, front))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, top - 1, 11)))
    tail.add(Box("tail", (2, 7, 1))).at((-1, top - 8, 11))
    tuft = tail.add(Part("tail_tuft", pivot=(0, top - 8, 11)))
    tuft.add(Box("tail_tuft", (2, 4, 2))).at((-1, top - 12, 11))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
