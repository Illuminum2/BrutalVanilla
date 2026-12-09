"""The common hippopotamus: the main model.

Size: 3.4 x 1.5 x 1.35 blocks (agreed on the page; the card's 4 x 1.6 would outsize the heavier
white rhinoceros, 3.45 x 1.69 x 1.25) -> 54 long, 24 high, 22 wide texels.

Approach: blocky, as the style guide asks. A barrel of two boxes on four short pillar legs, a
big square head of three boxes with its lower jaw as a part of its own (the yawn, the bite,
chewing), and the "periscope" eyes and small ears on top. Skin folds, pink creases, toes,
nostrils and the mouth line are painted.

Part list (texels, w x h x l):
  body              chest 22x17x19, rump 20x14x15 a texel in and lower: the back falls a little
                    to the tail (BODY)
    head            neck 16x12x8 (its back inside the chest), skull 16x9x6, muzzle 18x7x9,
                    eye bumps 3x2x3 on top of the skull (HEAD)
      jaw           the lower jaw 18x4x14, as wide as the muzzle, its front under it; the lower
                    canines 2x3x2, hidden inside the muzzle until the jaw opens (JAW)
      ear_right/left  2x2x1, at the back of the skull's top
    front_leg_right/left  a column 6x12x6, its top 5 inside the chest
    hind_leg_right/left   a column 6x12x6, its top 4 inside the rump
    tail            a short flat paddle 2x6x1
  17 boxes (white rhinoceros 25, bison 23, wild boar 14).

Proportion sheet (body 34 long, z -17..17):
  back 24 high at the shoulder, 23 over the rump; the belly 7 above the ground: legs show 7 of
  24 = 0.29 (rhino 0.26; real hippo about 0.3)
  head 23 long from the neck's back, 19 in front of the chest = 0.56 of the body (rhino 0.72
  with its long horned head, bison 0.37; vanilla cow 0.33)
  head 16 wide = 0.73 of the body's 22 (rhino 0.78); muzzle 18, wider than the skull
  the head's top 21 (eye bumps 23) under the back's 24: the head is carried low

Signature features: the huge square muzzle and the jaw that gapes; eyes, ears and nostrils on
top of the head; the long low barrel on short legs.

Face. Front of the muzzle, x -9..9, top row first (N nostril, on the top face's front edge):
  . . . N N . . . . . . . . N N . . .   y 19     nostrils 2 wide at x -6..-4 and 4..6
  . . . . . . . . . . . . . . . . . .   y 14..18
  - - - - - - - - - - - - - - - - - -   y 13     the mouth line (the muzzle's bottom edge)
  the jaw below, y 9..12, its front flush with the muzzle's (z -36)
Top: eye bumps x 4..7 and -7..-4, y 21..23, z -26..-23 (6 apart, on the skull's outer thirds);
ears x 5..7 and -7..-5, y 21..23, z -22..-21.
Side: the eye on the bump's side; the mouth line runs back to z -22 under the cheek.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 22, 7, 24, -17, 2),
    ("rump", 20, 8, 23, 2, 17),
)

# The head, built level along -z, turning about the neck pivot.
# (name, width, y bottom, y top, z front, z back), centred on x = 0.
NECK = (0, 16, -16)
HEAD = (
    ("neck", 16, 10, 22, -21, -13),            # its back inside the chest: the head lowers without a gap
    ("skull", 16, 12, 21, -27, -21),
    ("muzzle", 18, 13, 20, -36, -27),          # the broad square muzzle
)
EYE_BUMP = (3, 2, 3)                           # on top of the skull: (w, h, l)
EYE_X, EYE_Z = 4, -26                          # the right bump's inner side and front
# The lower jaw, hinged under the ear (JAW_HINGE); its front flush with the muzzle's.
JAW_HINGE = (0, 13, -22)
JAW = (18, 9, 13, -36, -22)                    # (width, y bottom, y top, z front, z back)
CANINE = (2, 3, 2)                             # lower canines, in the jaw, inside the muzzle at rest
CANINE_X, CANINE_Z = 6, -35
EAR = (2, 2, 1)
EAR_AT = (5, 21, -22)                          # the right ear's corner
# Legs: (pivot z, box size); every leg's top is at y 12, a texel in from the body's side.
LEGS = {"front": (-10, (6, 12, 6)), "hind": (11, (6, 12, 6))}
LEG_X = {"front": 4, "hind": 3}                # the right leg's inner side
TAIL_PIVOT = (0, 20, 17)
TAIL = (2, 6, 1)


def leg(end):
    z, size = LEGS[end]
    w, h, d = size
    x = LEG_X[end]
    part = Part(f"{end}_leg_right", pivot=(x + w // 2, h, z))
    part.add(Box(f"{end}_leg_right", size)).at((x, 0, z - d // 2))
    return part


def build(form=None):
    mob = Model("common_hippopotamus")

    body = mob.add(Part("body", pivot=(0, 16, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK))
    boxes = {}
    for name, w, y0, y1, z0, z1 in HEAD:
        boxes[name] = head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    ew, eh, el = EYE_BUMP
    head.add(Box("eye_bump_right", EYE_BUMP)).at((EYE_X, 21, EYE_Z))
    head.add(Box("eye_bump_left", EYE_BUMP)).at((-EYE_X - ew, 21, EYE_Z))

    jaw = head.add(Part("jaw", pivot=JAW_HINGE))
    w, y0, y1, z0, z1 = JAW
    jaw.add(Box("jaw", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    cw, ch, cl = CANINE
    jaw.add(Box("canine_right", CANINE)).at((CANINE_X, y1, CANINE_Z))
    jaw.add(Box("canine_left", CANINE)).at((-CANINE_X - cw, y1, CANINE_Z))

    ear = head.add(Part("ear_right", pivot=(EAR_AT[0] + 1, EAR_AT[1], EAR_AT[2] + 1)))
    ear.add(Box("ear_right", EAR)).at(EAR_AT)
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=TAIL_PIVOT))
    tw, th, tl = TAIL
    tail.add(Box("tail", TAIL)).at((-tw // 2, TAIL_PIVOT[1] - th, TAIL_PIVOT[2]))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
