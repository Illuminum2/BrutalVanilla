"""The reindeer: the main model (the bull in the summer and autumn coat), its forms female and young, and the coat winter.

Size: card 2.0 x 1.2 x 0.6 blocks -> about 32 long (nose to tail), 19 high at the withers,
8 wide texels (note 6: slimmer than the card's 0.6). Head, neck and antlers reach above and in front of the withers. A real bull is
1.6 to 2.1 m long (head and body) and 1.0 to 1.2 m at the shoulder: shorter in the leg and
deeper in the body than the red deer (22 at the withers here, 1.2 to 1.3 m in life).

Approach: blocky (style guide; owner's rule from PR #72): one box per body part, the body two
shaped boxes as the red deer's; the mane, belly, rump patch, pale band above the hooves and the hooves
themselves painted. Only the antlers are built in detail: 1-texel beams and tines in 3D, the brow tine a
plate on edge low over the face (the shovel; left out in notes 2 to 5, back at the owner's pass).

Part list (texels, w x h x l):
  body              chest 8x9x11 (the withers at y 19), rump 8x7x9 (top y 18): 8 wide (note 6)
    neck            6x8x11 (the cow's 6 deep), one box of one thickness, up 38 degrees, the head carried low as a
                    reindeer's; it turns inside the chest and never rises above the back; the mane is painted on it
      head          skull 8x6x7, muzzle 6x5x5, broad and blunt; rests 22 degrees nose-down
        ear_right/left      3x4x1, short, splayed out
        antler_right/left   1 texel thick, in 3D, set from points (ANTLER, antler()): beam_1
                            10 back, out and a little up, beam_2 7 up, beam_3 9 arcing forward
                            to above the burr, the shovel 1x8x2 and the bez 7 forward over the
                            face, crown tines 6 and 5 up and back; the cow's two thirds the size,
                            5 boxes a side
    front_leg_right/left   2 wide, 3 deep, 13 long (10 below the chest), the shin below the knee at 5
    hind_leg_right/left    2 wide, 3 deep, 14 long (11 below the rump), the shin below the hock at 6
    tail            2x4x1, from the back's height down the rump
  29 boxes, 14 of them the antlers, the signature feature. A knee turns about the leg's front edge, a hock about its
  back edge (jointed_leg).

Proportion sheet (against the body length 20 = chest 11 + rump 9):
  head 12 long (skull 7 + muzzle 5) = 0.60; red deer 11/21 = 0.52: a reindeer's head is long and
    its muzzle blunt
  leg 10 visible under the chest = 0.50; leg / withers 10/19 = 0.53 (red deer 12/22 = 0.55;
    a real reindeer about 0.5)
  body 8 wide and 9 deep against the red deer's 8 and 10; legs 2 wide and 3 deep (red deer the same,
    ibex 3, cow 4)

Signature features: the long sweeping antlers with the brow tines over the face, the deep body on
short legs, the broad blunt muzzle (and the pale neck mane, painted).

Face (front of the skull, 8 wide x 6 high, top row first; E eye on the side, M muzzle):
  . . . . . . . .   row 1   antler beams and ears above, at x 2..3 and -3..-2
  E . . . . . . E   row 2   eyes on the sides of the skull
  E M M M M M M E   row 3   muzzle 6 wide (x -3..3), 5 long in front of the skull
  . M M M M M M .   row 4
  . M M M M M M .   row 5
  . M M M M M M .   row 6
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

NECK_LIFT = 38    # pitch: the neck's front up at rest
HEAD_PITCH = -22  # pitch: the nose down at rest

# Each form's boxes: (size, corner) per box, pivots, the legs as (size, front z, joint height). The neck is set out
# level; neck_pivot is (y, z) where it turns, reach its length in front of that, 2 texels lie behind it and neck_low
# below it. graze, dig, sleeping: the neck's and the head's pitch at the grass, over the hole and with the chin on the
# ground; awake: the neck's while it lies and looks. tuck, out: how far the folded forelegs lie inside the body's side
# and the hind legs outside it.
# The cow is the bull's body with a shallower neck and small antlers (the game scales her smaller). The calf of a few
# months: the back 16 high (0.84 of the bull's 19), the body 15 long (0.75), a larger head (10 long, 0.67 of its body
# against the bull's 0.60) on legs as long as the bull's (leggier), no antlers. Its rump is low, so its thighs end `hip`
# texels under the joint they swing about: in the gallop no corner comes out over the back.
BULL = dict(chest=((8, 9, 11), (-4, 10, -10)), rump=((8, 7, 9), (-4, 11, 1)),
            neck=(6, 8, 11), neck_low=4, neck_pivot=(15, -6), reach=9, skull=(8, 6, 7), muzzle=(6, 5, 5), ear=(3, 4, 1),
            tail=(2, 4, 1), front_leg=((2, 13, 3), -9, 5), hind_leg=((2, 14, 3), 6, 6), inset=0,
            graze=(-40, -52), dig=(-12, -40), sleeping=(-10, -10), awake=22, neck_sink=0, tuck=-0.7, out=0.6, hip=0)
SHAPES = {
    None: BULL,
    "female": {**BULL, "neck": (6, 6, 11), "neck_low": 3, "neck_pivot": (16, -6), "graze": (-45, -56), "sleeping": (-20, -4)},
    "young": {**BULL, "chest": ((6, 6, 8), (-3, 10, -7)), "rump": ((6, 5, 7), (-3, 10, 1)),
              "neck": (4, 5, 8), "neck_low": 2, "neck_pivot": (13, -4), "reach": 6, "skull": (6, 5, 6), "muzzle": (4, 4, 4),
              "tail": (2, 3, 1), "front_leg": ((2, 13, 3), -6, 5), "hind_leg": ((2, 14, 3), 4, 6), "hip": 2,
              "graze": (-58, -66), "dig": (-22, -40), "sleeping": (-16, 0)},
}

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground
# (deer in general, as the red deer's). The left hind lands first in every gait, so the legs agree
# while the game fades from one gait to the next.
# A transverse gallop: the fore feet land in the same order as the hind (left, then right), as in
# galloping reindeer; each foot is down 22 % of the stride.
GALLOP = {"hind_left": (0.0, 0.22), "hind_right": (0.1, 0.22), "fore_left": (0.4, 0.22), "fore_right": (0.5, 0.22)}
WALK_SWING, TROT_SWING, RUN_SWING = 18, 22, 33   # keep the strides the game knows (reindeer.play.json)
RUN = 0.47   # seconds a gallop stride: long leaps, the plan's 9.1 blocks/s (#253)
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.1}


# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward; on an ear +x tips it back.
def folded(front, hind, front_shin=rot(0), hind_shin=rot(0)):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind, front_shin_right=front_shin, hind_shin_right=hind_shin)
    return right | right.mirrored()


def poses(shape):
    """The poses from a form's own measures: its hips and shoulders, the belly's height, the legs' lengths."""
    (_, front_h, front_d), front_z, knee = shape["front_leg"]
    (_, hind_h, hind_d), hind_z, hock = shape["hind_leg"]
    hips, shoulder = (0, hind_h, hind_z + 1), front_z + 1
    belly, neck_lift, head_pitch = min(shape["chest"][1][1], shape["rump"][1][1]), NECK_LIFT, HEAD_PITCH

    def lowered(neck, head):
        """The neck at one pitch and the head at another; the neck turns down at the chest."""
        return Pose(neck=rot(neck - neck_lift), head=rot(head - neck + neck_lift - head_pitch))
    look = lowered(*shape["dig"])     # at the spot it digs
    # Lying down front end first: on its knees, the shins flat behind them, the rump still high.
    lean = np.degrees(np.arcsin(knee / (hips[2] - shoulder)))
    kneel = Pose(body=rot(-lean, about=hips), neck=rot(-6), head=rot(lean / 2), tail=rot(-lean / 2)) | folded(
        rot(lean + 8), rot(lean), front_shin=rot(-98))
    # On the belly, every leg flat on the ground and folded together. Foreleg: the forearm points forward and only the
    # knee looks out of the chest, the shin lies back inside it. Hind leg: the thigh lies back along the flank with the
    # hock at the rump, the shin forward again inside it.
    down = belly - 0.3
    knee_at = shape["chest"][1][2] - 2                         # z of the knee, 2 in front of the chest
    hock_at = shape["rump"][1][2] + shape["rump"][0][2] - 1    # z of the hock, a texel inside the rump's back
    fore = rot(90) + pos(shape["tuck"], front_d - 0.8 - front_h + down, knee_at - shoulder + front_h - knee)
    hind = rot(-90) + pos(shape["out"], 1.2 - hind_h + down, hock_at - hips[2] - hind_h + hock)
    lying = Pose(body=pos(0, -down, 0), neck=rot(shape["sleeping"][0] - neck_lift) + pos(0, shape["neck_sink"], 0),
                 head=rot(shape["sleeping"][1] - shape["sleeping"][0] + neck_lift - head_pitch), tail=rot(6)) | folded(
        fore, hind, front_shin=rot(-180) + pos(0, 0, front_d), hind_shin=rot(180) + pos(0, 0, -hind_d))
    awake = lying | Pose(neck=rot(shape["awake"] - neck_lift), head=rot(neck_lift - shape["awake"]))
    return {"grazing": lowered(*shape["graze"]), "kneel": kneel, "lying": lying, "lying_awake": awake, "look": look,
            "paw_reach": look | Pose(front_leg_right=rot(38), front_shin_right=rot(-45)),
            "paw_scrape": look | Pose(front_leg_right=rot(-14) + pos(0, 0.4, 0))}


POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
POSE = {}                     # the poses of the model being built


# The right antler in 3D, given as points, not angles: every segment a 1-texel column from its root
# to its tip, both as offsets from the burr in the standing animal's axes (x out to the side, y up,
# z back; the nose is at -z). antler() turns them into the head's tilted frame and sets each column
# along its line. A reindeer's, from the side a C that opens to the front: the beam leaves the head
# going back and a little up (beam_1), turns up (beam_2) and arcs forward (beam_3), its tip above
# the burr; from the front the two beams lean out and stay apart. The brow tine, a plate on edge
# (the shovel), and the bez point forward over the face from just above the burr; two crown tines stand
# up and back off the top stretch's back edge.
# Rows: name, root, tip, thickness along the plate (1: a plain column).
ANTLER = (
    ("beam_1", (0, -1, -1), (3, 4, 7), 1),
    ("beam_2", (3, 4, 7), (5, 11, 7.5), 1),
    ("beam_3", (5, 11, 7.5), (6, 16, 0), 1),
    ("brow", (0.3, 0.5, 0.8), (-1, 0.3, -6), 2),   # the shovel
    ("bez", (0.8, 1.2, 2), (3, 5, -3.5), 1),
    ("crown_1", (5.3, 12.7, 5), (5.8, 17, 6.5), 1),
    ("crown_2", (5.7, 14.3, 2.5), (6.2, 18, 4), 1),
)
# The cow's: the same build about two thirds the size, the brow a plain tine, one crown tine and
# no bez.
FEMALE_ANTLER = tuple(
    (name, tuple(v * 0.65 for v in root), tuple(v * 0.65 for v in tip), 1)
    for name, root, tip, _ in ANTLER if name not in ("bez", "crown_2"))


def antler(rows, burr):
    """A right antler from its rows: one part per segment, all in the root part antler_right. `burr`: where it leaves
    the skull's top, behind the eye and in front of the ear."""
    to_head = rotation(-HEAD_PITCH, 0, 0)[:3, :3]   # standing axes -> the head's frame
    whole = Part("antler_right", pivot=burr)
    burr = np.array(burr)
    for name, root, tip, plate in rows:
        # Both ends are rounded to whole texels and the column aims at the rounded tip: the next segment
        # starts where this one ends. A beam starts a texel early, so its bend closes
        # without a notch.
        root, tip = (np.round(burr + to_head @ np.array(point, float)) for point in (root, tip))
        line = tip - root
        length = np.linalg.norm(line)
        dx, dy, dz = line / length
        # R = Rz . Ry . Rx takes the column's +y to (-sin z cos x, cos z cos x, sin x).
        turn = (float(np.degrees(np.arcsin(dz))), 0, float(np.degrees(np.arctan2(-dx, dy))))
        part = whole.add(Part(f"{name}_part_right", pivot=tuple(int(v) for v in root), rotation=turn))
        early = int(name in ("beam_2", "beam_3"))
        part.add(Box(f"{name}_right", (1, math.ceil(length) + early, plate))).at((int(root[0]), int(root[1]) - early, int(root[2]) - plate + 1))
    return whole


COATS = (None, "winter")


def jointed_leg(name, shape):
    """The right leg: a thigh box and a shin box end to end, both the same width and depth.

    Joints: a knee folds back about the leg's front edge, a hock folds forward about its back edge. So the shin's far
    top corner turns up into the thigh, where nobody sees it, and the edge it folds about stays closed: no corner ever
    stands out in front of the leg or behind it."""
    (w, h, d), z, joint = shape[f"{name}_leg"]
    x = shape["chest"][0][0] // 2 - w - shape["inset"]
    leg = Part(f"{name}_leg_right", pivot=(x + 1, h, z + 1))
    hip = shape["hip"] if name == "hind" else 0
    leg.add(Box(f"{name}_leg_right", (w, h - joint - hip, d))).at((x, joint, z))
    edge = z if name == "front" else z + d
    shin = leg.add(Part(f"{name}_shin_right", pivot=(x + 1, joint, edge)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((x, 0, z))
    return leg


def build(form=None):
    """The main model (the bull), or a form: "female" (the cow: a slimmer neck, small antlers with
    fewer tines) or "young" (the calf: small, leggy, a large head, no antlers). Every model has the
    winter coat as textures."""
    shape = SHAPES[form]
    mob = Model("reindeer")

    body = mob.add(Part("body", pivot=(0, 15, 0)))
    for name in ("chest", "rump"):
        body.add(Box(name, shape[name][0])).at(shape[name][1])

    # The neck and what it carries are set out level here; NECK_LIFT raises them, and the head turns back.
    neck_w, neck_h, _ = shape["neck"]
    pivot_y, pivot_z = shape["neck_pivot"]
    neck_y, neck_z = pivot_y - shape["neck_low"], pivot_z - shape["reach"]
    neck = body.add(Part("neck", pivot=(0, pivot_y, pivot_z), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", shape["neck"])).at((-neck_w // 2, neck_y, neck_z))

    # The skull hangs over the neck's end by 2 and stands a texel above it, so it covers the neck's top edge.
    (skull_w, skull_h, skull_l), (muzzle_w, muzzle_h, muzzle_l) = shape["skull"], shape["muzzle"]
    head = neck.add(Part("head", pivot=(0, neck_y + neck_h - 2, neck_z), rotation=(HEAD_PITCH - NECK_LIFT, 0, 0)))
    skull_y, skull_z = neck_y + neck_h + 1 - skull_h, neck_z + 2 - skull_l
    head.add(Box("skull", shape["skull"])).at((-skull_w // 2, skull_y, skull_z))
    head.add(Box("muzzle", shape["muzzle"])).at((-muzzle_w // 2, skull_y, skull_z - muzzle_l))

    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns.
    ear_x, skull_top, ear_z = skull_w // 2 - 1, skull_y + skull_h, skull_z + skull_l - 2
    ear = head.add(Part("ear_right", pivot=(ear_x, skull_top - 1, ear_z), rotation=(0, 0, -55)))
    ear.add(Box("ear_right", shape["ear"])).at((ear_x, skull_top - 2, ear_z))
    head.add(mirror(ear))
    if form != "young":
        head.add(mirror(head.add(antler(FEMALE_ANTLER if form == "female" else ANTLER, (2, skull_top, skull_z + 4)))))

    for name in ("front", "hind"):          # flush with the body's sides, a texel in from its ends
        leg = jointed_leg(name, shape)
        body.add(leg)
        body.add(mirror(leg))

    (_, rump_h, rump_l), (_, rump_y, rump_z) = shape["rump"]
    tail_w, tail_h, _ = shape["tail"]
    tail = body.add(Part("tail", pivot=(0, rump_y + rump_h, rump_z + rump_l)))
    tail.add(Box("tail", shape["tail"])).at((-tail_w // 2, rump_y + rump_h - tail_h, rump_z + rump_l))

    POSE.clear()
    POSE.update(poses(shape))
    for animate in (walk, trot, run, breathe, sway, gestures, graze, dig, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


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


def in_air(table, role, length):
    """0 while the foot is down, so a bend cannot make it slide, and 1 in the middle of its way through the air."""
    down_at, duty = table[role]
    return Curve(lambda t: np.sin(np.pi * np.clip(((np.asarray(t) / length - down_at) % 1.0 - duty) / (1 - duty), 0, 1)) ** 2)


THIGH_SHARE = 0.4   # how much of a joint's bend the thigh gives way against it


def bend_joints(anim, table, length, knee, hock):
    """In the air the knee folds the fore hoof back and the hock the hind hoof forward. The thigh gives way by part of
    the bend the other way, so the joint moves out and the hoof stays under the leg."""
    for side in ("right", "left"):
        for end, bend in (("fore", -knee), ("hind", hock)):
            leg, air = f"{'front' if end == 'fore' else end}_leg_{side}", in_air(table, f"{end}_{side}", length)
            x, y, z = take(anim, leg, "rotation")
            curve(anim, leg, "rotation", x - THIGH_SHARE * bend * air, y, z, tolerance=0.1)
            curve(anim, leg.replace("leg", "shin"), "rotation", x=bend * air, tolerance=0.2)


def walk(mob):
    """Four-beat walk, the head level on one slight nod a stride, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=WALK_SWING, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    calm_body(anim, 2)
    bend_joints(anim, WALK, 1.0, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(1.5, 1.0, -0.1))
    curve(anim, "head", "rotation", x=wave(-1, 1.0, -0.1))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 1.0, -0.3))
    return result


def trot(mob):
    """The travelling trot: diagonal pairs, head a little higher."""
    anim = mob.animation("trot", 0.6, "loop")
    result = gait.walk(mob, anim, gait.TROT, swing=TROT_SWING, body=gait.body_motion(roll=0.5))
    calm_body(anim, 2)
    bend_joints(anim, gait.TROT, 0.6, knee=45, hock=30)
    curve(anim, "neck", "rotation", x=6 + wave(1, 0.6, -0.05))
    curve(anim, "head", "rotation", x=-3 + wave(-1, 0.6, -0.05))
    curve(anim, "tail", "rotation", x=-10 + wave(3, 0.6, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 0.6, -0.3))
    return result


def run(mob):
    """Escape gallop: long leaps, the body rocking once a stride and the neck turning against it, so the
    head stays level, forward; tail up, ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(2, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    calm_body(anim, 1)
    bend_joints(anim, GALLOP, RUN, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-14 + wave(-2.8, RUN, 0.1))
    curve(anim, "head", "rotation", x=14 + wave(0.8, RUN, 0.1))
    curve(anim, "tail", "rotation", x=-55 + wave(6, RUN, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=20 + wave(3, RUN, 0.4), y=-35 * sign, z=-10 * sign)
    return result


def breathe(mob):
    """The deep barrel widens and narrows, one breath in 1.75 s; the height by a third as much."""
    anim = mob.animation("breathe", 1.75, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(5, 6.0))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """An ear flicks back and returns; the short tail flicks out to one side and returns."""
    for side in ("right", "left"):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, 28, 0.35))
    anim = mob.animation("tail_swish", 0.6, "once")
    curve(anim, "tail", "rotation", x=flick(0.05, -12, 0.5), z=flick(0.05, 25, 0.5))


GRAZE = (1.3, 2.9)    # the loop section: one pull at the lichen


def graze(mob):
    """Neck down to lichen or grass; the loop section: the head pulls once; up again. Only neck and head move, so it
    plays over the walk."""
    anim = mob.animation("graze", 4.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})   # so the loop section closes smoothly
    t.at(0, REST).at(1.1, POSE["grazing"])
    t.hold(until=GRAZE[1] + 0.05, lag={})
    t.at(4.1, REST)
    t.add("head", "rotation", x=once(GRAZE, 5))
    t.write()


DIG = (0.8, 1.6)      # the loop section: one stroke of the hoof


def dig(mob):
    """Cratering: the head goes down to the spot; the loop section: the right fore hoof reaches forward and paws back
    through the snow once; then the muzzle into the hole and up again."""
    anim = mob.animation("dig", 4.0, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance={"rotation": 0.1})
    t.at(0, REST).at(0.7, POSE["look"], ease="in_out", lag=LATE)
    t.hold(until=DIG[0], lag={})
    t.at(1.1, POSE["paw_reach"], ease="in_out").at(1.4, POSE["paw_scrape"], ease="in_out").at(DIG[1], POSE["look"], ease="in_out")
    t.at(2.3, POSE["grazing"], ease="in_out", lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.8, REST, ease="in_out", lag=LATE)
    t.write()


ASLEEP = (3.6, 6.6)   # the sleep's loop section: one slow breath


def sleep(mob):
    """Down on the knees first, then the rump, the head last (the way in). Asleep on the belly, legs folded under, the
    chin on the ground: one slow breath (the loop section). The head comes up and looks to one side; it gets up rump
    first, then the front (the card's hurry stretch)."""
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
    t.add("body", "position", y=once(ASLEEP, 0.25))
    t.add("neck", "rotation", y=flick(7.6, 18, 1.4))                      # looks to one side
    t.write()
