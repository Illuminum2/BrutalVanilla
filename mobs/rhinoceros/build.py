"""The white rhinoceros (the main model).

Size: card 3.2 x 1.7 x 1.2 blocks -> about 51 long, 27 high, 19 wide texels.

Approach: the outline of refs/walk.jpg, read on a texel grid. The body is horizontal bands;
each band is a row of boxes that only touch, so nothing overlaps inside and the width swells
and narrows along the animal: neck, shoulders, the hanging barrel (the widest part), haunches,
rump. The head is built straight and rests tilted nose-down, as the animal carries it.
Notes 3 and 4: the first blockout was too plain, 129 boxes were too many; this is the middle.

Part list:
  body              8 bands (BODY), y 7..27, z -16..18, up to 20 wide
    head            neck, skin fold, cheeks, forehead, crown, jaw, square lips, rear horn (HEAD)
      horn          the long front horn, curving up (HORN); the woolly variant lengthens it
      ear_right/left  a tube and its tip; the opening is painted
    front_leg_right/left  upper arm, shank, round foot, toes
    hind_leg_right/left   thigh, shank, round foot, toes
    tail            tail and tuft plane

Proportion sheet (body 34 long, z -16..18):
  body 20 deep, 20 wide at the barrel, 18 at the shoulders and haunches, 12 at neck and rump
  hump and rump 27 high, the dip between them 25; legs 7 showing under the belly = 0.26
  head 0.67 of the body's length with the neck; vanilla cow 0.33: the rhino's long head

Signature features: the long low head with two horns, the barrel body with the shoulder hump
on short pillar legs, the tube ears.

Face (head-local, before the tilt). Front of the lips, x -5..5, top row first (N nostril):
  . . . H H H H . . .   y 21       the front horn's base
    . . . . . . . .     y 19..20
  . . . . . . . . . .   y 18
  N N . . . . . . N N   y 16..17   nostrils at the lips' outer corners
  . . . . . . . . . .   y 14..15
    . . . . . . . .     y 13       the lower lip, 8 wide
Side: the eye on the cheek's front part (x 5), z -27, y 18, below the rear horn.
"""

from brutalvanilla.animate import Pose, rot
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Bands from the belly up: (name, y bottom, y top, ((half-width, z front, z back), ...)).
BODY = (
    ("belly", 7, 9, ((6, -4, 8),)),
    ("underside", 9, 11, ((8, -11, 10), (6, 10, 13))),
    ("flank", 11, 14, ((6, -15, -12), (9, -12, 0), (10, 0, 9), (8, 9, 15))),
    ("barrel", 14, 19, ((6, -16, -13), (9, -13, 0), (10, 0, 10), (9, 10, 15), (6, 15, 18))),
    ("side", 19, 22, ((6, -16, -12), (9, -12, 13), (6, 13, 17))),
    ("back", 22, 24, ((6, -15, -10), (8, -10, 12), (6, 12, 15))),
    ("ridge", 24, 26, ((6, -13, -3), (6, 3, 13))),
    ("dip", 24, 25, ((5, -3, 3),)),
    ("peak", 26, 27, ((4, -11, -4), (4, 4, 11))),       # the shoulder hump and the rump
)

# The head, built straight along -z and tilted HEAD_TILT (nose down) about the neck pivot.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD_TILT = -30
NECK = (0, 17, -14)
HEAD = (
    ("neck", 14, 12, 21, -20, -10),            # its back inside the chest: the head lifts without a gap
    ("neck_upper", 10, 21, 23, -20, -7),       # widths the body's bands do not have there: no shared planes
    ("neck_fold", 16, 11, 24, -18, -17),       # the skin fold behind the head
    ("cheek", 12, 12, 19, -26, -20),
    ("forehead", 10, 19, 23, -26, -20),
    ("crown", 10, 23, 24, -23, -18),           # the ears stand on it
    ("jaw", 10, 11, 12, -25, -18),
    ("cheek_front", 10, 13, 21, -28, -26),
    ("muzzle", 10, 14, 19, -31, -28),          # the broad square upper lip
    ("muzzle_top", 8, 19, 21, -31, -28),
    ("lower_lip", 8, 13, 14, -30, -28),
    ("rear_horn", 4, 21, 24, -28, -25),
    ("rear_horn_tip", 2, 24, 26, -28, -26),
)
# The front horn, base up: (width, y bottom, y top, z front, z back); forward, then up.
HORN = ((4, 21, 23, -31, -28), (4, 23, 25, -32, -29), (2, 25, 28, -32, -30), (2, 28, 30, -31, -30))


# Poses (offsets from rest): the head's two extremes. +x lifts the nose.
POSES = {"grazing": Pose(head=rot(-22)), "alert": Pose(head=rot(28))}


def leg(end, z):
    """A leg on the right side round the axis x 5, z: the muscle bulging a texel out of the
    body with its top inside it, the shank, a round foot and its toes."""
    part = Part(f"{end}_leg_right", pivot=(5, 12, z))
    muscle = "upper_arm" if end == "front" else "thigh"
    part.add(Box(f"{muscle}_right", (6, 6, 8))).at((3, 8, z - 4))
    part.add(Box(f"{end}_shank_right", (6, 9, 6))).at((2, 2, z - 3))
    part.add(Box(f"{end}_foot_right", (8, 2, 7))).at((1, 0, z - 4))
    part.add(Box(f"{end}_toes_right", (6, 1, 1))).at((2, 0, z - 5))
    return part


def build(variant=None):
    mob = Model("rhinoceros")

    body = mob.add(Part("body", pivot=(0, 17, 2)))
    for band, y0, y1, row in BODY:
        for i, (hw, z0, z1) in enumerate(row):
            body.add(Box(f"{band}_{i + 1}", (2 * hw, y1 - y0, z1 - z0))).at((-hw, y0, z0))

    head = body.add(Part("head", pivot=NECK, rotation=(HEAD_TILT, 0, 0)))
    for name, w, y0, y1, z0, z1 in HEAD:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    horn = head.add(Part("horn", pivot=(0, 21, -30)))
    for i, (w, y0, y1, z0, z1) in enumerate(HORN):
        horn.add(Box(f"horn_{i + 1}", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    # +40 undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=(4, 24, -19), rotation=(40, 0, -15)))
    ear.add(Box("ear_right", (3, 4, 2))).at((3, 24, -20))
    ear.add(Box("ear_tip_right", (1, 1, 1))).at((4, 28, -19))
    head.add(mirror(ear))

    for end, z in (("front", -8), ("hind", 10)):
        right = body.add(leg(end, z))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 19, 18)))
    tail.add(Box("tail", (2, 7, 1))).at((-1, 12, 18))
    tail.add(Box("tail_tuft", (0, 3, 2))).at((0, 9, 18))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
