"""The woolly rhinoceros: the main model.

Size: real head and body 3.2-3.6 m, shoulder height 1.45-2.0 m with the hump's fur, about the
white rhino's (3.4-4.0 m, 1.5-1.8 m), a little shorter. Our white rhino is 0.82 of its real
length (head and body 49 texels), so this one is about 45 texels without the horn, 28-29 high at
the hump. Built: 44.8 texels (2.8 blocks) from the lips to the rump, 27 high; with the horn
3.54 x 1.69 x 1.25 blocks overall (card 3.4 x 1.8 x 1.2).

Approach: blocky, as the white rhinoceros (25 boxes) and the bison (23): a few whole boxes shaped
to the animal, the head built straight and tilted nose-down, lower than the white rhino's. The
fur is painted; it is built only where it changes the outline: the hump, the fringe under the
belly and the beard of fur under the throat. The front horn is the one detail built in steps.

Part list (texels, w x h x l):
  body              chest 18x15x16, shoulder hump 12x3x10 on it, rump 18x13x15 (the back falls
                    from the hump to the rump), belly fur 14x3x19 hanging under both (BODY)
    head            neck 14x11x11, skull 12x12x8, muzzle 10x7x3, throat fur 6x3x10 under the
                    neck and jaw, rear horn 2x3x3 (HEAD)
      horn          the long front horn, flat from side to side: 4 boxes up the head-local y,
                    the front edge straight, so it sweeps forward (HORN)
      ear_right/left  2x3x2, small; the fur on it is painted
    front_leg_right/left  upper arm 7x6x8 (a texel out of the body's side), a column 6x8x6
    hind_leg_right/left   thigh 7x7x10, a column 7x8x8
    tail            2x5x1 and a tuft plane 0x2x2
  25 boxes (white rhinoceros 25, bison 23).

Proportion sheet (body 31 long, z -15..16):
  body 15 deep at the chest (y 9..24), 18 with the belly fur (y 6); 18 wide, 20 across the legs
  hump 27 high, the chest's top behind it 24, the rump 22; legs 6 showing under the belly fur
  = 0.21 of the height (white rhino 0.26: shorter legs)
  head held lower than the white rhino's: the head's lowest point 3.3 above the ground (white 4.8),
  tilt -32, the horn 15 further forward, its tip 23.7 in front of the chest
  head / body length 0.74 with the neck (white rhino 0.72; vanilla cow 0.33)

Signature features: the long front horn sweeping forward off the low head, the high furred
shoulder hump falling to a lower rump, the shaggy fringe under the belly on short legs.

Face (head-local, before the tilt). Front of the muzzle, x -5..5, top row first (N nostril,
H the horn's base):
  . . . H H H H . . .   y 19..21   the front horn's base on the muzzle's top
  . . . . . . . . . .   y 16..18
  N N . . . . . . N N   y 15..16   nostrils at the lips' outer corners
  . . . . . . . . . .   y 14
  - - - - - - - - - -   y 13       the mouth line
  . . . . . . . . . .   y 12       the lower lip
Side: the eye on the skull's side near its front (z -29..-27, y 17..19), small and deep in fur.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 18, 9, 24, -15, 1),
    ("hump", 12, 24, 27, -13, -3),        # the shoulder hump under its long fur
    ("rump", 18, 9, 22, 1, 16),
    ("belly_fur", 14, 6, 9, -10, 9),      # the fringe of long hair under the barrel
)

# The head, built straight along -z and tilted HEAD_TILT (nose down) about the neck pivot.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD_TILT = -32
NECK = (0, 18, -13)
HEAD = (
    ("neck", 14, 11, 22, -20, -9),            # its back inside the chest: the head lifts without a gap
    ("skull", 12, 10, 22, -28, -20),
    ("muzzle", 10, 12, 19, -31, -28),         # the broad square lip of a grazer
    ("throat_fur", 6, 8, 11, -24, -14),       # the long hair under the neck and jaw, between the forelegs
    ("rear_horn", 2, 22, 25, -27, -24),
)
# The front horn, base up: (name, width, y bottom, y top, z front, z back). Flat from side to
# side; the front edge straight along z = HORN_FRONT, the back edge stepping forward.
HORN_FRONT = -31
HORN = (
    ("horn_1", 4, 19, 22, HORN_FRONT, -26),
    ("horn_2", 2, 22, 26, HORN_FRONT, -27),
    ("horn_3", 2, 26, 30, HORN_FRONT, -28),
    ("horn_4", 2, 30, 33, HORN_FRONT, -29),
)
HORN_LEAN = -15        # the horn leans this much further forward than the head
# Per leg: the upper arm or thigh and the column below it (w x h x l), both centred on the pivot's z.
LEGS = {"front": ((7, 6, 8), (6, 8, 6)), "hind": ((7, 7, 10), (7, 8, 8))}
LEG_PIVOT_Y = 11


def leg(end, z):
    """A leg on the right side round the axis x 6, z: the upper arm or thigh bulging a texel out
    of the body with its top inside it, and a plain column to the ground."""
    part = Part(f"{end}_leg_right", pivot=(5, LEG_PIVOT_Y, z))
    muscle = "upper_arm" if end == "front" else "thigh"
    upper, column = LEGS[end]
    part.add(Box(f"{muscle}_right", upper)).at((3, 12 - upper[1], z - upper[2] // 2))
    part.add(Box(f"{end}_shank_right", column)).at((3, 0, z - column[2] // 2))
    return part


def build(form=None):
    mob = Model("woolly_rhinoceros")

    body = mob.add(Part("body", pivot=(0, 16, 1)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK, rotation=(HEAD_TILT, 0, 0)))
    for name, w, y0, y1, z0, z1 in HEAD:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    horn = head.add(Part("horn", pivot=(0, 19, -29), rotation=(HORN_LEAN, 0, 0)))
    for name, w, y0, y1, z0, z1 in HORN:
        horn.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    # +42 undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=(4, 22, -20), rotation=(42, 0, -15)))
    ear.add(Box("ear_right", (2, 3, 2))).at((3, 22, -21))
    head.add(mirror(ear))

    for end, z in (("front", -8), ("hind", 9)):
        right = body.add(leg(end, z))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 21, 16)))
    tail.add(Box("tail", (2, 5, 1))).at((-1, 16, 16))
    tail.add(Box("tail_tuft", (0, 2, 2))).at((0, 14, 16))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
