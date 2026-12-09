"""The reticulated giraffe (the main model: the bull).

Size: card 3 x 5 x 0.9 blocks -> about 48 long, 80 high to the ossicone tips, 14 wide texels.
The real bull stands about 3.3 m at the withers and 5.5 m to the ossicones; 1 texel = 1/16 m.

Approach: blocky, as the moose and the red deer. One box per body part; the body a deep chest and
a lower, shorter rump, so the back slopes from the withers to the tail; the neck two boxes, each
its own part, leaning forward (it curves for browse, drink and sleep); the long head a skull and a
narrower muzzle with a jaw under it; plain thin column legs split at the knee (front) and hock
(hind) for drinking and lying down. Patches, mane, stockings and eyes are painted.

Part list (texels, w x h x l):
  body              chest 10x16x18, rump 8x13x15 in a part of its own, sloping RUMP_SLOPE down from the withers
    neck            8x20x9, leaning NECK_LEAN forward from its base in the chest's front top
      neck_upper    6x17x7, leaning UPPER_LEAN further
        head        skull 6x6x8, muzzle 4x4x7; tipped by HEAD_LIFT so the nose points down 35
          jaw       4x1x6 under the muzzle: chews
          ossicone_right/left  OSSICONE 2x4x2 on the skull's top (a form changes them)
          ear_right/left       3x2x1, out sideways and drooping
    front_leg_right/left   2x3 columns from the shoulder (pivot y 34) down to the knee (y 14); shoulder 3x8x5
      front_shin_right/left  2x15x3 below the knee
    hind_leg_right/left    2x3 columns from the hip (pivot y 36) down to the hock (y 16); thigh 3x9x7
      hind_shin_right/left   2x17x3 below the hock
    tail            2x14x1
      tail_tuft     2x5x2 at its end: swings late
  27 boxes (moose 38, red deer 31).

Closest mobs: moose (2x3 legs, chest 10x13x14 + rump 8x11x13, skull 8 + muzzle 8), red deer (2x2 legs),
  vanilla camel and llama (neighbours: llama neck 4x14x4 upright, camel legs 3x3).

Proportion sheet (against the body length 31 = chest 18 + rump 14 - 1 overlap):
  legs under the chest 30 / withers 46 = 0.65 (a real giraffe about 0.55, longer here to read at distance)
  neck about 37 = 1.2 of the body; head 15 long (skull 8 + muzzle 7) = 0.48
  withers 46, rump 41 at the tail; body 10 wide, 16 deep (moose 10 x 13)

Signature features: the very long leaning neck, the long legs with the back sloping down to the
  tail, the ossicones (and the reticulated patches, painted).

Face (front of the skull, 6 wide x 6 high, top row first; O ossicone, E eye, M muzzle):
  . O . . O .   y 77   ossicones above (x -3..-1 and 1..3)
  E . . . . E   y 76   eyes on the skull's sides at y 75..76, near its front
  E . . . . E   y 75   ears behind them at y 74..76, out sideways
  . M M M M .   y 74   muzzle 4 wide (x -2..2), y 71..75, 7 long
  . M M M M .   y 72
  . J J J J .   y 70   jaw under the muzzle
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

RUMP_SLOPE = 20    # the rump's back down
NECK_LEAN = -20    # the lower neck's top forward
UPPER_LEAN = -5    # the upper neck further forward
HEAD_LIFT = -10    # the head tipped further down against the neck, so the nose points about 35 down
OSSICONE = (2, 4, 2)

# Per leg: name, joint name, column corner, joint height, top, pivot, and the muscle box on the upper
# leg (name, size, corner): the shoulder in front, the thigh behind, 1 out of the body's side.
LEGS = (("front_leg", "front_shin", (2, 0, -14), 14, 34, (3, 34, -12), ("shoulder", (3, 8, 5), (3, 25, -15))),
        ("hind_leg", "hind_shin", (2, 0, 9), 16, 36, (3, 36, 10), ("thigh", (3, 9, 7), (2, 26, 6))))
LEG_SIZE = (2, 3)   # column width x depth


def build(form=None):
    """The main model (the bull); the forms female, old and young are made after the animation stage."""
    mob = Model("reticulated_giraffe")

    body = mob.add(Part("body", pivot=(0, 38, 0)))
    body.add(Box("chest", (10, 16, 18))).at((-5, 30, -17))
    # the rump level with the withers at its front and sloping down to the tail, so the chest's back
    # face shows no wall above it (notes 2-4)
    rump = body.add(Part("rump", pivot=(0, 46, 0), rotation=(RUMP_SLOPE, 0, 0)))
    rump.add(Box("rump", (8, 13, 15))).at((-4, 33, 0))

    neck = body.add(Part("neck", pivot=(0, 42, -13), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (8, 20, 9))).at((-4, 40, -17))   # its foot 6 inside the chest
    upper = neck.add(Part("neck_upper", pivot=(0, 59, -13), rotation=(UPPER_LEAN, 0, 0)))
    upper.add(Box("neck_upper", (6, 17, 7))).at((-3, 57, -16))

    head = upper.add(Part("head", pivot=(0, 73, -13), rotation=(HEAD_LIFT, 0, 0)))
    head.add(Box("skull", (6, 6, 8))).at((-3, 71, -21))
    head.add(Box("muzzle", (4, 4, 7))).at((-2, 71, -28))
    jaw = head.add(Part("jaw", pivot=(0, 71, -21)))
    jaw.add(Box("jaw", (4, 1, 6))).at((-2, 70, -27))
    ossicone = head.add(Part("ossicone_right", pivot=(2, 77, -15)))
    ossicone.add(Box("ossicone_right", OSSICONE)).at((1, 77, -16))
    head.add(mirror(ossicone))
    ear = head.add(Part("ear_right", pivot=(3, 75, -14), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", (3, 2, 1))).at((3, 74, -15))
    head.add(mirror(ear))

    for name, joint, (x, y, z), knee, top, pivot, (label, size, corner) in LEGS:
        leg = Part(f"{name}_right", pivot=pivot)
        leg.add(Box(f"{name}_right", (LEG_SIZE[0], top - knee, LEG_SIZE[1]))).at((x, knee, z))
        # the shin reaches 1 into the column above, so the joint shows no gap when it bends
        shin = leg.add(Part(f"{joint}_right", pivot=(pivot[0], knee, pivot[2])))
        shin.add(Box(f"{joint}_right", (LEG_SIZE[0], knee + 1, LEG_SIZE[1]))).at((x, y, z))
        leg.add(Box(f"{label}_right", size)).at(corner)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 40, 14)))
    tail.add(Box("tail", (2, 14, 1))).at((-1, 26, 13))
    tuft = tail.add(Part("tail_tuft", pivot=(0, 27, 14)))
    tuft.add(Box("tail_tuft", (2, 5, 2))).at((-1, 22, 13))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
