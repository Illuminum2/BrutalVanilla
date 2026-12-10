"""The great white shark (the main model).

Size: the card's 4.5 x 1 x 0.9 blocks = 72 long, 16 deep, 14 wide texels; a 4.5 m adult
(females 4.5 to 5 m, males 3.5 to 4 m), body depth about 0.2 of the length. The belly sits at
y BELLY so the pectoral tips and the lower tail lobe stay near y 0.

Part list (texels, w x h x l), front (-z) to back:
  body              trunk 14x16x24, z -16..8: the deepest part, under the dorsal
    head            skull 12x10x10, z -26..-16; snout 8x6x8, z -34..-26, its top 2 below the skull's
      jaw           10x4x10, z -24..-14, under the skull, its front 2 behind the skull's, its back 2 into the trunk (notes 1, 4): the underslung lower jaw
    fin_right/left  pectorals 12x2x6, long and swept back and down, low behind the gills
    fin_top         first dorsal 2x10x8, raked back 25 degrees, over the pectorals
    tail            body 10x11x12, z 6..18, sunk 2 into the trunk; peduncle 6x6x10, z 16..26
      tail_fin      the crescent tail: two lobes 2x13x4 (upper) and 2x10x4 (lower), each in a part
                    of its own raked back 40 degrees from the peduncle's end
    pelvic_fin_right/left  4x2x4 under the rear of the trunk, z 2..6; the lowest point (y 0)
  13 boxes; the second dorsal and anal fins are tiny on a white shark: painted.

Proportion sheet (against the total length, about 71):
  head (snout tip to the gills) 18 = 0.25; real about 0.22, the pike 0.25
  body depth 16 = 0.23; real about 0.2 to 0.25 (a stout shark)
  pectoral 12 = 0.17; real about 0.18
  dorsal 10 high = 0.14; real about 0.1, a little taller to read as the signature fin
  tail fin span about 18 = 0.25; real about 0.25, near symmetric (lunate)
  dorsal starts at z -8, 26 behind the snout tip = 0.37; real about 0.35 to 0.4

Closest mobs: the northern pike (12 boxes, head/body length 0.5, fins as planes); vanilla dolphin
(body 8x7x13). A shark 2.5 times the pike's length keeps the pike's box count; its fins are 2-texel
boxes, since a plane on a body this size reads paper-thin.

Signature features: the conical snout over an underslung jaw, the tall raked dorsal, the crescent
tail, and the grey-over-white line (painted).

Face (front of the head; N snout, S skull behind, E eye on the skull's side, J jaw):
  S S S S S S S S S S S S   y B+15..B+13  skull top, 2 above the snout
  S S N N N N N N N N S S   y B+13..B+7   snout 8 wide in front of the 12-wide skull
  E S N N N N N N N N S E   y B+10        eyes on the skull's sides, x -6 and +6, z -25
  J J J J J J J J J J       y B+5..B+1    jaw 10 wide, its front 10 behind the snout tip
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 2   # y of the belly

TRUNK = (14, 16, 24)
SKULL = (12, 10, 10)
SNOUT = (8, 6, 8)
JAW = (10, 4, 10)
PECTORAL = (12, 2, 6)
PELVIC = (4, 2, 4)
DORSAL = (2, 10, 8)
TAIL = (10, 11, 12)
PEDUNCLE = (6, 6, 10)
LOBE_UPPER = (2, 13, 4)
LOBE_LOWER = (2, 10, 4)

DORSAL_RAKE = 25   # degrees, top back
LOBE_RAKE = 40     # degrees, each lobe swept back
PECTORAL_SWEEP = 20
PECTORAL_DROP = 25


def build(form=None):
    mob = Model("great_white_shark")
    b = BELLY
    body = mob.add(Part("body", pivot=(0, b + 8, -4)))
    body.add(Box("trunk", TRUNK)).at((-7, b, -16))

    head = body.add(Part("head", pivot=(0, b + 9, -16)))
    head.add(Box("skull", SKULL)).at((-6, b + 5, -26))
    head.add(Box("snout", SNOUT)).at((-4, b + 7, -34))
    jaw = head.add(Part("jaw", pivot=(0, b + 5, -16)))
    jaw.add(Box("jaw", JAW)).at((-5, b + 1, -24))

    # pectorals: from low behind the gills, swept back and drooping
    fin = body.add(Part("fin_right", pivot=(6, b + 4, -14), rotation=(0, -PECTORAL_SWEEP, -PECTORAL_DROP)))
    fin.add(Box("fin_right", PECTORAL)).at((6, b + 3, -14))
    body.add(mirror(fin))

    # pelvics: small, under the rear of the belly; their soles set the ground
    pelvic = body.add(Part("pelvic_fin_right", pivot=(4, b, 2)))
    pelvic.add(Box("pelvic_fin_right", PELVIC)).at((3, b - 2, 2))
    body.add(mirror(pelvic))

    dorsal = body.add(Part("fin_top", pivot=(0, b + 15, -8), rotation=(DORSAL_RAKE, 0, 0)))
    dorsal.add(Box("fin_top", DORSAL)).at((-1, b + 15, -8))

    tail = body.add(Part("tail", pivot=(0, b + 8, 8)))
    tail.add(Box("tail", TAIL)).at((-5, b + 3, 6))
    tail.add(Box("peduncle", PEDUNCLE)).at((-3, b + 5, 16))

    tail_fin = tail.add(Part("tail_fin", pivot=(0, b + 8, 25)))
    upper = tail_fin.add(Part("lobe_upper", pivot=(0, b + 8, 26), rotation=(LOBE_RAKE, 0, 0)))
    upper.add(Box("lobe_upper", LOBE_UPPER)).at((-1, b + 8, 24))
    lower = tail_fin.add(Part("lobe_lower", pivot=(0, b + 8, 26), rotation=(-LOBE_RAKE, 0, 0)))
    lower.add(Box("lobe_lower", LOBE_LOWER)).at((-1, b - 2, 24))
    mob.add_texture("great_white_shark", texture.paint(mob))
    return mob
