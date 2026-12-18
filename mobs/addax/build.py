"""The addax (the main model: the adult male).

Size: real shoulder height 1.05-1.15 m, head and body 1.2-1.3 m (Wikipedia). The ibex (shoulder
about 0.9 m) has its back at 17 texels, the red deer (1.2 m) at 22: both near real height, the body
a little shorter than life. The addax keeps that: back at 18 texels (1.13 blocks), body 16 long.
Card 1.6 x 1.1 x 0.5 blocks -> about 26 long with the head, 18 high at the back, 8 wide.

Part list (texels, w x h x l):
  body              chest 8x10x9, rump 8x8x7 (the back a texel lower over the rump)
    neck            base 6x5x4 at the shoulders, upper 4x5x4 to the head; tipped forward 25 degrees
      head          skull 6x6x6, muzzle 4x4x4 (blunt and broad, as the real one)
        horn_right/left   base 2x4x2; horn_mid 1x6x1 and horn_tip 1x5x1 (each a texel inside the one below), each turned in and
                          out again: the loose spiral as a zigzag, 13 long (about 0.8 m)
        ear_right/left    3x2x1, held out sideways, drooping a little
    front_leg_right/left  3x10x3 (8 below the chest)
    hind_leg_right/left   3x11x3 (9 below the rump)
    tail            2x6x1, hanging; the black tuft is painted
  19 boxes; the ibex has 25, the red deer 31. Forehead tuft, the white X, the neck mane and the
  broad hooves are painted.

Proportion sheet (against the body length 16 = chest 9 + rump 7):
  head 10 long (skull + muzzle) = 0.63; ibex 0.57: vanilla heads are large
  legs 8 to 9 visible = 0.5 to 0.56; ibex 0.5 to 0.57; red deer 0.6 to 0.7: the addax is
  short-legged and stocky for an antelope
  leg thickness 3x3 as the ibex and the red deer's front legs
  horns: 13 long = 0.8 of the body, sweeping up and back from the forehead

Signature features: the long, slender, twisted horns; the pale, stocky body on short legs; the
dark forehead tuft and white X on the face (painted).

Face (front of the skull above the muzzle, 6 wide x 6 high, top row first; H horn base on top,
T the brown tuft, W the white band, E eye on the side, M the muzzle's top in front):
  H H T T H H   y 24   horn bases at x 1..3 and -3..-1 on the skull's top
  . T T T T .   y 23   the tuft runs down between the eyes
  E W T T W E   y 22   eyes at x 2..3 and -3..-2 (on the sides, the front column)
  . W . . W .   y 21   the white band from the tuft to the cheeks
  . M M M M .   y 20   the muzzle 4 wide, x -2..2, y 19..23, 4 long; the X painted on its front
  . M M M M .   y 19
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The horn's three pieces: (name, size, rotation of the piece's part) from the base up.
HORN_BASE_TILT = (75, 0, -12)   # back from the forehead and out (in the head, which points down)
HORN = (("horn", (2, 4, 2), None), ("horn_mid", (1, 6, 1), (-8, 0, 16)), ("horn_tip", (1, 5, 1), (-6, 0, -18)))
NECK_TILT = -25
HEAD_TILT = -8


def horn():
    """The right horn: a base on the skull and two thinner pieces, each a part turned at its foot."""
    root = Part("horn_right", pivot=(2, 25, -9), rotation=HORN_BASE_TILT)
    root.add(Box("horn_right", HORN[0][1])).at((1, 25, -10))
    parent, top = root, 25 + HORN[0][1][1]
    for name, size, rotation in HORN[1:]:
        top -= 1   # each piece sinks a texel into the one below, so the joint stays closed when it turns
        part = parent.add(Part(f"{name}_right", pivot=(2, top, -9), rotation=rotation))
        part.add(Box(f"{name}_right", size)).at((2, top, -9))
        parent, top = part, top + size[1]
    return root


# Each form's boxes: (size, corner) per box, pivots, the legs as (size, front z); the calf
# (form "young") has a larger head and longer legs for its size, a short neck and no horns.
SHAPES = {
    None: dict(body=(0, 13, 0), chest=((8, 10, 9), (-4, 8, -8)), rump=((8, 8, 7), (-4, 9, 1)),
               neck_pivot=(0, 15, -7), neck=((6, 5, 4), (-3, 12, -10)), neck_upper=((4, 5, 4), (-2, 16, -10)),
               head=(0, 21, -8), skull=((6, 6, 6), (-3, 19, -12)), muzzle=((4, 4, 4), (-2, 19, -16)),
               ear_pivot=(3, 23, -7), ear=((3, 2, 1), (2, 23, -8)),
               front_leg=((3, 10, 3), -7), hind_leg=((3, 11, 3), 4),
               tail_pivot=(0, 16, 8), tail=((2, 6, 1), (-1, 10, 8)), horns=True),
    "young": dict(body=(0, 10, 0), chest=((6, 7, 6), (-3, 7, -5)), rump=((6, 6, 5), (-3, 7, 1)),
                  neck_pivot=(0, 12, -5), neck=((4, 4, 4), (-2, 10, -7)), neck_upper=((4, 4, 3), (-2, 13, -7)),
                  head=(0, 17, -6), skull=((6, 5, 5), (-3, 16, -9)), muzzle=((4, 3, 3), (-2, 16, -12)),
                  ear_pivot=(3, 19, -5), ear=((3, 2, 1), (2, 19, -6)),
                  front_leg=((2, 9, 2), -4), hind_leg=((2, 9, 2), 3),
                  tail_pivot=(0, 13, 6), tail=((2, 4, 1), (-1, 9, 6)), horns=False),
}


def build(form=None):
    """The main model (the adult male) or the form "young" (the calf). Every model has the winter
    coat as a texture."""
    shape = SHAPES[form]
    mob = Model("addax")

    body = mob.add(Part("body", pivot=shape["body"]))
    for name in ("chest", "rump"):
        body.add(Box(name, shape[name][0])).at(shape[name][1])

    neck = body.add(Part("neck", pivot=shape["neck_pivot"], rotation=(NECK_TILT, 0, 0)))
    neck.add(Box("neck", shape["neck"][0])).at(shape["neck"][1])                     # broad where it leaves the shoulders
    neck.add(Box("neck_upper", shape["neck_upper"][0])).at(shape["neck_upper"][1])   # up to the head, its back flush with the skull's

    head = neck.add(Part("head", pivot=shape["head"], rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", shape["skull"][0])).at(shape["skull"][1])
    head.add(Box("muzzle", shape["muzzle"][0])).at(shape["muzzle"][1])

    if shape["horns"]:
        right = head.add(horn())
        head.add(mirror(right))

    ear = head.add(Part("ear_right", pivot=shape["ear_pivot"], rotation=(0, 0, -15)))
    ear.add(Box("ear_right", shape["ear"][0])).at(shape["ear"][1])   # a texel inside the skull
    head.add(mirror(ear))

    # Flush with the body's sides, one texel in from its ends; the adult's are 3 wide and deep, so
    # their pivot sits half a texel off the middle to stay on whole texels.
    for name in ("front_leg", "hind_leg"):
        size, z = shape[name]
        leg = Part(f"{name}_right", pivot=(2, size[1], z + 1))
        leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=shape["tail_pivot"]))
    tail.add(Box("tail", shape["tail"][0])).at(shape["tail"][1])   # flat on the rump's back

    POSE.clear()
    POSE.update(poses(shape))
    for animate in (walk, trot, run, breathe, sway, gestures, graze, sleep):
        animate(mob)

    name = "addax" if form is None else f"addax_{form}"
    for coat in (None, "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# Gaits (behaviour.md, Gait). Every gait's cycle begins with the left hind foot landing.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
RUN_DUTY, RUN_SWING = 0.25, 24
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY),
          "fore_right": (0.55, RUN_DUTY)}
TROT_LENGTH, RUN_LENGTH = 0.7, 0.333   # run: stride 2.3 blocks, the plan's 6.9 blocks/s (#253)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward. Turning the body about a hip and the legs there back by the same angle keeps those feet put.
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}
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


def poses(shape):
    """The poses from a form's own measures: the hips, the height of the belly, the legs' length
    (the adult's numbers scaled by the form's front leg length)."""
    hind_size, hind_z = shape["hind_leg"]
    hips = (0, hind_size[1], hind_z + 1)
    k = shape["front_leg"][0][1] / 10                       # the adult's front leg is 10 long
    belly = min(shape["chest"][1][1], shape["rump"][1][1])  # the body's lowest y at rest
    reach = 1.3 if shape["horns"] else 0.3                  # how far the neck drops to bring the muzzle to the grass
    # Head down to the grass: the neck takes most of the bend, the head tips the nose to the ground,
    # the body leans a little forward about the hind hips; all four feet stay put (planted).
    grazing = Pose(body=rot(-9, about=hips), neck=rot(-80) + pos(0, -reach, -1.5), head=rot(18), tail=rot(-5)) | legs(
        rot(9) + pos(0, 1.45 * k, 0), rot(9))
    # A bovid lies down front first: kneeling on the forelegs, the rump still high.
    kneel = Pose(body=rot(-28, about=hips), neck=rot(20), head=rot(6), tail=rot(-8)) | folded(
        rot(-60) + pos(-0.25, -1.3 * k, -4.2 * k), rot(28))
    # On the belly, legs folded under the body: forelegs back, hind legs forward, slid apart along the
    # body so they do not cross, and a little sideways so no faces are flush.
    lying = Pose(body=pos(0, 0.4 - belly, 0), neck=rot(8), head=rot(-6), tail=rot(10),
                 ear_right=rot(0, 0, -12), ear_left=rot(0, 0, 12)) | folded(
        rot(-90) + pos(-0.5, -1.2 * k, -4.6 * k), rot(90) + pos(0.9, -0.2, 2.6 * k))
    lying_awake = lying | Pose(neck=rot(16), head=rot(2), ear_right=rot(0), ear_left=rot(0))
    stretch = Pose(body=rot(-8, about=hips), neck=rot(14), head=rot(8), tail=rot(-30)) | folded(
        rot(26) + pos(0, 1.75 * k, 0), rot(8))
    return {"grazing": grazing, "kneel": kneel, "lying": lying, "lying_awake": lying_awake, "stretch": stretch}


POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
POSE = {}                     # the poses of the model being built


def walk(mob):
    """A calm lateral-sequence walk; the head nods after each front footfall, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=18, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "neck", "rotation", x=wave(2, 0.5, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.2), y=wave(2, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.3))
    return result


def trot(mob):
    """Hurrying away on diagonal pairs: the body bounces, the head held steady, the tail up a little."""
    anim = mob.animation("trot", TROT_LENGTH, "loop")
    result = gait.walk(mob, anim, TROT, swing=20, body=gait.body_motion(heave=0.3, roll=0.5))
    half = TROT_LENGTH / 2
    curve(anim, "neck", "rotation", x=2 + wave(-1.5, half, -0.05))     # against the bounce: the head stays level
    curve(anim, "head", "rotation", x=wave(1, half, -0.15))
    curve(anim, "tail", "rotation", x=-15 + wave(5, half, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-6 + wave(4, half, -0.3))
    return result


def run(mob):
    """Fleeing at a gallop: neck stretched forward, ears back, tail up."""
    anim = mob.animation("run", RUN_LENGTH, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(heave=0.3, pitch=lambda t: 2 * np.sin(2 * np.pi * (t / RUN_LENGTH + 0.1))))
    curve(anim, "neck", "rotation", x=-12 + wave(3, RUN_LENGTH, -0.3))
    curve(anim, "head", "rotation", x=6 + wave(3, RUN_LENGTH, -0.45))
    curve(anim, "tail", "rotation", x=-35 + wave(8, RUN_LENGTH, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-14 + wave(5, RUN_LENGTH, -0.2))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s (a medium animal; the ibex's numbers);
    the height by a third as much. The parts hanging from the body keep size and place."""
    anim = mob.animation("breathe", 3.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the ears a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1.25, 1.5, 0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(2, 3.0, 0.02))


def gestures(mob):
    """An ear flicks back and out; the thin tail swishes to one side and a little to the other."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, EAR_BACK), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))


GRAZE = (1.3, 4.5)    # the loop section: one sweep of the neck, four tugs and chews


def graze(mob):
    """Head down to the grass; the loop section: tugs at the tuft, chewing with the head low and a slow
    sweep of the neck to each side; up again, chewing a moment longer on the way."""
    anim = mob.animation("graze", 5.8, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.1, POSE["grazing"], lag=LATE)
    t.hold(until=GRAZE[1], lag={})
    t.at(5.6, REST, lag=LATE)
    t.add("head", "rotation", x=between(wave(3, 0.8), 1.15, GRAZE[1] + 0.15))
    t.add("neck", "rotation", y=between(wave(5, 3.2, -GRAZE[0] / 3.2), 1.15, GRAZE[1] + 0.15))
    t.write()


ASLEEP = (3.6, 9.6)   # the sleep's loop section: two slow breaths


def sleep(mob):
    """Down on the front knees first, then the rump, the head last (the way in). Asleep on the belly,
    head up: slow breathing and one ear twitch (the loop section). Then unhurried: the head comes up and
    looks round; it gets up rump first as all bovids, then the front (the card's hurry stretch); a
    stretch with the forelegs out, then a shake of the head that runs back to the tail."""
    anim = mob.animation("sleep", 17.4, "once")
    t = Timeline(anim, ground=True, loose=("neck",), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.9, POSE["kneel"], lag=LATE)
    t.at(1.9, POSE["lying_awake"], lag=LATE)
    t.hold(until=2.2, lag={})
    t.at(3.2, POSE["lying"], lag=LATE)
    t.hold(until=9.9, lag={})                                             # asleep
    t.at(11.0, POSE["lying_awake"], lag=LATE)                                    # wakes, the head comes up
    t.hold(until=12.4, lag={})
    t.at(13.3, POSE["kneel"], lag=LATE)                                          # rump first
    t.at(14.1, REST, lag=LATE)                                           # stands
    t.at(14.9, POSE["stretch"], lag=LATE)
    t.hold(until=15.4, lag={})
    t.at(15.9, REST, lag=LATE)
    t.hold(until=17.4, lag={})
    start = ASLEEP[0] - 0.3                                              # the breath is full from ASLEEP[0]
    breath = lambda s: 0.12 * (1 - np.cos(2 * np.pi * (s - start) / 3))   # rises from the lying pose
    t.add("body", "position", y=between(breath, start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("head", "rotation", x=between(wave(0.8, 3, -0.35 - start / 3), start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("ear_left", "rotation", x=twitch(ASLEEP[0] + 4.2, -14))
    t.add("neck", "rotation", y=between(wave(16, 1.4, -9.9 / 1.4), 11.0, 12.4, fade=0.3))   # looks round
    shake_at = 16.0
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.2, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("body", 4, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("tail", 14, 0.2)):
        shake = wave(amount, 0.22, -(delay + shake_at - 6.0) / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.2, fade=0.1))
    t.write()
