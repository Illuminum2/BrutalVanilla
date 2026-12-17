"""The white rhinoceros: the main model, and its old form.

Size: card 3.2 x 1.7 x 1.2 blocks -> about 51 long, 27 high, 19 wide texels.

Approach: blocky, as the style guide asks (owner's 3D review: 62 boxes were a 3D pixel-art
sculpture; the bison, as large, has 23). The body is a few whole boxes shaped to the animal,
the head is built straight and rests tilted nose-down as the animal carries it, and the skin
folds, wrinkles, toenails and ear tips are painted. Only the horns are built in detail.

Part list (texels, w x h x l):
  body              chest 18x15x16, shoulder hump 12x2x10 on it, rump 18x16x18,
                    belly 12x3x14 hanging under both (BODY)
    head            neck 14x11x12, skull 12x12x8, muzzle 10x8x3,
                    rear horn 4x3x3 + tip 2x2x2 (HEAD)
      horn          the long front horn, 4 boxes forward, then up (HORN; OLD_HORN on the old form)
      ear_right/left  a tube 3x4x2; the opening and the dark tip are painted
    front_leg_right/left  upper arm 7x6x8 (a texel out of the body's side), a column 6x10x6
    hind_leg_right/left   thigh 7x7x10, a column 7x10x8 (heavier, note 13); foot pad and toenails painted
    tail            2x7x1 and a tuft plane 0x3x2
  25 boxes (bison 23).

Proportion sheet (body 34 long, z -16..18):
  body 15 deep at the chest (y 10..25), 18 with the belly; 18 wide, 20 across the upper legs
  hump 27 high, the dip behind it 25, the rump 26; legs 7 showing under the belly = 0.26
  head 0.67 of the body's length with the neck; vanilla cow 0.33: the rhino's long head

Signature features: the long low head with two horns, the barrel body with the shoulder hump
on short pillar legs, the tube ears.

Face (head-local, before the tilt). Front of the muzzle, x -5..5, top row first (N nostril):
  . . . H H H H . . .   y 21..22   the front horn's base, filling the step to the skull's top
  . . . . . . . . . .   y 18..20
  N N . . . . . . N N   y 16..17   nostrils at the lips' outer corners
  . . . . . . . . . .   y 15
  - - - - - - - - - -   y 14       the mouth line
  . . . . . . . . . .   y 13       the lower lip
Side: the eye on the skull's side near its front (z -27..-25, y 19..21), below the rear horn.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 18, 10, 25, -16, 0),
    ("hump", 12, 25, 27, -15, -5),        # the shoulder hump
    ("rump", 18, 10, 26, 0, 18),
    ("belly", 12, 7, 10, -5, 9),          # the hanging barrel between the legs
)

# The head, built straight along -z and tilted HEAD_TILT (nose down) about the neck pivot.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD_TILT = -30
NECK = (0, 17, -14)
HEAD = (
    ("neck", 14, 12, 23, -20, -8),             # its back inside the chest: the head lifts without a gap
    ("skull", 12, 11, 23, -28, -20),
    ("muzzle", 10, 13, 21, -31, -28),          # the broad square lip
    ("rear_horn", 4, 23, 26, -27, -24),
    ("rear_horn_tip", 2, 26, 28, -27, -25),
)
# The front horn, base up: (width, y bottom, y top, z front, z back); forward, then up.
HORN = ((4, 21, 23, -31, -28), (4, 23, 25, -32, -29), (2, 25, 28, -32, -30), (2, 28, 30, -31, -30))
# The old form's: longer, its tip worn blunt.
OLD_HORN = ((4, 21, 24, -31, -28), (4, 24, 27, -32, -29), (2, 27, 31, -33, -30), (2, 31, 34, -33, -31))
# Per leg: the upper arm or thigh and the column below it (w x h x l), both centred on the pivot's z.
# The hind legs are heavier (note 13).
LEGS = {"front": ((7, 6, 8), (6, 10, 6)), "hind": ((7, 7, 10), (7, 10, 8))}


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail)
# it swings the lower end forward; +z lifts the right side.
HIND_HIPS = (0, 12, 10)
LEFT_EDGE = (-9, 10, 0)      # the lower left edge of chest and rump: the wallow rolls over it
_EARS_FORWARD = Pose(ear_right=rot(-18, 0, 8), ear_left=rot(-18, 0, -8))
_EARS_BACK = Pose(ear_right=rot(35), ear_left=rot(35))
GRAZING = Pose(head=rot(-27), ear_right=rot(10), ear_left=rot(10))
# Alert: the head up, ears pricked, the tail curled up. No turn of the head: the game turns it
# towards the noise.
ALERT = Pose(head=rot(28), tail=rot(-100)) | _EARS_FORWARD
SNORT = ALERT | Pose(head=rot(19))
# The threat: head low with the horn forward, ears back, the tail up; a forefoot stamps.
THREAT = Pose(head=rot(-10), tail=rot(-110)) | _EARS_BACK
STAMP = THREAT | Pose(front_leg_right=rot(22) + pos(0, 2, 0))
TOSS = Pose(head=rot(32), tail=rot(-110), ear_right=rot(0), ear_left=rot(0))   # ears up, clear of the chest
# Lying down: onto the knees, down on the belly; up again in front first.
KNEEL = Pose(body=rot(-18, about=HIND_HIPS), hind_leg_right=rot(18), hind_leg_left=rot(18),
             front_leg_right=rot(-65) + pos(0, -1.9, 0), front_leg_left=rot(-65) + pos(0, -1.9, 0), head=rot(38))
LYING = Pose(body=pos(0, -7, 0), front_leg_right=rot(-82) + pos(0, -0.3, 0), front_leg_left=rot(-82) + pos(0, -0.3, 0),
             hind_leg_right=rot(82) + pos(0, 1, 0), hind_leg_left=rot(82) + pos(0, 1, 0), head=rot(13), tail=rot(-15))
ASLEEP = LYING | Pose(head=rot(12))                 # the chin on the ground
SITTING = Pose(body=rot(22, about=HIND_HIPS) + pos(0, -7, 0), front_leg_right=rot(-22) + pos(0, 0.3, 0),
               front_leg_left=rot(-22) + pos(0, 0.3, 0), hind_leg_right=rot(60) + pos(0, 0.5, 0), hind_leg_left=rot(60) + pos(0, 0.5, 0), head=rot(-5), tail=rot(-50))   # up in front first
# Wallow: from the belly over the lower left edge onto the left side. The upper (right) legs unfold
# during the roll, the lower ones once the body lies on its side; there all four point away from
# the belly, nearly straight, the fore a little forward, the hind a little back, and the head
# and the tail sink to the ground.
ROLLING = LYING | Pose(body=rot(0, 0, 45, about=LEFT_EDGE) + pos(0, -10, 0),
                       front_leg_right=rot(-40), hind_leg_right=rot(40))
SIDE = Pose(body=rot(0, 0, 88, about=LEFT_EDGE) + pos(0, -10, 0),
            front_leg_right=rot(15, 0, -6), hind_leg_right=rot(-15, 0, -6),
            front_leg_left=rot(10, 0, 3), hind_leg_left=rot(-10, 0, 3),
            head=rot(13, 10, 0), tail=rot(-10, 0, -30))
POSES = {"grazing": GRAZING, "alert": ALERT, "threat": THREAT, "stamp": STAMP, "toss": TOSS,
         "kneel": KNEEL, "lying": LYING, "asleep": ASLEEP, "rolling": ROLLING, "side": SIDE, "sitting": SITTING}


def leg(end, z):
    """A leg on the right side round the axis x 6, z: the upper arm or thigh bulging a texel out
    of the body with its top inside it, and a plain column to the ground."""
    part = Part(f"{end}_leg_right", pivot=(5, 12, z))
    muscle = "upper_arm" if end == "front" else "thigh"
    upper, column = LEGS[end]
    part.add(Box(f"{muscle}_right", upper)).at((3, 14 - upper[1], z - upper[2] // 2))
    part.add(Box(f"{end}_shank_right", column)).at((3, 0, z - column[2] // 2))
    return part


def build(form=None):
    mob = Model("white_rhinoceros")

    body = mob.add(Part("body", pivot=(0, 17, 2)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK, rotation=(HEAD_TILT, 0, 0)))
    for name, w, y0, y1, z0, z1 in HEAD:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    horn = head.add(Part("horn", pivot=(0, 21, -30)))
    for i, (w, y0, y1, z0, z1) in enumerate(OLD_HORN if form == "old" else HORN):
        horn.add(Box(f"horn_{i + 1}", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    # +40 undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=(4, 23, -19), rotation=(40, 0, -15)))
    ear.add(Box("ear_right", (3, 4, 2))).at((3, 23, -20))
    head.add(mirror(ear))

    for end, z in (("front", -8), ("hind", 10)):
        right = body.add(leg(end, z))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 19, 18)))
    tail.add(Box("tail", (2, 7, 1))).at((-1, 12, 18))
    tail.add(Box("tail_tuft", (0, 3, 2))).at((0, 9, 18))

    for animate in (walk, trot, run, breathe, sway, gestures, graze, alert, warn, attack, wallow, sleep):
        animate(mob)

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


# A gallop: the hind feet close together, then the fore feet; like every gait here it begins with
# the left hind foot. The order is from memory, not footage.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.12, 0.28), "fore_left": (0.48, 0.28), "fore_right": (0.6, 0.28)}
RUN = 0.35   # seconds a gallop stride: with swing 28, near the plan's 7.8 blocks/s (#253)


def run(mob):
    """The gallop, for chasing, fleeing and the rush of a charge: the body rocks, the head level,
    the ears back, the tail curled up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=28, body=gait.body_motion(heave=0.25, pitch=0.6))
    curve(anim, "head", "rotation", x=-2 + wave(4, RUN, 0.5))
    curve(anim, "tail", "rotation", x=-105 + wave(6, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=28 + wave(4, RUN, -0.15))


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the barrel
    widens and settles, one breath in 2.5 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))      # 0 to 2 % wider, 0.6 % taller


def sway(mob):
    """At ease: the low head drifts slowly a little to each side and nods (the guide's figures for
    a large mob, the owner's choice on the page)."""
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


def graze(mob):
    """Lips to the grass, slow sweeps from side to side with chewing nods (the loop section: one
    sweep, four nods), then up again. Only the head and the ears move, so it plays over the walk."""
    anim = mob.animation("graze", 6.5, "once")
    t = Timeline(anim)
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(1.2, GRAZING, ease="in_out", lag=late)
    t.hold(until=5.2, lag={})
    t.at(6.3, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(1.5 + wave(1.5, 0.8), 1.3, 5.1), y=between(wave(7, 3.2), 1.3, 5.1))
    t.write()


def alert(mob):
    """The head comes up, ears forward, tail curled up; two snorts, then still (the loop section:
    it listens for as long as the game holds it, 1.95 to 2.95 s) and relaxing."""
    anim = mob.animation("alert", 3.95, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "ear_right": -0.05, "ear_left": 0.0}
    t.at(0, REST).at(0.5, ALERT, ease="overshoot", amount=0.06, lag=late)
    t.at(0.9, ALERT).at(1.0, SNORT).at(1.2, ALERT)
    t.at(1.6, ALERT).at(1.7, SNORT).at(1.9, ALERT)
    t.hold(until=3.05, lag={})
    t.at(3.75, REST, ease="in_out", lag={"tail": 0.15})
    t.write()


def warn(mob):
    """The threat before a charge: head low, ears back, the tail up, a snort (the way in); the
    right forefoot stamps twice and it snorts (the loop section: two such rounds, 0.95 to
    3.65 s); back to rest. The rush is the run, the hit the attack."""
    anim = mob.animation("warn", 4.45, "once")
    t = Timeline(anim, tolerance={"position": 0.01})                 # so the loop section closes
    late = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.05}
    t.at(0, REST).at(0.5, THREAT, ease="in_out", lag=late)
    t.hold(until=0.95, lag={})
    snorts = [0.55]
    for start in (0.95, 2.3):                                        # a round: stamp, stamp, snort
        t.at(start + 0.3, STAMP).at(start + 0.45, THREAT, ease="in")
        t.at(start + 0.75, STAMP).at(start + 0.9, THREAT, ease="in")
        t.hold(until=start + 1.35, lag={})
        snorts.append(start + 0.95)
    t.at(4.25, REST, ease="in_out", lag=late)
    for snort in snorts:
        t.add("head", "rotation", x=twitch(snort, 9, length=0.35))
    t.write()


# Fast, rough motion needs no half-degree fit: fewer keys, a quicker build.
LOOSE = {"rotation": 1.5, "position": 0.12}


def attack(mob):
    """The horn toss: the head drops under the target and hooks up hard. Head, ears and tail only,
    so it plays over standing and every gait."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.28, THREAT, ease="out")
    t.at(0.48, TOSS, ease="overshoot", amount=0.1)                   # the hit lands here (the card's mark)
    t.hold(until=0.62, lag={})
    t.at(1.05, REST, ease="in_out", lag={"tail": 0.1})
    t.write()


LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
# The loop sections must close within check's 0.2 degree and 0.02 texel
CLOSE = {"rotation": 0.15, "position": 0.01}


def wallow(mob):
    """Down on its knees, onto the belly, over onto the left side with the legs stretched out; it
    lies there and rubs a little, the upper legs kicking (the loop section: three rocks, all of the rub); back onto
    the belly and up front first."""
    anim = mob.animation("wallow", 9.6, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    upper, lower = {"front_leg_right": 0.2, "hind_leg_right": 0.2}, {"front_leg_left": 0.3, "hind_leg_left": 0.3}
    t.at(0, REST).at(1.0, KNEEL, ease="in_out", lag=LATE)
    t.at(1.9, LYING, ease="in", lag=LATE)
    t.at(2.4, ROLLING, ease="in", lag={**LATE, **upper})             # over the edge, the upper legs unfolding
    t.at(3.0, SIDE, ease="out", lag={**LATE, **lower})               # the lower legs stretch out on the ground
    t.hold(until=6.4, lag={})
    turning = {"body": 0.2, "head": 0.2}                             # the lower legs fold, then it rolls back
    t.at(6.85, ROLLING, ease="in", lag={**LATE, **turning})
    t.at(7.3, LYING, ease="out", lag={**LATE, **turning})
    t.at(8.3, SITTING, ease="in_out", lag=LATE)
    t.at(9.4, REST, ease="out", lag=LATE)
    # The rub: the body rocks on its side, one rock in 0.8 s; the upper legs kick twice a rock, out of step.
    rub = (3.3, 6.3)
    t.add("body", "rotation", z=between(wave(5, 0.8), *rub, fade=0.2), x=between(wave(1.5, 0.8, 0.25), *rub, fade=0.2))
    t.add("front_leg_right", "rotation", x=between(wave(15, 0.4), *rub, fade=0.2))
    t.add("hind_leg_right", "rotation", x=between(wave(15, 0.4, 0.35), *rub, fade=0.2))
    t.write()


ASLEEP_AT, WAKING_AT = 2.9, 10.9      # the loop section: two breaths of 4 s, once everything lies


def sleep(mob):
    """Onto its knees, down on the belly, the chin to the ground (the way in); asleep with slow
    breathing and an ear flick (the loop section); then unhurried: the head lifts and looks round,
    up in front first, then the rump (the card's hurry stretch), a pause, and a shake of the head
    with the ears flapping."""
    anim = mob.animation("sleep", WAKING_AT + 8.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.4, KNEEL, ease="in_out", lag=LATE)
    t.at(2.66, ASLEEP, ease="in", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 1.0, LYING | Pose(head=rot(25)), ease="in_out")
    t.hold(until=WAKING_AT + 2.4, lag={})
    t.at(WAKING_AT + 4.0, SITTING, ease="in_out", lag=LATE)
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
