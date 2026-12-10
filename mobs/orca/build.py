"""The orca (the main model: the adult male).

Size: the card's 6.5 blocks = 104 texels long; a real male is 6 to 8 m long, its body about a
fifth to a quarter as deep as long. Note 2 (less fat, still big): the body is 22 deep and 20 wide
(1.4 x 1.25 blocks), slimmer than the card's 1.6 x 1.5, at the full length. The dorsal fin and the
pectorals come on top of the body's 22.

Part list (texels, w x h x l), front (-z) to back; BELLY is the y of the belly:
  body              trunk 20x22x40, z -30..10: chest and belly, the deepest part
    fin_top         dorsal, one box 2xDORSAL_Hx10 on the back over the middle, leaning back
    fin_right/left  pectorals, boxes 12x2x14 low behind the head, drooping out and back
    head            skull 18x14x18, z -46..-28 (2 sunk into the trunk for the turn), its top 3 below the back (the forehead slopes)
                    melon 12x9x4, z -50..-46: the blunt rounded nose
      jaw           14x5x19, z -50..-31: the white chin, flush under the melon; mouth line y +8
    tail            stock 16x18x18, z 8..26 (2 sunk into the trunk for the beat); peduncle 10x12x18, z 26..44, flattened sideways
      tail_fin      fluke, flat, 26x2x10, z 42..52
  10 boxes; the pike, the other fish, has 12, vanilla's dolphin 8.

Proportion sheet (against the total length 103, snout -51 to fluke 52):
  head (melon tip to the back of the skull) 20 = 0.19; real orca about 0.2, vanilla dolphin 6/30
  body depth 22 = 0.21; real male about 0.2-0.25 (note 2: slimmer)
  dorsal fin DORSAL_H = 0.85 x the body depth; real old male up to 1.8 m on a 1.6 m deep body
  pectorals 14 long = 0.14; real male about 1/5 of the length, large and paddle-shaped
  fluke span 26 = 0.25; real about 0.2-0.25

Signature features: the tall straight dorsal fin of the male, the black-and-white pattern (the
eye patch, the white chin and belly running up the flanks: painted), the big round pectorals.

Face (front of the head, 18 wide skull behind a 12 wide melon and a 14 wide jaw; M melon, S
skull seen round the melon, J jaw; the eye and the white eye patch are on the skull's side,
6 texels behind its front, just above the mouth line, painted):
  S S S S S S S S S S S S S S S S S S   y +19 skull top
  S S S M M M M M M M M M M M M S S S   y +17 .. +8  melon, x -6..6
  S S J J J J J J J J J J J J J J S S   y +8 .. +3   jaw, x -7..7, the mouth line at y +8
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 0       # y of the belly; the drooping pectorals end just above it
DORSAL_H = 22   # the male's dorsal fin; the female's is shorter and curved (form, later)
DORSAL_LEAN = 10    # degrees the dorsal leans back at rest


def build(form=None):
    mob = Model("orca")
    b = BELLY
    body = mob.add(Part("body", pivot=(0, b + 11, -10)))
    trunk = body.add(Box("trunk", (20, 22, 40))).at((-10, b, -30))

    dorsal = body.add(Part("fin_top", pivot=(0, b + 22, -2), rotation=(DORSAL_LEAN, 0, 0)))
    dorsal.add(Box("fin_top", (2, DORSAL_H, 10))).at((-1, b + 21, -7))

    # pectorals: low on the side just behind the head, drooping out and swept back
    fin = body.add(Part("fin_right", pivot=(8, b + 9, -26), rotation=(0, -25, -40)))
    fin.add(Box("fin_right", (12, 2, 14))).at((8, b + 8, -28))
    body.add(mirror(fin))

    head = body.add(Part("head", pivot=(0, b + 11, -30)))
    head.add(Box("skull", (18, 14, 18))).at((-9, b + 5, -46))   # 2 into the trunk
    head.add(Box("melon", (12, 9, 4))).at((-6, b + 8, -50))
    jaw = head.add(Part("jaw", pivot=(0, b + 7, -32)))
    jaw.add(Box("jaw", (14, 5, 19))).at((-7, b + 3, -50))

    tail = body.add(Part("tail", pivot=(0, b + 11, 10)))
    tail.add(Box("stock", (16, 18, 18))).at((-8, b + 2, 8))   # 2 into the trunk
    tail.add(Box("peduncle", (10, 12, 18))).at((-5, b + 5, 26))
    fluke = tail.add(Part("tail_fin", pivot=(0, b + 11, 43)))
    fluke.add(Box("tail_fin", (26, 2, 10))).at((-13, b + 10, 42))
    mob.add_texture("orca", texture.paint(mob))
    return mob
