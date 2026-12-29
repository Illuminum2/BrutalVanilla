"""The great white shark (the main model).

Size: the card's 4.5 x 1 x 0.9 blocks = 72 long, 16 deep, 14 wide texels; a 4.5 m adult
(females 4.5 to 5 m, males 3.5 to 4 m), body depth about 0.2 of the length. The belly sits at
y BELLY so the pectoral tips and the lower tail lobe stay near y 0.

Part list (texels, w x h x l), front (-z) to back:
  body              trunk 14x16x24, z -16..8: the deepest part, under the dorsal
    head            skull 12x10x10, z -26..-16; snout 8x6x8, z -34..-26, its top 2 below the skull's
      jaw           10x3x10 (note 5: 4 -> 3 high, its underside 1 higher), z -24..-14, under the skull, its front 2 behind the skull's, its back 2 into the trunk (notes 1, 4): the underslung lower jaw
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
  J J J J J J J J J J       y B+5..B+2    jaw 10 wide, its front 10 behind the snout tip
"""

from brutalvanilla.animate import REST, Pose, Timeline, curve, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 2   # y of the belly

TRUNK = (14, 16, 24)
SKULL = (12, 10, 10)
SNOUT = (8, 6, 8)
JAW = (10, 3, 10)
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


# Rotations: +y turns a part's right side forwards, so -y on fin_right sweeps its tip back;
# +x tips a part's top backwards: on the head the snout lifts, on the tail the tip drops;
# -x on the jaw drops its front: the mouth opens. -z on fin_right drops its tip.
# The bite: snout up and jaw wide (GAPE), the snap (BITE, the hit), then the head saws side to side.
GAPE = Pose(head=rot(10, 0, 0), jaw=rot(-30, 0, 0))
BITE = Pose(head=rot(3, 0, 0), jaw=rot(-2, 0, 0))
SAW_RIGHT = Pose(head=rot(0, 8, 0), body=rot(0, -4, 0), jaw=rot(-2, 0, 0))
SAW_LEFT = Pose(head=rot(0, -8, 0), body=rot(0, 4, 0), jaw=rot(-2, 0, 0))
# The threat display: back hunched (snout and tail down), pectorals dropped; the gape is the loop.
HUNCH = Pose(head=rot(-8, 0, 0), tail=rot(8, 0, 0), fin_right=rot(0, 0, -25), fin_left=rot(0, 0, 25))
POSES = {"gape": GAPE, "bite": BITE, "saw_right": SAW_RIGHT, "saw_left": SAW_LEFT, "hunch": HUNCH}

# amplitude in degrees, phase lag (behaviour.md): a stiff front, the sweep in the tail
CRUISE = {"body": (2, 0.0), "tail": (10, 0.15), "tail_fin": (16, 0.30)}
RUSH = {"body": (3, 0.0), "tail": (18, 0.15), "tail_fin": (24, 0.30)}
LOOP = {"rotation": 0.1, "position": 0.01}


def tail_wave(anim, beat, amounts):
    for part, (amount, lag) in amounts.items():
        curve(anim, part, "rotation", y=wave(amount, beat, -lag))
    curve(anim, "head", "rotation", y=wave(-1, beat))   # the head steadies against the sweep


def swim(mob):
    """The cruise: one sweep each way in 2 s, the pectorals held out like wings, tilting a little."""
    anim = mob.animation("swim", 2.0, "loop")
    tail_wave(anim, 2.0, CRUISE)
    curve(anim, "fin_right", "rotation", z=wave(2, 2.0, 0.25))
    curve(anim, "fin_left", "rotation", z=-wave(2, 2.0, 0.25))


def charge(mob):
    """The rush: beats faster and nearly twice as wide, pectorals swept back, the mouth just parted. One beat
    covers 0.7 of the 4.37-block body: 0.7 x 4.37 / 6.9 blocks/s (the plan) = 0.44 s (#253)."""
    length = 0.44
    anim = mob.animation("charge", length, "loop")
    tail_wave(anim, length, RUSH)
    curve(anim, "fin_right", "rotation", y=-12)
    curve(anim, "fin_left", "rotation", y=12)
    curve(anim, "jaw", "rotation", x=-6)


def breathe(mob):
    """Ram ventilation: the gills flare a little and the mouth parts with each beat, one in 2 s."""
    anim = mob.animation("breathe", 4.0, "loop")
    curve(anim, "head", "scale", x=1.01 + wave(0.01, 2.0))   # 0 to 2 % wider, 0.24 texel on 12
    curve(anim, "jaw", "rotation", x=-2 + wave(2, 2.0))      # open 4 degrees at 1.5 s


def attack(mob):
    """The bite: the snout lifts and the jaw drops, the snap (the hit), two saws of the head, back."""
    t = Timeline(mob.animation("attack", 1.5, "once"))
    t.at(0, REST).at(0.3, GAPE)
    t.at(0.42, BITE, ease="in")
    t.at(0.6, SAW_RIGHT).at(0.78, SAW_LEFT).at(0.96, SAW_RIGHT).at(1.1, BITE)
    t.at(1.5, REST, ease="settle", amount=0.08, lag={})
    return t.write()


def warn(mob):
    """The threat display: into the hunch (0 to 0.6 s), held, then a slow gape and close (the
    loop, 0.8 to 2.2 s), back to rest. The tail and pectorals follow the head a little late."""
    t = Timeline(mob.animation("warn", 2.8, "once"), tolerance=LOOP)
    t.at(0, REST).at(0.6, HUNCH, lag={"tail": 0.08, "fin_right": 0.1, "fin_left": 0.1})
    t.hold(until=0.8)
    t.at(1.5, HUNCH | Pose(jaw=rot(-16, 0, 0)))
    t.at(2.2, HUNCH)
    t.at(2.7, REST, lag={"tail": 0.08})
    return t.write()


def build(form=None):
    mob = Model("great_white_shark")
    b = BELLY
    body = mob.add(Part("body", pivot=(0, b + 8, -4)))
    body.add(Box("trunk", TRUNK)).at((-7, b, -16))

    head = body.add(Part("head", pivot=(0, b + 9, -16)))
    head.add(Box("skull", SKULL)).at((-6, b + 5, -26))
    head.add(Box("snout", SNOUT)).at((-4, b + 7, -34))
    jaw = head.add(Part("jaw", pivot=(0, b + 5, -16)))
    jaw.add(Box("jaw", JAW)).at((-5, b + 2, -24))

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
    swim(mob)
    charge(mob)
    breathe(mob)
    attack(mob)
    warn(mob)
    return mob
