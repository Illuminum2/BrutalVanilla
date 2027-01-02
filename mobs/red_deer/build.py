"""The red deer: the main model (the stag), its forms female and old, and the coats highland and winter.

Size: card 2.0 x 1.4 x 0.7 blocks -> about 32 long (nose to tail), 22 high at the withers,
11 wide texels. Head, neck and antlers stand above the withers.

Approach: blocky, as the style guide asks (owner's 3D review: 42 boxes, 14 of them tiny, were
3D pixel art). One box per body part, the body two shaped boxes as the ibex's; the mane, belly, rump
patch, stockings and hooves are painted. Only the antlers are built in detail: real 3D tines 1 texel thick.

Part list (texels, w x h x l):
  body              chest 8x10x11 (the withers), rump 8x8x10: the back falls a texel to the rump
    neck            4x6x12 (the hind's 4x5, the old stag's 4x7 deep) with one thickness, up 60 degrees; it turns
                    inside the chest, so its hidden end never comes up through the back. The mane is painted on it
      head          skull 6x6x7, muzzle 4x3x4; rests 14 degrees nose-down
        jaw         4x1x4 under the muzzle; only it opens (note 10)
        ear_right/left      3x5x1 each, behind the antlers, splayed out
        antler_right/left   1 texel thick, in 3D (ANTLER): lower beam 1x8x1 back and out, upper
                            beam 1x7x1 curving in, brow 1x6x1, trez 1x5x1 forward, up and in, crown
                            tines 1x4x1 forward and back: each its own part
    front_leg_right/left  2 wide, 3 deep, 15 long (12 below the chest), the shin below the knee at 6
    hind_leg_right/left   2 wide, 3 deep, 17 long (13 below the rump), the shin below the hock at 7
    tail            2x4x1, from the back's height down the rump
  28 boxes, 12 of them the antlers, the signature feature. A knee turns about the leg's front edge, a hock about its
  back edge (jointed_leg).
  Forms: female (no antlers, a slimmer neck: 16 boxes), old (antlers spread wider, a bez tine and a third crown
  tine: 32 boxes). Coat highland: greyer, the mane painted further up the neck (note 33: no mane box). Coat
  winter: grey-brown, the mane darker and further up the neck; no coat-only parts.

Proportion sheet (against the body length 21 = chest 11 + rump 10):
  head 11 long (skull 7 + muzzle 4) = 0.52; cow 6/18 = 0.33, moose 0.48: a deer's head is long
  leg 12 visible under the chest = 0.57; cow 12/18 = 0.67, but the deer's body is only 10 deep
  leg / withers height 12/22 = 0.55 (a real red deer about 0.58)
  body 8 wide and 10 deep against the cow's 12 and 10: slim; legs 2 wide and 3 deep (ibex 3, cow 4)
  withers 22, rump 21

Signature features: tall branching antlers, the long neck carried up, big ears, slim legs
(and the pale rump patch and dark mane, painted).

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   row 1   ears and antler beams above, at x 2..5 and -5..-2
  E . . . . E   row 2   eyes on the sides of the skull
  E M M M M E   row 3   muzzle 4 wide (x -2..2), 4 long in front of the skull
  . M M M M .   row 4
  . M M M M .   row 5
  . J J J J .   row 6   jaw 4 wide under the muzzle, level with the skull's underside
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LIFT = 60    # pitch: the neck's front up at rest
HEAD_PITCH = -14  # pitch: the nose down at rest

# Each form's boxes: (size, corner) per box, pivots, the legs as (size, front z, joint height). The neck is set out
# level; neck_pivot is (y, z) where it turns, reach its length in front of that, 2 texels lie behind it and 3 (the
# hind's 2) below it. graze, sleeping: the neck's and the head's pitch at the grass and with the chin on the ground;
# awake: the neck's while it lies and looks. tuck, out: how far the folded forelegs lie inside the body's side and the
# hind legs outside it.
STAG = dict(chest=((8, 10, 11), (-4, 12, -10)), rump=((8, 8, 10), (-4, 13, 1)),
            neck=(4, 6, 12), neck_low=3, neck_pivot=(18, -6), reach=10, front_leg=((2, 15, 3), -9, 6),
            hind_leg=((2, 17, 3), 7, 7), inset=0, graze=(-56, -74), sleeping=(-25, 0), awake=40, neck_sink=0,
            tuck=-0.3, out=0.6)
SHAPES = {None: STAG, "female": {**STAG, "neck": (4, 5, 12), "neck_low": 2}, "old": {**STAG, "neck": (4, 7, 12), "sleeping": (-20, 0)}}

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground
# (a guess from footage of deer in general, not measured). The left hind lands first, as in the
# walk and the trot, so the legs agree while the game fades from one gait to the next.
GALLOP = {"hind_left": (0.0, 0.25), "hind_right": (0.1, 0.25), "fore_left": (0.4, 0.25), "fore_right": (0.5, 0.25)}
WALK_SWING, TROT_SWING, RUN_SWING = 20, 23.2, 29.2   # keep the strides the game knows (red_deer.play.json)
RUN = 0.52   # seconds a gallop stride: long leaps, the plan's 8.2 blocks/s (#253) at 2 strides a second
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.1}

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward; on an ear +x tips it back.
EARS_BACK = Pose(ear_right=rot(20, -35, -10), ear_left=rot(20, 35, 10))   # tipped back onto the head (note 20)
EARS_FORWARD = Pose(ear_right=rot(-15, 0, 25), ear_left=rot(-15, 0, -25))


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
    # Only the neck and the head go down, so it plays over the walk; the neck turns down at the chest.
    graze_neck, graze_head = shape["graze"]
    grazing = Pose(neck=rot(graze_neck - neck_lift), head=rot(graze_head - graze_neck + neck_lift - head_pitch))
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
    alert = Pose(neck=rot(15), head=rot(-5), tail=rot(-60)) | EARS_FORWARD
    # Clash: the head goes down so the antlers point forward, the body leans in on the braced legs.
    lower = Pose(neck=rot(-48), head=rot(-22)) | EARS_BACK
    engage = lower | Pose(body=rot(-3, about=hips) + pos(0, 0, -0.6), neck=rot(-52), tail=rot(-20))
    return {"grazing": grazing, "kneel": kneel, "lying": lying, "lying_awake": awake,
            "alert": alert, "stamp_up": alert | Pose(front_leg_right=rot(38), front_shin_right=rot(-70)),
            "roar": Pose(neck=rot(-14), head=rot(40)) | EARS_BACK, "lower": lower, "engage": engage,
            "push": engage | Pose(body=rot(-4.5, about=hips) + pos(0, 0, -1.6), neck=rot(-54))}


POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
POSE = {}                     # the poses of the model being built

# The right antler in 3D (note 26): every segment a 1x1 column in a part of its own, set at its
# angle (pitch, yaw, roll; on a tine -x tips it forward and +y turns it in towards the head's middle), given for a
# skull with its top front corner at SKULL.
# The lower beam rises back and out, the upper beam curves back in, so the two antlers form a wide
# lyre seen from the front; brow and trez point forward, up and in, and the crown forks into
# a forward and a back tine beside the beam's tip. Rows: name, parent, base (pivot = box corner),
# length, rotation.
SKULL = (33, -11)
ANTLER = (
    ("beam_1", None, (2, 33, -8), 8, (25, 0, -40)),
    ("brow", "beam_1", (2, 34, -8), 6, (-75, 25, 0)),
    ("beam_2", "beam_1", (2, 41, -8), 7, (10, 0, 22)),
    ("trez", "beam_2", (2, 42, -8), 5, (-60, 20, 0)),
    ("crown_1", "beam_2", (2, 47, -7), 4, (-45, 30, 0)),
    ("crown_2", "beam_2", (2, 47, -8), 4, (35, -25, 10)),
)
# The old stag's: spread wider, a bez tine above the brow and a third crown tine.
OLD_ANTLER = tuple(
    ("beam_1", None, (2, 33, -8), 8, (25, 0, -47)) if row[0] == "beam_1" else row for row in ANTLER) + (
    ("bez", "beam_1", (2, 38, -8), 4, (-65, 15, 0)),
    ("crown_3", "beam_2", (2, 46, -8), 4, (-15, 45, 0)),
)


def jointed_leg(name, shape):
    """The right leg: a thigh box and a shin box end to end, both the same width and depth.

    Joints: a knee folds back about the leg's front edge, a hock folds forward about its back edge. So the shin's far
    top corner turns up into the thigh, where nobody sees it, and the edge it folds about stays closed: no corner ever
    stands out in front of the leg or behind it."""
    (w, h, d), z, joint = shape[f"{name}_leg"]
    x = shape["chest"][0][0] // 2 - w - shape["inset"]
    leg = Part(f"{name}_leg_right", pivot=(x + 1, h, z + 1))
    leg.add(Box(f"{name}_leg_right", (w, h - joint, d))).at((x, joint, z))
    edge = z if name == "front" else z + d
    shin = leg.add(Part(f"{name}_shin_right", pivot=(x + 1, joint, edge)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((x, 0, z))
    return leg


def build(form=None):
    """The main model (the stag) or a form: "female" (the hind) or "old". Every model has the coats as textures."""
    shape = SHAPES[form]
    mob = Model("red_deer")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    for name in ("chest", "rump"):
        body.add(Box(name, shape[name][0])).at(shape[name][1])

    # The neck and what it carries are set out level here; NECK_LIFT raises them, and the head turns back.
    neck_w, neck_h, _ = shape["neck"]
    pivot_y, pivot_z = shape["neck_pivot"]
    neck_y, neck_z = pivot_y - shape["neck_low"], pivot_z - shape["reach"]
    neck = body.add(Part("neck", pivot=(0, pivot_y, pivot_z), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", shape["neck"])).at((-neck_w // 2, neck_y, neck_z))

    # The skull hangs over the neck's end by 2 and stands a texel above it, so it covers the neck's top edge (note 28).
    head = neck.add(Part("head", pivot=(0, neck_y + neck_h - 2, neck_z), rotation=(HEAD_PITCH - NECK_LIFT, 0, 0)))
    skull_y, skull_z = neck_y + neck_h - 5, neck_z - 5
    head.add(Box("skull", (6, 6, 7))).at((-3, skull_y, skull_z))
    head.add(Box("muzzle", (4, 3, 4))).at((-2, skull_y + 1, skull_z - 4))
    jaw = head.add(Part("jaw", pivot=(0, skull_y + 1, skull_z)))
    jaw.add(Box("jaw", (4, 1, 4))).at((-2, skull_y, skull_z - 4))

    ear = head.add(Part("ear_right", pivot=(2, skull_y + 6, skull_z + 5), rotation=(0, 0, -40)))
    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns (note 19).
    ear.add(Box("ear_right", (3, 5, 1))).at((2, skull_y + 5, skull_z + 5))
    head.add(mirror(ear))
    if form != "female":     # the hind has no antlers
        head.add(mirror(head.add(antler(form, skull_y + 6 - SKULL[0], skull_z - SKULL[1]))))

    for name in ("front", "hind"):          # flush with the body's sides, a texel in from its ends
        leg = jointed_leg(name, shape)
        body.add(leg)
        body.add(mirror(leg))

    (_, rump_h, rump_l), (_, rump_y, rump_z) = shape["rump"]
    tail = body.add(Part("tail", pivot=(0, rump_y + rump_h, rump_z + rump_l)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, rump_y + rump_h - 4, rump_z + rump_l))

    POSE.clear()
    POSE.update(poses(shape))
    for animate in (walk, trot, run, breathe, sway, gestures, graze, alert, roar, clash, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "highland", "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def antler(form, up, back):
    """The right antler (ANTLER; OLD_ANTLER for the old stag), 1 texel thick, in 3D, moved to where the skull is."""
    parts = {}
    for name, parent, (x, y, z), length, rotation in OLD_ANTLER if form == "old" else ANTLER:
        base = (x, y + up, z + back)
        part = Part("antler_right" if parent is None else f"{name}_right", pivot=base, rotation=rotation)
        part.add(Box(f"{name}_right", (1, length, 1))).at(base)
        if parent is not None:
            parts[parent].add(part)
        parts[name] = part
    return parts["beam_1"]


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
    """Light four-beat walk, head high; the head nods once a stride, ears and tail late."""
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
    """Hurrying on diagonal pairs, the head held steady and higher than in the run; the tail a little raised."""
    anim = mob.animation("trot", 0.7, "loop")
    result = gait.walk(mob, anim, gait.TROT, swing=TROT_SWING, body=gait.body_motion(roll=0.5))
    calm_body(anim, 2)
    bend_joints(anim, gait.TROT, 0.7, knee=45, hock=30)
    curve(anim, "neck", "rotation", x=wave(1, 0.7, -0.05))
    curve(anim, "head", "rotation", x=wave(-1, 0.7, -0.05))
    curve(anim, "tail", "rotation", x=-15 + wave(3, 0.7, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 0.7, -0.3))
    return result


def run(mob):
    """Escape gallop: long leaps, the body rocking once a stride and the neck turning against it, so
    the head stays level, low and forward; tail up, ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(2, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    calm_body(anim, 1)
    bend_joints(anim, GALLOP, RUN, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-24 + wave(-2.8, RUN, 0.1))
    curve(anim, "head", "rotation", x=18 + wave(0.8, RUN, 0.1))
    curve(anim, "tail", "rotation", x=-55 + wave(6, RUN, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=20 + wave(3, RUN, 0.4), y=-35 * sign, z=-10 * sign)
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s (a medium animal, docs/mobs/animating.md,
    Ambients); the height by a third as much. The parts hanging from the body keep size and place."""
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


GRAZE = (1.3, 2.9)    # the loop section: one tug at the grass


def graze(mob):
    """Neck down to the grass; the loop section: the head tugs once and the jaw closes on it. Only neck, head and
    jaw move, so it plays over the walk."""
    anim = mob.animation("graze", 4.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})   # so the loop section closes smoothly
    t.at(0, REST).at(1.1, POSE["grazing"])
    t.hold(until=GRAZE[1] + 0.05, lag={})
    t.at(4.1, REST)
    t.add("head", "rotation", x=once(GRAZE, 5))
    t.add("jaw", "rotation", x=once(GRAZE, -8))
    t.write()


def alert(mob):
    """Freezes: neck up, ears forward, tail up; one stamp of the right fore hoof, holds still listening
    (the loop section), relaxes."""
    anim = mob.animation("alert", 4.0, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.35, POSE["alert"], ease="out", lag=LATE)
    t.at(0.8, POSE["stamp_up"], ease="in_out").at(1.0, POSE["alert"], ease="in")
    t.hold(until=3.0, lag={})
    t.at(3.8, REST, ease="in_out", lag=LATE)
    t.write()


ROAR = (0.8, 2.0)     # the loop section: one bellow


def roar(mob):
    """Stag: neck stretched forward and up; the loop section: one bellow, the jaw opening and neck and head rising
    with it."""
    anim = mob.animation("roar", 3.0, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.05})   # so the loop section closes smoothly
    t.at(0, REST).at(0.6, POSE["roar"], ease="in_out", lag=LATE)
    t.hold(until=ROAR[1] + 0.1, lag={})
    t.at(2.8, REST, ease="in_out", lag=LATE)
    for part, amount in (("jaw", -30), ("head", 6), ("neck", 4)):
        t.add(part, "rotation", x=once(ROAR, amount))
    t.write()


CLASH = (1.2, 2.4)    # the loop section: one push


def clash(mob):
    """Stags in the rut: the head goes down, antlers forward, the body leans in on braced legs; the loop section: one
    push with a twist of the locked antlers; then it breaks off with a toss of the head."""
    anim = mob.animation("clash", 3.9, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.5, POSE["lower"], ease="in_out", lag=LATE)
    t.at(1.0, POSE["engage"], ease="out", lag=LATE)
    t.hold(until=CLASH[0], lag={})
    t.at(sum(CLASH) / 2, POSE["push"], ease="in_out").at(CLASH[1], POSE["engage"], ease="in_out")
    t.at(3.1, Pose(neck=rot(-10), head=rot(10)), ease="out", lag=LATE)     # breaks off, the head tossed up
    t.at(3.7, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", z=once(CLASH, 8))
    t.add("neck", "rotation", y=once(CLASH, 5))
    t.write()


ASLEEP = (3.6, 6.6)   # the sleep's loop section: one slow breath


def sleep(mob):
    """Down on the knees first, then the rump, the head last (the way in). Asleep on the belly, legs folded under, the
    chin near the ground: one slow breath (the loop section). The head comes up and looks to one side; it gets up rump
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
