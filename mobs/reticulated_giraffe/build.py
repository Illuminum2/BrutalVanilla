"""The reticulated giraffe (the main model: the bull).

Size: card 3 x 5 x 0.9 blocks -> about 48 long, 80 high to the ossicone tips, 14 wide texels.
The real bull stands about 3.3 m at the withers and 5.5 m to the ossicones; 1 texel = 1/16 m.

Approach: blocky, as the moose and the red deer. One box per body part; the body a deep chest and
a lower rump whose back slopes from the withers to the tail; the neck two boxes of one thickness, each
its own part, leaning forward (it curves for browse, drink and sleep); the long head a skull that caps the
neck and a narrower muzzle; plain slim legs with one joint each, the knee (front) and the hock (hind).
Patches, mane, stockings and eyes are painted.

Part list (texels, w x h x l):
  body              chest 10x16x18, rump 8x13x15 in a part of its own, sloping RUMP_SLOPE down from the withers
    neck            6x16x6, leaning NECK_LEAN forward out of the chest's front top
      neck_upper    6x21x6, leaning UPPER_LEAN further, in one line with the neck
        head        skull 6x6x9 on top of the neck, muzzle 4x5x8; the nose points down 35 (NOSE_DOWN)
          ossicone_right/left  OSSICONE 2x4x2 on the skull's top (a form changes them)
          ear_right/left       4x2x1, out sideways and drooping
    front_leg_right/left   3 wide, 3 deep, 32 long (30 below the chest), the shin below the knee at 14
    hind_leg_right/left    3 wide, 3 deep, 33 long, the shin below the hock at 16
    tail            2x14x1
      tail_tuft     2x5x2 at its end: swings late
  20 boxes (moose 31, red deer 28). A knee turns about the leg's front edge, a hock about its back edge (jointed_leg).
  Forms: female (ossicones 1x4x1, tufted), old (ossicones 2x5x2, darker), young (the neck 13 + 15 long,
  ossicones 2x2x2 tufted).

Closest mobs: moose (3x3 legs, chest 10x13x14 + rump 8x11x13, skull 8 + muzzle 8), red deer (2x2 legs),
  vanilla camel and llama (neighbours: llama neck 4x14x4 upright, camel legs 3x3).

Proportion sheet (against the body length 31 = chest 18 + rump 14 - 1 overlap):
  legs under the chest 30 / withers 46 = 0.65 (a real giraffe about 0.55, longer here to read at distance)
  neck about 37 = 1.2 of the body; head 17 long (skull 9 + muzzle 8) = 0.5
  withers 46, rump 41 at the tail; body 10 wide, 16 deep (moose 10 x 13)

Signature features: the very long leaning neck, the long legs with the back sloping down to the
  tail, the ossicones (and the reticulated patches, painted).

Face (front of the skull, 6 wide x 6 high, top row first; O ossicone, E eye, M muzzle):
  . O . . O .   y 77   ossicones above (x -3..-1 and 1..3)
  E . . . . E   y 76   eyes on the skull's sides at y 75..76, near its front
  E . . . . E   y 75   ears behind them at y 74..76, out sideways
  . M M M M .   y 74   muzzle 4 wide (x -2..2), 5 high, 8 long
  . M M M M .   y 72
  . M M M M .   y 70
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import numpy as np

import texture

RUMP_SLOPE = 20    # the rump's back down
NECK_LEAN = 20     # the neck's lean forward out of the upright at rest
UPPER_LEAN = 25    # the upper neck's
NOSE_DOWN = 35     # the head's pitch down at rest

# Each form's boxes: (size, corner) per box, the neck's two lengths, the ossicones, the legs as (size, front z, joint
# height). drink: the forelegs' spread to each side, then the lean of neck and upper neck and the nose's pitch down at
# the water; asleep: how neck, upper neck and head turn to lie along the right flank. tuck, out: how far the folded forelegs lie inside the body's side and the hind legs outside it.
BULL = dict(chest=((10, 16, 18), (-5, 30, -17)), rump=((8, 13, 15), (-4, 33, 0)), neck=(16, 21), ossicone=(2, 4, 2),
            front_leg=((3, 32, 3), -15, 14), hind_leg=((3, 33, 3), 5, 16),
            drink=(26, 134, 158, 62), asleep=((5, -27, -123), (88, 34, -38), (105, -22, -6)), tuck=-0.6, out=1.6)
SHAPES = {
    None: BULL,
    "female": {**BULL, "ossicone": (1, 4, 1)},
    "old": {**BULL, "ossicone": (2, 5, 2)},
    "young": {**BULL, "neck": (13, 15), "ossicone": (2, 2, 2), "drink": (45, 144, 164, 66), "asleep": ((4, -28, -119), (85, 34, -43), (105, -22, -6))},
}

# Lateral-sequence walk (behaviour.md, Gait): the front foot lands soon after the hind foot of its side.
WALK = {"hind_left": (0.0, 0.7), "fore_left": (0.12, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.62, 0.7)}
# Gallop: the hind feet one after the other, then the fore feet (unsure of the exact order; behaviour.md).
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_left": (0.4, 0.3), "fore_right": (0.5, 0.3)}
WALK_TIME, RUN_TIME = 1.6, 0.7   # run: a 6.2 block stride, the plan's 8.8 blocks/s (#253)
WALK_SWING, RUN_SWING = 17.5, 26.2   # keep the strides the game knows (reticulated_giraffe.play.json)
FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12, "tail_tuft": 0.2}
EARS_LATE = {"ear_right": 0.08, "ear_left": 0.08}
UNDER = 0.4        # how far a folded shin lies inside the thigh's upper and outer face
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's limits


# Poses (offsets from rest). On body, neck and head +x lifts the front; on a leg +x swings the foot
# forward; +z on a right leg swings its foot out.
def folded(front, hind, front_shin=rot(0), hind_shin=rot(0)):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind, front_shin_right=front_shin, hind_shin_right=hind_shin)
    return right | right.mirrored()


def carried(neck, upper, nose, lean=0):
    """The neck and the upper neck leaning forward by these angles out of the upright and the nose pointing down by
    `nose`, on a body whose front leans down by `lean`."""
    return Pose(neck=rot(NECK_LEAN - neck + lean), neck_upper=rot(UPPER_LEAN - NECK_LEAN - (upper - neck)),
                head=rot(NOSE_DOWN - UPPER_LEAN - (nose - upper)))


def poses(shape):
    """The poses from a form's own measures: its hips and shoulders, the belly's height, the legs' lengths."""
    (front_w, front_h, front_d), front_z, knee = shape["front_leg"]
    (_, hind_h, hind_d), hind_z, hock = shape["hind_leg"]
    hips, shoulder = (0, hind_h, hind_z + 1), front_z + 1

    # Lying down front end first: on its knees, the shins flat behind them, the rump still high.
    lean = np.degrees(np.arcsin(knee / (hips[2] - shoulder)))
    kneel = Pose(body=rot(-lean, about=hips), tail=rot(0)) | carried(8, 10, 30, lean)
    kneel |= folded(
        rot(lean + 8), rot(lean), front_shin=rot(-98) + pos(0, 0, UNDER))
    # On the belly, every leg flat on the ground and folded together. Foreleg: the forearm points forward and only the
    # knee looks out of the chest, the shin lies back inside it. Hind leg: the thigh lies back along the flank with the
    # hock at the rump, the shin forward again inside it. Both shins end UNDER the thigh's upper and outer face, so the
    # thigh stays in front of them all the way down.
    down = 28.4                                                # the rump's lower back corner a little above the ground
    knee_at = shape["chest"][1][2] - 2                         # z of the knee, 2 in front of the chest
    hock_at = hind_z + 5                                       # z of the hock, at the rump's back
    fore = rot(90) + pos(shape["tuck"], front_d - 0.8 + UNDER - front_h + down, knee_at - shoulder + front_h - knee)
    hind = rot(-90) + pos(shape["out"], 1.2 + UNDER - hind_h + down, hock_at - hips[2] - hind_h + hock)
    legs = folded(fore, hind, front_shin=rot(-180) + pos(-UNDER, 0, front_d + UNDER),
                  hind_shin=rot(180) + pos(-UNDER, 0, -hind_d - UNDER))
    # The tail lies down across the rump, its tuft round the left haunch on the ground.
    awake = Pose(body=pos(0, -down, 0), tail=rot(8, 0, -34), tail_tuft=rot(78, 12, 33)) | legs | carried(8, 10, 30)
    # Deep sleep: the neck curls out to the right and back along the flank, the head on the ground beside the rump.
    neck, upper, head = shape["asleep"]
    turned = awake | Pose(neck=rot(12, -5, -47), neck_upper=rot(92, -21, -112), head=rot(89, -23, -11))   # on the way there
    lying = awake | Pose(neck=rot(*neck), neck_upper=rot(*upper), head=rot(*head))
    # Drinking: the forelegs straight out to both sides, so the front sinks; the neck runs down in one long line.
    spread, *water = shape["drink"]
    sunk = front_h * (1 - np.cos(np.radians(spread))) - 2 * np.sin(np.radians(spread))
    lean = np.degrees(np.arcsin(sunk / (hips[2] - shoulder)))
    splay = Pose(body=rot(-lean, about=hips)) | folded(rot(lean, 0, spread), rot(lean))
    return {"kneel": kneel, "lying": lying, "lying_awake": awake, "turned": turned, "splay": splay, "drink": splay | carried(*water, lean),
            # Browsing a treetop: the neck stands up and reaches, the nose up.
            "browse": carried(6, 4, -16)}


POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
POSE = {}                     # the poses of the model being built


def jointed_leg(name, shape):
    """The right leg: a thigh box and a shin box end to end, both the same width and depth.

    Joints: a knee folds back about the leg's front edge, a hock folds forward about its back edge. So the shin's far
    top corner turns up into the thigh, where nobody sees it, and the edge it folds about stays closed: no corner ever
    stands out in front of the leg or behind it."""
    (w, h, d), z, joint = shape[f"{name}_leg"]
    x = shape["chest" if name == "front" else "rump"][0][0] // 2 - w
    leg = Part(f"{name}_leg_right", pivot=(x + 1, h, z + 1))
    leg.add(Box(f"{name}_leg_right", (w, h - joint, d))).at((x, joint, z))
    edge = z if name == "front" else z + d
    shin = leg.add(Part(f"{name}_shin_right", pivot=(x + 1, joint, edge)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((x, 0, z))
    return leg


def build(form=None):
    """The main model (the bull), or a form: "female" (thin ossicones with hair tufts), "old" (darker,
    larger bald ossicones) or "young" (a calf: a shorter neck, small tufted ossicones, lighter patches).
    The animations are the same for all, but the calf drinks and sleeps in poses for its shorter neck;
    the game scales the calf."""
    shape = SHAPES[form]
    mob = Model("reticulated_giraffe")

    body = mob.add(Part("body", pivot=(0, 38, 0)))
    size, corner = shape["chest"]
    body.add(Box("chest", size)).at(corner)
    # the rump level with the withers at its front and sloping down to the tail, so the chest's back
    # face shows no wall above it (notes 2-4)
    size, corner = shape["rump"]
    rump = body.add(Part("rump", pivot=(0, corner[1] + size[1], corner[2]), rotation=(RUMP_SLOPE, 0, 0)))
    rump.add(Box("rump", size)).at(corner)

    lower_length, upper_length = shape["neck"]
    neck = body.add(Part("neck", pivot=(0, 42, -13), rotation=(-NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (6, lower_length, 6))).at((-3, 39, -16))   # its foot inside the chest
    joint_y = 39 + lower_length
    # the pivot 1 inside the back edge, so the mane stays one line however far the neck bends
    upper = neck.add(Part("neck_upper", pivot=(0, joint_y - 1, -11), rotation=(NECK_LEAN - UPPER_LEAN, 0, 0)))
    upper.add(Box("neck_upper", (6, upper_length, 6))).at((-3, joint_y - 2, -16))
    top = joint_y - 2 + upper_length

    # the skull caps the neck; its pivot in the middle of the neck's end, so the head can also stretch
    # out in line with the neck (drink, sleep)
    head = upper.add(Part("head", pivot=(0, top, -13), rotation=(UPPER_LEAN - NOSE_DOWN, 0, 0)))
    head.add(Box("skull", (6, 6, 9))).at((-3, top - 2, -18))
    head.add(Box("muzzle", (4, 5, 8))).at((-2, top - 3, -26))
    size = shape["ossicone"]
    ossicone = head.add(Part("ossicone_right", pivot=(2, top + 4, -12)))
    ossicone.add(Box("ossicone_right", size)).at((1, top + 4, -12 - size[2] // 2 - size[2] % 2))
    head.add(mirror(ossicone))
    ear = head.add(Part("ear_right", pivot=(3, top + 2, -11), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", (4, 2, 1))).at((2, top + 1, -12))     # its root a texel inside the skull
    head.add(mirror(ear))

    for name in ("front", "hind"):          # flush with the body's sides
        leg = jointed_leg(name, shape)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 40, 14)))
    tail.add(Box("tail", (2, 14, 1))).at((-1, 26, 13))
    tuft = tail.add(Part("tail_tuft", pivot=(0, 27, 14)))
    tuft.add(Box("tail_tuft", (2, 5, 2))).at((-1, 22, 13))

    POSE.clear()
    POSE.update(poses(shape))
    for animate in (walk, run, breathe, sway, gestures, browse, drink, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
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
    """Slow lateral walk: each side's legs swing almost together; the neck goes forward and back once a stride,
    the head steadier, ears and tail late."""
    anim = mob.animation("walk", WALK_TIME, "loop")
    result = gait.walk(mob, anim, WALK, swing=WALK_SWING, lift=2, body=gait.body_motion(roll=1.5, pitch=0.5, heave=0.3, surge=0.3))
    calm_body(anim, 2)
    bend_joints(anim, WALK, WALK_TIME, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(2.5, WALK_TIME, -0.05))
    curve(anim, "neck_upper", "rotation", x=wave(1, WALK_TIME, -0.05))
    curve(anim, "head", "rotation", x=wave(-3, WALK_TIME, -0.05))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, WALK_TIME, -0.25))
    curve(anim, "tail", "rotation", z=wave(5, WALK_TIME, -0.2))
    curve(anim, "tail_tuft", "rotation", z=wave(8, WALK_TIME, -0.35))
    return result


def run(mob):
    """A gallop in long strides: the long neck rocks slowly once a stride and the head stays nearly level,
    the knees and hocks bend in the air, the tail curled up."""
    anim = mob.animation("run", RUN_TIME, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, lift=4, body=gait.body_motion(pitch=wave(2, RUN_TIME, 0.1),
                                                                                        heave=wave(0.6, RUN_TIME, 0.35)))
    calm_body(anim, 1)
    bend_joints(anim, GALLOP, RUN_TIME, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-8 + wave(3, RUN_TIME, 0.15))
    curve(anim, "neck_upper", "rotation", x=wave(1, RUN_TIME, 0.15))
    curve(anim, "head", "rotation", x=6 + wave(-5, RUN_TIME, 0.13))
    curve(anim, "tail", "rotation", x=-60 + wave(8, RUN_TIME, 0.3))
    curve(anim, "tail_tuft", "rotation", x=-20 + wave(8, RUN_TIME, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=-30 * sign, x=wave(3, RUN_TIME, 0.3))
    return result


def breathe(mob):
    """The barrel widens and settles, one breath in 3 s; the parts on the body keep their size and place."""
    anim = mob.animation("breathe", 6.0, "loop")
    width, height = 1.01 + wave(0.01, 3.0), 1.003 + wave(0.003, 3.0)
    curve(anim, "body", "scale", x=width, y=height)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and c.name != "rump"):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), y=lambda t: 1 / height(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              y=lambda t, d=arm[1]: (1 / height(t) - 1) * d)


def sway(mob):
    """At ease: the upper neck and head drift slowly to each side, the ears after them."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "neck_upper", "rotation", x=wave(1, 8.0, 0.1))
    curve(anim, "neck", "rotation", y=wave(5, 8.0))
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 8.0, 0.0))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """An ear flicks up and back; the tail swings once at a fly, the tuft after it."""
    for side, up in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", y=flick(0.03, -20 * up, 0.35), z=flick(0.03, 18 * up, 0.35))
    anim = mob.animation("tail_swish", 1.1, "once")
    curve(anim, "tail", "rotation", x=flick(0.05, -8, 0.8), z=flick(0.05, 25, 0.8))
    curve(anim, "tail_tuft", "rotation", z=flick(0.2, 25, 0.8))


BROWSE = (1.4, 3.0)    # the loop section: one pull at the leaves


def browse(mob):
    """Up into the tree (the way in); the head pulls once at the leaves (the loop section), then down again. Legs and
    body stay free, so it plays over the walk."""
    anim = mob.animation("browse", 4.4, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.2, POSE["browse"], ease="in_out", lag=EARS_LATE)
    t.hold(until=BROWSE[1] + 0.05, lag={})
    t.at(4.3, REST, ease="in_out", lag=EARS_LATE)
    t.add("neck_upper", "rotation", x=once(BROWSE, -3))
    t.add("head", "rotation", x=once(BROWSE, -6))
    t.write()


DRINK = (3.0, 4.6)     # the loop section: one sip


def drink(mob):
    """The forelegs step out wide and the neck lowers in one long line (the way in); one sip (the loop
    section); then the head swings up fast and the legs come in."""
    anim = mob.animation("drink", 6.4, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(1.2, POSE["splay"], ease="in_out").at(2.8, POSE["drink"], ease="in_out", lag=EARS_LATE)
    t.hold(until=DRINK[1] + 0.05, lag={})
    t.at(5.4, POSE["splay"], ease="out", lag=EARS_LATE).at(6.3, REST, ease="in_out")
    t.add("head", "rotation", x=once(DRINK, 6))
    t.write()


ASLEEP = (5.6, 8.6)    # the sleep's loop section: one slow breath


def sleep(mob):
    """Onto the front knees, then the hind end sinks, the neck upright; the neck curls back along the flank, the head beside
    the rump: one slow breath (the loop section). The head comes up; it gets up hind end first, then the front."""
    anim = mob.animation("sleep", 14.2, "once")
    t = Timeline(anim, ground=True, loose=("neck",), tolerance=CLOSE)
    t.at(0, REST).at(1.4, POSE["kneel"], lag=LATE).at(3.0, POSE["lying_awake"], lag=LATE)
    t.hold(until=3.4, lag={})
    t.at(4.4, POSE["turned"], lag={}).at(5.4, POSE["lying"], ease="out", lag={})
    t.hold(until=ASLEEP[1] + 0.1, lag={})                                 # asleep
    t.at(9.6, POSE["turned"], lag={}).at(10.6, POSE["lying_awake"], lag={})   # wakes, the head comes up
    t.hold(until=11.0, lag={})
    t.at(12.5, POSE["kneel"], lag=LATE).at(14.0, REST, lag=LATE)          # hind end first, then stands
    t.add("body", "position", y=once(ASLEEP, 0.3))
    t.write()
