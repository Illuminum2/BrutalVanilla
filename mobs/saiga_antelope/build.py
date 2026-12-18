"""The saiga antelope (the main model: the adult male).

Size: real head and body 1.0-1.4 m, shoulder 0.61-0.81 m (Wikipedia). Card 1.3 x 0.75 x 0.4 blocks
-> about 21 long (head and body, without the tail), 12 high at the back, 6 wide texels. Smaller than
the ibex in life (shoulder about 0.9 m; our ibex is 17 high at the back), so lower here too.

Part list (texels, w x h x l):
  body              chest 6x6x6, rump 6x5x6 (a deeper chest, the back level at y 12)
    neck            4x4x6, short and thick, rising forward at 30 degrees, its ends sunk in chest and skull; the head turned back level
      head          skull 4x5x4
        nose        4x3x2, the swollen nose in front of the skull, hanging a little
        horn_right/left   2 boxes each: base 1x3x1, tip 1x3x1 overlapping it by 1 (a lyre: out and back, then the tip in)
        jaw         2x1x2 under the nose, for chewing; the nostrils on its underside
        ear_right/left    2x2x1 each, at the top corners of the skull
    front_leg_right/left  2x8x2 each
    hind_leg_right/left   2x9x2 each
    tail            2x3x1, short, hanging
  17 boxes (the ibex has 25, 10 of them horns).

Proportion sheet (against the body length 12 = chest 6 + rump 6):
  head 6 long (skull 4 + nose 2) = 0.5; vanilla heads are large against the body (cow 8/18 = 0.44)
  leg 6 visible under the chest, 7 under the rump = 0.5 to 0.58 (the real leg is about half the shoulder height); slimmer than the ibex (3x3): 2x2
  back y 12 (0.75 block); skull top y 15, nose y 10..13: the head carried low, about at back height
  head and body z -14..7 = 21 texels = 1.31 blocks (real up to 1.4 m)

Signature features: the swollen hanging nose (a box and a part of its own), the pale lyre horns,
the slim legs under a barrel body.

Face (front of the skull, 4 wide x 5 high, and the nose in front of it; top row first;
H horn base, E eye on the skull's side, N nose, J jaw):
  H . . H     y 14   horn bases at x 1 and -2 (one texel each), z -10
  E . . E     y 13   eyes on the skull's sides at y 13, z -10 (the skull's front two texels)
  N N N N     y 12   nose 4 wide, y 10..13, 2 long in front of the skull
  N N N N     y 11
  N N N N     y 10
  . J J .     y 9    jaw 2 wide under the nose; the nostrils on its underside's front row, x -1 and 0
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BACK = 12            # top of the body, texels
CHEST = (6, 6, 6)    # w x h x l
RUMP = (6, 5, 6)
FRONT_LEG = (2, 8, 2)
HIND_LEG = (2, 9, 2)
NOSE = (4, 3, 2)     # w x h x l; note 2: smaller than the first 4x4x3
# The forms' own measures (behaviour.md, Forms and coats): the female has a smaller nose; the young
# a short nose, a shallower and shorter body on the same legs (so the legs look long) and the same
# head (so it looks large). Neither has horns. The game scales the young down.
SHAPES = {
    None: {"chest": CHEST, "rump": RUMP, "nose": NOSE},
    "female": {"chest": CHEST, "rump": RUMP, "nose": (4, 2, 2)},
    "young": {"chest": (6, 5, 6), "rump": (6, 4, 4), "nose": (4, 2, 1)},
}
# The horn: base and tip, and their rest angles (pitch back, roll out); the female and young leave it out.
HORN_BASE, HORN_TIP = (1, 3, 1), (1, 3, 1)
HORN_TILT, HORN_SPREAD, TIP_BEND = 12, 10, -24
NECK = (4, 4, 6)     # w x h x l; long enough that both ends stay sunk in chest and skull at the 30-degree lift
NECK_LIFT = 30   # pitch: the neck's front up (owner pass); poses that lower the neck take it off the neck and give it back to the head


def build(form=None):
    """The main model (the adult male), or a form: "female" (no horns, a smaller nose) or "young"
    (no horns, a short nose, a shorter body on long legs). Every model has the winter coat as a texture,
    with its mane planes under the neck in coat_winter_* groups."""
    mob = Model("saiga_antelope")
    shape = SHAPES[form]
    FORM[0] = form
    chest_size, rump_size, nose_size = shape["chest"], shape["rump"], shape["nose"]
    end = 1 + rump_size[2]   # the back end of the body: z 7, the young's 5

    body = mob.add(Part("body", pivot=(0, 9, 1)))
    body.add(Box("chest", chest_size)).at((-3, BACK - chest_size[1], -5))
    body.add(Box("rump", rump_size)).at((-3, BACK - rump_size[1], 1))

    # The neck rises forward at NECK_LIFT; the head turns back by as much, so it stays level.
    neck = body.add(Part("neck", pivot=(0, 10, -6), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", NECK)).at((-NECK[0] // 2, 9, -10))

    head = neck.add(Part("head", pivot=(0, 12, -8), rotation=(-NECK_LIFT, 0, 0)))
    skull = head.add(Box("skull", (4, 5, 4))).at((-2, 10, -12))

    nose = head.add(Part("nose", pivot=(0, 13, -12)))
    nose.add(Box("nose", nose_size)).at((-2, 13 - nose_size[1], -12 - nose_size[2]))

    jaw = head.add(Part("jaw", pivot=(0, 13 - nose_size[1], -12)))
    jaw.add(Box("jaw", (2, 1, nose_size[2]))).at((-1, 12 - nose_size[1], -12 - nose_size[2]))   # as long as the nose
    mane(neck)

    if form is None:
        horn = head.add(Part("horn_right", pivot=(1, 15, -10), rotation=(HORN_TILT, 0, -HORN_SPREAD)))
        horn.add(Box("horn_base_right", HORN_BASE)).at((1, 15, -10))
        tip = horn.add(Part("horn_tip_right", pivot=(1, 18, -10), rotation=(TIP_BEND, 0, 2 * HORN_SPREAD)))
        tip.add(Box("horn_tip_right", HORN_TIP)).at((1, 17, -10))   # 1 texel into the base
        head.add(mirror(horn))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).at((2, 13, -9))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides and its ends (8 texels apart, so the legs of one side do not meet
    # in the trot and the gallop); the tops sunk 2 texels into the body.
    for name, size, z in (("front_leg", FRONT_LEG, -5), ("hind_leg", HIND_LEG, end - 2)):
        leg = Part(f"{name}_right", pivot=(2, size[1], z + 1))
        leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, BACK, end)))
    tail.add(Box("tail", (2, 3, 1))).at((-1, BACK - 3, end))

    for animate in (walk, trot, run, breathe, sway, gestures, graze, sleep, leap):
        animate(mob)

    name = "saiga_antelope" if form is None else f"saiga_antelope_{form}"
    for coat in (None, "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


MANE = ("coat_winter_mane", "coat_winter_mane_right", "coat_winter_mane_left")


def mane(neck):
    """The winter coat's mane: fur planes hanging 3 texels under the neck, front and sides."""
    front = neck.add(Part("coat_winter_mane", pivot=(0, 9, -9)))
    front.add(Box("coat_winter_mane", (NECK[0], 3, 0))).at((-NECK[0] // 2, 6, -9))
    side = Part("coat_winter_mane_right", pivot=(NECK[0] // 2, 9, -7))
    side.add(Box("coat_winter_mane_right", (0, 3, 4))).at((NECK[0] // 2, 6, -9))
    neck.add(side)
    neck.add(mirror(side))


# Gaits (behaviour.md, Gait). Every table begins with the left hind foot, so the game's fades between
# them keep the legs in step.
WALK = {"hind_left": (0.0, 0.6), "fore_left": (0.25, 0.6), "hind_right": (0.5, 0.6), "fore_right": (0.75, 0.6)}
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
RUN_DUTY, RUN_SWING = 0.28, 30   # a short duty and a long reach: a 2.07 block stride (#253)
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.2   # seconds a gallop stride: the plan's 10.3 blocks/s at 5 strides a second (#253)

# Points that stay put when the body turns (at rest): the hind hips, the front hips.
HIND_HIPS, FRONT_HIPS = (0, 9, 6), (0, 8, -4)
FORM = [None]   # the form being built: the young's shallower body lies down further
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
EARS = ("ear_right", "ear_left")
# Passive parts arrive late in every pose change.
LATE = {"nose": 0.07, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}
EAR_BACK = 18   # pitch: the top of the ear back (docs/vocabulary.md, Turns)


def legs(front=None, hind=None):
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


def folded(front, hind):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    return right | right.mirrored()


MANE_LYING = rot(100) + pos(0, 1, 0)   # with the neck's -18 the planes lie near level, just above the ground

# Grazing: the body dips a little in front about the hind hips, the neck takes most of the bend and
# the head the rest; the feet stay put (planted).
GRAZING = Pose(body=rot(-6, about=HIND_HIPS), neck=rot(-66 - NECK_LIFT), head=rot(-18 + NECK_LIFT), nose=rot(-6), tail=rot(-4),
               # the winter mane swings forward with the neck, clear of the chest and the forelegs
               coat_winter_mane=rot(50), coat_winter_mane_right=rot(50), coat_winter_mane_left=rot(50))
# Lying on the belly, the legs folded under the body: forelegs back, hind legs forward, slid apart
# along the body and a little out so they show along the flanks and share no faces.
LYING = Pose(body=pos(0, -5.8, 0), neck=rot(-18 - NECK_LIFT), head=rot(2 + NECK_LIFT), nose=rot(-4), tail=rot(6),
             ear_right=rot(0, 0, -12), ear_left=rot(0, 0, 12),
             # the winter mane lies forward on the ground under the chin, out of the ground and the legs
             coat_winter_mane=MANE_LYING, coat_winter_mane_right=MANE_LYING, coat_winter_mane_left=MANE_LYING) | folded(
    rot(-90) + pos(0.5, -0.2, -2.4), rot(90) + pos(0.9, 0.6, 1.8))
LYING_AWAKE = LYING | Pose(neck=rot(4 - NECK_LIFT), head=rot(4 + NECK_LIFT))
# Antelopes lie down and get up front end last: kneeling in front, the rump still (or already) high.
KNEEL = Pose(body=rot(-24, about=HIND_HIPS), neck=rot(18 - NECK_LIFT), head=rot(4 + NECK_LIFT), tail=rot(-8)) | folded(
    rot(-62) + pos(-0.25, -1.1, -3.2), rot(24))
STRETCH = Pose(body=rot(-8, about=HIND_HIPS), neck=rot(12 - NECK_LIFT), head=rot(8 + NECK_LIFT), tail=rot(-25)) | folded(rot(24) + pos(0, 1.4, 0), rot(8))
# The alarm leap: a short crouch, all four legs push off together and stay stiff, the body level;
# the head stays level, nose, ears and tail late.
CROUCH = Pose(body=pos(0, -1.5, 0), neck=rot(-6), head=rot(4)) | legs(pos(0, 1.5, 0), pos(0, 1.5, 0))
PUSH = Pose(body=rot(4, about=(0, 9, 1)), neck=rot(6), head=rot(-4), tail=rot(-30), ear_right=rot(-10), ear_left=rot(-10)) | legs(rot(-8), rot(-12))
AIR = Pose(body=rot(-2, about=(0, 9, 1)), neck=rot(2), head=rot(-2), tail=rot(-35), ear_right=rot(-14), ear_left=rot(-14)) | legs(rot(6), rot(-4))
LAND = Pose(body=rot(-3, about=(0, 9, 1)), neck=rot(-4), head=rot(4), tail=rot(-20)) | legs(rot(8), rot(-6))
POSES = {"grazing": GRAZING, "lying": LYING, "lying_awake": LYING_AWAKE, "kneel": KNEEL, "stretch": STRETCH,
         "crouch": CROUCH, "push": PUSH, "air": AIR, "land": LAND}


def walk(mob):
    """A calm four-beat walk, the head carried a little low; the head nods after each front footfall,
    the nose swings late, the ears and the short tail barely move."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=22, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "neck", "rotation", x=-3 + wave(2, 0.5, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.2), y=wave(2, 1.0, -0.05))
    curve(anim, "nose", "rotation", x=wave(4, 0.5, -0.35))
    curve(anim, "tail", "rotation", z=wave(4, 1.0, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, 0.5, -0.3))
    return result


def trot(mob):
    """Hurrying on diagonal pairs, the head low and the nose bouncing on each footfall."""
    anim = mob.animation("trot", 0.6, "loop")
    result = gait.walk(mob, anim, TROT, swing=24, body=gait.body_motion(heave=0.25, pitch=0.4))
    curve(anim, "neck", "rotation", x=-10 - NECK_LIFT / 2 + wave(2, 0.3, -0.1))
    curve(anim, "head", "rotation", x=3 + NECK_LIFT / 2 + wave(2, 0.3, -0.2))
    curve(anim, "nose", "rotation", x=wave(6, 0.3, -0.35))
    curve(anim, "tail", "rotation", x=-10 + wave(5, 0.3, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=EAR_BACK / 2 + wave(4, 0.3, -0.3))
    return result


def run(mob):
    """Fleeing at a gallop: the head low and forward, ears back, the short tail up; the nose streams."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(heave=0.25))
    curve(anim, "neck", "rotation", x=-16 - NECK_LIFT + wave(3, RUN / 2, -0.3))
    curve(anim, "head", "rotation", x=6 + NECK_LIFT + wave(3, RUN / 2, -0.45))
    curve(anim, "nose", "rotation", x=4 + wave(7, RUN / 2, -0.5))
    curve(anim, "tail", "rotation", x=-40 + wave(8, RUN / 2, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=EAR_BACK + 6 + wave(5, RUN / 2, -0.2))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.5 s (a medium animal, a little smaller and
    quicker than the ibex's 1.75 s); the height by a third as much."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the nose a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1.25, 1.5, 0.3))
    curve(anim, "nose", "rotation", x=wave(2, 3.0, 0.02))


def gestures(mob):
    """Short one-shots the game plays at random on top of anything: an ear flicks back and out; the
    short tail flicks to the side."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, EAR_BACK), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.6, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 22, length=0.5))


GRAZE_LOOP = (1.4, 5.4)   # the hold: two tug and chew rounds of 2 s


def graze(mob):
    """Head down to the grass; the loop section: a tug of the head, then chewing with the jaw grinding
    and the nose bobbing, twice; up again with a swallow."""
    anim = mob.animation("graze", 6.6, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.0, GRAZING, lag=LATE)
    t.hold(until=5.6, lag={})
    t.at(6.5, REST, lag=LATE)
    round_ = lambda f: between(f, 1.25, 5.55, fade=0.15)
    tug = lambda s: -3 * np.maximum(0, np.sin(2 * np.pi * (s - 1.4) / 2.0)) ** 8   # one sharp tug each round
    t.add("head", "rotation", x=round_(lambda s: tug(s) + wave(1.2, 0.5, 0.1)(s)))
    t.add("jaw", "rotation", x=round_(lambda s: -4 + wave(4, 0.5)(s)))
    t.add("nose", "rotation", x=round_(wave(3, 0.5, -0.15)))
    return t.write()


ASLEEP = (3.6, 9.6)   # the sleep's loop section: two slow breaths of 3 s


def sleep(mob):
    """Down on the knees of the forelegs first, then the rump, the chin forward (the way in). Asleep on
    the belly: slow breathing and one ear twitch (the loop section). Then unhurried: the head comes up and
    looks round; it gets up rump first, then the front (the hurry stretch); a stretch, then a shake from
    head to tail."""
    anim = mob.animation("sleep", 16.6, "once")
    # Down until the chest's underside is 0.2 texel above the ground: 5.8 texels, the young's 6.8.
    drop = Pose(body=pos(0, -(BACK - SHAPES[FORM[0]]["chest"][1] - 0.2), 0))
    LYING, LYING_AWAKE = globals()["LYING"] | drop, globals()["LYING_AWAKE"] | drop
    t = Timeline(anim, ground=True, loose=("neck",), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.8, KNEEL, lag=LATE)
    t.at(1.8, LYING_AWAKE, lag=LATE)
    t.hold(until=2.1, lag={})
    t.at(3.1, LYING, lag=LATE)
    t.hold(until=9.9, lag={})                                             # asleep
    t.at(10.9, LYING_AWAKE, lag=LATE)                                    # wakes, the head comes up
    t.hold(until=12.2, lag={})
    t.at(13.0, KNEEL, lag=LATE)                                          # rump first
    t.at(13.8, REST, lag=LATE)                                           # stands
    t.at(14.5, STRETCH, lag=LATE)
    t.hold(until=14.9, lag={})
    t.at(15.3, REST, lag=LATE)
    t.hold(until=16.6, lag={})
    start = ASLEEP[0] - 0.3
    breath = lambda s: 0.12 * (1 - np.cos(2 * np.pi * (s - start) / 3))   # rises from the lying pose
    t.add("body", "position", y=between(breath, start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("head", "rotation", x=between(wave(0.8, 3, -0.35 - start / 3), start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("ear_left", "rotation", x=twitch(ASLEEP[0] + 3.8, -14))
    t.add("neck", "rotation", y=between(wave(14, 1.3, -10.9 / 1.3), 10.9, 12.2, fade=0.3))   # looks round
    shake_at = 15.35
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("nose", 16, 0.05), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1), ("tail", 14, 0.2)):
        shake = wave(amount, 0.22, -(delay + shake_at) / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.1, fade=0.1))
    return t.write()


LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 10, 0.34, 0.96   # texels, seconds: g = 8 * 10 / 0.62**2 = 208, as the ibex's


def arc(s):
    """The body's height in the leap: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def leap(mob):
    """The alarm leap: a short crouch, a stiff-legged spring straight up off all four feet with the
    body level, a short crouch on landing, ready to run."""
    anim = mob.animation("leap", 1.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.22, CROUCH, ease="out")
    t.at(TAKEOFF, PUSH, ease="in", lag=LATE)
    t.at(0.65, AIR, lag=LATE).at(TOUCHDOWN, LAND, lag=LATE)
    t.at(1.1, CROUCH, ease="out").at(1.38, REST)
    t.add("body", "position", y=arc)
    return t.write()
