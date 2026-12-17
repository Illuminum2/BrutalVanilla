"""The moose (the main model: the bull).

Size: card 2.7 x 2.1 x 0.9 blocks -> about 43 long, 34 high at the withers, 14 wide texels.
The antlers stand above the withers and out past the body.

Approach: blocky, as the style guide asks (owner's 3D review: 55 boxes with stepped antler palms
and knee joints were too detailed, the legs too thick). One box per body part; the body a chest
and a lower rump with the hump one tilted box on the chest; the muzzle tipped nose-down as the
badger's and the red deer's; plain column legs as the red deer's; the bell a 2D plane; stockings,
hooves, nose and eyes painted. Only the antlers are built in detail: palmate, in 3D.

Part list (texels, w x h x l):
  body              chest 10x13x14 (deep and narrow, as a moose is from the front), rump 8x11x13
    hump            8x4x9, tipped 12 degrees front-up about its back top edge: the withers 1.9 above the
                    chest, the peak over the front legs (note 13)
    neck            6x10x9, rising 8 degrees; narrower than the skull so their sides never share a plane
      bell          the dewlap: a plane 0x7x3 under the throat, its top row inside the neck (female 0x4x3, old 0x9x3)
      head          skull 8x8x8; rests 26 degrees nose-down against the neck (net 18 down)
        muzzle      6x7x8, tipped 10 degrees further nose-down about the skull's front top (MUZZLE_TIP);
                    no jaw box (note 12): the mouth is painted under the overhanging nose
        ear_right/left     3x5x1, upright, 12 degrees out, behind the antlers (notes 11, 13)
        antler_right/left  3D and palmate (ANTLER), each box its own part at its own angle:
                           beam 6x2x2 out sideways; palm 5x8x1 rising from its end, face forward,
                           leaning 25 degrees out and turned 30 back; wing 3x5x1 off its outer
                           edge, turned 35 further back; 3 tines 1x3x1 on the palm's top, 1 on the
                           wing; a brow branch 1x2x6 forward from the beam with a tine
    front_leg_right/left   2x12x3 columns, pivot at the shoulder (y 22); shoulder 3x6x4 on top
      front_shin_right/left  2x12x3 below the knee (y 11, note 14): bends for kneeling and lying,
                             and a little in the walk while the foot is in the air
    hind_leg_right/left    2x24x3 columns, pivot at the hip (y 23); thigh 3x7x7 on top
                           (the muscles 1 out of the body's side, as the red deer's)
    tail            2x6x2, half inside the rump
  38 boxes (was 55; red deer 31, bison 23), 18 of them the antlers, the signature feature.
  Forms: female (no antlers, body 2 narrower: 20 boxes), old (palm 6x9, leaning further out, a fifth tine: 40).

Closest mobs (measure): red deer 31 boxes, legs 2x2 columns at 22 withers with a shoulder 3x5x3
  and thigh 3x7x6; bison 23 boxes, legs 6x6 and 4x6, 12 long.

Proportion sheet (against the body length 27 = chest 14 + rump 13):
  head about 16 long (skull 8 + muzzle 8) = 0.59; red deer 0.52: a moose's head is long and heavy
  leg 19 visible under the chest; legs / withers 19/33.9 = 0.56 (a real moose about 0.55-0.6)
  withers 33.9 (over the front legs), rump 31: the hump stands 2.9 higher
  body 10 wide, 13 deep: narrow (red deer 8 x 10, cow 12 x 10)

Signature features: long legs, shoulder hump, long drooping head with an overhanging nose, the
  bell, broad palmate antlers (and the pale stockings, painted).

Face (front of the skull, 8 wide x 8 high, top row first; E eye on the side, M muzzle):
  . . . . . . . .   y 31   antler beams out of the sides at y 31..33, ears behind them
  E . . . . . . E   y 30   eyes on the sides of the skull at y 29..30, near its front
  E M M M M M M E   y 29   muzzle 6 wide (x -3..3), y 24..31, 8 long, tipped
  . M M M M M M .   ...
  . M M M M M M .   y 24   the mouth painted on the muzzle's front bottom row
  (head-local, before the neck's rise and the head's tilt)
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import numpy as np

import texture

HUMP_TILT = 12     # the hump's front up
NECK_LIFT = 8      # the neck's front up
HEAD_DROP = 26     # the head's nose down against the neck
MUZZLE_TIP = -10   # the muzzle further nose-down, so the nose bridge slopes and the nose hangs

# The right antler in 3D (note 11): the beam runs out sideways from the skull; at its end the palm
# rises as a broad plate, its face turned forward and out, leaning out and sweeping back, with an
# outer wing turned further back; tines along the palm's top and the wing's edge point up; a brow
# branch runs forward from the beam with a tine at its tip. Rows: name, parent, box size, box
# corner, pivot, rotation (pitch, yaw, roll; -z leans a box's top out, -y turns its outer edge back,
# -x tips its top forward). Head-local; the beam part turns back by the head's net tilt, so the
# antler stands as designed when the head is at rest.
ANTLER = (
    ("antler", None, (6, 2, 2), (3, 31, -22), (3, 31, -21), (HEAD_DROP - NECK_LIFT, 0, 5)),
    ("palm", "antler", (5, 8, 1), (8, 31, -22), (9, 32, -21), (20, 30, -25)),
    ("wing", "palm", (3, 5, 1), (12, 32, -22), (13, 33, -22), (0, 35, -10)),
    ("tine_1", "palm", (1, 3, 1), (8, 38, -22), (8, 38, -22), (0, 0, 12)),
    ("tine_2", "palm", (1, 3, 1), (10, 38, -22), (10, 38, -22), (0, 0, 0)),
    ("tine_3", "palm", (1, 3, 1), (12, 38, -22), (12, 38, -22), (0, 0, -12)),
    ("tine_4", "wing", (1, 3, 1), (14, 36, -22), (14, 36, -22), (0, 0, -30)),
    ("brow", "antler", (1, 2, 6), (6, 31, -27), (6, 32, -21), (15, -20, 0)),
    ("brow_tine", "brow", (1, 3, 1), (6, 32, -27), (6, 32, -27), (-15, 0, -10)),
)
# The old bull's: the widest palms, 1 wider and 1 taller, leaning 6 degrees further out, a fifth tine.
OLD_ANTLER = tuple(
    (n, p, (6, 9, 1), c, pv, (20, 30, -31)) if n == "palm" else
    (n, p, s, (c[0] + 1, c[1] + 1, c[2]), (pv[0] + 1, pv[1] + 1, pv[2]), r) if n in ("wing", "tine_1", "tine_2", "tine_3") else
    (n, p, s, c, pv, r) for n, p, s, c, pv, r in ANTLER) + (
    ("tine_5", "palm", (1, 3, 1), (8, 39, -22), (8, 39, -22), (0, 0, 25)),
)

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.64), "fore_left": (0.25, 0.64), "hind_right": (0.5, 0.64), "fore_right": (0.75, 0.64)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.02, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.52, 0.42)}   # diagonal pairs
# Gallop: the hind feet land one after the other, then the fore feet (a guess from deer in general, not measured);
# the left hind foot first, as in the walk and the trot, so the legs agree while the game fades between them.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.4, 0.28), "fore_right": (0.5, 0.28)}
RUN = 0.438   # seconds a gallop stride: with swing 21 a 3.72 block stride, the plan's 8.5 blocks/s (#253)
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 23, 9)
WALK_KNEE = -18   # the front knee's fold in the walk, while the foot is in the air (note 14)

# Per leg: name, column corner, column height, pivot, and the muscle box on the upper leg
# (name, size, corner): the shoulder in front, the thigh behind, 1 out of the body's side.
LEGS = (("front_leg", (3, 0, -11), 23, (4, 22, -10), ("shoulder", (3, 6, 4), (3, 17, -12))),
        ("hind_leg", (2, 0, 8), 24, (3, 23, 9), ("thigh", (3, 7, 7), (2, 17, 4))))
LEG_SIZE = (2, 3)   # column width x depth
# The knee (note 14): the legs named here split at this height into the column above and a shin
# part below, so they fold for the low graze and lying down; the walk keeps them straight.
KNEES = {"front_leg": 11}

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot forward.
EARS_BACK = Pose(ear_right=rot(20, -35, 20), ear_left=rot(20, 35, -20))
# Low graze (note 14): down on the front knees, as a moose does for grass, its neck being short for
# its legs: the front tips 32 degrees about the hips, the forearms stand upright on the knees, the
# shins fold back along the ground, the hind legs stay planted; the muzzle reaches the grass (y 0.2).
ON_KNEES = Pose(body=rot(-32, about=HIND_HIPS), front_leg_right=rot(32), front_leg_left=rot(32), hind_leg_right=rot(32),
                hind_leg_left=rot(32), front_shin_right=rot(-95), front_shin_left=rot(-95))
GRAZE = ON_KNEES | Pose(neck=rot(-4), head=rot(0), bell=rot(20))
GRAZE_PULL = GRAZE | Pose(neck=rot(-1), head=rot(4))
# Browsing: only the neck and head go down, to a shrub or tall grass (muzzle at about y 10).
BROWSE = Pose(neck=rot(-45), head=rot(-10), bell=rot(15))
WARN = Pose(neck=rot(-22), head=rot(-4), bell=rot(22), tail=rot(-15)) | EARS_BACK
STAMP_UP = WARN | Pose(front_leg_right=rot(22) + pos(0, 2, 0))
RAISE = Pose(body=rot(12, about=HIND_HIPS) + pos(0, 0, -5), neck=rot(-6), head=rot(-6), front_leg_right=rot(40),
             front_leg_left=rot(-18), hind_leg_right=rot(-12), hind_leg_left=rot(-12), tail=rot(-25)) | EARS_BACK
HIT = Pose(body=pos(0, 0, -6), neck=rot(-14), head=rot(-6), front_leg_right=rot(8), tail=rot(-10)) | EARS_BACK
# Two steps back to the stance after the strike, so the fore feet do not slide home.
BACK_1 = Pose(body=pos(0, 0, -4), neck=rot(-10), front_leg_left=rot(-3) + pos(0, 2, 0), front_leg_right=rot(14)) | EARS_BACK
BACK_2 = Pose(body=pos(0, 0, -2), neck=rot(-6), front_leg_left=rot(-6) + pos(0, 0.2, 0), front_leg_right=rot(6) + pos(0, 2, 0))
THRUST_LOW = Pose(body=pos(0, -1, 1), neck=rot(-38) + pos(0, 0.6, 0.6), head=rot(-18), bell=rot(-5)) | EARS_BACK
THRUST_UP = Pose(body=pos(0, 0, -5), neck=rot(2), head=rot(-8), bell=rot(-10), tail=rot(-20)) | EARS_BACK


def folded(front, hind):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    return right | right.mirrored()


# A moose lies down front first and gets up rump first. Lying, the forelegs stay folded as they
# knelt: the forearm lies forward from the shoulder, its knee ahead of the chest, and the shin back
# along the ground under it. So from the knees down the shin never leaves the ground; a fold the
# other way (the forearm back under the chest) made the shin swing right round on the way. The
# body settles back as it comes down (z), so the knees slide little. The hind legs lie forward on
# the ground beside the belly, their hooves at the chest's front.
KNEEL = ON_KNEES | Pose(neck=rot(14), head=rot(4), bell=rot(20))
SINK = Pose(body=rot(-12, about=HIND_HIPS) + pos(0, -8.7, 3.5), neck=rot(8), head=rot(2), bell=rot(0), front_shin_right=rot(-132),
            front_shin_left=rot(-132)) | folded(rot(54), rot(69, -8, 0))
LYING_AWAKE = Pose(body=pos(0, -17.4, 6), coat_winter_fringe_right=rot(0, 0, 80), coat_winter_fringe_left=rot(0, 0, -80),
                   coat_winter_ruff_right=rot(0, 0, 50), coat_winter_ruff_left=rot(0, 0, -50), neck=rot(6), head=rot(4), bell=rot(-40), tail=rot(10)) | folded(
    rot(76), rot(90, -15, 0) + pos(0, -3.6, 0)) | Pose(front_shin_right=rot(-162), front_shin_left=rot(-162))
LYING = LYING_AWAKE | Pose(neck=rot(-6), head=rot(0), bell=rot(-60), ear_right=rot(0, -20, 10), ear_left=rot(0, 20, -10))
STRETCH = Pose(neck=rot(12), head=rot(14), muzzle=rot(8), bell=rot(-12)) | EARS_BACK
POSES = {"kneel": KNEEL, "sink": SINK, "lying": LYING, "lying_awake": LYING_AWAKE, "stretch": STRETCH, "back_1": BACK_1, "back_2": BACK_2, "graze": GRAZE, "graze_pull": GRAZE_PULL, "browse": BROWSE, "warn": WARN, "stamp_up": STAMP_UP, "raise": RAISE, "hit": HIT,
         "thrust_low": THRUST_LOW, "thrust_up": THRUST_UP}
LATE = {"bell": 0.1, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.1}


def bell_low(mob, pose):
    """The pose with the bell folded further back by 10 degrees for every texel it is longer than the
    bull's (6 below the neck), so a longer bell (the old bull's, 8) stays out of the ground where the
    head is low; the shorter ones keep the bull's angle."""
    bell = next(c for c in mob.part("bell").children if isinstance(c, Box))
    fold = 10 * max(0, bell.size[1] - 1 - 6)
    return pose | Pose(bell=pose.move("bell") + rot(-fold))


def build(form=None):
    """The main model (the bull), or a form: "female" (no antlers, body 2 texels narrower, short dewlap,
    lighter coat) or "old" (wider palms with a fifth tine, a greyer face, a long dewlap). Every model has
    the coats "dark" and "winter" as textures; the winter coat's fur planes are in coat_winter_* groups."""
    slim = 1 if form == "female" else 0      # texels narrower on each side; the legs move in with it
    mob = Model("moose")

    body = mob.add(Part("body", pivot=(0, 25, 0)))
    body.add(Box("chest", (10 - 2 * slim, 13, 14))).at((-5 + slim, 19, -13))
    body.add(Box("rump", (8 - 2 * slim, 11, 13))).at((-4 + slim, 20, 1))
    # The hump ends at the rump's front (z 0), so its sides never share a plane with the rump's.
    # Its peak above the front legs (note 13), the neck rising into it in front.
    hump = body.add(Part("hump", pivot=(0, 32, 0), rotation=(HUMP_TILT, 0, 0)))
    hump.add(Box("hump", (8 - 2 * slim, 4, 9))).at((-4 + slim, 28, -9))

    neck = body.add(Part("neck", pivot=(0, 27, -12), rotation=(NECK_LIFT, 0, 0)))
    neck.add(Box("neck", (6, 10, 9))).at((-3, 22, -20))   # its back 2 inside the chest

    head = neck.add(Part("head", pivot=(0, 30, -18), rotation=(-HEAD_DROP, 0, 0)))
    head.add(Box("skull", (8, 8, 8))).at((-4, 24, -25))     # its back 3 over the neck's front
    muzzle = head.add(Part("muzzle", pivot=(0, 31, -25), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (6, 7, 8))).at((-3, 24, -33))

    bell = neck.add(Part("bell", pivot=(0, 22, -19)))
    drop = {"female": 3, "old": 8}.get(form, 6)
    bell.add(Box("bell", (0, drop + 1, 3))).at((0, 22 - drop, -20))   # a plane; its top row inside the neck
    for holder, part, x, top, z, length in ((neck, "ruff", 3, 22, -20, 7), (body, "fringe", 5 - slim, 19, -6, 7)):
        name = f"coat_winter_{part}_right"
        fur = Part(name, pivot=(x, top, z + length // 2))
        fur.add(Box(name, (0, 3, length))).at((x, top - 3, z))
        holder.add(fur)
        holder.add(mirror(fur))

    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns.
    ear = head.add(Part("ear_right", pivot=(2, 32, -18), rotation=(0, 0, -12)))
    ear.add(Box("ear_right", (3, 5, 1))).at((2, 31, -18))
    head.add(mirror(ear))
    if form != "female":     # the female has no antlers
        head.add(mirror(head.add(antler(form))))

    for name, corner, height, pivot, muscle in LEGS:
        x, y, z = corner
        px, py, pz = pivot
        leg = Part(f"{name}_right", pivot=(px - slim, py, pz))
        knee = KNEES.get(name)
        if knee is None:
            leg.add(Box(f"{name}_right", (LEG_SIZE[0], height, LEG_SIZE[1]))).at((x - slim, y, z))
        else:
            leg.add(Box(f"{name}_right", (LEG_SIZE[0], height - knee, LEG_SIZE[1]))).at((x - slim, knee, z))
            # The shin reaches 1 into the column above, so the knee shows no gap when it bends.
            shin = leg.add(Part(f"{name.replace('leg', 'shin')}_right", pivot=(px - slim, knee, pz)))
            shin.add(Box(f"{name.replace('leg', 'shin')}_right", (LEG_SIZE[0], knee + 1, LEG_SIZE[1]))).at((x - slim, y, z))
        label, size, (mx, my, mz) = muscle
        leg.add(Box(f"{label}_right", size)).at((mx - slim, my, mz))
        body.add(leg)
        body.add(mirror(leg))

    # The tail's front half sits in the rump and its top above the pivot, so it stays on the rump when lifted.
    tail = body.add(Part("tail", pivot=(0, 29, 14)))
    tail.add(Box("tail", (2, 6, 2))).at((-1, 24, 13))

    for animate in (walk, trot, run, breathe, sway, gestures, graze, browse, sleep, shake, warn, attack, thrust):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "dark", "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def antler(form=None):
    """The right antler (ANTLER; OLD_ANTLER for the old bull), in 3D: every box its own part."""
    parts = {}
    for name, parent, size, corner, pivot, rotation in OLD_ANTLER if form == "old" else ANTLER:
        part = Part(f"{name}_right", pivot=pivot, rotation=rotation)
        part.add(Box("beam_right" if name == "antler" else f"{name}_right", size)).at(corner)
        if parent is not None:
            parts[parent].add(part)
        parts[name] = part
    return parts["antler"]


def in_air(table, role, bend, length):
    """A knee's bend over a walk: zero while the foot is down, so it cannot slide."""
    down_at, duty = table[role]

    def f(t):
        s = ((np.asarray(t) / length - down_at - duty) % 1.0) / (1 - duty)     # 0..1 while the foot is in the air
        return np.where(s < 1, bend * np.sin(np.pi * np.minimum(s, 1.0)) ** 2, 0.0)
    return f


def walk(mob):
    """Slow four-beat walk with high steps; the head nods after each front footfall, loose parts late."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, GAIT, swing=17, lift=3, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    for side in ("right", "left"):    # the front knees fold a little while the foot is in the air (note 14)
        curve(anim, f"front_shin_{side}", "rotation", x=in_air(GAIT, f"fore_{side}", WALK_KNEE, 1.2), tolerance=0.2)
    curve(anim, "neck", "rotation", x=wave(2, 0.6, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.6, -0.2), y=wave(1.5, 1.2, -0.05))
    curve(anim, "bell", "rotation", x=wave(6, 0.6, -0.3), z=wave(6, 1.2, -0.25))
    curve(anim, "tail", "rotation", z=wave(6, 1.2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.6, -0.3))
    for side in ("right", "left"):
        curve(anim, f"coat_winter_ruff_{side}", "rotation", z=wave(5, 1.2, -0.3))
        curve(anim, f"coat_winter_fringe_{side}", "rotation", z=wave(5, 1.2, -0.35))
    return result


def trot(mob):
    """Hurrying: diagonal pairs, high knees, head held level, the dewlap swinging late."""
    anim = mob.animation("trot", 0.8, "loop")
    result = gait.walk(mob, anim, TROT, swing=19, lift=3, body=gait.body_motion(heave=0.3, roll=0.6))
    curve(anim, "neck", "rotation", x=-3 + wave(2, 0.4, -0.1))
    curve(anim, "head", "rotation", x=3 + wave(1.5, 0.4, -0.2))
    curve(anim, "bell", "rotation", x=-6 + wave(10, 0.4, -0.3), z=wave(6, 0.8, -0.25))
    curve(anim, "tail", "rotation", x=-10 + wave(4, 0.4, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, 0.4, -0.3), y=-15 * sign)
    return result


def run(mob):
    """A gallop: the body rocks once a stride, neck low and forward, ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=21, lift=3, body=gait.body_motion(pitch=wave(2, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    curve(anim, "neck", "rotation", x=-10 + wave(4, RUN, 0.2))
    curve(anim, "head", "rotation", x=6 + wave(3, RUN, 0.3))
    curve(anim, "bell", "rotation", x=-10 + wave(12, RUN, 0.05))
    curve(anim, "tail", "rotation", x=-25 + wave(6, RUN, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, RUN, 0.3), y=-35 * sign, z=-10 * sign)
    return result


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the barrel widens
    and settles, one breath in 2.5 s, and rises a third as much. Head, legs and tail keep their size
    and place (own_scale's inverse scale and position, written out here so that the winter coat's
    fringe on the chest's sides swells with the body instead of the chest swelling through it)."""
    anim = mob.animation("breathe", 5.0, "loop")
    width, height = 1.01 + wave(0.01, 2.5), 1.003 + wave(0.003, 2.5)    # 0 to 2 % wider, 0.6 % taller
    curve(anim, "body", "scale", x=width, y=height)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and not c.name.startswith("coat_")):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), y=lambda t: 1 / height(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              y=lambda t, d=arm[1]: (1 / height(t) - 1) * d)


def sway(mob):
    """At ease: the heavy head drifts slowly a little to each side and nods (the large mob's figures)."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))


def gestures(mob):
    """Short one-shots of one part, from rest to rest; the game plays them at random on top of whatever
    the moose does, unless something claims the part. The upright ear tips back (+x) and out."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * out))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 22, length=0.6) + twitch(0.75, -14, length=0.5))


def shake(mob):
    """Shakes its head dry; the neck twists a little, throat flap and ears swing late."""
    anim = mob.animation("shake", 1.6, "once")
    for part, size, late in (("neck", 4, 0.0), ("head", 14, 0.06), ("bell", 30, 0.2), ("ear_right", 18, 0.14), ("ear_left", 18, 0.14)):
        curve(anim, part, "rotation", z=between(wave(size, 0.32, -late), 0.15, 1.4, fade=0.2))


# The loop sections must close within check's 0.2 degree and 0.02 texel.
CLOSE = {"rotation": 0.1, "position": 0.01}


def graze(mob):
    """Low grass: down on the front knees (the way in), muzzle in the grass, pulls and chewing (the
    loop section: three pulls, from the grazing pose to the grazing pose), then up again."""
    anim = mob.animation("graze", 5.7, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    grazing, pull = bell_low(mob, GRAZE), bell_low(mob, GRAZE_PULL)
    t.at(0, REST).at(1.4, grazing, ease="in_out", lag={"bell": 0.12, "ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=1.6, lag={})
    for start in (1.6, 2.5, 3.4):        # a pull every 0.9 s: up in 0.55 s, down in 0.35 s
        t.at(start + 0.55, pull, ease="out").at(start + 0.9, grazing, ease="in")
    t.at(5.5, REST, ease="in_out", lag={"bell": 0.12})
    # One chew to a pull (0.9 s), full from the loop section's start to its end.
    t.add("muzzle", "rotation", x=between(lambda s: -1.5 + wave(1.5, 0.9)(s), 1.4, 4.45), y=between(wave(1.5, 0.9), 1.4, 4.45))
    t.write()


def browse(mob):
    """Tall grass or a shrub: only the neck and head go down; chewing and a pull of the head (the
    loop section: two pulls of 1.4 s), then up again. Legs and body stay free, so it plays over the walk."""
    anim = mob.animation("browse", 5.4, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.0, BROWSE, ease="in_out", lag={"bell": 0.12})
    t.hold(until=4.2, lag={})
    t.at(5.2, REST, ease="in_out", lag={"bell": 0.12})
    t.add("muzzle", "rotation", x=between(lambda s: -1.5 + wave(1.5, 0.7)(s), 1.2, 4.35), y=between(wave(1.5, 0.7), 1.2, 4.35))
    t.add("head", "rotation", x=between(wave(2.5, 1.4), 1.2, 4.35))
    t.write()


def warn(mob):
    """Ears back, head low (the way in); the right front hoof stamps (the loop section: four stamps,
    from the threat pose to a landing), then back to rest."""
    anim = mob.animation("warn", 3.45, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.5, WARN, ease="in_out", lag=LATE)
    t.hold(until=0.65, lag={})
    for start in (0.65, 1.2, 1.75, 2.3):        # the hoof up in 0.4 s, down in 0.15 s with ease in, so it hits
        t.at(start + 0.4, STAMP_UP, ease="out").at(start + 0.55, WARN, ease="in")
    t.at(3.25, REST, lag=LATE)
    t.write()


def attack(mob):
    """Rises and strikes down with the right front hoof (the hit lands at 0.55 s)."""
    anim = mob.animation("attack", 1.7, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.35, RAISE, ease="out", lag=LATE).at(0.55, HIT, ease="in", lag=LATE)
    t.hold(until=0.85, lag={})
    t.at(1.15, BACK_1).at(1.4, BACK_2).at(1.65, REST)
    t.write()


ASLEEP_AT, WAKING_AT = 4.0, 10.0    # the loop section: two breaths of 3 s


def sleep(mob):
    """Down on the knees of the forelegs, then the rump, the chin last (the way in); asleep with slow
    breathing and an ear twitch (the loop section); then unhurried: the head comes up and looks round,
    the rump rises first, then the front (the card's hurry stretch); a long stretch of the neck, and
    a shake of the head."""
    anim = mob.animation("sleep", 18.7, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    lying_awake, lying = bell_low(mob, LYING_AWAKE), bell_low(mob, LYING)
    t.at(0, REST).at(1.1, KNEEL, lag=LATE).at(1.7, SINK).at(2.3, lying_awake, lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.8, lying, lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    w = WAKING_AT
    t.at(w + 1.1, lying_awake, lag=LATE)
    t.hold(until=w + 2.4, lag={})
    t.at(w + 3.3, SINK).at(w + 4.1, KNEEL).at(w + 5.3, REST, lag=LATE)       # getting up: 2.9 s
    t.at(w + 6.0, STRETCH, lag=LATE)
    t.hold(until=w + 6.6, lag={})
    t.at(w + 7.2, REST, lag=LATE)
    t.hold(until=18.7, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 3), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 4.2, -14))
    t.add("neck", "rotation", y=between(wave(8, 1.4, -(w + 1.1) / 1.4), w + 1.1, w + 2.5, fade=0.3))      # looks round
    for part, size, late in (("neck", 4, 0.0), ("head", 12, 0.06), ("bell", 26, 0.2), ("ear_right", 16, 0.14), ("ear_left", 16, 0.14)):
        t.add(part, "rotation", z=between(wave(size, 0.32, -(w + 7.3 + late) / 0.32), w + 7.3, w + 8.5, fade=0.2))
    t.write()


def thrust(mob):
    """Bull: head low, then a push forward and up with the antlers."""
    anim = mob.animation("thrust", 2.2, "once")
    t = Timeline(anim, planted=ALL_LEGS)
    t.at(0, REST).at(0.6, THRUST_LOW, ease="in_out", lag=LATE)
    t.at(0.9, THRUST_UP, ease="in", lag=LATE)
    t.hold(until=1.3, lag={})
    t.at(2.1, REST, lag=LATE)
    t.write()
