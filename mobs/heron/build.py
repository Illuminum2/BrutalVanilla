"""The grey heron (the main model).

Size: card 0.9 x 1.3 x 0.4 blocks -> 14 long, 21 high, 6 wide texels. Height and width
are taken as they are; the length 14 is taken as the body with the tail (12) plus the
neck's forward lean: the head and the dagger beak reach 9 texels in front of the breast,
as the real bird's do (refs/side_walk.jpg: beak tip to tail 1.15 x the height), so beak
tip to tail is 22.

Approach: the outline in 1-texel steps, read from the side reference on a grid (one
cell about one texel at this height): the body tilted, high at the shoulders and
sloping down to the crossed wing tips over the tail; long bare legs (8 of 21); the neck
a gentle S of three 2x2 steps; a small rounded head with the beak.

Side view (z from the beak tip, -14, to the tail, 8; y up; photo at 21/22 texel per cell):
  top line      beak tip 19, beak 20, head 21 (z -9..-5), neck S, shoulders 14 (z -3..0),
                13 (z 1..2), 12, 11, 10; wing tips 10 and 9 over the tail at z 7
  underside     beak 18, head 18, neck front z -6 (y 11..13), -7 (13..15), -6 (15..18),
                breast 9 (z -5), 8 (z -4), belly 7 (z -3..2), rear 8 (z 3..5), tail 8 (z 6..8);
                legs 1..7 bare, feet 0..1  (photo: belly y 7, shoulders 13.5)
Top view, the width: beak 2, head 2 with 4-wide cheeks, neck 2, body 4, the folded wings
  outside it 6 (x -3..3), tail 4, the feet 8 (x -4..4).

Part list (texels, w x h x l; at() corners are the left, bottom, front corner):
  body                torso: 4 wide, stacked from BODY (below), 6 boxes rounding the
                      breast, shoulders and rear
    tail              4x1x2 under the wing tips
    neck              lower 2x2x2, bulge 2x2x2 (a texel forward); no breast plumes (note 4)
      neck_upper      2x3x2, a texel back again (the S)
        head          skull 2x3x4, cheeks 4x1x3 (the eyes on their sides), beak base 2x2x2,
                      beak tip 2x1x3 (its lower half: the dagger points a little down)
          plume       a plane 0x1x2 from the back of the crown in the middle, hanging
                      16 degrees, with
            plume_tip a plane 0x1x2 hanging 22 degrees more: the plume curving down
                      (notes 3, 5, 7)
    wing_right/left   coverts 1 wide on the body's side (x 2..3), from COVERT: a texel
                      lower than the back, which rounds over them
      wing_tip_right/left  primaries from PRIMARIES, stepping down over the tail; in
                      flight they continue the wing outward from the wrist
    leg_right/left    thigh 2x2x2 (y 6..8, under the belly), shank 1x5x1, toes 1x1x3 and 2 x 1x1x2,
                      hind toe 1x1x2
  41 boxes.

Proportion sheet (against the body length 11, breast to rear):
  legs 7 bare + 1 thigh of 21 high = 0.38 (photo 0.35); hips at y 8
  body 7 deep (y 7..14) of 11 = 0.64; 4 wide, 6 with the folded wings
  neck 7 high (y 11..18), 4 showing above the shoulders; head 3 high, 4 long; beak 5 long
  = 1.25 x the head (photo 1.1); head + beak 9 in front of the breast = 0.82 of the body

Signature features: the long bare legs, the S of the neck under a small head with the
long dagger beak, the black plume, the folded wings sloping to the dark wing tips.

Face (the head from the front, x -2..2, top row first; H head, E the cheek with the eye on
its side face, B beak in front, . nothing):
  y 20..21   . H H .     crown
  y 19..20   E H H E     cheeks 4 wide; the eyes on the side faces at z -8 (front texel)
  y 18..19   . B B .     beak base, 2 wide, the tip below its middle
Side of the head (z -9..-5): eye at z -8..-7, y 19..20; the black stripe from above the
eye back to the plume at y 20..21 (texture stage).
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The plume at rest, one plane in the middle (note 7) of a base and a tip that hangs
# further: a curve (note 3). +x lowers a part reaching backwards.
PLUME_DROOP = 16
PLUME_TIP_DROOP = 22


def leg():
    """The right leg: the feathered thigh half inside the belly, the bare shank, the
    three forward toes (the middle one longest) and the hind toe."""
    part = Part("leg_right", pivot=(2, 8, -1))   # the hip, the thigh's top middle
    part.add(Box("thigh_right", (2, 2, 2))).at((1, 6, -2))
    part.add(Box("shank_right", (1, 5, 1))).at((2, 1, -1))
    part.add(Box("toe_mid_right", (1, 1, 3))).at((2, 0, -4))     # three toes (note 9): the middle
    part.add(Box("toe_in_right", (1, 1, 2))).at((1, 0, -3))      # one longest, the inner and
    part.add(Box("toe_out_right", (1, 1, 2))).at((3, 0, -3))     # outer a texel shorter
    part.add(Box("hind_toe_right", (1, 1, 2))).at((2, 0, -1))
    return part


# Side profiles: z -> (bottom y, top y) of a column one texel long, read from the side
# reference. Consecutive equal columns become one box.
BODY = {-5: (9, 12), -4: (8, 13), -3: (7, 14), -2: (7, 14), -1: (7, 14), 0: (7, 14),
        1: (7, 13), 2: (7, 13), 3: (8, 12), 4: (8, 11), 5: (8, 10)}
COVERT = {-3: (9, 13), -2: (8, 13), -1: (8, 13), 0: (8, 13), 1: (8, 12), 2: (8, 12)}
PRIMARIES = {3: (8, 11), 4: (8, 11), 5: (8, 10), 6: (8, 10), 7: (8, 9)}


def stack(part, name, x, width, profile, side=""):
    """Boxes `width` wide from x, one per run of equal columns of `profile`, named
    name1, name2... (with `side`: name1_right...)."""
    runs, zs = [], sorted(profile)
    for z in zs:
        if runs and runs[-1][1] == z and profile[runs[-1][0]] == profile[z]:
            runs[-1][1] = z + 1
        else:
            runs.append([z, z + 1])
    for i, (z0, z1) in enumerate(runs):
        bottom, top = profile[z0]
        part.add(Box(f"{name}{i + 1}{side}", (width, top - bottom, z1 - z0))).at((x, bottom, z0))


def wing():
    """The right wing folded on the body's side, a texel lower than the back so the back
    rounds over it: the coverts from the shoulder, the primaries behind them stepping
    down over the tail."""
    part = Part("wing_right", pivot=(2, 13, -2))   # the shoulder, the coverts' top front
    stack(part, "covert", 2, 1, COVERT, "_right")
    tip = part.add(Part("wing_tip_right", pivot=(2, 11, 3)))   # the wrist, at the coverts' back
    stack(tip, "primaries", 2, 1, PRIMARIES, "_right")
    return part


def build(variant=None):
    mob = Model("heron")

    body = mob.add(Part("body", pivot=(0, 8, -1)))
    stack(body, "torso", -2, 4, BODY)

    tail = body.add(Part("tail", pivot=(0, 9, 6)))
    tail.add(Box("tail", (4, 1, 2))).at((-2, 8, 6))   # under the crossed wing tips

    neck = body.add(Part("neck", pivot=(0, 11, -4)))   # the neck's base in the shoulders
    neck.add(Box("neck_lower", (2, 2, 2))).at((-1, 11, -6))
    neck.add(Box("neck_bulge", (2, 2, 2))).at((-1, 13, -7))

    upper = neck.add(Part("neck_upper", pivot=(0, 15, -5)))
    upper.add(Box("neck_upper", (2, 3, 2))).at((-1, 15, -6))

    head = upper.add(Part("head", pivot=(0, 18, -5)))
    head.add(Box("skull", (2, 3, 4))).at((-1, 18, -9))
    head.add(Box("cheeks", (4, 1, 3))).at((-2, 19, -9))
    head.add(Box("beak_base", (2, 2, 2))).at((-1, 18, -11))
    head.add(Box("beak_tip", (2, 1, 3))).at((-1, 18, -14))

    plume = head.add(Part("plume", pivot=(0, 20, -5), rotation=(PLUME_DROOP, 0, 0)))
    plume.add(Box("plume", (0, 1, 2))).at((0, 19, -5))
    tip = plume.add(Part("plume_tip", pivot=(0, 20, -3), rotation=(PLUME_TIP_DROOP, 0, 0)))
    tip.add(Box("plume_tip", (0, 1, 2))).at((0, 19, -3))

    right_wing = body.add(wing())
    body.add(mirror(right_wing))
    right_leg = body.add(leg())
    body.add(mirror(right_leg))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
