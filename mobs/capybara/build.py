"""The capybara (the main model: the adult male).

Size: card 1.1 x 0.6 x 0.45 blocks -> about 18 long, 10 high, 7 wide texels.
The real animal: head and body 1.06 to 1.34 m, 0.50 to 0.62 m at the shoulder.
The width is 8 because pivots on the middle line need an even width.
Closest mobs: eurasian_beaver (12 boxes, 1.05 long, legs 2x3x2 / 2x3x4, head/body
length 0.62), wild_boar (14 boxes, 1.55 long, legs 3x6x4 / 2x6x4, 0.47),
alpine_marmot (11 boxes). Both the beaver and the boar are within 0.05 blocks of
their real size, so the capybara is too.

Part list (texels, w x h x l):
  body              chest 8x6x7, rump 8x7x7 behind it, one texel higher (the rump
                    stands above the shoulders: longer hind legs)
    head            skull 6x6x5 (its back texel sunk in the chest, for grazing),
                    muzzle 4x5x3 (deep and blunt, top one texel below the skull's)
      ear_right/left  2x2x1 each, small and round, at the back corners of the skull
    front_leg_right/left  2x4x2 each
    hind_leg_right/left   2x4x3 each (long hind feet)
  No tail: the real one is a stub hidden in the fur.
  10 boxes.

Proportion sheet (against the body length 13):
  head 7 long beyond the chest (4 skull + 3 muzzle) = 0.54; beaver 0.62, boar 0.47:
    the capybara's head is large and long, vanilla heads are large
  head width 6 = 0.75 of the body's 8 (beaver 0.75)
  body depth 6 to 7 = 0.5 of its length: a barrel
  legs 4 high, 3 of them below the body = 0.23 of the body length: low, short legs
  back: shoulders at y 9, rump at y 10; head top 10 with the ears to 12
  overall 8 x 10 (12 with the ears) x 20 texels = 1.25 blocks: longer than the card's
  1.1 since the rump was made as long as the chest (note 4), within the real 1.06 to 1.34 m

Signature features: the large blunt box head with eyes, ears and nostrils high on it,
the barrel body with the raised rump, the short legs. The morrillo (the male's dark
scent gland on the top of the muzzle) and the webbed toes are painted.

Face (front of the head, 6 wide x 6 high, top row first; K skull, M muzzle, N nostril):
  K K K K K K   y 9    forehead: the skull's front face above the muzzle
  K N M M N K   y 8    nostrils high, at the muzzle's top corners (x -2 and +1), 4 apart
  K M M M M K   y 7
  K M M M M K   y 6    the muzzle is 4 wide: one texel of skull shows at each side
  K M M M M K   y 5
  K M M M M K   y 4
  The eyes are on the skull's sides, high and back: y 8, the second texel behind the
  skull's front (z -8), as on the real animal; seen from the front they are not visible.
  The ears sit behind them on the top corners.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures by name, so a form can change them.
BODY_W = 8
CHEST = (BODY_W, 6, 7)
RUMP = (BODY_W, 7, 7)                # as long as the chest (note 4)
BELLY_Y = 3                 # underside of the body
CHEST_Z = -5                # front of the chest
SKULL = (6, 6, 5)
MUZZLE = (4, 5, 3)
HEAD_Y = 4                  # underside of the skull and muzzle
EAR = (2, 2, 1)
FRONT_LEG = (2, 4, 2)
HIND_LEG = (2, 4, 3)
LEG_X = 2                   # inner side of the right legs; the outer side is flush with the body


def build(form=None):
    mob = Model("capybara")

    body = mob.add(Part("body", pivot=(0, 6, 0)))
    chest_d = CHEST[2]
    body.add(Box("chest", CHEST)).at((-BODY_W // 2, BELLY_Y, CHEST_Z))
    rump_z = CHEST_Z + chest_d - 1              # one texel of overlap
    body.add(Box("rump", RUMP)).at((-BODY_W // 2, BELLY_Y, rump_z))
    back_z = rump_z + RUMP[2]

    # The head turns at the top of the short neck, the chest's front edge.
    head = body.add(Part("head", pivot=(0, 7, CHEST_Z)))
    skull_z = CHEST_Z + 1 - SKULL[2]            # its back texel inside the chest
    head.add(Box("skull", SKULL)).at((-SKULL[0] // 2, HEAD_Y, skull_z))
    head.add(Box("muzzle", MUZZLE)).at((-MUZZLE[0] // 2, HEAD_Y, skull_z - MUZZLE[2]))

    skull_top = HEAD_Y + SKULL[1]
    ear_x = SKULL[0] // 2 - EAR[0]              # flush with the skull's side
    ear_z = skull_z + 2                          # behind the eyes
    ear = head.add(Part("ear_right", pivot=(ear_x + 1, skull_top, ear_z + EAR[2])))
    ear.add(Box("ear_right", EAR)).at((ear_x, skull_top, ear_z))
    head.add(mirror(ear))

    front_z = CHEST_Z + 1
    leg = body.add(Part("front_leg_right", pivot=(LEG_X + 1, FRONT_LEG[1], front_z + 1)))
    leg.add(Box("front_leg_right", FRONT_LEG)).at((LEG_X, 0, front_z))
    body.add(mirror(leg))

    hind_z = back_z - HIND_LEG[2] - 1
    leg = body.add(Part("hind_leg_right", pivot=(LEG_X + 1, HIND_LEG[1], hind_z + 1)))
    leg.add(Box("hind_leg_right", HIND_LEG)).at((LEG_X, 0, hind_z))
    body.add(mirror(leg))

    mob.add_texture("capybara", texture.paint(mob))
    mob.add_texture("capybara_blink", texture.paint(mob, blink=True))
    return mob
