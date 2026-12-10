"""The lion (the main model: the adult male).

Size: card 2 x 1.2 x 0.7 blocks -> about 32 long, 19 high, 11 wide texels. A real male lion is
about 1.7-2.5 m head and body (tail not counted), 1.2 m at the shoulder; the bear (2 m real) is 33
long here, so the lion stays near 32. Measured: 12 wide (the mane), 20 to the mane top (21 to the
ear tips), 33 long without the tail.

Part list (texels, w x h x l):
  body              chest 10x9x12 (y 9..18), rump 10x8x11 (y 10..18: the belly tucked up 1 at the
                    loins); chest_mane 12x11x7 over the shoulders and down the chest (y 9..20)
    head            skull 8x7x6 (y 12..19), muzzle 6x3x3 (the broad nose), carried low at the shoulder line
      jaw           the lower jaw 4x2x3 under the muzzle, visible at rest; opens for roar, bite, yawn
      mane          12x12x5 round the back of the skull: the face sticks out 3 + the muzzle 3; it hangs
                    1 below the chest as a throat beard (y 8..20)
      ear_right/left  2x2x1 round ears on the skull's top corners, in front of the mane
    front_leg_right/left  plain columns 4x10x4, flush with the body's sides
    hind_leg_right/left   plain columns 4x11x4 (1 into the tucked rump)
    tail            2x2x8, hanging back and down from the rump's top back edge
      tail_tip      2x2x8, 2 into the tail and bending further down about the middle of that
                    overlap, so the bend shows no gap (note 2); the dark tuft 2x3x4 at its end,
                    as wide as the tail and 1 fuller below (note 4: the 4x4x3 tuft looked bulky)
  16 boxes, as the bear.

Proportion sheet (against the body length 23 = chest 12 + rump 11; the closest mobs: bear, lynx):
  head 9 long (skull 6 + muzzle 3) = 0.39 of the body (bear 0.38, lynx 0.58); skull 8 wide on the 10-wide body
  legs 10 below the body = 0.43 of its length (bear 0.40, lynx 0.5); 4x4 = 0.4 of the body width
    (bear 6/14 = 0.43, lynx 3/8 = 0.38)
  back 18; the mane 2 above it at the shoulders; head top 19, ears 21

Signature features: the mane round head, neck and chest; the long, level, low body on straight
legs; the tail with its dark tuft. Spots, the pale belly and the black ear backs are painted.

Face (front of the skull, 8 wide x 7 high, top row first; E eye, M muzzle, J jaw below it):
  . . . . . . . .   y 18
  . E . . . . E .   y 17   eyes at x -3 and +2 (columns 1 and 6), 4 apart
  . . . . . . . .   y 16   (the muzzle's top row in front: the nose bridge)
  . M M M M M M .   y 15   muzzle 6 wide, centred, rows y 13..15, 3 long
  . M M M M M M .   y 14
  . M M M M M M .   y 13
  . . . . . . . .   y 12   the skull's bottom row; the jaw 4 wide below it, y 11..12, in front of the skull
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so a form can change them (female: no mane; young: a big head on short legs).
BODY_W = 10
CHEST = (BODY_W, 9, 12)
RUMP = (BODY_W, 8, 11)
LEG_FRONT = (4, 10, 4)
LEG_HIND = (4, 11, 4)
SKULL = (8, 7, 6)
MUZZLE = (6, 3, 3)
JAW = (4, 2, 3)
MANE = (12, 12, 5)
CHEST_MANE = (12, 11, 7)
EAR = (2, 2, 1)
TAIL, TAIL_TIP, TUFT = (2, 2, 8), (2, 2, 8), (2, 3, 4)
TIP_OVERLAP = 2   # texels of the tip inside the tail: the bend's pivot is in the middle of them
TAIL_DROOP, TIP_BEND = 48, 12   # degrees: the tail hangs back and down, its tip bends a little further (note 5: a flatter bend)
TAIL_ROOT_DROP = 2   # note 5: the root 2 below the rump's top edge


def build(form=None):
    mob = Model("lion")

    body = mob.add(Part("body", pivot=(0, 14, 0)))
    chest = body.add(Box("chest", CHEST)).at((-BODY_W // 2, 9, -12))
    rump = body.add(Box("rump", RUMP)).attach(chest, "back", align=["top"])
    body.add(Box("chest_mane", CHEST_MANE)).at((-CHEST_MANE[0] // 2, 9, -13))

    head = body.add(Part("head", pivot=(0, 16, -12)))   # the neck, at the chest's front face
    skull = head.add(Box("skull", SKULL)).at((-SKULL[0] // 2, 12, -19))
    muzzle = head.add(Box("muzzle", MUZZLE)).attach(skull, "front", offset={"top": -1})
    jaw = head.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", JAW)).attach(muzzle, "bottom", align=["front"], inset=0)
    jaw.pivot = jaw_box.point("top", "back")

    mane = head.add(Part("mane"))
    mane_box = mane.add(Box("mane", MANE)).at((-MANE[0] // 2, 8, -16))
    mane.pivot = mane_box.point("top", "back")

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", EAR)).attach(skull, "top", align=["right", "front"], offset={"back": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", LEG_FRONT)).attach(chest, "bottom", align=["right", "front"],
                                                                 inset=1, offset={"back": 1})
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", LEG_HIND)).attach(rump, "bottom", align=["right", "back"],
                                                              inset=1, offset={"front": 1})
    hind.pivot = column.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_DROOP, 0, 0)))
    root = tail.add(Box("tail", TAIL)).attach(rump, "back", align=["top"], inset=1, offset={"bottom": TAIL_ROOT_DROP})
    tail.pivot = root.point("top", "front")
    tip = tail.add(Part("tail_tip", rotation=(TIP_BEND, 0, 0)))
    tip_box = tip.add(Box("tail_tip", TAIL_TIP)).attach(root, "back", inset=TIP_OVERLAP)
    front = tip_box.point("front")
    tip.pivot = (front[0], front[1], front[2] + TIP_OVERLAP // 2)
    tip.add(Box("tuft", TUFT)).attach(tip_box, "back", align=["top"], inset=2)   # as wide as the tail, 1 fuller below (note 4)

    for animate in (walk, run, stalk, breathe, sway, gestures, roar, attack, pounce, eat_ground, sleep):
        animate(mob)

    mob.add_texture("lion", texture.paint(mob))
    mob.add_texture("lion_blink", texture.paint(mob, blink=True))
    return mob


# ---------------------------------------------------------------------------------------------------
# Animations (behaviour.md). +x rotation tips a part's top backwards: on a leg hanging below its pivot
# it swings the foot forward; on the body, the head and the jaw it lifts the front (negative: nose
# down, jaw open).

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
LION_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a rotary gallop: the hind feet one after the other, then the fore feet the other way
# round (right, then left), each down 30 %; it begins with the left hind foot like the walk.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.08, 0.3), "fore_right": (0.42, 0.3), "fore_left": (0.52, 0.3)}
WALK_T, RUN_T = 1.2, 0.5   # seconds per cycle
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_LEGS = ("hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 11, 8)    # the hind legs' pivots
FRONT_HIPS = (0, 10, -9)  # the front legs' pivots
# Passive parts arrive a little after the rest: ears, mane, the tail and later its tip.
LATE = {"ear_right": 0.05, "ear_left": 0.05, "mane": 0.06, "tail": 0.1, "tail_tip": 0.18}


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


# Roar: the head lowered and pushed forward, the ears back a little, the belly drawn in.
ROARING = Pose(head=rot(-12) + pos(0, -0.6, -0.8), jaw=rot(-14), mane=rot(-3), ear_right=rot(12), ear_left=rot(12),
               body=pos(0, -0.3, 0))

# Attack: up on the hind legs, forepaws raised and reaching, the mouth open; then down hard, paws and bite.
REAR_UP = Pose(body=rot(26, about=HIND_HIPS), head=rot(-18), jaw=rot(-22), mane=rot(4), ear_right=rot(20),
               ear_left=rot(20), tail=rot(-15)) | legs(front=rot(55))
STRIKE = Pose(body=rot(-4, about=HIND_HIPS), head=rot(-22) + pos(0, -0.5, -1), jaw=rot(-26), ear_right=rot(22),
              ear_left=rot(22), tail=rot(-8)) | legs(front=rot(22))
BITE = Pose(body=rot(-4, about=HIND_HIPS), head=rot(-26) + pos(0, -0.8, -1.2), jaw=rot(-2), ear_right=rot(22),
            ear_left=rot(22), tail=rot(-8)) | legs(front=rot(18))

# Pounce (the lynx's, scaled to legs 10 long instead of 7): gather low, the legs drawn up into the
# body as bent knees; push off; fly with the forelegs reaching; land on the forepaws.
CROUCH = Pose(body=pos(0, -2.2, 1), head=rot(4) + pos(0, -1.2, 0), ear_right=rot(-10), ear_left=rot(-10),
              tail=rot(12)) | legs(rot(6.5) + pos(0, 2.4, 0), rot(6.5) + pos(0, 2.4, 0))
LEAP = Pose(body=rot(16, about=HIND_HIPS), head=rot(-12), ear_right=rot(15), ear_left=rot(15),
            tail=rot(-25), tail_tip=rot(-10)) | legs(rot(55), rot(-30))
AIR = Pose(body=rot(4, about=(0, 14, 0)), head=rot(-8), ear_right=rot(15), ear_left=rot(15),
           tail=rot(-30), tail_tip=rot(-12)) | legs(rot(50), rot(-35))
REACH = Pose(body=rot(-8, about=(0, 14, 0)), head=rot(4), jaw=rot(-14), ear_right=rot(12), ear_left=rot(12),
             tail=rot(-20), tail_tip=rot(-8)) | legs(rot(32), rot(-28))
LAND = Pose(body=rot(-7, about=FRONT_HIPS), head=rot(-8), jaw=rot(-10), ear_right=rot(8), ear_left=rot(8),
            tail=rot(5)) | legs(rot(8), rot(-12))
LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 6, 2.0, 2.5   # texels, seconds

# Eating: crouched over the kill, the front low, the head down at it.
# The mane swings forward against the head tilt and the head reaches further out (note 6), so the
# lower edge of the mane and the skull stay clear of the chest and the forelegs.
FEEDING = Pose(body=pos(0, -2, 0) + rot(-6, about=HIND_HIPS), head=rot(-40) + pos(0, -1.5, -2), mane=rot(12),
               ear_right=rot(6), ear_left=rot(6), tail=rot(8)) | legs(pos(0, 2, 0), pos(0, 2, 0))

# Sleep: down onto the belly (the forelegs forward, the hind legs folded forward along the flanks),
# then rolled onto the left side with the legs out to the right; up again through the belly pose.
LOOK_DOWN = Pose(head=rot(-14))
LYING = Pose(body=pos(0, -9, 0), head=rot(-4), tail=rot(30, 30, 0)) | legs(
    rot(90) + pos(0, 1, 0), rot(90) + pos(0, 1, 0))
ON_SIDE = Pose(body=pos(0, -9, 0) + rot(0, 0, 78), head=rot(-6, 0, -8), tail=rot(20, 0, 30), tail_tip=rot(10),
               ear_right=rot(6), ear_left=rot(6)) | legs(rot(18), rot(-14))
SLEEPING = ON_SIDE | Pose(head=rot(-8, 0, -12), jaw=rot(-1))
STRETCH = Pose(body=rot(-14, about=HIND_HIPS), head=rot(16), jaw=rot(-30), ear_right=rot(14), ear_left=rot(14),
               tail=rot(-25)) | legs(rot(70), rot(12))
POSES = {"roaring": ROARING, "rear_up": REAR_UP, "strike": STRIKE, "bite": BITE, "crouch": CROUCH, "leap": LEAP,
         "air": AIR, "reach": REACH, "land": LAND, "feeding": FEEDING, "lying": LYING, "on_side": ON_SIDE,
         "sleeping": SLEEPING, "stretch": STRETCH}


def _warn(name, result):
    """Print the gait tool's warnings while building (none is expected)."""
    for line in result.lines():
        if "warning" in line:
            print(f"{name}: {line}")


def walk(mob):
    """Slow lateral-sequence cat walk with weight: the shoulders roll and the body sinks onto each
    fore foot; the head stays low and level, turning softly with the shoulders a little late; the
    mane bounces after the head, the tail sways and its tip follows later."""
    anim = mob.animation("walk", WALK_T, "loop")
    result = gait.walk(mob, anim, LION_WALK, swing=18,
                       body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3, sway=0.2))
    half = WALK_T / 2
    curve(anim, "head", "rotation", x=wave(-0.8, half, -0.05) + wave(1.0, half, -0.15), y=wave(3, WALK_T, -0.1),
          z=wave(-1, WALK_T, -0.05))
    curve(anim, "mane", "rotation", x=wave(2, half, -0.2))
    curve(anim, "tail", "rotation", z=wave(6, WALK_T, -0.25), x=wave(3, half, -0.25))
    curve(anim, "tail_tip", "rotation", z=wave(8, WALK_T, -0.4))
    _warn("walk", result)
    return result


def run(mob):
    """The rotary gallop: head low and forward, ears back, the tail streaming out behind, its tip
    whipping; head and mane rock with the bounds."""
    anim = mob.animation("run", RUN_T, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=24, body=gait.body_motion(heave=0.25))
    half = RUN_T / 2
    curve(anim, "head", "rotation", x=-8 + wave(-4, half, -0.05))
    curve(anim, "mane", "rotation", x=wave(4, half, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=18 + wave(3, half, -0.15))
    curve(anim, "tail", "rotation", x=-28 + wave(6, half, -0.2))
    curve(anim, "tail_tip", "rotation", x=-10 + wave(10, half, -0.35))
    _warn("run", result)
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body lower and nose down, the head below the shoulders
    and forward, the tail low with its tip twitching, the ears forward."""
    anim = mob.animation("stalk", 2.0, "loop")
    result = gait.walk(mob, anim, LION_WALK, swing=12,
                       body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3))
    _warn("stalk", result)
    curve(anim, "head", "position", y=-1.5)   # down only: forward would open a gap at the chest mane
    curve(anim, "head", "rotation", x=-3 + wave(-0.4, 1.0, -0.05))
    curve(anim, "tail", "rotation", x=10 + wave(1, 1.0, -0.2))
    curve(anim, "tail_tip", "rotation", z=wave(10, 0.5, -0.3))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)


def breathe(mob):
    """Breathing (the Ambients table's large row): the body widens 0 to 2 % and rises a third as much,
    one breath in 2.5 s; the mane rocks a little with it."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))
    curve(anim, "mane", "rotation", x=wave(0.8, 2.5, -0.1))


def sway(mob):
    """Standing at ease: the heavy head drifts a little to each side and nods, the mane after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1, 2.0, 0.3), z=wave(1, 8.0, 0.05))
    curve(anim, "mane", "rotation", x=wave(1, 4.0, 0.0), z=wave(1, 8.0, -0.05))


def gestures(mob):
    """Short flicks from rest to rest, played at random: a round ear flicks back and out; the tail
    swishes to one side and back, the tufted tip later and wider."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 18, length=0.6) + twitch(0.75, -10, length=0.5))
    curve(anim, "tail_tip", "rotation", z=twitch(0.2, 28, length=0.6) + twitch(0.85, -16, length=0.5))


def roar(mob):
    """The roar: the head goes low and forward, the belly drawn in (the way in); then the roaring
    grunts, the jaw opening wide on each, the belly pumping and the head pushing with it (the loop
    section, five grunts); the jaw closes and the head comes back up (the way out)."""
    anim = mob.animation("roar", 3.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.42, ROARING, lag={"mane": 0.06, "ear_right": 0.05, "ear_left": 0.05})   # all there by 0.48
    t.hold(until=3.0, lag={})
    t.at(3.5, REST, ease="in_out", lag={"mane": 0.06, "ear_right": 0.05, "ear_left": 0.05})
    grunts = lambda f: between(f, 0.4, 3.1, fade=0.1)   # full strength over the whole loop 0.5..3.0
    t.add("jaw", "rotation", x=grunts(wave(-12, 0.5, 0.0) - 12))
    t.add("head", "rotation", x=grunts(wave(-3, 0.5, -0.05)))
    t.add("body", "scale", x=grunts(wave(-0.02, 0.5, 0.05)))
    t.add("mane", "rotation", x=grunts(wave(-2, 0.5, -0.15)))
    return t.write()


def attack(mob):
    """The hit at the end of a rush: up on the hind legs with the forepaws raised and the mouth
    open, then down hard, both forepaws striking and the bite closing (the hit), back to its feet."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, planted=HIND_LEGS, ground=True, loose=("tail", "tail_tip"),
                 tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.3, REAR_UP, ease="out", lag={"mane": 0.04, "tail": 0.06, "tail_tip": 0.1})
    t.at(0.48, STRIKE, ease="in", lag={})                         # speeds up into the strike
    t.at(0.56, BITE, ease="out", lag={})
    t.hold(until=0.68, lag={})
    t.at(1.15, REST, ease="in_out", lag={"mane": 0.04, "ear_right": 0.04, "ear_left": 0.04})
    return t.write()


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """The end of a stalk: gather low, the hind end treading (the loop section), push off, fly with
    the forelegs reaching, land on the forepaws, settle back to rest."""
    anim = mob.animation("pounce", 3.3, "once")
    t = Timeline(anim, ground=True, loose=("tail", "tail_tip"), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, CROUCH, lag={"ear_right": 0.04, "ear_left": 0.04, "tail": 0.05, "tail_tip": 0.08})   # all there by 0.58
    t.hold(until=1.8, lag={})
    t.at(TAKEOFF, LEAP, ease="in", lag={"tail": 0.05, "tail_tip": 0.08})   # the push: fast out of the crouch
    t.at(2.2, AIR, lag={}).at(2.38, REACH, lag={})
    t.at(TOUCHDOWN, LAND, ease="in", lag={})                              # comes down onto the forepaws
    t.at(3.05, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc)
    t.add("body", "rotation", y=between(wave(2, 0.3), 0.45, 1.95, fade=0.1))   # the hind end treading, full over the loop
    t.add("tail_tip", "rotation", y=between(wave(12, 0.3, -0.1), 0.45, 1.95, fade=0.1))
    return t.write()


def eat_ground(mob):
    """Crouched over the kill: the head down at it, tearing tugs up and back with a twist, chewing
    with the jaw (the loop section, four tugs), then up again and a lick of the lips."""
    anim = mob.animation("eat_ground", 4.8, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.7, FEEDING, lag=LATE)
    t.hold(until=4.0, lag={})
    t.at(4.6, REST, lag={"mane": 0.06, "ear_right": 0.05, "ear_left": 0.05, "tail": 0.08})
    held = lambda f: between(f, 0.8, 4.0, fade=0.2)   # full from 1.0 to 3.8: the loop, two head twists
    t.add("head", "rotation", x=held(wave(6, 0.7, -0.25) + 6), y=held(wave(4, 0.7)), z=held(wave(8, 1.4)))
    t.add("jaw", "rotation", x=held(wave(5, 0.35) - 5))
    return t.write()


def sleep(mob):
    """Lies down (the way in): a look at the spot, down onto the belly, then rolls onto its left side,
    the legs out. Asleep (the loop section): slow deep breaths, one in 3 s, an ear twitch and a flick
    of the tail tip. The way out: it rolls back onto the belly and lifts the head, gets up (the card's
    hurry stretch), stretches the forelegs far forward with a wide yawn."""
    anim = mob.animation("sleep", 16.5, "once")
    t = Timeline(anim, ground=True, loose=("tail", "tail_tip"), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, LOOK_DOWN)
    t.at(2.0, LYING, ease="in_out", lag=LATE)                        # down onto the belly
    t.at(3.4, ON_SIDE, ease="in_out", lag=LATE)                      # rolls onto its side
    t.at(4.0, SLEEPING, lag=LATE)
    t.hold(until=10.0, lag={})                                       # asleep: two rounds of three breaths
    t.at(11.0, ON_SIDE, ease="out", lag={})                          # wakes
    t.at(12.2, LYING, ease="in_out", lag=LATE)                       # rolls back, the head up
    t.at(13.6, REST, ease="in_out", lag=LATE)                        # gets up: stands at 13.8
    t.hold(until=14.0, lag={})
    t.at(14.8, STRETCH, ease="in_out", lag=LATE)                     # the stretch and the yawn
    t.hold(until=15.3, lag={})
    t.at(16.2, REST, ease="in_out", lag=LATE)
    t.add("body", "scale", x=between(wave(0.025, 3.0, 0.125), 4.0, 10.0))        # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(0.8, 3.0, 0.025), 4.0, 10.0))
    t.add("ear_left", "rotation", x=twitch(5.6, 14))
    t.add("tail_tip", "rotation", z=twitch(7.8, 16))
    return t.write()
