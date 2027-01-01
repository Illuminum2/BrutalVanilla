"""The saiga antelope (the main model: the adult male).

Size: real head and body 1.0-1.4 m, shoulder 0.61-0.81 m (Wikipedia). Card 1.3 x 0.75 x 0.4 blocks
-> about 21 long (head and body, without the tail), 12 high at the back, 6 wide texels. Smaller than
the ibex in life (shoulder about 0.9 m; our ibex is 17 high at the back), so lower here too.

Part list (texels, w x h x l):
  body              chest 6x6x6, rump 6x5x6 (a deeper chest, the back level at y 12)
    neck            4x4x8, short and thick, rising forward at 42 degrees from the middle of the chest, its front end
                    sunk in the skull; the head turned back level
      head          skull 4x5x4
        nose        4x3x2, the swollen nose in front of the skull, hanging a little
        horn_right/left   3 boxes each, 1 thick: 4, 3 and 2 long, each turned on the one below (a lyre as long as the
                          head: out and back, upright, in again)
        jaw         2x1x2 under the nose, opens at the grass; the nostrils on its underside
        ear_right/left    2x2x1 each, at the top corners of the skull
      coat_winter_mane    2x2x6 under the neck, only in the winter coat
    front_leg_right/left  2x8x2 each, one straight box (a mob this small has no knees)
    hind_leg_right/left   2x8x2 each
    tail            2x3x1, short, hanging
  19 boxes, 6 of them the horns, and the mane.

Proportion sheet (against the body length 12 = chest 6 + rump 6):
  head 6 long (skull 4 + nose 2) = 0.5; vanilla heads are large against the body (cow 8/18 = 0.44)
  leg 6 visible under the chest, 7 under the rump = 0.5 to 0.58 (the real leg is about half the shoulder height); slimmer than the ibex (3x3): 2x2
  back y 12 (0.75 block); skull top y 15, nose y 10..13: the head carried low, about at back height
  head and body z -14..7 = 21 texels = 1.31 blocks (real up to 1.4 m)

Signature features: the swollen hanging nose (a box and a part of its own), the amber lyre horns,
the slim legs under a barrel body.

Face (front of the skull, 4 wide x 5 high, and the nose in front of it; top row first;
H horn base, E eye on the skull's side, N nose, J jaw):
  H . . H     y 14   horn bases at x 1 and -2 (one texel each), z -11 and -10
  E . . E     y 13   eyes on the skull's sides at y 13, z -10 (the skull's front two texels)
  N N N N     y 12   nose 4 wide, y 10..13, 2 long in front of the skull
  N N N N     y 11
  N N N N     y 10
  . J J .     y 9    jaw 2 wide under the nose; the nostrils on its underside's front row, x -1 and 0
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BACK = 12            # top of the body, texels
CHEST = (6, 6, 6)    # w x h x l
RUMP = (6, 5, 6)
HIP = 8              # height of the legs, which reach into the body; 2x2 texels thick
NOSE = (4, 3, 2)     # w x h x l; note 2: smaller than the first 4x4x3
# The forms' own measures (behaviour.md, Forms and coats): the female has a smaller nose; the young
# a short nose, a shallower and shorter body on the same legs (so the legs look long) and the same
# head (so it looks large). Neither has horns. The game scales the young down.
SHAPES = {
    None: {"chest": CHEST, "rump": RUMP, "nose": NOSE},
    "female": {"chest": CHEST, "rump": RUMP, "nose": (4, 2, 2)},
    "young": {"chest": (6, 5, 6), "rump": (6, 4, 4), "nose": (4, 2, 1)},
}
# The horn, a lyre as long as the head: from the foot up (length, depth, turn against the segment below).
# It leaves the skull leaning out and back, bends upright and closes in again; the female and young have none.
HORN = ((4, 1, (16, 0, -30)), (3, 1, (0, 4, 34)), (2, 1, (-18, 4, 26)))
NECK = (4, 4, 8)     # w x h x l, 2 of its length behind its pivot
NECK_LIFT = 42   # pitch: the neck's front up (owner pass); poses that lower the neck take it off the neck and give it back to the head


def build(form=None):
    """The main model (the adult male), or a form: "female" (no horns, a smaller nose) or "young"
    (no horns, a short nose, a shorter body on long legs). Every model has the winter coat as a texture,
    with its mane under the neck in a coat_winter_* group."""
    mob = Model("saiga_antelope")
    shape = SHAPES[form]
    chest_size, rump_size, nose_size = shape["chest"], shape["rump"], shape["nose"]
    end = 1 + rump_size[2]   # the back end of the body: z 7, the young's 5

    body = mob.add(Part("body", pivot=(0, 9, 1)))
    body.add(Box("chest", chest_size)).at((-3, BACK - chest_size[1], -5))
    body.add(Box("rump", rump_size)).at((-3, BACK - rump_size[1], 1))

    # The neck rises forward at NECK_LIFT; the head turns back by as much, so it stays level.
    neck = body.add(Part("neck", pivot=(0, 9, -4), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", NECK)).at((-NECK[0] // 2, 7, -10))

    head = neck.add(Part("head", pivot=(0, 10, -9), rotation=(-NECK_LIFT, 0, 0)))
    head.add(Box("skull", (4, 5, 4))).at((-2, 7, -13))

    nose = head.add(Part("nose", pivot=(0, 10, -13)))
    nose.add(Box("nose", nose_size)).at((-2, 10 - nose_size[1], -13 - nose_size[2]))

    jaw = head.add(Part("jaw", pivot=(0, 10 - nose_size[1], -13)))
    jaw.add(Box("jaw", (2, 1, nose_size[2]))).at((-1, 9 - nose_size[1], -13 - nose_size[2]))   # as long as the nose
    fur = neck.add(Part("coat_winter_mane", pivot=(0, 7, -4)))
    fur.add(Box("coat_winter_mane", (2, 2, 6))).at((-1, 5, -10))

    if form is None:
        head.add(mirror(head.add(horn(12))))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).at((2, 10, -10))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides and its ends, the tops sunk into the body.
    for end_name, z in (("front", -5), ("hind", end - 2)):
        leg = body.add(Part(f"{end_name}_leg_right", pivot=(2, HIP, z + 1)))
        leg.add(Box(f"{end_name}_leg_right", (2, HIP, 2))).at((1, 0, z))
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, BACK, end)))
    tail.add(Box("tail", (2, 3, 1))).at((-1, BACK - 3, end))

    make_poses(form)
    for animate in (walk, trot, run, breathe, sway, gestures, graze, sleep, leap):
        animate(mob)

    name = "saiga_antelope" if form is None else f"saiga_antelope_{form}"
    for coat in (None, "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def horn(top):
    """The right horn, its foot a texel inside the skull's top: a chain of parts, each turned in on the upper
    outer edge of the one below, so the outer curve runs on without a gap or a step."""
    length, depth, turn = HORN[0]
    root = Part("horn_right", pivot=(1, top, -12), rotation=turn)
    root.add(Box("horn_1_right", (1, length, depth))).at((1, top - 1, -12))
    parent, y = root, top - 1 + length
    for i, (length, depth, turn) in enumerate(HORN[1:], 2):
        part = parent.add(Part(f"horn_{i}_right", pivot=(2, y, -12), rotation=turn))
        part.add(Box(f"horn_{i}_right", (1, length, depth))).at((1, y, -12))
        parent, y = part, y + length
    return root


# Gaits (behaviour.md, Gait). Every table begins with the left hind foot, so the game's fades between
# them keep the legs in step.
WALK = {"hind_left": (0.0, 0.6), "fore_left": (0.25, 0.6), "hind_right": (0.5, 0.6), "fore_right": (0.75, 0.6)}
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
RUN_DUTY, RUN_SWING = 0.24, 36   # a short duty and a long reach: a 2.8 block stride
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.27   # seconds a gallop stride: the plan's 10.3 blocks/s (#253) at 3.7 strides a second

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


# Per form, angles from level: grazing the body's dip, the neck's and the head's; asleep the neck's.
GRAZE = {None: (-3, -28, -44), "female": (-3, -34, -50), "young": (-6, -40, -57)}
SLEEP_NECK = {None: -2, "female": -12, "young": 1}
POSES = {}


def make_poses(form):
    """The poses of a form (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
    forward; on an ear +x tips its top back; on the tail -x lifts it."""
    belly, end = BACK - SHAPES[form]["chest"][1], 1 + SHAPES[form]["rump"][2]
    hind_hips, centre = (0, HIP, end - 1), (0, 9, 1)
    dip, graze_neck, graze_head = GRAZE[form]
    # On the belly, all four legs straight forward along the ground: the forelegs under the chest with only the hooves
    # looking out, the hind legs along the flanks. The winter mane is pushed up into the neck.
    down, asleep = belly - 0.3, SLEEP_NECK[form]
    lift = 1.2 - HIP + down
    lying = Pose(body=pos(0, -down, 0), neck=rot(asleep - NECK_LIFT), head=rot(NECK_LIFT - asleep), tail=rot(6),
                 ear_right=rot(0, 0, -12), ear_left=rot(0, 0, 12), coat_winter_mane=pos(0, 1.9, 0)) | folded(
        rot(90) + pos(-0.3, lift, 5), rot(90) + pos(0.6, lift, 1))
    # Front first, as all of them: the forelegs reach forward and the chest sinks, the rump still (or already) high.
    lean = np.degrees(np.arcsin(0.45 * HIP / (end + 3)))
    # The alarm leap: a short crouch, all four legs push off together and stay stiff, the body level;
    # the head stays level, nose, ears and tail late.
    POSES.update({
        # The body leans forward about the hind hips and the neck turns down at the chest.
        "grazing": Pose(body=rot(dip, about=hind_hips), neck=rot(graze_neck - dip - NECK_LIFT),
                        head=rot(graze_head - graze_neck + NECK_LIFT), tail=rot(-dip)),
        "lying": lying,
        "lying_awake": lying | Pose(neck=rot(-6), head=rot(6), coat_winter_mane=pos(0, 0, 0)),
        "kneel": Pose(body=rot(-lean, about=hind_hips), neck=rot(6), head=rot(lean - 6), tail=rot(-lean / 2)) | folded(
            rot(55 + lean), rot(lean)),
        "crouch": Pose(body=pos(0, -1.5, 0), neck=rot(-6), head=rot(4)) | legs(pos(0, 1.5, 0), pos(0, 1.5, 0)),
        "push": Pose(body=rot(4, about=centre), neck=rot(6), head=rot(-4), tail=rot(-30), ear_right=rot(-10), ear_left=rot(-10)) | legs(rot(-8), rot(-12)),
        "air": Pose(body=rot(-2, about=centre), neck=rot(2), head=rot(-2), tail=rot(-35), ear_right=rot(-14), ear_left=rot(-14)) | legs(rot(6), rot(-4)),
        "land": Pose(body=rot(-3, about=centre), neck=rot(-4), head=rot(4), tail=rot(-20)) | legs(rot(8), rot(-6)),
    })


make_poses(None)   # the adult's, for `measure --pose`; build() remakes them per form


def take(anim, part, channel):
    """A part's keyed curves x, y and z, taken out of the clip so that they can be keyed again."""
    keys = sorted((float(t), tuple(v)) for (p, c, t), (v, _) in anim.keys.items() if (p, c) == (part, channel))
    anim.keys = {k: v for k, v in anim.keys.items() if k[:2] != (part, channel)}
    times, values = [t for t, _ in keys], np.array([v for _, v in keys], dtype=float)
    return [Curve(lambda t, a=a: np.interp(t, times, values[:, a])) for a in range(3)]


def calm_body(anim, rounds):
    """gait.walk carries the body on the mean height of the legs, which jerks at every footfall. The body keeps only the
    slow part, `rounds` swings a cycle; the legs take over the rest, so the feet stay where they were."""
    x, y, z = take(anim, "body", "position")
    t = np.linspace(0, anim.length, 241)
    spectrum = np.fft.rfft(y(t)[:-1])
    spectrum[rounds + 1:] = 0
    slow = np.fft.irfft(spectrum, 240)
    level = Curve(lambda s: np.interp(s, t, np.append(slow, slow[0])))
    curve(anim, "body", "position", x=x, y=level, z=z)
    for leg in FEET:
        leg_x, leg_y, leg_z = take(anim, leg, "position")
        curve(anim, leg, "position", x=leg_x, y=leg_y + y - level, z=leg_z)


def walk(mob):
    """A calm four-beat walk, the head carried a little low; the head nods once a stride,
    the nose swings late, the ears and the short tail barely move."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=22, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    calm_body(anim, 2)
    curve(anim, "neck", "rotation", x=-3 + wave(1.5, 1.0, -0.1))
    curve(anim, "head", "rotation", x=3 + wave(-1, 1.0, -0.1))
    curve(anim, "nose", "rotation", x=wave(4, 1.0, -0.3))
    curve(anim, "tail", "rotation", z=wave(4, 1.0, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, 1.0, -0.3))
    return result


def trot(mob):
    """Hurrying on diagonal pairs, the head low and the nose bouncing late."""
    anim = mob.animation("trot", 0.6, "loop")
    result = gait.walk(mob, anim, TROT, swing=24, body=gait.body_motion(heave=0.25, pitch=0.4))
    calm_body(anim, 2)
    curve(anim, "neck", "rotation", x=-18 + wave(1, 0.6, -0.1))
    curve(anim, "head", "rotation", x=13 + wave(-1, 0.6, -0.1))
    curve(anim, "nose", "rotation", x=wave(4, 0.6, -0.3))
    curve(anim, "tail", "rotation", x=-10 + wave(5, 0.6, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=EAR_BACK / 2 + wave(3, 0.6, -0.3))
    return result


def run(mob):
    """Fleeing at a gallop: the body rocks once a stride and the neck turns against it, so the head stays
    level, low and forward; ears back, the short tail up; the nose streams."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, lift=2,
                       body=gait.body_motion(pitch=wave(2, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    calm_body(anim, 1)
    curve(anim, "neck", "rotation", x=-22 + wave(-3, RUN, 0.1))
    curve(anim, "head", "rotation", x=14 + wave(0.5, RUN, 0.1))
    curve(anim, "nose", "rotation", x=4 + wave(4, RUN, -0.2))
    curve(anim, "tail", "rotation", x=-40 + wave(8, RUN, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=EAR_BACK + 6 + wave(3, RUN, -0.2))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.5 s (a medium animal, a little smaller and
    quicker than the ibex's 1.75 s); the height by a third as much."""
    anim = mob.animation("breathe", 1.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the nose a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(4, 6.0))
    curve(anim, "nose", "rotation", x=wave(2, 6.0, 0.02))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """Short one-shots the game plays at random on top of anything: an ear flicks back and out; the
    short tail flicks to the side."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, EAR_BACK, 0.35), z=flick(0.03, 8 * sign, 0.35))
    anim = mob.animation("tail_swish", 0.6, "once")
    curve(anim, "tail", "rotation", z=flick(0.03, 22, 0.55))


TUG = (1.2, 2.6)      # the graze's loop section: one tug at the grass
ASLEEP = (3.4, 6.4)   # the sleep's loop section: one slow breath


def graze(mob):
    """Head down to the grass; the loop section: the jaw opens, the head tugs once at the tuft, the nose follows; up
    again."""
    anim = mob.animation("graze", 3.8, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.0, POSES["grazing"], lag=LATE)
    t.hold(until=TUG[1] + 0.05, lag={})
    t.at(3.7, REST, lag=LATE)
    t.add("head", "rotation", x=once(TUG, 5))
    t.add("nose", "rotation", x=once((TUG[0] + 0.3, TUG[1]), -6))
    t.add("jaw", "rotation", x=once((TUG[0], TUG[0] + 0.7), -10))
    return t.write()


def sleep(mob):
    """The chest goes down first with the forelegs reaching forward, then the rump, the head last. Asleep on the belly,
    the chin on the ground: one slow breath (the loop section). The head comes up and looks to one side; up again rump
    first, then the front (the card's hurry stretch)."""
    anim = mob.animation("sleep", 10.2, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.9, POSES["kneel"], lag=LATE)
    t.at(1.8, POSES["lying_awake"], lag=LATE)
    t.hold(until=2.1, lag={})
    t.at(3.1, POSES["lying"], lag=LATE)
    t.hold(until=ASLEEP[1] + 0.1, lag={})
    t.at(7.5, POSES["lying_awake"], lag=LATE)
    t.hold(until=8.4, lag={})
    t.at(9.3, POSES["kneel"], lag=LATE)
    t.at(10.1, REST, lag=LATE)
    t.add("body", "position", y=once(ASLEEP, 0.2))
    t.add("neck", "rotation", y=flick(7.2, 18, 1.4))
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
    t.at(0, REST).at(0.22, POSES["crouch"], ease="out")
    t.at(TAKEOFF, POSES["push"], ease="in", lag=LATE)
    t.at(0.65, POSES["air"], lag=LATE).at(TOUCHDOWN, POSES["land"], lag=LATE)
    t.at(1.1, POSES["crouch"], ease="out").at(1.38, REST)
    t.add("body", "position", y=arc)
    return t.write()
