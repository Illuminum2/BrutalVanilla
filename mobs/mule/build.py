"""The mule: the main model (the adult, bay-brown). A rework of vanilla's mule, started from the
horse's build script (mob/horse): the horse's body and legs with the donkey's long ears, heavy
straight head and short upright mane, and a tail haired from near the dock.

Size: card 2.3 x 1.55 x 0.65 blocks. A real mule stands about 1.4 to 1.6 m at the withers, a
little under the horse it is bred from (our horse: 25 texels at the withers for a real 1.55 m, card
2.2 x 1.6 x 0.7; our donkey: 22). So the mule is 24 at the withers with a body (point of shoulder to
buttock) of 25 texels and 12 wide, a texel under the horse in each. Both the horse and the donkey
are still in work (unmerged branches), so these comparisons can move with them.
Nose to buttock the model is 37 texels (2.3 blocks); the card was set to 2.3 to match (note 2).

Approach: blocky, as the style guide asks, and as the horse: the body two boxes (a deep chest, a
rump as wide), the neck one box set at its rise, the head a skull and a muzzle; each leg an
upper box and a lower one at the knee or hock. The pale muzzle, eye rings and belly, the hooves and
the tail's hair are painted. Only the upright mane, the long ears and the tail's hair are boxes of
their own: they stand out and read from far.

Part list (texels, w x h x l):
  body                chest 12x10x13, rump 12x9x12 (y 14..24 and 15..24: one back line)
                      ridge 8x1x15 on top along the spine (a trial, RIDGE), z -5..10
    neck              6x11x7 showing, rising from the chest's front, leaning forward NECK_LEAN
      mane            2x11x3 on the neck's crest: 1 sunk in it, 2 standing upright behind it
      head            skull 6x6x7 at the poll
        muzzle        4x5x6 in front of the skull, flush with its bottom: the long heavy face
        ear_right/left       2x6x1, upright on the skull's back top corners, splayed EAR_SPLAY out
    front_leg_right/left     3x8x3, pivot at the shoulder (y 16), the top 2 inside the chest
      front_shin_right/left  3x9x3, the knee at y 8, reaching 1 into the leg above: one plain column
    hind_leg_right/left      3x10x3, pivot at the hip (y 18), the top 3 inside the rump; the same
                             plain column as the front legs (note 4)
                             thigh 4x8x7 behind it (y 13..21, z 4..11): the thigh and gaskin muscle,
                             1 out of the rump's side and 2 below it, as the red deer's
      hind_shin_right/left   3x9x3, the hock at y 8, in line with the leg above
    tail              2x5x2, the dock hanging from the croup, nearly straight down (TAIL_LIFT)
      tail_hair       4x10x2, the long hair from the dock's end, swings late
  21 boxes in 17 groups (with the ridge): the horse 17, the donkey 15, the red deer 17 without antlers.

Proportion sheet (against the body length 25 = chest 13 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.52; horse 13 = 0.5, donkey 11 = 0.52: the mule's head is
  heavy and long, as the donkey's
  leg 14 under the chest = 0.56 of the body length; legs / withers 14/24 = 0.58 (horse 0.56)
  front knee and hock both at y 8 = 0.33 of the withers: the four legs alike (note 4)
  body 12 wide at chest and rump, 10 deep at the chest; neck 11 showing, about as long as the head: horse 12 x 11, donkey 10 x 10
  ears 6 long = 0.46 of the head (horse 3 = 0.23, donkey 7 = 0.64): between its parents
  withers 24, croup 24: a level back, the croup not higher (a mule's back is straighter than a donkey's)

Signature features: the long ears, the heavy straight head on a horse's neck, the short upright mane,
the tail (and the pale muzzle and eye rings, painted).

Face (front of the skull, 6 wide x 6 high, top row first; e ear, E eye on the side, M muzzle):
  e . . . . e   y 33..38  ears on the back top corners (x 1..3 and -3..-1), 6 tall
  E . . . . E   y 32      eyes on the skull's sides, 1 below its top, 2 behind its front
  . M M M M .   y 28..32  muzzle 4 wide (x -2..2), flush with the skull's bottom, 6 long
  . M M M M .
  . M M M M .   nostrils painted on the muzzle's front, mouth on its bottom front row
  . M M M M .
  (head-local, before the neck's lean)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -30   # the neck's top forward from upright: rising about 60 degrees, the face about 30 down (head carried level)
NECK_WIDTH, NECK_DEPTH, NECK_LENGTH = 6, 7, 11
NECK_BASE = 20    # the neck's bottom in the chest: high, so the short neck still lifts the head
EAR_TIP = 30      # the ears back against the neck's lean, so they stand upright
EAR_SPLAY = 12    # each ear out from upright
TAIL_LIFT = -4    # the tail hangs nearly straight down along the buttocks

TOP = 24          # the withers and the croup
CHEST = (12, 10, 13)
RUMP = (12, 9, 12)
FRONT = -13       # the chest's front
# The back's ridge, a trial the owner asked for (set to None to take it out): (width, height, z from
# and to). 2 narrower than the body each side, from behind the mane to 2 short of the croup's end. It
# sits on top of the body, so the spine stands at 25 while the shoulders stay at 24: the legs, neck
# and head (and the horse's proportions they follow) keep their places.
RIDGE = (8, 1, (-5, 10))

# Legs: (name, upper box (w, h, l) and corner, pivot, joint height, lower box (w, l) and corner x, z,
# muscle box (name, size, corner) or None). The front legs are plain columns, upper and lower one
# width, so they read as one simple leg with a knee (note 3). The hind legs carry the thigh and gaskin
# as one muscle box behind the column, 1 out of the rump's side and 2 below it, as the red deer's
# thigh (note 3).
LEGS = (
    ("front", (3, 8, 3), (2, 8, -10), (3, 16, -9), 8, (3, 3), (2, -10), None),
    ("hind", (3, 10, 3), (2, 8, 6), (3, 18, 8), 8, (3, 3), (2, 6), ("thigh", (4, 8, 7), (3, 13, 4))),
)


def build(form=None):
    mob = Model("mule")

    body = mob.add(Part("body", pivot=(0, 19, 0)))
    body.add(Box("chest", CHEST)).at((-CHEST[0] // 2, TOP - CHEST[1], FRONT))
    body.add(Box("rump", RUMP)).at((-RUMP[0] // 2, TOP - RUMP[1], FRONT + CHEST[2]))
    if RIDGE:   # a trial (owner): the back's ridge, so the top is not flat from the front
        w, h, (z0, z1) = RIDGE
        body.add(Box("ridge", (w, h, z1 - z0))).at((-w // 2, TOP, z0))

    # The neck turns about the middle of its base, so the base stays in the chest from graze to sleep.
    neck = body.add(Part("neck", pivot=(0, NECK_BASE + 2, FRONT + 3), rotation=(NECK_LEAN, 0, 0)))
    # 3 rows more inside the chest than show at rest: what shows when the neck slides out to graze.
    neck.add(Box("neck", (NECK_WIDTH, NECK_LENGTH + 3, NECK_DEPTH))).at(
        (-NECK_WIDTH // 2, NECK_BASE - 3, FRONT + 6 - NECK_DEPTH))
    top = NECK_BASE + NECK_LENGTH
    back = FRONT + 6        # the neck's back face (its crest)
    mane = neck.add(Part("mane", pivot=(0, top, back)))
    mane.add(Box("mane", (2, NECK_LENGTH, 3))).at((-1, NECK_BASE, back - 1))   # 1 inside the crest, 2 upright

    head = neck.add(Part("head", pivot=(0, top, back - 4)))
    head.add(Box("skull", (6, 6, 7))).at((-3, top - 3, back - 8))
    muzzle = head.add(Part("muzzle", pivot=(0, top - 3, back - 8)))
    muzzle.add(Box("muzzle", (4, 5, 6))).at((-2, top - 3, back - 14))
    ear = head.add(Part("ear_right", pivot=(2, top + 2, back - 3), rotation=(EAR_TIP, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", (2, 6, 1))).at((1, top + 2, back - 3))   # one row inside the skull's top
    head.add(mirror(ear))

    for end, size, corner, pivot, joint, (sw, sl), (sx, sz), muscle in LEGS:
        leg = Part(f"{end}_leg_right", pivot=pivot)
        leg.add(Box(f"{end}_leg_right", size)).at(corner)
        if muscle:
            label, msize, mcorner = muscle
            leg.add(Box(f"{label}_right", msize)).at(mcorner)
        shin = leg.add(Part(f"{end}_shin_right", pivot=(pivot[0], joint, pivot[2])))
        shin.add(Box(f"{end}_shin_right", (sw, joint + 1, sl))).at((sx, 0, sz))
        body.add(leg)
        body.add(mirror(leg))

    rear = FRONT + CHEST[2] + RUMP[2]   # the rump's back face
    tail = body.add(Part("tail", pivot=(0, TOP - 1, rear), rotation=(TAIL_LIFT, 0, 0)))
    tail.add(Box("tail", (2, 5, 2))).at((-1, TOP - 5, rear - 1))   # the dock; its top 1 inside the rump's back
    hair = tail.add(Part("tail_hair", pivot=(0, TOP - 4, rear)))
    hair.add(Box("tail_hair", (4, 10, 2))).at((-2, TOP - 14, rear - 1))   # the long hair, 1 into the dock's end

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
