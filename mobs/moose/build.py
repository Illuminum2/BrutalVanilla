"""The moose (the main model: the bull).

Size: card 2.7 x 2.1 x 0.9 blocks -> about 43 long, 34 high at the hump, 14 wide texels.
The antlers stand above the hump and out past the body.

Part list (texels, w x h x l):
  body              chest 14x13x14, rump 12x11x13
    hump            12x5x12, tilted 14 degrees: its front 3 above the chest, sloping down to the rump
    neck            10x9x10
      bell          2x6x3, the dewlap, its top row inside the neck
      head          skull 8x8x7, muzzle 6x7x7; rests 12 degrees nose-down
        jaw         4x1x5 under the muzzle, behind its overhanging end
        ear_right/left     4x3x1 each, sideways behind the antler beams
        antler_right/left  beam 5x2x2; turned back 12 degrees, so they stay upright
          palm_right/left  10 boxes: root, three steps, 6 uneven tines; tilted 35 degrees out
          brow_right/left  5 boxes: stem, palm, 3 tines; points forward, tilted 15 degrees out
    front_leg_right/left   column 3x9x3, shoulder 5x10x6
      front_shin_right/left  3x10x3 (the knee, note 4)
    hind_leg_right/left    column 3x8x3, thigh 5x10x8
      hind_shin_right/left   3x11x3 (the hock)
    tail            2x4x1
  55 boxes, 32 of them the antlers, the signature feature (note 2); 23 without them.

Closest mobs (measure): bison 23 boxes, legs 4 to 6 thick; red deer legs 2x2 at 22 high (about 3x3 at the
  moose's 34), shoulder 3x6x4, thigh 3x7x6; ibex chest and rump as two body boxes.

Proportion sheet (against the body length 27 = chest 14 + rump 13):
  head 14 long (skull + muzzle) = 0.52; a moose's head is long
  leg 18 visible under the chest, 19 under the rump = 0.67 to 0.70; cow 12/18 = 0.67
  hump top 34, rump top 30: the hump stands 4 higher
  antlers about 31 wide = 1.96 blocks

Signature features: long legs, shoulder hump, drooping nose with dewlap, broad antlers.

Face (front of the skull, 8 wide x 8 high, top row first; E eye, M muzzle):
  . . . . . . . .   y 32   antler beams beside, y 31..33
  E E . . . . E E   y 31   eyes 2 x 2 at x 2..4 and -4..-2 (note 3)
  E E . . . . E E   y 30
  . M M M M M M .   y 29   muzzle 6 wide, y 23..30, 7 long
  . M M M M M M .   ...
  . M M M M M M .   y 23   nostrils on its front at y 26; the jaw 4 wide, y 22
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.64), "fore_left": (0.25, 0.64), "hind_right": (0.5, 0.64), "fore_right": (0.75, 0.64)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.02, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.52, 0.42)}   # diagonal pairs
# Gallop: the hind feet land one after the other, then the fore feet (a guess from deer in general, not measured).
GALLOP = {"hind_right": (0.0, 0.32), "hind_left": (0.1, 0.32), "fore_right": (0.4, 0.32), "fore_left": (0.5, 0.32)}
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 21, 10)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot forward.
EARS_BACK = Pose(ear_right=rot(0, -35, -10), ear_left=rot(0, 35, 10))
GRAZE = Pose(body=rot(-5.5, about=HIND_HIPS), neck=rot(-48) + pos(0, 1, 0), head=rot(-12), bell=rot(28) + pos(0, 2, 0),
            front_leg_right=rot(30.5) + pos(0, 0.46, 0), front_leg_left=rot(-19.5) + pos(0, 0.88, 0), hind_leg_right=rot(5.5), hind_leg_left=rot(5.5))
WARN = Pose(neck=rot(-22), head=rot(-4), bell=rot(22), tail=rot(-15)) | EARS_BACK
STAMP_UP = WARN | Pose(front_leg_right=rot(22) + pos(0, 2, 0), front_shin_right=rot(-40))
COIL = Pose(body=pos(0, -1.5, 2), front_leg_right=rot(6) + pos(0, 1.5, 0), front_leg_left=rot(6) + pos(0, 1.5, 0),
            neck=rot(-18), head=rot(-4), bell=rot(18)) | EARS_BACK
RUSH = Pose(body=pos(0, 0, -5), front_leg_right=rot(24), front_leg_left=rot(-8) + pos(0, 1, 0), front_shin_right=rot(-20), front_shin_left=rot(-20), neck=rot(-10), head=rot(0), bell=rot(-10), tail=rot(-25)) | EARS_BACK
RAISE = Pose(body=rot(12, about=HIND_HIPS) + pos(0, 0, -5), neck=rot(-6), head=rot(-6), front_leg_right=rot(55), front_shin_right=rot(-45), front_shin_left=rot(-25),
             front_leg_left=rot(-18), hind_leg_right=rot(-12), hind_leg_left=rot(-12), tail=rot(-25)) | EARS_BACK
HIT = Pose(body=pos(0, 0, -6), neck=rot(-14), head=rot(-6), front_leg_right=rot(8), tail=rot(-10)) | EARS_BACK
# Two steps back to the stance after the strike, so the fore feet do not slide home.
BACK_1 = Pose(body=pos(0, 0, -4), neck=rot(-10), front_leg_left=rot(-3) + pos(0, 2, 0), front_shin_left=rot(-20), front_leg_right=rot(14)) | EARS_BACK
BACK_2 = Pose(body=pos(0, 0, -2), neck=rot(-6), front_leg_left=rot(-6) + pos(0, 0.2, 0), front_leg_right=rot(6) + pos(0, 2, 0), front_shin_right=rot(-20))
THRUST_LOW = Pose(body=pos(0, -1, 1), neck=rot(-38) + pos(0, 0.6, 0.6), head=rot(-18), bell=rot(45)) | EARS_BACK
THRUST_UP = Pose(body=pos(0, 0, -5), neck=rot(2), head=rot(-8), bell=rot(-10), tail=rot(-20)) | EARS_BACK


def folded(front, front_shin, hind, hind_shin):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, front_shin_right=front_shin, hind_leg_right=hind, hind_shin_right=hind_shin)
    return right | right.mirrored()


# A moose lies down front first, on its knees, and gets up rump first. Lying, the legs are folded under
# the body: forelegs back, hind legs forward, a little apart sideways so no faces are flush.
KNEEL = Pose(body=rot(-24, about=HIND_HIPS), neck=rot(14), head=rot(4), bell=rot(10)) | folded(
    rot(24) + pos(0, 0.95, 0), rot(-88), rot(24), rot(0))
SINK = Pose(body=rot(-9, about=HIND_HIPS) + pos(0, -8.7, 0), neck=rot(8), head=rot(2), bell=rot(45)) | folded(
    rot(-40) + pos(-0.2, 1.5, 0), rot(-50), rot(44) + pos(-2.2, 0.1, 0), rot(46))
LYING_AWAKE = Pose(body=pos(0, -17.4, 0), coat_winter_fringe_right=rot(0, 0, 80), coat_winter_fringe_left=rot(0, 0, -80),
                   coat_winter_ruff_right=rot(0, 0, 50), coat_winter_ruff_left=rot(0, 0, -50), neck=rot(6), head=rot(4), bell=rot(62), tail=rot(10)) | folded(
    rot(-90) + pos(-1.2, 1.6, 0), rot(0), rot(90) + pos(-2.2, 0, 0), rot(0))
LYING = LYING_AWAKE | Pose(neck=rot(-6), head=rot(0), bell=rot(74) + pos(0, 1, 0), ear_right=rot(0, -20, -10), ear_left=rot(0, 20, 10))
YAWN = Pose(neck=rot(12), head=rot(14), jaw=rot(-18), bell=rot(-12)) | EARS_BACK
POSES = {"kneel": KNEEL, "sink": SINK, "lying": LYING, "lying_awake": LYING_AWAKE, "yawn": YAWN, "back_1": BACK_1, "back_2": BACK_2, "graze": GRAZE, "warn": WARN, "stamp_up": STAMP_UP, "coil": COIL, "rush": RUSH, "raise": RAISE, "hit": HIT,
         "thrust_low": THRUST_LOW, "thrust_up": THRUST_UP}
LATE = {"bell": 0.1, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.1}


# Height of the knee (front) and hock (hind) above the ground (note 4). The leg above it is one part,
# the shin below it another, which only bends while the foot is off the ground.
HUMP_TILT = 14    # the hump's front up
HEAD_DROP = 12    # the head's nose down; the antlers are turned back by it
KNEE = {"front_leg": 9, "hind_leg": 10}


def build(form=None):
    """The main model (the bull), or a form: "female" (no antlers, 2 texels slimmer, short dewlap, lighter
    coat) or "old" (wider palms, a greyer face, a long dewlap). Every model has the coats "dark" and "winter"
    as textures; the winter coat's fur planes are in coat_winter_* groups."""
    slim = 1 if form == "female" else 0      # texels narrower on each side; the legs move in with it
    mob = Model("moose")

    body = mob.add(Part("body", pivot=(0, 24, 0)))
    body.add(Box("chest", (14 - 2 * slim, 13, 14))).at((-7 + slim, 18, -13))
    body.add(Box("rump", (12 - 2 * slim, 11, 13))).at((-6 + slim, 19, 1))
    hump = body.add(Part("hump", pivot=(0, 31, 2), rotation=(HUMP_TILT - 4 * slim, 0, 0)))
    hump.add(Box("hump", (12 - 2 * slim, 5, 12))).at((-6 + slim, 26, -10))

    neck = body.add(Part("neck", pivot=(0, 26, -12)))
    neck.add(Box("neck", (10 - 2 * slim, 9, 10))).at((-5 + slim, 21, -20))

    head = neck.add(Part("head", pivot=(0, 29, -17), rotation=(-HEAD_DROP, 0, 0)))
    head.add(Box("skull", (8, 8, 7))).at((-4, 25, -23))
    head.add(Box("muzzle", (6, 7, 7))).at((-3, 23, -30))
    jaw = head.add(Part("jaw", pivot=(0, 23, -23)))
    jaw.add(Box("jaw", (4, 1, 5))).at((-2, 22, -28))
    bell = neck.add(Part("bell", pivot=(0, 21, -18)))
    drop = {"female": 3, "old": 7}.get(form, 5)
    bell.add(Box("bell", (2, drop + 1, 3))).at((-1, 21 - drop, -20))   # its top row inside the neck
    for holder, part, x, top, z, length in ((neck, "ruff", 5, 21, -20, 7), (body, "fringe", 7, 18, -5, 6)):
        name = f"coat_winter_{part}_right"
        fur = Part(name, pivot=(x - slim, top, z + length // 2))
        fur.add(Box(name, (0, 3, length))).at((x - slim, top - 3, z))
        holder.add(fur)
        holder.add(mirror(fur))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (4, 3, 1))).at((4, 30, -18))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))
    if form != "female":
        head.add(mirror(head.add(antler(old=form == "old"))))

    # Plain columns, the shin a box of its own so the knee and the hock can bend (note 4). Pivots at the
    # joints, inside the shoulder and thigh boxes.
    for name, x, z, top in (("front_leg", 4 - slim, -11, 18), ("hind_leg", 3 - slim, 8, 18)):
        shin = name.replace("leg", "shin")
        leg = Part(f"{name}_right", pivot=(x + 1, 19, z + 2) if name == "front_leg" else (x + 1, 21, z + 2))
        leg.add(Box(f"{name}_right", (3, top - KNEE[name], 3))).at((x, KNEE[name], z))
        if name == "front_leg":
            leg.add(Box("shoulder_right", (5, 10, 6))).at((3 - slim, 14, -12))
        else:
            leg.add(Box("thigh_right", (5, 10, 8))).at((2 - slim, 14, 5))
        lower = leg.add(Part(f"{shin}_right", pivot=(x + 1, KNEE[name], z + 2)))
        lower.add(Box(f"{name}_lower_right", (3, KNEE[name] + 1, 3))).at((x, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 30, 14)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, 26, 14))

    for animate in (walk, idle, trot, run, graze, fall_asleep, sleep, wake_up, shake, warn, charge, attack, thrust):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "dark", "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def antler(old=False):
    """The right antler: a beam out of the skull, the main palm (stepped outline, uneven tines) and the
    smaller brow palm pointing forward. The old bull's spreads 8 degrees wider, its palm 2 longer and 1 taller."""
    part = Part("antler_right", pivot=(4, 32, -19), rotation=(HEAD_DROP, 0, 0))
    part.add(Box("beam_right", (5, 2, 2))).at((4, 31, -20))
    palm = part.add(Part("palm_right", pivot=(8, 32, -19), rotation=(0, 0, -43 if old else -35)))
    more = 1 if old else 0
    for name, size, corner in (
        ("palm_root", (1, 4, 4), (7, 32, -20)),    # inner side, makes the base 2 thick
        ("palm_low", (1, 3, 9 + more), (8, 32, -21)),
        ("palm_mid", (1, 3, 13 + 2 * more), (8, 35, -22)),
        ("palm_top", (1, 2 + more, 12 + 2 * more), (8, 38, -20)),
        ("tine_1", (1, 3, 1), (8, 38, -22)),
        ("tine_2", (1, 3 + more, 1), (8, 40, -19)),
        ("tine_3", (1, 4 + more, 1), (8, 40, -16)),
        ("tine_4", (1, 4 + more, 1), (8, 40, -13)),
        ("tine_5", (1, 3 + more, 1), (8, 40, -10)),
        ("tine_6", (1, 1, 3), (8, 36, -9 + 2 * more)),        # points back
    ):
        palm.add(Box(f"{name}_right", size)).at(corner)
    brow = part.add(Part("brow_right", pivot=(8, 32, -20), rotation=(0, 0, -15)))
    for name, size, corner in (
        ("brow_stem", (1, 2, 2), (8, 32, -22)),
        ("brow_palm", (1, 3, 3), (8, 32, -25)),
        ("brow_tine_1", (1, 1, 3), (8, 32, -28)),
        ("brow_tine_2", (1, 1, 2), (8, 34, -27)),
        ("brow_tine_3", (1, 2, 1), (8, 35, -24)),
    ):
        brow.add(Box(f"{name}_right", size)).at(corner)
    return part


def in_air(table, role, bend, length):
    """A knee's bend over the walk: zero while the foot is down, so it cannot slide (note 4)."""
    down_at, duty = table[role]

    def f(t):
        s = ((np.asarray(t) / length - down_at - duty) % 1.0) / (1 - duty)     # 0..1 while the foot is in the air
        return np.where(s < 1, bend * np.sin(np.pi * np.minimum(s, 1.0)) ** 2, 0.0)
    return f


def knees(anim, table, length, knee, hock):
    """The knee folds back, the hock forward, while the foot is in the air."""
    for end, role, bend in (("front", "fore", knee), ("hind", "hind", hock)):
        for side in ("right", "left"):
            curve(anim, f"{end}_shin_{side}", "rotation", x=in_air(table, f"{role}_{side}", bend, length), tolerance=0.2)


def walk(mob):
    """Slow four-beat walk with high steps; the head nods after each front footfall, loose parts late."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, GAIT, swing=17, lift=3, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    knees(anim, GAIT, 1.2, -32, 20)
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
    knees(anim, TROT, 0.8, -45, 28)
    curve(anim, "neck", "rotation", x=-3 + wave(2, 0.4, -0.1))
    curve(anim, "head", "rotation", x=3 + wave(1.5, 0.4, -0.2))
    curve(anim, "bell", "rotation", x=-6 + wave(10, 0.4, -0.3), z=wave(6, 0.8, -0.25))
    curve(anim, "tail", "rotation", x=-10 + wave(4, 0.4, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, 0.4, -0.3), y=-15 * sign)
    return result


def run(mob):
    """A gallop: the body rocks once a stride, neck low and forward, ears back."""
    anim = mob.animation("run", 0.7, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=21, lift=3, body=gait.body_motion(pitch=wave(2, 0.7, 0.1), heave=wave(0.3, 0.7, 0.35)))
    knees(anim, GALLOP, 0.7, -45, 28)
    curve(anim, "neck", "rotation", x=-10 + wave(4, 0.7, 0.2))
    curve(anim, "head", "rotation", x=6 + wave(3, 0.7, 0.3))
    curve(anim, "bell", "rotation", x=-10 + wave(12, 0.7, 0.05))
    curve(anim, "tail", "rotation", x=-25 + wave(6, 0.7, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, 0.7, 0.3), y=-35 * sign, z=-10 * sign)
    return result


def idle(mob):
    """Standing: breathing, chewing in two bursts, a slow head turn, an ear turn, a tail flick."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 4.0), y=1.004 + wave(0.004, 4.0))
    chew = lambda f: lambda s: between(f, 0.4, 3.2)(s) + between(f, 4.6, 7.2)(s)
    curve(anim, "jaw", "position", x=chew(wave(0.4, 0.8)))
    curve(anim, "jaw", "rotation", x=chew(lambda s: -3 + wave(3, 0.8, 0.25)(s)))
    curve(anim, "neck", "rotation", y=wave(3, 8.0, 0.05))
    curve(anim, "head", "rotation", x=wave(1, 4.0), y=wave(7, 8.0))
    curve(anim, "bell", "rotation", z=wave(4, 4.0, -0.15))
    curve(anim, "ear_right", "rotation", y=twitch(2.7, 25, length=0.5))
    curve(anim, "ear_left", "rotation", y=twitch(5.9, -20, length=0.5))
    curve(anim, "tail", "rotation", z=twitch(4.1, 22, length=0.5))


def shake(mob):
    """Shakes its head dry; the neck twists a little, throat flap and ears swing late."""
    anim = mob.animation("shake", 1.6, "once")
    for part, size, late in (("neck", 4, 0.0), ("head", 14, 0.06), ("bell", 30, 0.2), ("ear_right", 18, 0.14), ("ear_left", 18, 0.14)):
        curve(anim, part, "rotation", z=between(wave(size, 0.32, -late), 0.15, 1.4, fade=0.2))


def graze(mob):
    """Front legs apart, head down to water or a shrub, chewing, then up again."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(1.2, GRAZE, ease="in_out", lag={"bell": 0.12, "ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=4.7, lag={})
    t.at(5.8, REST, ease="in_out", lag={"bell": 0.12})
    t.add("jaw", "rotation", x=between(lambda s: -5 + wave(5, 0.7)(s), 1.5, 4.5))
    t.add("head", "rotation", x=between(wave(2.5, 1.4), 1.5, 4.5))
    t.write()


def warn(mob):
    """Ears back, head low, the right front hoof stamps twice."""
    anim = mob.animation("warn", 2.8, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.5, WARN, ease="in_out", lag=LATE)
    t.at(0.95, STAMP_UP, ease="out").at(1.1, WARN, ease="in").at(1.5, STAMP_UP, ease="out").at(1.65, WARN, ease="in")
    t.hold(until=2.2, lag={})
    t.at(2.6, REST, lag=LATE)
    t.write()


def charge(mob):
    """The short rush: coils back, rushes forward head low, steps back to the stance."""
    anim = mob.animation("charge", 2.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.4, COIL, ease="out", lag=LATE)
    t.at(0.7, RUSH, ease="in", lag=LATE)
    t.hold(until=1.0, lag={})
    t.at(1.35, BACK_1).at(1.65, BACK_2).at(1.95, REST)
    t.write()


def attack(mob):
    """Rises and strikes down with the right front hoof."""
    anim = mob.animation("attack", 1.7, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.35, RAISE, ease="out", lag=LATE).at(0.55, HIT, ease="in", lag=LATE)
    t.hold(until=0.85, lag={})
    t.at(1.15, BACK_1).at(1.4, BACK_2).at(1.65, REST)
    t.write()


def fall_asleep(mob):
    """Down on the knees of the forelegs, then the rump, the chin last."""
    anim = mob.animation("fall_asleep", 4.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.1, KNEEL, lag=LATE).at(1.7, SINK).at(2.3, LYING_AWAKE, lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.8, LYING, lag=LATE)
    t.hold(until=4.0, lag={})
    t.write()


def sleep(mob):
    """Asleep on the belly: slow breathing and one ear twitch."""
    anim = mob.animation("sleep", 6.0, "loop")
    t = Timeline(anim)
    t.at(0, LYING).hold(until=6.0)
    t.add("body", "position", y=wave(0.12, 3))
    t.add("head", "rotation", x=wave(0.6, 3, -0.1))
    t.add("ear_left", "rotation", x=twitch(4.2, -14))
    t.write()


def wake_up(mob):
    """Unhurried: the head comes up and looks round, the rump rises first, then the front; a long
    yawn, then a shake of the head."""
    anim = mob.animation("wake_up", 8.0, "once")
    t = Timeline(anim)
    t.at(0, LYING).at(1.1, LYING_AWAKE, lag=LATE)
    t.hold(until=2.4, lag={})
    t.at(3.1, SINK).at(3.7, KNEEL).at(4.6, REST, lag=LATE)
    t.at(5.3, YAWN, lag=LATE)
    t.hold(until=5.9, lag={})
    t.at(6.5, REST, lag=LATE)
    t.hold(until=8.0, lag={})
    t.add("neck", "rotation", y=between(wave(8, 1.4), 1.1, 2.5, fade=0.3))
    for part, size, late in (("neck", 4, 0.0), ("head", 12, 0.06), ("bell", 26, 0.2), ("ear_right", 16, 0.14), ("ear_left", 16, 0.14)):
        t.add(part, "rotation", z=between(wave(size, 0.32, -late), 6.6, 7.8, fade=0.2))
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
