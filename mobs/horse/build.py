"""The horse: the main model (the adult, chestnut). A rework of vanilla's horse: its silhouette
(a long head on a high neck, a deep barrel on long legs, a full tail) with a model of our own.

Size: card 2.2 x 1.6 x 0.7 blocks. A real horse stands about 1.55 m at the withers with a body
(point of shoulder to buttock) of about 1.6 m and a trunk about 2 m long: 25 texels at the withers,
26 for the body, 12 wide; the plains zebra (real 1.3 m) is 22 at the withers with a 22 body, so
the horse stands a little taller and longer than it, as in life.

Approach: blocky, as the style guide asks. The body two boxes (a deep chest, a slightly narrower
rump), the neck one box set at its rise, the head a skull and a muzzle, so the face slopes. Each leg
an upper box and a lower one at the knee or hock (the contributor's choice), as the moose's front
legs: the lower 1 thinner, so the forearm and gaskin read heavier than the cannon. Mane, hooves,
eyes, nostrils and the tail's hair are painted. No thigh box (it swung through the flank on the
reindeer).

Part list (texels, w x h x l):
  body                chest 12x11x14, rump 10x10x12 (y 14..25 and 15..25: one back line)
    neck              6x9x6, rising from the chest's front, leaning forward NECK_LEAN
      mane            2x9x2 on the neck's crest, standing 1 proud: streams in trot and gallop
      head            skull 6x6x7 at the poll; NECK_LEAN + HEAD_TILT nose-down
        muzzle        4x5x6 in front of the skull, flush with its bottom: the long face
        ear_right/left       2x3x1, upright on the skull's back top corners
    front_leg_right/left     4x9x4, pivot at the shoulder (y 17), the top 3 inside the chest
      front_shin_right/left  3x9x3, the knee at y 8, reaching 1 into the leg above
    hind_leg_right/left      3x9x5, pivot at the hip (y 19), the top 4 inside the rump
      hind_shin_right/left   3x11x3, the hock at y 10
    tail              4x13x2, hanging from the croup, tipped TAIL_LIFT back
  17 boxes in 15 groups: the plains zebra 17 (one box per leg plus thighs, a jaw, a tuft plane),
  the moose without its antlers 20. Vanilla's horse has about 20.

Proportion sheet (against the body length 26 = chest 14 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.5; zebra 0.55, red deer 0.52; vanilla's horse head is long
  leg 14 under the chest = 0.54 of the body length; legs / withers 14/25 = 0.56 (real 0.55-0.6)
  front knee at y 8 = 0.32 of the withers, hock at y 10 = 0.4 (real about 0.3 and 0.38)
  body 12 wide, 11 deep at the chest: zebra 8 x 9, moose 10 x 13
  withers 25, croup 25; poll about 32 with the neck raised, as vanilla's horse carries it

Signature features: the long sloping face, the high arched neck with its mane, the deep barrel on
long legs with knees and hocks, the long full tail.

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle in front):
  e . . . . e   ears on the back top corners (x 1..3 and -3..-1)
  E . . . . E   eyes on the skull's sides, 1 below its top, 2 behind its front
  . M M M M .   muzzle 4 wide (x -2..2), y 24..29 in head space, flush with the skull's bottom
  . M M M M .
  . M M M M .   nostrils painted on the muzzle's front, mouth on its bottom front row
  . M M M M .
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -40   # the neck's top forward from upright, towards the head (note 7): rising about 50 degrees
HEAD_TILT = 0     # the head in line with the neck (note 7): the face about 40 degrees down
NECK_WIDTH, NECK_DEPTH, NECK_LENGTH = 6, 6, 9   # note 6: shorter and slimmer than 12 long and 9 deep
NECK_BASE = 21    # the neck's bottom in the chest: high, so the short neck still lifts the head
EAR_TIP = 40      # the ears back against the head's tilt, so they stand upright
TAIL_LIFT = -18   # the tail's end back from hanging straight

# Legs: (name, upper box (w, h, l) and corner, pivot, joint height, lower box (w, l) and corner x, z)
LEGS = (
    ("front", (4, 9, 4), (1, 8, -12), (3, 17, -10), 8, (3, 3), (2, -11)),
    ("hind", (3, 9, 5), (1, 10, 6), (3, 19, 8), 10, (3, 3), (1, 7)),
)


def build(form=None):
    mob = Model("horse")

    body = mob.add(Part("body", pivot=(0, 20, 0)))
    body.add(Box("chest", (12, 11, 14))).at((-6, 14, -14))
    body.add(Box("rump", (10, 10, 12))).at((-5, 15, 0))

    # The neck turns about the middle of its base, so the base stays in the chest from graze to rear.
    neck = body.add(Part("neck", pivot=(0, NECK_BASE + 2, -10), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (NECK_WIDTH, NECK_LENGTH, NECK_DEPTH))).at((-NECK_WIDTH // 2, NECK_BASE, -7 - NECK_DEPTH))
    top = NECK_BASE + NECK_LENGTH
    mane = neck.add(Part("mane", pivot=(0, top, -7)))
    mane.add(Box("mane", (2, NECK_LENGTH, 2))).at((-1, NECK_BASE, -8))   # 1 inside the neck's back, 1 proud

    head = neck.add(Part("head", pivot=(0, top, -11), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, 7))).at((-3, top - 3, -15))   # back on the mane: no step on the neck's top (note 8)
    muzzle = head.add(Part("muzzle", pivot=(0, top - 3, -15)))
    muzzle.add(Box("muzzle", (4, 5, 6))).at((-2, top - 3, -21))
    ear = head.add(Part("ear_right", pivot=(2, top + 2, -10), rotation=(EAR_TIP, 0, -10)))
    ear.add(Box("ear_right", (2, 3, 1))).at((1, top + 2, -10))   # one row inside the skull's top
    head.add(mirror(ear))

    for end, size, corner, pivot, joint, (sw, sl), (sx, sz) in LEGS:
        x, y, z = corner
        leg = Part(f"{end}_leg_right", pivot=pivot)
        leg.add(Box(f"{end}_leg_right", size)).at(corner)
        shin = leg.add(Part(f"{end}_shin_right", pivot=(pivot[0], joint, pivot[2])))
        shin.add(Box(f"{end}_shin_right", (sw, joint + 1, sl))).at((sx, 0, sz))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 24, 12), rotation=(TAIL_LIFT, 0, 0)))
    tail.add(Box("tail", (4, 13, 2))).at((-2, 12, 11))   # its top 1 inside the rump's back

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
