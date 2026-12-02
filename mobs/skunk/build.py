"""The striped skunk (the main model).

Size: card 0.7 x 0.35 x 0.3 blocks -> about 11.2 long, 5.6 high, 4.8 wide texels. Nose to rump 12
(head 4 in front of the body 8), the rump's top at 6, 6 wide: a texel wider than the card so the
legs can sit apart under an even, centred body, as the fox's 6-wide body does. The tail, carried
low out behind, comes on top of the length.

Part list (texels, w x h x l; z grows backwards):
  body              rump 6x4x3 (y 2..6, z 1..4): carries the hind legs and the tail
    waist           waist 6x4x4 (y 2..6, z -2..2), a texel inside rump and chest, 2 showing:
                    the middle joint of the U bend in spray (behaviour.md), as a neck is
      chest         chest 6x3x3 (y 2..5, z -4..-1), a texel lower than the rump: the arched back
        head        skull 4x3x3 (y 2..5, z -6..-3, a texel inside the chest), snout 2x2x2 below
                    its front (y 2..4, z -8..-6); carried low, top level with the chest
          ear_right/left  plane 1x1x0 on the skull's top back corners
        front_leg_right/left  2x3x2 (y 0..3), flush with the chest's sides, 2 showing
    hind_leg_right/left   2x4x2 (y 0..4), flush with the rump's sides at its back, 2 showing
    tail, tail_mid, tail_tip  4x3x4, 4x4x4, 4x4x3 (note 2: all 4 wide), each a texel inside the one
                    before, the first a texel inside the rump (note 3), bent -5, -5, +15: out behind,
                    a little up, the bushy end drooping
  14 boxes (with the two ear planes).

Proportion sheet (against the body length 8, z -4..4):
  head 4 long showing (skull 2 + snout 2) = 0.5 of the body; vanilla fox 6/11 = 0.55: a small,
    pointed head for a carnivore of this size
  head 4 wide of the body's 6 = 0.67 (fox 8/6): narrower than the body, the bulk is behind
  legs 2 showing below the belly = 0.25 of the body (fox 6/11 = 0.55): short-legged, low
  rump 6 high to the chest's 5 and the head's 5: the arched back, highest over the hips
  tail 4+4+3 = 11 less the overlaps, about 8 long = 1.0 of the body, 4 wide (note 2), deeper than wide:
    the huge bushy tail is the signature

Signature features: the huge bushy tail; the arched back rising to the hips; the white stripes on
black (the texture's job, so the back is kept flat and broad to carry them).

Face (front of the skull, 4 wide x 3 high, top row first; E eye, S snout in front of it):
  E . . E   y 4    eyes at x -2 and +1 (columns 0 and 3), wrapping round to the skull's sides
  . S S .   y 3    snout 2 wide, centred, rows y 2..3, 2 long, the nose on its front top
  . S S .   y 2
  The white blaze runs up the middle column pair between the eyes.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The tail's sections from the rump out: name, (width, height, length), bend from the one before
# (degrees, -x lifts the far end). Each overlaps the one before by a texel, the first the rump; each
# turns about the end of that overlap. Note 2: all 4 wide. Note 3: the first tilted -15 -> -5 so no
# gap opens under it at the rump, tail_mid +10 -> -5 so it and the tip keep their angle.
TAIL = (("tail", (4, 3, 4), -5), ("tail_mid", (4, 4, 4), -5), ("tail_tip", (4, 4, 3), 15))


def build(variant=None):
    mob = Model("skunk")

    body = mob.add(Part("body", pivot=(0, 4, 2)))
    body.add(Box("rump", (6, 4, 3))).at((-3, 2, 1))

    waist = body.add(Part("waist", pivot=(0, 4, 1)))       # hinged at the rump's front face
    waist.add(Box("waist", (6, 4, 4))).at((-3, 2, -2))

    chest = waist.add(Part("chest", pivot=(0, 4, -1)))     # hinged at the waist's showing front
    chest.add(Box("chest", (6, 3, 3))).at((-3, 2, -4))

    head = chest.add(Part("head", pivot=(0, 4, -4)))       # the neck, at the chest's front
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 2, -6))
    head.add(Box("snout", (2, 2, 2))).attach(skull, "front", align=["bottom"])
    for side in ("right", "left"):
        ear = head.add(Part(f"ear_{side}"))
        x = 1 if side == "right" else -2
        ear.add(Box(f"ear_{side}", (1, 1, 0))).at((x, 5, -4))
        ear.pivot = (x + (0 if side == "right" else 1), 5, -4)   # its inner bottom edge

    front = chest.add(Part("front_leg_right", pivot=(2, 3, -3)))
    front.add(Box("front_leg_right", (2, 3, 2))).at((1, 0, -4))
    chest.add(mirror(front))

    hind = body.add(Part("hind_leg_right", pivot=(2, 4, 3)))
    hind.add(Box("hind_leg_right", (2, 4, 2))).at((1, 0, 2))
    body.add(mirror(hind))

    parent, z = body, 3
    for i, (name, (w, h, length), bend) in enumerate(TAIL):
        y = 6 - h                                            # the sections' tops in line with the rump's
        section = parent.add(Part(name, pivot=(0, y + h // 2 + (0 if i else 1), z + 1),
                                  rotation=(bend, 0, 0)))
        section.add(Box(name, (w, h, length))).at((-w // 2, y, z))
        parent, z = section, z + length - 1

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob
