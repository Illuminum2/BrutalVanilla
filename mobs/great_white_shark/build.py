"""The great white shark (the main model).

Size: the card's 4.5 x 1 x 0.9 blocks = 72 long, 16 deep, 14 wide texels; a 4.5 m adult
(females 4.5 to 5 m, males 3.5 to 4 m), body depth about 0.2 of the length. The belly sits at
y 0, the lowest point; the fin tips stay just above it.

Part list (texels, w x h x l), front (-z) to back. From the snout to the tail each box is smaller
than the next one towards the trunk, above, below and on the sides alike: one spindle of few steps.
  body              trunk 14x16x16, z -8..8, under the dorsal; chest 12x14x12, z -20..-8, with the gills
    head            skull 10x8x13, z -30..-17 (3 into the chest for the turn); snout 6x5x6, z -36..-30;
                    upper teeth hidden in the jaw
      jaw           8x3x11, z -25..-14, its front 5 behind the skull's (notes 1, 4), its underside 2 above
                    the chest's (note 5): the underslung lower jaw; lower teeth hidden in the skull
    fin_right/left  pectorals: sickles of three flush boxes, swept back and down, low behind the gills
    fin_top         first dorsal: a raked leading plank over an upright one behind it
    pelvic_fin_right/left  small, drooping and swept back, low on the rear of the trunk
    tail            stock 10x12x14, z 6..20 (2 into the trunk); peduncle 6x5x8, broader than high for the
                    keels, z 20..28; the tiny second dorsal and anal fins on the stock
      tail_fin      the crescent tail: two raked lobes, each a root and a narrower tip

Proportion sheet (against the total length, about 73):
  head (snout tip to the gills) 16 = 0.22; real about 0.22
  body depth 16 = 0.22; real about 0.2 to 0.25 (a stout shark)
  pectoral 14 = 0.19; real about 0.18
  dorsal 9 high = 0.12; real about 0.1, a little taller to read as the signature fin
  tail fin span about 20 = 0.27; real about 0.25, near symmetric (lunate)
  dorsal starts at z -7, 29 behind the snout tip = 0.4; real about 0.35 to 0.4

Closest mobs: the orca (its spindle of steps and its tapering fins); the northern pike.

Signature features: the conical snout over an underslung jaw, the tall raked dorsal, the crescent
tail, the five gill slits, and the grey-over-white line (painted).
"""

from brutalvanilla.animate import REST, Pose, Timeline, curve, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 0   # y of the belly; the drooping fins end just above it

# The flat fins, root to tip: each box's (width out from the body, length)
PECTORAL = ((4, 8), (6, 6), (4, 4))
PELVIC = ((3, 4), (2, 2))

DORSAL_RAKE = 38   # degrees, top back
LOBE_RAKE = (35, -42)   # degrees, the upper and the lower lobe swept back


# Rotations: +y turns a part's right side forwards, so -y on fin_right sweeps its tip back;
# +x tips a part's top backwards: on the head the snout lifts, on the tail the tip drops;
# -x on the jaw drops its front: the mouth opens. -z on fin_right drops its tip.
# The bite: snout up and jaw wide (GAPE), the snap (BITE, the hit), then the head saws once to each side.
GAPE = Pose(head=rot(16, 0, 0), jaw=rot(-42, 0, 0))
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
    """The rush: beats faster and nearly twice as wide, pectorals swept back, the mouth parted to the teeth. One beat
    covers 0.7 of the 4.37-block body: 0.7 x 4.37 / 6.9 blocks/s (the plan) = 0.44 s (#253)."""
    length = 0.44
    anim = mob.animation("charge", length, "loop")
    tail_wave(anim, length, RUSH)
    curve(anim, "fin_right", "rotation", y=-12)
    curve(anim, "fin_left", "rotation", y=12)
    curve(anim, "jaw", "rotation", x=-9)


def breathe(mob):
    """Ram ventilation: the gills flare a little and the mouth parts in one beat of 2 s."""
    anim = mob.animation("breathe", 2.0, "loop")
    curve(anim, "head", "scale", x=1.01 + wave(0.01, 2.0))   # 0 to 2 % wider, 0.24 texel on 12
    curve(anim, "jaw", "rotation", x=-2 + wave(2, 2.0))      # open 4 degrees at 1.5 s


def attack(mob):
    """The bite: the snout lifts and the jaw drops, the snap (the hit), one saw of the head, back."""
    t = Timeline(mob.animation("attack", 1.35, "once"))
    t.at(0, REST).at(0.3, GAPE)
    t.at(0.42, BITE, ease="in")
    t.at(0.62, SAW_RIGHT).at(0.9, SAW_LEFT)
    t.at(1.35, REST, ease="settle", amount=0.08, lag={})
    return t.write()


def warn(mob):
    """The threat display: into the hunch (0 to 0.6 s), held, then a slow gape and close (the
    loop, 0.8 to 2.2 s), back to rest. The tail and pectorals follow the head a little late."""
    t = Timeline(mob.animation("warn", 2.8, "once"), tolerance=LOOP)
    t.at(0, REST).at(0.6, HUNCH, lag={"tail": 0.08, "fin_right": 0.1, "fin_left": 0.1})
    t.hold(until=0.8)
    t.at(1.5, HUNCH | Pose(jaw=rot(-24, 0, 0)))
    t.at(2.2, HUNCH)
    t.at(2.7, REST, lag={"tail": 0.08})
    return t.write()


def flat_fin(name, pivot, rotation, sizes):
    """A flat fin 2 thick: flush boxes from the root at the pivot outwards, in one line at the front
    edge, so the back edge cuts away towards the tip."""
    part = Part(name, pivot=pivot, rotation=rotation)
    x, y, z = pivot
    for box, (width, length) in zip(("root", "blade", "tip"), sizes):
        part.add(Box(f"{box}_{name}", (width, 2, length))).at((x, y - 1, z - 1))
        x += width
    return part


def build(form=None):
    mob = Model("great_white_shark")
    b = BELLY
    body = mob.add(Part("body", pivot=(0, b + 8, -4)))
    body.add(Box("trunk", (14, 16, 16))).at((-7, b, -8))
    body.add(Box("chest", (12, 14, 12))).at((-6, b + 1, -20))

    head = body.add(Part("head", pivot=(0, b + 9, -18)))
    head.add(Box("skull", (10, 8, 13))).at((-5, b + 6, -30))
    head.add(Box("snout", (6, 5, 6))).at((-3, b + 7, -36))
    # the teeth: rims of single texels, each inside the other half of the mouth until it opens
    head.add(Box("teeth_upper", (6, 1, 6))).at((-3, b + 5, -24))
    jaw = head.add(Part("jaw", pivot=(0, b + 6, -18)))
    jaw.add(Box("jaw", (8, 3, 11))).at((-4, b + 3, -25))
    jaw.add(Box("teeth_lower", (6, 1, 6))).at((-3, b + 6, -24))

    pectoral = body.add(flat_fin("fin_right", (5, b + 6, -11), (0, -28, -20), PECTORAL))
    body.add(mirror(pectoral))
    pelvic = body.add(flat_fin("pelvic_fin_right", (5, b + 3, 3), (0, -30, -25), PELVIC))
    body.add(mirror(pelvic))

    dorsal = body.add(Part("fin_top", pivot=(0, b + 16, -7)))
    dorsal.add(Box("fin_top_back", (2, 7, 5))).at((-1, b + 15, -2))
    edge = dorsal.add(Part("fin_top_edge", pivot=(0, b + 16, -7), rotation=(DORSAL_RAKE, 0, 0)))
    edge.add(Box("fin_top_edge", (2, 12, 5))).at((-1, b + 15, -7))

    tail = body.add(Part("tail", pivot=(0, b + 8, 8)))
    tail.add(Box("stock", (10, 12, 14))).at((-5, b + 2, 6))
    tail.add(Box("peduncle", (6, 5, 8))).at((-3, b + 6, 20))
    second = tail.add(Part("fin_second", pivot=(0, b + 14, 15), rotation=(35, 0, 0)))
    second.add(Box("fin_second", (2, 3, 3))).at((-1, b + 13, 15))
    anal = tail.add(Part("fin_anal", pivot=(0, b + 2, 16), rotation=(-35, 0, 0)))
    anal.add(Box("fin_anal", (2, 3, 3))).at((-1, b, 16))

    tail_fin = tail.add(Part("tail_fin", pivot=(0, b + 8, 25)))
    upper = tail_fin.add(Part("lobe_upper", pivot=(0, b + 8, 26), rotation=(LOBE_RAKE[0], 0, 0)))
    upper.add(Box("lobe_upper", (2, 8, 5))).at((-1, b + 8, 25))
    upper.add(Box("lobe_upper_tip", (2, 6, 3))).at((-1, b + 16, 25))
    lower = tail_fin.add(Part("lobe_lower", pivot=(0, b + 9, 26), rotation=(LOBE_RAKE[1], 0, 0)))
    lower.add(Box("lobe_lower", (2, 7, 5))).at((-1, b + 2, 25))
    lower.add(Box("lobe_lower_tip", (2, 4, 3))).at((-1, b - 2, 25))

    mob.add_texture("great_white_shark", texture.paint(mob))
    swim(mob)
    charge(mob)
    breathe(mob)
    attack(mob)
    warn(mob)
    return mob
