"""The reticulated giraffe (the main model: the bull).

Size: card 3 x 5 x 0.9 blocks -> about 48 long, 80 high to the ossicone tips, 14 wide texels.
The real bull stands about 3.3 m at the withers and 5.5 m to the ossicones; 1 texel = 1/16 m.

Approach: blocky, as the moose and the red deer. One box per body part; the body a deep chest and
a lower, shorter rump, so the back slopes from the withers to the tail; the neck two boxes, each
its own part, leaning forward (it curves for browse, drink and sleep); the long head a skull and a
narrower muzzle with a jaw under it; plain thin column legs split at the knee (front) and hock
(hind) for drinking and lying down. Patches, mane, stockings and eyes are painted.

Part list (texels, w x h x l):
  body              chest 10x16x18, rump 8x13x15 in a part of its own, sloping RUMP_SLOPE down from the withers
    neck            8x20x9, leaning NECK_LEAN forward from its base in the chest's front top
      neck_upper    6x17x7, leaning UPPER_LEAN further
        head        skull 6x6x8, muzzle 4x4x7; tipped by HEAD_LIFT so the nose points down 35
          jaw       4x1x6 under the muzzle: chews
          ossicone_right/left  OSSICONE 2x4x2 on the skull's top (a form changes them)
          ear_right/left       3x2x1, out sideways and drooping
    front_leg_right/left   2x3 columns from the shoulder (pivot y 34) down to the knee (y 14); shoulder 3x8x5
      front_shin_right/left  2x15x3 below the knee
    hind_leg_right/left    2x3 columns from the hip (pivot y 36) down to the hock (y 16); thigh 3x9x7
      hind_shin_right/left   2x17x3 below the hock
    tail            2x14x1
      tail_tuft     2x5x2 at its end: swings late
  27 boxes (moose 38, red deer 31).
  Forms: female (ossicones 1x4x1, tufted), old (ossicones 2x5x2, darker), young (neck 8x15x9 + 6x13x7,
  ossicones 2x2x2 tufted).

Closest mobs: moose (2x3 legs, chest 10x13x14 + rump 8x11x13, skull 8 + muzzle 8), red deer (2x2 legs),
  vanilla camel and llama (neighbours: llama neck 4x14x4 upright, camel legs 3x3).

Proportion sheet (against the body length 31 = chest 18 + rump 14 - 1 overlap):
  legs under the chest 30 / withers 46 = 0.65 (a real giraffe about 0.55, longer here to read at distance)
  neck about 37 = 1.2 of the body; head 15 long (skull 8 + muzzle 7) = 0.48
  withers 46, rump 41 at the tail; body 10 wide, 16 deep (moose 10 x 13)

Signature features: the very long leaning neck, the long legs with the back sloping down to the
  tail, the ossicones (and the reticulated patches, painted).

Face (front of the skull, 6 wide x 6 high, top row first; O ossicone, E eye, M muzzle):
  . O . . O .   y 77   ossicones above (x -3..-1 and 1..3)
  E . . . . E   y 76   eyes on the skull's sides at y 75..76, near its front
  E . . . . E   y 75   ears behind them at y 74..76, out sideways
  . M M M M .   y 74   muzzle 4 wide (x -2..2), y 71..75, 7 long
  . M M M M .   y 72
  . J J J J .   y 70   jaw under the muzzle
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import numpy as np

import texture

RUMP_SLOPE = 20    # the rump's back down
NECK_LEAN = -20    # the lower neck's top forward
UPPER_LEAN = -5    # the upper neck further forward
HEAD_LIFT = -10    # the head tipped further down against the neck, so the nose points about 35 down
# Per form: the ossicones (w x h x l) and the neck's two boxes (lower, upper length).
OSSICONES = {None: (2, 4, 2), "female": (1, 4, 1), "old": (2, 5, 2), "young": (2, 2, 2)}
NECK = {None: (20, 17), "female": (20, 17), "old": (20, 17), "young": (15, 13)}

# Per leg: name, joint name, column corner, joint height, top, pivot, and the muscle box on the upper
# leg (name, size, corner): the shoulder in front, the thigh behind, 1 out of the body's side.
LEGS = (("front_leg", "front_shin", (2, 0, -14), 14, 34, (3, 34, -12), ("shoulder", (3, 8, 5), (3, 25, -15))),
        ("hind_leg", "hind_shin", (2, 0, 9), 16, 36, (3, 36, 10), ("thigh", (3, 9, 7), (2, 26, 6))))
LEG_SIZE = (2, 3)   # column width x depth

# Lateral-sequence walk (behaviour.md, Gait): the front foot lands soon after the hind foot of its side.
WALK = {"hind_left": (0.0, 0.7), "fore_left": (0.12, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.62, 0.7)}
# Gallop: the hind feet one after the other, then the fore feet (unsure of the exact order; behaviour.md).
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_left": (0.4, 0.3), "fore_right": (0.5, 0.3)}
WALK_TIME, RUN_TIME = 1.6, 0.7   # run: a 6.2 block stride, the plan's 8.8 blocks/s (#253)
HIND_HIPS = (0, 36, 10)
FRONT_LEGS = ("front_leg_right", "front_leg_left")
HIND_LEGS = ("hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12, "tail_tuft": 0.2}
EARS_LATE = {"ear_right": 0.08, "ear_left": 0.08}
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's limits

# Poses (offsets from rest). On body, neck and head +x lifts the front; on a leg +x swings the foot
# forward; +z on a right leg swings its foot out.
EARS_BACK = Pose(ear_right=rot(0, -30, 0), ear_left=rot(0, 30, 0))
# Browsing a treetop: the neck stands up and reaches, the head tilts nose up.
BROWSE = Pose(neck=rot(14), neck_upper=rot(8), head=rot(30))
BROWSE_PULL = BROWSE | Pose(neck_upper=rot(6), head=rot(24))
# Drinking: the forelegs splay out (the shins turned back so the hooves stand flat), the front sinks,
# the neck lowers in one long arc and the head dips to the water.
SPLAY = Pose(front_leg_right=rot(0, 0, 34), front_leg_left=rot(0, 0, -34), front_shin_right=rot(0, 0, -34),
             front_shin_left=rot(0, 0, 34), body=rot(-9, about=HIND_HIPS))
DRINK = SPLAY | Pose(neck=rot(-106), neck_upper=rot(-5), head=rot(56))
SIP = DRINK | Pose(head=rot(10))


def folded(front, front_shin, hind, hind_shin):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, front_shin_right=front_shin, hind_leg_right=hind, hind_shin_right=hind_shin)
    return right | right.mirrored()


# Lying down front first: onto the front knees, then the hind end sinks; the legs folded under the body.
KNEEL = Pose(body=rot(-18, about=HIND_HIPS), neck=rot(12)) | folded(rot(18), rot(-100), rot(18), rot(0))
LYING_AWAKE = Pose(body=pos(0, -26, 4), neck=rot(10), neck_upper=rot(4), head=rot(4), tail=rot(-50)) | folded(
    rot(80), rot(-160), rot(85) + pos(2, 0, 0), rot(-150))   # the hind legs beside the belly, not under the chest
# Deep sleep: the neck turns round (yaw 180, so the head stays upright), leans back over the body,
# the upper neck bends down and the head rests on the rump, nose to the tail.
LYING = LYING_AWAKE | Pose(neck=rot(-10, 180, 0), neck_upper=rot(-100), head=rot(135), ear_right=rot(0, 0, -20), ear_left=rot(0, 0, 20))
STRETCH = Pose(neck=rot(-10), neck_upper=rot(-6), head=rot(20)) | EARS_BACK
POSES = {"browse": BROWSE, "drink": DRINK, "kneel": KNEEL, "lying_awake": LYING_AWAKE, "lying": LYING, "stretch": STRETCH}


def build(form=None):
    """The main model (the bull), or a form: "female" (thin ossicones with hair tufts), "old" (darker,
    larger bald ossicones) or "young" (a calf: a shorter neck, small tufted ossicones, lighter patches).
    The animations are the same for all; the game scales the calf."""
    mob = Model("reticulated_giraffe")

    body = mob.add(Part("body", pivot=(0, 38, 0)))
    body.add(Box("chest", (10, 16, 18))).at((-5, 30, -17))
    # the rump level with the withers at its front and sloping down to the tail, so the chest's back
    # face shows no wall above it (notes 2-4)
    rump = body.add(Part("rump", pivot=(0, 46, 0), rotation=(RUMP_SLOPE, 0, 0)))
    rump.add(Box("rump", (8, 13, 15))).at((-4, 33, 0))

    lower_length, upper_length = NECK[form]
    neck = body.add(Part("neck", pivot=(0, 42, -13), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (8, lower_length, 9))).at((-4, 40, -17))   # its foot 6 inside the chest
    upper = neck.add(Part("neck_upper", pivot=(0, 39 + lower_length, -13), rotation=(UPPER_LEAN, 0, 0)))
    upper.add(Box("neck_upper", (6, upper_length, 7))).at((-3, 37 + lower_length, -16))

    up = lower_length + upper_length - 37      # the head's height against the bull's (0 for him)
    head = upper.add(Part("head", pivot=(0, 73 + up, -13), rotation=(HEAD_LIFT, 0, 0)))
    head.add(Box("skull", (6, 6, 8))).at((-3, 71 + up, -21))
    head.add(Box("muzzle", (4, 4, 7))).at((-2, 71 + up, -28))
    jaw = head.add(Part("jaw", pivot=(0, 71 + up, -21)))
    jaw.add(Box("jaw", (4, 1, 6))).at((-2, 70 + up, -27))
    size = OSSICONES[form]
    ossicone = head.add(Part("ossicone_right", pivot=(2, 77 + up, -15)))
    ossicone.add(Box("ossicone_right", size)).at((1, 77 + up, -15 - size[2] // 2 - size[2] % 2))
    head.add(mirror(ossicone))
    ear = head.add(Part("ear_right", pivot=(3, 75 + up, -14), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", (3, 2, 1))).at((3, 74 + up, -15))
    head.add(mirror(ear))

    for name, joint, (x, y, z), knee, top, pivot, (label, size, corner) in LEGS:
        leg = Part(f"{name}_right", pivot=pivot)
        leg.add(Box(f"{name}_right", (LEG_SIZE[0], top - knee, LEG_SIZE[1]))).at((x, knee, z))
        # the shin reaches 1 into the column above, so the joint shows no gap when it bends
        shin = leg.add(Part(f"{joint}_right", pivot=(pivot[0], knee, pivot[2])))
        shin.add(Box(f"{joint}_right", (LEG_SIZE[0], knee + 1, LEG_SIZE[1]))).at((x, y, z))
        leg.add(Box(f"{label}_right", size)).at(corner)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 40, 14)))
    tail.add(Box("tail", (2, 14, 1))).at((-1, 26, 13))
    tuft = tail.add(Part("tail_tuft", pivot=(0, 27, 14)))
    tuft.add(Box("tail_tuft", (2, 5, 2))).at((-1, 22, 13))

    for animate in (walk, run, breathe, sway, gestures, browse, drink, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def walk(mob):
    """Slow lateral walk: each side's legs swing almost together; the neck pumps forward as each front
    foot lifts and back as it lands, the head steadier, ears and tail late."""
    anim = mob.animation("walk", WALK_TIME, "loop")
    result = gait.walk(mob, anim, WALK, swing=16, lift=2, body=gait.body_motion(roll=1.5, pitch=0.5, heave=0.3, surge=0.3))
    half = WALK_TIME / 2
    curve(anim, "neck", "rotation", x=wave(3, half, -0.05))
    curve(anim, "neck_upper", "rotation", x=wave(1.5, half, -0.12))
    curve(anim, "head", "rotation", x=wave(-2, half, -0.12))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, half, -0.25))
    curve(anim, "tail", "rotation", z=wave(5, WALK_TIME, -0.2))
    curve(anim, "tail_tuft", "rotation", z=wave(8, WALK_TIME, -0.35))
    return result


def run(mob):
    """A gallop in long strides: the neck pumps strongly once a stride, the tail curled up."""
    anim = mob.animation("run", RUN_TIME, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=24, lift=4, body=gait.body_motion(pitch=wave(3, RUN_TIME, 0.1),
                                                                                 heave=wave(0.6, RUN_TIME, 0.35)))
    curve(anim, "neck", "rotation", x=-8 + wave(8, RUN_TIME, 0.15))
    curve(anim, "neck_upper", "rotation", x=wave(4, RUN_TIME, 0.05))
    curve(anim, "head", "rotation", x=6 + wave(-5, RUN_TIME, 0.05))
    curve(anim, "tail", "rotation", x=-60 + wave(8, RUN_TIME, 0.3))
    curve(anim, "tail_tuft", "rotation", x=-20 + wave(10, RUN_TIME, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=-30 * sign, x=wave(4, RUN_TIME, 0.3))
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
    """At ease: the upper neck and head drift slowly to each side and nod, the ears after them."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "neck_upper", "rotation", x=wave(1, 4.0, 0.1), y=wave(3, 8.0))
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.2), y=wave(4, 8.0, -0.03) + wave(1.5, 2.0, 0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, 4.0, 0.0))


def gestures(mob):
    """An ear flicks up and back; the tail swings at a fly, the tuft after it."""
    for side, up in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", y=twitch(0.05, -20 * up), z=twitch(0.05, 18 * up))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -16, length=0.5))
    curve(anim, "tail_tuft", "rotation", z=twitch(0.15, 30, length=0.6) + twitch(0.85, -20, length=0.5))


def chew(start, end, period=0.6):
    """The jaw drops and closes once a period, from start to end."""
    return between(lambda s: 4 + wave(4, period)(s), start, end)


def browse(mob):
    """Up into the tree (the way in); pulls at the leaves and chews (the loop section: two pulls of
    1.4 s), then down again. Legs and body stay free, so it plays over the walk."""
    anim = mob.animation("browse", 5.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.2, BROWSE, ease="in_out", lag=EARS_LATE)
    t.hold(until=1.4, lag={})
    for start in (1.4, 2.8):
        t.at(start + 0.5, BROWSE_PULL, ease="out").at(start + 1.4, BROWSE, ease="in_out")
    t.at(5.4, REST, ease="in_out", lag=EARS_LATE)
    t.add("jaw", "rotation", x=chew(1.4, 4.2))
    t.write()


def drink(mob):
    """The forelegs step out wide and the neck lowers in one long arc (the way in); sips (the loop
    section: two sips of 1.2 s); then the head swings up fast and the legs come in."""
    anim = mob.animation("drink", 7.2, "once")
    t = Timeline(anim, planted=HIND_LEGS, tolerance=CLOSE)
    t.at(0, REST).at(1.2, SPLAY, ease="in_out").at(2.8, DRINK, ease="in_out", lag=EARS_LATE)
    t.hold(until=3.0, lag={})
    for start in (3.0, 4.2):
        t.at(start + 0.5, SIP, ease="out").at(start + 1.2, DRINK, ease="in_out")
    t.at(6.0, SPLAY, ease="out", lag=EARS_LATE).at(7.0, REST, ease="in_out")
    t.write()


ASLEEP_AT, WAKING_AT = 6.0, 12.0    # the loop section: two breaths of 3 s, the head on the rump


def sleep(mob):
    """Onto the front knees, then the hind end sinks, neck upright; the neck curls back and the head
    lies on the rump (deep sleep, the loop section); the head comes up, the hind end rises first,
    then the front, and a stretch of the neck."""
    anim = mob.animation("sleep", 20.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.4, KNEEL, lag=LATE).at(3.0, LYING_AWAKE, lag=LATE)
    t.hold(until=3.6, lag={})
    t.at(5.6, LYING, ease="in_out", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    w = WAKING_AT
    t.at(w + 1.8, LYING_AWAKE, ease="in_out", lag=LATE)
    t.hold(until=w + 2.4, lag={})
    t.at(w + 4.0, KNEEL).at(w + 5.6, REST, lag=LATE)
    t.at(w + 6.4, STRETCH, lag=LATE)
    t.hold(until=w + 7.0, lag={})
    t.at(w + 7.8, REST, lag=LATE)

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 3), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("ear_left", "rotation", z=twitch(ASLEEP_AT + 3.5, 14))
    t.add("tail", "rotation", z=twitch(ASLEEP_AT + 2.0, 12, length=0.5))
    t.write()
