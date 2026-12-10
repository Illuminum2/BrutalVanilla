"""The griffon vulture (the main model).

Size: card 1.1 x 1.0 x 0.5 blocks (length x height x width) -> about 18 long, 16 high, 8 wide texels.
Real bird 93-122 cm long, 6-11 kg; the golden eagle (66-102 cm, 3-6 kg) is 0.9 blocks here, so 1.1
keeps the pair in scale.

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest, as
the golden eagle; the vulture stands lower and more hunched than the eagle's upright perch, so PERCH
is smaller. The neck and head turn back so the head is carried forward, a little above the shoulders.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     leg 2x6x2 (grey, feathered at the top), foot 2x1x3 under it; at the root, as the eagle's
  body               torso 6x6x11
    neck             2x2x5, 1 of it inside the torso, from the torso's top front edge (the ruff is painted
                     around its base); it slides into the torso and stretches out of it
      head           skull 4x4x4; beak 2x2x2 in front; hook 2x2x1 in front of the beak, hanging 1 below it
    tail             a slab 4x1x4 from the torso's back, 1 of it inside; short and square
    wing_right/left  inner wing 6 span (1 of it into the shoulder) x 8 chord x 1 thick
      wing_tip_right/left  hand 4 x 7 x 1 from the wrist; one finger plane 4 x 7 beyond it, the fingers painted
                     with transparent gaps (note 2: four 1-wide planes before)
  Wings are modelled spread (span along x, chord along z) and folded at rest by FOLD, as the eagle's.
  14 boxes and 2 finger planes (the eagle: 15 boxes and 6 planes).

Closest mobs: golden_eagle (20 cubes in 9 groups, legs 2x2, head 4 wide on a 6-wide torso 9 long,
head/body length 0.71) and heron (18 cubes, the neck as its own boxes, 2 wide).

Proportion sheet (against the golden eagle, 1.2 x its size, and vanilla's chicken: head 4x6x3 on 6x8x6):
  torso 6x6x11: the eagle's 6x5x9, longer and deeper; 6 wide so the folded wings make the card's 8
  head 4x4x4 + beak 3 = 7 long, 0.64 of the torso (eagle 0.78): the vulture's head is small, its neck long
  neck 4 out of the torso: its length shows only when stretched (+3 by moving it out)
  legs: 7 from hip to ground, as the eagle's; the folded wing hangs 3 below the torso
  folded wing 5 + 4 + fingers 4 = 13 from the shoulder: the longest fingers 3 past the tail's end, the plane's
  transparent gaps shorten the rest
  spread span 2 x (5 + 4 + 4) + 6 = 32 texels, x SPAN 1.3 = 42 = 2.6 blocks, 2.5 x the length (real 2.3-2.8 m on 1 m)

Signature features: the long bare white neck out of the pale ruff, the hunched stance, broad
dark-edged wings with finger feathers, the heavy pale horn bill.

Face (front of the skull, 4 wide x 4 high, top row first; E eye at the front corners, on the skull's
sides, K beak, H hook):
  . . . .   row 0   white down
  E . . E   row 1   eye, columns 0 and 3
  . K K .   row 2   beak box 2x2x2, rows 2-3 (y 0-1 above the skull's bottom), centred
  . K K .   row 3
  . H H .   below   hook 2x2x1 in front of the beak, from its top to 1 below it
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 30            # degrees the body is tipped up about the hips at rest (the eagle: 45)
TAIL = 25             # degrees the tail is raised against the body line, to clear the ground
NECK = -10            # the neck's rest pitch against the body: 20 degrees above level
HEAD = -PERCH - NECK  # the head carried level
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank

NECK_LENGTH = 5       # the neck box, 3 of it inside the torso at rest
SKULL = (4, 4, 4)
WING_SPAN = 6         # the inner wing, 1 of it into the shoulder
WING_CHORD = 8
HAND = 4
FINGERS = 4           # the finger plane's length past the hand; the separate primaries are painted with gaps (note 2)
BEAK = (2, 2, 2)


def build():
    mob = Model("griffon_vulture")

    # Legs at the root, as the eagle's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(2, 6, 0))
    leg.add(Box("leg_right", (2, 6, 2))).at((1, 1, -1))
    leg.add(Box("foot_right", (2, 1, 3))).at((1, 0, -2))
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 11))).at((-3, 6, -7))     # z -7..4

    # The neck out of the torso's front, its top 1 below the torso's top, so the part inside, which rises
    # as the neck's front tips down, stays under the back (note 3: flush with the top, it came through).
    neck = body.add(Part("neck", pivot=(0, 10, -7), rotation=(NECK, 0, 0)))
    neck.add(Box("neck", (2, 2, NECK_LENGTH))).at((-1, 9, -9))      # z -9..-4: 2 out of the torso's front at rest

    head = neck.add(Part("head", pivot=(0, 10, -9), rotation=(HEAD, 0, 0)))
    skull = head.add(Box("skull", SKULL)).at((-2, 8, -12))          # z -12..-8: 1 over the neck's end
    beak = head.add(Box("beak", BEAK)).attach(skull, "front", align=["bottom"])
    head.add(Box("hook", (2, 3, 1))).attach(beak, "front", align=["top"])

    tail = body.add(Part("tail", pivot=(0, 7, 4), rotation=(-TAIL, 0, 0)))
    tail.add(Box("tail", (4, 1, 4))).at((-2, 6, 3))                 # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top; folded by FOLD onto the flank.
    wing = Part("wing_right", pivot=(3, 12, -5), rotation=FOLD)
    wing.add(Box("wing_right", (WING_SPAN, 1, WING_CHORD))).at((2, 11, -5))          # 1 into the shoulder
    wrist = 2 + WING_SPAN
    tip = wing.add(Part("wing_tip_right", pivot=(wrist, 12, -5)))
    tip.add(Box("wing_tip_right", (HAND, 1, WING_CHORD - 1))).at((wrist, 11, -5))
    tip.add(Box("fingers_right", (FINGERS, 0, WING_CHORD - 1))).at((wrist + HAND, 12, -5))   # one plane, transparent between the fingers
    body.add(wing)
    body.add(mirror(wing))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
