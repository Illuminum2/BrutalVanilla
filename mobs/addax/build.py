"""The addax (the main model: the adult male).

Size: real shoulder height 1.05-1.15 m, head and body 1.2-1.3 m (Wikipedia). The ibex (shoulder
about 0.9 m) has its back at 17 texels, the red deer (1.2 m) at 22: both near real height, the body
a little shorter than life. The addax keeps that: back at 18 texels (1.13 blocks), body 16 long.
Card 1.6 x 1.1 x 0.5 blocks -> about 26 long with the head, 18 high at the back, 8 wide.

Part list (texels, w x h x l):
  body              chest 8x10x9, rump 8x8x7 (the back a texel lower over the rump)
    neck            base 6x5x4 at the shoulders, upper 4x5x4 to the head; tipped forward 25 degrees
      head          skull 6x6x6, muzzle 4x4x4 (blunt and broad, as the real one)
        horn_right/left   base 2x4x2; horn_mid 1x6x1 and horn_tip 1x5x1 (each a texel inside the one below), each turned in and
                          out again: the loose spiral as a zigzag, 13 long (about 0.8 m)
        ear_right/left    3x2x1, held out sideways, drooping a little
    front_leg_right/left  3x10x3 (8 below the chest)
    hind_leg_right/left   3x11x3 (9 below the rump)
    tail            2x6x1, hanging; the black tuft is painted
  19 boxes; the ibex has 25, the red deer 31. Forehead tuft, the white X, the neck mane and the
  broad hooves are painted.

Proportion sheet (against the body length 16 = chest 9 + rump 7):
  head 10 long (skull + muzzle) = 0.63; ibex 0.57: vanilla heads are large
  legs 8 to 9 visible = 0.5 to 0.56; ibex 0.5 to 0.57; red deer 0.6 to 0.7: the addax is
  short-legged and stocky for an antelope
  leg thickness 3x3 as the ibex and the red deer's front legs
  horns: 13 long = 0.8 of the body, sweeping up and back from the forehead

Signature features: the long, slender, twisted horns; the pale, stocky body on short legs; the
dark forehead tuft and white X on the face (painted).

Face (front of the skull above the muzzle, 6 wide x 6 high, top row first; H horn base on top,
T the brown tuft, W the white band, E eye on the side, M the muzzle's top in front):
  H H T T H H   y 24   horn bases at x 1..3 and -3..-1 on the skull's top
  . T T T T .   y 23   the tuft runs down between the eyes
  E W T T W E   y 22   eyes at x 2..3 and -3..-2 (on the sides, the front column)
  . W . . W .   y 21   the white band from the tuft to the cheeks
  . M M M M .   y 20   the muzzle 4 wide, x -2..2, y 19..23, 4 long; the X painted on its front
  . M M M M .   y 19
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The horn's three pieces: (name, size, rotation of the piece's part) from the base up.
HORN_BASE_TILT = (75, 0, -12)   # back from the forehead and out (in the head, which points down)
HORN = (("horn", (2, 4, 2), None), ("horn_mid", (1, 6, 1), (-8, 0, 16)), ("horn_tip", (1, 5, 1), (-6, 0, -18)))
NECK_TILT = -25
HEAD_TILT = -8


def horn():
    """The right horn: a base on the skull and two thinner pieces, each a part turned at its foot."""
    root = Part("horn_right", pivot=(2, 25, -9), rotation=HORN_BASE_TILT)
    root.add(Box("horn_right", HORN[0][1])).at((1, 25, -10))
    parent, top = root, 25 + HORN[0][1][1]
    for name, size, rotation in HORN[1:]:
        top -= 1   # each piece sinks a texel into the one below, so the joint stays closed when it turns
        part = parent.add(Part(f"{name}_right", pivot=(2, top, -9), rotation=rotation))
        part.add(Box(f"{name}_right", size)).at((2, top, -9))
        parent, top = part, top + size[1]
    return root


def build(form=None):
    mob = Model("addax")

    body = mob.add(Part("body", pivot=(0, 13, 0)))
    body.add(Box("chest", (8, 10, 9))).at((-4, 8, -8))
    body.add(Box("rump", (8, 8, 7))).at((-4, 9, 1))

    neck = body.add(Part("neck", pivot=(0, 15, -7), rotation=(NECK_TILT, 0, 0)))
    neck.add(Box("neck", (6, 5, 4))).at((-3, 12, -10))         # broad where it leaves the shoulders
    neck.add(Box("neck_upper", (4, 5, 4))).at((-2, 16, -10))   # thinner up to the head, its back flush with the skull's

    head = neck.add(Part("head", pivot=(0, 21, -8), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, 6))).at((-3, 19, -12))
    head.add(Box("muzzle", (4, 4, 4))).at((-2, 19, -16))

    right = head.add(horn())
    head.add(mirror(right))

    ear = head.add(Part("ear_right", pivot=(3, 23, -7), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", (3, 2, 1))).at((2, 23, -8))   # a texel inside the skull
    head.add(mirror(ear))

    # Flush with the body's sides, one texel in from its ends; 3 wide and deep, so the pivot sits
    # half a texel off the middle to stay on whole texels.
    for name, size, z in (("front_leg", (3, 10, 3), -7), ("hind_leg", (3, 11, 3), 4)):
        leg = Part(f"{name}_right", pivot=(2, size[1], z + 1))
        leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 16, 8)))
    tail.add(Box("tail", (2, 6, 1))).at((-1, 10, 8))   # flat on the rump's back

    mob.add_texture("addax", texture.paint(mob))
    mob.add_texture("addax_blink", texture.paint(mob, blink=True))
    return mob
