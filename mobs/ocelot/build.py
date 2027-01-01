"""The ocelot: a slender, low cat with a long tail held low; the detail (blotch chains, pale ear
spots, the pale chin and belly, the dark tail rings) is painted.

Size: card 1 x 0.55 x 0.35 blocks (length without the tail x height to the back x width)
-> about 16 long, 9 high, 6 wide texels. A real ocelot is about 0.65 of a lynx (body 70-90 cm
against 80-130, shoulder 40-50 cm against 60-75); our lynx is 18 long (head and body), back at 13,
so the ocelot's back at 9 and 16 long fit that.

Part list (texels, w x h x l):
  body              one box 6x5x11, y 4..9, a level back
    neck            4x4x5, wholly inside the body at rest, a texel in from its sides; it slides out of the
                    chest when the head reaches forward (stalk, run, bite, eat_ground)
     head           6x5x4, y 6..11, 1 into the body's front, its top 2 above the back; muzzle 4x2x1 at its bottom
      ear_right/left  2x2x1 on the head's top outer corners, short and rounded (the corners painted)
    front_leg_right/left, hind_leg_right/left  plain columns 2x5x2, 4 below the body, flush with its sides and ends
    tail            2x2x5 from a texel inside the rump, at the back's height, hanging back and down 45 deg
     tail_tip       2x2x5, 20 deg back up
  12 boxes.

Proportion sheet (against the body length 11; the closest mobs: lynx, badger):
  head 4 + muzzle 1 = 5 long = 0.45 of the body (lynx 0.58: the ocelot's head is smaller, its body longer)
  head 6 wide as the 6-wide body (lynx 6 on 8): the round cat head
  legs 4 below the body = 0.36 of it, 2x2 = 1/3 of the body's width (lynx 6 = 0.5, 3/8): long, low body
  tail 9 = 0.8 of the body (real: 26-45 cm on 70-90 cm, about half; longer here so it reads as the ocelot's)
  back 9, head top 11, ear tips 13

Signature features: the long low body with the long low tail, the round head with short rounded
ears, the chained blotches (painted).

Face (front of the head, 6 wide x 5 high, top row first; E eye, P pupil, W pale, M muzzle, N nose):
      . W . . W .     y 10   a pale brow over each pupil; the dark stripes start behind it on the crown
      E P . . P E     y 9    eyes 2 wide on the outer columns, pupils inside, 2 apart
      W . . . . W     y 8    pale rims under the eyes, the dark cheek stripe beside them
      . M N N M .     y 7    muzzle 4 wide, centred, rows y 6..7, 1 long; the nose on top of it
      . M M M M .     y 6    the pale chin
"""

import numpy as np

from brutalvanilla import climb, gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
CAT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a bounding gallop: the hind feet land almost together and push off, a flight, then the
# fore feet one after the other; it begins with the left hind foot like the walk.
# Swing, duty and cycle set for the plan speed of 7.3 blocks/s (#253): the stride over the cycle.
BOUND = {"hind_left": (0.0, 0.22), "hind_right": (0.06, 0.22), "fore_left": (0.45, 0.22), "fore_right": (0.55, 0.22)}
RUN = 0.30         # seconds per gallop cycle
RUN_SWING = 46     # hip angle each way in the gallop
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.08, "tail_tip": 0.13}   # the passive parts arrive a little after the rest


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


TAIL_DROOP, TAIL_BEND = 45, -20   # degrees the tail hangs at rest, its tip bends back up
LEAP_TIMES = (1.4, 1.79)   # take-off and touchdown of the pounce, seconds


def tail_down(tail, hips, length, pitch, drop=0):
    """The angle below the level at which the tail's root comes down to the ground from its pivot, with the body
    pitched up about the front hips or dropped."""
    y, z, a = tail[1] - hips[1], tail[2] - hips[2], np.radians(pitch)
    height = hips[1] - drop + y * np.cos(a) - z * np.sin(a)
    return float(np.degrees(np.arcsin(np.clip(height / length, 0, 1))))


def make_poses(frame):
    """The actions' poses for a body: `frame` gives the hips (the legs' pivots), the body's middle
    and `k`, the legs' length below the body against the adult's 4 texels; every offset that moves a
    leg or the body up or down scales with it, so the poses fit every form."""
    front, hind, middle, k = frame["front_hips"], frame["hind_hips"], frame["middle"], frame["k"]
    # Pounce, a hop on the spot (the lynx's, scaled to the legs): gather low, the hind-end wiggle, push
    # off with the hind legs straight back and the forelegs reaching, fly, land on the forepaws.
    crouch = Pose(body=pos(0, -1.1 * k, 0.6 * k), head=rot(4) + pos(0, -0.8 * k, 0), ear_right=rot(-12),
                  ear_left=rot(-12), tail=rot(0)) | legs(rot(6.5) + pos(0, 1.2 * k, 0), rot(6.5) + pos(0, 1.2 * k, 0))
    leap = Pose(body=rot(18, about=hind), head=rot(-14), ear_right=rot(-15), ear_left=rot(-15),
                tail=rot(-25)) | legs(rot(55), rot(-30))
    air = Pose(body=rot(4, about=middle), head=rot(-8), ear_right=rot(-15), ear_left=rot(-15),
               tail=rot(-30)) | legs(rot(50), rot(-35))
    reach = Pose(body=rot(-8, about=middle), head=rot(4), ear_right=rot(-10), ear_left=rot(-10),
                 tail=rot(-20)) | legs(rot(32), rot(-28))
    land = Pose(body=rot(-8, about=front), head=rot(-8), ear_right=rot(-8), ear_left=rot(-8),
                tail=rot(5)) | legs(rot(8), rot(-12))
    # The bite (attack): the head draws back, then snaps forward and down.
    gather = Pose(head=rot(8) + pos(0, 0.2, 0.5), ear_right=rot(14), ear_left=rot(14))
    bite = Pose(neck=rot(-6) + pos(0, -0.7, -1.6), head=rot(-9) + pos(0, 0.2, 0.2), ear_right=rot(16), ear_left=rot(16))
    # Eating (eat_ground): crouched over the kill, the front low, the neck stretched out
    # of the chest so that the head comes down in front of the forepaws.
    feeding = Pose(body=pos(0, -1.1 * k, 0) + rot(-5, about=hind),
                   neck=rot(-18 * k) + pos(0, -1.5 * k, -3), head=rot(-14) + pos(0, 1.7 - 2 * k, 0.4),
                   ear_right=rot(6), ear_left=rot(6), tail=rot(10)) | legs(pos(0, 1.9 * k, 0), pos(0, 1.1 * k, 0))
    # Alert: frozen mid-step with the right forepaw held up, the head up, the ears forward.
    alert = Pose(front_leg_right=rot(24) + pos(0, 1.0 * k, 0), head=rot(8), ear_right=rot(-12), ear_left=rot(-12),
                 tail=rot(-5))
    # Sleep, lying like a cat, the chin on the forepaws: the belly on the ground, the forelegs straight
    # forward, the hind legs folded forward along the flanks (half a texel out, so no faces are flush),
    # the tail down to the ground behind and along it. Sitting on the way, the tail lies along the ground too.
    sit_down, lie_down, bend = frame["sit_down"], frame["lie_down"], TAIL_BEND
    sit = Pose(body=rot(33, about=front), head=rot(-26), tail=rot(sit_down - 33 - TAIL_DROOP), tail_tip=rot(-sit_down - bend)) | legs(rot(-33), rot(57) + pos(0, 1.6 * k, 1.1 * k))
    lying = Pose(body=pos(0, -frame["drop"], 0), head=pos(0, frame["chin"] + k, 0), tail=rot(lie_down - TAIL_DROOP, 24, 0),
                 tail_tip=rot(-lie_down - bend, 22, 0)) | sides(
        front_leg_right=rot(90) + pos(-0.5, 0, 0), hind_leg_right=rot(90) + pos(0.5, 0, 0))
    sleeping = lying | Pose(head=pos(0, frame["chin"], 0), ear_right=rot(10, 0, -8), ear_left=rot(10, 0, 8))
    stretch = Pose(body=rot(-14, about=hind), head=rot(10), tail=rot(-32)) | legs(rot(78) + pos(0, 0.3 * k, 0), rot(14))
    return {"crouch": crouch, "leap": leap, "air": air, "reach": reach, "land": land, "gather": gather, "bite": bite,
            "feeding": feeding, "alert": alert, "look_down": Pose(head=rot(-14)), "sit": sit, "lying": lying,
            "sleeping": sleeping, "stretch": stretch, "leap_height": 4 * k}


POSES = {name: pose for name, pose in make_poses({"front_hips": (0, 5, -4), "hind_hips": (0, 5, 5), "middle": (0, 7, 0),
                                                   "drop": 4, "k": 1.0, "chin": 0, "sit_down": 21, "lie_down": 37}).items() if isinstance(pose, Pose)}


# The bodies of the forms (texels): the torso's size and its corner, the legs' height, the tail's
# length. The kitten (form "young"): a short body 4x4x8 on short legs (2 below the body) under the
# adult's head, so the head is large against it; a short tail. Its markings are blurred (texture.py).
ADULT = {"torso": (6, 5, 11), "corner": (-3, 4, -5), "leg": 5, "tail": (5, 5), "neck": (4, 4, 5)}
KITTEN = {"torso": (4, 4, 8), "corner": (-2, 2, -4), "leg": 3, "tail": (3, 3), "neck": (4, 3, 4)}
BODY = {None: ADULT, "young": KITTEN}
ADULT_DROP = 4   # the adult's legs below the body: the poses' offsets are made for this


def build(form=None):
    """The main model, or the form "young" (the kitten)."""
    mob = Model("ocelot")
    measures = BODY[form]
    width, height, length = measures["torso"]
    x, bottom, z = measures["corner"]

    body = mob.add(Part("body", pivot=(0, bottom + (height + 1) // 2, 0)))
    torso = body.add(Box("body", measures["torso"])).at(measures["corner"])

    # The neck: hidden in the body at rest, its front end on the skull's back.
    neck = body.add(Part("neck", pivot=(0, bottom + height - 1, z)))
    neck.add(Box("neck", measures["neck"])).at((-2, bottom + 1, z))

    head = neck.add(Part("head", pivot=neck.pivot))   # at the body's front face, inside the head
    skull = head.add(Box("head", (6, 5, 4))).attach(torso, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    # Plain column legs 2x2, flush with the body's sides and ends, 1 into it.
    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (2, measures["leg"], 2))).attach(torso, "bottom", align=["right", "front"], inset=1)
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (2, measures["leg"], 2))).attach(torso, "bottom", align=["right", "back"], inset=1)
    hind.pivot = column.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    # Held low, back and down: the root begins a texel inside the rump and turns about its bottom edge there, so it
    # neither lifts off nor comes through the back; the tip turns about its bottom edge too, the outside of the bend.
    root, tip = measures["tail"]
    tail = body.add(Part("tail", rotation=(TAIL_DROOP, 0, 0)))
    rod = tail.add(Box("tail", (2, 2, root))).attach(torso, "back", align=["top"], inset=1)
    tail.pivot = rod.point("bottom", "front")
    end = tail.add(Part("tail_tip", rotation=(TAIL_BEND, 0, 0)))
    end.pivot = end.add(Box("tail_tip", (2, 2, tip))).attach(rod, "back", align=["top"]).point("bottom", "front")

    poses = make_poses({"front_hips": (0, *front.pivot[1:]), "hind_hips": (0, *hind.pivot[1:]),
                        "middle": body.pivot, "drop": bottom, "k": bottom / ADULT_DROP,
                        "chin": max(0, 2 - (skull.from_[1] - bottom)),     # up onto the 2 high forepaws
                        "sit_down": tail_down(tail.pivot, front.pivot, root, 33), "lie_down": tail_down(tail.pivot, front.pivot, root, 0, bottom)})
    for animate in (walk, breathe, sway, gestures):
        animate(mob)
    for animate in (run, stalk):   # the kitten's neck is as wide as its body: slid, its markings would show through the flank
        animate(mob, slides=form is None)
    for animate in (alert, pounce, attack, eat_ground, sleep):
        animate(mob, poses)
    climb.write_clips(mob, ease=1.4, haste=2.6)     # the plan's speeds

    name = mob.name if form is None else f"{mob.name}_{form}"
    young = form == "young"
    mob.add_texture(name, texture.paint(mob, young=young))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, young=young))
    return mob


def walk(mob):
    """Lateral-sequence cat walk: the shoulders roll a little with each fore foot, the head stays low
    and nearly level, the ears bob late, the low tail swings behind the hips."""
    anim = mob.animation("walk", 0.9, "loop")
    result = gait.walk(mob, anim, CAT_WALK, swing=22,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.25, surge=0.2, sway=0.15))
    curve(anim, "head", "rotation", x=-4 + wave(-0.8, 0.45, -0.05),
          y=wave(3, 0.9, -0.1), z=wave(-0.8, 0.9, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, 0.9, -0.25), z=side * wave(2, 0.9, -0.3))
    curve(anim, "tail", "rotation", y=wave(8, 0.9, -0.2))
    curve(anim, "tail_tip", "rotation", y=wave(6, 0.9, -0.3))
    return result


def stalk(mob, slides=True):
    """Low and slow: short placed steps, the body lower and nose down, the head low and forward, the
    tail low and still, the ears forward."""
    anim = mob.animation("stalk", 1.6, "loop")
    gait.walk(mob, anim, CAT_WALK, swing=14,
              body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.2))
    if slides:
        curve(anim, "neck", "position", y=-0.2, z=-1.5)   # a little under the back, out of its plane
        curve(anim, "head", "position", y=-0.6)
    else:
        curve(anim, "head", "position", y=-0.8, z=-0.8)
    curve(anim, "head", "rotation", x=1.0)
    curve(anim, "tail", "rotation", x=8)
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)


def landing_jolt(mob, footfalls, swing, cycle):
    """How far stiff legs push the body up and down at each landing, over a cycle: taken off the heave, the
    body rides on one smooth bound and the legs give way instead."""
    legs = {role: gait.leg(mob, name) for role, name in gait.roles(mob).items()}
    longest = max(footfalls, key=lambda role: legs[role].length)
    stride = gait.stride_from_swing(legs[longest], footfalls[longest][1], swing)
    phase = np.linspace(0, 1, 201)
    height = np.mean([gait.cycle(legs[role], *footfalls[role], stride, 1.0, phase)[1] for role in footfalls], axis=0)
    return lambda s: np.interp(np.asarray(s) / cycle % 1, phase, height)


def run(mob, slides=True):
    """The bounding gallop for fleeing and chasing: the hind feet push off almost together, the head
    low and forward, the ears back, the tail straight out behind. The body rocks once a bound and the
    head turns against it, so it glides."""
    anim = mob.animation("run", RUN, "loop")
    rock, jolt = wave(1.5, RUN, 0.1), landing_jolt(mob, BOUND, RUN_SWING, RUN)
    k = mob.part("front_leg_right").pivot[1] / 5
    result = gait.walk(mob, anim, BOUND, swing=RUN_SWING,
                       body=gait.body_motion(pitch=rock, heave=lambda s: (-0.6 + wave(0.25, RUN, 0.85)(s)) * k - jolt(s)))
    if slides:
        curve(anim, "neck", "position", y=-0.2, z=-1)
    curve(anim, "head", "rotation", x=lambda s: -4 - 1.3 * rock(s))
    for ear in EARS:
        curve(anim, ear, "rotation", x=18 + wave(3, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-34 + wave(4, RUN, -0.2))
    curve(anim, "tail_tip", "rotation", x=12 + wave(4, RUN, -0.3))
    return result


def breathe(mob):
    """Breathing while it stands (the lynx's, a smaller cat a little faster): the body widens 0 to
    2.5 % and rises a third as much, one breath in 1.5 s."""
    anim = mob.animation("breathe", 1.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side, nods and tilts, out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.3), y=wave(4, 6.0), z=wave(1.5, 6.0, 0.05))


def gestures(mob):
    """Short motions from rest to rest, played by the game at random: an ear flicks back and out; the
    tail swings to one side and back; the nose lifts and works the air with a small nod."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.8, "once")
    curve(anim, "tail", "rotation", y=twitch(0.05, 10, length=0.6))
    curve(anim, "tail_tip", "rotation", y=twitch(0.12, 14, length=0.6))
    anim = mob.animation("sniff", 1.0, "once")
    curve(anim, "head", "rotation", x=between(8, 0.0, 1.0, fade=0.4))


def alert(mob, poses):
    """Freezes mid-step: the right forepaw comes up and stays up, the head up, ears forward; holds
    still and listens (the loop section), then puts the paw down and relaxes."""
    anim = mob.animation("alert", 2.6, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.4, poses["alert"], ease="out", lag=LATE)
    t.hold(until=1.9, lag={})
    t.at(2.45, REST, ease="in_out", lag=LATE)
    return t.write()


def arc(height):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown,
    g = 8 h / T^2 = 210 texels per second squared for the adult, as the lynx's."""
    takeoff, touchdown = LEAP_TIMES
    half = (touchdown - takeoff) / 2
    return lambda s: np.maximum(0.0, height * (1 - ((s - takeoff - half) / half) ** 2))


def pounce(mob, poses):
    """A hop on the spot: gather low, one wiggle of the hind end (the loop section), push off, fly with the
    forelegs reaching, land on the forepaws, settle back to rest."""
    anim = mob.animation("pounce", 2.5, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, poses["crouch"], lag=LATE)
    t.hold(until=1.2, lag={})
    t.at(LEAP_TIMES[0], poses["leap"], ease="in", lag=LATE)
    t.at(1.55, poses["air"], lag=LATE).at(1.68, poses["reach"], lag=LATE)
    t.at(LEAP_TIMES[1], poses["land"], ease="in", lag=LATE)
    t.at(2.3, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc(poses["leap_height"]))
    t.add("body", "rotation", y=between(wave(3, 0.6), 0.6, 1.2))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(6, 0.6), 0.6, 1.2))
    return t.write()


def attack(mob, poses):
    """The bite that ends a pounce: the head draws back, ears flat, snaps forward and down (the hit),
    holds the grip a moment and lets go. Head and ears only, so it plays over the gaits."""
    anim = mob.animation("attack", 0.9, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.12, poses["gather"], ease="out")
    t.at(0.3, poses["bite"], ease="in")
    t.hold(until=0.42, lag={})
    t.at(0.85, REST, ease="in_out", lag={"ear_right": 0.04, "ear_left": 0.04})
    return t.write()


def eat_ground(mob, poses):
    """Crouched over the kill: the head down at it, one tearing tug up and back with a twist of the head (the loop
    section), then up again."""
    anim = mob.animation("eat_ground", 2.7, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, poses["feeding"], lag=LATE)
    t.hold(until=1.85, lag={})
    t.at(2.5, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(lambda s: 5 * (1 - np.cos(2 * np.pi * (s - 0.8))), 0.8, 1.8),
          z=between(lambda s: 7 * np.sin(2 * np.pi * (s - 0.8)), 0.8, 1.8))
    return t.write()


def sleep(mob, poses):
    """Lies down like a cat (the way in): a look at the spot, the hind end sits, the front slides down until it lies
    on its belly, the chin sinks onto the forepaws. Asleep (the loop section): one slow breath. The way out: lifts
    the head and looks round, gets up front first through the sit (the card's hurry stretch), and stretches,
    forelegs out and rump high."""
    anim = mob.animation("sleep", 10.6, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, poses["look_down"])
    t.at(1.1, poses["sit"], ease="in_out", lag=LATE)                       # the hind end down
    t.at(1.9, poses["lying"], ease="in", lag=LATE)                         # the front slides down
    t.at(2.6, poses["sleeping"], lag=LATE)                                 # the chin onto the paws
    t.hold(until=5.4, lag={})                                         # asleep
    t.at(5.9, poses["lying"], ease="out", lag={})                          # the head comes up
    t.hold(until=6.9, lag={})                                         # and looks round
    t.at(7.7, poses["sit"], ease="in_out", lag=LATE)                       # up front first
    t.at(8.4, REST, ease="in_out", lag=LATE).hold(until=8.6, lag={})  # then the hind end
    t.at(9.2, poses["stretch"], ease="in_out", lag=LATE).hold(until=9.7, lag={})
    t.at(10.4, REST, ease="in_out", lag=LATE)
    t.add("body", "scale", x=between(lambda s: 0.0125 * (1 - np.cos(2 * np.pi * (s - 2.8) / 2.4)), 2.8, 5.2))
    t.add("head", "rotation", y=between(wave(14, 1.0), 5.9, 6.9))
    return t.write()
