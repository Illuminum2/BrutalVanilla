"""The addax (the main model: the adult male).

Size: real shoulder height 1.05-1.15 m, head and body 1.2-1.3 m (Wikipedia). The ibex (shoulder
about 0.9 m) has its back at 17 texels, the red deer (1.2 m) at 22: both near real height, the body
a little shorter than life. The addax keeps that: back at 18 texels (1.13 blocks), body 16 long.
Card 1.6 x 1.1 x 0.5 blocks -> about 26 long with the head, 18 high at the back, 8 wide.

Part list (texels, w x h x l):
  body              chest 8x10x9, rump 8x9x7 (the back a texel lower behind the withers)
    neck            4x5x9 with one thickness, up 45 degrees; it turns well inside the chest, so its hidden end
                    never comes up through the back when the head goes down
      head          skull 6x6x6, muzzle 4x4x4 (blunt and broad, as the real one), nose down 20 degrees
        horn_right/left   three pieces 1 thick, 4 + 6 + 5 long, each turned in and out again: the loose spiral
                          as a zigzag, 13 long (about 0.8 m)
        ear_right/left    3x2x1, held out sideways, drooping a little
    front_leg_right/left  3 wide and deep, 10 long (8 below the chest), the shin below the knee at 4
    hind_leg_right/left   3 wide and deep, 11 long (9 below the rump), the shin below the hock at 5
    tail            a stick 2x5x1 with the black tuft 2x3x2 at its end
  21 boxes. Forehead tuft, the white X and the broad hooves are painted.
  A knee turns about the leg's front edge, a hock about its back edge ("Joints" below).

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
  . M M M M .   y 20   the muzzle 4 wide, x -2..2, y 19..23, 4 long; the white band crosses its top
  . M M M M .   y 19
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The horn's three pieces: (name, size, rotation of the piece's part) from the base up.
HORN_BASE_TILT = (62, 0, -20)   # back from the forehead and out (in the head, which points down)
HORN = (("horn", (1, 4, 1), None), ("horn_mid", (1, 6, 1), (-10, 0, 15)), ("horn_tip", (1, 5, 1), (-6, 0, -15)))
NECK_LIFT = 45    # pitch: the neck's front up at rest
HEAD_PITCH = -20  # pitch: the nose down at rest

# Each form's boxes: (size, corner) per box, pivots, the legs as (size, front z, joint height); the calf
# (form "young") has a larger head and longer legs for its size, a short neck and no horns.
# The neck is set out level; neck_pivot is (y, z) where it turns, reach its length in front of that, and 2 texels lie
# behind it. graze: the body's dip, the neck's and the head's pitch at the grass. sleeping: the neck's and the
# head's pitch with the chin on the ground.
SHAPES = {
    None: dict(body=(0, 13, 0), chest=((8, 10, 9), (-4, 8, -8)), rump=((8, 9, 7), (-4, 8, 1)),
               neck=(4, 5, 9), neck_pivot=(14, -6), reach=7, skull=(6, 6, 6), muzzle=(4, 4, 4),
               front_leg=((3, 10, 3), -7, 4), hind_leg=((3, 11, 3), 4, 5), graze=(-7, -47, -76), sleeping=(0, -8),
               tail_pivot=(0, 16, 8), tail=((2, 5, 1), (-1, 11, 8)), tuft=((2, 3, 2), (-1, 8, 8)), horns=True),
    "young": dict(body=(0, 10, 0), chest=((6, 7, 6), (-3, 7, -5)), rump=((6, 7, 5), (-3, 7, 1)),
                  neck=(4, 4, 7), neck_pivot=(11, -4), reach=5, skull=(6, 5, 5), muzzle=(4, 3, 3),
                  front_leg=((2, 9, 2), -4, 4), hind_leg=((2, 9, 2), 3, 4), graze=(-9, -48, -76), sleeping=(0, -8),
                  tail_pivot=(0, 13, 6), tail=((2, 3, 1), (-1, 10, 6)), tuft=((2, 2, 1), (-1, 8, 6)), horns=False),
}


def horn(top, z):
    """The right horn, its foot on the skull's top: three pieces, each a part turned at its foot."""
    root = Part("horn_right", pivot=(1, top, z + 1), rotation=HORN_BASE_TILT)
    root.add(Box("horn_right", HORN[0][1])).at((1, top - 1, z))   # its foot a texel inside the skull
    parent, top = root, top - 1 + HORN[0][1][1]
    for name, size, rotation in HORN[1:]:
        top -= 1   # each piece sinks a texel into the one below, so the joint stays closed when it turns
        part = parent.add(Part(f"{name}_right", pivot=(1, top, z + 1), rotation=rotation))
        part.add(Box(f"{name}_right", size)).at((1, top, z))
        parent, top = part, top + size[1]
    return root


def jointed_leg(name, shape):
    """The right leg: a thigh box and a shin box end to end, both the same width and depth.

    Joints: a knee folds back about the leg's front edge, a hock folds forward about its back edge. So the shin's far
    top corner turns up into the thigh, where nobody sees it, and the edge it folds about stays closed: no corner ever
    stands out in front of the leg or behind it. A pivot in the middle would push the shin's top corner out."""
    (w, h, d), z, joint = shape[f"{name}_leg"]
    leg = Part(f"{name}_leg_right", pivot=(2, h, z + 1))
    leg.add(Box(f"{name}_leg_right", (w, h - joint, d))).at((1, joint, z))
    edge = z if name == "front" else z + d
    shin = leg.add(Part(f"{name}_shin_right", pivot=(2, joint, edge)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((1, 0, z))
    return leg


def build(form=None):
    """The main model (the adult male) or the form "young" (the calf). Every model has the winter
    coat as a texture."""
    shape = SHAPES[form]
    mob = Model("addax")

    body = mob.add(Part("body", pivot=shape["body"]))
    for name in ("chest", "rump"):
        body.add(Box(name, shape[name][0])).at(shape[name][1])

    # The neck and what it carries are set out level here; NECK_LIFT raises them, and the head turns back.
    (neck_w, neck_h, neck_l), (skull_w, skull_h, skull_l), (muzzle_w, muzzle_h, muzzle_l) = (
        shape["neck"], shape["skull"], shape["muzzle"])
    pivot_y, pivot_z = shape["neck_pivot"]
    neck_y, neck_z = pivot_y - 2, pivot_z - shape["reach"]
    neck = body.add(Part("neck", pivot=(0, pivot_y, pivot_z), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", shape["neck"])).at((-neck_w // 2, neck_y, neck_z))

    head = neck.add(Part("head", pivot=(0, neck_y + neck_h - 2, neck_z), rotation=(HEAD_PITCH - NECK_LIFT, 0, 0)))
    skull_y, skull_z = neck_y, neck_z - skull_l + 2
    head.add(Box("skull", shape["skull"])).at((-skull_w // 2, skull_y, skull_z))
    head.add(Box("muzzle", shape["muzzle"])).at((-muzzle_w // 2, skull_y, skull_z - muzzle_l))
    skull_top, skull_back = skull_y + skull_h, skull_z + skull_l

    if shape["horns"]:
        right = head.add(horn(skull_top, skull_z + 3))
        head.add(mirror(right))

    ear = head.add(Part("ear_right", pivot=(3, skull_top - 2, skull_back - 1), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", (3, 2, 1))).at((2, skull_top - 3, skull_back - 2))   # a texel inside the skull, one below its top
    head.add(mirror(ear))

    for name in ("front", "hind"):          # flush with the body's sides, a texel in from its ends
        leg = jointed_leg(name, shape)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=shape["tail_pivot"]))
    for name in ("tail", "tuft"):
        tail.add(Box(name, shape[name][0])).at(shape[name][1])   # flat on the rump's back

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
RUN_DUTY, RUN_SWING = 0.25, 30
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY),
          "fore_right": (0.55, RUN_DUTY)}
THIGH_SHARE = 0.4   # how much of a joint's bend the thigh gives way against it
TROT_LENGTH, RUN_LENGTH = 0.7, 0.41   # run: stride 2.8 blocks, the plan's 6.9 blocks/s (#253)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward. Turning the body about a hip and the legs there back by the same angle keeps those feet put.
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}
EAR_BACK = 35   # yaw: the ear's tip back about its root, so its top never comes up through the skull


def folded(front, hind, front_shin=rot(0), hind_shin=rot(0)):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind, front_shin_right=front_shin, hind_shin_right=hind_shin)
    return right | right.mirrored()


def poses(shape):
    """The poses from a form's own measures: its hips and shoulders, the belly's height, the legs' lengths."""
    (_, front_h, front_d), front_z, knee = shape["front_leg"]
    (_, hind_h, hind_d), hind_z, hock = shape["hind_leg"]
    hips, shoulder = (0, hind_h, hind_z + 1), front_z + 1
    belly = min(shape["chest"][1][1], shape["rump"][1][1])  # the body's lowest y at rest
    dip, graze_neck, graze_head = shape["graze"]
    # Head down to the grass in front of the forelegs: the body leans a little forward about the hind hips, the
    # neck turns down at the chest; all four feet stay put (planted).
    grazing = Pose(body=rot(dip, about=hips), neck=rot(graze_neck - dip - NECK_LIFT),
                   head=rot(graze_head - graze_neck + NECK_LIFT - HEAD_PITCH), tail=rot(-dip))
    # A bovid lies down front first: on its knees, the shins flat behind them, the rump still high.
    lean = np.degrees(np.arcsin((front_h - (front_h - knee)) / (hips[2] - shoulder)))
    kneel = Pose(body=rot(-lean, about=hips), neck=rot(8), head=rot(lean - 8), tail=rot(-lean / 2)) | folded(
        rot(lean + 8), rot(lean), front_shin=rot(-98))
    # On the belly. Forelegs: the thigh points forward along the ground and only the knee looks out of the chest, the
    # shin folded back inside the thigh. Hind legs: along the flank, pointing forward, half a texel out of the body.
    down = belly - 0.3
    lying = Pose(body=pos(0, -down, 0), neck=rot(shape["sleeping"][0] - NECK_LIFT),
                 head=rot(shape["sleeping"][1] - shape["sleeping"][0] + NECK_LIFT - HEAD_PITCH), tail=rot(6)) | folded(
        rot(90) + pos(-0.3, front_d - 1 + 0.2 - front_h + down, 2), rot(90) + pos(0.6, hind_d - 1 + 0.2 - hind_h + down, 2),
        front_shin=rot(-180) + pos(0, 0, front_d))
    lying_awake = lying | Pose(neck=rot(4), head=rot(4))
    return {"grazing": grazing, "kneel": kneel, "lying": lying, "lying_awake": lying_awake}


POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
POSE = {}                     # the poses of the model being built


def in_air(table, role, length):
    """0 while the foot is down, so a bend cannot make it slide, and 1 in the middle of its way through the air."""
    down_at, duty = table[role]
    return Curve(lambda t: np.sin(np.pi * np.clip(((np.asarray(t) / length - down_at) % 1.0 - duty) / (1 - duty), 0, 1)) ** 2)


def bend_joints(anim, table, length, knee, hock):
    """In the air the knee folds the fore hoof back and the hock the hind hoof forward. The thigh gives way by part of
    the bend the other way, so the joint moves out and the hoof stays under the leg."""
    for side in ("right", "left"):
        for end, bend in (("fore", -knee), ("hind", hock)):
            leg, air = f"{'front' if end == 'fore' else end}_leg_{side}", in_air(table, f"{end}_{side}", length)
            keys = sorted((k[2], tuple(v)) for k, (v, _) in anim.keys.items() if k[:2] == (leg, "rotation"))
            anim.keys = {k: v for k, v in anim.keys.items() if k[:2] != (leg, "rotation")}
            times, turns = [float(t) for t, _ in keys], np.array([v for _, v in keys], dtype=float)
            swing = [Curve(lambda t, a=a: np.interp(t, times, turns[:, a])) for a in range(3)]
            curve(anim, leg, "rotation", swing[0] - THIGH_SHARE * bend * air, swing[1], swing[2], tolerance=0.1)
            curve(anim, leg.replace("leg", "shin"), "rotation", x=bend * air, tolerance=0.2)


def walk(mob):
    """A calm lateral-sequence walk; the head nods once a stride, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=18, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    bend_joints(anim, WALK, 1.0, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(1.5, 1.0, -0.1))
    curve(anim, "head", "rotation", x=wave(-1, 1.0, -0.1))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 1.0, -0.3))
    return result


def trot(mob):
    """Hurrying away on diagonal pairs: the head held steady, the tail up a little."""
    anim = mob.animation("trot", TROT_LENGTH, "loop")
    result = gait.walk(mob, anim, TROT, swing=20, body=gait.body_motion(roll=0.5))
    bend_joints(anim, TROT, TROT_LENGTH, knee=45, hock=30)
    curve(anim, "neck", "rotation", x=-4 + wave(1, TROT_LENGTH, -0.05))
    curve(anim, "head", "rotation", x=4 + wave(-1, TROT_LENGTH, -0.05))
    curve(anim, "tail", "rotation", x=-12 + wave(3, TROT_LENGTH, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-6 + wave(3, TROT_LENGTH, -0.3))
    return result


def run(mob):
    """Fleeing at a gallop: neck stretched forward, ears back, tail up. The body rocks once a stride
    and the neck turns against it, so the head stays level."""
    anim = mob.animation("run", RUN_LENGTH, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(2, RUN_LENGTH, 0.1), heave=wave(0.3, RUN_LENGTH, 0.35)))
    bend_joints(anim, GALLOP, RUN_LENGTH, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-15 + wave(-2.8, RUN_LENGTH, 0.1))
    curve(anim, "head", "rotation", x=13 + wave(0.6, RUN_LENGTH, 0.1))
    curve(anim, "tail", "rotation", x=-30 + wave(6, RUN_LENGTH, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-12 + wave(4, RUN_LENGTH, -0.2))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s (a medium animal; the ibex's numbers);
    the height by a third as much. The parts hanging from the body keep size and place."""
    anim = mob.animation("breathe", 1.75, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side, the ears a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(5, 6.0))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(2, 6.0, 0.02))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def gestures(mob):
    """An ear flicks back and returns; the tail swishes out to one side and returns."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", y=flick(0.03, EAR_BACK * sign, 0.35))
    anim = mob.animation("tail_swish", 0.9, "once")
    curve(anim, "tail", "rotation", z=flick(0.05, 25, 0.8))


GRAZE = (1.3, 2.9)    # the loop section: one tug at the grass


def graze(mob):
    """Head down to the grass; the loop section: the head tugs once at the tuft, up a little and down again."""
    anim = mob.animation("graze", 4.2, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.1, POSE["grazing"], lag=LATE)
    t.hold(until=GRAZE[1] + 0.05, lag={})
    t.at(4.1, REST, lag=LATE)
    tug = GRAZE[1] - GRAZE[0]
    t.add("head", "rotation", x=Curve(lambda s: 5 * np.sin(np.pi * np.clip((np.asarray(s) - GRAZE[0]) / tug, 0, 1)) ** 2))
    t.write()


ASLEEP = (3.6, 6.6)   # the sleep's loop section: one slow breath


def sleep(mob):
    """Down on the front knees first, then the rump, the head last (the way in). Asleep on the belly, legs folded
    under, the chin on the ground: one slow breath (the loop section). The head comes up and looks to one side;
    it gets up rump first as all bovids, then the front (the card's hurry stretch)."""
    anim = mob.animation("sleep", 10.9, "once")
    t = Timeline(anim, ground=True, loose=("neck",), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.9, POSE["kneel"], lag=LATE)
    t.at(1.9, POSE["lying_awake"], lag=LATE)
    t.hold(until=2.2, lag={})
    t.at(3.3, POSE["lying"], lag=LATE)
    t.hold(until=ASLEEP[1] + 0.1, lag={})                                 # asleep
    t.at(7.8, POSE["lying_awake"], lag=LATE)                              # wakes, the head comes up
    t.hold(until=8.9, lag={})
    t.at(9.9, POSE["kneel"], lag=LATE)                                    # rump first
    t.at(10.8, REST, lag=LATE)                                            # stands
    breath = ASLEEP[1] - ASLEEP[0]
    t.add("body", "position", y=Curve(lambda s: 0.25 * np.sin(np.pi * np.clip((np.asarray(s) - ASLEEP[0]) / breath, 0, 1)) ** 2))
    t.add("neck", "rotation", y=flick(7.6, 18, 1.4))                      # looks to one side
    t.write()
