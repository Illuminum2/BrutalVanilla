"""The woolly mammoth: the main model, an adult cow, who leads the herd.

Starts from the African bush elephant's build (branch mob/african_bush_elephant): the same trunk
chain, pillar legs and pivots, so the two read as relatives and share their clips.

Size: 3.4 blocks (54 texels) at the hump, as the card, by the contributor's choice (note #3).
That is a large bull's height (cows stood 2.6-2.9 m, bulls 2.7-3.4 m, Wikipedia, Woolly mammoth);
at the elephant bull's scale (3.2 m = 52 texels) a cow would be 47. The bull form is the game's
scale on top.

Approach: blocky. The body is the elephant's chest and rump with the back as one box tipped down
from the hump to the hips, and the long hair under the belly as one hanging box (the skirt). The
legs are plain pillars, shorter than the elephant's; the head a skull with a dome box on top.
Boxes go where the mammoth reads from far: the domed head, the hump and sloping back, the tusks
curving out and in (three boxes each), the trunk (four segments); the ears are small.

Part list (texels, w x h x l):
  body                    chest 28x28x27, back 26x8x40 from the hump (54, 5 above the chest,
                          behind the neck's dip) tipped 15 deg down, rump 28x23x28 (hips 44)
    skirt                 30x8x44, the hair hanging under the belly to the knees
    head                  skull 20x21x18, dome 16x3x14 on top (HEAD)
      trunk_1..trunk_4    8x10x6, 6x10x5, 4x9x5, 4x7x5, hanging, the tip curled forward
      tusk_right/left     base 4x14x4 down, forward and out (TUSK)
        tusk_mid_*        3x14x3 turned forward
          tusk_tip_*      3x11x3 turned up and in
      ear_right/left      1x8x6, small, flat against the skull's side
    front_leg_right/left  pillars 12x25x12, the top 4 inside the body
    hind_leg_right/left   pillars 12x25x12
    tail                  2x9x2 and a tuft plane 0x5x3
  24 boxes (elephant 22, bison 23, white rhinoceros 25).

Proportion sheet (body 53 long, z -25..28):
  height 54 at the hump and at the dome, the neck's dip 49 between, 44 at the hips; chest 28
  deep (y 21..49)
  legs 21 showing under the body = 0.39 of the height (elephant 0.46: the mammoth was shorter
  in the leg); the skirt hangs to y 14
  head 18 long = 0.34 of the body (elephant 0.30), 20 wide = 0.71 of the body's 28
  trunk 33 from the lower face to 3 above the ground; the tusks reach 25 beyond the face
  legs 12 x 12 (elephant 10 x 10 on a body 26 wide)

Signature features: the domed head over the hump and sloping back, the curved tusks, the shag.

Face (the front of the skull, x -10..10, y 54 at the top of the dome). T trunk_1, K tusk roots:
  . . . . . . . . . . . . . . . .       y 51..53  the dome, 16 wide
  . . . . . . . . . . . . . . . . . . . .   y 38..50  the brow; the eyes are on the sides
  . . . . . . T T T T T T T T . . . . . .   y 33..37  the trunk's root (x -4..4)
  . . . . K K K K . . . . . . K K K K . .   y 30..33  the tusks' roots (x -9..-5, 5..9)
Side: the eye 2x2 on the skull's side at z -38..-37, y 43..44; the ear 3 texels behind it.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 28, 21, 49, -25, 2),
    ("rump", 28, 21, 44, 0, 28),
)
BACK = {"pivot": (0, 54, -14), "size": (26, 8, 40), "slope": 15}   # the hump, tipped rear-down
SKIRT = (30, 14, 22, -22, 22)       # width, y bottom, y top, z front, z back

NECK = (0, 44, -25)                 # the head's pivot, at the chest's front
SKULL = (20, 30, 51, -41, -23)      # width, y bottom, y top, z front, z back
DOME = (16, 51, 54, -39, -25)

TRUNK_TOP = 36
TRUNK_Z = -41
TRUNK = ((8, 10, 6), (6, 10, 5), (4, 9, 5), (4, 7, 5))
TRUNK_CURL = (0, 0, 4, 14)

# A tusk: down from the root, then forward, then up and in. Measures as names, for the forms.
TUSK = {
    "root": (7, 33, -39),           # x, y, z of the pivot
    "base": (4, 14, 4), "angle": 30, "splay": 18,
    "mid": (3, 14, 3), "mid_angle": 55,
    "tip": (3, 11, 3), "tip_angle": 60, "tip_in": -40,
}

# The forms (layout.md, forms and coats). The body and legs stay the cow's, so every pose and the
# walk fit all four; the game scales them (the bull a quarter larger, the calf much smaller).
# male: a higher hump, much longer, heavier tusks curving round until they cross.
# old: worn tusks, the left one broken off short after its middle.
# young: no tusks, a larger head, a short trunk, hardly any hump yet.
MALE_TUSK = TUSK | {"base": (5, 16, 5), "mid": (4, 18, 4), "tip": (3, 15, 3), "splay": 20, "tip_in": -58}
WORN_TUSK = TUSK | {"tip": (3, 7, 3)}
BROKEN_TUSK = TUSK | {"mid": (3, 8, 3), "tip": None}
FORMS = {
    None: {"back": BACK, "skull": SKULL, "dome": DOME, "trunk_top": TRUNK_TOP, "trunk_z": TRUNK_Z,
           "trunk": TRUNK, "tusks": (TUSK, TUSK)},
}
FORMS["male"] = FORMS[None] | {"back": BACK | {"pivot": (0, 57, -14), "slope": 19}, "tusks": (MALE_TUSK, MALE_TUSK)}
FORMS["old"] = FORMS[None] | {"tusks": (WORN_TUSK, BROKEN_TUSK)}
FORMS["young"] = FORMS[None] | {"back": BACK | {"pivot": (0, 51, -14), "slope": 10},
                                "skull": (24, 28, 52, -45, -23), "dome": (18, 52, 55, -43, -25),
                                "trunk_top": 34, "trunk_z": -45,
                                "trunk": ((8, 8, 6), (6, 7, 5), (4, 6, 5), (4, 5, 5)), "tusks": None}

EAR_PIVOT = (10, 48, -34)
EAR = (1, 8, 6)

LEG = (12, 25, 12)
LEG_X = 7
LEG_PIVOT_Y = 25
LEG_Z = {"front": -14, "hind": 15}

TAIL_PIVOT = (0, 40, 27)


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


def tusk(t):
    """The right tusk: a base hanging down and out, a middle turned forward, a tip up and in (a
    broken tusk has no tip)."""
    x, y, z = t["root"]
    part = Part("tusk_right", pivot=(x, y, z), rotation=(t["angle"], 0, t["splay"]))
    parent = part
    for seg, size, angle, roll in (("", t["base"], None, 0), ("mid", t["mid"], t["mid_angle"], 0),
                                   ("tip", t["tip"], t["tip_angle"], t["tip_in"])):
        if size is None:
            break
        w, h, l = size
        if seg:
            parent = parent.add(Part(f"tusk_{seg}_right", pivot=(x, y, z), rotation=(angle, 0, roll)))
        name = f"tusk_{seg}_right" if seg else "tusk_right"
        parent.add(Box(name, size)).at((x - w // 2, y - h, z - l // 2))
        y = y - h + 1
    return part


def build(form=None):
    mob = Model("woolly_mammoth")
    m = FORMS[form]

    body = mob.add(Part("body", pivot=(0, 32, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    bx, by, bz = m["back"]["pivot"]
    w, h, l = m["back"]["size"]
    back = body.add(Part("back", pivot=m["back"]["pivot"], rotation=(m["back"]["slope"], 0, 0)))
    back.add(Box("back", m["back"]["size"])).at((-w // 2, by - h, bz))

    w, y0, y1, z0, z1 = SKIRT
    skirt = body.add(Part("skirt", pivot=(0, y1, 0)))
    skirt.add(Box("skirt", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK))
    for name, (w, y0, y1, z0, z1) in (("skull", m["skull"]), ("dome", m["dome"])):
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    trunk(head, m)
    if m["tusks"]:
        right, left = m["tusks"]
        head.add(tusk(right))
        head.add(mirror(tusk(left)))
    ex, ey, ez = EAR_PIVOT
    if form == "young":             # the calf's wider skull: the ear on its side
        ex, ez = 12, -35
    ear = head.add(Part("ear_right", pivot=(ex, ey, ez)))
    ear.add(Box("ear_right", EAR)).at((ex, ey - EAR[1], ez))
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    x, y, z = TAIL_PIVOT
    tail = body.add(Part("tail", pivot=TAIL_PIVOT, rotation=(-6, 0, 0)))
    tail.add(Box("tail", (2, 9, 2))).at((x - 1, y - 9, z))
    tail.add(Box("tail_tuft", (0, 5, 3))).at((x, y - 9 - 4, z))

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
SWEEP_RIGHT = Pose(head=rot(-14, 12, 0)) | _EARS_OUT
SWEEP_LEFT = Pose(head=rot(-14, -12, 0)) | _EARS_OUT
REACH = Pose(head=rot(-5), trunk_1=rot(8), trunk_2=rot(6), trunk_3=rot(6), trunk_4=rot(4))
GRIP = REACH | Pose(trunk_3=rot(18), trunk_4=rot(45))
PULL = GRIP | Pose(head=rot(1), trunk_1=rot(-6))
TO_MOUTH = Pose(trunk_1=rot(22), trunk_2=rot(-42), trunk_3=rot(-138), trunk_4=rot(30))
SWING = Pose(trunk_1=rot(25), trunk_2=rot(-45), trunk_3=rot(-45), trunk_4=rot(-10))
# The warning: head and tusks up, ears out, the trunk thrown up trumpeting.
THREAT = Pose(head=rot(14), trunk_1=rot(55), trunk_2=rot(40), trunk_3=rot(30), trunk_4=rot(15)) | EARS_SPREAD
HOOK_DOWN = Pose(head=rot(-18), trunk_1=rot(-5), trunk_2=rot(-20), trunk_3=rot(-20))
HOOK_UP = Pose(head=rot(16), trunk_1=rot(-12), trunk_2=rot(-30), trunk_3=rot(-25))
# Lying down as the elephant: hind end first, onto the chest, over onto the left side.
FRONT_HIPS = (0, 25, -14)       # the front legs' pivots: the body tips back about them
LEFT_EDGE = (-15, 14, 0)        # the skirt's lower left edge: it rolls over it
SITTING = Pose(body=rot(28, about=FRONT_HIPS), front_leg_right=rot(-28), front_leg_left=rot(-28),
               hind_leg_right=rot(-102), hind_leg_left=rot(-102), head=rot(-15), tail=rot(-30))
LYING = Pose(body=pos(0, -14, 0), front_leg_right=rot(-84), front_leg_left=rot(-84),
             hind_leg_right=rot(-82), hind_leg_left=rot(-82), head=rot(16),
             trunk_1=rot(30), trunk_2=rot(30), trunk_3=rot(30), tail=rot(-20))
ROLLING = LYING | Pose(body=rot(0, 0, 45, about=LEFT_EDGE) + pos(0, -14, 0),
                       front_leg_right=rot(-35), hind_leg_right=rot(-40))
SIDE = Pose(body=rot(0, 0, 88, about=LEFT_EDGE) + pos(0, -14, 0),
            front_leg_right=rot(12, 0, -1), hind_leg_right=rot(-12, 0, -1),
            front_leg_left=rot(10, 0, 5), hind_leg_left=rot(-10, 0, 5),
            trunk_1=rot(0, 0, -10), trunk_2=rot(8, 0, -12), trunk_3=rot(25, 0, 0),
            tail=rot(-10, 0, -30))
POSES = {"sweep_right": SWEEP_RIGHT, "sweep_left": SWEEP_LEFT, "swing": SWING, "sitting": SITTING,
         "lying": LYING, "rolling": ROLLING, "side": SIDE, "reach": REACH, "grip": GRIP, "pull": PULL,
         "to_mouth": TO_MOUTH, "threat": THREAT, "hook_down": HOOK_DOWN, "hook_up": HOOK_UP}

TRUNK_PARTS = ("trunk_1", "trunk_2", "trunk_3", "trunk_4")
EARS = ("ear_right", "ear_left")
TRUNK_LAG = {"trunk_2": 0.05, "trunk_3": 0.1, "trunk_4": 0.15}
LATE = {**TRUNK_LAG, "ear_right": 0.1, "ear_left": 0.12, "tail": 0.15, "skirt": 0.12}

# Lateral sequence, a long stance (behaviour.md, Gait); every gait begins with the left hind foot.
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}
AMBLE = {"hind_left": (0.0, 0.45), "fore_left": (0.18, 0.45), "hind_right": (0.5, 0.45), "fore_right": (0.68, 0.45)}
WALK = 0.9        # s per cycle
RUN = 0.6

# Fast, rough motion needs no half-degree fit; loop sections must close within check's limits.
LOOSE = {"rotation": 1.5, "position": 0.12}
CLOSE = {"rotation": 0.15, "position": 0.01}


def swinging(anim, period, amount, phase):
    """The trunk swings like a pendulum, each segment later and further than the one above."""
    for i, part in enumerate(TRUNK_PARTS):
        curve(anim, part, "rotation", x=wave(amount * (0.5 + 0.4 * i), period, phase - 0.06 * i),
              z=wave(amount * 0.6 * (0.5 + 0.4 * i), 2 * period, phase - 0.06 * i))


def walk(mob):
    """Slow and heavy: the body rolls over the planted legs, the head nods after each front
    footfall (the idea's nodding walk), the trunk swings, skirt, ears and tail follow late."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, GAIT, swing=18, body=gait.body_motion(roll=1.5, pitch=0.6, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(2.5, WALK / 2, -0.1))
    swinging(anim, WALK / 2, 4, -0.2)
    curve(anim, "skirt", "rotation", z=wave(1.5, WALK, -0.25), x=wave(1, WALK / 2, -0.3))
    curve(anim, "tail", "rotation", z=wave(7, WALK, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (3 + wave(3, WALK / 2, -0.3)))


def run(mob):
    """The fast amble, for fleeing and hurrying: head up, the trunk swinging hard, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, AMBLE, swing=22, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=6 + wave(2, RUN / 2, -0.1))
    swinging(anim, RUN / 2, 7, -0.15)
    curve(anim, "skirt", "rotation", z=wave(2, RUN, -0.25), x=-2 + wave(1.5, RUN / 2, -0.3))
    curve(anim, "tail", "rotation", x=-35 + wave(6, RUN / 2, -0.2), z=wave(8, RUN, -0.2))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * (15 + wave(5, RUN / 2, -0.3)))


def charge(mob):
    """The rush after an ignored warning: the amble's legs, head low with the tusks forward, the
    trunk curled under out of the way, the ears flat against the head."""
    anim = mob.animation("charge", RUN, "loop")
    gait.walk(mob, anim, AMBLE, swing=22, body=gait.body_motion(heave=0.3, pitch=1.0))
    curve(anim, "head", "rotation", x=-14 + wave(2, RUN / 2, -0.1))
    for part, angle in (("trunk_1", -10), ("trunk_2", -45), ("trunk_3", -50), ("trunk_4", -20)):
        curve(anim, part, "rotation", x=angle + wave(3, RUN / 2, -0.15))
    curve(anim, "skirt", "rotation", z=wave(2, RUN, -0.25), x=-2 + wave(1.5, RUN / 2, -0.3))
    curve(anim, "tail", "rotation", x=-40 + wave(6, RUN / 2, -0.2), z=wave(6, RUN, -0.2))


def breathe(mob):
    """Slow and deep: the barrel widens and settles, one breath in 4 s; the skirt goes with it."""
    anim = mob.animation("breathe", 8.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 4.0), y=1.003 + wave(0.003, 4.0))


def sway(mob):
    """At ease: the heavy head drifts a little to each side and nods; the trunk tip swings and
    curls slowly."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))
    curve(anim, "trunk_1", "rotation", x=wave(2, 4.0, 0.05), z=wave(2, 8.0, -0.05))
    curve(anim, "trunk_3", "rotation", x=wave(4, 4.0, -0.05), z=wave(4, 8.0, -0.1))
    curve(anim, "trunk_4", "rotation", x=wave(8, 2.0, -0.1) + wave(4, 8.0, 0.2))
    curve(anim, "skirt", "rotation", z=wave(0.8, 8.0, -0.1))


def gestures(mob):
    """Short one-shots, from rest to rest, that the game plays on top of anything."""
    anim = mob.animation("tail_swish", 1.5, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.7) + twitch(0.85, -18, length=0.6))
    # Sniff: the trunk rises forward into an S (root forward and up, the middle back, the tip
    # forward again), the tip works the air in quick small twitches, the head lifts a little.
    anim = mob.animation("sniff", 2.0, "once")
    for part, angle in (("trunk_1", 55), ("trunk_2", 35), ("trunk_3", -40)):
        curve(anim, part, "rotation", x=twitch(0.05, angle, length=1.8))
    curve(anim, "trunk_4", "rotation", x=twitch(0.05, 30, length=1.8), z=between(wave(8, 0.25), 0.6, 1.3, fade=0.1))
    curve(anim, "head", "rotation", x=twitch(0.1, 6, length=1.7))


def graze(mob):
    """The head sweeps snow aside with the tusks low, right and left (the way in); the trunk curls
    round a tuft, pulls, curls back to the mouth and reaches down again (the loop: one mouthful);
    back to rest. Head and trunk only, so it plays over the walk."""
    anim = mob.animation("graze", 6.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, SWEEP_RIGHT, ease="in_out", lag=TRUNK_LAG)
    t.at(1.3, SWEEP_LEFT, ease="in_out", lag=TRUNK_LAG)
    t.at(2.2, REACH, ease="in_out", lag=TRUNK_LAG)
    t.hold(until=2.4, lag={})
    t.at(2.8, GRIP, ease="in_out").at(3.2, PULL, ease="in")
    t.at(3.55, SWING, ease="in", lag={}).at(3.9, TO_MOUTH, ease="out", lag={})
    t.hold(until=4.5, lag={})
    t.at(4.85, SWING, ease="in", lag={}).at(5.3, REACH, ease="out", lag={})
    t.hold(until=5.5, lag={})
    t.at(6.4, REST, ease="in_out", lag=TRUNK_LAG)
    t.add("head", "rotation", x=between(wave(1.2, 0.3), 3.9, 4.5, fade=0.1))      # chewing
    t.write()


def warn(mob):
    """Head and tusks up, ears out, the trunk thrown up trumpeting (the way in); the head shakes,
    twice (the loop); back to rest. The rush is the charge, the hit the attack."""
    anim = mob.animation("warn", 4.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, THREAT, ease="overshoot", amount=0.08, lag=LATE)
    t.hold(until=0.9, lag={})
    t.hold(until=3.1)
    t.at(3.8, REST, ease="in_out", lag=LATE)
    shake = (0.9, 3.1)
    t.add("head", "rotation", y=between(wave(9, 0.55), *shake, fade=0.15), x=between(wave(3, 1.1, 0.25), *shake, fade=0.15))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        t.add(ear, "rotation", y=between(sign * wave(8, 0.55, -0.1), *shake, fade=0.15))
    t.write()


def attack(mob):
    """The tusk hook: the head drops and hooks up hard, the trunk curled back out of the way."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.3, HOOK_DOWN, ease="out", lag=TRUNK_LAG)
    t.at(0.55, HOOK_UP, ease="overshoot", amount=0.1)                # the hit lands here
    t.hold(until=0.7, lag={})
    t.at(1.25, REST, ease="in_out", lag=LATE)
    t.write()


ASLEEP_AT, WAKING_AT = 4.6, 12.6      # the loop section: two breaths of 4 s, once everything lies


def sleep(mob):
    """Hind end down first, onto the chest, over onto the left side, legs out (the way in); asleep
    with slow breathing, an ear twitch and the trunk tip curling (the loop); then the head lifts,
    it rolls onto the chest and gets up front first, and shakes its head."""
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
    t.write()
