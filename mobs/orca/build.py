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

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 0       # y of the belly; the drooping pectorals end just above it

# Measures per form (texels, w x h x l). The female has the male's body (the game scales her
# smaller: size alone is no form) with a lower, curved dorsal fin and smaller pectorals; the calf
# has its own proportions: shorter, a larger head for its body, a small curved fin.
#   dorsal: (base height, base length, tip height, tip length, lean); no tip: one straight box
MEASURES = {
    None: dict(trunk=(20, 22, 40), skull=(18, 14, 18), melon=(12, 9, 4), jaw_h=5, stock=(16, 18, 18),
               peduncle=(10, 12, 18), fluke=(26, 10), pec=(12, 14), pec_y=9, dorsal=(22, 10, 0, 0, 10)),
    "female": dict(trunk=(20, 22, 40), skull=(18, 14, 18), melon=(12, 9, 4), jaw_h=5, stock=(16, 18, 18),
                   peduncle=(10, 12, 18), fluke=(26, 10), pec=(10, 12), pec_y=9, dorsal=(8, 10, 5, 6, 16)),
    "young": dict(trunk=(14, 16, 24), skull=(12, 10, 12), melon=(8, 6, 3), jaw_h=4, stock=(10, 12, 10),
                  peduncle=(6, 8, 10), fluke=(16, 6), pec=(7, 8), pec_y=7, dorsal=(4, 6, 3, 3, 16)),
}


def layout(form=None):
    """The form's measures and where its boxes go, from the trunk outwards (the main model:
    trunk z -30..10, skull -46..-28, melon to -50, stock 8..26, peduncle to 44, fluke to 52)."""
    m = dict(MEASURES[form])
    w, h, l = m["trunk"]
    z0 = -l * 3 // 4                                   # the trunk's front; the body pivot at its middle
    sw, sh, sl = m["skull"]
    m.update(w=w, h=h, l=l, z0=z0, skull_y=h - sh - 3, skull_z=z0 - sl + 2)
    m["melon_z"] = m["skull_z"] - m["melon"][2]
    m["stock_z"] = z0 + l - 2
    m["ped_z"] = m["stock_z"] + m["stock"][2]
    m["ped_end"] = m["ped_z"] + m["peduncle"][2]
    m["fluke_end"] = m["ped_end"] - 2 + m["fluke"][1]
    m["length"] = m["fluke_end"] - m["melon_z"]
    # the main model's z of the melon tip, trunk front and back, peduncle end and fluke tip, and this
    # form's: the texture maps its pattern between them
    m["anchors"] = [m["melon_z"], z0, z0 + l, m["ped_end"], m["fluke_end"]]
    return m


# Rotations (building.md): +x tips a part's top backwards, so +x on the body lifts the nose and on
# the tail or fluke (behind their pivots) drops their ends; -x on the jaw drops its front: the mouth
# opens. +z lifts a part's right side: on fin_right it raises the pectoral, on fin_left -z does.
# Positions in texels, y up.

WAVE = {"body": (1.5, 0.0), "tail": (9, 0.15), "tail_fin": (16, 0.30)}   # pitch amplitude, phase lag (behaviour.md)
BEAT = 0.59     # seconds per tail beat: 0.7 x 6.38-block body / 7.6 blocks/s (the plan) (#253)

def poses(k=1.0):
    """The actions' poses; k scales their rises and dips (texels) to the form's length."""
    # surface: nose first up to the air, the blow at the top, then rolling forward and down
    RISE = Pose(body=rot(12) + pos(0, 6 * k, 0), tail=rot(6), tail_fin=rot(4))
    BLOW = Pose(body=rot(8) + pos(0, 8 * k, 0), tail=rot(4), tail_fin=rot(2))
    ROLL = Pose(body=rot(-14) + pos(0, 5 * k, 0), head=rot(-3), tail=rot(-12), tail_fin=rot(-8))
    # breach: a dip for the run-up, a fast rise near upright, a twist at the top, a fall on the side
    DIP = Pose(body=rot(-10) + pos(0, -6 * k, 0), tail=rot(-8), tail_fin=rot(-10))
    LAUNCH = Pose(body=rot(62) + pos(0, 26 * k, 0), tail=rot(10), tail_fin=rot(18),
                  fin_right=rot(0, 0, 25), fin_left=rot(0, 0, -25))
    APEX = Pose(body=rot(55, 0, 35) + pos(0, 40 * k, 0), tail=rot(4), tail_fin=rot(6),
                fin_right=rot(0, 0, 35), fin_left=rot(0, 0, -35))
    FALL = Pose(body=rot(12, 0, 85) + pos(0, 10 * k, 0), tail=rot(-6), tail_fin=rot(-10),
                fin_right=rot(0, 0, 20), fin_left=rot(0, 0, -20))
    SPLASH = Pose(body=rot(0, 0, 95) + pos(0, -4 * k, 0), tail=rot(-4), tail_fin=rot(-12))
    # spyhop: upright, head and pectorals out, sinking back
    UPRIGHT = Pose(body=rot(78) + pos(0, 22 * k, 0), head=rot(-4), tail=rot(6), tail_fin=rot(10),
                   fin_right=rot(0, 0, 20), fin_left=rot(0, 0, -20))
    # tail_slap: the front dips, tail stock and fluke rise out, then slap down flat
    LIFT = Pose(body=rot(-12) + pos(0, -2 * k, 0), tail=rot(-32), tail_fin=rot(-14))
    SLAP = Pose(body=rot(-6), tail=rot(12), tail_fin=rot(10))
    # attack: drawn back a little, then the burst with the jaw open, the snap at the hit
    GATHER = Pose(body=rot(4), head=rot(4), tail=rot(-8))
    STRIKE = Pose(body=rot(-4, 4, 0), head=rot(-4, 3, 0), jaw=rot(-22), tail=rot(9))   # the fluke rides on the tail: swim keeps it
    return {"rise": RISE, "blow": BLOW, "roll": ROLL, "dip": DIP, "launch": LAUNCH, "apex": APEX,
             "fall": FALL, "splash": SPLASH, "upright": UPRIGHT, "lift": LIFT, "slap": SLAP,
             "gather": GATHER, "strike": STRIKE}


POSES = poses()



def swim(mob):
    """The dolphin kick: a wave in pitch from the body to the fluke, one beat per BEAT seconds; the
    pectorals held out a little flatter for steering, the head a hair against the tail."""
    anim = mob.animation("swim", BEAT, "loop")
    for part, (amount, lag) in WAVE.items():
        curve(anim, part, "rotation", x=wave(amount, BEAT, -lag))
    curve(anim, "head", "rotation", x=wave(0.8, BEAT, 0.5))
    curve(anim, "fin_right", "rotation", z=8 + wave(2, BEAT, -0.1))
    curve(anim, "fin_left", "rotation", z=-8 - wave(2, BEAT, -0.1))


def breathe(mob):
    """Breath held under water: the body swells about 1 % and settles, over 6 s."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.005 + wave(0.005, 6.0), y=1.0015 + wave(0.0015, 6.0))


def sway(mob):
    """Holding its place: the pectorals scull slowly out of phase, the fluke drifts up and down."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "fin_right", "rotation", y=wave(6, 4.0), z=wave(4, 4.0, 0.25))
    curve(anim, "fin_left", "rotation", y=-wave(6, 4.0, 0.5), z=-wave(4, 4.0, 0.75))
    curve(anim, "tail_fin", "rotation", x=wave(3, 8.0) + wave(1, 2.0, 0.3))


def fin_flick(mob):
    """A gesture: one pectoral lifts 25 degrees and back, with a small rebound."""
    for side, sign in (("right", 1), ("left", -1)):
        anim = mob.animation(f"fin_flick_{side}", 0.8, "once")
        curve(anim, f"fin_{side}", "rotation", z=twitch(0.05, 25 * sign, length=0.7))


def surface(mob, P=POSES):
    """Up nose first, the blow at the top, then rolling forward and down, the tail last."""
    t = Timeline(mob.animation("surface", 3.5, "once"))
    t.at(0, REST).at(0.8, P["rise"], lag={"tail": 0.1, "tail_fin": 0.15})
    t.at(1.3, P["blow"], lag={})
    t.at(2.3, P["roll"], lag={"tail": 0.15, "tail_fin": 0.25})
    t.at(3.2, REST, lag={"tail": 0.1, "tail_fin": 0.2})
    return t.write()


def breach(mob, P=POSES):
    """A dip, a fast rise near upright out of the water, a twist at the top, and the fall on the
    side; under water again it rolls back upright. The air time fits a 40-texel rise at about 1.2
    times real gravity."""
    t = Timeline(mob.animation("breach", 3.6, "once"))
    t.at(0, REST).at(0.4, P["dip"], lag={"tail_fin": 0.08})
    t.at(0.85, P["launch"], ease="in", lag={"tail": 0.05, "tail_fin": 0.1})
    t.at(1.3, P["apex"], ease="out", lag={})
    t.at(1.85, P["fall"], ease="in", lag={"tail_fin": 0.08})
    t.at(2.1, P["splash"], ease="out", lag={})
    t.at(3.5, REST, lag={"tail": 0.1, "tail_fin": 0.1})
    return t.write()


def spyhop(mob, P=POSES):
    """Rises upright with the head out, looks round slowly (the loop section), sinks back."""
    t = Timeline(mob.animation("spyhop", 6.6, "once"), tolerance={"rotation": 0.1, "position": 0.01})   # tight: the loop section must close
    t.at(0, REST).at(1.4, P["upright"], lag={"tail_fin": 0.2})
    t.hold(until=5.0, lag={})
    t.at(6.3, REST, lag={"tail_fin": 0.2})
    # looking round: the head turns about the long axis, now upright, one way and the other
    t.add("head", "rotation", z=between(wave(14, 3.2), 1.4, 5.0, fade=0.2))
    t.add("fin_right", "rotation", z=between(wave(5, 1.6, 0.25), 1.4, 5.0, fade=0.2))
    t.add("fin_left", "rotation", z=between(-wave(5, 1.6, 0.25), 1.4, 5.0, fade=0.2))
    return t.write()


def tail_slap(mob, P=POSES):
    """The front dips while tail stock and fluke rise out, then they slap down flat; settle."""
    t = Timeline(mob.animation("tail_slap", 2.2, "once"))
    t.at(0, REST).at(0.8, P["lift"], lag={"tail_fin": 0.12})
    t.at(1.05, P["slap"], ease="in", lag={"tail_fin": 0.04})
    t.at(2.1, REST, ease="settle", amount=0.1, lag={"tail_fin": 0.1})
    return t.write()


def attack(mob, P=POSES):
    """A short gather, one hard beat forward with the jaw open, the snap at the hit, recover."""
    t = Timeline(mob.animation("attack", 1.4, "once"))
    t.at(0, REST).at(0.25, P["gather"])
    t.at(0.5, P["strike"], ease="in")
    t.at(0.62, P["strike"] | Pose(jaw=rot(0)), ease="in", lag={})
    t.at(1.3, REST, lag={"tail": 0.08})
    return t.write()


def build(form=None):
    m = layout(form)
    w, h, l, z0, b = m["w"], m["h"], m["l"], m["z0"], BELLY
    mob = Model("orca")
    body = mob.add(Part("body", pivot=(0, b + h // 2, z0 + l // 2)))
    body.add(Box("trunk", (w, h, l))).at((-w // 2, b, z0))

    base_h, base_l, tip_h, tip_l, lean = m["dorsal"]
    fz = z0 + l * 33 // 40         # the dorsal's back edge, just behind the middle of the body
    dorsal = body.add(Part("fin_top", pivot=(0, b + h, fz - base_l // 2), rotation=(lean, 0, 0)))
    dorsal.add(Box("fin_top", (2, base_h, base_l))).at((-1, b + h - 1, fz - base_l))
    if tip_h:   # the female's and calf's curved fin: a tip set back over the base's rear half
        dorsal.add(Box("fin_top_tip", (2, tip_h, tip_l))).at((-1, b + h - 1 + base_h, fz - tip_l))

    # pectorals: low on the side just behind the head, drooping out and swept back
    pl_w, pl_l = m["pec"]
    fin = body.add(Part("fin_right", pivot=(w // 2 - 2, b + m["pec_y"], z0 + 4), rotation=(0, -25, -40)))
    fin.add(Box("fin_right", (pl_w, 2, pl_l))).at((w // 2 - 2, b + m["pec_y"] - 1, z0 + 2))
    body.add(mirror(fin))

    sw, sh, sl = m["skull"]
    mw, mh, ml = m["melon"]
    sy, jh = b + m["skull_y"], m["jaw_h"]
    head = body.add(Part("head", pivot=(0, sy + sh // 2 - 1, z0)))
    head.add(Box("skull", (sw, sh, sl))).at((-sw // 2, sy, m["skull_z"]))   # 2 into the trunk
    head.add(Box("melon", (mw, mh, ml))).at((-mw // 2, sy + 3, m["melon_z"]))
    jaw = head.add(Part("jaw", pivot=(0, sy + 2, z0 - 2)))
    jaw_w = sw - 4
    jaw.add(Box("jaw", (jaw_w, jh, z0 - 1 - m["melon_z"]))).at((-jaw_w // 2, sy + 3 - jh, m["melon_z"]))

    tw, th, tl = m["stock"]
    pw, ph, pl = m["peduncle"]
    tail = body.add(Part("tail", pivot=(0, b + h // 2, z0 + l)))
    tail.add(Box("stock", (tw, th, tl))).at((-tw // 2, b + (h - th) // 2, m["stock_z"]))   # 2 into the trunk
    tail.add(Box("peduncle", (pw, ph, pl))).at((-pw // 2, b + (h - ph) // 2, m["ped_z"]))
    span, fl = m["fluke"]
    fluke = tail.add(Part("tail_fin", pivot=(0, b + h // 2, m["ped_end"] - 1)))
    fluke.add(Box("tail_fin", (span, 2, fl))).at((-span // 2, b + h // 2 - 1, m["ped_end"] - 2))

    name = "orca" if form is None else f"orca_{form}"
    mob.add_texture(name, texture.paint(mob, m, young=form == "young"))
    mob.add_texture(f"{name}_blink", texture.paint(mob, m, young=form == "young", blink=True))
    P = poses(m["length"] / 102)
    for make in (swim, breathe, sway, fin_flick):
        make(mob)
    for make in (surface, breach, spyhop, tail_slap, attack):
        make(mob, P)
    return mob
