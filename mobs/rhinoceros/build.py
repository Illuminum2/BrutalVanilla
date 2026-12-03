"""The white rhinoceros: the main model, and its old form.

Size: card 3.2 x 1.7 x 1.2 blocks -> about 51 long, 27 high, 19 wide texels.

Approach: the outline of refs/walk.jpg, read on a texel grid. The body is horizontal bands;
each band is a row of boxes that only touch, so nothing overlaps inside and the width swells
and narrows along the animal: neck, shoulders, the hanging barrel (the widest part), haunches,
rump. The head is built straight and rests tilted nose-down, as the animal carries it.
Notes 3 and 4: the first blockout was too plain, 129 boxes were too many; this is the middle.

Part list:
  body              8 bands (BODY), y 7..27, z -16..18, up to 20 wide
    head            neck, skin fold, cheeks, forehead, crown, jaw, square lips, rear horn (HEAD)
      horn          the long front horn, curving up (HORN; OLD_HORN on the old form)
      ear_right/left  a tube and its tip; the opening is painted
    front_leg_right/left  upper arm, shank, round foot, toes
    hind_leg_right/left   thigh, shank, round foot, toes
    tail            tail and tuft plane

Proportion sheet (body 34 long, z -16..18):
  body 20 deep, 20 wide at the barrel, 18 at the shoulders and haunches, 12 at neck and rump
  hump and rump 27 high, the dip between them 25; legs 7 showing under the belly = 0.26
  head 0.67 of the body's length with the neck; vanilla cow 0.33: the rhino's long head

Signature features: the long low head with two horns, the barrel body with the shoulder hump
on short pillar legs, the tube ears.

Face (head-local, before the tilt). Front of the lips, x -5..5, top row first (N nostril):
  . . . H H H H . . .   y 21       the front horn's base
    . . . . . . . .     y 19..20
  . . . . . . . . . .   y 18
  N N . . . . . . N N   y 16..17   nostrils at the lips' outer corners
  . . . . . . . . . .   y 14..15
    . . . . . . . .     y 13       the lower lip, 8 wide
Side: the eye on the cheek's front part (x 5), z -27, y 18, below the rear horn.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Bands from the belly up: (name, y bottom, y top, ((half-width, z front, z back), ...)).
BODY = (
    ("belly", 7, 9, ((6, -4, 8),)),
    ("underside", 9, 11, ((8, -11, 10), (6, 10, 13))),
    ("flank", 11, 14, ((6, -15, -12), (9, -12, 0), (10, 0, 9), (8, 9, 15))),
    ("barrel", 14, 19, ((6, -16, -13), (9, -13, 0), (10, 0, 10), (9, 10, 15), (6, 15, 18))),
    ("side", 19, 22, ((6, -16, -12), (9, -12, 13), (6, 13, 17))),
    ("back", 22, 24, ((6, -15, -10), (8, -10, 12), (6, 12, 15))),
    ("ridge", 24, 26, ((6, -13, -3), (6, 3, 13))),
    ("dip", 24, 25, ((5, -3, 3),)),
    ("peak", 26, 27, ((4, -11, -4), (4, 4, 11))),       # the shoulder hump and the rump
)

# The head, built straight along -z and tilted HEAD_TILT (nose down) about the neck pivot.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD_TILT = -30
NECK = (0, 17, -14)
HEAD = (
    ("neck", 14, 12, 21, -20, -10),            # its back inside the chest: the head lifts without a gap
    ("neck_upper", 10, 21, 23, -20, -7),       # widths the body's bands do not have there: no shared planes
    ("neck_fold", 16, 11, 24, -18, -17),       # the skin fold behind the head
    ("cheek", 12, 12, 19, -26, -20),
    ("forehead", 10, 19, 23, -26, -20),
    ("crown", 10, 23, 24, -23, -18),           # the ears stand on it
    ("jaw", 10, 11, 12, -25, -18),
    ("cheek_front", 10, 13, 21, -28, -26),
    ("muzzle", 10, 14, 19, -31, -28),          # the broad square upper lip
    ("muzzle_top", 8, 19, 21, -31, -28),
    ("lower_lip", 8, 13, 14, -30, -28),
    ("rear_horn", 4, 21, 24, -28, -25),
    ("rear_horn_tip", 2, 24, 26, -28, -26),
)
# The front horn, base up: (width, y bottom, y top, z front, z back); forward, then up.
HORN = ((4, 21, 23, -31, -28), (4, 23, 25, -32, -29), (2, 25, 28, -32, -30), (2, 28, 30, -31, -30))
# The old form's: longer, its tip worn blunt.
OLD_HORN = ((4, 21, 24, -31, -28), (4, 24, 27, -32, -29), (2, 27, 31, -33, -30), (2, 31, 34, -33, -31))


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail)
# it swings the lower end forward; +z lifts the right side.
HIND_HIPS = (0, 12, 10)
_EARS_FORWARD = Pose(ear_right=rot(-18, 0, 8), ear_left=rot(-18, 0, -8))
_EARS_BACK = Pose(ear_right=rot(35), ear_left=rot(35))
GRAZING = Pose(head=rot(-27), ear_right=rot(10), ear_left=rot(10))
ALERT = Pose(head=rot(28, 12, 0), tail=rot(-100)) | _EARS_FORWARD
SNORT = ALERT | Pose(head=rot(19, 12, 0))
# Charge: head low with the horn forward, a forefoot stamps, the toss at the end.
THREAT = Pose(head=rot(-10), tail=rot(-110)) | _EARS_BACK
STAMP = THREAT | Pose(front_leg_right=rot(22) + pos(0, 2, 0))
TOSS = Pose(head=rot(32), tail=rot(-110)) | _EARS_BACK
# Wallow: onto the knees, down on the belly, over onto the left side.
KNEEL = Pose(body=rot(-18, about=HIND_HIPS), hind_leg_right=rot(18), hind_leg_left=rot(18),
             front_leg_right=rot(-65), front_leg_left=rot(-65), head=rot(38))
LYING = Pose(body=pos(0, -7, 0), front_leg_right=rot(-82) + pos(0, 1.7, 0), front_leg_left=rot(-82) + pos(0, 1.7, 0),
             hind_leg_right=rot(82), hind_leg_left=rot(82), head=rot(13), tail=rot(-15))
ASLEEP = LYING | Pose(head=rot(7))                  # the chin on the ground
ROLLED = LYING | Pose(body=rot(0, 0, 38, about=(-8, 9, 0)) + pos(0, -8, 0), head=rot(20, 0, -8),
                      front_leg_left=rot(-82) + pos(0, 4, 0), hind_leg_left=rot(82) + pos(0, 1.3, 0))
SITTING = Pose(body=rot(22, about=HIND_HIPS) + pos(0, -7, 0), front_leg_right=rot(-22) + pos(0, 0.3, 0),
               front_leg_left=rot(-22) + pos(0, 0.3, 0), hind_leg_right=rot(60), hind_leg_left=rot(60), head=rot(-5), tail=rot(-50))   # up in front first
POSES = {"grazing": GRAZING, "alert": ALERT, "threat": THREAT, "stamp": STAMP, "toss": TOSS,
         "kneel": KNEEL, "lying": LYING, "asleep": ASLEEP, "rolled": ROLLED, "sitting": SITTING}


def leg(end, z):
    """A leg on the right side round the axis x 5, z: the muscle bulging a texel out of the
    body with its top inside it, the shank, a round foot and its toes."""
    part = Part(f"{end}_leg_right", pivot=(5, 12, z))
    muscle = "upper_arm" if end == "front" else "thigh"
    part.add(Box(f"{muscle}_right", (6, 6, 8))).at((3, 8, z - 4))
    part.add(Box(f"{end}_shank_right", (6, 9, 6))).at((2, 2, z - 3))
    part.add(Box(f"{end}_foot_right", (8, 2, 7))).at((1, 0, z - 4))
    part.add(Box(f"{end}_toes_right", (6, 1, 1))).at((2, 0, z - 5))
    return part


def build(form=None):
    mob = Model("rhinoceros")

    body = mob.add(Part("body", pivot=(0, 17, 2)))
    for band, y0, y1, row in BODY:
        for i, (hw, z0, z1) in enumerate(row):
            body.add(Box(f"{band}_{i + 1}", (2 * hw, y1 - y0, z1 - z0))).at((-hw, y0, z0))

    head = body.add(Part("head", pivot=NECK, rotation=(HEAD_TILT, 0, 0)))
    for name, w, y0, y1, z0, z1 in HEAD:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    horn = head.add(Part("horn", pivot=(0, 21, -30)))
    for i, (w, y0, y1, z0, z1) in enumerate(OLD_HORN if form == "old" else HORN):
        horn.add(Box(f"horn_{i + 1}", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    # +40 undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=(4, 24, -19), rotation=(40, 0, -15)))
    ear.add(Box("ear_right", (3, 4, 2))).at((3, 24, -20))
    ear.add(Box("ear_tip_right", (1, 1, 1))).at((4, 28, -19))
    head.add(mirror(ear))

    for end, z in (("front", -8), ("hind", 10)):
        right = body.add(leg(end, z))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 19, 18)))
    tail.add(Box("tail", (2, 7, 1))).at((-1, 12, 18))
    tail.add(Box("tail_tuft", (0, 3, 2))).at((0, 9, 18))

    walk(mob)
    trot(mob)
    run(mob)
    idle(mob)
    graze(mob)
    alert(mob)
    charge(mob)
    attack(mob)
    wallow(mob)
    fall_asleep(mob)
    sleep(mob)
    wake_up(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Lateral sequence, a heavy animal's long stance (behaviour.md, Gait): (touchdown, duty).
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}


def walk(mob):
    """Slow and heavy: the body rolls and dips under the planted legs, the head nods after each
    front footfall, ears and tail follow late."""
    anim = mob.animation("walk", 1.2, "loop")
    gait.walk(mob, anim, GAIT, swing=15, body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(3, 0.6, -0.1), y=wave(2, 1.2, -0.05))
    curve(anim, "tail", "rotation", x=wave(2, 0.6, -0.25) - 4, z=wave(7, 1.2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(5, 0.6, -0.3))


def trot(mob):
    """Hurrying: diagonal pairs, the head held a little up and the tail curled over the rump."""
    anim = mob.animation("trot", 0.8, "loop")
    gait.walk(mob, anim, gait.TROT, swing=17, body=gait.body_motion(heave=0.4, pitch=0.5))
    curve(anim, "head", "rotation", x=4 + wave(2, 0.4, -0.1))
    curve(anim, "tail", "rotation", x=-95 + wave(5, 0.4, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(5, 0.4, -0.25))


# A gallop: the hind feet close together, then the fore feet. The order is from memory, not footage.
GALLOP_GAIT = {"hind_right": (0.0, 0.35), "hind_left": (0.12, 0.35), "fore_right": (0.48, 0.35), "fore_left": (0.6, 0.35)}


def run(mob):
    """The gallop, for chasing and fleeing: the body rocks, the head level, the tail curled up."""
    anim = mob.animation("run", 0.55, "loop")
    gait.walk(mob, anim, GALLOP_GAIT, swing=20, body=gait.body_motion(heave=0.25, pitch=0.6))
    curve(anim, "head", "rotation", x=-2 + wave(4, 0.55, 0.5))
    curve(anim, "tail", "rotation", x=-105 + wave(6, 0.55, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=28 + wave(4, 0.55, -0.15))


def idle(mob):
    """Standing: slow breathing, a small head sway, each ear turning on its own, a tail swish."""
    anim = mob.animation("idle", 10.0, "loop")
    own_scale(anim, "body", x=1.008 + wave(0.008, 2.5), y=1.004 + wave(0.004, 2.5))
    curve(anim, "head", "rotation", x=wave(1.5, 5.0, 0.1), y=wave(4, 10.0))
    curve(anim, "ear_right", "rotation", y=between(-45, 1.2, 3.6, fade=0.3) + between(-25, 7.0, 8.2, fade=0.25))
    curve(anim, "ear_left", "rotation", y=between(50, 2.6, 5.4, fade=0.3), x=twitch(8.6, 14))
    curve(anim, "tail", "rotation", z=twitch(4.3, 24, length=0.7) + twitch(5.1, -18, length=0.6))


def graze(mob):
    """Lips to the grass, slow sweeps from side to side with chewing nods, then up again."""
    anim = mob.animation("graze", 6.5, "once")
    t = Timeline(anim)
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(1.2, GRAZING, ease="in_out", lag=late)
    t.hold(until=5.2, lag={})
    t.at(6.3, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(1.5 + wave(1.5, 0.8), 1.3, 5.1), y=between(wave(7, 3.8), 1.3, 5.1))
    t.write()


def alert(mob):
    """The head comes up towards the noise, ears forward, tail curled up; two snorts."""
    anim = mob.animation("alert", 3.8, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "ear_right": -0.05, "ear_left": 0.0}
    t.at(0, REST).at(0.5, ALERT, ease="overshoot", amount=0.06, lag=late)
    t.at(1.2, ALERT).at(1.3, SNORT).at(1.5, ALERT)
    t.at(1.9, ALERT).at(2.0, SNORT).at(2.2, ALERT)
    t.hold(until=2.9, lag={})
    t.at(3.6, REST, ease="in_out", lag={"tail": 0.15})
    t.write()


# Fast, rough motion needs no half-degree fit: fewer keys, a quicker build.
LOOSE = {"rotation": 1.5, "position": 0.12}

# The charge's gallop: from and to (seconds), one bound, the legs' swing, and each leg's phase.
GALLOP, BOUND, REACH = (1.9, 3.9), 0.5, 24
PHASES = {"hind_leg_right": 0.0, "hind_leg_left": 0.12, "front_leg_right": 0.48, "front_leg_left": 0.6}


def galloping(t):
    """0 before and after the gallop, 1 within it, smooth over a quarter second."""
    s = np.clip(np.minimum(t - GALLOP[0], GALLOP[1] - t) / 0.25, 0, 1)
    return s * s * (3 - 2 * s)


def bound(phase):
    return lambda t: 2 * np.pi * ((t - GALLOP[0]) / BOUND + phase)


def charge(mob):
    """Head low, a snort, the right forefoot stamps twice; then a heavy straight gallop, horn
    first. The toss at the end is the attack."""
    anim = mob.animation("charge", 5.0, "once")
    t = Timeline(anim, tolerance=LOOSE)
    late = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.05}
    t.at(0, REST).at(0.5, THREAT, ease="in_out", lag=late)
    t.at(0.75, STAMP).at(0.9, THREAT, ease="in").at(1.2, STAMP).at(1.35, THREAT, ease="in")
    t.hold(until=4.0, lag={})
    t.at(4.8, REST, ease="in_out", lag=late)
    for snort in (0.55, 1.4):
        t.add("head", "rotation", x=twitch(snort, 9, length=0.35))
    for leg, phase in PHASES.items():
        turn = bound(phase)

        def angle(s, turn=turn):
            return galloping(s) * REACH * np.sin(turn(s))

        def height(s, turn=turn, angle=angle):
            a = np.radians(angle(s))       # the sole's lower corner stays above the ground
            corner = np.minimum(-12 * np.cos(a) + 5 * np.sin(a), -12 * np.cos(a) - 3 * np.sin(a))
            return -12 - corner + galloping(s) * 1.6 * np.maximum(0, np.cos(turn(s)))
        t.add(leg, "rotation", x=angle)
        t.add(leg, "position", y=height)
    t.add("body", "rotation", x=lambda s: galloping(s) * 2 * np.sin(bound(0.1)(s)))
    t.add("body", "position", y=lambda s: galloping(s) * (0.5 + 0.3 * np.sin(bound(0.35)(s))))
    t.add("head", "rotation", x=lambda s: galloping(s) * 4 * np.sin(bound(0.5)(s)))
    t.write()


def tuck(start, end, height):
    """A leg drawn up into the body and down again while it folds, so its foot clears the ground."""
    return lambda t: np.where((t > start) & (t < end), height * np.sin(np.pi * (t - start) / (end - start)) ** 2, 0)


FRONT, HIND = ("front_leg_right", "front_leg_left"), ("hind_leg_right", "hind_leg_left")
LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
# (from, to, texels, legs), in seconds from the start of lying down and of getting up
DOWN = ((-0.05, 0.98, 3.4, FRONT), (1.0, 2.05, 2.8, HIND))
UP = ((-0.05, 1.05, 3.9, FRONT), (0.1, 1.05, 0.6, HIND), (0.88, 2.1, 3.5, HIND))


def tucks(t, table, start=0.0, pace=1.0):
    """Layer a table of tucks on a timeline, from `start`, `pace` times as slow."""
    for a, b, height, legs in table:
        for leg in legs:
            t.add(leg, "position", y=tuck(start + pace * a, start + pace * b, height))


def attack(mob):
    """The horn toss: the head drops under the target and hooks up hard, the body behind it."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.28, THREAT, ease="out")
    t.at(0.48, TOSS, ease="overshoot", amount=0.1)
    t.hold(until=0.62, lag={})
    t.at(1.05, REST, ease="in_out", lag={"tail": 0.1})
    t.write()


def fall_asleep(mob):
    """Onto its knees, down on the belly, the chin to the ground: ends in the pose sleep starts from."""
    anim = mob.animation("fall_asleep", 3.4, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(1.4, KNEEL, ease="in_out", lag=LATE)
    t.at(2.66, ASLEEP, ease="in", lag=LATE)
    t.hold(until=3.4, lag={})
    tucks(t, DOWN, pace=1.4)
    t.write()


def sleep(mob):
    """Asleep on the belly: slow breathing, an ear flick."""
    anim = mob.animation("sleep", 8.0, "loop")
    t = Timeline(anim)
    t.at(0, ASLEEP).hold(until=8.0)
    t.add("body", "position", y=lambda s: 0.12 * (1 - np.cos(2 * np.pi * s / 4)))
    t.add("head", "rotation", x=lambda s: 0.6 * (1 - np.cos(2 * np.pi * s / 4)))
    t.add("ear_left", "rotation", x=twitch(5.2, -16))
    t.write()


def wake_up(mob):
    """Unhurried: the head lifts and looks round, up in front first, then the rump; a pause, and a
    shake of the head with the ears flapping."""
    anim = mob.animation("wake_up", 8.0, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, ASLEEP).at(1.0, LYING | Pose(head=rot(25)), ease="in_out")
    t.hold(until=2.4, lag={})
    t.at(4.0, SITTING, ease="in_out", lag=LATE)
    t.at(5.8, REST, ease="out", lag=LATE)
    t.hold(until=8.0, lag={})
    tucks(t, UP, start=2.4, pace=1.6)
    t.add("head", "rotation", y=between(wave(14, 1.4), 1.0, 2.4))
    for part, amount, delay in (("head", 11, 0.0), ("ear_right", 24, 0.08), ("ear_left", 24, 0.08)):
        t.add(part, "rotation", z=between(wave(amount, 0.28, -delay / 0.28), 6.5, 7.6, fade=0.3))
    t.write()




def wallow(mob):
    """Down on its knees, onto the belly, over onto the left side to rub, and up front first."""
    anim = mob.animation("wallow", 9.6, "once")
    t = Timeline(anim, tolerance=LOOSE)
    late = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
    t.at(0, REST).at(1.0, KNEEL, ease="in_out", lag=late)
    t.at(1.9, LYING, ease="in", lag=late)
    t.at(3.0, ROLLED, ease="in_out", lag=late)
    t.hold(until=6.4, lag={})
    t.at(7.3, LYING, ease="in_out", lag=late)
    t.at(8.3, SITTING, ease="in_out", lag=late)
    t.at(9.4, REST, ease="out", lag=late)
    t.add("body", "rotation", z=between(wave(4, 0.8), 3.1, 6.3), x=between(wave(1.5, 0.8, 0.25), 3.1, 6.3))
    t.add("front_leg_right", "rotation", x=between(wave(12, 0.6), 3.4, 6.1))
    t.add("hind_leg_right", "rotation", x=between(wave(12, 0.6, 0.4), 3.4, 6.1))
    tucks(t, DOWN + ((2.0, 3.0, 1.0, HIND[1:]), (2.0, 2.8, 0.4, FRONT[1:])))
    tucks(t, UP, start=7.3)
    t.write()
