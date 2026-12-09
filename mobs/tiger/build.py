"""The tiger (the main model): a long, low, heavy cat. A few clean boxes; the stripes, the white
cheeks and eye spots, the dark ear backs, the paws and the ringed tail are painted.

Size: card 2.5 x 1.0 x 0.6 blocks (length with the hanging tail x height to the ear tips x width)
-> about 40 long, 16 high, 10 wide texels. The real animal: a male is about 1.7-2.2 m from nose to
rump, 0.9-1.1 m at the shoulder, the tail about 1 m more. Here: nose to rump 28 texels = 1.75
blocks (note 5: shorter, as a tigress; it was 31), the back at 15 = 0.94 blocks.

Part list (texels, w x h x l; the mob faces -z):
  body              chest 10x8x11 (y 7..15) and rump 10x7x10 (y 8..15): one level back line, the
                    belly rising a texel behind the deep chest
    head            skull 8x6x6 (y 8..14), 1 into the chest's front, its top 1 below the back
                    (the head is carried low); muzzle 4x2x2 on its front, 1 above its bottom
      jaw           4x1x2 under the muzzle, the hinge at its top back edge
      ear_right/left  2x2x1 on the skull's top outer back corners: small, round, set wide
                    cheek ruffs 1x4x3 on the skull's sides, standing out from the face
    front_leg_right/left  plain columns 4x8x4, flush with the chest's sides, 1 back from its front
    hind_leg_right/left   plain columns 4x9x4, flush with the rump's sides and back
    tail            2x2x6 from the rump's top back edge, hanging steeply down
      tail_mid      2x2x6, bending back
        tail_tip    2x2x5, level, just above the hocks; each segment 1 into the one before (15 long)
  16 boxes in 12 groups (bear 16 in 12, lynx 13 in 9).

Proportion sheet (against the body length 21; the closest mobs: bear, lynx; vanilla ocelot, panda):
  head 6 + muzzle 2 = 8 long = 0.38 of the body (bear 9/24 = 0.38); 8 wide on the 10-wide body = 0.8
  (bear 8/14), 10 wide across the cheek ruffs
  legs 7 below the chest, 7 below the rump: 0.47 of the 15 to the back (a real tiger's chest is
  about half its shoulder height); front and hind 4x4 = 0.4 of the body's width (bear 6/14 = 0.43)
  back 15, head top 14, ear tips 16; tail 15 long (life: about half the head and body)

Signature features: the round, broad head with the white cheek ruffs standing out; the long, low
body; the long tail hanging in a curve. The stripes are painted.

Face (front of the skull, 8 wide x 6 high, top row first; s stripe, W white spot, E eye, P pupil,
C white cheek, M muzzle front, N nose pad, J jaw; R the ruffs beside the skull):
      . s . s s . s .     y 13   forehead stripes
      . W W . . W W .     y 12   white spots over the eyes
    R c E P . . P E c R   y 11   eyes 2 wide, amber, 2 apart, a cheek column outside each
    R C C N N N N C C R   y 10   the muzzle 4 wide, rows y 9..10, 2 out in front; nose pad on top
    R C C M M M M C C R   y 9
      C C J J J J C C     y 8    the jaw 4 wide under the muzzle
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture


BACK = 15                   # the back line, texels
TAIL_REST = (65, -30, -35)   # the tail's rest pitch per segment, degrees: steeply down, then bending back in a
                             # smooth curve (two bends of about 30), the tip level just above the hocks (note 2)


def build(form=None):
    mob = Model("tiger")

    body = mob.add(Part("body", pivot=(0, 11, 0)))
    chest = body.add(Box("chest", (10, 8, 11))).at((-5, BACK - 8, -11))   # note 5: shorter, 24 -> 21 in all
    rump = body.add(Box("rump", (10, 7, 10))).at((-5, BACK - 7, 0))

    head = body.add(Part("head", pivot=(0, 11, -11)))   # the neck, at the chest's front face
    skull = head.add(Box("skull", (8, 6, 6))).attach(chest, "front", align=["top"], inset=1, offset={"bottom": 1})
    muzzle = head.add(Box("muzzle", (4, 2, 2))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    jaw = head.add(Part("jaw"))
    chin = jaw.add(Box("jaw", (4, 1, 2))).attach(muzzle, "bottom", align=["front"])
    jaw.pivot = chin.point("top", "back")
    ruff = head.add(Box("ruff_right", (1, 4, 3))).attach(skull, "right", align=["bottom", "back"], offset={"front": 1})
    head.add(Box("ruff_left", (1, 4, 3))).attach(skull, "left", align=["bottom", "back"], offset={"front": 1})
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (4, 8, 4))).attach(chest, "bottom", align=["right", "front"], inset=1,
                                                                 offset={"back": 1})
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (4, 9, 4))).attach(rump, "bottom", align=["right", "back"], inset=1,
                                                               offset={"front": 1})
    hind.pivot = column.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    # The tail: three segments in a chain, laid out straight back from the rump's top back edge and
    # bent at rest by each part's pitch.
    tail = body.add(Part("tail", rotation=(TAIL_REST[0], 0, 0)))
    base = tail.add(Box("tail", (2, 2, 6))).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = base.point("front")
    mid = tail.add(Part("tail_mid", rotation=(TAIL_REST[1], 0, 0)))
    middle = mid.add(Box("tail_mid", (2, 2, 6))).attach(base, "back", inset=1)   # 1 into the segment before,
    mid.pivot = base.point("back")                                                # so a bend opens no notch
    tip = mid.add(Part("tail_tip", rotation=(TAIL_REST[2], 0, 0)))
    end = tip.add(Box("tail_tip", (2, 2, 5))).attach(middle, "back", inset=1)
    tip.pivot = middle.point("back")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
