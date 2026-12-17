"""The Alpine chamois (the main model: an adult in the summer coat).

Size: card 1.2 x 0.8 x 0.4 blocks -> about 19 long, 13 high at the back, 6 wide texels.
Real: shoulder 70-80 cm, head and body 110-130 cm; the head and horns stand above the back.

Part list (texels, w x h x l):
  body              chest 6x6x7, rump 6x5x6
    neck            4x6x4, slender and carried up
      head          skull 4x5x5, muzzle 2x3x3
        horn_right/left  3 boxes each: upright 1x4x1, hook back 1x1x2, tip down 1x1x1
        ear_right/left   1x3x1, pointed, leaning out
    front_leg_right/left  2x9x2 each
    hind_leg_right/left   2x9x2 each
    tail            2x2x1
    coat_winter_mane  plane 0x2x11 along the back, shown with the winter coat only
  18 boxes, 6 of them the horns, and the mane. The kid (form "young") is built from KID below:
  14 boxes, horn buds 1x1x1.

Proportion sheet (against the body length 13 = chest 7 + rump 6):
  head 8 long (skull + muzzle) = 0.62; vanilla heads are large against the body
  leg 7 visible under the chest = 0.54, against a body only 6 deep: leggier than the ibex
  (leg 9 / body 10 deep), the thin legs (2x2 against the ibex's 3x3) are a signature
  back top y 13 (card 0.8 block); skull y 16..21, horn tips y 25

Closest mobs: alpine_ibex (25 boxes, legs 3x3x9, head/body length 0.57, back 17),
red_deer. The chamois stays as blocky with fewer, slimmer boxes.

Signature features: the short upright horns hooked back at the tip, the slender neck and head
held high, the thin long legs. The white face with a black stripe through each eye is painted.

Face (front of the skull, 4 wide x 5 high, top row first; H horn base, E eye, M muzzle):
  H . . H   y 20   horn bases at x 1 and -2 (columns 3 and 0)
  . . . .   y 19
  E . . E   y 18   eyes on the skull's sides at y 18..19, the stripe runs from them to the muzzle
  . M M .   y 17   muzzle 2 wide (x -1..1), y 16..19, 3 long
  . M M .   y 16
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form (texels, w x h x l). leg: the legs' length; belly: the chest's underside; front:
# the chest's front face; horns: the horn's steps (size, corner relative to the skull's top front
# corner on the right) or a single bud. The kid of a few months stands 9 high at the back against 13
# (0.69; real kids about 50 cm against 75), on legs 7 long against 9 (leggier for its body), with a
# larger head for its body (6 of 9 long against 8 of 13), a short muzzle and horn buds.
ADULT = dict(leg=9, belly=7, front=-6, chest=(6, 6, 7), rump=(6, 5, 6), neck=(4, 6, 4), skull=(4, 5, 5), muzzle=(2, 3, 3),
             horns=(((1, 4, 1), (1, 0, 1)), ((1, 1, 2), (1, 3, 2)), ((1, 1, 1), (1, 2, 3))))
KID = dict(leg=7, belly=5, front=-4, chest=(6, 4, 5), rump=(6, 4, 4), neck=(4, 4, 3), skull=(4, 4, 4), muzzle=(2, 2, 2),
           horns=(((1, 1, 1), (1, 0, 1)),))
BODY = {None: ADULT, "young": KID}
COATS = (None, "winter")

# Lateral-sequence walk and a rotary gallop (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.08, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.225   # seconds a gallop stride: with swing 30 a 1.85 block stride, the plan's 8.2 blocks/s (#253)

FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
EAR_BACK = 18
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


def make_poses(hind_hips, front_hips, centre, f):
    """The poses for a body (offsets from rest), its positions scaled by f, the form's leg length
    against the adult's. On head, neck and body +x lifts the nose; on a leg +x swings the foot
    forward; on an ear +x tips its top back; on the tail -x lifts it."""
    P = lambda x, y, z: pos(x * f, y * f, z * f)
    ears_forward = Pose(ear_right=rot(-EAR_BACK), ear_left=rot(-EAR_BACK))
    alert = Pose(neck=rot(14), head=rot(-8), tail=rot(-20)) | ears_forward
    crouch = Pose(body=P(0, -1.5, 0), neck=rot(-8), head=rot(6)) | legs(P(0, 1.5, 0), P(0, 1.5, 0))
    lying = Pose(body=P(0, -6, 0), neck=rot(-10), head=rot(4), tail=rot(10),
                 ear_right=rot(EAR_BACK / 2), ear_left=rot(EAR_BACK / 2)) | folded(rot(-90) + P(0.5, -1, -4), rot(90) + P(-0.5, -1, 3))
    POSES.update({
        "alert": alert,
        "stamp_up": alert | Pose(front_leg_right=rot(22) + P(0, 1.5, 0)),
        "crouch": crouch,
        "launch": Pose(body=rot(24, about=hind_hips), neck=rot(-6), head=rot(-12), tail=rot(-20)) | legs(rot(40), rot(-44)),
        "air": Pose(body=rot(3, about=centre), neck=rot(-2), tail=rot(-30)) | legs(rot(-28), rot(22)),
        "reach": Pose(body=rot(-14, about=centre), neck=rot(8), head=rot(6), tail=rot(-25)) | legs(rot(30), rot(-25)),
        "land": Pose(body=rot(-12, about=front_hips), neck=rot(8), head=rot(4), tail=rot(-10)) | legs(rot(12), rot(-20)),
        "grazing": Pose(body=rot(-8, about=hind_hips), neck=rot(-115) + P(0, 0, -2), head=rot(35), tail=rot(-5))
                   | legs(rot(8) + P(0, 1.25, 0), rot(8)),
        "lying": lying,
        "kneel": Pose(body=rot(-28, about=hind_hips), neck=rot(22), head=rot(6), tail=rot(-10)) | folded(rot(-60) + P(0, -1.25, -3), rot(28)),
        "lying_awake": lying | Pose(neck=rot(4), head=rot(0)),
        "stretch": Pose(body=rot(-10, about=hind_hips), neck=rot(14), head=rot(8), tail=rot(-35)) | folded(rot(28) + P(0, 1.5, 0), rot(10)),
    })


make_poses((0, 8, 5), (0, 8, -4), (0, 10, 1), 1.0)   # the adult's, for `measure --pose`; build() remakes them per form


def build(form=None):
    """The main model (an adult in the summer coat), or the form "young" (the kid: small, leggy, a
    large head, a short muzzle, horn buds, a paler fuzzy coat). Every model has the winter coat as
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
    mane.add(Box("coat_winter_mane", (0, 2, chest_l + rump_l - 2))).at((0, top, front + 1))

    neck_y = top - 2
    neck = body.add(Part("neck", pivot=(0, top - 1, front + 1)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, neck_y, front - 2))

    neck_top = neck_y + neck_h
    head = neck.add(Part("head", pivot=(0, neck_top, front - 1)))
    skull_y, skull_z = neck_top - 1, front - 4
    head.add(Box("skull", size["skull"])).at((-skull_w // 2, skull_y, skull_z))
    head.add(Box("muzzle", size["muzzle"])).at((-muzzle_w // 2, skull_y, skull_z - muzzle_l))
    skull_top = skull_y + skull_h

    horn = head.add(Part("horn_right", pivot=(1, skull_top, skull_z + 1), rotation=(0, 0, -8)))
    for i, (box_size, (x, y, z)) in enumerate(size["horns"], 1):
        horn.add(Box(f"horn_{i}_right", box_size)).at((x, skull_top + y, skull_z + z))
    head.add(mirror(horn))

    ear = head.add(Part("ear_right", rotation=(0, 0, -50)))
    ear_box = ear.add(Box("ear_right", (1, 3, 1))).at((1, skull_top - 1, skull_z + 3))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides; the legs reach a texel into the chest and rump.
    for name, z in (("front_leg", front + 1), ("hind_leg", back - 3)):
        leg = Part(f"{name}_right", pivot=(2, leg_len - 1, z + 1))
        leg.add(Box(f"{name}_right", (2, leg_len, 2))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, top - 1, back)))
    tail.add(Box("tail", (2, 2, 1))).at((-1, top - 3, back))

    FIT["scale"] = leg_len / ADULT["leg"]
    make_poses((0, leg_len - 1, back - 2), (0, leg_len - 1, front + 2), (0, belly + 3, front + chest_l), FIT["scale"])
    for animate in (walk, run, breathe, sway, gestures, alert, graze, sleep, leap):
        animate(mob)

    name = "alpine_chamois" if form is None else f"alpine_chamois_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def walk(mob):
    """A light four-beat walk; the head nods after each front footfall, ears and tail late."""
    anim = mob.animation("walk", 0.9, "loop")
    result = gait.walk(mob, anim, GAIT, swing=24, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "neck", "rotation", x=wave(2, 0.45, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.45, -0.2), y=wave(2, 0.9, -0.05))
    curve(anim, "tail", "rotation", z=wave(6, 0.9, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.45, -0.3))
    return result


def run(mob):
    """Fleeing uphill at a gallop in long bounds: head level, ears back, tail up."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=30, body=gait.body_motion(heave=0.25, pitch=lambda t: 2 * np.sin(2 * np.pi * (t / RUN + 0.1))))
    curve(anim, "neck", "rotation", x=-10 + wave(3, RUN, -0.3))
    curve(anim, "head", "rotation", x=6 + wave(3, RUN, -0.45))
    curve(anim, "tail", "rotation", x=-40 + wave(8, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=EAR_BACK + wave(5, RUN, -0.2))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.5 s (smaller than the ibex's 1.75 s)."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the ears a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1.25, 1.5, 0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 3.0, 0.0))


def gestures(mob):
    """An ear flicks back; the short tail flicks to the side; the alarm whistle jerks the head up."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, EAR_BACK), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.6, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 22, length=0.5))
    anim = mob.animation("whistle", 0.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.05, REST)
    t.at(0.15, Pose(head=rot(10)), ease="out")
    t.at(0.4, REST, ease="settle", amount=0.1)
    t.hold(until=0.5)
    t.write()


def alert(mob):
    """Freezes: neck up, ears forward, tail up; two stamps of the right forefoot, still and listening
    (the loop section), relaxes."""
    anim = mob.animation("alert", 3.6, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.4, POSES["alert"], ease="out", lag=LATE)
    t.at(0.6, POSES["stamp_up"], ease="out").at(0.72, POSES["alert"], ease="in")
    t.at(0.9, POSES["stamp_up"], ease="out").at(1.02, POSES["alert"], ease="in")
    t.hold(until=2.8, lag={})
    t.at(3.5, REST, ease="in_out", lag=LATE)
    t.hold(until=3.6, lag={})
    t.write()


def graze(mob):
    """Head down to the grass; the loop section: tearing tugs, the neck sweeping slowly; up again."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.0, POSES["grazing"], lag=LATE)
    t.hold(until=5.0, lag={})
    t.at(5.9, REST, lag=LATE)
    t.add("head", "rotation", x=between(wave(5, 0.6), 1.2, 4.8))
    t.add("neck", "rotation", y=between(wave(5, 3.6, -1.2 / 3.6), 0.8, 5.2, fade=0.4))
    t.write()


ASLEEP = (3.4, 9.4)   # the sleep's loop section: two slow breaths


def sleep(mob):
    """Kneels on the forelegs, then lowers the rump; asleep with legs folded, slow breathing and an ear
    twitch (the loop section); the head comes up, rump first, a stretch."""
    anim = mob.animation("sleep", 15.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.9, POSES["kneel"], lag=LATE)
    t.at(1.9, POSES["lying_awake"], lag=LATE)
    t.hold(until=2.2, lag={})
    t.at(3.1, POSES["lying"], lag=LATE)
    t.hold(until=9.7, lag={})
    t.at(10.6, POSES["lying_awake"], lag=LATE)
    t.hold(until=11.2, lag={})
    t.at(12.0, POSES["kneel"], lag=LATE)
    t.at(12.8, REST, lag=LATE)
    t.at(13.5, POSES["stretch"], lag=LATE)
    t.hold(until=14.0, lag={})
    t.at(14.6, REST, lag=LATE)
    t.hold(until=15.0, lag={})
    start = ASLEEP[0] - 0.3
    breath = lambda s: 0.12 * (1 - np.cos(2 * np.pi * (s - start) / 3))
    t.add("body", "position", y=between(breath, start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("ear_left", "rotation", x=twitch(ASLEEP[0] + 4.2, -14))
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
