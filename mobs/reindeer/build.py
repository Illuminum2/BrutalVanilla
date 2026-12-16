"""The reindeer: the main model (the bull in the summer and autumn coat), its forms female and young, and the coat winter.

Size: card 2.0 x 1.2 x 0.6 blocks -> about 32 long (nose to tail), 19 high at the withers,
8 wide texels (note 6: slimmer than the card's 0.6). Head, neck and antlers reach above and in front of the withers. A real bull is
1.6 to 2.1 m long (head and body) and 1.0 to 1.2 m at the shoulder: shorter in the leg and
deeper in the body than the red deer (22 at the withers here, 1.2 to 1.3 m in life).

Approach: blocky (style guide; owner's rule from PR #72): one box per body part, the body two
shaped boxes as the red deer's, the muzzle tipped nose-down as the badger's; the mane, belly,
rump patch, pale band above the hooves and the hooves themselves painted. Only the antlers are
built in detail: 1-texel beams and tines in 3D, the brow tine a plate on edge low over the face
(the shovel; left out in notes 2 to 5, back at the owner's pass).

Part list (texels, w x h x l):
  body              chest 8x9x11 (the withers at y 19), rump 8x7x9 (top y 18): 8 wide (note 6)
    neck            6x9x6, rests leaning forward 35 degrees about its base's middle; mane painted
      head          skull 8x6x7; rests 10 degrees back: the face 25 degrees nose-down
        muzzle      6x5x5, broad and blunt, tipped 8 degrees further nose-down (MUZZLE_TIP)
        ear_right/left      3x4x1, short, splayed out
        antler_right/left   1 texel thick, in 3D, set from points (ANTLER, antler()): beam_1
                            10 back, out and a little up, beam_2 7 up, beam_3 9 arcing forward
                            to above the burr, the shovel 1x8x2 and the bez 7 forward over the
                            face, a back tine 4, crown tines 6 and 5 up and back; the cow's two
                            thirds the size, 6 boxes a side
    front_leg_right/left   2x14x2 columns, pivot at the shoulder (y 13)
    hind_leg_right/left    2x15x4 columns, pivot at the hip (y 14); deeper than the forelegs, the
                           haunch's thickness without a thigh box
                           (notes 9-11: the thigh stuck out of the rump's side and swung through it)
    every leg 1 texel in from the body's side, so no leg face lies in the body's side plane
    tail            2x4x1
  28 boxes (red deer 31), 16 of them the antlers, the signature feature.

Proportion sheet (against the body length 20 = chest 11 + rump 9):
  head 12 long (skull 7 + muzzle 5) = 0.60; red deer 11/21 = 0.52: a reindeer's head is long and
    its muzzle blunt
  leg 10 visible under the chest = 0.50; leg / withers 10/19 = 0.53 (red deer 12/22 = 0.55;
    a real reindeer about 0.5)
  body 8 wide and 9 deep against the red deer's 8 and 10; legs 2 wide (red deer 2,
    ibex 3, cow 4)

Signature features: the long sweeping antlers with the brow tines over the face, the deep body on
short legs, the broad blunt muzzle (and the pale neck mane, painted).

Face (front of the skull, 8 wide x 6 high, top row first; E eye on the side, M muzzle):
  . . . . . . . .   y 26   antler beams and ears above, at x 2..3 and -3..-2
  E . . . . . . E   y 25   eyes on the sides of the skull at y 24..25, z -10..-9
  E M M M M M M E   y 24   muzzle 6 wide (x -3..3), y 21..26, 5 long in front of the skull
  . M M M M M M .   y 23
  . M M M M M M .   y 22
  . M M M M M M .   y 21
  (head-local, before the neck's lean and the head's tilt)
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

NECK_LEAN = -35   # the neck's top forward
HEAD_TILT = 10    # the head back against the neck: net 25 degrees nose-down
MUZZLE_TIP = -8   # the muzzle nose-down from the skull, so the nose bridge slopes

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground
# (deer in general, as the red deer's). The left hind lands first in every gait, so the legs agree
# while the game fades from one gait to the next.
# A transverse gallop: the fore feet land in the same order as the hind (left, then right), as in
# galloping reindeer; each foot is down 28 % of the stride.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.35, 0.28), "fore_right": (0.45, 0.28)}
RUN = 0.355                                # seconds a gallop stride: with swing 30 a 3.25 block stride, the plan's 9.1 blocks/s (#253)
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 14, 7)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward; on an ear +x tips it back.
EARS_BACK = Pose(ear_right=rot(20, -35, -10), ear_left=rot(20, 35, 10))
# The neck is short against the legs: it sinks 4 texels into the chest as it tips, so the muzzle
# reaches the ground with the legs straight.
GRAZE = Pose(neck=rot(-80) + pos(0, -4, -1), head=rot(-2))
GRAZE_PULL = GRAZE | Pose(neck=rot(-77) + pos(0, -4, -1), head=rot(0))
# Dig: the head down to look at the spot, the right fore hoof reaches forward and up, then scrapes
# back along the ground (the loop section: three strokes), then the muzzle into the hole (GRAZE).
LOOK = Pose(neck=rot(-45), head=rot(-5))
PAW_REACH = LOOK | Pose(front_leg_right=rot(28) + pos(0, 2.5, 0))
PAW_SCRAPE = LOOK | Pose(front_leg_right=rot(-14) + pos(0, 0.4, 0))


def folded(front, hind):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    return right | right.mirrored()


# Lying down front end first, as deer do: onto the folded forelegs, then the hind end sinks.
LOOK_DOWN = Pose(neck=rot(-12), head=rot(4))
KNEES_BEND = LOOK_DOWN | folded(rot(-25), rot(0))


def kneel(hips=HIND_HIPS, fold=1.0):
    """Kneeling (the body pitched about the hind hips, the forelegs folded) and the hocks bending
    after it, for a body whose hind hips are at `hips`; `fold` scales the legs' fold for a shorter
    body (the calf's 0.7), so its folded fore and hind feet do not cross."""
    kneeling = Pose(body=rot(-21, about=hips), neck=rot(12), head=rot(4), tail=rot(-5)) | folded(rot(-36 * fold), rot(25 * fold))
    return kneeling, kneeling | folded(rot(-36 * fold), rot(60) + pos(1, 0, 0))


KNEEL, HOCKS_BEND = kneel()
LYING = Pose(body=pos(0, -8, 0)) | folded(rot(-90) + pos(-1, -4, -2), rot(90) + pos(2, -4, 1))
SLEEPING = LYING | Pose(neck=rot(-30), head=rot(20), ear_right=rot(0, 0, 15), ear_left=rot(0, 0, -15))
FRONT_UP = Pose(neck=rot(10), head=rot(-4)) | Pose(front_leg_right=rot(-25), front_leg_left=rot(-45))
POSES = {"graze": GRAZE, "graze_pull": GRAZE_PULL, "look": LOOK, "paw_reach": PAW_REACH, "paw_scrape": PAW_SCRAPE,
         "kneel": KNEEL, "lying": LYING, "sleeping": SLEEPING, "front_up": FRONT_UP}
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12}


# The right antler in 3D, given as points, not angles: every segment a 1-texel column from its root
# to its tip, both as offsets from the burr in the standing animal's axes (x out to the side, y up,
# z back; the nose is at -z). antler() turns them into the head's tilted frame and sets each column
# along its line. A reindeer's, from the side a C that opens to the front: the beam leaves the head
# going back and a little up (beam_1), turns up (beam_2) and arcs forward (beam_3), its tip above
# the burr; from the front the two beams lean out and stay apart. The brow tine, a plate on edge
# (the shovel), and the bez point forward over the face from just above the burr; a short back tine
# sits at the first bend and two crown tines stand up and back off the top stretch's back edge.
# Rows: name, root, tip, thickness along the plate (1: a plain column).
BURR = (2, 27, -7)   # head-local: on the skull's top, behind the eye, in front of the ear
ANTLER = (
    ("beam_1", (0, -1, -1), (3, 4, 7), 1),
    ("beam_2", (3, 4, 7), (5, 11, 7.5), 1),
    ("beam_3", (5, 11, 7.5), (6, 16, 0), 1),
    ("brow", (0.3, 0.5, 0.8), (-0.7, 1.5, -6.5), 2),   # the shovel
    ("bez", (0.8, 1.2, 2), (3, 5, -3.5), 1),
    ("back", (3, 4, 7), (3.5, 5, 10), 1),
    ("crown_1", (5.3, 12.7, 5), (5.8, 17, 6.5), 1),
    ("crown_2", (5.7, 14.3, 2.5), (6.2, 18, 4), 1),
)
# The cow's: the same build about two thirds the size, the brow a plain tine, one crown tine and
# no back tine.
FEMALE_ANTLER = tuple(
    (name, tuple(v * 0.65 for v in root), tuple(v * 0.65 for v in tip), 1)
    for name, root, tip, _ in ANTLER if name not in ("back", "crown_2"))


def antler(rows):
    """A right antler from its rows: one part per segment, all in the root part antler_right."""
    to_head = rotation(-(NECK_LEAN + HEAD_TILT), 0, 0)[:3, :3]   # standing axes -> the head's frame
    burr = np.array(BURR)
    whole = Part("antler_right", pivot=BURR)
    for name, root, tip, plate in rows:
        # Pivots sit on whole texels, so both ends are rounded there and the column aims at the
        # rounded tip: the next segment starts exactly where this one ends.
        root, tip = (np.round(burr + to_head @ np.array(point, float)) for point in (root, tip))
        line = tip - root
        length = np.linalg.norm(line)
        dx, dy, dz = line / length
        # R = Rz . Ry . Rx takes the column's +y to (-sin z cos x, cos z cos x, sin x).
        turn = (float(np.degrees(np.arcsin(dz))), 0, float(np.degrees(np.arctan2(-dx, dy))))
        part = whole.add(Part(f"{name}_part_right", pivot=tuple(int(v) for v in root), rotation=turn))
        part.add(Box(f"{name}_right", (1, math.ceil(length), plate))).at((int(root[0]), int(root[1]), int(root[2]) - plate + 1))
    return whole


# The body per form (texels; w x h x l). front: the chest's front face; chest, rump, neck, skull,
# muzzle, ear: box sizes; fore, hind: leg column (depth, height) with the pivot a texel under the
# column's top; tail: its size. The cow is the bull's body with a slimmer neck and small antlers
# (the game scales her smaller). The calf of a few months: the back 16 high (0.84 of the bull's
# 19), the body 15 long (0.75), a larger head (10 long, 0.67 of its body against the bull's 0.60)
# on legs as long as the bull's (10 of 16 show under the chest, leggier), no antlers. Its belly is
# at the bull's height and its hip within a texel of his, so every pose fits all three.
BULL = dict(front=-10, chest=(8, 9, 11), rump=(8, 7, 9), neck=(6, 9, 6), skull=(8, 6, 7), muzzle=(6, 5, 5),
            ear=(3, 4, 1), fore=(2, 14), hind=(4, 15), tail=(2, 4, 1))
CALF = dict(front=-7, chest=(6, 6, 8), rump=(6, 5, 7), neck=(4, 8, 5), skull=(6, 5, 6), muzzle=(4, 4, 4),
            ear=(3, 4, 1), fore=(2, 14), hind=(4, 15), tail=(2, 3, 1))
BODY = {None: BULL, "female": {**BULL, "neck": (4, 9, 6)}, "young": CALF}
BELLY = 10   # the chest's underside, every form
FIT = (HIND_HIPS, 1.0)   # kneel()'s hips and fold for the form being built; build() sets it
COATS = (None, "winter")


def build(form=None):
    """The main model (the bull), or a form: "female" (the cow: a slimmer neck, small antlers with
    fewer tines) or "young" (the calf: small, leggy, a large head, no antlers). Every model has the
    winter coat as textures."""
    mob = Model("reindeer")
    size = BODY[form]
    front = size["front"]
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l) = size["chest"], size["rump"]
    (neck_w, neck_h, neck_l), (skull_w, skull_h, skull_l), (muzzle_w, muzzle_h, muzzle_l) = size["neck"], size["skull"], size["muzzle"]
    back = front + chest_l + rump_l   # the rump's back face

    body = mob.add(Part("body", pivot=(0, 15, 0)))
    body.add(Box("chest", size["chest"])).at((-chest_w // 2, BELLY, front))
    body.add(Box("rump", size["rump"])).at((-rump_w // 2, BELLY + 1, front + chest_l))

    # The neck turns about the middle of its base, so its base stays in the chest from neck up to
    # the graze (as the red deer's, note 25 there).
    neck = body.add(Part("neck", pivot=(0, BELLY + 6, front + 3), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, BELLY + 5, front))

    top = BELLY + 5 + neck_h                            # the neck's top: y 24, the calf's 23
    head = neck.add(Part("head", pivot=(0, top - 1, front + 3), rotation=(HEAD_TILT, 0, 0)))
    skull_y = top - 3
    head.add(Box("skull", size["skull"])).at((-skull_w // 2, skull_y, front - 1))
    muzzle = head.add(Part("muzzle", pivot=(0, skull_y + muzzle_h, front - 1), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", size["muzzle"])).at((-muzzle_w // 2, skull_y, front - 1 - muzzle_l))

    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns.
    skull_top, skull_back = skull_y + skull_h, front - 1 + skull_l
    ear_x = skull_w // 2 - 1
    ear = head.add(Part("ear_right", pivot=(ear_x, skull_top - 1, skull_back - 1), rotation=(0, 0, -55)))
    ear.add(Box("ear_right", size["ear"])).at((ear_x, skull_top - 2, skull_back - 1))
    head.add(mirror(ear))

    if form != "young":
        head.add(mirror(head.add(antler(FEMALE_ANTLER if form == "female" else ANTLER))))

    # Every leg 1 texel in from the body's side; the foreleg a texel behind the chest's front, the
    # hind leg's back 1 texel inside the rump's back.
    for name, (depth, height), z in (("front_leg", size["fore"], front + 1), ("hind_leg", size["hind"], back - 1 - size["hind"][0])):
        leg = Part(f"{name}_right", pivot=(2, height - 1, z + depth // 2))
        leg.add(Box(f"{name}_right", (2, height, depth))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail_w, tail_h, _ = size["tail"]
    tail = body.add(Part("tail", pivot=(0, 17, back)))
    tail.add(Box("tail", size["tail"])).at((-tail_w // 2, 17 - tail_h, back))

    global FIT
    hind_depth, hind_height = size["hind"]
    FIT = ((0, hind_height - 1, back - 1 - hind_depth + hind_depth // 2), 0.7 if form == "young" else 1.0)
    walk(mob)
    trot(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    graze(mob)
    dig(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def walk(mob):
    """Four-beat walk; neck and head nod after each front footfall, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=18, lift=1.5, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "neck", "rotation", x=wave(2, 0.5, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.2), y=wave(1.5, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.3))
    return result


def trot(mob):
    """The travelling trot: diagonal pairs, the body bobs twice a cycle, head a little higher."""
    anim = mob.animation("trot", 0.6, "loop")
    result = gait.walk(mob, anim, gait.TROT, swing=22, lift=1.5, body=gait.body_motion(pitch=0.6, heave=0.2))
    curve(anim, "neck", "rotation", x=6 + wave(1.5, 0.3, -0.1))
    curve(anim, "head", "rotation", x=-3 + wave(1.5, 0.3, -0.2))
    curve(anim, "tail", "rotation", x=-10 + wave(4, 0.3, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.3, -0.3))
    return result


def run(mob):
    """Escape gallop: the body rocking once a stride, head forward, tail up, ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=30, lift=1.5,
                       body=gait.body_motion(pitch=wave(2.5, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    curve(anim, "neck", "rotation", x=-10 + wave(5, RUN, 0.2))
    curve(anim, "head", "rotation", x=-4 + wave(3, RUN, 0.3))
    curve(anim, "tail", "rotation", x=-55 + wave(8, RUN, 0.4))
    curve(anim, "ear_right", "rotation", x=20 + wave(3, RUN, 0.4), y=-35, z=-10)
    curve(anim, "ear_left", "rotation", x=20 + wave(3, RUN, 0.4), y=35, z=10)
    return result


def breathe(mob):
    """The deep barrel widens and narrows, one breath in 2 s; the height by a third as much."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1.25, 1.5, 0.3))


def gestures(mob):
    """An ear flicks back and out; the short tail flicks up and to the side."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", x=twitch(0.05, -15, length=0.4), z=twitch(0.05, 25, length=0.4))


def graze(mob):
    """Neck down to lichen or grass, a pull of the head every second with chewing between (the loop
    section, two pulls), up again. Only neck, head and ears move, so it plays over the walk."""
    anim = mob.animation("graze", 5.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.2, GRAZE, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    for start in (1.85, 2.85):
        t.at(start, GRAZE_PULL, ease="out").at(start + 0.35, GRAZE, ease="in")
    t.at(3.85, GRAZE_PULL, ease="out")
    t.at(5.05, REST, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.write()


def dig(mob):
    """Cratering: the head goes down to the spot, the right fore hoof paws back through the snow, one
    stroke in 0.6 s (the loop section: three strokes), then the muzzle into the hole and up again."""
    anim = mob.animation("dig", 5.4, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance={"rotation": 0.1})
    t.at(0, REST).at(0.6, LOOK, ease="in_out", lag=LATE)
    for start in (0.6, 1.2, 1.8, 2.4):
        t.at(start + 0.25, PAW_REACH, ease="out").at(start + 0.6, PAW_SCRAPE, ease="in")
    t.at(3.4, LOOK, ease="in_out")
    t.at(4.0, GRAZE, ease="in_out", lag=LATE)
    t.hold(until=4.5, lag={})
    t.at(5.2, REST, ease="in_out", lag=LATE)
    t.write()


def sleep(mob):
    """Lies down front end first, sleeps with the head low, breathing slowly with an ear twitch (the
    loop section), then wakes, gets up hind end first (the hurry stretch) and shakes."""
    anim = mob.animation("sleep", 17.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    KNEEL, HOCKS_BEND = kneel(*FIT)
    t.at(0, REST).at(0.5, LOOK_DOWN, lag={})
    t.at(1.0, KNEES_BEND, lag={})
    t.at(1.7, KNEEL, ease="in", lag=LATE)
    t.hold(until=2.0, lag={})
    t.at(2.4, HOCKS_BEND, lag={})
    t.at(3.0, LYING, ease="in", lag=LATE)
    t.at(3.8, SLEEPING, lag=LATE)
    t.hold(until=10.8, lag={})
    t.at(11.6, LYING, lag=LATE)
    t.hold(until=12.4, lag={})
    t.at(13.5, HOCKS_BEND, ease="in_out", lag=LATE)
    t.at(14.0, KNEEL, ease="in_out")
    t.hold(until=14.4, lag={})
    t.at(15.2, FRONT_UP, ease="in_out", lag={**LATE, "front_leg_right": 0.25, "front_leg_left": 0.3})
    t.at(15.8, REST, ease="in_out", lag={"front_leg_left": 0.2})
    t.hold(until=17.0, lag={})
    asleep = (4.2, 10.6)
    t.add("body", "scale", x=between(wave(0.015, 3.0), *asleep))          # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), *asleep))
    t.add("ear_left", "rotation", x=twitch(7.0, 14))
    shake_at = 16.1
    decay = lambda s: np.clip(1 - (s - shake_at) / 0.8, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("neck", 4, 0.03), ("ear_right", 18, 0.1),
                                ("ear_left", 18, 0.1), ("tail", 14, 0.2)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 0.85, fade=0.1))
    t.write()
