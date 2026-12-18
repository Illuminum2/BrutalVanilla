"""The African bush elephant: the main model, an adult bull.

Size: card 5.5 x 3.3 x 2 blocks -> about 88 long, 53 high, 32 wide texels. A bull stands about
3.20 m at the shoulder (Wikipedia, African bush elephant: 90 % of bulls 3.04-3.36 m): 51-52
texels. The white rhinoceros (1.7 m real) is 27 texels high here, so the elephant at 52 is at
life size beside it, as the rhino is.

Approach: blocky, as the style guide asks. The body is three whole boxes (chest, lower rump,
hanging belly), the legs plain pillars, the head one large box; the skin folds, toenails, eye
and ear veins are painted. Boxes go where the animal reads from far: the trunk (a chain of four
segments, so it curls), the tusks (two boxes each, the tip turned forward), the huge ears.

Part list (texels, w x h x l):
  body                    chest 26x28x26, rump 26x25x28 (the saddle: 3 lower), belly 22x4x32
    head                  skull 18x20x16, its back 2 into the chest (HEAD)
      trunk_1             8x10x6 at the lower face, hanging
        trunk_2           6x10x4
          trunk_3         4x9x4
            trunk_4       4x5x4, the tip, curled a little forward at rest
      tusk_right/left     4x12x4 down and forward from beside the trunk's root (TUSK)
        tusk_tip_right/left   2x9x2, turned on to point forward and a little down
      ear_right/left      upper 1x14x18 and lower lobe 1x10x9, hanging back from the head's
                          back corner flat over the shoulder, the lobe at the front edge
    front_leg_right/left  a pillar 10x30x10, its top 6 inside the chest
    hind_leg_right/left   a pillar 10x30x10, its top 6 inside the rump
    tail                  2x16x2 and a tuft plane 0x5x3
  22 boxes (bison 23, white rhinoceros 25).

Proportion sheet (body 54 long, z -26..28):
  height 52 at the shoulder, 49 at the rump; body 28 deep at the chest (y 24..52), 32 with
  the belly; legs 24 showing under the chest = 0.46 of the shoulder height (a bull's legs are
  long: about half its height)
  head 16 long = 0.30 of the body (vanilla cow 0.33), 18 wide = 0.69 of the body's 26
  trunk 31 from the lower face to a texel above the ground; tusks reach 17 beyond the face
  ears 24 high x 18 long (real: up to 2 x 1.5 m), the widest part of the mob at about 34
  legs 10 x 10 (white rhinoceros 7 x 8 on a body 18 wide: the same share of the width)

Signature features: the trunk, the huge ears, the tusks; then the pillar legs and the size.

Face (the front of the skull, x -9..9 left to right on the page as seen from the front,
y 50 at the top). T trunk_1 (1 texel proud of the face), K tusk roots below the skull:
  . . . . . . . . . . . . . . . . . .   y 46..49  the domed forehead
  . . . . . . . . . . . . . . . . . .   y 36..45  the brow; the eyes are on the sides
  . . . . . . . . . . . . . . . . . .   y 32..35
  . . . . . T T T T T T T T . . . . .   y 30..31  the trunk's root (x -4..4)
          K K K K T T T T T T T T K K K K       y 26..29  below the skull: tusks (x -9..-5, 5..9)
Side: the eye 2x2 on the skull's side at z -38..-36, y 40..41, a texel above the trunk's
root line seen from the side; the ear's front edge 11 texels behind it.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 26, 24, 52, -26, 0),
    ("rump", 26, 24, 49, 0, 28),        # 3 lower than the shoulder: the saddle back
    ("belly", 22, 20, 24, -14, 18),     # the barrel hanging between the legs
)

NECK = (0, 42, -26)                     # the head's pivot, at the chest's front
SKULL = (18, 30, 50, -40, -24)          # width, y bottom, y top, z front, z back

# The trunk, top to tip: (width, height, depth), each hanging from the one above, centred on
# x = 0 and z = TRUNK_Z; each overlaps the one above by a texel. TRUNK_CURL: rest rotations.
TRUNK_TOP = 32
TRUNK_Z = -39
TRUNK = ((8, 10, 6), (6, 10, 4), (4, 9, 4), (4, 5, 4))
TRUNK_CURL = (0, 0, 4, 14)

# A tusk: its root at the side of the trunk's root, a base box hanging down and turned forward,
# and a thinner tip turned on further. Measures as names, for the forms (female: thinner and
# shorter; old: longer and heavier).
TUSK = {
    "root": (7, 30, -38),     # x, y, z of the pivot
    "base": (4, 12, 4),       # w x h x l
    "tip": (2, 9, 2),
    "angle": 25,              # the base's turn forward from hanging straight down
    "tip_angle": 45,          # the tip's further turn: 70 in all, forward and a little down
    "splay": 6,               # outward
}

# The forms (layout.md, forms and coats): the cow's tusks thin and short; the old bull's long and
# heavy, nearly to the ground; the calf without tusks, with a larger head and a short trunk. The
# body, legs and ears stay the adult's, so every pose and the walk fit all four.
FEMALE_TUSK = TUSK | {"base": (2, 10, 2), "tip": (2, 7, 2), "angle": 20, "tip_angle": 40, "splay": 8}
OLD_TUSK = TUSK | {"base": (4, 15, 4), "tip": (4, 12, 4), "angle": 22, "tip_angle": 40, "splay": 5}
FORMS = {
    None: {"skull": SKULL, "trunk_top": TRUNK_TOP, "trunk_z": TRUNK_Z, "trunk": TRUNK, "tusk": TUSK},
    "female": {"skull": SKULL, "trunk_top": TRUNK_TOP, "trunk_z": TRUNK_Z, "trunk": TRUNK, "tusk": FEMALE_TUSK},
    "old": {"skull": SKULL, "trunk_top": TRUNK_TOP, "trunk_z": TRUNK_Z, "trunk": TRUNK, "tusk": OLD_TUSK},
    "young": {"skull": (20, 28, 50, -42, -24), "trunk_top": 30, "trunk_z": -41,
              "trunk": ((8, 8, 6), (6, 7, 4), (4, 6, 4), (4, 4, 4)), "tusk": None},
}

# An ear: pivot at the head's back corner; boxes hang back from it over the shoulder.
EAR_PIVOT = (12, 51, -27)     # a texel inside the chest's side at the root
EAR_UPPER = (1, 14, 18)
EAR_LOBE = (1, 10, 9)
EAR_OUT = 8                   # the back edge turned out from the shoulder, degrees

LEG = (10, 30, 10)            # w x h x l, a plain pillar
LEG_X = 7                     # the legs' axis, 1 texel in from the body's side at its outer face
LEG_PIVOT_Y = 28
LEG_Z = {"front": -16, "hind": 16}

TAIL_PIVOT = (0, 45, 27)    # a texel into the rump


def leg(end):
    """The right leg: a pillar from the ground into the body, pivot at the shoulder or hip."""
    z = LEG_Z[end]
    w, h, l = LEG
    part = Part(f"{end}_leg_right", pivot=(LEG_X, LEG_PIVOT_Y, z))
    part.add(Box(f"{end}_leg_right", LEG)).at((LEG_X - w // 2, 0, z - l // 2))
    return part


def trunk(head, m):
    """The trunk: four segments, each a part hanging from the one above."""
    parent, top, tz = head, m["trunk_top"], m["trunk_z"]
    for i, ((w, h, d), curl) in enumerate(zip(m["trunk"], TRUNK_CURL)):
        part = parent.add(Part(f"trunk_{i + 1}", pivot=(0, top, tz), rotation=(curl, 0, 0)))
        overlap = 0 if i == 0 else 1
        part.add(Box(f"trunk_{i + 1}", (w, h, d))).at((-w // 2, top - h + overlap, tz - d // 2))
        parent, top = part, top - h + overlap


def tusk(head, tusk_measures):
    """The right tusk: a base hanging down from the root, turned forward, and its tip."""
    x, y, z = tusk_measures["root"]
    bw, bh, bl = tusk_measures["base"]
    tw, th, tl = tusk_measures["tip"]
    part = head.add(Part("tusk_right", pivot=(x, y, z), rotation=(tusk_measures["angle"], 0, tusk_measures["splay"])))
    part.add(Box("tusk_right", (bw, bh, bl))).at((x - bw // 2, y - bh, z - bl // 2))
    end = y - bh
    tip = part.add(Part("tusk_tip_right", pivot=(x, end, z), rotation=(tusk_measures["tip_angle"], 0, 0)))
    tip.add(Box("tusk_tip_right", (tw, th, tl))).at((x - tw // 2, end - th + 1, z - tl // 2))
    return part


def ear(head):
    """The right ear: the broad upper part and the lobe below its front edge, hanging back."""
    x, y, z = EAR_PIVOT
    part = head.add(Part("ear_right", pivot=(x, y, z), rotation=(0, EAR_OUT, 0)))
    w, h, l = EAR_UPPER
    part.add(Box("ear_upper_right", EAR_UPPER)).at((x, y - h, z))
    lw, lh, ll = EAR_LOBE
    part.add(Box("ear_lobe_right", EAR_LOBE)).at((x, y - h - lh, z))
    return part


def build(form=None):
    mob = Model("african_bush_elephant")

    body = mob.add(Part("body", pivot=(0, 36, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    m = FORMS[form]
    head = body.add(Part("head", pivot=NECK))
    w, y0, y1, z0, z1 = m["skull"]
    head.add(Box("skull", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    trunk(head, m)
    if m["tusk"]:
        head.add(mirror(tusk(head, m["tusk"])))
    head.add(mirror(ear(head)))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=TAIL_PIVOT, rotation=(-8, 0, 0)))
    x, y, z = TAIL_PIVOT
    tail.add(Box("tail", (2, 16, 2))).at((x - 1, y - 16, z))
    tail.add(Box("tail_tuft", (0, 5, 3))).at((x, y - 16 - 4, z))

    for animate in (walk, run, breathe, sway, gestures, graze, browse, warn, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail,
# trunk segments) it swings the lower end forward, and -x curls it back under the head towards
# the mouth. +y on ear_right turns its back edge out from the shoulder (spreads it); +z lifts
# the right side.
_SPREAD = Pose(ear_right=rot(0, 65, 0))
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
HOOK_DOWN = Pose(head=rot(-18), trunk_1=rot(-5), trunk_2=rot(-20), trunk_3=rot(-20))
HOOK_UP = Pose(head=rot(16), trunk_1=rot(-25), trunk_2=rot(-40), trunk_3=rot(-35))
# Lying down (behaviour.md: hind end first, then onto the chest, then over onto the left side) and
# getting up the same way back, front first. The order is from memory, unsure.
FRONT_HIPS = (0, 28, -16)       # the front legs' pivots: the body tips back about them
LEFT_EDGE = (-13, 24, 0)        # the lower left edge of chest and rump: it rolls over it
# Sitting: the rump on the ground, the hind legs stretched back (one box cannot fold a knee).
SITTING = Pose(body=rot(28, about=FRONT_HIPS), front_leg_right=rot(-28), front_leg_left=rot(-28),
               hind_leg_right=rot(-102), hind_leg_left=rot(-102), head=rot(-15), tail=rot(-30))
# On the chest: the forelegs folded back under it, the hind legs stretched back.
LYING = Pose(body=pos(0, -19, 0), front_leg_right=rot(-84), front_leg_left=rot(-84),
             hind_leg_right=rot(-82), hind_leg_left=rot(-82), head=rot(16),   # the head up, the tusks clear of the ground
             trunk_1=rot(30), trunk_2=rot(30), trunk_3=rot(30), tail=rot(-20))
ROLLING = LYING | Pose(body=rot(0, 0, 45, about=LEFT_EDGE) + pos(0, -21, 0),
                       front_leg_right=rot(-35), hind_leg_right=rot(-40))
# On the left side: the legs out from the belly, the upper ones resting a little lower; the trunk
# lies on the ground, its tip curled.
SIDE = Pose(body=rot(0, 0, 88, about=LEFT_EDGE) + pos(0, -24, 0),
            front_leg_right=rot(12, 0, -6), hind_leg_right=rot(-12, 0, -6),
            front_leg_left=rot(10, 0, 3), hind_leg_left=rot(-10, 0, 3),
            trunk_1=rot(0, 0, -10), trunk_2=rot(8, 0, -12), trunk_3=rot(25, 0, 0),
            tail=rot(-10, 0, -30))
POSES = {"swing": SWING, "sitting": SITTING, "lying": LYING, "rolling": ROLLING, "side": SIDE, "reach": REACH, "grip": GRIP, "pull": PULL, "to_mouth": TO_MOUTH, "up_reach": UP_REACH,
         "strip": STRIP, "pull_down": PULL_DOWN, "threat": THREAT, "hook_down": HOOK_DOWN, "hook_up": HOOK_UP}

TRUNK_PARTS = ("trunk_1", "trunk_2", "trunk_3", "trunk_4")
EARS = ("ear_right", "ear_left")
# The trunk's segments follow the head late, the tip latest.
TRUNK_LAG = {"trunk_2": 0.05, "trunk_3": 0.1, "trunk_4": 0.15}
LATE = {**TRUNK_LAG, "ear_right": 0.1, "ear_left": 0.12, "tail": 0.15}


# Lateral sequence, a long stance (behaviour.md, Gait); every gait begins with the left hind foot.
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}
# The fast amble: the same order, the stance under half the cycle, never all feet off the ground.
AMBLE = {"hind_left": (0.0, 0.45), "fore_left": (0.18, 0.45), "hind_right": (0.5, 0.45), "fore_right": (0.68, 0.45)}
WALK = 1.06       # s per cycle: the stride of 1.59 blocks at 1.5 blocks per second
RUN, RUN_SWING = 0.63, 24   # s per cycle, degrees of leg swing: 3.3 blocks at the plan's 5.2 blocks per second (#253)


def swinging(anim, period, amount, phase):
    """The trunk swings like a pendulum, each segment later and further than the one above."""
    for i, part in enumerate(TRUNK_PARTS):
        curve(anim, part, "rotation", x=wave(amount * (0.5 + 0.4 * i), period, phase - 0.06 * i),
              z=wave(amount * 0.6 * (0.5 + 0.4 * i), 2 * period, phase - 0.06 * i))


def walk(mob):
    """Slow and heavy: the body rolls over the planted legs, the head nods a little after each
    front footfall, the trunk swings like a pendulum, ears and tail follow late."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, GAIT, swing=18, body=gait.body_motion(roll=1.5, pitch=0.6, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.5, WALK / 2, -0.1))
    swinging(anim, WALK / 2, 4, -0.2)
    curve(anim, "tail", "rotation", z=wave(7, WALK, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (2 + wave(3, WALK / 2, -0.3)))


def run(mob):
    """The fast amble, for fleeing, chasing and the rush after a warning: head up, ears out, the
    trunk swinging hard, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, AMBLE, swing=RUN_SWING, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=6 + wave(2, RUN / 2, -0.1))
    swinging(anim, RUN / 2, 7, -0.15)
    curve(anim, "tail", "rotation", x=-35 + wave(6, RUN / 2, -0.2), z=wave(8, RUN, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (25 + wave(6, RUN / 2, -0.3)))


def breathe(mob):
    """Slow and deep: the barrel widens and settles, one breath in 4 s."""
    anim = mob.animation("breathe", 8.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 4.0), y=1.003 + wave(0.003, 4.0))


def sway(mob):
    """At ease: the heavy head drifts a little to each side and nods; the trunk is never quite
    still, its tip swinging and curling slowly."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))
    curve(anim, "trunk_1", "rotation", x=wave(2, 4.0, 0.05), z=wave(2, 8.0, -0.05))
    curve(anim, "trunk_3", "rotation", x=wave(4, 4.0, -0.05), z=wave(4, 8.0, -0.1))
    curve(anim, "trunk_4", "rotation", x=wave(8, 2.0, -0.1) + wave(4, 8.0, 0.2))


def gestures(mob):
    """Short one-shots, from rest to rest, that the game plays at random on top of anything."""
    anim = mob.animation("ear_flap", 1.6, "once")
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (twitch(0.05, 45, length=0.75) + twitch(0.85, 30, length=0.7)))
    anim = mob.animation("tail_swish", 1.5, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.7) + twitch(0.85, -18, length=0.6))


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
    t.add("head", "rotation", x=between(wave(1.2, 0.3), 2.5, 3.1, fade=0.1))      # chewing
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
    t.add("head", "rotation", x=between(wave(1.2, 0.3), 2.9, 3.5, fade=0.1))
    t.write()


def warn(mob):
    """The mock charge: head up, ears spread wide, trunk raised (the way in); the head shakes and
    the ears flap forward, twice (the loop); back to rest. The rush is the run, the hit the attack."""
    anim = mob.animation("warn", 4.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, THREAT, ease="overshoot", amount=0.08, lag=LATE)
    t.hold(until=0.9, lag={})
    t.hold(until=3.1)
    t.at(3.8, REST, ease="in_out", lag=LATE)
    shake = (0.9, 3.1)
    t.add("head", "rotation", y=between(wave(9, 0.55), *shake, fade=0.15), x=between(wave(3, 1.1, 0.25), *shake, fade=0.15))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        t.add(ear, "rotation", y=between(sign * wave(10, 0.55, -0.1), *shake, fade=0.15))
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
    t.at(0, REST).at(0.3, HOOK_DOWN, ease="out", lag=TRUNK_LAG)
    t.at(0.55, HOOK_UP, ease="overshoot", amount=0.1)                # the hit lands here
    t.hold(until=0.7, lag={})
    t.at(1.25, REST, ease="in_out", lag=LATE)
    t.write()


ASLEEP_AT, WAKING_AT = 4.6, 12.6      # the loop section: two breaths of 4 s, once everything lies
SLEEP_PARTS = ("body", "head", "tail", *TRUNK_PARTS, *EARS,
               "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def sleep(mob):
    """Hind end down first, onto the chest, over onto the left side, legs out (the way in);
    asleep with slow breathing, an ear twitch and the trunk tip curling (the loop); then
    unhurried: the head lifts, it rolls onto the chest and gets up front first (the hurry
    stretch), and shakes its head, the ears flapping."""
    anim = mob.animation("sleep", WAKING_AT + 7.2, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.6, SITTING, ease="in_out", lag=LATE)
    t.at(2.8, LYING, ease="in", lag=LATE)
    t.at(3.4, ROLLING, ease="in", lag=LATE)
    t.at(4.2, SIDE, ease="out", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 0.8, SIDE | Pose(head=rot(0, 0, -4)), ease="in_out")
    t.at(WAKING_AT + 1.6, ROLLING, ease="in", lag=LATE)
    t.at(WAKING_AT + 2.4, LYING, ease="out", lag=LATE)
    t.at(WAKING_AT + 4.0, SITTING, ease="in_out", lag=LATE)
    t.at(WAKING_AT + 5.6, REST, ease="out", lag=LATE)
    t.hold(until=WAKING_AT + 7.2, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 4), 0)

    t.add("body", "position", x=lambda s: 0.12 * breath(s))
    t.add("ear_right", "rotation", y=twitch(ASLEEP_AT + 5.0, 12))
    t.add("trunk_4", "rotation", x=between(wave(10, 4.0), ASLEEP_AT, WAKING_AT, fade=0.5))
    shake = (WAKING_AT + 5.8, WAKING_AT + 6.9)
    for part, amount, delay in (("head", 9, 0.0), ("trunk_2", 14, 0.1)):
        t.add(part, "rotation", y=between(wave(amount, 0.3, -(WAKING_AT + delay) / 0.3), *shake, fade=0.3))
    # The ears flap outward only: turned inward they would go into the chest.
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        t.add(ear, "rotation", y=between(sign * (12 + wave(12, 0.3, -(WAKING_AT + 0.08) / 0.3 - 0.25)), *shake, fade=0.3))
    t.write()
