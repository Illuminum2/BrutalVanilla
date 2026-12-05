"""The Nile crocodile (the main model).

Size: card 3.0 x 0.6 x 0.9 blocks -> about 48 long, 10 high, 14 wide texels.
It stands in the high walk: belly 3 texels off the ground.

Part list (texels, w x h x l):
  body              torso 10x5x16, back 8x1x14 on it, scutes_right/left planes 0x1x14
    head            skull 8x3x7 (5 in front of the torso), snout 6x2x7, nostrils 4x1x2,
                    eye_right/left 2x1x3, upper teeth: two side planes 0x1x7, front plane 6x1
      jaw           jaw_back 8x2x6 (1 inside the torso), jaw_front 4x2x6, lower teeth: two side planes 0x1x6, front plane 4x1
        tongue      plane 2x0x7, resting 4 degrees up
    front_leg_right/left  4x5x4 each
    hind_leg_right/left   4x6x4 each
    tail            6x5x7, crest planes 0x1x7 right and left
      tail_mid      4x4x7, crest plane 0x2x6
        tail_tip    2x3x9, crest plane 0x2x8
  17 boxes and 12 planes. A signature mob: the jaws and the tail take most of them.

Proportion sheet (against the body length 16):
  head 12 long in front of the torso = 0.75; long for a vanilla head, as the wedge is the signature
  skull width 8 = 0.8 of the body's 10
  tail 20 long behind the torso = 1.25: "as long as the body" and a little more
  leg 5 and 6 high, 3 visible below the belly = 0.19: low on the ground
  back top 9 (scutes 10), head top 7 (eyes 8): the head is carried below the back

Signature features: flat wedge head with teeth, two rows of back scutes, long deep tail.

Face (front, 8 wide, top row first; E eye bump, N nostrils, S snout, T teeth, J jaw):
  E E . . . . E E   y 7   eye bumps on the skull's outer edges, 4 apart
  # # N N N N # #   y 6   skull 8 wide; nostrils 4 wide on the snout's tip
  # S S S S S S #   y 5   snout 6 wide, 7 long
  # S S S S S S #   y 4
  # T T T T T T #   y 3   upper teeth hang outside the narrower jaw
  # # J J J J # #   y 2   jaw 4 wide in front, 8 at the cheeks
"""

import math

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Offsets from rest. +x raises the front of a part and swings a leg's foot forward; -x opens
# the jaw; on a right leg +z spreads the foot outward.
HIPS = (0, 6, 5)      # the hind legs' pivots
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
DROP = 3              # from the high walk down to the belly on the ground
GAIT = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}

GATHER = Pose(body=pos(0, -0.8, 1.5), head=rot(-3), tail=rot(0, 4),
              front_leg_right=pos(0, 0.8, 0), front_leg_left=pos(0, 0.8, 0))
STRIKE = Pose(body=rot(5, about=HIPS) + pos(0, 0, -3.5), head=rot(12), jaw=rot(-34),
              front_leg_right=rot(18), front_leg_left=rot(14), tail=rot(0, -6), tail_mid=rot(0, -8), tail_tip=rot(0, -10))
SNAP = Pose(body=pos(0, -0.5, -3.5), head=rot(3), front_leg_right=pos(0, 0.5, 0), front_leg_left=pos(0, 0.5, 0),
            tail=rot(0, 5), tail_mid=rot(0, 8), tail_tip=rot(0, 10))
STEP_BACK = Pose(body=pos(0, 0, -1.5), front_leg_right=rot(6) + pos(0, 1, 0), front_leg_left=rot(-4) + pos(0, 1, 0))
HISS = Pose(body=rot(5, about=HIPS), head=rot(16), jaw=rot(-30), tail=rot(-4, 5), tail_mid=rot(0, 8), tail_tip=rot(0, 10))
# Flat on the bank: the belly down, the legs spread, the jaws a little open (the lower one on the ground).
_FLAT_RIGHT = Pose(front_leg_right=rot(0, 0, 75) + pos(0, 1.25, 0), hind_leg_right=rot(0, 0, 78) + pos(0, 0.25, 0))
FLAT = Pose(body=pos(0, -DROP, 0), head=rot(1) + pos(0, 1.05, 0), jaw=rot(-1), tail=rot(0, 2), tail_mid=rot(0, 5),
            tail_tip=rot(0, 8) + pos(0, 1.05, 0)) | _FLAT_RIGHT | _FLAT_RIGHT.mirrored()
ASLEEP = FLAT | Pose(head=rot(9) + pos(0, 1.05, 0), jaw=rot(-9))
YAWN = FLAT | Pose(head=rot(22) + pos(0, 1.05, 0), jaw=rot(-22))
BITE = Pose(head=rot(7), jaw=rot(-14))
TOSS = Pose(body=rot(4, about=HIPS), head=rot(24), jaw=rot(-22))
TUCKED = Pose(**{leg: rot(-78) for leg in LEGS}, jaw=rot(-6))
POSES = {"gather": GATHER, "strike": STRIKE, "snap": SNAP, "hiss": HISS, "flat": FLAT, "asleep": ASLEEP, "yawn": YAWN,
         "bite": BITE, "toss": TOSS, "tucked": TUCKED}
DASH = {"hind_left": (0.0, 0.5), "fore_right": (0.0, 0.5), "hind_right": (0.5, 0.5), "fore_left": (0.5, 0.5)}


def build(form=None):
    """The main model, or with form="old" the old crocodile: a head 2 texels broader (snout 6 -> 8, skull 8 -> 10)."""
    mob = Model("crocodile")
    w = 1 if form == "old" else 0                     # texels added on each side of the head

    body = mob.add(Part("body", pivot=(0, 6, 0)))
    torso = body.add(Box("torso", (10, 5, 16))).at((-5, 3, -8))
    body.add(Box("back", (8, 1, 14))).at((-4, 8, -7))
    body.add(Box("scutes_right", (0, 1, 14))).at((2, 9, -7))
    body.add(Box("scutes_left", (0, 1, 14))).at((-2, 9, -7))

    head = body.add(Part("head", pivot=(0, 6, -7)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (8 + 2 * w, 3, 7))).at((-4 - w, 4, -13))
    snout = head.add(Box("snout", (6 + 2 * w, 2, 7))).attach(skull, "front", align=["bottom"])
    head.add(Box("nostrils", (4, 1, 2))).attach(snout, "top", align=["front"])
    head.add(Box("eye_right", (2, 1, 3))).attach(skull, "top", align=["right", "front"], offset={"back": 1})
    head.add(Box("eye_left", (2, 1, 3))).attach(skull, "top", align=["left", "front"], offset={"back": 1})
    head.add(Box("upper_teeth_right", (0, 1, 7))).at((3 + w, 3, -20))
    head.add(Box("upper_teeth_left", (0, 1, 7))).at((-3 - w, 3, -20))
    head.add(Box("upper_teeth_front", (6 + 2 * w, 1, 0))).at((-3 - w, 3, -20))

    jaw = head.add(Part("jaw", pivot=(0, 4, -8)))     # the jaw joint, at the back of the skull
    jaw.add(Box("jaw_back", (8 + 2 * w, 2, 6))).at((-4 - w, 2, -13))
    jaw.add(Box("jaw_front", (4 + 2 * w, 2, 6))).at((-2 - w, 2, -19))
    # A thin plane on the jaw, its tip raised a little, hidden while the mouth is shut (notes 2 and 3).
    tongue = jaw.add(Part("tongue", pivot=(0, 4, -8), rotation=(4, 0, 0)))
    tongue.add(Box("tongue", (2, 0, 7))).at((-1, 4, -15))
    # Inside the snout while the mouth is shut, as the real lower teeth sit in the upper jaw.
    jaw.add(Box("lower_teeth_right", (0, 1, 6))).at((2 + w, 4, -19))
    jaw.add(Box("lower_teeth_left", (0, 1, 6))).at((-2 - w, 4, -19))
    jaw.add(Box("lower_teeth_front", (4 + 2 * w, 1, 0))).at((-2 - w, 4, -19))

    for name, height, z in (("front_leg", 5, -7), ("hind_leg", 6, 3)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (4, height, 4))).at((3, 0, z))   # 2 texels outside the torso
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    # Each tail part starts a texel inside the one before it and sits a little lower.
    tail = body.add(Part("tail", pivot=(0, 6, 8)))
    tail.add(Box("tail", (6, 5, 7))).at((-3, 4, 7))
    tail.add(Box("tail_crest_right", (0, 1, 7))).at((2, 9, 7))
    tail.add(Box("tail_crest_left", (0, 1, 7))).at((-2, 9, 7))
    mid = tail.add(Part("tail_mid", pivot=(0, 5, 14)))
    mid.add(Box("tail_mid", (4, 4, 7))).at((-2, 3, 13))
    mid.add(Box("tail_mid_crest", (0, 2, 6))).at((0, 7, 14))
    tip = mid.add(Part("tail_tip", pivot=(0, 4, 20)))
    tip.add(Box("tail_tip", (2, 3, 9))).at((-1, 2, 19))
    tip.add(Box("tail_tip_crest", (0, 2, 8))).at((0, 5, 20))

    walk(mob)
    idle(mob)
    swim(mob)
    attack(mob)
    hiss(mob)
    run(mob)
    eat_ground(mob)
    death_roll(mob)
    fall_asleep(mob)
    sleep(mob)
    wake_up(mob)

    name = f"crocodile_{form}" if form else "crocodile"
    mob.add_texture(name, texture.paint(mob, old=form == "old"))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, old=form == "old"))
    return mob


def walk(mob):
    """The high walk: hind foot, then the fore foot of the same side; the tail is a late wave."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, GAIT, swing=20, body=gait.body_motion(roll=1.2, yaw=1.5, heave=0.15, sway=0.1))
    curve(anim, "head", "rotation", y=wave(2, 1.2, 0.45), z=wave(1, 1.2, 0.5))
    curve(anim, "tail", "rotation", y=wave(5, 1.2, -0.1))
    curve(anim, "tail_mid", "rotation", y=wave(7, 1.2, -0.25))
    curve(anim, "tail_tip", "rotation", y=wave(9, 1.2, -0.4))
    return result


def idle(mob):
    """Basking: belly down, legs spread; the upper head lifts while the lower jaw stays on the ground."""
    anim = mob.animation("idle", 10.0, "loop")
    gape = lambda t: 10 - 9 * math.cos(2 * math.pi * t / 10)     # 1 to 19 degrees and back
    curve(anim, "body", "position", y=-DROP)
    curve(anim, "body", "scale", x=1.008 + wave(0.008, 2.5))     # the flanks breathe
    curve(anim, "head", "position", y=1.05)                      # the jaw lies on the ground, not in it
    curve(anim, "head", "rotation", x=gape, y=wave(1, 5))
    curve(anim, "jaw", "rotation", x=lambda t: -gape(t))
    curve(anim, "tail_tip", "position", y=1.05)
    curve(anim, "tail", "rotation", y=2 + wave(1, 10))
    curve(anim, "tail_mid", "rotation", y=5 + wave(2, 10, -0.15))
    curve(anim, "tail_tip", "rotation", y=8 + wave(4, 5, -0.3))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"front_leg_{side}", "rotation", z=75 * sign)
        curve(anim, f"front_leg_{side}", "position", y=1.25)
        curve(anim, f"hind_leg_{side}", "rotation", z=78 * sign)
        curve(anim, f"hind_leg_{side}", "position", y=0.25)


def swim(mob):
    """The tail sweeps as a wave that grows to its tip; the legs lie back against the body."""
    anim = mob.animation("swim", 1.6, "loop")
    curve(anim, "body", "rotation", y=wave(3, 1.6, 0.5))
    curve(anim, "head", "rotation", x=2, y=wave(3, 1.6, 0))      # steady: against the body's sway
    curve(anim, "tail", "rotation", y=wave(10, 1.6, 0))
    curve(anim, "tail_mid", "rotation", y=wave(16, 1.6, -0.15))
    curve(anim, "tail_tip", "rotation", y=wave(20, 1.6, -0.3))
    for i, leg in enumerate(LEGS):
        curve(anim, leg, "rotation", x=-78 + wave(3, 1.6, 0.25 * i))


def attack(mob):
    """A short pull back, a burst forward with the mouth wide, a snap, a step back."""
    anim = mob.animation("attack", 1.6, "once")
    late = {"tail": 0.06, "tail_mid": 0.1, "tail_tip": 0.14}
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.3, GATHER)
    t.at(0.46, STRIKE, ease="out", lag=late)
    t.at(0.58, SNAP, ease="in", lag=late)
    t.hold(until=0.95)
    t.at(1.2, STEP_BACK)
    t.at(1.5, REST, lag={"tail_tip": 0.05})
    return t.write()


def hiss(mob):
    """Front raised on all four feet, mouth wide and trembling, the tail tip flicking."""
    anim = mob.animation("hiss", 3.0, "once")
    t = Timeline(anim, planted=LEGS)
    t.at(0, REST)
    t.at(0.5, HISS, ease="overshoot", amount=0.06, lag={"tail": 0.08, "tail_mid": 0.14, "tail_tip": 0.2})
    t.hold(until=2.4, lag={})
    t.at(2.95, REST)
    t.add("jaw", "rotation", x=between(wave(1.5, 0.25), 0.7, 2.3))
    t.add("head", "rotation", y=between(wave(3, 1.6), 0.7, 2.3))
    t.add("tail_tip", "rotation", y=between(wave(9, 0.8), 0.8, 2.3))
    return t.write()


def run(mob):
    """A short dash in the high walk: diagonal legs together, the tail whipping behind."""
    anim = mob.animation("run", 0.6, "loop")
    result = gait.walk(mob, anim, DASH, swing=19, body=gait.body_motion(yaw=2, heave=0.2))
    curve(anim, "head", "rotation", x=3, y=wave(2, 0.6, 0.45))
    curve(anim, "tail", "rotation", y=wave(7, 0.6, -0.1))
    curve(anim, "tail_mid", "rotation", y=wave(10, 0.6, -0.25))
    curve(anim, "tail_tip", "rotation", y=wave(12, 0.6, -0.4))
    return result


def eat_ground(mob):
    """Bites at the ground, then swallows with the head tossed back, twice."""
    anim = mob.animation("eat_ground", 4.4, "once")
    t = Timeline(anim, planted=LEGS)
    t.at(0, REST).at(0.5, BITE)
    t.at(1.1, TOSS, ease="out").hold(until=1.7)
    t.at(2.2, BITE)
    t.at(2.8, TOSS, ease="out").hold(until=3.4)
    t.at(4.2, REST).hold(until=4.4)
    snap = lambda s: 5 + 5 * math.sin(2 * math.pi * s / 0.3)
    t.add("jaw", "rotation", x=between(snap, 1.1, 1.7) + between(snap, 2.8, 3.4))
    return t.write()


def death_roll(mob):
    """Two turns about its length in the water, the legs tucked back, the tail trailing."""
    anim = mob.animation("death_roll", 2.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.4, TUCKED)
    t.at(2.0, TUCKED | Pose(body=rot(0, 0, 720)))
    t.at(2.4, Pose(body=rot(0, 0, 720)))                          # two whole turns: the rest pose again
    t.add("tail", "rotation", y=between(wave(8, 0.8), 0.4, 2.0))
    t.add("tail_mid", "rotation", y=between(wave(12, 0.8, -0.15), 0.4, 2.0))
    t.add("tail_tip", "rotation", y=between(wave(16, 0.8, -0.3), 0.4, 2.0))
    return t.write()


def fall_asleep(mob):
    """Sinks onto the belly, the legs slide out, the jaws open a little. Ends where sleep starts."""
    anim = mob.animation("fall_asleep", 3.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.6, FLAT)
    t.at(2.7, ASLEEP).hold(until=3.0)
    return t.write()


def sleep(mob):
    """Flat on the bank with the jaws gaping: slow breathing, a flick of the tail's tip."""
    anim = mob.animation("sleep", 8.0, "loop")
    t = Timeline(anim)
    t.at(0, ASLEEP).hold(until=8.0)
    t.add("head", "rotation", x=wave(0.8, 4))
    t.add("jaw", "rotation", x=wave(-0.8, 4))
    t.add("tail_tip", "rotation", y=twitch(5.0, 6, length=0.8))
    return t.write()


def wake_up(mob):
    """A wide yawn flat on the ground, a slow look round, then it lifts itself onto its legs."""
    anim = mob.animation("wake_up", 6.0, "once")
    t = Timeline(anim)
    t.at(0, ASLEEP).at(1.2, YAWN).hold(until=1.8)
    t.at(2.6, FLAT).hold(until=3.6)
    t.at(5.4, REST).hold(until=6.0)
    t.add("head", "rotation", y=between(wave(6, 1.0), 2.6, 3.6))
    return t.write()
