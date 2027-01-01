"""The Alpine chamois (the main model: an adult in the summer coat).

Size: card 1.2 x 0.8 x 0.4 blocks -> about 19 long, 13 high at the back, 6 wide texels.
Real: shoulder 70-80 cm, head and body 110-130 cm; the head and horns stand above the back.

Part list (texels, w x h x l):
  body              chest 6x6x7, rump 6x5x6
    neck            4x4x9, slender: one sloped box rising forward at 55 degrees; it turns well inside the chest, so its
                    hidden end never comes up through the back when the head goes down
      head          skull 4x5x5, muzzle 2x3x3
        horn_right/left  3 boxes each, 1 thick: the upright 1x4x1, then the hook 1x2x1 and 1x2x1
        ear_right/left   1x3x1, leaning out
    front_leg_right/left  2x9x2 each, one straight box (a mob this small has no knees)
    hind_leg_right/left   2x9x2 each
    tail            2x2x1
    coat_winter_mane  a low ridge 2x1x11 along the back, shown with the winter coat only
  17 boxes, 6 of them the horns, and the mane. The kid (form "young") is built from KID below, its horns straight stubs.

Proportion sheet (against the body length 13 = chest 7 + rump 6):
  head 8 long (skull + muzzle) = 0.62; vanilla heads are large against the body
  leg 7 visible under the chest = 0.54, against a body only 6 deep: leggier than the ibex
  (leg 9 / body 10 deep), the thin legs (2x2 against the ibex's 3x3) are a signature
  back top y 13 (card 0.8 block); skull y 15..20, the horns' top y 26

Closest mobs: alpine_ibex (25 boxes, legs 3x3x9, head/body length 0.57, back 17),
red_deer. The chamois stays as blocky with fewer, slimmer boxes.

Signature features: the short upright horns hooked back at the tip, the slender neck and head
held high, the thin long legs. The white face with a black stripe through each eye is painted.

Face (front of the skull, 4 wide x 5 high, top row first; H horn base, E eye, M muzzle):
  H . . H   y 19   horn bases at x 1 and -2 (columns 3 and 0)
  . . . .   y 18
  E M M E   y 17   eyes on the skull's corners, in the stripe from the horn to the mouth
  . M M .   y 16   muzzle 2 wide (x -1..1), y 15..18, 3 long
  . M M .   y 15
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form (texels, w x h x l). leg: the legs' length; belly: the chest's underside; front:
# the chest's front face; horns: HORN's segments or a single stub. The kid of a few months stands 9 high at the back against 13
# (0.69; real kids about 50 cm against 75), on legs 7 long against 9 (leggier for its body), with a
# larger head for its body (6 of 9 long against 8 of 13), a short muzzle and stubs of horns. The neck is set out
# level: reach is its length in front of its pivot, the rest is hidden in the chest; skull_at: the skull's bottom and
# front from the neck's bottom and front. graze: the body's dip, the neck's and the head's angle from level at the grass;
# sleeping: the neck's and the head's with the chin on the ground.
# The horn from the foot up: (length, turn against the segment below), each 1 texel thick. It stands almost
# upright, then hooks back and down.
HORN = ((5, (3, 0, -8)), (2, (62, 0, 0)), (2, (62, 0, 0)))
STUB = ((3, (12, 0, -10)),)
ADULT = dict(leg=9, belly=7, front=-6, chest=(6, 6, 7), rump=(6, 5, 6), neck=(4, 4, 9), reach=7,
             skull=(4, 5, 5), skull_at=(0, -3), muzzle=(2, 3, 3), graze=(-6, -29, -62), sleeping=(-8, -6), horns=HORN)
KID = dict(leg=7, belly=5, front=-4, chest=(6, 4, 5), rump=(6, 4, 4), neck=(4, 3, 7), reach=6,
           skull=(4, 4, 4), skull_at=(-1, -2), muzzle=(2, 2, 2), graze=(-6, -20, -60), sleeping=(-4, -4), horns=STUB)
BODY = {None: ADULT, "young": KID}
COATS = (None, "winter")
NECK_LIFT = 55   # pitch: the neck's front up at rest; the head turns back by as much, so it is level

# Lateral-sequence walk and a rotary gallop (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}
RUN_DUTY, RUN_SWING = 0.24, 42   # a short duty and a long reach: the long bounds of a chamois
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.08, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.36   # seconds a gallop stride: near the plan's 8.2 blocks/s (#253) at 2.8 strides a second

FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
EAR_BACK = 28   # pitch: the ear's tip back
LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}
POSES = {}
FIT = {"scale": 1.0}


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


def make_poses(size):
    """The poses from a form's own measures (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x
    swings the foot forward; on an ear +x tips its top back; on the tail -x lifts it."""
    hip, front, back = size["leg"] - 1, size["front"], size["front"] + size["chest"][2] + size["rump"][2]
    hind_hips, front_hips = (0, hip, back - 2), (0, hip, front + 2)
    centre = (0, size["belly"] + 3, front + size["chest"][2])
    f = size["leg"] / ADULT["leg"]   # the form's size against the adult's
    P = lambda x, y, z: pos(x * f, y * f, z * f)
    dip, graze_neck, graze_head = size["graze"]
    ears_forward = Pose(ear_right=rot(-18), ear_left=rot(-18))
    alert = Pose(neck=rot(14), head=rot(-8), tail=rot(-20)) | ears_forward
    crouch = Pose(body=P(0, -1.5, 0), neck=rot(-8), head=rot(6)) | legs(P(0, 1.5, 0), P(0, 1.5, 0))
    # On the belly, all four legs straight forward along the ground: the forelegs under the chest with only the hooves
    # looking out, the hind legs along the flanks.
    down = size["belly"] - 0.3
    lift = 1.2 - hip + down
    neck, head = size["sleeping"]
    lying = Pose(body=pos(0, -down, 0), neck=rot(neck - NECK_LIFT), head=rot(head - neck + NECK_LIFT), tail=rot(6),
                 ear_right=rot(EAR_BACK / 2), ear_left=rot(EAR_BACK / 2)) | folded(
        rot(90) + pos(-0.3, lift, hip - 4), rot(90) + pos(0.6, lift, 2))
    # Front first, as all of them: the forelegs reach forward and the chest sinks, the rump still high.
    lean = np.degrees(np.arcsin(0.45 * hip / (back - front - 4)))
    POSES.update({
        "alert": alert,
        "stamp_up": alert | Pose(front_leg_right=rot(22) + P(0, 1.5, 0)),
        "crouch": crouch,
        "launch": Pose(body=rot(24, about=hind_hips), neck=rot(-6), head=rot(-12), tail=rot(-20)) | legs(rot(40), rot(-44)),
        "air": Pose(body=rot(3, about=centre), neck=rot(-2), tail=rot(-30)) | legs(rot(-28), rot(22)),
        "reach": Pose(body=rot(-14, about=centre), neck=rot(8), head=rot(6), tail=rot(-25)) | legs(rot(30), rot(-25)),
        "land": Pose(body=rot(-12, about=front_hips), neck=rot(8), head=rot(4), tail=rot(-10)) | legs(rot(12), rot(-20)),
        # The body leans forward about the hind hips and the neck turns down at the chest.
        "grazing": Pose(body=rot(dip, about=hind_hips), neck=rot(graze_neck - dip - NECK_LIFT),
                        head=rot(graze_head - graze_neck + NECK_LIFT), tail=rot(-dip)),
        "lying": lying,
        "kneel": Pose(body=rot(-lean, about=hind_hips), neck=rot(6), head=rot(lean - 6), tail=rot(-lean / 2)) | folded(rot(55 + lean), rot(lean)),
        "lying_awake": lying | Pose(neck=rot(4), head=rot(4)),
    })


make_poses(ADULT)   # the adult's, for `measure --pose`; build() remakes them per form


def build(form=None):
    """The main model (an adult in the summer coat), or the form "young" (the kid: small, leggy, a
    large head, a short muzzle, stubs of horns, a paler fuzzy coat). Every model has the winter coat as
    textures, with its mane along the back in the group coat_winter_mane."""
    mob = Model("alpine_chamois")
    size = BODY[form]
    leg_len, belly, front = size["leg"], size["belly"], size["front"]
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l) = size["chest"], size["rump"]
    (neck_w, neck_h, neck_l), (skull_w, skull_h, skull_l), (muzzle_w, muzzle_h, muzzle_l) = size["neck"], size["skull"], size["muzzle"]
    back = front + chest_l + rump_l
    top = belly + chest_h

    body = mob.add(Part("body", pivot=(0, belly + 3, front + chest_l)))
    body.add(Box("chest", size["chest"])).at((-chest_w // 2, belly, front))
    body.add(Box("rump", size["rump"])).at((-rump_w // 2, top - rump_h, front + chest_l))
    mane = body.add(Part("coat_winter_mane", pivot=(0, top, front + 1)))
    mane.add(Box("coat_winter_mane", (2, 2, chest_l + rump_l - 2))).at((-1, top - 1, front + 1))   # stands a texel out

    # The neck and what it carries are set out level here; NECK_LIFT raises them, and the head turns back.
    neck_y, neck_z = belly + (chest_h - neck_h + 1) // 2, front + 2 - size["reach"]
    neck = body.add(Part("neck", pivot=(0, neck_y + neck_h // 2, front + 2), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, neck_y, neck_z))

    head = neck.add(Part("head", pivot=(0, neck_y + 2, neck_z), rotation=(-NECK_LIFT, 0, 0)))
    skull_y, skull_z = neck_y + size["skull_at"][0], neck_z + size["skull_at"][1]
    head.add(Box("skull", size["skull"])).at((-skull_w // 2, skull_y, skull_z))
    head.add(Box("muzzle", size["muzzle"])).at((-muzzle_w // 2, skull_y, skull_z - muzzle_l))
    skull_top = skull_y + skull_h

    head.add(mirror(head.add(horn(size["horns"], skull_top, skull_z + 1))))

    ear = head.add(Part("ear_right", rotation=(0, 0, -50)))
    ear_box = ear.add(Box("ear_right", (1, 3, 1))).at((1, skull_top - 1, skull_z + 3))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides; the legs reach a texel into the chest and rump.
    for name, z in (("front", front + 1), ("hind", back - 3)):
        leg = body.add(Part(f"{name}_leg_right", pivot=(2, leg_len - 1, z + 1)))
        leg.add(Box(f"{name}_leg_right", (2, leg_len, 2))).at((1, 0, z))
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, top - 1, back)))
    tail.add(Box("tail", (2, 2, 1))).at((-1, top - 3, back))

    FIT["scale"] = leg_len / ADULT["leg"]
    make_poses(size)
    for animate in (walk, run, breathe, sway, gestures, alert, graze, sleep, leap):
        animate(mob)

    name = "alpine_chamois" if form is None else f"alpine_chamois_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def horn(segments, top, z):
    """The right horn, its foot a texel inside the skull's top: a chain of parts, each turned back on the
    upper front edge of the one below, so the outer curve runs on without a gap or a step."""
    length, turn = segments[0]
    root = Part("horn_right", pivot=(2, top, z), rotation=turn)
    root.add(Box("horn_1_right", (1, length, 1))).at((1, top - 1, z))
    parent, y = root, top - 1 + length
    for i, (length, turn) in enumerate(segments[1:], 2):
        part = parent.add(Part(f"horn_{i}_right", pivot=(2, y, z), rotation=turn))
        part.add(Box(f"horn_{i}_right", (1, length, 1))).at((1, y, z))
        parent, y = part, y + length
    return root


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
    """A light four-beat walk; the head nods once a stride, ears and tail late."""
    anim = mob.animation("walk", 0.9, "loop")
    result = gait.walk(mob, anim, GAIT, swing=24, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    calm_body(anim, 2)
    curve(anim, "neck", "rotation", x=-3 + wave(1.5, 0.9, -0.1))
    curve(anim, "head", "rotation", x=3 + wave(-1, 0.9, -0.1))
    curve(anim, "tail", "rotation", z=wave(6, 0.9, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 0.9, -0.3))
    return result


def run(mob):
    """Fleeing uphill at a gallop in long bounds: the body rocks once a stride and the neck turns against
    it, so the head stays level; ears back, tail up."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, lift=2 * FIT["scale"],
                       body=gait.body_motion(pitch=wave(2.5, RUN, 0.1), heave=wave(0.35 * FIT["scale"], RUN, 0.35)))
    calm_body(anim, 1)
    curve(anim, "neck", "rotation", x=-16 + wave(-3.5, RUN, 0.1))
    curve(anim, "head", "rotation", x=16 + wave(0.8, RUN, 0.1))
    curve(anim, "tail", "rotation", x=-40 + wave(8, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=EAR_BACK + wave(4, RUN, -0.2))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.5 s (smaller than the ibex's 1.75 s)."""
    anim = mob.animation("breathe", 1.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the ears a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(5, 6.0))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(2, 6.0, 0.02))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """An ear flicks back; the short tail flicks to the side; the alarm whistle jerks the head up."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, EAR_BACK, 0.35), z=flick(0.03, 8 * sign, 0.35))
    anim = mob.animation("tail_swish", 0.6, "once")
    curve(anim, "tail", "rotation", z=flick(0.03, 22, 0.55))
    anim = mob.animation("whistle", 0.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.05, REST)
    t.at(0.15, Pose(head=rot(10)), ease="out")
    t.at(0.4, REST, ease="settle", amount=0.1)
    t.hold(until=0.5)
    t.write()


def alert(mob):
    """Freezes: neck up, ears forward, tail up; one stamp of the right forefoot, still and listening
    (the loop section), relaxes."""
    anim = mob.animation("alert", 3.2, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.4, POSES["alert"], ease="out", lag=LATE)
    t.at(0.6, POSES["stamp_up"], ease="out").at(0.72, POSES["alert"], ease="in")
    t.hold(until=2.4, lag={})
    t.at(3.1, REST, ease="in_out", lag=LATE)
    t.hold(until=3.2, lag={})
    t.write()


GRAZE = (1.2, 2.6)    # the loop section: one tug at the grass


def graze(mob):
    """Head down to the grass; the loop section: the head tugs once at the tuft; up again."""
    anim = mob.animation("graze", 3.8, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.0, POSES["grazing"], lag=LATE)
    t.hold(until=GRAZE[1] + 0.05, lag={})
    t.at(3.7, REST, lag=LATE)
    t.add("head", "rotation", x=once(GRAZE, 5))
    t.write()


ASLEEP = (3.4, 6.4)   # the sleep's loop section: one slow breath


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
    t.write()


LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 12, 0.4, 1.0   # texels, seconds


def arc(s):
    """The body's height in the leap: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * FIT["scale"] * (1 - ((s - TAKEOFF - half) / half) ** 2))


def leap(mob):
    """A quick jump between ledges: crouch, push off, legs gathered, reach, land on the front feet."""
    anim = mob.animation("leap", 1.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.25, POSES["crouch"], ease="out")
    t.at(TAKEOFF, POSES["launch"], ease="in", lag=LATE)
    t.at(0.7, POSES["air"], lag=LATE).at(0.88, POSES["reach"], lag=LATE).at(TOUCHDOWN, POSES["land"], lag=LATE)
    t.at(1.18, POSES["crouch"], ease="out").at(1.48, REST)
    t.add("body", "position", y=arc)
    return t.write()
