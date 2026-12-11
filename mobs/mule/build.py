"""The mule: the main model (the adult, bay-brown). A rework of vanilla's mule, started from the
horse's build script (mob/horse): the horse's body and legs with the donkey's long ears, heavy
straight head and short upright mane, and a tail haired from near the dock.

Size: card 2.3 x 1.55 x 0.65 blocks. A real mule stands about 1.4 to 1.6 m at the withers, a
little under the horse it is bred from (our horse: 25 texels at the withers for a real 1.55 m, card
2.2 x 1.6 x 0.7; our donkey: 22). So the mule is 24 at the withers with a body (point of shoulder to
buttock) of 25 texels and 12 wide, a texel under the horse in each. Both the horse and the donkey
are still in work (unmerged branches), so these comparisons can move with them.
Nose to buttock the model is 37 texels (2.3 blocks); the card was set to 2.3 to match (note 2).

Approach: blocky, as the style guide asks, and as the horse: the body two boxes (a deep chest, a
rump as wide), the neck one box set at its rise, the head a skull and a muzzle; each leg an
upper box and a lower one at the knee or hock. The pale muzzle, eye rings and belly, the hooves and
the tail's hair are painted. Only the upright mane, the long ears and the tail's hair are boxes of
their own: they stand out and read from far.

Part list (texels, w x h x l):
  body                chest 12x10x13, rump 12x9x12 (y 14..24 and 15..24: one back line)
                      ridge 8x1x15 on top along the spine (a trial, RIDGE), z -5..10
    neck              6x11x7 showing, rising from the chest's front, leaning forward NECK_LEAN
      mane            2x11x3 on the neck's crest: 1 sunk in it, 2 standing upright behind it
      head            skull 6x6x7 at the poll
        muzzle        4x5x6 in front of the skull, flush with its bottom: the long heavy face
        ear_right/left       2x6x1, upright on the skull's back top corners, splayed EAR_SPLAY out
    front_leg_right/left     3x8x3, pivot at the shoulder (y 16), the top 2 inside the chest
      front_shin_right/left  3x9x3, the knee at y 8, reaching 1 into the leg above: one plain column
    hind_leg_right/left      3x10x3, pivot at the hip (y 18), the top 3 inside the rump; the same
                             plain column as the front legs (note 4)
                             thigh 4x8x7 behind it (y 13..21, z 4..11): the thigh and gaskin muscle,
                             1 out of the rump's side and 2 below it, as the red deer's
      hind_shin_right/left   3x9x3, the hock at y 8, in line with the leg above
    tail              2x5x2, the dock hanging from the croup, nearly straight down (TAIL_LIFT)
      tail_hair       4x10x2, the long hair from the dock's end, swings late
  21 boxes in 17 groups (with the ridge): the horse 17, the donkey 15, the red deer 17 without antlers.

Proportion sheet (against the body length 25 = chest 13 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.52; horse 13 = 0.5, donkey 11 = 0.52: the mule's head is
  heavy and long, as the donkey's
  leg 14 under the chest = 0.56 of the body length; legs / withers 14/24 = 0.58 (horse 0.56)
  front knee and hock both at y 8 = 0.33 of the withers: the four legs alike (note 4)
  body 12 wide at chest and rump, 10 deep at the chest; neck 11 showing, about as long as the head: horse 12 x 11, donkey 10 x 10
  ears 6 long = 0.46 of the head (horse 3 = 0.23, donkey 7 = 0.64): between its parents
  withers 24, croup 24: a level back, the croup not higher (a mule's back is straighter than a donkey's)

Signature features: the long ears, the heavy straight head on a horse's neck, the short upright mane,
the tail (and the pale muzzle and eye rings, painted).

Face (front of the skull, 6 wide x 6 high, top row first; e ear, E eye on the side, M muzzle):
  e . . . . e   y 33..38  ears on the back top corners (x 1..3 and -3..-1), 6 tall
  E . . . . E   y 32      eyes on the skull's sides, 1 below its top, 2 behind its front
  . M M M M .   y 28..32  muzzle 4 wide (x -2..2), flush with the skull's bottom, 6 long
  . M M M M .
  . M M M M .   nostrils painted on the muzzle's front, mouth on its bottom front row
  . M M M M .
  (head-local, before the neck's lean)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -30   # the neck's top forward from upright: rising about 60 degrees, the face about 30 down (head carried level)
NECK_WIDTH, NECK_DEPTH, NECK_LENGTH = 6, 7, 11
NECK_BASE = 20    # the neck's bottom in the chest: high, so the short neck still lifts the head
EAR_TIP = 30      # the ears back against the neck's lean, so they stand upright
EAR_SPLAY = 12    # each ear out from upright
TAIL_LIFT = -4    # the tail hangs nearly straight down along the buttocks

TOP = 24          # the withers and the croup
CHEST = (12, 10, 13)
RUMP = (12, 9, 12)
FRONT = -13       # the chest's front
# The back's ridge, a trial the owner asked for (set to None to take it out): (width, height, z from
# and to). 2 narrower than the body each side, from behind the mane to 2 short of the croup's end. It
# sits on top of the body, so the spine stands at 25 while the shoulders stay at 24: the legs, neck
# and head (and the horse's proportions they follow) keep their places.
RIDGE = (8, 1, (-5, 10))

# Legs: (name, upper box (w, h, l) and corner, pivot, joint height, lower box (w, l) and corner x, z,
# muscle box (name, size, corner) or None). The front legs are plain columns, upper and lower one
# width, so they read as one simple leg with a knee (note 3). The hind legs carry the thigh and gaskin
# as one muscle box behind the column, 1 out of the rump's side and 2 below it, as the red deer's
# thigh (note 3).
LEGS = (
    ("front", (3, 8, 3), (2, 8, -10), (3, 16, -9), 8, (3, 3), (2, -10), None),
    ("hind", (3, 10, 3), (2, 8, 6), (3, 18, 8), 8, (3, 3), (2, 6), ("thigh", (4, 8, 7), (3, 13, 4))),
)


def build(form=None):
    mob = Model("mule")

    body = mob.add(Part("body", pivot=(0, 19, 0)))
    body.add(Box("chest", CHEST)).at((-CHEST[0] // 2, TOP - CHEST[1], FRONT))
    body.add(Box("rump", RUMP)).at((-RUMP[0] // 2, TOP - RUMP[1], FRONT + CHEST[2]))
    if RIDGE:   # a trial (owner): the back's ridge, so the top is not flat from the front
        w, h, (z0, z1) = RIDGE
        body.add(Box("ridge", (w, h, z1 - z0))).at((-w // 2, TOP, z0))

    # The neck turns about the middle of its base, so the base stays in the chest from graze to sleep.
    neck = body.add(Part("neck", pivot=(0, NECK_BASE + 2, FRONT + 3), rotation=(NECK_LEAN, 0, 0)))
    # 3 rows more inside the chest than show at rest: what shows when the neck slides out to graze.
    neck.add(Box("neck", (NECK_WIDTH, NECK_LENGTH + 3, NECK_DEPTH))).at(
        (-NECK_WIDTH // 2, NECK_BASE - 3, FRONT + 6 - NECK_DEPTH))
    top = NECK_BASE + NECK_LENGTH
    back = FRONT + 6        # the neck's back face (its crest)
    mane = neck.add(Part("mane", pivot=(0, top, back)))
    mane.add(Box("mane", (2, NECK_LENGTH, 3))).at((-1, NECK_BASE, back - 1))   # 1 inside the crest, 2 upright

    head = neck.add(Part("head", pivot=(0, top, back - 4)))
    head.add(Box("skull", (6, 6, 7))).at((-3, top - 3, back - 8))
    muzzle = head.add(Part("muzzle", pivot=(0, top - 3, back - 8)))
    muzzle.add(Box("muzzle", (4, 5, 6))).at((-2, top - 3, back - 14))
    ear = head.add(Part("ear_right", pivot=(2, top + 2, back - 3), rotation=(EAR_TIP, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", (2, 6, 1))).at((1, top + 2, back - 3))   # one row inside the skull's top
    head.add(mirror(ear))

    for end, size, corner, pivot, joint, (sw, sl), (sx, sz), muscle in LEGS:
        leg = Part(f"{end}_leg_right", pivot=pivot)
        leg.add(Box(f"{end}_leg_right", size)).at(corner)
        if muscle:
            label, msize, mcorner = muscle
            leg.add(Box(f"{label}_right", msize)).at(mcorner)
        shin = leg.add(Part(f"{end}_shin_right", pivot=(pivot[0], joint, pivot[2])))
        shin.add(Box(f"{end}_shin_right", (sw, joint + 1, sl))).at((sx, 0, sz))
        body.add(leg)
        body.add(mirror(leg))

    rear = FRONT + CHEST[2] + RUMP[2]   # the rump's back face
    tail = body.add(Part("tail", pivot=(0, TOP - 1, rear), rotation=(TAIL_LIFT, 0, 0)))
    tail.add(Box("tail", (2, 5, 2))).at((-1, TOP - 5, rear - 1))   # the dock; its top 1 inside the rump's back
    hair = tail.add(Part("tail_hair", pivot=(0, TOP - 4, rear)))
    hair.add(Box("tail_hair", (4, 10, 2))).at((-2, TOP - 14, rear - 1))   # the long hair, 1 into the dock's end

    for animate in (walk, trot, run, breathe, sway, gestures, graze, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# --- animations (docs/mobs/animating.md), started from the horse's ---------------------------------

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave

# Lateral-sequence walk (behaviour.md, Gait): touch-down and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.0, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.5, 0.42)}   # diagonal pairs
# Transverse gallop: the hind feet land one after the other, then the fore feet; the left hind first,
# as in the walk and the trot, so the legs agree while the game fades from one gait to the next.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_left": (0.35, 0.3), "fore_right": (0.45, 0.3)}
HIND_HIPS = (0, 18, 8)
FRONT_HIPS = (0, 16, -9)
# In the air the front knee folds (the hoof back, -x) and the hock flexes (the hoof forward, +x).
KNEE, HOCK = -1, 1
EARS = ("ear_right", "ear_left")


def in_air(table, role, bend, length):
    """A knee's bend over a gait: zero while the foot is down, so it cannot slide."""
    down_at, duty = table[role]

    def f(t):
        s = ((np.asarray(t) / length - down_at - duty) % 1.0) / (1 - duty)     # 0..1 while the foot is in the air
        return np.where(s < 1, bend * np.sin(np.pi * np.minimum(s, 1.0)) ** 2, 0.0)
    return f


def joints_in_air(anim, table, length, front, hind):
    for side in ("right", "left"):
        curve(anim, f"front_shin_{side}", "rotation", x=in_air(table, f"fore_{side}", KNEE * front, length), tolerance=0.2)
        curve(anim, f"hind_shin_{side}", "rotation", x=in_air(table, f"hind_{side}", HOCK * hind, length), tolerance=0.2)


def walk(mob):
    """Sure-footed four-beat walk: short careful steps, the head carried level with a small nod at
    each front footfall (smaller than the horse's); the long ears, mane and tail swing late."""
    length = 1.2
    anim = mob.animation("walk", length, "loop")
    result = gait.walk(mob, anim, WALK, swing=16, lift=2, body=gait.body_motion(roll=1, pitch=0.4, heave=0.2, surge=0.2))
    joints_in_air(anim, WALK, length, 30, 25)
    curve(anim, "neck", "rotation", x=wave(1.5, length / 2, -0.35))
    curve(anim, "head", "rotation", x=wave(1.5, length / 2, -0.45))
    curve(anim, "mane", "rotation", x=wave(2, length / 2, -0.55))
    curve(anim, "tail", "rotation", z=wave(4, length, -0.2), x=wave(1.5, length / 2, -0.3))
    curve(anim, "tail_hair", "rotation", z=wave(4, length, -0.35))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(5, length / 2, -0.6))
    return result


def trot(mob):
    """Diagonal pairs with a short float; the head held steady, ears, mane and tail bounce on each beat."""
    length = 0.7
    anim = mob.animation("trot", length, "loop")
    result = gait.walk(mob, anim, TROT, swing=22, lift=3, body=gait.body_motion(heave=0.5, roll=0.5))
    joints_in_air(anim, TROT, length, 60, 45)
    curve(anim, "neck", "rotation", x=wave(1, length / 2, -0.1))
    curve(anim, "mane", "rotation", x=wave(3, length / 2, -0.25))
    curve(anim, "tail", "rotation", x=-10 + wave(5, length / 2, -0.3))
    curve(anim, "tail_hair", "rotation", x=-6 + wave(6, length / 2, -0.45))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(5, length / 2, -0.4))
    return result


def run(mob):
    """A gallop: the body rocks once a stride, the neck reaches and nods with it, ears laid back,
    mane and tail streaming."""
    length = 0.65
    anim = mob.animation("run", length, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=26, lift=3,
                       body=gait.body_motion(pitch=wave(3, length, 0.1), heave=wave(0.5, length, 0.35)))
    joints_in_air(anim, GALLOP, length, 80, 55)
    curve(anim, "neck", "rotation", x=-12 + wave(6, length, 0.2))
    curve(anim, "head", "rotation", x=4 + wave(3, length, 0.3))
    curve(anim, "mane", "rotation", x=-4 + wave(3, length, 0.05))
    curve(anim, "tail", "rotation", x=-45 + wave(8, length, 0.4))
    curve(anim, "tail_hair", "rotation", x=-15 + wave(8, length, 0.55))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=45 + wave(4, length, 0.3), z=-8 * sign)
    return result


def breathe(mob):
    """The barrel widens and settles, one breath in 2.5 s (the large row of animating's ambients)."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob):
    """At ease: the head drifts slowly a little to each side and nods, the mane with it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))
    curve(anim, "mane", "rotation", z=wave(1.5, 8.0, -0.05))


def gestures(mob):
    """A long ear swivels back (+x tips the upright ear back) and out, and returns; the tail swishes
    to one side and back, its long hair late."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.5, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 35), z=twitch(0.05, 10 * out), y=twitch(0.05, 25 * out))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5), x=twitch(0.05, -6, length=0.6))
    curve(anim, "tail_hair", "rotation", z=twitch(0.2, 20, length=0.6) + twitch(0.9, -12, length=0.45))


LATE = {"mane": 0.08, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.1, "tail_hair": 0.16}
EARS_BACK = Pose(ear_right=rot(-35, 0, 8), ear_left=rot(-35, 0, -8))


def legs(front, hind, front_shin=None, hind_shin=None):
    """Both sides' legs (and shins) from one move each."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    if front_shin is not None:
        right = right | Pose(front_shin_right=front_shin)
    if hind_shin is not None:
        right = right | Pose(hind_shin_right=hind_shin)
    return right | right.mirrored()


# Grazing: the neck down to the grass, sliding forward and down out of the chest as it turns.
GRAZE = Pose(neck=rot(-100) + pos(0, -5, -8), head=rot(30), mane=rot(4))
GRAZE_PULL = GRAZE | Pose(neck=rot(-94) + pos(0, -5, -8), head=rot(36))
# The kick when crowded: the weight goes onto the forelegs (the body tips nose-down about the
# shoulders), head and neck down, ears back; both hind legs lash back with the hocks straight.
KICK_GATHER = (Pose(body=rot(-4, about=FRONT_HIPS), neck=rot(-6), head=rot(-4)) | EARS_BACK
               | legs(rot(0), rot(12), None, rot(25)))
KICK = (Pose(body=rot(-12, about=FRONT_HIPS), neck=rot(-12), head=rot(-6), tail=rot(-35), tail_hair=rot(-15)) | EARS_BACK
        | legs(rot(4), rot(-50), None, rot(-5)))
# Lying down, front first: onto the knees, then the hind end sinks; legs folded under (behaviour.md).
KNEEL = Pose(body=rot(-23, about=HIND_HIPS), neck=rot(14), head=rot(4)) | legs(rot(23), rot(23), rot(-95), None)
SINK = Pose(body=rot(-10, about=HIND_HIPS) + pos(0, -5, 2), neck=rot(8)) | legs(rot(50), rot(40, -5, 0), rot(-130), rot(-90))
LYING_AWAKE = (Pose(body=pos(0, -8.85, 3), neck=rot(6), head=rot(2), tail=rot(8))
               | legs(rot(47), rot(66, -10, 0), rot(-140), rot(-132)))
LYING = LYING_AWAKE | Pose(neck=rot(-14), head=rot(-6), ear_right=rot(-10, -20, 15), ear_left=rot(-10, 20, -15))
STRETCH = Pose(neck=rot(14), head=rot(10)) | EARS_BACK
POSES = {"graze": GRAZE, "graze_pull": GRAZE_PULL, "kick_gather": KICK_GATHER, "kick": KICK, "kneel": KNEEL,
         "sink": SINK, "lying_awake": LYING_AWAKE, "lying": LYING, "stretch": STRETCH}
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's 0.2 degree and 0.02 texel


def graze(mob):
    """Neck down to the grass (the way in), pulls and chewing (the loop section: three pulls), up again."""
    anim = mob.animation("graze", 5.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.3, GRAZE, ease="in_out", lag=LATE)
    t.hold(until=1.5, lag={})
    for start in (1.5, 2.4, 3.3):        # a pull every 0.9 s: up in 0.55 s, down in 0.35 s
        t.at(start + 0.55, GRAZE_PULL, ease="in_out").at(start + 0.9, GRAZE, ease="in_out")
    t.at(5.4, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", y=between(wave(2, 0.45), 1.5, 4.2))   # chewing
    t.write()


def attack(mob):
    """The kick: a short gather onto the forelegs, both hind legs lash back fast (the hit at 0.45 s),
    held to 0.7 s, then slowly back to rest."""
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim, planted=("front_leg_right", "front_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.25, KICK_GATHER, ease="in_out", lag=LATE)
    t.at(0.45, KICK, ease="in", lag=LATE)
    t.hold(until=0.7, lag={})
    t.at(1.3, REST, ease="in_out", lag=LATE)
    t.hold(until=1.5, lag={})
    t.write()


ASLEEP_AT, WAKING_AT = 4.0, 10.0    # the loop section: two breaths of 3 s


def sleep(mob):
    """Down onto the knees, the hind end sinks, the head settles (the way in); asleep with slow
    breathing and an ear twitch (the loop section); wakes, gets up front first (the hurry stretch),
    then a stretch of the neck and a shake."""
    anim = mob.animation("sleep", 17.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.1, KNEEL, lag=LATE).at(1.7, SINK).at(2.3, LYING_AWAKE, lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.8, LYING, lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    w = WAKING_AT
    t.at(w + 1.0, LYING_AWAKE, lag=LATE)
    t.hold(until=w + 1.6, lag={})
    t.at(w + 2.4, SINK).at(w + 3.2, KNEEL).at(w + 4.2, REST, lag=LATE)       # getting up: 2.6 s
    t.at(w + 4.8, STRETCH, lag=LATE)
    t.hold(until=w + 5.3, lag={})
    t.at(w + 5.8, REST, lag=LATE)
    t.hold(until=17.0, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 3), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 4.2, -14))
    for part, size, late in (("neck", 4, 0.0), ("head", 12, 0.06), ("mane", 20, 0.12), ("ear_right", 16, 0.1), ("ear_left", 16, 0.1)):
        t.add(part, "rotation", z=between(wave(size, 0.3, -(w + 5.9 + late) / 0.3), w + 5.9, w + 7.0, fade=0.2))
    t.write()
