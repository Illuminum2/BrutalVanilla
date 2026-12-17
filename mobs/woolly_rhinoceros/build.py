"""The woolly rhinoceros: the main model (the adult) and its forms, the old one and the calf.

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
    head            neck 14x11x11, skull 12x12x8, muzzle 10x7x3, throat fur 4x3x8 under the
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

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 18, 9, 24, -15, 1),
    ("hump", 12, 24, 27, -13, -3),        # the shoulder hump under its long fur
    ("rump", 18, 9, 22, 1, 16),
    ("belly_fur", 14, 6, 9, -10, 9),      # the fringe of long hair under the barrel
)

# The head, built straight along -z and tilted (nose down) about the neck pivot.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD = (
    ("neck", 14, 11, 22, -20, -9),            # its back inside the chest: the head lifts without a gap
    ("skull", 12, 10, 22, -28, -20),
    ("muzzle", 10, 12, 19, -31, -28),         # the broad square lip of a grazer
    ("throat_fur", 4, 8, 11, -24, -16),       # the long hair under the jaw, between the forelegs; ends short of them (joints, graze)
    ("rear_horn", 2, 22, 25, -27, -24),
)
# The front horn, base up: (name, width, y bottom, y top, z front, z back). Flat from side to
# side; the front edge straight along z -31, the back edge stepping forward.
HORN = (
    ("horn_1", 4, 19, 22, -31, -26),
    ("horn_2", 2, 22, 26, -31, -27),
    ("horn_3", 2, 26, 30, -31, -28),
    ("horn_4", 2, 30, 33, -31, -29),
)
# The old form's: 3 texels longer (36 against 33), its tip worn to 2 deep and its front edge worn
# flat in the texture.
OLD_HORN = (
    ("horn_1", 4, 19, 22, -31, -26),
    ("horn_2", 2, 22, 27, -31, -27),
    ("horn_3", 2, 27, 32, -31, -28),
    ("horn_4", 2, 32, 36, -31, -29),
)
# Per leg: the upper arm or thigh and the column below it (w x h x l), both centred on the pivot's z.
LEGS = {"front": ((7, 6, 8), (6, 8, 6)), "hind": ((7, 7, 10), (7, 8, 8))}

# The bull, as above; every measure a form may change is here.
ADULT = dict(
    body=BODY, body_pivot=(0, 16, 1), tilt=-32, neck=(0, 18, -13), head=HEAD,
    horn=HORN, horn_pivot=(0, 19, -29), horn_lean=-15,
    ear_pivot=(4, 22, -20), ear_at=(3, 22, -21),
    legs=LEGS, leg_y=11, leg_x=3, leg_z={"front": -8, "hind": 9},
    tail_pivot=(0, 21, 16), tail=((2, 5, 1), (-1, 16, 16)), tuft=((0, 2, 2), (0, 14, 16)),
    graze=-14,
    # How far each folded leg moves up (+) or down so its lowest point meets the ground (measure --pose):
    # (forelegs, hind legs) kneeling, lying and sitting.
    fold={"kneel": (-1.25, 0), "lying": (-0.3, 0.8), "sitting": (-0.35, 0.85)},
    chin=0,              # degrees more lift of the head lying down, so the chin rests on the ground
)
OLD = {**ADULT, "horn": OLD_HORN}

# The calf, as the frozen calf Sasha: the back 18 high (0.67 of the adult's hump top), the body 20
# long (0.65) and 12 wide, no hump; a larger head for the body (skull 10 wide, 9 high against the
# adult's 12, 12), longer legs for it (6 of the 18 show under the belly fur against 6 of 27), the
# front horn only a nub on the muzzle, no rear horn. Its legs are 9 long against 11, so its poses
# are the adult's at 9/11 (scaled()).
CALF = dict(
    body=(
        ("chest", 12, 8, 18, -10, 1),
        ("rump", 12, 8, 17, 1, 10),
        ("belly_fur", 10, 6, 8, -6, 6),
    ),
    body_pivot=(0, 13, 1), tilt=-24, neck=(0, 14, -8),
    head=(
        ("neck", 10, 9, 17, -14, -6),
        ("skull", 10, 8, 17, -20, -14),
        ("muzzle", 8, 10, 15, -22, -20),
        ("throat_fur", 4, 6, 8, -17, -12),
    ),
    horn=(("horn_1", 2, 15, 17, -22, -20),), horn_pivot=(0, 15, -21), horn_lean=0,
    ear_pivot=(4, 17, -15), ear_at=(3, 17, -16),
    legs={"front": ((5, 4, 6), (4, 6, 4)), "hind": ((5, 5, 7), (5, 6, 5))}, leg_y=9, leg_x=2,
    leg_z={"front": -6, "hind": 6},
    tail_pivot=(0, 16, 10), tail=((2, 4, 1), (-1, 12, 10)), tuft=((0, 2, 2), (0, 10, 10)),
    graze=-24,
    fold={"kneel": (-2.0, 0.04), "lying": (0.39, 1.52), "sitting": (1.52, 1.53)},
    chin=6,
)
FORMS = {None: ADULT, "old": OLD, "young": CALF}


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail)
# it swings the lower end forward; +z lifts the right side. Started from the white rhinoceros's,
# fitted to the lower head and the shorter legs. Written for the adult; poses(spec) fits them to a
# form: moves in texels at the form's leg length, the body turned about its own hind hips.
_EARS_FORWARD = Pose(ear_right=rot(-18, 0, 8), ear_left=rot(-18, 0, -8))
_EARS_BACK = Pose(ear_right=rot(35), ear_left=rot(35))


def poses(spec):
    k = spec["leg_y"] / ADULT["leg_y"]
    hips = (0, spec["leg_y"], spec["leg_z"]["hind"])
    drop = min(b[2] for b in spec["body"])            # the belly fur's underside comes down onto the ground
    # Grazing: the lips to the ground. The head reaches forward as it goes down, so the neck and
    # the throat fur stay clear of the forelegs while it sweeps (joints).
    grazing = Pose(head=rot(spec["graze"]) + pos(0, -0.5 * k, -2 * k), ear_right=rot(10), ear_left=rot(10))
    # Alert: the head up, ears pricked, the tail up. No turn: the game turns the head to the noise.
    alert = Pose(head=rot(30), tail=rot(-90)) | _EARS_FORWARD
    # The threat: head low with the horn forward, ears back, the tail up; a forefoot stamps, small:
    # the low neck is just in front of the leg; what sinks, sinks inside the chest (joints).
    threat = Pose(head=rot(-8), tail=rot(-100)) | _EARS_BACK
    # Lying down: onto the knees, down on the belly; up again in front first.
    fold = spec["fold"]
    fore_knee = rot(-65) + pos(0, fold["kneel"][0], 0)
    hind_knee = rot(18) + pos(0, fold["kneel"][1], 0)
    lying = Pose(body=pos(0, -drop, 0), front_leg_right=rot(-82) + pos(0, fold["lying"][0], 0), front_leg_left=rot(-82) + pos(0, fold["lying"][0], 0),
                 hind_leg_right=rot(82) + pos(0, fold["lying"][1], 0), hind_leg_left=rot(82) + pos(0, fold["lying"][1], 0),
                 head=rot(21 + spec["chin"]), tail=rot(-15))
    return {
        "grazing": grazing,
        "alert": alert,
        "snort": alert | Pose(head=rot(21)),
        "threat": threat,
        "stamp": threat | Pose(front_leg_right=rot(18) + pos(0, 0.8 * k, 0)),
        # The horn hook: the head drops under the target, then hooks up hard.
        "dip": Pose(head=rot(-12), tail=rot(-100)) | _EARS_BACK,
        "hook": Pose(head=rot(34), tail=rot(-100), ear_right=rot(0), ear_left=rot(0)),
        "kneel": Pose(body=rot(-18, about=hips), hind_leg_right=hind_knee, hind_leg_left=hind_knee,
                      front_leg_right=fore_knee, front_leg_left=fore_knee, head=rot(46)),
        "lying": lying,
        "asleep": lying | Pose(head=rot(20 + spec["chin"])),            # the chin on the ground
        "sitting": Pose(body=rot(22, about=hips) + pos(0, -drop, 0), front_leg_right=rot(-22) + pos(0, fold["sitting"][0], 0),
                        front_leg_left=rot(-22) + pos(0, fold["sitting"][0], 0), hind_leg_right=rot(60) + pos(0, fold["sitting"][1], 0),
                        hind_leg_left=rot(60) + pos(0, fold["sitting"][1], 0), head=rot(5), tail=rot(-50)),   # up in front first
    }


# For preview --pose and measure --pose, which read POSES without building: the main model's,
# and the calf's as young_<name> (measure them with --model woolly_rhinoceros_young.bbmodel).
POSES = {**poses(ADULT), **{f"young_{name}": pose for name, pose in poses(CALF).items()}}
P = poses(ADULT)            # the model being built's, set by build()
FIT = {"k": 1.0}           # the model being built's leg length against the adult's


def leg(spec, end):
    """A leg on the right side: the upper arm or thigh bulging a texel out of the body with its
    top inside it, and a plain column to the ground."""
    z, x = spec["leg_z"][end], spec["leg_x"]
    part = Part(f"{end}_leg_right", pivot=(x + 2, spec["leg_y"], z))
    muscle = "upper_arm" if end == "front" else "thigh"
    upper, column = spec["legs"][end]
    part.add(Box(f"{muscle}_right", upper)).at((x, spec["leg_y"] + 1 - upper[1], z - upper[2] // 2))
    part.add(Box(f"{end}_shank_right", column)).at((x, 0, z - column[2] // 2))
    return part


def build(form=None):
    """The main model (the adult bull), or a form: "old" (a longer front horn, worn) or "young"
    (the calf: small, a larger head, longer legs for its size, no hump, a nub of a horn)."""
    spec = FORMS[form]
    mob = Model("woolly_rhinoceros")

    body = mob.add(Part("body", pivot=spec["body_pivot"]))
    for name, w, y0, y1, z0, z1 in spec["body"]:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=spec["neck"], rotation=(spec["tilt"], 0, 0)))
    for name, w, y0, y1, z0, z1 in spec["head"]:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    horn = head.add(Part("horn", pivot=spec["horn_pivot"], rotation=(spec["horn_lean"], 0, 0)))
    for name, w, y0, y1, z0, z1 in spec["horn"]:
        horn.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    # The rotation undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=spec["ear_pivot"], rotation=(10 - spec["tilt"], 0, -15)))
    ear.add(Box("ear_right", (2, 3, 2))).at(spec["ear_at"])
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(spec, end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=spec["tail_pivot"]))
    tail.add(Box("tail", spec["tail"][0])).at(spec["tail"][1])
    tail.add(Box("tail_tuft", spec["tuft"][0])).at(spec["tuft"][1])

    P.clear()
    P.update(poses(spec))
    FIT["k"] = spec["leg_y"] / ADULT["leg_y"]
    for animate in (walk, trot, run, charge, breathe, sway, gestures, graze, alert, warn, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Lateral sequence, a heavy animal's long stance (behaviour.md, Gait): (touchdown, duty).
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}


def walk(mob):
    """Slow and heavy: the body rolls and dips under the planted legs, the low head nods late
    after each front footfall, ears and tail follow later."""
    anim = mob.animation("walk", 1.2, "loop")
    gait.walk(mob, anim, GAIT, swing=15, body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3 * FIT["k"], surge=0.3 * FIT["k"]))
    curve(anim, "head", "rotation", x=wave(3.5, 0.6, -0.12), y=wave(2, 1.2, -0.05))
    curve(anim, "tail", "rotation", x=wave(2, 0.6, -0.25) - 4, z=wave(6, 1.2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(5, 0.6, -0.3))


def trot(mob):
    """Hurrying: diagonal pairs, the head steadier and a little up, the tail up."""
    anim = mob.animation("trot", 0.8, "loop")
    gait.walk(mob, anim, gait.TROT, swing=17, body=gait.body_motion(heave=0.4 * FIT["k"], pitch=0.5))
    curve(anim, "head", "rotation", x=4 + wave(2, 0.4, -0.1))
    curve(anim, "tail", "rotation", x=-85 + wave(5, 0.4, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(5, 0.4, -0.25))


# A gallop: the hind feet close together, then the fore feet; like every gait here it begins with
# the left hind foot. The order is from memory (living rhinos), not footage.
GALLOP = {"hind_left": (0.0, 0.35), "hind_right": (0.12, 0.35), "fore_left": (0.48, 0.35), "fore_right": (0.6, 0.35)}
RUN_GALLOP = {leg: (down, 0.28) for leg, (down, _) in GALLOP.items()}   # the run's feet are down more briefly
RUN = 0.32   # seconds a gallop stride: with swing 26, near the plan's 7.3 blocks/s (#253)
CHARGE = 0.5


def run(mob):
    """The gallop for chasing and fleeing: the body rocks, the head rises and falls with the
    stride, ears back, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, RUN_GALLOP, swing=26, body=gait.body_motion(heave=0.25 * FIT["k"], pitch=0.6))
    curve(anim, "head", "rotation", x=2 + wave(6, RUN / 2, 0.5))
    curve(anim, "tail", "rotation", x=-95 + wave(6, RUN / 2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=28 + wave(4, RUN / 2, -0.15))


def charge(mob):
    """The rush at a threat (the contributor's choice over the run): the same gallop, driving a
    little faster and rocking less, the head held fixed and low so the horn points level and
    forward, the ears flat, the tail up. warn comes before it, attack after."""
    anim = mob.animation("charge", CHARGE, "loop")
    gait.walk(mob, anim, GALLOP, swing=21, body=gait.body_motion(heave=0.2 * FIT["k"], pitch=0.3))
    curve(anim, "head", "rotation", x=-10 + wave(1, CHARGE / 2, 0.5))
    curve(anim, "tail", "rotation", x=-100 + wave(4, CHARGE / 2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=50 + wave(2, CHARGE / 2, -0.15))


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the barrel
    widens and settles, one breath in 2.5 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob):
    """At ease: the low head drifts slowly a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))


def gestures(mob):
    """Short one-shots of one part, from rest to rest; the game plays them at random on top of
    whatever the mob does, unless an action claims the part."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 15), z=twitch(0.05, 10 * out))   # back and out
    anim = mob.animation("tail_swish", 1.5, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.7) + twitch(0.85, -18, length=0.6))


GRAZE_IN, SWEEP, CROP = 1.2, 1.6, 3.2      # the loop section: two sweeps (0.8 s each), then four cropping nods
HOLD_AT = GRAZE_IN + 0.2                   # the loop starts once the ears' lag has arrived


def graze(mob):
    """Lips to the ground; the snow sweep: the head swings left and right twice along the ground,
    the horn clearing the snow; then it crops with slow nods (the loop section: sweep and crop);
    up again. Only the head and the ears move, so it plays over the walk."""
    hold_end = HOLD_AT + SWEEP + CROP
    anim = mob.animation("graze", hold_end + 1.4, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(GRAZE_IN, P["grazing"], ease="in_out", lag=late)
    t.hold(until=hold_end, lag={})
    t.at(hold_end + 1.1, REST, ease="in_out", lag=late)
    sweep = (HOLD_AT, HOLD_AT + SWEEP)
    crop = (HOLD_AT + SWEEP, hold_end)
    t.add("head", "rotation", y=between(wave(9, 0.8), *sweep, fade=0.15),
          z=between(wave(2, 0.8, 0.05), *sweep, fade=0.15),               # the head rolls a little into each sweep
          x=between(1.5 + wave(1.5, 0.8), *crop, fade=0.15))
    t.write()


def alert(mob):
    """The head comes up, ears forward, tail up; two snorts, then still (the loop section: it
    listens for as long as the game holds it) and relaxing."""
    anim = mob.animation("alert", 3.95, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "ear_right": -0.05, "ear_left": 0.0}
    t.at(0, REST).at(0.5, P["alert"], ease="overshoot", amount=0.06, lag=late)
    t.at(0.9, P["alert"]).at(1.0, P["snort"]).at(1.2, P["alert"])
    t.at(1.6, P["alert"]).at(1.7, P["snort"]).at(1.9, P["alert"])
    t.hold(until=3.05, lag={})
    t.at(3.75, REST, ease="in_out", lag={"tail": 0.15})
    t.write()


def warn(mob):
    """The threat before a charge: head low, ears back, the tail up, a snort (the way in); the
    right forefoot stamps twice and it snorts (the loop section: two such rounds); back to rest.
    The rush is the charge, the hit the attack."""
    anim = mob.animation("warn", 4.45, "once")
    t = Timeline(anim, tolerance={"position": 0.01})
    late = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.05}
    t.at(0, REST).at(0.5, P["threat"], ease="in_out", lag=late)
    t.hold(until=0.95, lag={})
    snorts = [0.55]
    for start in (0.95, 2.3):                                        # a round: stamp, stamp, snort
        t.at(start + 0.3, P["stamp"]).at(start + 0.45, P["threat"], ease="in")
        t.at(start + 0.75, P["stamp"]).at(start + 0.9, P["threat"], ease="in")
        t.hold(until=start + 1.35, lag={})
        snorts.append(start + 0.95)
    t.at(4.25, REST, ease="in_out", lag=late)
    for snort in snorts:
        t.add("head", "rotation", x=twitch(snort, 9, length=0.35))
    t.write()


# Fast, rough motion needs no half-degree fit: fewer keys, a quicker build.
LOOSE = {"rotation": 1.5, "position": 0.12}


def attack(mob):
    """The horn hook: the head drops under the target and hooks up hard. Head, ears and tail
    only, so it plays over standing and every gait, the charge too."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.28, P["dip"], ease="out")
    t.at(0.48, P["hook"], ease="overshoot", amount=0.1)                   # the hit lands here (the card's mark)
    t.hold(until=0.62, lag={})
    t.at(1.05, REST, ease="in_out", lag={"tail": 0.1})
    t.write()


LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
CLOSE = {"rotation": 0.15, "position": 0.01}      # loop sections close within check's 0.2 degree and 0.02 texel
ASLEEP_AT, WAKING_AT = 2.9, 10.9                  # the loop section: two breaths of 4 s, once everything lies


def sleep(mob):
    """Onto its knees, down on the belly, the chin to the ground (the way in); asleep with slow
    breathing and an ear flick (the loop section); then unhurried: the head lifts and looks
    round, up in front first, then the rump (the card's hurry stretch), a pause, and a shake of
    the head with the ears flapping."""
    anim = mob.animation("sleep", WAKING_AT + 8.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.4, P["kneel"], ease="in_out", lag=LATE)
    t.at(2.66, P["asleep"], ease="in", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 1.0, P["lying"] | Pose(head=rot(28)), ease="in_out")
    t.hold(until=WAKING_AT + 2.4, lag={})
    t.at(WAKING_AT + 4.0, P["sitting"], ease="in_out", lag=LATE)
    t.at(WAKING_AT + 5.8, REST, ease="out", lag=LATE)
    t.hold(until=WAKING_AT + 8.0, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 4), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s),
          y=between(wave(14, 1.4, -WAKING_AT / 1.4), WAKING_AT + 1.0, WAKING_AT + 2.4))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 5.2, -16))
    for part, amount, delay in (("head", 11, 0.0), ("ear_right", 24, 0.08), ("ear_left", 24, 0.08)):
        t.add(part, "rotation", z=between(wave(amount, 0.28, -(WAKING_AT + delay) / 0.28), WAKING_AT + 6.5, WAKING_AT + 7.6, fade=0.3))
    t.write()
