"""The ocelot: a slender, low cat with a long tail held low; the detail (blotch chains, pale ear
spots, the pale chin and belly, the dark tail rings) is painted.

Size: card 1 x 0.55 x 0.35 blocks (length without the tail x height to the back x width)
-> about 16 long, 9 high, 6 wide texels. A real ocelot is about 0.65 of a lynx (body 70-90 cm
against 80-130, shoulder 40-50 cm against 60-75); our lynx is 18 long (head and body), back at 13,
so the ocelot's back at 9 and 16 long fit that.

Part list (texels, w x h x l):
  body              one box 6x5x11, y 4..9, a level back
    head            6x5x4, y 6..11, 1 into the body's front, its top 2 above the back; muzzle 4x2x1 at its bottom
      ear_right/left  2x2x1 on the head's top outer corners, short and rounded (the corners painted)
    front_leg_right/left, hind_leg_right/left  plain columns 2x5x2, 4 below the body, flush with its sides and ends
    tail            2x2x9, from the body's top back edge, hanging back and down 45 deg
  10 boxes.

Proportion sheet (against the body length 11; the closest mobs: lynx, badger):
  head 4 + muzzle 1 = 5 long = 0.45 of the body (lynx 0.58: the ocelot's head is smaller, its body longer)
  head 6 wide as the 6-wide body (lynx 6 on 8): the round cat head
  legs 4 below the body = 0.36 of it, 2x2 = 1/3 of the body's width (lynx 6 = 0.5, 3/8): long, low body
  tail 9 = 0.8 of the body (real: 26-45 cm on 70-90 cm, about half; longer here so it reads as the ocelot's)
  back 9, head top 11, ear tips 13

Signature features: the long low body with the long low tail, the round head with short rounded
ears, the chained blotches (painted).

Face (front of the head, 6 wide x 5 high, top row first; E eye, P pupil, W pale, M muzzle, N nose):
      . . . . . .     y 10   the dark forehead stripes (painted)
      E P . . P E     y 9    eyes 2 wide on the outer columns, pupils inside, 2 apart
      W . . . . W     y 8    pale rims under the eyes, the dark cheek stripe beside them
      . M N N M .     y 7    muzzle 4 wide, centred, rows y 6..7, 1 long; the nose on top of it
      . M M M M .     y 6    the pale chin
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
CAT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a bounding gallop: the hind feet land almost together and push off, a flight, then the
# fore feet one after the other; it begins with the left hind foot like the walk.
BOUND = {"hind_left": (0.0, 0.3), "hind_right": (0.06, 0.3), "fore_left": (0.45, 0.3), "fore_right": (0.57, 0.3)}
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 5, 5)    # the hind legs' pivots
FRONT_HIPS = (0, 5, -4)  # the front legs' pivots
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.1}   # the passive parts arrive a little after the rest


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


def sides(**right):
    """A pose given for the right side, with its mirror on the left."""
    pose = Pose(**right)
    return pose | pose.mirrored()


# Pounce, a hop on the spot (the lynx's, scaled to legs 5 long against 7): gather low, the hind-end
# wiggle, push off with the hind legs straight back and the forelegs reaching, fly, land on the forepaws.
CROUCH = Pose(body=pos(0, -1.1, 0.6), head=rot(4) + pos(0, -0.8, 0), ear_right=rot(-12), ear_left=rot(-12),
              tail=rot(0)) | legs(rot(6.5) + pos(0, 1.2, 0), rot(6.5) + pos(0, 1.2, 0))
LEAP = Pose(body=rot(18, about=HIND_HIPS), head=rot(-14), ear_right=rot(-15), ear_left=rot(-15),
            tail=rot(-25)) | legs(rot(55), rot(-30))
AIR = Pose(body=rot(4, about=(0, 7, 0)), head=rot(-8), ear_right=rot(-15), ear_left=rot(-15),
           tail=rot(-30)) | legs(rot(50), rot(-35))
REACH = Pose(body=rot(-8, about=(0, 7, 0)), head=rot(4), ear_right=rot(-10), ear_left=rot(-10),
             tail=rot(-20)) | legs(rot(32), rot(-28))
LAND = Pose(body=rot(-8, about=FRONT_HIPS), head=rot(-8), ear_right=rot(-8), ear_left=rot(-8),
            tail=rot(5)) | legs(rot(8), rot(-12))
LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 4, 1.9, 2.29   # texels, seconds: g = 8 h / T^2 = 210, as the lynx's

# The bite (attack): the head draws back, then snaps forward and down.
GATHER = Pose(head=rot(8) + pos(0, 0.2, 0.5), ear_right=rot(14), ear_left=rot(14))
BITE = Pose(head=rot(-14) + pos(0, -0.3, -0.6), ear_right=rot(16), ear_left=rot(16))

# Eating (eat_ground): crouched over the kill, the front low, the head down at it.
FEEDING = Pose(body=pos(0, -1.1, 0) + rot(-5, about=HIND_HIPS), head=rot(-42) + pos(0, -0.7, -1.9),
               ear_right=rot(6), ear_left=rot(6), tail=rot(10)) | legs(pos(0, 1.9, 0), pos(0, 1.1, 0))

# Alert: frozen mid-step with the right forepaw held up, the head up, the ears forward.
ALERT = Pose(front_leg_right=rot(24) + pos(0, 1.0, 0), head=rot(8), ear_right=rot(-12), ear_left=rot(-12),
             tail=rot(-5))

# Sleep, lying like a cat, the chin on the forepaws: the belly on the ground, the forelegs straight
# forward, the hind legs folded forward along the flanks (half a texel out, so no faces are flush), the
# tail curled round to the side.
LOOK_DOWN = Pose(head=rot(-14))
# The tail lies along the ground behind the sitting cat.
SIT = Pose(body=rot(33, about=FRONT_HIPS), head=rot(-26), tail=rot(-73)) | legs(rot(-33), rot(57) + pos(0, 1.6, 1.1))
LYING = Pose(body=pos(0, -4, 0), head=rot(-2), tail=rot(-35, 40, 0)) | sides(
    front_leg_right=rot(90) + pos(-0.5, 0, 0), hind_leg_right=rot(90) + pos(0.5, 0, 0))
SLEEPING = LYING | Pose(head=rot(-4) + pos(0, -0.2, 0), ear_right=rot(10, 0, -8), ear_left=rot(10, 0, 8))
STRETCH = Pose(body=rot(-14, about=HIND_HIPS), head=rot(10), tail=rot(-25)) | legs(rot(78) + pos(0, 0.3, 0), rot(14))
POSES = {"crouch": CROUCH, "leap": LEAP, "air": AIR, "reach": REACH, "land": LAND, "gather": GATHER, "bite": BITE,
         "feeding": FEEDING, "alert": ALERT, "sit": SIT, "lying": LYING, "sleeping": SLEEPING, "stretch": STRETCH}


def build():
    mob = Model("ocelot")

    body = mob.add(Part("body", pivot=(0, 7, 0)))
    torso = body.add(Box("body", (6, 5, 11))).at((-3, 4, -5))

    head = body.add(Part("head", pivot=(0, 8, -5)))   # the neck, at the body's front face inside the head
    skull = head.add(Box("head", (6, 5, 4))).attach(torso, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    # Plain column legs 2x2, flush with the body's sides and ends, 1 into it.
    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (2, 5, 2))).attach(torso, "bottom", align=["right", "front"], inset=1)
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (2, 5, 2))).attach(torso, "bottom", align=["right", "back"], inset=1)
    hind.pivot = column.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(45, 0, 0)))   # held low, back and down
    rod = tail.add(Box("tail", (2, 2, 9))).attach(torso, "back", align=["top"], inset=1)
    tail.pivot = rod.point("top", "front")

    for animate in (walk, run, stalk, breathe, sway, gestures, alert, pounce, attack, eat_ground, sleep):
        animate(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob


def walk(mob):
    """Lateral-sequence cat walk: the shoulders roll a little with each fore foot, the head stays low
    and nearly level, the ears bob late, the low tail swings behind the hips."""
    anim = mob.animation("walk", 0.9, "loop")
    result = gait.walk(mob, anim, CAT_WALK, swing=22,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.25, surge=0.2, sway=0.15))
    curve(anim, "head", "rotation", x=-4 + wave(-0.8, 0.45, -0.05) + wave(1.0, 0.45, -0.15),
          y=wave(3, 0.9, -0.1), z=wave(-0.8, 0.9, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, 0.45, -0.25), z=side * wave(2, 0.9, -0.3))
    curve(anim, "tail", "rotation", y=wave(10, 0.9, -0.25), x=wave(3, 0.45, -0.25))
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body lower and nose down, the head low and forward, the
    tail low and still, the ears forward."""
    anim = mob.animation("stalk", 1.6, "loop")
    gait.walk(mob, anim, CAT_WALK, swing=14,
              body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.2))
    curve(anim, "head", "position", y=-0.8, z=-0.8)
    curve(anim, "head", "rotation", x=1.0 + wave(-0.4, 0.8, -0.05))
    curve(anim, "tail", "rotation", x=10 + wave(1, 0.8, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)


def run(mob):
    """The bounding gallop for fleeing and chasing: the hind feet push off almost together, the head
    low, the ears back, the tail straight out behind, rocking with the bounds."""
    anim = mob.animation("run", 0.4, "loop")
    result = gait.walk(mob, anim, BOUND, swing=26, body=gait.body_motion(heave=0.2))
    curve(anim, "head", "rotation", x=-6 + wave(-4, 0.2, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=18 + wave(4, 0.2, -0.15))
    curve(anim, "tail", "rotation", x=-40 + wave(6, 0.2, -0.2))
    return result


def breathe(mob):
    """Breathing while it stands (the lynx's, a smaller cat a little faster): the body widens 0 to
    2.5 % and rises a third as much, one breath in 1.5 s."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side, nods and tilts, out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3), z=wave(1.5, 6.0, 0.05))


def gestures(mob):
    """Short motions from rest to rest, played by the game at random: an ear flicks back and out; the
    tail tip flicks to one side; the nose lifts and works the air in two small nods."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", y=twitch(0.05, 14))
    anim = mob.animation("sniff", 1.2, "once")
    curve(anim, "head", "rotation", x=between(7 + wave(2.5, 0.25), 0.0, 1.2, fade=0.35))


def alert(mob):
    """Freezes mid-step: the right forepaw comes up and stays up, the head up, ears forward; holds
    still and listens (the loop section), then puts the paw down and relaxes."""
    anim = mob.animation("alert", 2.6, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.4, ALERT, ease="out", lag=LATE)
    t.hold(until=1.9, lag={})
    t.at(2.5, REST, ease="in_out", lag=LATE)
    return t.write()


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """A hop on the spot: gather low, the hind-end wiggle (the loop section), push off, fly with the
    forelegs reaching, land on the forepaws, settle back to rest."""
    anim = mob.animation("pounce", 3.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, CROUCH, lag=LATE)
    t.hold(until=1.7, lag={})
    t.at(TAKEOFF, LEAP, ease="in", lag=LATE)
    t.at(2.05, AIR, lag=LATE).at(2.18, REACH, lag=LATE)
    t.at(TOUCHDOWN, LAND, ease="in", lag=LATE)
    t.at(2.8, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc)
    t.add("body", "rotation", y=between(wave(3, 0.25), 0.45, 1.75, fade=0.1))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(10, 0.25, -0.1), 0.45, 1.75, fade=0.1))
    return t.write()


def attack(mob):
    """The bite that ends a pounce: the head draws back, ears flat, snaps forward and down (the hit),
    holds the grip a moment and lets go. Head and ears only, so it plays over the gaits."""
    anim = mob.animation("attack", 0.9, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.12, GATHER, ease="out")
    t.at(0.3, BITE, ease="in")
    t.hold(until=0.42, lag={})
    t.at(0.85, REST, ease="in_out", lag={"ear_right": 0.04, "ear_left": 0.04})
    return t.write()


def eat_ground(mob):
    """Crouched over the kill: the head down at it, tearing tugs with a twist, the head tilted to
    shear with the side teeth (the loop section, four tugs), then up again."""
    anim = mob.animation("eat_ground", 4.0, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, FEEDING, lag=LATE)
    t.hold(until=3.3, lag={})
    t.at(3.9, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(wave(6, 0.5, -0.25) + 6, 0.7, 3.2, fade=0.2),
          y=between(wave(5, 0.5), 0.7, 3.2, fade=0.2), z=between(wave(8, 1.0), 0.7, 3.2, fade=0.2))
    return t.write()


def sleep(mob):
    """Lies down like a cat: a look at the spot, the hind end sits, the front slides down until it
    lies with the forelegs out, the chin settles on the forepaws, the tail curled round. Asleep (the
    loop section): slow breathing, one breath in 2.6 s, an ear twitch and a flick of the tail tip. The
    way out: it wakes, lifts the head and looks round, gets up front first through the sit, stretches."""
    anim = mob.animation("sleep", 14.7, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, LOOK_DOWN)
    t.at(1.3, SIT, ease="in_out", lag=LATE)
    t.at(2.1, LYING, ease="in", lag=LATE)
    t.at(2.8, SLEEPING, lag=LATE)
    t.hold(until=8.6, lag={})
    t.at(8.9, LYING, ease="out", lag={})
    t.hold(until=10.1, lag={})
    t.at(11.3, SIT, ease="in_out", lag=LATE)
    t.at(12.3, REST, ease="in_out", lag=LATE)
    t.at(13.1, STRETCH, ease="in_out", lag=LATE)
    t.hold(until=13.6, lag={})
    t.at(14.5, REST, ease="in_out", lag=LATE)
    t.add("body", "scale", x=between(wave(0.02, 2.6, 0.125), 2.8, 8.6))
    t.add("head", "rotation", x=between(wave(0.8, 2.6, 0.025), 2.8, 8.6), y=between(wave(14, 1.2), 8.9, 10.1))
    t.add("ear_left", "rotation", x=twitch(4.3, 14))
    t.add("tail", "rotation", y=twitch(6.0, 10))
    return t.write()
