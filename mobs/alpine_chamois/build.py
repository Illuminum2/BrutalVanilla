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
  18 boxes, 6 of them the horns.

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

# The horn's steps from the skull up, then back and down (size, corner of the right one).
HORN = (((1, 4, 1), (1, 21, -9)), ((1, 1, 2), (1, 24, -8)), ((1, 1, 1), (1, 23, -7)))
LEG = (2, 9, 2)

# Lateral-sequence walk and a rotary gallop (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.08, 0.3), "fore_left": (0.45, 0.3), "fore_right": (0.55, 0.3)}

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward; on an ear +x tips its top back; on the tail -x lifts it.
HIND_HIPS, FRONT_HIPS = (0, 8, 5), (0, 8, -4)
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
EAR_BACK = 18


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


EARS_FORWARD = Pose(ear_right=rot(-EAR_BACK), ear_left=rot(-EAR_BACK))
ALERT = Pose(neck=rot(14), head=rot(-8), tail=rot(-20)) | EARS_FORWARD
STAMP_UP = ALERT | Pose(front_leg_right=rot(22) + pos(0, 1.5, 0))
CROUCH = Pose(body=pos(0, -1.5, 0), neck=rot(-8), head=rot(6)) | legs(pos(0, 1.5, 0), pos(0, 1.5, 0))
LAUNCH = Pose(body=rot(24, about=HIND_HIPS), neck=rot(-6), head=rot(-12), tail=rot(-20)) | legs(rot(40), rot(-44))
AIR = Pose(body=rot(3, about=(0, 10, 1)), neck=rot(-2), tail=rot(-30)) | legs(rot(-28), rot(22))
REACH = Pose(body=rot(-14, about=(0, 10, 1)), neck=rot(8), head=rot(6), tail=rot(-25)) | legs(rot(30), rot(-25))
LAND = Pose(body=rot(-12, about=FRONT_HIPS), neck=rot(8), head=rot(4), tail=rot(-10)) | legs(rot(12), rot(-20))
GRAZING = Pose(body=rot(-8, about=HIND_HIPS), neck=rot(-115) + pos(0, 0, -2), head=rot(35), tail=rot(-5)) | legs(rot(8) + pos(0, 1.25, 0), rot(8))
LYING = Pose(body=pos(0, -6, 0), neck=rot(-10), head=rot(4), tail=rot(10),
             ear_right=rot(EAR_BACK / 2), ear_left=rot(EAR_BACK / 2)) | folded(rot(-90) + pos(0.5, -1, -4), rot(90) + pos(-0.5, -1, 3))
KNEEL = Pose(body=rot(-28, about=HIND_HIPS), neck=rot(22), head=rot(6), tail=rot(-10)) | folded(rot(-60) + pos(0, -1.25, -3), rot(28))
LYING_AWAKE = LYING | Pose(neck=rot(4), head=rot(0))
STRETCH = Pose(body=rot(-10, about=HIND_HIPS), neck=rot(14), head=rot(8), tail=rot(-35)) | folded(rot(28) + pos(0, 1.5, 0), rot(10))
POSES = {"alert": ALERT, "stamp_up": STAMP_UP, "crouch": CROUCH, "launch": LAUNCH, "air": AIR, "reach": REACH,
         "land": LAND, "grazing": GRAZING, "lying": LYING, "kneel": KNEEL, "lying_awake": LYING_AWAKE,
         "stretch": STRETCH}
LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}


def build(form=None):
    mob = Model("alpine_chamois")

    body = mob.add(Part("body", pivot=(0, 10, 1)))
    body.add(Box("chest", (6, 6, 7))).at((-3, 7, -6))
    body.add(Box("rump", (6, 5, 6))).at((-3, 8, 1))

    neck = body.add(Part("neck", pivot=(0, 12, -5)))
    neck.add(Box("neck", (4, 6, 4))).at((-2, 11, -8))

    head = neck.add(Part("head", pivot=(0, 17, -7)))
    head.add(Box("skull", (4, 5, 5))).at((-2, 16, -10))
    head.add(Box("muzzle", (2, 3, 3))).at((-1, 16, -13))

    horn = head.add(Part("horn_right", pivot=(1, 21, -9), rotation=(0, 0, -8)))
    for i, (size, corner) in enumerate(HORN, 1):
        horn.add(Box(f"horn_{i}_right", size)).at(corner)
    head.add(mirror(horn))

    ear = head.add(Part("ear_right", rotation=(0, 0, -50)))
    ear_box = ear.add(Box("ear_right", (1, 3, 1))).at((1, 20, -7))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides; the legs reach a texel into the chest and rump.
    for name, z in (("front_leg", -5), ("hind_leg", 4)):
        leg = Part(f"{name}_right", pivot=(2, 8, z + 1))
        leg.add(Box(f"{name}_right", LEG)).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 12, 7)))
    tail.add(Box("tail", (2, 2, 1))).at((-1, 10, 7))

    for animate in (walk, run, breathe, sway, gestures, alert, graze, sleep, leap):
        animate(mob)

    mob.add_texture("alpine_chamois", texture.paint(mob))
    mob.add_texture("alpine_chamois_blink", texture.paint(mob, blink=True))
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
    anim = mob.animation("run", 0.45, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=28, body=gait.body_motion(heave=0.3, pitch=lambda t: 2 * np.sin(2 * np.pi * (t / 0.45 + 0.1))))
    curve(anim, "neck", "rotation", x=-10 + wave(3, 0.45, -0.3))
    curve(anim, "head", "rotation", x=6 + wave(3, 0.45, -0.45))
    curve(anim, "tail", "rotation", x=-40 + wave(8, 0.45, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=EAR_BACK + wave(5, 0.45, -0.2))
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
    t.at(0, REST).at(0.4, ALERT, ease="out", lag=LATE)
    t.at(0.6, STAMP_UP, ease="out").at(0.72, ALERT, ease="in")
    t.at(0.9, STAMP_UP, ease="out").at(1.02, ALERT, ease="in")
    t.hold(until=2.8, lag={})
    t.at(3.5, REST, ease="in_out", lag=LATE)
    t.hold(until=3.6, lag={})
    t.write()


def graze(mob):
    """Head down to the grass; the loop section: tearing tugs, the neck sweeping slowly; up again."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.0, GRAZING, lag=LATE)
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
    t.at(0, REST).at(0.9, KNEEL, lag=LATE)
    t.at(1.9, LYING_AWAKE, lag=LATE)
    t.hold(until=2.2, lag={})
    t.at(3.1, LYING, lag=LATE)
    t.hold(until=9.7, lag={})
    t.at(10.6, LYING_AWAKE, lag=LATE)
    t.hold(until=11.2, lag={})
    t.at(12.0, KNEEL, lag=LATE)
    t.at(12.8, REST, lag=LATE)
    t.at(13.5, STRETCH, lag=LATE)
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
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def leap(mob):
    """A quick jump between ledges: crouch, push off, legs gathered, reach, land on the front feet."""
    anim = mob.animation("leap", 1.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.25, CROUCH, ease="out")
    t.at(TAKEOFF, LAUNCH, ease="in", lag=LATE)
    t.at(0.7, AIR, lag=LATE).at(0.88, REACH, lag=LATE).at(TOUCHDOWN, LAND, lag=LATE)
    t.at(1.18, CROUCH, ease="out").at(1.48, REST)
    t.add("body", "position", y=arc)
    return t.write()
