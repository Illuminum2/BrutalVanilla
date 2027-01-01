"""The African bush elephant: the main model, an adult bull.

Size: card 5.5 x 3.3 x 2 blocks -> about 88 long, 53 high, 32 wide texels. A bull stands about
3.20 m at the shoulder (Wikipedia, African bush elephant: 90 % of bulls 3.04-3.36 m): 51-52
texels. The white rhinoceros (1.7 m real) is 27 texels high here, so the elephant at 52 is at
life size beside it, as the rhino is.

Approach: blocky, as the style guide asks. The body is whole boxes, the legs plain pillars; the
skin folds, toenails, eye and ear veins are painted. Boxes go where the animal reads from far:
the trunk, which begins as a sloped root on the forehead and hangs on as a chain of four
segments, so it curls; the tusks, a chain of ever thinner boxes, so they curve and taper; the
huge ears, each in two plates: the front one stands off the head, the fan behind the hinge folds
back along the shoulder.

Part list (texels, w x h x l):
  body                    chest 26x30x26 and rump 24x28x28, 2 lower and a texel in at each side;
                          neck 16x18x10 (from the chest into the skull)
    head                  skull 18x14x14, crown 14x2x10, cheeks 14x6x11 below it (HEAD)
      trunk_root          10x14x5 down the forehead, its lower end leaning forward
      trunk_1             8x10x6 at the lower face, hanging
        trunk_2           6x10x4
          trunk_3         4x9x4
            trunk_4       4x5x4, the tip, curled a little forward at rest
      tusk_right/left     4x9x4 out of the cheek, then 3x8x3 and 2x8x2, each turned further
                          forward (TUSK); parts tusk_right, tusk_2_right, tusk_3_right
      ear_right/left      front plate 1x20x10 and its lobe 1x5x7
        ear_fan_right     the fan 1x13x12 and its lower corner 1x8x8
    front_leg_right/left  a pillar 10x30x10, its top 8 inside the chest, a texel in from its side
    hind_leg_right/left   the same pillar in the rump
    tail                  a stick 2x19x2 and a tuft 2x5x3, leaning back off the rump (TAIL_LEAN)

Proportion sheet (body 54 long, z -26..28):
  height 52 at the shoulder, 50 at the rump; body 30 deep at the chest (y 22..52); legs 22
  showing under it = 0.42 of the shoulder height
  head 14 long before the neck, 18 wide = 0.69 of the body's 26, narrowing to 14 at the cheeks
  trunk from below the eyes to a texel or two above the ground
  ears 25 high x 21 long (real: up to 2 x 1.5 m), the widest part of the mob at about 33
  legs 10 x 10 (white rhinoceros 7 x 8 on a body 18 wide: the same share of the width)

Signature features: the trunk, the huge ears, the tusks; then the pillar legs and the size.
Side: the eye 2x2 on the skull's side at z -38..-36, y 40..41, level with the trunk's root; the
ear's front edge 5 texels behind it.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 22                              # the body's underside above the ground
# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 26, BELLY, 52, -26, 0),
    ("rump", 24, BELLY, 50, 0, 28),
    ("neck", 16, 31, 49, -32, -22),     # from the chest into the skull: fills the joint in every pose
)

NECK = (0, 42, -26)                     # the head's pivot, at the chest's front
# The head's boxes, as in BODY. The bull's crown is a low dome.
HEAD = (
    ("skull", 18, 35, 49, -42, -28),
    ("crown", 14, 49, 51, -40, -30),
    ("cheeks", 14, 29, 35, -41, -30),
)
# The trunk's root down the forehead: size, the pivot at its top, the lean of its lower end forward.
TRUNK_ROOT = {"size": (10, 14, 5), "pivot": (0, 42, -41), "lean": 12}

# The trunk, top to tip: (width, height, depth), each hanging from the one above, centred on
# x = 0 and z = TRUNK_Z; each overlaps the one above by a texel. TRUNK_CURL: rest rotations.
TRUNK_TOP = 32
TRUNK_Z = -42
TRUNK = ((8, 10, 6), (6, 10, 4), (4, 9, 4), (4, 5, 4))
TRUNK_CURL = (0, 0, 4, 14)

# A tusk: its root in the cheek, then its segments (width, length) from the lip to the tip, each
# turned forward from the one before by its angle (the first from hanging straight down).
TUSK = {"root": (7, 33, -39), "segments": ((4, 9), (3, 8), (2, 8)), "angles": (20, 28, 30), "splay": 6}

TUSK_IN = 3                   # each further segment bends back inward, degrees; keeps their sides out of one plane

# The forms (layout.md, forms and coats): the cow's tusks thin and short, her forehead angular; the
# old bull's long and heavy; the calf without tusks, with a larger head and a trunk just long enough for the ground. The
# body, legs and ears stay the adult's, so every pose and the walk fit all four.
FEMALE_HEAD = (HEAD[0], ("crown", 14, 49, 51, -42, -33), HEAD[2])
FEMALE_TUSK = TUSK | {"segments": ((3, 8), (2, 7), (1, 6)), "angles": (18, 24, 26), "splay": 8}
OLD_TUSK = TUSK | {"segments": ((5, 11), (4, 11), (3, 9), (2, 6)), "angles": (18, 22, 25, 25), "splay": 5}
YOUNG_HEAD = (("skull", 20, 35, 50, -43, -28), ("crown", 16, 50, 53, -41, -31), ("cheeks", 16, 28, 35, -42, -30))
ADULT = {"head": HEAD, "trunk_top": TRUNK_TOP, "trunk": TRUNK, "tusk": TUSK}
FORMS = {
    None: ADULT,
    "female": ADULT | {"head": FEMALE_HEAD, "tusk": FEMALE_TUSK},
    "old": ADULT | {"tusk": OLD_TUSK},
    "young": {"head": YOUNG_HEAD, "trunk_top": 31, "trunk": ((8, 8, 6), (6, 9, 4), (4, 9, 4), (4, 6, 4)), "tusk": None},
}

# An ear: the front plate from the skull's side, turned out past the chest's corner, and the fan
# hinged at its back edge, which folds back along the shoulder. Each a pair of boxes
# (height, length, top y, start behind the pivot): the broad upper part and what hangs below it.
EAR_PIVOT = (8, 51, -32)
EAR_OUT = 40                  # the front plate turned out from the head, degrees
EAR_FRONT = ((20, 10, 51, 0), (5, 7, 31, 2))
EAR_HINGE = 10                # the hinge, behind the pivot
EAR_FOLD = -32                # the fan's turn back
EAR_FAN = ((13, 12, 50, -1), (8, 8, 37, -1))

LEG = (10, 30, 10)            # w x h x l, a plain pillar
LEG_X = {"front": 7, "hind": 6}         # the legs' axis, 1 texel in from the body's side at its outer face
LEG_PIVOT_Y = 28
LEG_Z = {"front": -16, "hind": 16}

TAIL_PIVOT, TAIL_LEAN = (0, 49, 27), -9     # degrees it stands back, clear of the rump


def leg(end):
    """The right leg: a pillar from the ground into the body, pivot at the shoulder or hip."""
    x, z = LEG_X[end], LEG_Z[end]
    w, h, l = LEG
    part = Part(f"{end}_leg_right", pivot=(x, LEG_PIVOT_Y, z))
    part.add(Box(f"{end}_leg_right", LEG)).at((x - w // 2, 0, z - l // 2))
    return part


def trunk(head, m):
    """The trunk: its sloped root on the forehead and four segments, each hanging from the one above."""
    w, h, d = TRUNK_ROOT["size"]
    x, y, z = TRUNK_ROOT["pivot"]
    root = head.add(Part("trunk_root", pivot=(x, y, z), rotation=(TRUNK_ROOT["lean"], 0, 0)))
    root.add(Box("trunk_root", (w, h, d))).at((-w // 2, y - h, z - 2))
    parent, top = head, m["trunk_top"]
    for i, ((w, h, d), curl) in enumerate(zip(m["trunk"], TRUNK_CURL)):
        part = parent.add(Part(f"trunk_{i + 1}", pivot=(0, top, TRUNK_Z), rotation=(curl, 0, 0)))
        overlap = 0 if i == 0 else 1
        part.add(Box(f"trunk_{i + 1}", (w, h, d))).at((-w // 2, top - h + overlap, TRUNK_Z - d // 2))
        parent, top = part, top - h + overlap


def tusk(head, m):
    """The right tusk: segments hanging one from the other, each thinner and turned further forward."""
    x, y, z = m["root"]
    parent = first = None
    for i, ((w, length), angle) in enumerate(zip(m["segments"], m["angles"])):
        name = "tusk_right" if i == 0 else f"tusk_{i + 1}_right"
        part = Part(name, pivot=(x, y, z), rotation=(angle, 0, m["splay"] if i == 0 else -TUSK_IN))
        part.add(Box(name, (w, length, w))).at((x - (w + 1) // 2, y - length, z - (w + 1) // 2))
        if parent is None:
            first = head.add(part)
        else:
            parent.add(part)
        parent, y = part, y - length + 1
    return first


def ear(head):
    """The right ear: the front plate and, hinged to its back edge, the fan."""
    x, y, z = EAR_PIVOT
    front = head.add(Part("ear_right", pivot=(x, y, z), rotation=(0, EAR_OUT, 0)))
    fan = front.add(Part("ear_fan_right", pivot=(x, y, z + EAR_HINGE), rotation=(0, EAR_FOLD, 0)))
    for part, start, boxes in ((front, z, EAR_FRONT), (fan, z + EAR_HINGE, EAR_FAN)):
        for name, (h, length, top, behind) in zip((part.name, part.name.replace("_right", "_lobe_right")), boxes):
            part.add(Box(name, (1, h, length))).at((x, top - h, start + behind))
    return front


def build(form=None):
    mob = Model("african_bush_elephant")

    body = mob.add(Part("body", pivot=(0, 36, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    m = FORMS[form]
    head = body.add(Part("head", pivot=NECK))
    for name, w, y0, y1, z0, z1 in m["head"]:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    trunk(head, m)
    if m["tusk"]:
        head.add(mirror(tusk(head, m["tusk"])))
    head.add(mirror(ear(head)))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=TAIL_PIVOT, rotation=(TAIL_LEAN, 0, 0)))
    x, y, z = TAIL_PIVOT
    tail.add(Box("tail", (2, 19, 2))).at((x - 1, y - 19, z))
    tail.add(Box("tail_tuft", (2, 5, 3))).at((x - 1, y - 19 - 5, z))

    for animate in (walk, run, breathe, sway, gestures, graze, browse, warn, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail,
# trunk segments) it swings the lower end forward, and -x curls it back under the head towards
# the mouth. +y on ear_right and its fan turns the back edge out from the shoulder (spreads it); +z lifts
# the right side.
_SPREAD = Pose(ear_right=rot(0, 36, 0), ear_fan_right=rot(0, 22, 0))
_CLEAR = Pose(ear_right=rot(0, 12, 0))
EARS_CLEAR = _CLEAR | _CLEAR.mirrored()      # a little out: with the head low the lobes would go into the chest
EARS_SPREAD = _SPREAD | _SPREAD.mirrored()
# Graze: the trunk's tip goes to the grass, curls round a tuft, pulls, and the trunk curls back
# under the head to the mouth.
REACH = Pose(head=rot(-5), trunk_1=rot(8), trunk_2=rot(6), trunk_3=rot(6), trunk_4=rot(4))
GRIP = REACH | Pose(trunk_3=rot(18), trunk_4=rot(45))
PULL = GRIP | Pose(head=rot(1), trunk_1=rot(-6))
# A tight U: down from the face, back under the head, up into the mouth (trunk_3 and the tip point
# up; the root swung 12 forward so the U stays in front of the chest, the tip just under the lip).
TO_MOUTH = Pose(trunk_1=rot(12), trunk_2=rot(-82), trunk_3=rot(-95), trunk_4=rot(-20))
# On the way to the mouth and back the trunk passes through this, swung forward: going straight,
# the curling tip sweeps through the chest.
SWING = Pose(trunk_1=rot(25), trunk_2=rot(-45), trunk_3=rot(-45), trunk_4=rot(-10))
# Browse: head up, the trunk reaches up into the branches, curls round them, pulls them down and
# brings them to the mouth.
UP_REACH = Pose(head=rot(14), trunk_1=rot(70), trunk_2=rot(45), trunk_3=rot(30), trunk_4=rot(-4))
STRIP = UP_REACH | Pose(trunk_3=rot(45), trunk_4=rot(50))
PULL_DOWN = Pose(head=rot(8), trunk_1=rot(40), trunk_2=rot(35), trunk_3=rot(55), trunk_4=rot(45))
# The mock charge: head up, ears spread wide, the trunk raised; the attack's hook with the trunk
# curled out of the way.
THREAT = Pose(head=rot(12), trunk_1=rot(35), trunk_2=rot(30), trunk_3=rot(25), trunk_4=rot(10)) | EARS_SPREAD
TUCK = Pose(head=rot(-4), trunk_1=rot(25), trunk_2=rot(-45), trunk_3=rot(-45), trunk_4=rot(-10))   # the way there
HOOK_DOWN = Pose(head=rot(-18), trunk_1=rot(18), trunk_2=rot(-72), trunk_3=rot(-85), trunk_4=rot(-20)) | EARS_CLEAR
HOOK_UP = Pose(head=rot(16), trunk_1=rot(8), trunk_2=rot(-80), trunk_3=rot(-90), trunk_4=rot(-20))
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
LYING = Pose(body=pos(0, -BELLY, 0), front_leg_right=FORE, front_leg_left=FORE, hind_leg_right=HAUNCH, hind_leg_left=HAUNCH.mirrored(),
             head=rot(20), trunk_1=rot(14), trunk_2=rot(20), trunk_3=rot(28), tail=rot(-6)) | EARS_CLEAR
# Asleep: the head sunk until the tusks nearly touch the ground, the trunk stretched out on it.
ASLEEP = LYING | Pose(head=rot(17), trunk_1=rot(8), trunk_2=rot(27), trunk_3=rot(34), trunk_4=rot(-14))
SIT, RISE = 20, 4.9                                             # sitting tips the rump's end down by RISE
SEAT = folded(82, LAID + RISE, out=3, lean=SIT)
PROP = folded(0, LAID + RISE + (LEG_Z["hind"] - LEG_Z["front"]) * np.sin(np.radians(SIT)), lean=SIT)
SITTING = Pose(body=rot(SIT, about=HIND_HIPS) + pos(0, RISE - BELLY, 0), front_leg_right=PROP, front_leg_left=PROP,
               hind_leg_right=SEAT, hind_leg_left=SEAT.mirrored(), head=rot(-10), tail=rot(-40)) | EARS_CLEAR
POSES = {"swing": SWING, "sitting": SITTING, "lying": LYING, "asleep": ASLEEP, "reach": REACH, "grip": GRIP, "pull": PULL, "to_mouth": TO_MOUTH, "up_reach": UP_REACH,
         "strip": STRIP, "pull_down": PULL_DOWN, "threat": THREAT, "tuck": TUCK, "hook_down": HOOK_DOWN, "hook_up": HOOK_UP}

TRUNK_PARTS = ("trunk_1", "trunk_2", "trunk_3", "trunk_4")
EARS = ("ear_right", "ear_left", "ear_fan_right", "ear_fan_left")
# The trunk's segments follow the head late, the tip latest.
TRUNK_LAG = {"trunk_2": 0.05, "trunk_3": 0.1, "trunk_4": 0.15}
LATE = {**TRUNK_LAG, "ear_right": 0.1, "ear_left": 0.12, "ear_fan_right": 0.18, "ear_fan_left": 0.2, "tail": 0.15}


# Lateral sequence, a long stance (behaviour.md, Gait); every gait begins with the left hind foot.
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}
# The fast amble: the same order, the stance under half the cycle, never all feet off the ground.
AMBLE = {"hind_left": (0.0, 0.45), "fore_left": (0.18, 0.45), "hind_right": (0.5, 0.45), "fore_right": (0.68, 0.45)}
WALK = 1.06       # s per cycle: the stride of 1.59 blocks at 1.5 blocks per second
RUN, RUN_SWING = 0.63, 24   # s per cycle, degrees of leg swing: 3.3 blocks at the plan's 5.2 blocks per second (#253)


def swinging(anim, cycle, amount, phase):
    """The trunk swings once a stride like a pendulum, each segment later and further than the one above."""
    for i, part in enumerate(TRUNK_PARTS):
        curve(anim, part, "rotation", x=wave(amount * (0.5 + 0.4 * i), cycle, phase - 0.06 * i),
              z=wave(amount * 0.6 * (0.5 + 0.4 * i), cycle, phase - 0.25 - 0.06 * i))


def ears(write, front, fan):
    """Both ears alike: the front plates and the fans turned outward by the given functions of time.
    `write` is called with the part's name and its y rotation."""
    for side, sign in (("right", 1), ("left", -1)):
        write(f"ear_{side}", sign * front)
        write(f"ear_fan_{side}", sign * fan)


def walk(mob):
    """Slow and heavy: the body rolls over the planted legs, the head nods a little once a
    stride, the trunk swings like a pendulum, ears and tail follow late."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, GAIT, swing=18, body=gait.body_motion(roll=1.5, pitch=0.6, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.5, WALK, -0.1))
    swinging(anim, WALK, 4, -0.2)
    curve(anim, "tail", "rotation", x=-4, z=wave(7, WALK, -0.2))
    ears(lambda part, y: curve(anim, part, "rotation", y=y), 2 + wave(2, WALK, -0.3), wave(4, WALK, -0.4))


def run(mob):
    """The fast amble, for fleeing, chasing and the rush after a warning: head up, ears out, the
    trunk swinging hard, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, AMBLE, swing=RUN_SWING, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=6 + wave(1, RUN, -0.1))
    swinging(anim, RUN, 6, -0.15)
    curve(anim, "tail", "rotation", x=-35, z=wave(8, RUN, -0.2))
    ears(lambda part, y: curve(anim, part, "rotation", y=y), 10 + wave(3, RUN, -0.3), 8 + wave(5, RUN, -0.4))


def breathe(mob):
    """Slow and deep: the barrel widens and settles, one breath in 4 s."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 4.0), y=1.003 + wave(0.003, 4.0))


def sway(mob):
    """At ease: the heavy head drifts a little to each side and nods; the trunk is never quite
    still, its tip swinging and curling slowly."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(5, 8.0))
    curve(anim, "trunk_1", "rotation", x=wave(2, 8.0, 0.05), z=wave(2, 8.0, -0.05))
    curve(anim, "trunk_3", "rotation", x=wave(4, 8.0, -0.05), z=wave(4, 8.0, -0.1))
    curve(anim, "trunk_4", "rotation", x=wave(9, 8.0, -0.1))


def gestures(mob):
    """Short one-shots, from rest to rest, that the game plays at random on top of anything."""
    anim = mob.animation("ear_flap", 1.0, "once")
    ears(lambda part, y: curve(anim, part, "rotation", y=y),
         twitch(0.05, 28, length=0.8), twitch(0.12, 34, length=0.8))
    anim = mob.animation("tail_swish", 1.0, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.9))


def graze(mob):
    """The trunk's tip down to the grass (the way in); it curls round a tuft, pulls, and the trunk
    curls back under the head to the mouth, then reaches down again (the loop: one mouthful);
    back to rest. Head and trunk only, so it plays over the walk."""
    anim = mob.animation("graze", 5.2, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.8, REACH, ease="in_out", lag=TRUNK_LAG)
    t.hold(until=1.0, lag={})
    t.at(1.4, GRIP, ease="in_out").at(1.8, PULL, ease="in")
    t.at(2.15, SWING, ease="in", lag={}).at(2.5, TO_MOUTH, ease="out", lag={})
    t.hold(until=3.1, lag={})
    t.at(3.45, SWING, ease="in", lag={}).at(3.9, REACH, ease="out", lag={})
    t.hold(until=4.1, lag={})
    t.at(5.0, REST, ease="in_out", lag=TRUNK_LAG)
    t.add("head", "rotation", x=between(wave(1.5, 0.6), 2.5, 3.1, fade=0.1))      # it chews once
    t.write()


def browse(mob):
    """Head up, the trunk reaches into the branches (the way in); it curls round them, pulls down,
    brings them to the mouth and reaches up again (the loop: one mouthful); back to rest."""
    anim = mob.animation("browse", 6.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.0, UP_REACH, ease="in_out", lag=TRUNK_LAG)
    t.hold(until=1.2, lag={})
    t.at(1.6, STRIP, ease="in_out").at(2.2, PULL_DOWN, ease="in")
    t.at(2.55, SWING, ease="in", lag={}).at(2.9, TO_MOUTH, ease="out", lag={})
    t.hold(until=3.5, lag={})
    t.at(3.9, SWING, ease="in", lag={}).at(4.5, UP_REACH, ease="out", lag={})
    t.hold(until=4.7, lag={})
    t.at(5.8, REST, ease="in_out", lag=TRUNK_LAG)
    t.add("head", "rotation", x=between(wave(1.5, 0.6), 2.9, 3.5, fade=0.1))
    t.write()


def warn(mob):
    """The mock charge: head up, ears spread wide, trunk raised (the way in); the head shakes and
    the ears flap forward (the loop: one shake, 0.9 to 2.1 s); back to rest. The rush is the run, the hit the attack."""
    anim = mob.animation("warn", 3.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, THREAT, ease="overshoot", amount=0.08, lag=LATE)
    t.hold(until=0.9, lag={})
    t.hold(until=2.1)
    t.at(2.75, REST, ease="in_out", lag=LATE)
    shake = (0.75, 2.25)
    t.add("head", "rotation", y=between(wave(9, 1.2, -0.75), *shake, fade=0.15))
    ears(lambda part, y: t.add(part, "rotation", y=between(y, *shake, fade=0.15)),
         wave(6, 1.2, -0.85), wave(9, 1.2, -0.95))
    t.write()


# Fast, rough motion needs no half-degree fit.
LOOSE = {"rotation": 1.5, "position": 0.12}
# Loop sections must close within check's 0.2 degree and 0.02 texel.
CLOSE = {"rotation": 0.15, "position": 0.01}


def attack(mob):
    """The tusk hook: the head drops under the target and hooks up hard, the trunk curled back out
    of the way. Head, trunk and ears only, so it plays over standing and the run."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.12, TUCK, ease="in", lag={}).at(0.3, HOOK_DOWN, ease="out", lag={})
    t.at(0.55, HOOK_UP, ease="overshoot", amount=0.1)                # the hit lands here
    t.hold(until=0.7, lag={})
    t.at(1.0, TUCK, ease="in", lag={}).at(1.3, REST, ease="out", lag={})
    t.write()


ASLEEP_AT, WAKING_AT = 3.3, 11.3      # the loop section: two breaths of 4 s, once everything lies
SLEEP_PARTS = ("body", "head", "tail", *TRUNK_PARTS, *EARS,
               "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def sleep(mob):
    """Hind end down first, then onto the belly, the trunk stretched out on the ground (the way in);
    asleep with slow breathing, an ear twitch and the trunk tip stirring (the loop); then unhurried:
    the head lifts, it gets up front first (the hurry stretch) and shakes its head, the ears flapping."""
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
              x=lambda s, out=out: out * (step(s, 0, 1.0, 3) + step(s, WAKING_AT + 2.6, WAKING_AT + 4.3, 2)))
    t.add("trunk_4", "rotation", x=between(wave(6, 8.0, -(ASLEEP_AT + 0.5) / 8), ASLEEP_AT - 0.5, WAKING_AT + 0.5, fade=0.5))
    shake = (WAKING_AT + 4.8, WAKING_AT + 6.1)
    for part, amount, delay in (("head", 9, 0.0), ("trunk_2", 14, 0.1)):
        t.add(part, "rotation", y=between(wave(amount, 0.45, -(WAKING_AT + delay) / 0.45), *shake, fade=0.3))
    # The ears flap outward only: turned inward they would go into the chest.
    beat = -(WAKING_AT + 0.08) / 0.45
    ears(lambda part, y: t.add(part, "rotation", y=between(y, *shake, fade=0.3)),
         8 + wave(8, 0.45, beat - 0.25), 10 + wave(10, 0.45, beat - 0.4))
    t.write()
