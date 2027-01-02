"""The lynx (the main model), reworked blocky in the owner's pass: a few clean boxes, the detail
painted (spots, cheek ruff, pale chin, black toe marks, the black tail tip).

Size (note 24, wolf size): card 1.3 x 1.25 x 0.5 blocks (length x height to the tuft tips x width)
-> about 21 long, 20 high, 8 wide texels; the back at 13 like the vanilla wolf's.

Part list (texels, w x h x l):
  body              one box 8x7x12, y 6..13 (note 25: one body box; level back)
    neck            6x5x5, wholly inside the body at rest; it slides out of the chest when the head reaches
                    forward (stalk, run, bite, eat_ground), in one line from the shoulders to the head
     head           a cube 6x6x5, y 9..15, 1 into the body's front; muzzle 4x3x2 at its bottom, sticking out 2;
                    the cheek ruff's beard: a plane 6x2 hanging under the back of the jaw (note 25)
      ear_right/left  2x3x1 on the head's top outer corners, a black tuft plane 1x2 on top
      coat_snow_ruff  the winter ruff hangs 1 lower: a plane 6x1 under the beard, snow coat only (note 23)
    front_leg_right/left, hind_leg_right/left  plain columns 3x7x3, 6 below the body, flush with its sides and ends
    tail            a stub 2x2x4, hanging back 30 deg from the body's top back edge
  14 boxes (3 of them planes) and the snow coat's plane.

Proportion sheet (against the body length 12; the closest mobs: wolf, badger, ibex, marmot):
  head 5 + muzzle 2 = 7 long = 0.58 of the body; 6 wide on the 8-wide body (vanilla wolf: 6 on its 8-wide mane)
  legs 6 below the body = 0.5 of it, 3x3 = 3/8 of the body's width (wolf 2/8, ibex 3/8)
  back 13, head top 15, ear tips 18, tuft tips 20

Signature features: the black ear tufts, the cheek ruff with its beard, the stub tail with the black tip,
the big spotted coat; all but the tufts, the beard and the tail are painted.

Face (front of the head, 6 wide x 6 high, top row first; E eye, P pupil, T tear line, M muzzle, C pale cheek):
      . . . . . .     y 14
      E P . . P E     y 13   eyes 2 wide on the outer columns, pupils inside, 2 apart
      C T . . T C     y 12   pale under the eyes, the dark tear line under the pupils
      C M M M M C     y 11   muzzle 4 wide, centred, rows y 9..11, 2 long; the cheeks beside it pale
      C M M M M C     y 10
      C M M M M C     y 9
"""

import numpy as np

from brutalvanilla import climb, gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


COATS = (None, "snow", "spotted")   # the card's [coats]: textures painted by texture.paint(coat=...)

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
LYNX_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a bounding gallop (behaviour.md, Gait): the hind feet land almost together and push off,
# a flight, then the fore feet one after the other; it begins with the left hind foot like the walk.
# Swing, duty and cycle set for the plan speed of 8.5 blocks/s (#253): the stride over the cycle.
BOUND = {"hind_left": (0.0, 0.24), "hind_right": (0.06, 0.24), "fore_left": (0.45, 0.24), "fore_right": (0.55, 0.24)}
RUN = 0.31         # seconds per gallop cycle
RUN_SWING = 42     # hip angle each way in the gallop
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 7, 4)    # the hind legs' pivots
FRONT_HIPS = (0, 7, -5)  # the front legs' pivots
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


# Pounce, a hop on the spot: gather low (the rigid legs drawn up into the body as a bent knee), the
# hind-end wiggle, push off with the hind legs straight back and the forelegs reaching, fly, land on
# the forepaws nose down. The game moves the mob; the clip only lifts it in the arc.
CROUCH = Pose(body=pos(0, -1.5, 0.8), neck=pos(0, 0, -1), head=rot(4) + pos(0, -1, 0), ear_right=rot(-12), ear_left=rot(-12),
              tail=rot(15)) | legs(rot(6.5) + pos(0, 1.7, 0), rot(6.5) + pos(0, 1.7, 0))
LEAP = Pose(body=rot(18, about=HIND_HIPS), head=rot(-14), ear_right=rot(-15), ear_left=rot(-15),
            tail=rot(-25)) | legs(rot(55), rot(-30))
AIR = Pose(body=rot(4, about=(0, 10, 0)), head=rot(-8), ear_right=rot(-15), ear_left=rot(-15),
           tail=rot(-30)) | legs(rot(50), rot(-35))
REACH = Pose(body=rot(-8, about=(0, 10, 0)), head=rot(4), ear_right=rot(-10), ear_left=rot(-10),
             tail=rot(-20)) | legs(rot(32), rot(-28))
LAND = Pose(body=rot(-8, about=FRONT_HIPS), head=rot(-8), ear_right=rot(-8), ear_left=rot(-8),
            tail=rot(5)) | legs(rot(8), rot(-12))
LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 6, 1.4, 1.88   # texels, seconds: g = 8 h / T^2 = 208, as the ibex's leap

# The bite (attack): the head draws back, then snaps forward and down at the throat of the prey.
GATHER = Pose(head=rot(8) + pos(0, 0.3, 0.6), ear_right=rot(14), ear_left=rot(14))
BITE = Pose(neck=rot(-6) + pos(0, 0, -2), head=rot(-9) + pos(0, -0.8, 0.2), ear_right=rot(16), ear_left=rot(16))

# Eating (eat_ground): crouched over the kill, the front low, the neck stretched out of the chest so
# that the head comes down in front of the forepaws.
FEEDING = Pose(body=pos(0, -1.5, 0) + rot(-9.5, about=HIND_HIPS), neck=rot(-14) + pos(0, -0.6, -3.5), head=rot(-14) + pos(0, -1.5, 0.4),
               ear_right=rot(6), ear_left=rot(6), tail=rot(10)) | legs(pos(0, 1.5, 0), pos(0, 1.5, 0))

# Sleep, lying like a cat (sphinx), the chin on the forepaws: the belly on the ground, the forelegs
# straight forward close together, the hind legs folded forward along the flanks (half a texel out,
# so no faces are flush), the stub tail turned round to the side.
LOOK_DOWN = Pose(head=rot(-14))
SIT = Pose(body=rot(33, about=FRONT_HIPS), head=rot(-26)) | legs(rot(-33), rot(57) + pos(0, 0.85, 1.5))
LYING = Pose(body=pos(0, -6, 0), head=pos(0, 1, 0), tail=rot(20, 30, 0)) | sides(
    front_leg_right=rot(90) + pos(-0.5, 1, 0), hind_leg_right=rot(90) + pos(0.5, 1, 0))
SLEEPING = LYING | Pose(head=pos(0, 0, 0), ear_right=rot(10, 0, -8), ear_left=rot(10, 0, 8))
STRETCH = Pose(body=rot(-14, about=HIND_HIPS), head=rot(10), tail=rot(-25)) | legs(rot(78), rot(14))
POSES = {"crouch": CROUCH, "leap": LEAP, "air": AIR, "reach": REACH, "land": LAND, "gather": GATHER, "bite": BITE,
         "feeding": FEEDING, "sit": SIT, "lying": LYING, "sleeping": SLEEPING, "stretch": STRETCH}


def _hip(box):
    """The top middle of a 3-wide leg box has no whole-texel x (nor z): the pivot sits half a texel
    towards the mob's middle (and the front), the same on both sides through the mirror."""
    return (box.from_[0] + 1, box.to[1], (box.from_[2] + box.to[2]) // 2)


def build():
    mob = Model("eurasian_lynx")

    body = mob.add(Part("body", pivot=(0, 10, 0)))
    torso = body.add(Box("body", (8, 7, 12))).at((-4, 6, -6))

    # The neck: hidden in the body at rest, its front end on the skull's back.
    neck = body.add(Part("neck", pivot=(0, 12, -6)))
    neck.add(Box("neck", (6, 5, 5))).at((-3, 7, -5))

    head = neck.add(Part("head", pivot=(0, 11, -6)))   # at the body's front face, inside the head
    skull = head.add(Box("head", (6, 6, 5))).attach(torso, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", (4, 3, 2))).attach(skull, "front", align=["bottom"])
    # The cheek ruff below the jaw (note 25): one plane across the back of the jaw, hanging 2 below the head.
    beard = head.add(Box("ruff", (6, 2, 0))).attach(skull, "bottom", align=["back"], offset={"front": 2})
    snow = head.add(Part("coat_snow_ruff"))   # the winter ruff hangs a texel lower (note 23)
    snow.add(Box("coat_snow_ruff", (6, 1, 0))).attach(beard, "bottom", align=["back"])
    snow.pivot = beard.point("bottom")
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 3, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.add(Box("tuft_right", (1, 2, 0))).attach(ear_box, "top", align=["right", "back"])
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    # Plain column legs 3x3 (note 25), flush with the body's sides and ends, 1 into it: 6 apart, room for the swing.
    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (3, 7, 3))).attach(torso, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (3, 7, 3))).attach(torso, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(30, 0, 0)))   # the stub hangs back and down
    stub = tail.add(Box("tail", (2, 2, 4))).attach(torso, "back", align=["top"], inset=1)
    tail.pivot = stub.point("top", "front")

    for animate in (walk, run, stalk, breathe, sway, gestures, pounce, attack, eat_ground, sleep):
        animate(mob)
    climb.write_clips(mob, ease=1.4, haste=2.6)     # the plan's speeds

    for coat in COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob


def walk(mob):
    """Slow lateral-sequence cat walk with weight: the shoulders roll and the body sinks onto each
    fore foot; the head stays nearly level but turns softly with the shoulders, a little late; the
    ears bob back late on each step; the tail swings and bounces after the body."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, LYNX_WALK, swing=20,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.3, surge=0.25, sway=0.15))
    curve(anim, "head", "rotation", x=wave(-0.8, 0.5, -0.05),   # level against the pitch
          y=wave(3, 1.0, -0.1), z=wave(-0.8, 1.0, -0.05))                                # the look follows the shoulders; level against the roll
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, 1.0, -0.25), z=side * wave(2, 1.0, -0.3))
    curve(anim, "tail", "rotation", y=wave(10, 1.0, -0.25))
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body a little lower and nose down, the head low and
    forward, the tail low and still, the ears forward."""
    anim = mob.animation("stalk", 1.6, "loop")
    gait.walk(mob, anim, LYNX_WALK, swing=14,
              body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.2))
    curve(anim, "neck", "position", z=-2)
    curve(anim, "head", "position", y=-1)
    curve(anim, "head", "rotation", x=1.0)   # level against the body's pitch
    curve(anim, "tail", "rotation", x=18)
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


def run(mob):
    """The bounding gallop for chasing and fleeing: the hind feet push off almost together, the head
    held low and forward, the ears back, the stub tail up. The body rocks once a bound and the head
    turns against it, so it glides."""
    anim = mob.animation("run", RUN, "loop")
    rock, jolt = wave(1.5, RUN, 0.1), landing_jolt(mob, BOUND, RUN_SWING, RUN)
    result = gait.walk(mob, anim, BOUND, swing=RUN_SWING,
                       body=gait.body_motion(pitch=rock, heave=lambda s: -0.6 + wave(0.3, RUN, 0.85)(s) - jolt(s)))
    curve(anim, "neck", "position", z=-1)
    curve(anim, "head", "position", y=-0.5)
    curve(anim, "head", "rotation", x=lambda s: -4 - 1.3 * rock(s))
    for ear in EARS:
        curve(anim, ear, "rotation", x=18 + wave(3, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-30 + wave(6, RUN, -0.2))
    return result


def breathe(mob):
    """Breathing while it stands (the Ambients table's medium row): the body widens 0 to 2.5 % and
    rises a third as much, one breath in 1.75 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 1.75, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side, nods and tilts, out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.3), y=wave(4, 6.0), z=wave(1.5, 6.0, 0.05))


def gestures(mob):
    """Short flicks from rest to rest, played by the game at random on top of what the mob does:
    an ear flicks back and out; the tip of the stub tail flicks to one side (a short tail flicks
    instead of swishing)."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.4, "once")
    curve(anim, "tail", "rotation", y=twitch(0.05, 12))


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """A hop on the spot: gather low, one wiggle of the hind end (the loop section), push off,
    fly with the forelegs reaching, land on the forepaws nose down, settle back to rest."""
    anim = mob.animation("pounce", 2.6, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, CROUCH, lag=LATE)
    t.hold(until=1.2, lag={})
    t.at(TAKEOFF, LEAP, ease="in", lag=LATE)                     # the push: fast out of the crouch
    t.at(1.62, AIR, lag=LATE).at(1.8, REACH, lag=LATE)
    t.at(TOUCHDOWN, LAND, ease="in", lag=LATE)                   # comes down onto the forepaws
    t.at(2.4, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc)
    t.add("body", "rotation", y=between(wave(3, 0.6), 0.6, 1.2))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(6, 0.6), 0.6, 1.2))
    return t.write()


def attack(mob):
    """The bite that ends a pounce: the head draws back, ears flat, then snaps forward and down (the
    hit), holds the grip a moment and lets go. Head and ears only, so it plays over the gaits."""
    anim = mob.animation("attack", 0.9, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.12, GATHER, ease="out")
    t.at(0.3, BITE, ease="in")                                    # speeds up into the bite
    t.hold(until=0.42, lag={})
    t.at(0.85, REST, ease="in_out", lag={"ear_right": 0.04, "ear_left": 0.04})
    return t.write()


def eat_ground(mob):
    """Crouched over the kill: the head down at it, one tearing tug up and back with a twist of the head (the loop
    section), then up again."""
    anim = mob.animation("eat_ground", 2.7, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, FEEDING, lag=LATE)
    t.hold(until=1.85, lag={})
    t.at(2.5, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(lambda s: 5 * (1 - np.cos(2 * np.pi * (s - 0.8))), 0.8, 1.8),
          z=between(lambda s: 7 * np.sin(2 * np.pi * (s - 0.8)), 0.8, 1.8))
    return t.write()


def sleep(mob):
    """Lies down like a cat (the way in): a look at the spot, the hind end sits, the front slides down until it lies
    on its belly, the chin sinks onto the forepaws. Asleep (the loop section): one slow breath. The way out: lifts
    the head and looks round, gets up front first through the sit (the card's hurry stretch), and stretches,
    forelegs out and rump high."""
    anim = mob.animation("sleep", 10.6, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, LOOK_DOWN)
    t.at(1.1, SIT, ease="in_out", lag=LATE)                       # the hind end down
    t.at(1.9, LYING, ease="in", lag=LATE)                         # the front slides down
    t.at(2.6, SLEEPING, lag=LATE)                                 # the chin onto the paws
    t.hold(until=5.4, lag={})                                         # asleep
    t.at(5.9, LYING, ease="out", lag={})                          # the head comes up
    t.hold(until=6.9, lag={})                                         # and looks round
    t.at(7.7, SIT, ease="in_out", lag=LATE)                       # up front first
    t.at(8.4, REST, ease="in_out", lag=LATE).hold(until=8.6, lag={})  # then the hind end
    t.at(9.2, STRETCH, ease="in_out", lag=LATE).hold(until=9.7, lag={})
    t.at(10.4, REST, ease="in_out", lag=LATE)
    t.add("body", "scale", x=between(lambda s: 0.0125 * (1 - np.cos(2 * np.pi * (s - 2.8) / 2.4)), 2.8, 5.2))
    t.add("head", "rotation", y=between(wave(14, 1.0), 5.9, 6.9))
    return t.write()
