"""The moose (the main model: the bull).

Size: card 2.7 x 2.1 x 0.9 blocks -> about 43 long, 34 high at the withers, 14 wide texels.
The antlers stand above the withers and out past the body.

Approach: blocky, as the style guide asks (owner's 3D review: 55 boxes with stepped antler palms
and knee joints were too detailed, the legs too thick). One box per body part: a deep chest, a
narrower rump, one upright hump on the shoulders, one neck, a skull and a long muzzle that hangs below it. Stockings,
hooves, nose and eyes painted. Only the antlers are built in detail: palmate, in 3D.

Part list (texels, w x h x l):
  body              chest 10x13x14 (deep and narrow, as a moose is from the front), rump 8x11x13
    hump            10x3x10, upright on the chest over the shoulders, flush with its sides and front (female 8 wide)
    neck            6x11x13, rising 10 degrees; it turns inside the chest
      bell          the dewlap: 2x5x3 under the throat, its top row inside the neck (female 2x3x3, old 2x7x3)
      head          skull 8x8x8; rests 24 degrees nose-down
        muzzle      6x7x8, a texel lower than the skull: the overhanging nose, the mouth painted under it
        ear_right/left     3x5x1, upright, 12 degrees out, behind the antlers (notes 11, 13)
        antler_right/left  3D and palmate (antler()): beam 6x2x2 out sideways; palm 7x8x1 rising from its end, face
                           forward, leaning 25 degrees out and turned 30 back, with three tines 1x3x1 on its top;
                           a brow branch 1x2x6 forward from the beam with a tine
    front_leg_right/left   3 wide, 3 deep, 23 long (19 below the chest), the shin below the knee at 10
    hind_leg_right/left    3 wide, 3 deep, 24 long (20 below the rump), the shin below the hock at 11
    tail            2x4x1, from the back's height down the rump
  31 boxes, 14 of them the antlers, the signature feature. A knee turns about the leg's front edge, a hock about its
  back edge (jointed_leg).
  Forms: female (no antlers, the chest 2 narrower, a short bell), old (palm 8x9 with a fourth tine, leaning further
  out, a long bell).

Proportion sheet (against the body length 27 = chest 14 + rump 13):
  head about 16 long (skull 8 + muzzle 8) = 0.59; red deer 0.52: a moose's head is long and heavy
  leg 19 visible under the chest; legs / withers 19/35 = 0.54 (a real moose about 0.55-0.6)
  withers 35 (over the front legs), rump 31: the hump stands 4 higher
  body 10 wide, 13 deep: narrow (red deer 8 x 10, cow 12 x 10)

Signature features: long legs, shoulder hump, long drooping head with an overhanging nose, the
  bell, broad palmate antlers (and the pale stockings, painted).

Face (front of the skull, 8 wide x 8 high, top row first; E eye on the side, M muzzle):
  . . . . . . . .   row 1   antler beams out of the sides at the top, ears behind them
  E . . . . . . E   row 2   eyes on the sides of the skull, near its front
  E M M M M M M E   row 3   muzzle 6 wide (x -3..3), 7 high, 8 long, its bottom row below the skull
  . M M M M M M .   ...
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, between, curve, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import numpy as np

import texture

NECK_LIFT = 10     # pitch: the neck's front up at rest, no higher than the hump behind it
HEAD_PITCH = -24   # pitch: the nose down at rest
UNDER = 0.4        # how far a folded shin lies inside the thigh's upper and outer face

# Each form's boxes: (size, corner) per box, pivots, the legs as (size, front z, joint height). The neck is set out
# level; neck_pivot is (y, z) where it turns, reach its length in front of that, the rest lies behind it and neck_low
# below it. graze, browse, warn, thrust, sleeping: the neck's and the head's pitch in low grass, at a shrub, in the
# threat, before the push and with the chin on the ground; awake: the neck's while it lies and looks. tuck, out: how far
# the folded forelegs lie inside the body's side and the hind legs outside it. bell: how far the dewlap hangs. palm: the
# antler's palm (width, height, lean outward, tines), None without antlers.
BULL = dict(chest=((10, 13, 14), (-5, 19, -13)), rump=((8, 11, 13), (-4, 20, 1)), hump=((10, 3, 10), (-5, 32, -13)),
            neck=(6, 11, 13), neck_low=6, neck_pivot=(26, -10), reach=10, skull=(8, 8, 8), muzzle=(6, 7, 8), ear=(3, 5, 1),
            tail=(2, 4, 1), front_leg=((3, 23, 3), -12, 10), hind_leg=((3, 24, 3), 10, 11), inset=0,
            graze=(-24, -50), browse=(-32, -44), warn=(-14, -34), thrust=(-24, -52), sleeping=(-12, -8), awake=16,
            neck_sink=0.4, tuck=-0.6, out=0.6, bell=4, palm=(7, 8, 27, 3))
SHAPES = {
    None: BULL,
    "female": {**BULL, "chest": ((8, 13, 14), (-4, 19, -13)), "hump": ((8, 3, 10), (-4, 32, -13)), "bell": 2, "palm": None},
    "old": {**BULL, "bell": 6, "palm": (8, 9, 31, 4)},
}

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.64), "fore_left": (0.25, 0.64), "hind_right": (0.5, 0.64), "fore_right": (0.75, 0.64)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.02, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.52, 0.42)}   # diagonal pairs
# Gallop: the hind feet land one after the other, then the fore feet (a guess from deer in general, not measured);
# the left hind foot first, as in the walk and the trot, so the legs agree while the game fades between them.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.4, 0.28), "fore_right": (0.5, 0.28)}
WALK_SWING, TROT_SWING, RUN_SWING = 16.3, 18.25, 27.8   # keep the strides the game knows (moose.play.json)
RUN = 0.59    # seconds a gallop stride: with swing 29 a 5 block stride, the plan's 8.5 blocks/s (#253), long and not frantic
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot forward.
EARS_BACK = Pose(ear_right=rot(20, -35, 20), ear_left=rot(20, 35, -20))
LATE = {"bell": 0.1, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.1}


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

    def lowered(neck, head, lean=0):
        """The neck at one pitch and the head at another, on a body whose front leans down by `lean`; the neck turns
        down at the chest and the bell hangs plumb under it."""
        return Pose(neck=rot(neck - neck_lift + lean), head=rot(head - neck + neck_lift - head_pitch),
                    bell=rot(0.6 * (neck_lift - neck)))
    # Lying down front end first: on its knees, the shins flat behind them, the rump still high.
    lean = np.degrees(np.arcsin(knee / (hips[2] - shoulder)))
    kneel = Pose(body=rot(-lean, about=hips), neck=rot(6), head=rot(lean / 2)) | folded(
        rot(lean + 8), rot(lean), front_shin=rot(-98) + pos(0, 0, UNDER))
    # On the belly, every leg flat on the ground and folded together. Foreleg: the forearm points forward and only the
    # knee looks out of the chest, the shin lies back inside it. Hind leg: the thigh lies back along the flank with the
    # hock at the rump, the shin forward again inside it. Both shins end UNDER the thigh's upper and outer face, so the
    # thigh stays in front of them all the way down.
    down = belly - 0.3
    knee_at = shape["chest"][1][2] - 2                         # z of the knee, 2 in front of the chest
    hock_at = shape["rump"][1][2] + shape["rump"][0][2] - 1    # z of the hock, a texel inside the rump's back
    fore = rot(90) + pos(shape["tuck"], front_d - 0.8 + UNDER - front_h + down, knee_at - shoulder + front_h - knee)
    hind = rot(-90) + pos(shape["out"], 1.2 + UNDER - hind_h + down, hock_at - hips[2] - hind_h + hock)
    lying = Pose(body=pos(0, -down, 0), neck=rot(shape["sleeping"][0] - neck_lift) + pos(0, shape["neck_sink"], 0),
                 head=rot(shape["sleeping"][1] - shape["sleeping"][0] + neck_lift - head_pitch), tail=rot(6)) | folded(
        fore, hind, front_shin=rot(-180) + pos(-UNDER, 0, front_d + UNDER),
        hind_shin=rot(180) + pos(-UNDER, 0, -hind_d - UNDER))
    lying |= Pose(bell=rot(-85) + pos(0, 3, 0))            # the bell lies back along the throat
    awake = lying | Pose(bell=rot(-70) + pos(0, 2, 0), neck=rot(shape["awake"] - neck_lift), head=rot(neck_lift - shape["awake"]))
    warn = lowered(*shape["warn"]) | Pose(tail=rot(-15)) | EARS_BACK
    raised = Pose(body=rot(12, about=hips), neck=rot(-6), head=rot(-6), tail=rot(-20), front_leg_right=rot(48),
                  front_shin_right=rot(-75), front_leg_left=rot(4), front_shin_left=rot(-40), hind_leg_right=rot(-12),
                  hind_leg_left=rot(-12)) | EARS_BACK
    return {"kneel": kneel, "lying": lying, "lying_awake": awake, "browse": lowered(*shape["browse"]), "warn": warn,
            # Low grass: down on the front knees, as a moose does, its neck being short for its legs.
            "graze": kneel | lowered(*shape["graze"], lean=lean) | Pose(tail=rot(0)),
            "stamp_up": warn | Pose(front_leg_right=rot(30), front_shin_right=rot(-55)),
            "raise": raised,
            "hit": lowered(0, -34) | Pose(front_leg_right=rot(13), tail=rot(-10)) | EARS_BACK,
            "back": Pose(front_leg_right=rot(12), front_shin_right=rot(-30)),
            "thrust_low": Pose(body=pos(0, -1, 1)) | lowered(*shape["thrust"]) | EARS_BACK,
            "thrust_up": Pose(body=pos(0, 0, -4), tail=rot(-20)) | lowered(12, -26) | EARS_BACK}


POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
POSE = {}                     # the poses of the model being built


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


def antler(palm, skull_x, top, z):
    """The right antler, head-local: the beam runs out sideways from the skull; at its end the palm rises as a broad
    plate with tines along its top, its face turned forward and out, leaning out and sweeping back; a brow branch runs
    forward from the beam with a tine at its tip. The beam turns back by the head's pitch, so the antler stands upright
    while the head is at rest. On a part, -z leans its top out, -y turns its outer edge back, -x tips its top forward."""
    width, height, lean, tines = palm
    beam = Part("antler_right", pivot=(skull_x - 1, top - 1, z + 1), rotation=(-HEAD_PITCH, 0, 5))
    beam.add(Box("beam_right", (6, 2, 2))).at((skull_x - 1, top - 1, z))
    x = skull_x + 4
    plate = beam.add(Part("palm_right", pivot=(x + 1, top, z + 1), rotation=(20, 30, -lean)))
    plate.add(Box("palm_right", (width, height, 1))).at((x, top - 1, z))
    for i in range(tines):
        plate.add(Box(f"tine_{i + 1}_right", (1, 3, 1))).at((x + round(i * (width - 1) / (tines - 1)), top - 1 + height, z))
    brow = beam.add(Part("brow_right", pivot=(skull_x + 2, top, z + 1), rotation=(15, -20, 0)))
    brow.add(Box("brow_right", (1, 2, 6))).at((skull_x + 2, top - 1, z - 5))
    brow.add(Box("brow_tine_right", (1, 2, 1))).at((skull_x + 2, top + 1, z - 5))
    return beam


def build(form=None):
    """The main model (the bull), or a form: "female" (no antlers, chest 2 texels narrower, short dewlap,
    lighter coat) or "old" (wider palms with a fourth tine, a greyer face, a long dewlap). Every model has
    the coats "dark" and "winter" as textures."""
    shape = SHAPES[form]
    mob = Model("moose")

    body = mob.add(Part("body", pivot=(0, 25, 0)))
    for name in ("chest", "rump", "hump"):
        body.add(Box(name, shape[name][0])).at(shape[name][1])

    # The neck and what it carries are set out level here; NECK_LIFT raises them, and the head turns back.
    neck_w, neck_h, _ = shape["neck"]
    pivot_y, pivot_z = shape["neck_pivot"]
    neck_y, neck_z = pivot_y - shape["neck_low"], pivot_z - shape["reach"]
    neck = body.add(Part("neck", pivot=(0, pivot_y, pivot_z), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", shape["neck"])).at((-neck_w // 2, neck_y, neck_z))
    bell = neck.add(Part("bell", pivot=(0, neck_y, neck_z + 2), rotation=(-NECK_LIFT, 0, 0)))
    bell.add(Box("bell", (2, shape["bell"] + 1, 3))).at((-1, neck_y - shape["bell"], neck_z + 1))   # its top row inside the neck

    # The skull hangs over the neck's end by 2 and stands a texel above it, so it covers the neck's top edge.
    (skull_w, skull_h, skull_l), (muzzle_w, _, muzzle_l) = shape["skull"], shape["muzzle"]
    head = neck.add(Part("head", pivot=(0, neck_y + neck_h - 2, neck_z), rotation=(HEAD_PITCH - NECK_LIFT, 0, 0)))
    skull_y, skull_z = neck_y + neck_h + 1 - skull_h, neck_z + 2 - skull_l
    head.add(Box("skull", shape["skull"])).at((-skull_w // 2, skull_y, skull_z))
    muzzle = head.add(Part("muzzle", pivot=(0, skull_y + 3, skull_z)))
    muzzle.add(Box("muzzle", shape["muzzle"])).at((-muzzle_w // 2, skull_y - 1, skull_z - muzzle_l))

    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns.
    ear_x, skull_top, ear_z = skull_w // 2 - 2, skull_y + skull_h, skull_z + skull_l - 1
    ear = head.add(Part("ear_right", pivot=(ear_x, skull_top, ear_z), rotation=(0, 0, -12)))
    ear.add(Box("ear_right", shape["ear"])).at((ear_x, skull_top - 1, ear_z))
    head.add(mirror(ear))
    if shape["palm"]:
        head.add(mirror(head.add(antler(shape["palm"], skull_w // 2, skull_top, skull_z + 3))))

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
    for animate in (walk, trot, run, breathe, sway, gestures, graze, browse, sleep, shake, warn, attack, thrust):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "dark", "winter"):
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
    """Slow four-beat walk with high steps; the head nods once a stride, loose parts late."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, GAIT, swing=WALK_SWING, lift=3, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    calm_body(anim, 2)
    bend_joints(anim, GAIT, 1.2, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(1.5, 1.2, -0.1))
    curve(anim, "head", "rotation", x=wave(-1, 1.2, -0.1))
    curve(anim, "bell", "rotation", x=wave(5, 1.2, -0.3))
    curve(anim, "tail", "rotation", z=wave(5, 1.2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 1.2, -0.3))
    return result


def trot(mob):
    """Hurrying: diagonal pairs, high knees, head held level, the dewlap swinging late."""
    anim = mob.animation("trot", 0.8, "loop")
    result = gait.walk(mob, anim, TROT, swing=TROT_SWING, lift=3, body=gait.body_motion(heave=0.3, roll=0.6))
    calm_body(anim, 2)
    bend_joints(anim, TROT, 0.8, knee=45, hock=30)
    curve(anim, "neck", "rotation", x=-3 + wave(1, 0.8, -0.1))
    curve(anim, "head", "rotation", x=3 + wave(-1, 0.8, -0.1))
    curve(anim, "bell", "rotation", x=-6 + wave(8, 0.8, -0.3))
    curve(anim, "tail", "rotation", x=-10 + wave(4, 0.8, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, 0.8, -0.3), y=-15 * sign)
    return result


def run(mob):
    """A gallop: the body rocks once a stride, the neck low and forward and turning against it, so the head
    only nods slowly; ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, lift=3, body=gait.body_motion(pitch=wave(2, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    calm_body(anim, 1)
    bend_joints(anim, GALLOP, RUN, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-10 + wave(-2.8, RUN, 0.1))
    curve(anim, "head", "rotation", x=8 + wave(0.8, RUN, 0.1))
    curve(anim, "bell", "rotation", x=-14 + wave(8, RUN, 0.05))
    curve(anim, "tail", "rotation", x=-25 + wave(6, RUN, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, RUN, 0.3), y=-35 * sign, z=-10 * sign)
    return result


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the barrel widens
    and settles, one breath in 2.5 s, and rises a third as much. Head, legs and tail keep their size
    and place."""
    anim = mob.animation("breathe", 5.0, "loop")
    width, height = 1.01 + wave(0.01, 2.5), 1.003 + wave(0.003, 2.5)    # 0 to 2 % wider, 0.6 % taller
    curve(anim, "body", "scale", x=width, y=height)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part)):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), y=lambda t: 1 / height(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              y=lambda t, d=arm[1]: (1 / height(t) - 1) * d)


def sway(mob):
    """At ease: the heavy head drifts slowly a little to each side (the large mob's figures)."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(6, 8.0))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """Short one-shots of one part, from rest to rest; the game plays them at random on top of whatever
    the moose does, unless something claims the part. The upright ear tips back once."""
    for side in ("right", "left"):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, 24, 0.35))
    anim = mob.animation("tail_swish", 0.7, "once")
    curve(anim, "tail", "rotation", x=flick(0.05, -10, 0.6), z=flick(0.05, 22, 0.6))


def shake(mob):
    """Shakes its head dry: twice round to each side; the neck twists a little, throat flap and ears swing late."""
    anim = mob.animation("shake", 1.3, "once")
    for part, size, late in (("neck", 4, 0.0), ("head", 14, 0.05), ("bell", 24, 0.15), ("ear_right", 12, 0.1), ("ear_left", 12, 0.1)):
        curve(anim, part, "rotation", z=between(wave(size, 0.5, -late), 0.1, 1.15, fade=0.2))


# The loop sections must close within check's 0.2 degree and 0.02 texel.
CLOSE = {"rotation": 0.1, "position": 0.01}
GRAZE = (1.4, 3.0)    # the loop section: one pull at the grass


def graze(mob):
    """Low grass: down on the front knees (the way in), muzzle in the grass, one pull (the loop section), up again."""
    anim = mob.animation("graze", 4.5, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.2, POSE["graze"], ease="in_out", lag=LATE)
    t.hold(until=GRAZE[1] + 0.05, lag={})
    t.at(4.4, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", x=once(GRAZE, 6))
    t.write()


BROWSE = (1.2, 2.8)   # the loop section: one pull at the shrub


def browse(mob):
    """Tall grass or a shrub: only the neck and head go down; the head pulls once (the loop section), then up again.
    Legs and body stay free, so it plays over the walk."""
    anim = mob.animation("browse", 4.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.0, POSE["browse"], ease="in_out", lag=LATE)
    t.hold(until=BROWSE[1] + 0.05, lag={})
    t.at(3.9, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", x=once(BROWSE, 6))
    t.write()


WARN = (0.7, 1.8)     # the loop section: one stamp


def warn(mob):
    """Ears back, head low (the way in); the right front hoof stamps once (the loop section), then back to rest."""
    anim = mob.animation("warn", 2.6, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.55, POSE["warn"], ease="in_out", lag=LATE)
    t.hold(until=0.9, lag={})
    t.at(1.3, POSE["stamp_up"], ease="out").at(1.45, POSE["warn"], ease="in")    # up in 0.4 s, down in 0.15 s, so it hits
    t.hold(until=WARN[1] + 0.05, lag={})
    t.at(2.5, REST, lag=LATE)
    t.write()


def attack(mob):
    """Rises and strikes down with the right front hoof (the hit lands at 0.55 s), then sets it back."""
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.35, POSE["raise"], ease="out", lag=LATE).at(0.55, POSE["hit"], ease="in", lag=LATE)
    t.hold(until=0.85, lag={})
    t.at(1.1, POSE["back"]).at(1.4, REST)
    t.write()


ASLEEP = (4.0, 7.0)   # the sleep's loop section: one slow breath


def sleep(mob):
    """Down on the knees first, then the rump, the head last (the way in). Asleep on the belly, legs folded under, the
    chin on the ground: one slow breath (the loop section). The head comes up and looks to one side; it gets up rump
    first, then the front (the card's hurry stretch)."""
    anim = mob.animation("sleep", 12.0, "once")
    t = Timeline(anim, ground=True, loose=("neck",), tolerance=CLOSE)
    t.at(0, REST).at(1.1, POSE["kneel"], lag=LATE)
    t.at(2.3, POSE["lying_awake"], lag=LATE)
    t.hold(until=2.6, lag={})
    t.at(3.7, POSE["lying"], lag=LATE)
    t.hold(until=ASLEEP[1] + 0.1, lag={})                                 # asleep
    t.at(8.4, POSE["lying_awake"], lag=LATE)                              # wakes, the head comes up
    t.hold(until=9.5, lag={})
    t.at(10.7, POSE["kneel"], lag=LATE)                                   # rump first
    t.at(11.8, REST, lag=LATE)                                            # stands
    t.add("body", "position", y=once(ASLEEP, 0.3))
    t.add("neck", "rotation", y=flick(8.1, 16, 1.5))                      # looks to one side
    t.write()


def thrust(mob):
    """Bull: head low, then a push forward and up with the antlers."""
    anim = mob.animation("thrust", 2.2, "once")
    t = Timeline(anim, planted=FEET)
    t.at(0, REST).at(0.6, POSE["thrust_low"], ease="in_out", lag=LATE)
    t.at(0.9, POSE["thrust_up"], ease="in", lag=LATE)
    t.hold(until=1.3, lag={})
    t.at(2.1, REST, lag=LATE)
    t.write()
