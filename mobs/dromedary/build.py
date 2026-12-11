"""The dromedary (the main model: an adult in the sandy coat). A rework of vanilla's camel.

Size: card 2.6 x 2.4 x 0.9 blocks -> about 42 long, 38 high (head up), 14 wide texels. A real
dromedary stands 1.8 to 2.0 m at the shoulder, the hump to about 2.2 m; the trunk is about 1.6 m
long and 0.7 m wide. The moose (real shoulder 1.9 m) has its withers at 33.9 texels; the
dromedary's back stands at 30 and its hump peak at 35, about life size, as the moose.

Approach: blocky, as the style guide asks. One box per body part; the body a deep chest and a
lower, narrower rump with the hump one box on top; the long neck two boxes, a lower one sloping
forward and a little down from the chest and an upper one rising almost upright, so the
camel's S-curve comes from two angled boxes; the head a skull, a muzzle and a jaw (the jaw grinds
sideways when it chews). Every leg has a knee (a shin part below it), because the dromedary
kneels on all four folded legs; the broad pads are thin boxes under the shins. Eyes, nostrils,
the chest pad and knee calluses are painted.

Part list (texels, w x h x l):
  body              chest 10x12x13, rump 8x10x12 (1 lower and 2 narrower)
    hump            8x6x12 on the back, its peak at y 35, a little ahead of the middle
    neck            6x6x13 from the chest's front, sloping 25 degrees front-down (its low point at y 18)
      neck_upper    4x14x5 rising from the lower neck's front end, net 5 degrees top-forward
        head        skull 6x6x7, level, its top at y 37.8 (above the hump's 35)
          muzzle    4x4x6 (part of the head group; the upper lip painted)
          jaw       4x2x6 under the muzzle, its own part: chews (sideways), browses
          ear_right/left   2x3x1 small, on the skull's back top corners
    front_leg_right/left   forearm 3x14x4, pivot at the shoulder (y 24)
      front_shin_right/left  3x11x2 below the knee (y 10), pad 5x1x4
    hind_leg_right/left    thigh 3x13x4, pivot at the hip (y 23)
      hind_shin_right/left   3x11x2 below the hock (y 11), pad 5x1x4
    tail            2x12x2, its top inside the rump
  23 boxes (moose 38 with 18 antler boxes, red deer 31, bison 23).

Closest mobs (measure): moose (38 boxes; legs 2x3 columns plus a shoulder 3x6x4 and a thigh 3x7x7,
  withers 33.9, head/body length 0.37); red deer (31 boxes); bison (23 boxes, legs 6x6 and 4x6).

Proportion sheet (against the body length 25 = chest 13 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.52; red deer 0.52, moose 0.59
  neck: lower 13 + upper 14 = 27, the camel's long neck (moose 9)
  legs: 18 visible under the chest (belly at y 18); legs / back 18/30 = 0.6 (a real dromedary 0.6)
  back 30 over the shoulder, 29 over the rump; hump peak 35
  body 10 wide, 12 deep (moose 10 x 13, cow 12 x 10)

Signature features: the single hump, the long S-curved neck with the head carried high and level,
  long legs on broad pads (and the drooping upper lip, painted).

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 41   ears behind, at the back top corners
  E . . . . E   y 40   eyes on the sides at y 39..40, high and near the skull's front, a heavy brow
  E . . . . E   y 39
  . M M M M .   y 38   muzzle 4 wide (x -2..2), y 37..41, 6 long in front of the skull
  . M M M M .   y 37
  . J J J J .   y 36   jaw 4 wide, y 35..37, under the muzzle, reaching 1 below the skull
  (head-local, before the necks' and the head's angles)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_DIP = -25     # the lower neck's front down
NECK_LEAN = 20     # the upper neck against the lower: net -5, its top a little forward
HEAD_TIP = 5       # the head's nose up against the upper neck: net 0, the head level

# Per leg: name, upper box (size, corner), pivot, knee height, shin box (size, corner), pad corner.
LEGS = (("front", (3, 14, 4), (3, 10, -10), (4, 24, -8), 10, (3, 11, 2), (3, 0, -9), (2, 0, -10)),
        ("hind", (3, 13, 4), (2, 10, 6), (3, 23, 8), 11, (3, 12, 2), (2, 0, 7), (1, 0, 6)))
PAD = (5, 1, 4)


def build(form=None):
    mob = Model("dromedary")

    body = mob.add(Part("body", pivot=(0, 24, 0)))
    body.add(Box("chest", (10, 12, 13))).at((-5, 18, -13))
    body.add(Box("rump", (8, 10, 12))).at((-4, 19, 0))
    hump = body.add(Part("hump", pivot=(0, 30, -2)))
    hump.add(Box("hump", (8, 6, 12))).at((-4, 29, -8))

    neck = body.add(Part("neck", pivot=(0, 27, -12), rotation=(NECK_DIP, 0, 0)))
    neck.add(Box("neck", (6, 6, 13))).at((-3, 23, -24))     # its back 2 inside the chest
    upper = neck.add(Part("neck_upper", pivot=(0, 26, -22), rotation=(NECK_LEAN, 0, 0)))
    upper.add(Box("neck_upper", (4, 14, 5))).at((-2, 24, -25))   # its foot 4 inside the lower neck

    head = upper.add(Part("head", pivot=(0, 37, -22), rotation=(HEAD_TIP, 0, 0)))
    head.add(Box("skull", (6, 6, 7))).at((-3, 36, -27))      # its bottom 2 over the neck's top
    head.add(Box("muzzle", (4, 4, 6))).at((-2, 37, -33))
    jaw = head.add(Part("jaw", pivot=(0, 37, -27)))
    jaw.add(Box("jaw", (4, 2, 6))).at((-2, 35, -33))
    ear = head.add(Part("ear_right", pivot=(2, 42, -21), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", (2, 3, 1))).at((2, 41, -21))   # its bottom row inside the skull
    head.add(mirror(ear))

    for name, upper_size, upper_corner, pivot, knee, shin_size, shin_corner, pad_corner in LEGS:
        leg = Part(f"{name}_leg_right", pivot=pivot)
        leg.add(Box(f"{name}_leg_right", upper_size)).at(upper_corner)
        shin = leg.add(Part(f"{name}_shin_right", pivot=(pivot[0], knee, pivot[2])))
        shin.add(Box(f"{name}_shin_right", shin_size)).at(shin_corner)   # 1 into the column above
        shin.add(Box(f"{name}_pad_right", PAD)).at(pad_corner)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 28, 12)))
    tail.add(Box("tail", (2, 12, 2))).at((-1, 16, 11))      # its front half in the rump's back

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
