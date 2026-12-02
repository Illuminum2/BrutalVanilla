"""The marmot (the main model).

Size: card 0.6 x 0.3 x 0.3 blocks -> about 10 long, 5 high, 5 wide texels. Kept a little
larger (nose to rump 11, 6 high, 6 wide) so the head and legs read at vanilla scale; the tail
comes on top of the length.

Part list (texels, w x h x l):
  body              chest 6x4x3, rump 6x5x6 (a texel higher: the pear shape, heavy behind),
                    withers 4x1x1 on the chest in front of the rump's top (note 3)
    head            skull 4x3x3, muzzle 2x2x1, ears 1x1x1 on the skull's top corners
    front_leg_right/left  2x2x2 each, flush with the chest's sides, 1 texel showing
    hind_leg_right/left   2x3x2 each, flush with the rump's sides, 1 in from its back, 1 texel showing
    tail            2x2x3, low off the rump's back, drooping 15 degrees
  12 boxes.

Variants (after the animation stage): pale and dark are texture only; autumn_fat makes the
rump a texel wider on each side (8 wide) in a box of its own outside the rig's parts.

Proportion sheet (against the body length 8 = chest 3 + rump 6 - 1 overlap):
  head 4 long (skull 3 + muzzle 1) = 0.5 of the body; vanilla pig 8/16 = 0.5, fox 6/11 = 0.55
  head 4 wide of the body's 6 = 0.67 (cow 8/12 = 0.67): a small flat head
  legs 2 and 3 high, 1 texel showing below the belly = 0.13 of the body: a belly near the ground
  rump top 6, chest top 5, skull top 7 (ears to 8): the head held a texel above the back (note 4)

Signature features: the round pear-shaped body, heavy behind; the small flat head with a
blunt muzzle and eyes set high; the short bushy tail.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front):
  E . . E   y 6    eyes at x -2 and +1 (columns 0 and 3), high and wide-set
  . M M .   y 5    muzzle 2 wide, centred, rows y 4..5, 1 long
  . M M .   y 4
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


def build(variant=None):
    mob = Model("marmot")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    chest = body.add(Box("chest", (6, 4, 3))).at((-3, 1, -3))
    rump = body.add(Box("rump", (6, 5, 6))).at((-3, 1, -1))
    body.add(Box("withers", (4, 1, 1))).attach(rump, "front", align=["top"])   # note 3: softens the step up to the rump

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 4, -5))   # note 4: a texel higher
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("ear_right", (1, 1, 1))).attach(skull, "top", align=["right", "back"])
    head.add(Box("ear_left", (1, 1, 1))).attach(skull, "top", align=["left", "back"])

    for name, hip, size, z in (("front_leg", chest, (2, 2, 2), -3), ("hind_leg", rump, (2, 3, 2), 2)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(15, 0, 0)))   # trails low behind, not flat
    tail_box = tail.add(Box("tail", (2, 2, 3))).attach(rump, "back", align=["bottom"], offset={"top": 1})
    tail.pivot = tail_box.point("front", "top")

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob
