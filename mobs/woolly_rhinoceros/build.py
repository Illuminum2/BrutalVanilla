"""The woolly rhinoceros: the main model (the adult) and its forms, the old one and the calf.

Size: real head and body 3.2-3.6 m, shoulder height 1.45-2.0 m with the hump's fur, about the
white rhino's (3.4-4.0 m, 1.5-1.8 m), a little shorter. Our white rhino is 0.82 of its real
length (head and body 49 texels), so this one is about 45 texels without the horn, 28-29 high at
the hump. Built: 44.8 texels (2.8 blocks) from the lips to the rump, 26 high; with the horn
3.54 x 1.69 x 1.25 blocks overall (card 3.4 x 1.8 x 1.2).

Approach: blocky, one build with the white rhinoceros (mobs/white_rhinoceros/build.py): two boxes for
the body, one for each leg, the head built straight and tilted nose-down, lower than the white
rhino's. What this one has of its own is the hump, one box over the shoulders, and the longer horn.
The fur, the fringe along the belly too, is painted.

Part list (texels, w x h x l):
  body              chest 18x16x16, rump 18x14x15, the hump 16x3x10 over the shoulders (BODY)
    head            neck 14x11x10, skull 12x12x8, muzzle 10x7x3 (HEAD), rear_horn 2x3x3
      horn          the long front horn, flat from side to side: 3 boxes, each thinner than the one
                    below it and bent back on it (HORN)
      ear_right/left  2x3x1, small; the fur on it is painted
    front_leg_right/left, hind_leg_right/left   7x11x8 each, 4 of it inside the body
    tail            2x7x2 and a tuft 2x3x2, leaning back off the rump (TAIL_LEAN)
  18 boxes (white rhinoceros 16).

Proportion sheet (body 31 long, z -15..16):
  body 16 deep (y 7..23) at the chest, the rump to 21; 18 wide
  hump 26 high; legs 7 showing under the belly = 0.26 of the height
  head held lower than the white rhino's, tilt -32
  head / body length 0.74 with the neck (white rhino 0.72; vanilla cow 0.33)

Signature features: the long front horn sweeping forward off the low head, the high furred
shoulder hump falling to a lower rump, the shaggy fringe under the belly on short legs.

Face (head-local, before the tilt). Front of the muzzle, x -5..5, top row first (N nostril,
H the horn's base):
  . . . H H H H . . .   y 21..23   the front horn's base on the muzzle's top
  . . . . . . . . . .   y 18..20
  N N . . . . . . N N   y 17..18   nostrils at the lips' outer corners
  . . . . . . . . . .   y 16
  - - - - - - - - - -   y 15       the mouth line
  . . . . . . . . . .   y 14       the lower lip
Side: the eye on the skull's side near its front (z -29..-27, y 19..21), small and deep in fur.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 18, 7, 23, -15, 1),
    ("rump", 18, 7, 21, 1, 16),
    ("hump", 16, 23, 26, -15, -5),
)

# The head, built straight along -z and tilted (nose down) about the neck pivot, which lies
# well inside the chest, so that the head, lifted for swimming, holds the lips clear of the water.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD = (
    ("neck", 14, 13, 24, -20, -10),           # its back inside the chest: the head lifts without a gap
    ("skull", 12, 12, 24, -28, -20),
    ("muzzle", 10, 14, 21, -31, -28),         # the broad square lip of a grazer
)
REAR_HORN = ((2, 3, 3), (-1, 24, -27))        # its size and place, head-local; a part of its own, as it is no muzzle
# The front horn, base up: (w x h x l) of each box, 2 wide and flat; each stands on the one below,
# bent back by HORN_BEND, so the horn sweeps up from the low head in one curve.
HORN = ((4, 4, 5), (2, 9, 4), (2, 6, 2))
OLD_HORN = ((4, 4, 5), (2, 10, 4), (2, 8, 2))        # the old form's: 3 longer
HORN_BEND = 12

# The bull, as above; every measure a form may change is here.
ADULT = dict(
    body=BODY, body_pivot=(0, 16, 1), tilt=-32, neck=(0, 19, -10), head=HEAD, rear_horn=REAR_HORN,
    horn=HORN, horn_pivot=(0, 20, -29), horn_lean=-18,
    ear_pivot=(4, 24, -20), ear_at=(3, 24, -21),
    leg=(7, 11, 8), leg_x=1, leg_z={"front": -8, "hind": 9},       # one box a leg; its height is the hip's
    tail_pivot=(0, 20, 15), tail=((2, 7, 2), (-1, 13, 15)), tuft=((2, 3, 2), (-1, 10, 15)),
    graze=-13, reach=1.2,   # grazing: the head's turn and how far it moves forward
    chin=18,                # the head's lift lying down, so the chin rests on the ground
)
OLD = {**ADULT, "horn": OLD_HORN}

# The calf, as the frozen calf Sasha: the back 18 high (0.67 of the adult's hump top), the body 20
# long (0.65) and 12 wide, no hump; a larger head for the body (skull 10 wide, 9 high against the
# adult's 12, 12), longer legs for it, the front horn only a nub on the muzzle, no rear horn. Its
# legs are 9 long against 11, so its poses are the adult's at 9/11.
CALF = dict(
    body=(
        ("chest", 12, 6, 18, -10, 1),
        ("rump", 12, 6, 17, 1, 10),
    ),
    body_pivot=(0, 13, 1), tilt=-24, neck=(0, 14, -8),
    head=(
        ("neck", 10, 9, 17, -14, -5),
        ("skull", 10, 8, 17, -20, -14),
        ("muzzle", 8, 10, 15, -22, -20),
    ),
    rear_horn=None, horn=((2, 2, 2),), horn_pivot=(0, 15, -21), horn_lean=0,
    ear_pivot=(4, 17, -15), ear_at=(3, 17, -16),
    leg=(4, 9, 6), leg_x=1, leg_z={"front": -6, "hind": 6},
    tail_pivot=(0, 16, 9), tail=((2, 5, 2), (-1, 11, 9)), tuft=((2, 2, 2), (-1, 9, 9)),
    graze=-24, reach=1.7, chin=26,
)
FORMS = {None: ADULT, "old": OLD, "young": CALF}
TAIL_LEAN = -14              # degrees the hanging tail stands back, so that it is clear of the rump


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail)
# it swings the lower end forward; +z lifts the right side. Started from the white rhinoceros's,
# fitted to the lower head and the shorter legs. Written for the adult; poses(spec) fits them to a
# form: moves in texels at the form's leg length, the body turned about its own hind hips.
_EARS_FORWARD = Pose(ear_right=rot(-18, 0, 8), ear_left=rot(-18, 0, -8))
_EARS_BACK = Pose(ear_right=rot(35), ear_left=rot(35))


def folded(spec, angle, hip, out=0, lean=0):
    """A leg turned to `angle` from upright (`lean` of it is the body's) that lies on the ground: moved up
    or down so its lowest corner is there, with its hip `hip` above the ground, and `out` to the side."""
    a, (_, long, deep) = np.radians(abs(angle)), spec["leg"]
    return rot(angle - lean) + pos(out, long * np.cos(a) + deep / 2 * np.sin(a) - hip, 0)


def poses(spec):
    hip = spec["leg"][1]
    k = hip / ADULT["leg"][1]
    hips = (0, hip, spec["leg_z"]["hind"])
    apart = spec["leg_z"]["hind"] - spec["leg_z"]["front"]
    belly = min(b[2] for b in spec["body"])
    # Grazing: the lips to the ground. The head reaches forward as it goes down, so the neck
    # stays clear of the forelegs while it sweeps (joints).
    grazing = Pose(head=rot(spec["graze"]) + pos(0, -0.5 * k, -spec["reach"]), ear_right=rot(10), ear_left=rot(10))
    # Alert: the head up, ears pricked, the tail up. No turn: the game turns the head to the noise.
    alert = Pose(head=rot(30), tail=rot(-76)) | _EARS_FORWARD
    # The threat: head low with the horn forward, ears back, the tail up; a forefoot stamps, small:
    # the low neck is just in front of the leg; what sinks, sinks inside the chest (joints).
    threat = Pose(head=rot(-8), tail=rot(-86)) | _EARS_BACK
    # Lying down: onto the knees, down on the belly; up again in front first. The forelegs fold wholly
    # under the chest, the hind legs lie forward beside the flanks.
    knee = folded(spec, -85, hip - apart * np.sin(np.radians(18)), lean=-18)
    haunch = folded(spec, 90, hip - belly, out=2)
    tucked = folded(spec, -90, hip - belly)
    lying = Pose(body=pos(0, -belly, 0), front_leg_right=tucked, front_leg_left=tucked,
                 hind_leg_right=haunch, hind_leg_left=haunch.mirrored(), head=rot(spec["chin"] + 1), tail=rot(-6))
    rise = (max(b[5] for b in spec["body"]) - hips[2]) * np.sin(np.radians(22))     # sitting up tips the rump's end down
    up = folded(spec, 0, hip - belly + rise + apart * np.sin(np.radians(22)), lean=22)
    seat = folded(spec, 82, hip - belly + rise, out=2, lean=22)
    return {
        "grazing": grazing,
        "alert": alert,
        "snort": alert | Pose(head=rot(21)),
        "threat": threat,
        "stamp": threat | Pose(front_leg_right=rot(18) + pos(0, 0.8 * k, 0)),
        # The horn hook: the head drops under the target, then hooks up hard.
        "dip": Pose(head=rot(-12), tail=rot(-86)) | _EARS_BACK,
        "hook": Pose(head=rot(34), tail=rot(-86), ear_right=rot(0), ear_left=rot(0)),
        "kneel": Pose(body=rot(-18, about=hips), hind_leg_right=rot(18), hind_leg_left=rot(18),
                      front_leg_right=knee, front_leg_left=knee, head=rot(46)),
        "lying": lying,
        "asleep": lying | Pose(head=rot(spec["chin"])),            # the chin on the ground
        "sitting": Pose(body=rot(22, about=hips) + pos(0, rise - belly, 0), front_leg_right=up, front_leg_left=up,
                        hind_leg_right=seat, hind_leg_left=seat.mirrored(), head=rot(5), tail=rot(-50)),   # up in front first
    }


# For preview --pose and measure --pose, which read POSES without building: the main model's,
# and the calf's as young_<name> (measure them with --model woolly_rhinoceros_young.bbmodel).
POSES = {**poses(ADULT), **{f"young_{name}": pose for name, pose in poses(CALF).items()}}
P = poses(ADULT)            # the model being built's, set by build()
FIT = {"k": 1.0}           # the model being built's leg length against the adult's


def leg(spec, end):
    """A leg on the right side: one box, a texel inside the body's side, its top well inside the body."""
    z, x, (_, long, deep) = spec["leg_z"][end], spec["leg_x"], spec["leg"]
    part = Part(f"{end}_leg_right", pivot=(x + spec["leg"][0] // 2, long, z))
    part.add(Box(f"{end}_leg_right", spec["leg"])).at((x, 0, z - deep // 2))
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
    if spec["rear_horn"]:
        size, at = spec["rear_horn"]
        rear = head.add(Part("rear_horn", pivot=(0, at[1], at[2] + 2)))
        rear.add(Box("rear_horn", size)).at(at)

    under, (x, y, z), turn = head, spec["horn_pivot"], spec["horn_lean"]
    for i, (w, h, l) in enumerate(spec["horn"]):
        under = under.add(Part("horn" if i == 0 else f"horn_bend_{i}", pivot=(0, y, z), rotation=(turn, 0, 0)))
        under.add(Box(f"horn_{i + 1}", (w, h, l))).at((-w // 2, y, z - l // 2))
        y, turn = y + h - 1, HORN_BEND            # a row inside the one below: no gap at the bend

    # The rotation undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=spec["ear_pivot"], rotation=(10 - spec["tilt"], 0, -15)))
    ear.add(Box("ear_right", (2, 3, 1))).at(spec["ear_at"])
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(spec, end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=spec["tail_pivot"], rotation=(TAIL_LEAN, 0, 0)))
    tail.add(Box("tail", spec["tail"][0])).at(spec["tail"][1])
    tail.add(Box("tail_tuft", spec["tuft"][0])).at(spec["tuft"][1])

    P.clear()
    P.update(poses(spec))
    FIT["k"] = spec["leg"][1] / ADULT["leg"][1]
    for animate in (walk, trot, run, charge, breathe, sway, gestures, graze, alert, warn, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Lateral sequence, a heavy animal's long stance (behaviour.md, Gait): (touchdown, duty).
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}


def walk(mob):
    """Slow and heavy: the body rolls and dips under the planted legs, the low head nods and swings
    once a stride, ears and tail follow late."""
    anim = mob.animation("walk", 1.2, "loop")
    gait.walk(mob, anim, GAIT, swing=15, body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3 * FIT["k"], surge=0.3 * FIT["k"]))
    curve(anim, "head", "rotation", x=wave(2, 1.2, -0.12), y=wave(2, 1.2, -0.05))
    curve(anim, "tail", "rotation", x=-4, z=wave(6, 1.2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 1.2, -0.3))


def trot(mob):
    """Hurrying: diagonal pairs, the head steadier and a little up, the tail up."""
    anim = mob.animation("trot", 0.8, "loop")
    gait.walk(mob, anim, gait.TROT, swing=17, body=gait.body_motion(heave=0.4 * FIT["k"], pitch=0.5))
    curve(anim, "head", "rotation", x=4 + wave(1.5, 0.8, -0.1))
    curve(anim, "tail", "rotation", x=-71 + wave(5, 0.8, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.8, -0.25))


# A gallop: the hind feet close together, then the fore feet; like every gait here it begins with
# the left hind foot. The order is from memory (living rhinos), not footage.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.12, 0.28), "fore_left": (0.48, 0.28), "fore_right": (0.6, 0.28)}
RUN = 0.4    # seconds a gallop stride: with swing 34, near the plan's 7.3 blocks/s


def run(mob):
    """The gallop for chasing and fleeing: the neck holds the heavy head against the
    body's heave, with one small nod a stride; ears back, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.2 * FIT["k"], pitch=0.3))
    curve(anim, "head", "rotation", x=2 + wave(1.5, RUN, -0.05))
    curve(anim, "tail", "rotation", x=-81 + wave(5, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=28 + wave(3, RUN, -0.15))


def charge(mob):
    """The rush at a threat (the contributor's choice over the run): the run's gallop at the
    same ground speed, rocking less, the head held fixed and low so the horn points level and
    forward, the ears flat, the tail up. warn comes before it, attack after."""
    anim = mob.animation("charge", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.15 * FIT["k"], pitch=0.2))
    curve(anim, "head", "rotation", x=-10 + wave(1, RUN, -0.05))
    curve(anim, "tail", "rotation", x=-86 + wave(4, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=50 + wave(2, RUN, -0.15))


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the barrel
    widens and settles, one breath in 2.5 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 2.5, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob):
    """At ease: the low head drifts slowly a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(6, 8.0))


def gestures(mob):
    """Short one-shots of one part, from rest to rest; the game plays them at random on top of
    whatever the mob does, unless an action claims the part."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 15), z=twitch(0.05, 10 * out))   # back and out
    anim = mob.animation("tail_swish", 1.0, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.9))


GRAZE_IN, SWEEP, CROP = 1.2, 1.6, 0.8      # the loop section: one sweep, then one cropping nod
HOLD_AT = GRAZE_IN + 0.2                   # the loop starts once the ears' lag has arrived


def graze(mob):
    """Lips to the ground; the snow sweep: the head swings left and right along the ground,
    the horn clearing the snow; then it crops with a slow nod (the loop section: sweep and crop);
    up again. Only the head and the ears move, so it plays over the walk."""
    hold_end = HOLD_AT + SWEEP + CROP
    anim = mob.animation("graze", hold_end + 1.5, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(GRAZE_IN, P["grazing"], ease="in_out", lag=late)
    t.hold(until=hold_end, lag={})
    t.at(hold_end + 1.1, REST, ease="in_out", lag=late)
    sweep = (HOLD_AT, HOLD_AT + SWEEP)
    crop = (HOLD_AT + SWEEP, hold_end)
    t.add("head", "rotation", y=between(wave(9, 1.6), *sweep, fade=0.15),
          z=between(wave(2, 1.6, 0.05), *sweep, fade=0.15),               # the head rolls a little into each sweep
          x=between(1.5 + wave(1.5, 0.8), *crop, fade=0.15))
    t.write()


def alert(mob):
    """The head comes up, ears forward, tail up; a snort, then still (the loop section: it
    listens for as long as the game holds it) and relaxing."""
    anim = mob.animation("alert", 3.25, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "ear_right": -0.05, "ear_left": 0.0}
    t.at(0, REST).at(0.5, P["alert"], ease="overshoot", amount=0.06, lag=late)
    t.at(0.9, P["alert"]).at(1.0, P["snort"]).at(1.2, P["alert"])
    t.hold(until=2.35, lag={})
    t.at(3.05, REST, ease="in_out", lag={"tail": 0.15})
    t.write()


def warn(mob):
    """The threat before a charge: head low, ears back, the tail up, a snort (the way in); the
    right forefoot stamps and it snorts (the loop section); back to rest.
    The rush is the charge, the hit the attack."""
    anim = mob.animation("warn", 2.85, "once")
    t = Timeline(anim, tolerance={"position": 0.01})
    late = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.05}
    t.at(0, REST).at(0.5, P["threat"], ease="in_out", lag=late)
    t.hold(until=0.95, lag={})
    t.at(1.25, P["stamp"]).at(1.4, P["threat"], ease="in")
    t.hold(until=2.05, lag={})
    t.at(2.65, REST, ease="in_out", lag=late)
    for snort in (0.55, 1.5):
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
