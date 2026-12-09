"""The reindeer: the main model (the bull in the summer and autumn coat).

Size: card 2.0 x 1.2 x 0.6 blocks -> about 32 long (nose to tail), 19 high at the withers,
8 wide texels (note 6: slimmer than the card's 0.6). Head, neck and antlers reach above and in front of the withers. A real bull is
1.6 to 2.1 m long (head and body) and 1.0 to 1.2 m at the shoulder: shorter in the leg and
deeper in the body than the red deer (22 at the withers here, 1.2 to 1.3 m in life).

Approach: blocky (style guide; owner's rule from PR #72): one box per body part, the body two
shaped boxes as the red deer's, the muzzle tipped nose-down as the badger's; the mane, belly,
rump patch, pale band above the hooves and the hooves themselves painted. Only the antlers are
built in detail: 1-texel tines in 3D. The shovel brow tine many bulls have was tried and left
out (notes 2 to 5): a plain brow tine on both sides.

Part list (texels, w x h x l):
  body              chest 8x9x11 (the withers at y 19), rump 8x7x9 (top y 18): 8 wide (note 6)
    neck            6x9x6, rests leaning forward 35 degrees about its base's middle; mane painted
      head          skull 8x6x7; rests 10 degrees back: the face 25 degrees nose-down
        muzzle      6x5x5, broad and blunt, tipped 8 degrees further nose-down (MUZZLE_TIP)
        ear_right/left      3x4x1, short, splayed out
        antler_right/left   1 texel thick, in 3D (antler()): beam_1 10 back and out, beam_2 9
                            curving forward, bez 5 forward and up, a back tine 3, two crown
                            tines 4, a brow tine 1x4x1 over the face
    front_leg_right/left   3x14x3 columns, pivot at the shoulder (y 13)
    hind_leg_right/left    3x15x3 columns, pivot at the hip (y 14); thigh 4x7x6 on top
    tail            2x4x1
  28 boxes (red deer 31), 14 of them the antlers, the signature feature.

Proportion sheet (against the body length 20 = chest 11 + rump 9):
  head 12 long (skull 7 + muzzle 5) = 0.60; red deer 11/21 = 0.52: a reindeer's head is long and
    its muzzle blunt
  leg 10 visible under the chest = 0.50; leg / withers 10/19 = 0.53 (red deer 12/22 = 0.55;
    a real reindeer about 0.5)
  body 8 wide and 9 deep against the red deer's 8 and 10; legs 3 wide (red deer 2,
    ibex 3, cow 4)

Signature features: the long sweeping antlers with the brow tines over the face, the deep body on
short legs, the broad blunt muzzle (and the pale neck mane, painted).

Face (front of the skull, 8 wide x 6 high, top row first; E eye on the side, M muzzle):
  . . . . . . . .   y 26   antler beams and ears above, at x 2..3 and -3..-2
  E . . . . . . E   y 25   eyes on the sides of the skull at y 24..25, z -10..-9
  E M M M M M M E   y 24   muzzle 6 wide (x -3..3), y 21..26, 5 long in front of the skull
  . M M M M M M .   y 23
  . M M M M M M .   y 22
  . M M M M M M .   y 21
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -35   # the neck's top forward
HEAD_TILT = 10    # the head back against the neck: net 25 degrees nose-down
MUZZLE_TIP = -8   # the muzzle nose-down from the skull, so the nose bridge slopes

# Per leg: name, column front z, column height, pivot height (shoulder, hip), and the thigh box
# (size, corner) on the hind leg.
LEGS = (("front_leg", -9, 14, 13, None),
        ("hind_leg", 6, 15, 14, ((4, 7, 6), (1, 10, 4))))

# The right antler in 3D: every segment a 1-texel column in a part of its own, at its angle (pitch,
# yaw, roll; -x tips it forward, +y turns it in towards the head's middle, -z out). The beam sweeps
# back and out, then curves forward, so the antlers form a big C from the side; brow and bez point
# forward over the face. Rows: name, parent, base (the pivot), size, corner offset from the base
# (None: the box starts at the base), rotation.
ANTLER = (
    ("beam_1", None, (2, 27, -8), (1, 10, 1), None, (60, 0, -40)),
    ("brow", "beam_1", (2, 28, -8), (1, 4, 1), (0, -1, 0), (-145, 20, 0)),   # over the face (note 5)
    ("bez", "beam_1", (2, 30, -8), (1, 6, 1), (0, -1, 0), (-120, 15, 0)),
    ("back", "beam_1", (2, 35, -8), (1, 3, 1), None, (40, 0, 0)),
    ("beam_2", "beam_1", (2, 36, -8), (1, 9, 1), None, (-75, 0, 10)),
    ("crown_1", "beam_2", (2, 43, -8), (1, 4, 1), None, (-40, 20, 0)),
    ("crown_2", "beam_2", (2, 45, -8), (1, 4, 1), None, (20, -10, 0)),
)


def antler(rows):
    """A right antler from its rows: the parts nested as the rows say; returns its root part."""
    parts = {}
    for name, parent, base, size, offset, rotation in rows:
        part = Part("antler_right" if parent is None else f"{name}_right", pivot=base, rotation=rotation)
        corner = base if offset is None else tuple(b + o for b, o in zip(base, offset))
        part.add(Box(f"{name}_right", size)).at(corner)
        if parent is not None:
            parts[parent].add(part)
        parts[name] = part
    return parts["beam_1"]


def build(form=None):
    mob = Model("reindeer")

    body = mob.add(Part("body", pivot=(0, 15, 0)))
    body.add(Box("chest", (8, 9, 11))).at((-4, 10, -10))
    body.add(Box("rump", (8, 7, 9))).at((-4, 11, 1))

    # The neck turns about the middle of its base, so its base stays in the chest from neck up to
    # the graze (as the red deer's, note 25 there).
    neck = body.add(Part("neck", pivot=(0, 16, -7), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (6, 9, 6))).at((-3, 15, -10))

    head = neck.add(Part("head", pivot=(0, 23, -7), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (8, 6, 7))).at((-4, 21, -11))
    muzzle = head.add(Part("muzzle", pivot=(0, 26, -11), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (6, 5, 5))).at((-3, 21, -16))

    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns.
    ear = head.add(Part("ear_right", pivot=(3, 26, -5), rotation=(0, 0, -55)))
    ear.add(Box("ear_right", (3, 4, 1))).at((3, 25, -5))
    head.add(mirror(ear))

    head.add(mirror(head.add(antler(ANTLER))))

    for name, front, height, hip, thigh in LEGS:
        leg = Part(f"{name}_right", pivot=(2, hip, front + 1))
        leg.add(Box(f"{name}_right", (3, height, 3))).at((1, 0, front))
        if thigh is not None:
            size, corner = thigh
            leg.add(Box(f"thigh_right", size)).at(corner)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 17, 10)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, 13, 10))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
