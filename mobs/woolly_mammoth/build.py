"""The woolly mammoth: the main model, an adult cow, who leads the herd.

Starts from the African bush elephant's build (branch mob/african_bush_elephant): the same trunk
chain, pillar legs and pivots, so the two read as relatives and share their clips.

Size: 3.4 blocks (54 texels) at the hump, as the card, by the contributor's choice (note #3).
That is a large bull's height (cows stood 2.6-2.9 m, bulls 2.7-3.4 m, Wikipedia, Woolly mammoth);
at the elephant bull's scale (3.2 m = 52 texels) a cow would be 47. The bull form is the game's
scale on top.

Approach: blocky, on the elephant's plan. The body is a chest and a lower, narrower rump with one
hump box on top; the long hair is painted and hangs from the flanks' lower edges as a ragged fringe.
The legs are plain pillars, shorter than the elephant's. The head is a skull, narrower cheeks and
one upright box on top, the high dome. The tusks are chains of
short segments, each turned further round the curve and no thicker than the one before.

Part list (texels, w x h x l):
  body                    chest 28x31x25, rump 26x27x27, neck 18x17x8 into the skull
                          hump 24x6x16 (peak y 54)
    skirt                 the fringe: planes 0x4 along the lower edges of the chest and the rump
    head                  skull 20x15x16, cheeks 14x6x11
      dome                16x8x13: the crown
      trunk_root          10x12x5, the slope from the forehead into the trunk
      trunk_1..trunk_4    8x10x6, 6x9x4, 4x9x4, 3x6x3, hanging, the tip curled forward
      tusk_right/left     five segments, 4 wide at the lip, 2 at the tip (TUSK); tusk_2_* .. tusk_5_*
      ear_right/left      1x9x7, small, the back edge standing out
    front_leg_right/left  pillars 10x25x12, the top 8 inside the chest, a texel in from its side
    hind_leg_right/left   the same pillar in the rump
    tail                  a stick 2x10x2 and a tuft 2x5x3, leaning back off the rump (TAIL_LEAN)

Proportion sheet (body 52 long, z -25..27):
  height 54 at the hump, 55 at the dome, the neck's dip 48 between, 44 at the hips
  legs 17 showing under the body = 0.31 of the height (elephant 0.42: the mammoth was shorter
  in the leg); the fringe hangs to y 13
  skull 20 wide = 0.71 of the body's 28; legs 10 x 12 (elephant 10 x 10 on a body 26 wide)

Signature features: the domed head over the hump and sloping back, the curved tusks, the shag.

Side of the face: the eye 2x2 on the skull at z -37..-36, y 42..43; the ear 3 texels behind it.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 17                              # the body's underside above the ground
# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 28, BELLY, 48, -25, 0),
    ("rump", 26, BELLY, 44, 0, 27),
    ("neck", 18, 28, 45, -31, -23),     # from the chest into the skull: fills the joint in every pose
)
HUMP = (24, 48, -23, -7)            # on the chest: width, y bottom, z front, z back; its top is the form's peak

# The fringe of long hair: ragged planes hanging from the flanks' lower edges in front of the legs, their
# lower ends FRINGE_IN degrees inwards, so that drawn up they lie inside the body. (name, x, z front, z back)
FRINGE = (("skirt_right", 14, -25, 0), ("skirt_back_right", 13, 0, 27))
FRINGE_LENGTH, FRINGE_IN = 4, -6

NECK = (0, 44, -25)                 # the head's pivot, at the chest's front
SKULL = (20, 32, 47, -40, -24)      # width, y bottom, y top, z front, z back
CHEEKS = (14, 26, 32, -39, -28)
DOME = (16, 47, 55, -40, -27)       # the high crown on the skull

# The trunk: its root below the forehead, then its segments (width, height, depth), each hanging
# from the one above and overlapping it by a texel. TRUNK_CURL: rest rotations.
TRUNK_ROOT = {"size": (10, 12, 5), "pivot": (0, 41, -41), "lean": 11}
TRUNK_TOP = 33
TRUNK_Z = -42
TRUNK = ((8, 10, 6), (6, 9, 4), (4, 9, 4), (3, 6, 3))
TRUNK_CURL = (0, 0, 4, 14)

# A tusk: its root in the cheek, then its segments from the lip to the tip: (width, length), the
# turn forward from the one before (the first from hanging straight down) and the turn outward
# (negative: back in). So it leaves the lip down and out, sweeps forward and curves up and in.
TUSK = {"root": (7, 33, -37),
        "segments": ((4, 9, 28, 24), (4, 8, 20, 3), (3, 8, 24, -10), (3, 7, 27, -16), (2, 6, 28, -18))}

# The forms (layout.md, forms and coats). The body and legs stay the cow's, so every pose and the
# walk fit all four; the game scales them (the bull a quarter larger, the calf much smaller).
# male: a higher hump, much longer, heavier tusks curving round until they cross, the left one
# passing in front of the right.
# old: worn, blunt tusks, the left one broken off short.
# young: no tusks, a larger head, a trunk just long enough for the ground, hardly any hump yet.
MALE_CURVE = ((4, 9, 26, -20), (3, 9, 26, -24), (3, 8, 24, -18), (2, 6, 20, -8))
MALE_TUSK = TUSK | {"segments": ((5, 10, 22, 30), (5, 8, 18, 6), (4, 8, 22, -10), *MALE_CURVE)}
MALE_TUSK_LEFT = TUSK | {"segments": ((5, 10, 29, 30), (5, 10, 18, 6), (4, 10, 22, -10), *MALE_CURVE)}
WORN_TUSK = TUSK | {"segments": ((4, 9, 28, 24), (4, 8, 20, 3), (3, 8, 24, -10), (3, 5, 24, -16))}
BROKEN_TUSK = TUSK | {"segments": ((4, 9, 28, 24), (4, 8, 20, 3))}
COW = {"peak": 54, "skull": SKULL, "cheeks": CHEEKS, "dome": DOME,
       "root": TRUNK_ROOT, "trunk_top": TRUNK_TOP, "trunk_z": TRUNK_Z, "trunk": TRUNK, "tusks": (TUSK, TUSK),
       "ear": (10, 46, -33)}
FORMS = {
    None: COW,
    "male": COW | {"peak": 57, "tusks": (MALE_TUSK, MALE_TUSK_LEFT)},
    "old": COW | {"tusks": (WORN_TUSK, BROKEN_TUSK)},
    "young": COW | {"peak": 51,
                    "skull": (22, 30, 47, -42, -24), "cheeks": (16, 25, 30, -40, -28),
                    "dome": (18, 47, 55, -42, -27),
                    "root": {"size": (10, 11, 5), "pivot": (0, 39, -43), "lean": 9},
                    "trunk_top": 31, "trunk_z": -44, "trunk": ((8, 8, 6), (6, 9, 4), (4, 8, 4), (3, 7, 3)),
                    "tusks": None, "ear": (11, 46, -34)},
}

EAR = (1, 9, 7)
EAR_OUT = 24                        # its back edge stands off the head, clear of the chest's corner

LEG = (10, 25, 12)
LEG_X = {"front": 8, "hind": 7}     # each a texel in from the chest's and the rump's side
LEG_PIVOT_Y = 25
LEG_Z = {"front": -14, "hind": 15}

TAIL_PIVOT, TAIL_LEAN = (0, 43, 26), -14    # degrees it stands back, clear of the rump


def leg(end):
    """The right leg: a pillar from the ground into the body, pivot at the shoulder or hip."""
    x, z = LEG_X[end], LEG_Z[end]
    w, h, l = LEG
    part = Part(f"{end}_leg_right", pivot=(x, LEG_PIVOT_Y, z))
    part.add(Box(f"{end}_leg_right", LEG)).at((x - w // 2, 0, z - l // 2))
    return part


def trunk(head, m):
    """The trunk: its sloped root below the forehead and four segments, each hanging from the one above."""
    w, h, d = m["root"]["size"]
    x, y, z = m["root"]["pivot"]
    root = head.add(Part("trunk_root", pivot=(x, y, z), rotation=(m["root"]["lean"], 0, 0)))
    root.add(Box("trunk_root", (w, h, d))).at((-w // 2, y - h, z - 2))
    parent, top, tz = head, m["trunk_top"], m["trunk_z"]
    for i, ((w, h, d), curl) in enumerate(zip(m["trunk"], TRUNK_CURL)):
        part = parent.add(Part(f"trunk_{i + 1}", pivot=(0, top, tz), rotation=(curl, 0, 0)))
        overlap = 0 if i == 0 else 1
        part.add(Box(f"trunk_{i + 1}", (w, h, d))).at((-(w // 2), top - h + overlap, tz - d // 2))
        parent, top = part, top - h + overlap


def tusk(t):
    """The right tusk: segments hanging one from the other, each turned further round the curve."""
    x, y, z = t["root"]
    parent = first = None
    for i, (w, length, forward, out) in enumerate(t["segments"]):
        name = "tusk_right" if i == 0 else f"tusk_{i + 1}_right"
        part = Part(name, pivot=(x, y, z), rotation=(forward, 0, out))
        part.add(Box(name, (w, length, w))).at((x - (w + 1) // 2, y - length, z - (w + 1) // 2))
        if parent is None:
            first = part
        else:
            parent.add(part)
        parent, y = part, y - length + 1
    return first


def build(form=None):
    mob = Model("woolly_mammoth")
    m = FORMS[form]

    body = mob.add(Part("body", pivot=(0, 32, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    w, y, z0, z1 = HUMP
    body.add(Box("hump", (w, m["peak"] - y, z1 - z0))).at((-w // 2, y, z0))
    skirt = body.add(Part("skirt", pivot=(0, BELLY, 0)))
    for name, x, z0, z1 in FRINGE:
        side = skirt.add(Part(name, pivot=(x, BELLY, z0), rotation=(0, 0, FRINGE_IN)))
        side.add(Box(name, (0, FRINGE_LENGTH, z1 - z0))).at((x, BELLY - FRINGE_LENGTH, z0))
        skirt.add(mirror(side))

    head = body.add(Part("head", pivot=NECK))
    for name, (w, y0, y1, z0, z1) in (("skull", m["skull"]), ("cheeks", m["cheeks"]), ("dome", m["dome"])):
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    trunk(head, m)
    if m["tusks"]:
        right, left = m["tusks"]
        head.add(tusk(right))
        head.add(mirror(tusk(left)))
    ex, ey, ez = m["ear"]
    ear = head.add(Part("ear_right", pivot=(ex, ey, ez), rotation=(0, EAR_OUT, 0)))
    ear.add(Box("ear_right", EAR)).at((ex, ey - EAR[1], ez))
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    x, y, z = TAIL_PIVOT
    tail = body.add(Part("tail", pivot=TAIL_PIVOT, rotation=(TAIL_LEAN, 0, 0)))
    tail.add(Box("tail", (2, 10, 2))).at((x - 1, y - 10, z))
    tail.add(Box("tail_tuft", (2, 5, 3))).at((x - 1, y - 10 - 5, z))

    for animate in (walk, run, charge, breathe, sway, gestures, graze, warn, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, *texture.COATS):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, form=form, coat=coat, blink=True))
    return mob


# The clips start from the African bush elephant's (its build.py), with the mammoth's measures.
# Poses are offsets from rest. +x lifts the nose; on a part hanging below its pivot (legs, tail,
# trunk segments) it swings the lower end forward, and -x curls it back under the head towards
# the mouth. +y on ear_right turns its back edge out from the head; +z lifts the right side.
_SPREAD = Pose(ear_right=rot(0, 50, 0))
EARS_SPREAD = _SPREAD | _SPREAD.mirrored()
# Graze (behaviour.md): the head sweeps the snow aside with the tusks low, to one side and the
# other (the way in); then the trunk's tip goes to the grass, curls round a tuft, pulls, and curls
# back under the head to the mouth (the loop: one mouthful).
_EARS_OUT = Pose(ear_right=rot(0, 20, 0)) | Pose(ear_right=rot(0, 20, 0)).mirrored()   # clear of the chest
_TRUNK_UP = Pose(trunk_1=rot(30), trunk_2=rot(-35), trunk_3=rot(-35), trunk_4=rot(-10))   # off the snow, behind the tusks
SWEEP_RIGHT = Pose(head=rot(-19, 12, 0)) | _TRUNK_UP | _EARS_OUT
SWEEP_LEFT = Pose(head=rot(-19, -12, 0)) | _TRUNK_UP | _EARS_OUT
RAISE = Pose(head=rot(-8), trunk_1=rot(18), trunk_2=rot(-25), trunk_3=rot(-25))      # up first: the trunk unfolds off the ground
REACH = Pose(head=rot(-5), trunk_1=rot(8), trunk_2=rot(6), trunk_3=rot(6), trunk_4=rot(4))
GRIP = REACH | Pose(trunk_3=rot(18), trunk_4=rot(45))
PULL = GRIP | Pose(head=rot(1), trunk_1=rot(-6))
# A tight U: down from the face, back under the head, up into the mouth, in front of the chest.
TO_MOUTH = Pose(trunk_1=rot(12), trunk_2=rot(-82), trunk_3=rot(-95), trunk_4=rot(-20))
# On the way to the mouth and back the trunk swings forward: going straight, the tip sweeps through the chest.
SWING = Pose(trunk_1=rot(25), trunk_2=rot(-45), trunk_3=rot(-45), trunk_4=rot(-10))
# The warning: head and tusks up, ears out, the trunk thrown up trumpeting.
THREAT = Pose(head=rot(14), trunk_1=rot(55), trunk_2=rot(40), trunk_3=rot(30), trunk_4=rot(15)) | EARS_SPREAD
# The hook and the rush: the trunk rolled up under the face, clear of the tusks and the chest.
_ROLLED = Pose(trunk_1=rot(18), trunk_2=rot(-72), trunk_3=rot(-85), trunk_4=rot(-20))
TUCK = Pose(head=rot(-4)) | SWING                                     # the way there
ROLL_UP = Pose(head=rot(-11), trunk_1=rot(42), trunk_2=rot(-62), trunk_3=rot(-68), trunk_4=rot(-20)) | _EARS_OUT   # forward, off the chest
HOOK_DOWN = Pose(head=rot(-18)) | _ROLLED | _EARS_OUT | Pose(trunk_1=rot(32))
HOOK_UP = Pose(head=rot(16)) | _ROLLED
# Lying down (behaviour.md): the hind end first, the hind legs forward beside the flanks, then onto
# the belly with the forelegs folded wholly under the chest; up again front first.
def folded(angle, hip, out=0, lean=0):
    """A leg turned to `angle` from upright (`lean` of it is the body's) that lies on the ground: moved up
    or down so its lowest corner is there, with its hip `hip` above the ground, and `out` to the side."""
    a = np.radians(abs(angle))
    return rot(angle - lean) + pos(out, LEG_PIVOT_Y * np.cos(a) + LEG[2] / 2 * np.sin(a) - hip, 0)


HIND_HIPS = (0, LEG_PIVOT_Y, LEG_Z["hind"])
LAID = LEG_PIVOT_Y - BELLY                                      # the hips' height with the belly on the ground
FORE, HAUNCH = folded(-90, LAID), folded(90, LAID, out=3)       # the hind foot a texel outside the chest
TUCKED = pos(0, 5, 0)                                           # the fringe drawn up into the body
LYING = Pose(body=pos(0, -BELLY, 0), front_leg_right=FORE, front_leg_left=FORE, hind_leg_right=HAUNCH, hind_leg_left=HAUNCH.mirrored(),
             head=rot(20), trunk_1=rot(14), trunk_2=rot(20), trunk_3=rot(28), tail=rot(-6), skirt=TUCKED)
# Asleep: the head sunk until the tusks nearly touch the ground, the trunk stretched out on it.
ASLEEP = LYING | Pose(head=rot(6) + pos(0, -1, 0), trunk_1=rot(14), trunk_2=rot(26), trunk_3=rot(40), trunk_4=rot(-14))
SIT, RISE = 20, 4.9                                             # sitting tips the rump's end down by RISE
SEAT = folded(82, LAID + RISE, out=3, lean=SIT)
PROP = folded(0, LAID + RISE + (LEG_Z["hind"] - LEG_Z["front"]) * np.sin(np.radians(SIT)), lean=SIT)
SITTING = Pose(body=rot(SIT, about=HIND_HIPS) + pos(0, RISE - BELLY, 0), front_leg_right=PROP, front_leg_left=PROP,
               hind_leg_right=SEAT, hind_leg_left=SEAT.mirrored(), head=rot(-10), tail=rot(-40), skirt=TUCKED)
POSES = {"sweep_right": SWEEP_RIGHT, "sweep_left": SWEEP_LEFT, "swing": SWING, "sitting": SITTING,
         "lying": LYING, "asleep": ASLEEP, "reach": REACH, "grip": GRIP, "pull": PULL,
         "to_mouth": TO_MOUTH, "threat": THREAT, "tuck": TUCK, "roll_up": ROLL_UP, "hook_down": HOOK_DOWN, "hook_up": HOOK_UP}

TRUNK_PARTS = ("trunk_1", "trunk_2", "trunk_3", "trunk_4")
EARS = ("ear_right", "ear_left")
TRUNK_LAG = {"trunk_2": 0.05, "trunk_3": 0.1, "trunk_4": 0.15}
LATE = {**TRUNK_LAG, "ear_right": 0.1, "ear_left": 0.12, "tail": 0.15, "skirt": 0.12}

# Lateral sequence, a long stance (behaviour.md, Gait); every gait begins with the left hind foot.
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}
AMBLE = {"hind_left": (0.0, 0.45), "fore_left": (0.18, 0.45), "hind_right": (0.5, 0.45), "fore_right": (0.68, 0.45)}
WALK = 1.06       # s per cycle
RUN, RUN_SWING = 0.66, 24   # s per cycle, degrees of leg swing

# Fast, rough motion needs no half-degree fit; loop sections must close within check's limits.
LOOSE = {"rotation": 1.5, "position": 0.12}
CLOSE = {"rotation": 0.15, "position": 0.01}


def swinging(anim, cycle, amount, phase):
    """The trunk swings once a stride like a pendulum, each segment later and further than the one above."""
    for i, part in enumerate(TRUNK_PARTS):
        curve(anim, part, "rotation", x=wave(amount * (0.5 + 0.4 * i), cycle, phase - 0.06 * i),
              z=wave(amount * 0.6 * (0.5 + 0.4 * i), cycle, phase - 0.25 - 0.06 * i))


def walk(mob):
    """Slow and heavy: the body rolls over the planted legs, the head nods once a stride
    (the idea's nodding walk), the trunk swings, skirt, ears and tail follow late."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, GAIT, swing=18, body=gait.body_motion(roll=1.5, pitch=0.6, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.5, WALK, -0.1))
    swinging(anim, WALK, 4, -0.2)
    curve(anim, "skirt", "rotation", z=wave(1, WALK, -0.25))
    curve(anim, "tail", "rotation", x=-4, z=wave(7, WALK, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (3 + wave(3, WALK, -0.3)))


def run(mob):
    """The fast amble, for fleeing and hurrying: head up, the trunk swinging hard, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, AMBLE, swing=RUN_SWING, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=6 + wave(1, RUN, -0.1))
    swinging(anim, RUN, 6, -0.15)
    curve(anim, "skirt", "rotation", z=wave(2, RUN, -0.25), x=-2 + wave(1, RUN, -0.3))
    curve(anim, "tail", "rotation", x=-35, z=wave(8, RUN, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (10 + wave(5, RUN, -0.3)))


def charge(mob):
    """The rush after an ignored warning: the amble's legs, head low with the tusks forward, the
    trunk curled under out of the way, the ears flat against the head."""
    anim = mob.animation("charge", RUN, "loop")
    gait.walk(mob, anim, AMBLE, swing=RUN_SWING, body=gait.body_motion(heave=0.3, pitch=0.6))
    curve(anim, "head", "rotation", x=-14 + wave(1, RUN, -0.1))
    for part, angle in (("trunk_1", 18), ("trunk_2", -72), ("trunk_3", -85), ("trunk_4", -20)):
        curve(anim, part, "rotation", x=angle + wave(2, RUN, -0.15))
    curve(anim, "skirt", "rotation", z=wave(2, RUN, -0.25), x=-2 + wave(1, RUN, -0.3))
    curve(anim, "tail", "rotation", x=-40, z=wave(6, RUN, -0.2))


def breathe(mob):
    """Slow and deep: the barrel widens and settles, one breath in 4 s; the skirt goes with it."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 4.0), y=1.003 + wave(0.003, 4.0))


def sway(mob):
    """At ease: the heavy head drifts a little to each side and nods; the trunk tip swings and
    curls slowly."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(5, 8.0))
    curve(anim, "trunk_1", "rotation", x=wave(2, 8.0, 0.05), z=wave(2, 8.0, -0.05))
    curve(anim, "trunk_3", "rotation", x=wave(4, 8.0, -0.05), z=wave(4, 8.0, -0.1))
    curve(anim, "trunk_4", "rotation", x=wave(9, 8.0, -0.1))
    curve(anim, "skirt", "rotation", z=wave(0.8, 8.0, -0.1))


def gestures(mob):
    """Short one-shots, from rest to rest, that the game plays on top of anything."""
    anim = mob.animation("tail_swish", 1.0, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.9))
    # Sniff: the trunk rises forward into an S (root forward and up, the middle back, the tip
    # forward again), the tip bends to one side and back once, the head lifts a little.
    anim = mob.animation("sniff", 2.0, "once")
    for part, angle in (("trunk_1", 55), ("trunk_2", 35), ("trunk_3", -40)):
        curve(anim, part, "rotation", x=twitch(0.05, angle, length=1.8))
    curve(anim, "trunk_4", "rotation", x=twitch(0.05, 30, length=1.8), z=twitch(0.5, 16, length=1.0))
    curve(anim, "head", "rotation", x=twitch(0.1, 6, length=1.7))


def graze(mob):
    """The head sweeps snow aside with the tusks low, right and left (the way in); the trunk curls
    round a tuft, pulls, curls back to the mouth and reaches down again (the loop: one mouthful);
    back to rest. Head and trunk only, so it plays over the walk."""
    anim = mob.animation("graze", 6.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, SWEEP_RIGHT, ease="in_out", lag={})
    t.at(1.3, SWEEP_LEFT, ease="in_out", lag=TRUNK_LAG)
    t.at(1.8, RAISE, ease="in", lag={}).at(2.2, REACH, ease="out", lag={})
    t.hold(until=2.4, lag={})
    t.at(2.8, GRIP, ease="in_out").at(3.2, PULL, ease="in")
    t.at(3.55, SWING, ease="in", lag={}).at(3.9, TO_MOUTH, ease="out", lag={})
    t.hold(until=4.5, lag={})
    t.at(4.85, SWING, ease="in", lag={}).at(5.3, REACH, ease="out", lag={})
    t.hold(until=5.5, lag={})
    t.at(6.4, REST, ease="in_out", lag=TRUNK_LAG)
    t.add("head", "rotation", x=between(wave(1.5, 0.6), 3.9, 4.5, fade=0.1))      # it chews once
    t.write()


def warn(mob):
    """Head and tusks up, ears out, the trunk thrown up trumpeting (the way in); the head shakes
    (the loop: one shake, 0.9 to 2.1 s); back to rest. The rush is the charge, the hit the attack."""
    anim = mob.animation("warn", 3.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, THREAT, ease="overshoot", amount=0.08, lag=LATE)
    t.hold(until=0.9, lag={})
    t.hold(until=2.1)
    t.at(2.75, REST, ease="in_out", lag=LATE)
    shake = (0.75, 2.25)
    t.add("head", "rotation", y=between(wave(9, 1.2, -0.75), *shake, fade=0.15))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        t.add(ear, "rotation", y=between(sign * wave(8, 1.2, -0.85), *shake, fade=0.15))
    t.write()


def attack(mob):
    """The tusk hook: the head drops and hooks up hard, the trunk curled back out of the way."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.12, TUCK, ease="in", lag={}).at(0.21, ROLL_UP, ease="linear", lag={})
    t.at(0.32, HOOK_DOWN, ease="out", lag={})
    t.at(0.55, HOOK_UP, ease="overshoot", amount=0.1)                # the hit lands here
    t.hold(until=0.7, lag={})
    t.at(1.0, TUCK, ease="in", lag={}).at(1.3, REST, ease="out", lag={})
    t.write()


ASLEEP_AT, WAKING_AT = 3.3, 11.3      # the loop section: two breaths of 4 s, once everything lies


def sleep(mob):
    """Hind end down first, then onto the belly, the trunk stretched out on the ground (the way in);
    asleep with slow breathing, an ear twitch and the trunk tip stirring (the loop); then unhurried:
    the head lifts, it gets up front first (the hurry stretch) and shakes its head."""
    anim = mob.animation("sleep", WAKING_AT + 6.4, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.6, SITTING, ease="in_out", lag=LATE)
    t.at(2.9, ASLEEP, ease="in", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 1.0, LYING, ease="in_out", lag=TRUNK_LAG)
    t.at(WAKING_AT + 2.6, SITTING, ease="in_out", lag=LATE)
    t.at(WAKING_AT + 4.4, REST, ease="out", lag=LATE)
    t.hold(until=WAKING_AT + 6.4, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 4), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("ear_right", "rotation", y=twitch(ASLEEP_AT + 5.0, 12))
    # The hind legs step out beside the flanks while still straight, and rising in again only when nearly straight.
    def step(s, start, end, far):
        return far * np.sin(np.pi * np.clip((s - start) / (end - start), 0, 1)) ** 2
    for side, out in (("right", 1), ("left", -1)):
        t.add(f"hind_leg_{side}", "position",
              x=lambda s, out=out: out * (step(s, 0, 1.0, 3) + step(s, WAKING_AT + 2.8, WAKING_AT + 4.5, 2.6)))
    t.add("trunk_4", "rotation", x=between(wave(6, 8.0, -(ASLEEP_AT + 0.5) / 8), ASLEEP_AT - 0.5, WAKING_AT + 0.5, fade=0.5))
    shake = (WAKING_AT + 4.8, WAKING_AT + 6.1)
    for part, amount, delay in (("head", 9, 0.0), ("trunk_2", 14, 0.1)):
        t.add(part, "rotation", y=between(wave(amount, 0.45, -(WAKING_AT + delay) / 0.45), *shake, fade=0.3))
    t.write()
