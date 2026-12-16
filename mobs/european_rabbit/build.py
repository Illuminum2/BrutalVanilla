"""The European rabbit (the main model): a rework of vanilla's rabbit, a model of our own.

Size: card 0.5 x 0.4 x 0.3 blocks -> 8 long, 6.4 high, 4.8 wide texels. The real rabbit is about
0.4 m nose to rump; the marmot (0.5 m in life) is 10 texels here, 1.25 times life, so the rabbit
gets 9 (0.56 m, 1.4 times; 8 left the head no texel inside the chest): smaller than
the marmot, as in life. Its back stands 6 high (0.38 blocks); the ears come on top.

Part list (texels, w x h x l):
  body              rump 4x4x4 (high, round haunch end), chest 4x3x2 a texel lower in front:
                    the hunched back sloping down to the shoulders
    head            skull 4x3x3, a texel inside the chest's front, muzzle 2x2x1
      ear_right/left  2x4x1 each, side by side on the skull's back top row, resting tipped back
                      10 degrees and splayed out 8: the signature
    front_leg_right/left  2x3x2 under the chest, side by side, the slim forelegs
    hind_leg_right/left   thigh 2x3x3 on the rump's side, a texel outside it (the haunch), over a
                          foot 2x1x4 lying flat on the ground and reaching a texel forward of it
    tail            2x2x2 on the rump's back, tipped up 25 degrees: the white scut
  13 boxes (squirrel 14, marmot 11).

Proportion sheet (against the body length 6, chest and rump):
  head 4 long (skull 3 + muzzle 1) = 0.67 of the body; squirrel 0.67, marmot 0.57; vanilla heads
    are large, and a rabbit's head is large with big eyes
  head 4 wide of the body's 4 = 1.0, with the haunches 6 wide behind it
  ears 4 high = the head's length, 1.3 times the skull's height: long, as on the real rabbit
  front legs 3 high, 2 showing under the chest = 0.33 of the body; hind foot 4 = 0.67 of the body:
    the long hind feet
  back 6 high at the rump, 5 at the shoulders; the belly 2 above the ground

Forms and coats (GEOM, texture.COATS): the young (a kit) has its own body, rump 4x3x3 and chest 4x3x2 level with it (note 4), the
adult's head, ears 2x2x1, legs 2x2x2, thighs 2x2x2 over feet 2x1x3: 9 long and 5 high, the head 0.8 of the body.
Every animation is keyed from the body's own measures (poses(g)), so one set fits both. The coats dark, snow,
spotted, gold and salt are textures of both models.

Signature features: the long upright ears; the high round haunches over long flat hind feet; the
white scut tipped up at the back.

Face (front of the skull, 4 wide x 3 high, top row first; E eye on the side, M muzzle in front):
  E . . E   y 5    eyes on the skull's sides, the front column (z -4), wrapping a texel onto the front
  . M M .   y 4    muzzle 2 wide, centred, rows y 3..4, 1 long; the nose on its top front
  . M M .   y 3
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

# The bodies, as measures (texels): the adult (None) and the kit (young), a round body, a head as large as the
# adult's, short ears and short legs. Sizes are w x h x l; corners a box's left, bottom, front.
GEOM = {
    None: dict(k=1.0, body=(0, 4, 1), rump=((4, 4, 4), (-2, 2, 0)), chest=((4, 3, 2), (-2, 2, -2)),
               head=(0, 5, -2), skull=(-2, 3, -4), ear=((2, 4, 1), (0, 6, -2)),
               front=((2, 3, 2), (0, 0, -3), (1, 3, -2)), hip=(2, 4, 2), thigh=((2, 3, 3), (1, 1, 0)),
               foot=((2, 1, 4), (1, 0, -1)), tail=((0, 5, 4), (-1, 4, 3)), belly=2, rump_back=4),
    "young": dict(k=0.7, body=(0, 3, 1), rump=((4, 3, 3), (-2, 1, 0)), chest=((4, 3, 2), (-2, 1, -2)),   # note 4: the chest level with the rump
                  head=(0, 4, -2), skull=(-2, 2, -4), ear=((2, 2, 1), (0, 5, -2)),
                  front=((2, 2, 2), (0, 0, -3), (1, 2, -2)), hip=(2, 3, 2), thigh=((2, 2, 2), (1, 1, 0)),
                  foot=((2, 1, 3), (1, 0, -1)), tail=((0, 3, 3), (-1, 2, 2)), belly=1, rump_back=3),
}
EAR_TILT = (10, 0, -8)    # right ear: tipped back, splayed out

# The walk (behaviour.md, Gait): a slow hop. Both hind feet land together, the fore feet one after the other
# a little under half a cycle later; begins with the left hind foot landing, like the run.
HOP = {"hind_left": (0.0, 0.6), "hind_right": (0.0, 0.6), "fore_left": (0.45, 0.55), "fore_right": (0.55, 0.55)}
WALK = 0.7      # seconds a hop
# The run: a bound with a long flight, each foot down a quarter of the cycle.
BOUND = {"hind_left": (0.0, 0.25), "hind_right": (0.0, 0.25), "fore_left": (0.4, 0.25), "fore_right": (0.48, 0.25)}
RUN = 0.195     # seconds a bound: the stride over the plan's 7.3 blocks/s (#253)
RUN_SWING = 38  # the bound's own swing; the hop keeps 20

HIND = ("hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
EARS = ("ear_right", "ear_left")
SEAM = {"rotation": 0.1, "position": 0.01}
REAR = 70               # the body's tilt sitting up
HEAD_UP = -65           # the head against the reared body: the face forward and level again


def poses(g):
    """The poses (offsets from rest) for a body `g`; texel offsets scale with its size k. On the head, which reaches
    forward from its pivot, -x tips the muzzle down; on an ear +x lays it back. On a leg +x swings the foot forward."""
    k = g["k"]
    seat = (0, g["hip"][1], g["hip"][2])     # the hip: it sits back about it, the thighs and long feet staying put
    neck_out = pos(0, 0, -1.5 * k)           # reared, the head drawn out along the body so the muzzle clears the
                                             # forepaws (note 3, as the marmot's)
    drop = g["belly"] - 0.5 * k              # lying: the belly down to the ground
    tucked = {leg: pos(0, drop, 0) for leg in HIND} | {leg: pos(0, drop, 0.8 * k) for leg in FRONT}   # forelegs folded back under the chest
    down = Pose(body=pos(0, -drop, 0), head=rot(-6) + pos(0, 0.8 * k, 0.2 * k),
                ear_right=rot(60, 0, 4), ear_left=rot(60, 0, -4), **tucked)
    return {
        "nibble": Pose(head=rot(-38) + pos(0, -0.5 * k, -0.3 * k), ear_right=rot(8), ear_left=rot(8)),   # muzzle in the grass
        "upright": Pose(
            body=rot(REAR, about=seat),
            head=rot(HEAD_UP) + neck_out,
            front_leg_right=rot(-60), front_leg_left=rot(-60),           # forepaws hanging at the chest
            hind_leg_right=rot(-REAR), hind_leg_left=rot(-REAR),          # the long feet flat on the ground
            tail=rot(-20),
        ),
        "freeze": Pose(body=pos(0, -0.3 * k, 0), head=rot(10), ear_right=rot(-12), ear_left=rot(-12), tail=rot(-15),
                       **{leg: pos(0, 0.3 * k, 0) for leg in FRONT + HIND}),   # crouched, feet kept down
        "settle": Pose(head=rot(-10)),
        "down": down,
        "waking": down | Pose(head=rot(6) + pos(0, 0.9 * k, 0), ear_right=rot(15), ear_left=rot(15)),
        # The stretch: front low and the paws reaching forward, the head up off them.
        "stretch": Pose(body=rot(-10, about=(0, 0, g["rump_back"] - 1)), head=rot(18) + pos(0, 0.9 * k, -0.3 * k),
                        front_leg_right=rot(50) + pos(0, 0.9 * k, 0), front_leg_left=rot(50) + pos(0, 0.9 * k, 0),
                        hind_leg_right=rot(10) + pos(0, 0.3 * k, 0), hind_leg_left=rot(10) + pos(0, 0.3 * k, 0),
                        ear_right=rot(25), ear_left=rot(25)),
        "neck_out": neck_out, "k": k,
    }


POSES = {name: pose for name, pose in poses(GEOM[None]).items() if isinstance(pose, Pose)}


def build(form=None):
    g = GEOM[form]
    P = poses(g)
    mob = Model("european_rabbit")

    body = mob.add(Part("body", pivot=g["body"]))
    body.add(Box("rump", g["rump"][0])).at(g["rump"][1])
    body.add(Box("chest", g["chest"][0])).at(g["chest"][1])

    head = body.add(Part("head", pivot=g["head"]))            # the neck, at the chest's front top
    skull = head.add(Box("skull", (4, 3, 3))).at(g["skull"])
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])

    size, corner = g["ear"]
    ear = head.add(Part("ear_right", pivot=(1, corner[1], corner[2]), rotation=EAR_TILT))
    ear.add(Box("ear_right", size)).at(corner)
    head.add(mirror(ear))

    size, corner, pivot = g["front"]
    front = Part("front_leg_right", pivot=pivot)
    front.add(Box("front_leg_right", size)).at(corner)
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", pivot=g["hip"])           # the hip, high in the haunch
    hind.add(Box("thigh_right", g["thigh"][0])).at(g["thigh"][1])
    hind.add(Box("hind_foot_right", g["foot"][0])).at(g["foot"][1])
    body.add(hind)
    body.add(mirror(hind))

    tail = body.add(Part("tail", pivot=g["tail"][0], rotation=(-25, 0, 0)))
    tail.add(Box("tail", (2, 2, 2))).at(g["tail"][1])

    walk(mob, P)
    run(mob, P)
    breathe(mob)
    graze(mob, P)
    sleep(mob, P)
    lookout(mob, P)
    alert(mob, P)
    gestures(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, g, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, g, blink=True, coat=coat))
    return mob


def walk(mob, P):
    """The slow hop: both hind feet swing past together, the back arches and stretches once a hop, the head
    steadies against it, the ears follow late."""
    anim = mob.animation("walk", WALK, "loop")
    result = gait.walk(mob, anim, HOP, swing=20, lift=P["k"],      # note 5: the kit's short legs lift less
                       body=gait.body_motion(pitch=wave(3, WALK, 0.05), heave=wave(0.3, WALK, -0.125)))
    curve(anim, "head", "rotation", x=wave(-2.5, WALK, 0.0))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(5, WALK, -0.15))
    curve(anim, "tail", "rotation", x=wave(4, WALK, -0.1))
    return result


def run(mob, P):
    """The dash: a bound with a long flight, the ears laid back, the scut up showing its white."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, BOUND, swing=RUN_SWING, lift=1.3 * P["k"],
                       body=gait.body_motion(pitch=wave(4, RUN, 0.05), heave=wave(0.3, RUN, -0.125)))
    curve(anim, "head", "rotation", x=wave(-3, RUN, 0.0))
    curve(anim, "head", "position", y=0.7 * P["k"], z=-0.4 * P["k"])            # stretched out ahead, clear of the reaching forepaws
    for ear in EARS:
        curve(anim, ear, "rotation", x=40 + wave(4, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-30 + wave(6, RUN, -0.12))
    return result


def breathe(mob):
    """Fast breathing while it stands: the round body up to 4 % wider, about two breaths a second."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 0.5), y=1.005 + wave(0.005, 0.5))


def graze(mob, P):
    """The muzzle down to the grass (the way in), quick nibbles four a second (the loop section, 0.6 to 2.6 s), the
    head up again. Only the head and ears: it plays over the slow hop."""
    anim = mob.animation("graze", 3.1, "once")
    t = Timeline(anim, tolerance=SEAM)
    t.at(0, REST).at(0.4, P["nibble"], lag={"ear_right": 0.08, "ear_left": 0.08})
    t.hold(until=2.7, lag={})
    t.at(3.1, REST, ease="out")
    t.add("head", "rotation", x=between(wave(3, 0.25), 0.4, 2.8))
    t.write()


def look(turn, body=REAR, head=HEAD_UP):
    """The head's rotation that turns the face `turn` degrees about the world's up axis while the body is reared
    `body` degrees and the head pitched `head` against it (the marmot's look())."""
    m = rotation(-body, 0, 0) @ rotation(0, turn, 0) @ rotation(body + head, 0, 0)
    return rot(math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(-m[2, 0])),
               math.degrees(math.atan2(m[1, 0], m[0, 0])))


def lookout(mob, P):
    """Sits up tall on the haunches, forepaws at the chest; on watch (the loop section, 0.55 to 3.95 s) the head turns
    in short jerks; then drops back down. Claims the body, legs and tail, not the head."""
    anim = mob.animation("lookout", 4.4, "once")
    t = Timeline(anim, planted=HIND, tolerance=SEAM)
    late = {"front_leg_right": 0.06, "front_leg_left": 0.06, "ear_right": 0.08, "ear_left": 0.08}
    t.at(0, REST).at(0.4, P["upright"], ease="overshoot", amount=0.06, lag=late)
    t.hold(until=0.6, lag={})
    for start, turn in ((0.9, 35), (1.8, -35), (2.7, 12), (3.4, 0)):
        t.at(start + 0.12, P["upright"] | Pose(head=look(turn) + P["neck_out"]), ease="out").hold(until=start + 0.55)
    t.at(4.3, REST, lag=late)
    t.hold(until=4.4, lag={})
    t.write()


def thump(t, start, length=0.18, height=0.7):
    """Both hind feet lifted and slammed down together."""
    for leg in HIND:
        t.add(leg, "position", y=lambda x, s=start: height * np.sin(np.pi * np.clip((x - s) / length, 0, 1)))
        t.add(leg, "rotation", x=lambda x, s=start: -8 * np.sin(np.pi * np.clip((x - s) / length, 0, 1)))


def alert(mob, P):
    """Freezes low with the head and ears up (the way in), drums both hind feet twice, holds still and listens (the
    loop section, 1.0 to 2.0 s), then relaxes. The game turns the head towards the noise."""
    anim = mob.animation("alert", 2.5, "once")
    t = Timeline(anim, tolerance=SEAM)
    t.at(0, REST).at(0.25, P["freeze"], ease="out", lag={"ear_right": 0.04, "ear_left": 0.04, "tail": 0.06})
    t.hold(until=2.0, lag={})
    t.at(2.5, REST, lag={})
    thump(t, 0.35, height=0.7 * P["k"])
    thump(t, 0.62, height=0.7 * P["k"])
    t.write()


def sleep(mob, P):
    """Settles (the way in): a look at the spot, down flat on the belly with the legs tucked, ears laid back.
    Asleep (the loop section, 1.8 to 7.8 s): slow breathing, one breath in 2 s, an ear twitching once. The way
    out: the head comes up, it gets up (the card's hurry stretch, 8.8 to 9.5 s), stretches with the front low and
    shakes its head, the ears after it."""
    anim = mob.animation("sleep", 11.8, "once")
    t = Timeline(anim, ground=True, tolerance=SEAM)
    t.at(0, REST).at(0.4, P["settle"])
    t.at(1.2, P["down"], ease="in", lag={"ear_right": 0.15, "ear_left": 0.2})
    t.hold(until=8.0, lag={})
    t.at(8.6, P["waking"], ease="out", lag={"ear_right": 0.1, "ear_left": 0.12})
    t.hold(until=8.8, lag={})
    t.at(9.5, REST)
    t.at(10.1, P["stretch"], lag={"ear_right": 0.08, "ear_left": 0.08})
    t.hold(until=10.5, lag={})
    t.at(10.9, REST, lag={})
    t.hold(until=11.8)
    t.add("body", "scale", x=between(wave(0.025, 2.0), 1.6, 8.0))
    t.add("ear_left", "rotation", z=twitch(4.2, -6, 0.4))
    decay = lambda s: np.clip(1 - (s - 11.0) / 0.6, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("ear_right", 16, 0.05), ("ear_left", 16, 0.05)):
        shake = wave(amount, 0.18, -delay / 0.18)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), 11.0, 11.7, fade=0.06))
    t.write()


def gestures(mob):
    """Played by the game at random: an ear flicks back and out; the nose lifts and works the air."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18, 0.25), z=twitch(0.05, 10 * sign, 0.25))
    anim = mob.animation("sniff", 1.0, "once")
    lift = lambda s: 6 * np.sin(np.pi * np.clip((s - 0.05) / 0.9, 0, 1))
    curve(anim, "head", "rotation", x=lambda s: lift(s) + between(wave(2, 0.2), 0.25, 0.8, fade=0.08)(s))
