"""The goblin (the main model).

Size: card 0.6 x 1.1 x 0.5 blocks -> about 10 wide, 18 high, 8 long texels.

Part list (texels, w x h x l):
  leg_right/left    2x7x2 each (6 below the hip, 1 into the body), thin, at the root (the body leans, the legs stand)
  body              torso 6x6x4, belly 4x3x1 on its front, loincloth plane 4x3 hanging in front
    head            skull 8x7x6, nose 2x2x1
      ear_right/left  planes 5x4, from the skull's sides, swept back and up
    arm_right/left  3x9x2 each (3 wide so the club shaft sits centred), hanging to the knees
      club          (in arm_right) shaft 1x1x5 through the hand, end 3x3x5, both centred on the hand
  10 boxes.

Proportion sheet (against the zombie: head 8, body 12, legs 12, arms 12 = 32 high):
  legs 6 = 0.33 of the height (zombie 0.38): short and bent-looking
  torso 6 = 0.33 (zombie 0.38); head 7 = 0.39 (zombie 0.25): the head is big
  arms 9 = 1.5 x the torso (zombie 1.0): hands at the knees
  head 8 wide against the torso's 6 (zombie 8 against 8)
  the body leans 20 degrees forward about the hips; head and arms turn back against it

Signature features: the big head with large swept-back ears, the forward
hunch, the long arms and the club.

Face (front of the skull, 8 wide x 7 high, top row first; B brow, E eye, N nose, M mouth):
  . . . . . . . .   row 0
  . B B . . B B .   row 1   heavy brow over the eyes (texture)
  . E E . . E E .   row 2   eyes 2 wide, columns 1-2 and 5-6, 2 apart
  . . . N N . . .   row 3   nose box 2x2x1, rows 3-4, centred
  . . . N N . . .   row 4
  . M M M M M M .   row 5   wide mouth 6 wide (texture)
  . . . . . . . .   row 6
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

LEAN = 20   # the hunch: degrees the body tips forward about the hips
RUN = {"left": (0.0, 0.4), "right": (0.5, 0.4)}   # a run: each foot down 40 % of the cycle, a short flight

# Poses (offsets from rest). +x tips a part's top backwards, so on a hanging arm it swings the hand forward.
WINDUP = Pose(body=rot(8), head=rot(-6), arm_right=rot(145, 0, -30), arm_left=rot(25, 0, -10),
              ear_right=rot(0, -15, 10), ear_left=rot(0, 15, -10))
STRIKE = Pose(body=rot(-14), head=rot(8), arm_right=rot(45, 0, 5), arm_left=rot(-25, 0, -8),
              ear_right=rot(0, 0, -8), ear_left=rot(0, 0, 8))
LIFT = Pose(body=rot(3), arm_right=rot(50, 0, 40), club=rot(-40))   # the arm swings out sideways first, clear of the big head
POSES = {"lift": LIFT, "windup": WINDUP, "strike": STRIKE}


def build(variant=None):
    mob = Model("goblin")

    leg = Part("leg_right")
    leg_box = leg.add(Box("leg_right", (2, 7, 2))).at((1, 0, -1))
    leg.pivot = (2, 6, 0)   # the hip, 1 texel below the box top: the leg reaches 1 into the body
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 0), rotation=(-LEAN, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 4))).at((-3, 6, -2))
    body.add(Box("belly", (4, 3, 1))).attach(torso, "front", align=["bottom"])
    loincloth = body.add(Part("loincloth"))
    cloth = loincloth.add(Box("loincloth", (4, 3, 0))).attach(torso, "front", align=["bottom"], offset={"bottom": 2},
                                                              inset=-1)
    loincloth.pivot = cloth.point("top")

    head = body.add(Part("head", rotation=(LEAN - 5, 0, 0)))
    skull = head.add(Box("skull", (8, 7, 6))).attach(torso, "top", align=["front"], inset=1, offset={"front": 2})
    head.pivot = skull.point("bottom")
    head.add(Box("nose", (2, 2, 1))).attach(skull, "front", align=["top"], offset={"bottom": 3})
    ear = Part("ear_right", rotation=(0, -55, 15))
    ear_plane = ear.add(Box("ear_right", (5, 4, 0))).attach(skull, "right", align=["top"], offset={"bottom": 1})
    ear.pivot = ear_plane.point("left")
    head.add(ear)
    head.add(mirror(ear))

    arm = Part("arm_right", rotation=(LEAN + 5, 0, 0))
    arm_box = arm.add(Box("arm_right", (3, 9, 2))).attach(torso, "right", align=["top"], offset={"bottom": 1})
    arm.pivot = arm_box.point("top", "left")   # the shoulder, at the torso
    left_arm = mirror(arm)
    club = arm.add(Part("club", rotation=(20, 0, 0)))
    shaft = club.add(Box("club_shaft", (1, 1, 5))).attach(arm_box, "bottom", align=["back"], inset=2,
                                                         offset={"front": 1})
    club.pivot = arm_box.point("bottom", "left")
    club.add(Box("club_end", (3, 3, 5))).attach(shaft, "front", inset=1)
    body.add(arm)
    body.add(left_arm)

    walk(mob)
    idle(mob)
    attack(mob)
    run(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def strides(mob, name, table, swing, length, lean=0):
    """A gait on the two legs; arms swing opposite the legs and late, head and ears after the bob.
    `lean`: degrees the body leans further forward, which swings the loincloth back by as much."""
    anim = mob.animation(name, length, "loop")
    result = gait.walk(mob, anim, table, swing=swing)
    gait.follow(anim, "arm_right", "leg_left", lag=0.04 * length, scale=(0.8, 0, 0), source_axis="x")
    gait.follow(anim, "arm_left", "leg_right", lag=0.04 * length, scale=(0.8, 0, 0), source_axis="x")
    gait.follow(anim, "head", "body", lag=0.06 * length, scale=(-4, 0, 0), source_channel="position", source_axis="y")
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        gait.follow(anim, ear, "body", lag=0.12 * length, scale=(0, 0, 10 * sign), source_channel="position",
                    source_axis="y")
    curve(anim, "loincloth", "rotation", x=lean + swing * 0.55 + wave(swing * 0.25, length / 2, 0.32))   # only forward, furthest out as each knee comes forward
    return anim, result


def walk(mob):
    """Crouched biped walk (behaviour.md, Gait); the body sways to the standing leg."""
    anim, _ = strides(mob, "walk", gait.BIPED_WALK, swing=25, length=1.0)
    curve(anim, "body", "rotation", z=wave(3, 1.0, 0.1), y=wave(4, 1.0, 0.05))


def run(mob):
    """Charge or flee: wider steps, a deeper lean, the body swinging harder."""
    anim, _ = strides(mob, "run", RUN, swing=38, length=0.6, lean=12)
    curve(anim, "body", "rotation", x=-12 + wave(2, 0.3, 0.1), y=wave(6, 0.6, 0.05))


def idle(mob):
    """Standing hunched: breathing, looking around with a quick double look, an ear twitch."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 2), y=1.006 + wave(0.006, 2))   # not z: the belly would push into the flap
    look = wave(25, 8) + between(wave(10, 0.4), 5.6, 6.4, fade=0.1)
    curve(anim, "head", "rotation", x=wave(2, 4, 0.1), y=look)
    curve(anim, "arm_right", "rotation", x=wave(2, 2, 0.15))
    curve(anim, "arm_left", "rotation", x=wave(2, 2, 0.2))
    curve(anim, "ear_right", "rotation", y=twitch(3.1, -20))
    curve(anim, "ear_left", "rotation", y=twitch(6.6, 15))
    curve(anim, "loincloth", "rotation", x=wave(1.5, 4, 0.3))   # a slight sway


def attack(mob):
    """Overhead club swing: wind up leaning back, chop down leaning in, recover."""
    anim = mob.animation("attack", 1.1, "once")
    t = Timeline(anim)
    late = {"ear_right": 0.06, "ear_left": 0.06, "loincloth": 0.08}
    t.at(0, REST).at(0.15, LIFT, ease="in")
    t.at(0.32, WINDUP, ease="out", lag=late)
    t.at(0.47, STRIKE, ease="in", lag=late)
    t.hold(until=0.62)
    t.at(1.0, REST, ease="out", lag=late)
    t.write()
