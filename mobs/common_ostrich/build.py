"""The common ostrich (the main model: the adult male).

Size: card 1.6 x 2.4 x 0.9 blocks -> 38 high, 26 long from the beak's tip to the tail's
end. A real male stands 2.1 to 2.8 m to the head, the back about 1.4 m, the body about
1 m long without neck and tail: the model's back at 24 texels (1.5 blocks), the torso 15
long (0.9), 12 wide (0.75, the folded wings outside it make 14 = 0.9).

Closest mobs: the grey heron (18 boxes, a long-legged, long-necked bird; legs 1 wide, the
neck two boxes leaning against each other, head and bill) and the golden eagle (20 boxes).
The ostrich keeps the heron's way of building with fewer boxes: 16.

Part list (texels, w x h x l):
  body                torso 12x10x15, the hips inside
    neck              neck_base 4x5x4, the feathered root out of the breast, neck_lower 2x7x3,
                      leaning NECK_LEAN forward
      neck_upper      neck_upper 2x9x2, leaning half as much: one slim tapering neck
        head          skull 4x3x4, beak 2x1x3
    wing_right/left   1x8x12 on the flanks, hanging a texel below the belly (the white plumes)
    tail              6x2x6, the plume tuft hanging TAIL_DROOP degrees from the rump
  leg_right/left      thigh 4x10x4: the bare drumstick from the hip to the ankle
    foot_right/left   shank 2x8x2 from the ankle down, toes 2x1x5, one foot box as on
                      every bird
  15 boxes.

Proportion sheet (of the body's length 16 with the neck's root):
  legs: ankle at 8, belly at 14, hip at 17 -> hip height 1.06 (heron 0.88, a much
        longer-legged look, as the real bird: legs about 1.2 m under a 1 m body)
  neck: 14 high from the chest (21) to the head (35) -> 0.88
  head: 4 long + beak 3 = 0.44; 4 wide on a 12-wide body: small, the real bird's look
  thigh 4x4 against the shank 2x2: the thick bare drumstick over the thin shank

Signature features: the long bare neck with the small flat head, the round black body
with the drooping white wing plumes and tail, the thick bare thighs on thin shanks.

Front of the head (x -2..2, y 38 down to 35; E eye, the beak below in the middle):
  . . . .
  E . . E     the eyes large, on the sides, one texel high, at the top front of the skull
  . . . .
  . b b .     the beak, 2 wide, 1 high, in front of the bottom row
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = 10   # degrees the lower neck leans forward at rest, the upper half as much, the head level
TAIL_DROOP = 45  # degrees the tail tuft hangs down at rest

# The body per form: each box as (size, corner), each pivot. The female is the male's body in her
# own plumage (a difference in size alone is not a form: the game scales). The young is a chick of
# a few weeks to months, the back 11 high against 24 (0.46): a body 8x6x10, a short neck of
# two 2x4x2 boxes, the adult's 4x3x4 head on it (a large head), short thick legs (hip 7 of 18 high).
MALE = dict(
    body=(0, 17, 0), torso=((12, 10, 15), (-6, 14, -7)),
    neck=(0, 21, -7), neck_base=((4, 5, 4), (-2, 20, -9)), neck_lower=((2, 7, 3), (-1, 22, -8)),
    neck_upper=(0, 28, -7), neck_upper_box=((2, 9, 2), (-1, 27, -8)),
    head=(0, 35, -7), skull=((4, 3, 4), (-2, 35, -9)), beak=((2, 1, 3), (-1, 35, -12)),
    tail=(0, 22, 8), tail_box=((6, 2, 6), (-3, 21, 7)),
    wing=(6, 21, -5), wing_box=((1, 8, 12), (6, 13, -5)),
    hip=(2, 17, 0), thigh=((4, 10, 4), (1, 7, -2)),
    ankle=(3, 8, 0), shank=((2, 8, 2), (2, 0, -1)), toes=((2, 1, 5), (2, 0, -4)),
)
CHICK = dict(
    body=(0, 7, 0), torso=((8, 6, 10), (-4, 5, -5)),
    neck=(0, 10, -4), neck_lower=((2, 4, 2), (-1, 9, -5)),
    neck_upper=(0, 12, -4), neck_upper_box=((2, 4, 2), (-1, 12, -5)),
    head=(0, 15, -4), skull=((4, 3, 4), (-2, 15, -6)), beak=((2, 1, 2), (-1, 15, -8)),
    tail=(0, 10, 5), tail_box=((4, 2, 3), (-2, 9, 4)),
    wing=(4, 10, -3), wing_box=((1, 4, 6), (4, 6, -3)),
    hip=(2, 7, 0), thigh=((2, 5, 2), (1, 2, -1)),
    ankle=(2, 3, 0), shank=((2, 3, 2), (1, 0, -1)), toes=((2, 1, 3), (1, 0, -3)),
)
BODY = {None: MALE, "female": MALE, "young": CHICK}


def box(part, name, geo):
    size, corner = geo
    return part.add(Box(name, size)).at(corner)


def leg(g):
    """The right leg: the thick bare thigh from the hip, the thin shank and the toes from the
    ankle, which bends backwards as in every bird."""
    part = Part("leg_right", pivot=g["hip"])
    box(part, "thigh_right", g["thigh"])
    foot = part.add(Part("foot_right", pivot=g["ankle"]))
    box(foot, "shank_right", g["shank"])
    box(foot, "toes_right", g["toes"])
    return part


def wing(g):
    """The right wing folded on the flank, hanging a texel below the belly; its pivot the shoulder,
    the wing's top front inner edge."""
    part = Part("wing_right", pivot=g["wing"])
    box(part, "wing_right", g["wing_box"])
    return part


def build(form=None):
    """The main model (the male), or a form: "female" (grey-brown plumage) or "young" (the chick)."""
    mob = Model("common_ostrich")
    g = BODY[form]
    P.clear()
    P.update(poses(g))

    body = mob.add(Part("body", pivot=g["body"]))
    box(body, "torso", g["torso"])

    neck = body.add(Part("neck", pivot=g["neck"], rotation=(-NECK_LEAN, 0, 0)))
    if "neck_base" in g:
        box(neck, "neck_base", g["neck_base"])
    box(neck, "neck_lower", g["neck_lower"])
    upper = neck.add(Part("neck_upper", pivot=g["neck_upper"], rotation=(NECK_LEAN / 2, 0, 0)))
    box(upper, "neck_upper", g["neck_upper_box"])
    head = upper.add(Part("head", pivot=g["head"], rotation=(NECK_LEAN / 2, 0, 0)))
    box(head, "skull", g["skull"])
    box(head, "beak", g["beak"])

    tail = body.add(Part("tail", pivot=g["tail"], rotation=(TAIL_DROOP, 0, 0)))
    box(tail, "tail", g["tail_box"])

    right_wing = body.add(wing(g))
    body.add(mirror(right_wing))
    right_leg = mob.add(leg(g))
    mob.add(mirror(right_leg))

    walk(mob)
    run(mob)
    breathe(mob)
    graze(mob)
    attack(mob)
    warn(mob)
    fly(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Gaits (behaviour.md, Gait): left and right half a cycle apart, each with the same foot landing first.
WALK_GAIT = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
RUN_GAIT = {"left": (0.0, 0.3), "right": (0.5, 0.3)}
WALK_SWING, RUN_SWING = 20, 36   # degrees each way: long light legs
WALK_FOLD, RUN_FOLD = 30, 75   # degrees the shank folds back at most in the swing


def swinging(t, touchdown, duty, period):
    """0 while the foot is down, rising to 1 and back over the swing (sin squared, so it starts
    and ends slowly: the toes must not move back faster than the swinging leg carries them forward,
    or the foot would read as still down)."""
    u = np.mod(np.asarray(t, dtype=float) / period - touchdown - duty, 1) / (1 - duty)
    return np.where(u < 1, np.sin(np.pi * np.clip(u, 0, 1)) ** 2, 0)


def fold_ankles(anim, table, period, degrees):
    """While a foot swings the shank folds back at the ankle (the bird's backward-bending
    'knee') and swings out straight again before it lands; it is straight while the foot is down."""
    for side, (down, duty) in table.items():
        curve(anim, f"foot_{side}", "rotation",
              x=lambda t, d=down, f=duty: -degrees * swinging(t, d, f, period))


def walk(mob):
    """A two-beat walk, the body rocking a little over the planted foot, the neck swaying
    once a stride, the tail and the wings following late and small."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, WALK_GAIT, swing=WALK_SWING, lift=1,
                       body=gait.body_motion(roll=1.5, heave=0.2, surge=0.2, sway=0.15))
    fold_ankles(anim, WALK_GAIT, 1.2, WALK_FOLD)
    curve(anim, "neck", "rotation", x=wave(-2, 1.2, -0.05))
    curve(anim, "head", "rotation", x=wave(2, 1.2, -0.05))       # the beak stays level
    curve(anim, "tail", "rotation", y=wave(2, 1.2, -0.2))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "rotation", z=wave(1.5 * sign, 1.2, -0.15))
    return result


RUN = 0.45   # seconds a cycle: two long strides, about 2.2 a second as in the real bird
RUNNING = Pose(neck=rot(-34), neck_upper=rot(13), head=rot(21), tail=rot(-12),
               wing_right=rot(0, 0, 28), wing_left=rot(0, 0, -28))


def run(mob):
    """A run with a flight phase: long strides, the shanks folding high behind; the neck
    forward and low, the head steady; the wings half open for balance; the body glides
    over the legs, rolling a little once a stride (carried by the legs it shook at this speed)."""
    anim = mob.animation("run", RUN, "loop")
    size = mob.part("leg_right").pivot[1] / MALE["hip"][1]
    result = gait.walk(mob, anim, RUN_GAIT, swing=RUN_SWING, lift=max(2, 3 * size), bob=None)
    curve(anim, "body", "rotation", z=wave(1, RUN, -0.15))
    fold_ankles(anim, RUN_GAIT, RUN, RUN_FOLD * size)   # the chick's long toes would dip in a deep fold
    t = Timeline(anim)
    t.at(0, RUNNING).hold(until=RUN)
    t.add("wing_right", "rotation", z=wave(3, RUN, -0.15))
    t.add("wing_left", "rotation", z=wave(3, RUN, -0.15))   # both lean with the roll
    t.add("tail", "rotation", y=wave(3, RUN, -0.2))
    t.write()
    return result


# Poses (offsets from rest). +x rotation tips a part's top backwards: on body, neck and head
# it lifts the beak; on a leg (hanging below its hip) it swings the foot forward. +z on the
# right wing swings its lower edge out. The body turns about the hips (its pivot).
# Per form where the body differs: how far the body and neck bend to bring the beak a texel over the
# ground; how far the body sinks until the belly lies on the ground, the folded legs' slide forward and
# the wings' lift (they hang below the male's belly); the neck, its upper half and the head asleep.
REACH = {"male": dict(body=-30, neck=-85, upper=-45, head=85, drop=14, forward=-3, lift=1, sleep=(-14, 24, -18)),
         "chick": dict(body=-25, neck=-99, upper=-1, head=45, drop=5, forward=-1, lift=0, sleep=(-8, 14, -12))}


def poses(g):
    """Every pose for the body g (MALE or CHICK)."""
    r = REACH["chick" if g is CHICK else "male"]
    hips = (0, g["body"][1], 0)
    spread = Pose(wing_right=rot(-10, 0, 75))
    flap = Pose(wing_right=rot(0, 0, 85))
    # The legs fold back under the hips, the shank along the thigh: at 90 degrees the whole leg lies in the
    # body. While they still carry it, the hips sink by what the fold takes from the leg's length.
    hip = g["hip"][1]
    def seated(fold, sink, slide=0.0, lift=0.0):
        leg = Pose(leg_right=rot(-fold) + pos(0, -sink, slide), foot_right=rot(2 * fold), wing_right=pos(0, lift, 0))
        return Pose(body=pos(0, -sink, 0)) | leg | leg.mirrored()
    carried = lambda fold: seated(fold, hip * (1 - np.cos(np.radians(fold))) - 0.5 * fold / 60, r["forward"] * fold / 90)
    sitting = seated(90, r["drop"], r["forward"], r["lift"])
    neck, upper, head = r["sleep"]
    return {
        "peck": Pose(body=rot(r["body"], about=hips), neck=rot(r["neck"]), neck_upper=rot(r["upper"]),
                     head=rot(r["head"]), tail=rot(-10)),
        "kick_raised": Pose(body=rot(8, about=hips), leg_right=rot(70), foot_right=rot(-70), neck=rot(4), head=rot(-12)),
        "kick": Pose(body=rot(4, about=hips), leg_right=rot(40), foot_right=rot(-5), neck=rot(-8), head=rot(4)),
        "threat": (Pose(body=scale(1.04, 1.03, 1.0), neck=rot(-38), neck_upper=rot(5), head=rot(30), tail=rot(-35))
                   | spread | spread.mirrored()),
        "falling": flap | flap.mirrored() | Pose(neck=rot(2), head=rot(-4), leg_right=rot(8), leg_left=rot(8),
                                                 foot_right=rot(-10), foot_left=rot(-10)),
        "knees": carried(35), "kneeling": carried(60),
        "sitting": sitting,
        "sleeping": sitting | Pose(neck=rot(neck), neck_upper=rot(upper), head=rot(head)),
    }


POSES = poses(MALE)   # the main model's, for preview and measure
P = dict(POSES)       # the poses of the body being built: build() sets them

BREATH = 3.0   # seconds a breath: a large animal


def breathe(mob):
    """The torso widens and narrows, 0 to 2 % (0.24 texel on the 12-wide torso), one breath in 3 s.
    The folded wings ride out on the flanks with it; the neck and the tail keep their size."""
    anim = mob.animation("breathe", BREATH, "loop")
    width = 1.01 + wave(0.01, BREATH)
    curve(anim, "body", "scale", x=width)
    for part in ("neck", "tail"):        # on the centre line: only their width is given back
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


FIT = {"rotation": 0.1, "position": 0.01, "scale": 0.001}   # loop sections' ends meet within 0.2 deg
PECK = 0.6   # seconds a peck


def graze(mob):
    """The body tips forward about the hips and the neck bends down until the beak is a texel
    over the ground; one peck and a pause (the loop); up again. The feet stay where they are."""
    anim = mob.animation("graze", 3.6, "once")
    t = Timeline(anim, tolerance=FIT)
    late = {"tail": 0.12, "head": 0.08}
    t.at(0, REST).at(0.9, P["peck"], lag=late)
    t.hold(until=2.4)
    t.at(3.4, REST, lag={"tail": 0.1})
    t.hold(until=3.6, lag={})
    t.add("neck_upper", "rotation", x=twitch(1.35, 10, PECK))   # the head draws back and dips again
    return t.write()


def attack(mob):
    """The forward kick: the weight goes back onto the left leg, the right leg lifts high in front
    with the shank folded, then strikes forward and down with the claw (the hit), and comes back."""
    anim = mob.animation("attack", 1.3, "once")
    t = Timeline(anim, tolerance=FIT)
    t.at(0, REST).at(0.3, P["kick_raised"], ease="out", lag={"tail": 0.08})
    t.at(0.45, P["kick"], ease="in", lag={})
    t.hold(until=0.6)
    t.at(1.2, REST, lag={"tail": 0.1})
    return t.write()


SWAY = 2.4   # seconds a sway of the neck in the threat


def warn(mob):
    """The threat: the wings spread and lift, the plumage puffs up, the tail rises, the neck comes
    low and forward; the neck sways once to either side with the head held at the threat, with one
    hiss (a jerk of the head; the loop); back."""
    anim = mob.animation("warn", 3.9, "once")
    t = Timeline(anim, tolerance=FIT)
    t.at(0, REST).at(0.5, P["threat"], ease="out", lag={"tail": 0.1, "wing_right": 0.05, "wing_left": 0.05})
    t.hold(until=3.1)
    t.at(3.8, REST, lag={"tail": 0.1})
    side = lambda a, phase=0.0: between(wave(a, SWAY, -0.7 / SWAY + phase), 0.7, 3.1, fade=0.3)
    t.add("neck", "rotation", y=side(9))
    t.add("head", "rotation", y=side(-7, -0.05), x=twitch(1.3, -8, 0.4))
    return t.write()


FLAP = 0.4   # seconds a wingbeat: fast and wild


def fly(mob):
    """It cannot fly: falling, the spread wings flap fast and wide (one beat), the legs dangle and kick."""
    anim = mob.animation("fly", FLAP, "loop")
    t = Timeline(anim, tolerance=FIT)
    t.at(0, P["falling"]).hold(until=FLAP)
    t.add("wing_right", "rotation", z=wave(25, FLAP))
    t.add("wing_left", "rotation", z=wave(-25, FLAP))
    t.add("leg_right", "rotation", x=wave(4, FLAP))
    t.add("leg_left", "rotation", x=wave(-4, FLAP))
    t.add("neck", "rotation", x=wave(3, FLAP, 0.25))
    t.add("tail", "rotation", x=wave(5, FLAP, 0.15))
    return t.write()


ASLEEP = 3.2    # the loop section: one breath, the neck upright
WAKE = ASLEEP + BREATH


def sleep(mob):
    """It folds its legs and sits down on them; the neck stays upright, drawn into its S, the head a little
    down and the eyes shut, and it sleeps, breathing slowly (the loop): the common sleep of an ostrich,
    which lies stretched out only for minutes. It lifts the head, stands up (the hurry stretch), and
    shakes its plumage."""
    anim = mob.animation("sleep", WAKE + 4.4, "once")
    t = Timeline(anim, ground=True, tolerance=FIT)
    t.at(0, REST).at(0.8, P["knees"], ease="in", lag={}).at(1.3, P["kneeling"], ease="linear", lag={}).at(1.9, P["sitting"], ease="out", lag={})
    t.hold(until=2.0)
    t.at(3.0, P["sleeping"], lag={"head": 0.15, "neck_upper": 0.08})
    t.hold(until=WAKE)
    t.at(WAKE + 1.0, P["sitting"], lag={"head": 0.1})
    t.hold(until=WAKE + 1.8)
    t.at(WAKE + 2.3, P["kneeling"], ease="in", lag={}).at(WAKE + 2.7, P["knees"], ease="linear", lag={})
    t.at(WAKE + 3.2, REST, ease="out", lag={})         # the hurry stretch: it stands up
    t.hold(until=WAKE + 4.4, lag={})
    breath = lambda a: between(wave(a, 3.0, -ASLEEP / 3.0), ASLEEP, WAKE, fade=0.3)
    t.add("body", "rotation", x=breath(0.6))
    t.add("neck", "rotation", x=breath(-0.4))
    t.add("head", "rotation", y=between(wave(14, 1.6, -(WAKE + 0.8) / 1.6), WAKE + 0.8, WAKE + 2.4, fade=0.2))
    shake = lambda a, lag, axis_period=0.4: between(wave(a, axis_period, -(WAKE + 3.3 + lag) / axis_period),
                                                    WAKE + 3.3 + lag, WAKE + 4.3, fade=0.35)
    t.add("head", "rotation", z=shake(10, 0.0))
    t.add("neck", "rotation", z=shake(4, 0.04))
    t.add("body", "rotation", z=shake(3, 0.08))
    t.add("wing_right", "rotation", z=shake(8, 0.1))
    t.add("wing_left", "rotation", z=shake(-8, 0.1))
    t.add("tail", "rotation", y=shake(10, 0.16))
    return t.write()
