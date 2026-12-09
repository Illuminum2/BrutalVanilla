"""The common ostrich (the main model: the adult male).

Size: card 1.6 x 2.4 x 0.9 blocks -> 38 high, 26 long from the beak's tip to the tail's
end. A real male stands 2.1 to 2.8 m to the head, the back about 1.4 m, the body about
1 m long without neck and tail: the model's back at 24 texels (1.5 blocks), the torso 16
long (1.0), 12 wide (0.75, the folded wings outside it make 14 = 0.9).

Closest mobs: the grey heron (18 boxes, a long-legged, long-necked bird; legs 1 wide, the
neck two boxes leaning against each other, head and bill) and the golden eagle (20 boxes).
The ostrich keeps the heron's way of building with fewer boxes: 14.

Part list (texels, w x h x l):
  body                torso 12x10x16, the hips inside it
    neck              neck_lower 4x9x4, leaning NECK_LEAN forward from the shoulders
      neck_upper      neck_upper 2x9x2, upright
        head          skull 4x3x4, beak 2x1x3
    wing_right/left   1x8x12 on the flanks, hanging a texel below the belly (the white plumes)
    tail              8x5x3, the plume tuft drooping TAIL_DROOP degrees
  leg_right/left      thigh 4x10x4: the bare drumstick from the hip to the ankle
    foot_right/left   shank 2x8x2 from the ankle down, toes 2x1x4 (the two toes painted)
  14 boxes.

Proportion sheet (of the torso's length 16):
  legs: ankle at 8, belly at 14, hip at 17 -> hip height 1.06 (heron 0.88, a much
        longer-legged look, as the real bird: legs about 1.2 m under a 1 m body)
  neck: 15 high from the shoulders (21) to the head (36) -> 0.94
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

NECK_LEAN = 14   # degrees the lower neck leans forward at rest
TAIL_DROOP = 20  # degrees the tail tuft hangs down at rest
HIP = (2, 17, 0)      # right hip, inside the torso
ANKLE = (3, 8, 0)     # right ankle


def leg():
    """The right leg: the thick bare thigh from the hip, the thin shank and the toes from the
    ankle, which bends backwards as in every bird."""
    part = Part("leg_right", pivot=HIP)
    part.add(Box("thigh_right", (4, 10, 4))).at((1, 7, -2))
    foot = part.add(Part("foot_right", pivot=ANKLE))
    foot.add(Box("shank_right", (2, 8, 2))).at((2, 0, -1))
    foot.add(Box("toes_right", (2, 1, 4))).at((2, 0, -4))
    return part


def wing():
    """The right wing folded on the flank, hanging a texel below the belly."""
    part = Part("wing_right", pivot=(6, 21, -5))   # the shoulder: the wing's top front inner edge
    part.add(Box("wing_right", (1, 8, 12))).at((6, 13, -5))
    return part


def build(form=None):
    mob = Model("common_ostrich")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("torso", (12, 10, 16))).at((-6, 14, -8))

    neck = body.add(Part("neck", pivot=(0, 22, -7), rotation=(-NECK_LEAN, 0, 0)))
    neck.add(Box("neck_lower", (4, 9, 4))).at((-2, 20, -9))
    upper = neck.add(Part("neck_upper", pivot=(0, 28, -7), rotation=(NECK_LEAN, 0, 0)))
    upper.add(Box("neck_upper", (2, 9, 2))).at((-1, 27, -8))
    head = upper.add(Part("head", pivot=(0, 35, -7)))
    head.add(Box("skull", (4, 3, 4))).at((-2, 35, -9))
    head.add(Box("beak", (2, 1, 3))).at((-1, 35, -12))

    tail = body.add(Part("tail", pivot=(0, 22, 8), rotation=(TAIL_DROOP, 0, 0)))
    tail.add(Box("tail", (8, 5, 3))).at((-4, 18, 7))

    right_wing = body.add(wing())
    body.add(mirror(right_wing))
    right_leg = mob.add(leg())
    mob.add(mirror(right_leg))

    walk(mob)
    run(mob)
    breathe(mob)
    graze(mob)
    attack(mob)
    warn(mob)
    fly(mob)
    sleep(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob


# Gaits (behaviour.md, Gait): left and right half a cycle apart, each with the same foot landing first.
WALK_GAIT = {"left": (0.0, 0.6), "right": (0.5, 0.6)}
RUN_GAIT = {"left": (0.0, 0.35), "right": (0.5, 0.35)}
WALK_SWING, RUN_SWING = 20, 32   # degrees each way: long light legs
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
    """A two-beat walk, the body rocking a little over the planted foot, the neck nodding
    forward at each step, the tail and the wings following late and small."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, WALK_GAIT, swing=WALK_SWING, lift=1,
                       body=gait.body_motion(roll=1.5, heave=0.2, surge=0.2, sway=0.15))
    fold_ankles(anim, WALK_GAIT, 1.2, WALK_FOLD)
    curve(anim, "neck", "rotation", x=wave(-3, 0.6, -0.05))
    curve(anim, "head", "rotation", x=wave(3, 0.6, -0.05))       # the beak stays level
    curve(anim, "tail", "rotation", x=wave(2, 0.6, -0.15), y=wave(2, 1.2, -0.2))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "rotation", z=wave(1.5 * sign, 1.2, -0.15))
    return result


RUN = 0.5   # seconds a cycle: two long strides
RUNNING = Pose(neck=rot(-38), neck_upper=rot(18), head=rot(18), tail=rot(-12),
               wing_right=rot(0, 0, 28), wing_left=rot(0, 0, -28))


def run(mob):
    """A run with a flight phase: long strides, the shanks folding high behind; the neck
    forward and low, the head level; the wings half open for balance; the body bounces once a step."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, RUN_GAIT, swing=RUN_SWING, lift=2,
                       body=gait.body_motion(heave=0.4, roll=1))
    fold_ankles(anim, RUN_GAIT, RUN, RUN_FOLD)
    t = Timeline(anim)
    t.at(0, RUNNING).hold(until=RUN)
    t.add("neck", "rotation", x=wave(-3, RUN / 2, -0.1))
    t.add("wing_right", "rotation", z=wave(5, RUN / 2, -0.15))
    t.add("wing_left", "rotation", z=wave(-5, RUN / 2, -0.15))
    t.add("tail", "rotation", x=wave(4, RUN / 2, -0.2))
    t.write()
    return result


HIP_POINT = (0, 17, 0)   # the hips: the body turns about them when it bends forward or sits
# Poses (offsets from rest). +x rotation tips a part's top backwards: on body, neck and head
# it lifts the beak; on a leg (hanging below its hip) it swings the foot forward. +z on the
# right wing swings its lower edge out.
PECK = Pose(body=rot(-35, about=HIP_POINT), neck=rot(-105), neck_upper=rot(0), head=rot(50),
            tail=rot(-10))
LOOK_UP = Pose(body=rot(-14, about=HIP_POINT), neck=rot(-22), neck_upper=rot(-6), head=rot(16))
KICK_RAISED = Pose(body=rot(8, about=HIP_POINT), leg_right=rot(70), foot_right=rot(-70), neck=rot(6), head=rot(-6))
KICK = Pose(body=rot(4, about=HIP_POINT), leg_right=rot(40), foot_right=rot(-5), neck=rot(-8), head=rot(4))
_SPREAD = Pose(wing_right=rot(-10, 0, 75))
THREAT = (Pose(body=scale(1.04, 1.03, 1.0), neck=rot(-30), neck_upper=rot(-10), head=rot(34), tail=rot(-35))
          | _SPREAD | _SPREAD.mirrored())
_FLAP = Pose(wing_right=rot(0, 0, 85))
FALLING = _FLAP | _FLAP.mirrored() | Pose(neck=rot(10), head=rot(-6), leg_right=rot(8), leg_left=rot(8),
                                         foot_right=rot(-10), foot_left=rot(-10))
SIT_DROP = 10   # texels the body sinks to sit on its folded legs
_FOLD = Pose(leg_right=rot(-58) + pos(0, -SIT_DROP, 0), foot_right=rot(140))
SITTING = Pose(body=pos(0, -SIT_DROP, 0)) | _FOLD | _FOLD.mirrored()
SLEEPING = SITTING | Pose(neck=rot(-114), neck_upper=rot(-2), head=rot(32), tail=rot(-5))
POSES = {"peck": PECK, "look_up": LOOK_UP, "kick_raised": KICK_RAISED, "kick": KICK, "threat": THREAT,
         "falling": FALLING, "sitting": SITTING, "sleeping": SLEEPING}

BREATH = 3.0   # seconds a breath: a large animal


def breathe(mob):
    """The torso widens and narrows, 0 to 2 % (0.24 texel on the 12-wide torso), one breath in 3 s.
    The folded wings ride out on the flanks with it; the neck and the tail keep their size."""
    anim = mob.animation("breathe", 2 * BREATH, "loop")
    width = 1.01 + wave(0.01, BREATH)
    curve(anim, "body", "scale", x=width)
    for part in ("neck", "tail"):        # on the centre line: only their width is given back
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


FIT = {"rotation": 0.1, "position": 0.01, "scale": 0.001}   # loop sections' ends meet within 0.2 deg
PECK_EVERY = 0.45   # seconds a peck


def graze(mob):
    """The body tips forward about the hips and the neck bends down until the beak is a texel
    over the ground; four quick pecks, the head up to look round, down again, four more pecks
    (the loop); up again. The feet stay where they are."""
    anim = mob.animation("graze", 6.8, "once")
    t = Timeline(anim, tolerance=FIT)
    late = {"tail": 0.12, "head": 0.08}
    t.at(0, REST).at(0.9, PECK, lag=late)
    t.hold(until=1.1)
    t.hold(until=2.9)
    t.at(3.4, LOOK_UP, lag={"head": -0.05})
    t.hold(until=3.9)
    t.at(4.5, PECK, lag={"head": 0.06})
    t.hold(until=5.9)
    t.at(6.6, REST, lag={"tail": 0.1})
    pecks = lambda start, end: between(wave(-5, PECK_EVERY, -start / PECK_EVERY), start, end, fade=0.1)
    t.add("neck_upper", "rotation", x=lambda u: pecks(1.1, 2.9)(u) + pecks(4.55, 5.9)(u))
    return t.write()


def attack(mob):
    """The forward kick: the weight goes back onto the left leg, the right leg lifts high in front
    with the shank folded, then strikes forward and down with the claw (the hit), and comes back."""
    anim = mob.animation("attack", 1.3, "once")
    t = Timeline(anim, tolerance=FIT)
    t.at(0, REST).at(0.3, KICK_RAISED, ease="out", lag={"tail": 0.08})
    t.at(0.45, KICK, ease="in", lag={})
    t.hold(until=0.6)
    t.at(1.2, REST, lag={"tail": 0.1})
    return t.write()


SWAY = 1.2   # seconds a sway of the neck in the threat


def warn(mob):
    """The threat: the wings spread and lift, the plumage puffs up, the tail rises, the neck comes
    low and forward; the neck sways from side to side with the head held at the threat, the
    raised wings shiver, a hiss (a jerk of the head) each round (the loop); back."""
    anim = mob.animation("warn", 3.9, "once")
    t = Timeline(anim, tolerance=FIT)
    t.at(0, REST).at(0.5, THREAT, ease="out", lag={"tail": 0.1, "wing_right": 0.05, "wing_left": 0.05})
    t.hold(until=3.1)
    t.at(3.8, REST, lag={"tail": 0.1})
    side = lambda a, phase=0.0: between(wave(a, SWAY, -0.7 / SWAY + phase), 0.7, 3.1, fade=0.3)
    t.add("neck", "rotation", y=side(9))
    t.add("head", "rotation", y=side(-7, -0.05), x=lambda u: twitch(1.3, -8, 0.3)(u) + twitch(2.5, -8, 0.3)(u))
    t.add("wing_right", "rotation", z=between(wave(3, 0.2, -0.7 / 0.2), 0.7, 3.1))
    t.add("wing_left", "rotation", z=between(wave(-3, 0.2, -0.7 / 0.2), 0.7, 3.1))
    return t.write()


FLAP = 0.3   # seconds a wingbeat: fast and wild


def fly(mob):
    """It cannot fly: falling, the spread wings flap fast and wide, the legs dangle and kick."""
    anim = mob.animation("fly", 2 * FLAP, "loop")
    t = Timeline(anim, tolerance=FIT)
    t.at(0, FALLING).hold(until=2 * FLAP)
    t.add("wing_right", "rotation", z=wave(25, FLAP))
    t.add("wing_left", "rotation", z=wave(-25, FLAP))
    t.add("leg_right", "rotation", x=wave(6, 2 * FLAP))
    t.add("leg_left", "rotation", x=wave(-6, 2 * FLAP))
    t.add("neck", "rotation", x=wave(3, FLAP, 0.25))
    t.add("tail", "rotation", x=wave(5, FLAP, 0.15))
    return t.write()


ASLEEP = 4.6    # the loop section: two breaths of 3 s, the neck flat on the ground
WAKE = ASLEEP + 6.0


def sleep(mob):
    """It folds its legs and sits down on them, the neck upright; then the neck sinks forward until
    it lies flat along the ground, and it sleeps, breathing slowly (the loop). The neck comes up
    and it looks round, it stands up (the hurry stretch), and shakes its plumage."""
    anim = mob.animation("sleep", WAKE + 4.4, "once")
    t = Timeline(anim, ground=True, tolerance=FIT)
    t.at(0, REST).at(1.8, SITTING, lag={"neck": 0.15, "tail": 0.2})
    t.hold(until=2.6)
    t.at(4.2, SLEEPING, lag={"head": 0.2, "neck_upper": 0.1})
    t.hold(until=WAKE)
    t.at(WAKE + 1.0, SITTING, lag={"head": 0.1})
    t.hold(until=WAKE + 1.8)
    t.at(WAKE + 3.2, REST, lag={"neck": 0.1, "tail": 0.15})         # the hurry stretch: it stands up
    t.hold(until=WAKE + 4.4, lag={})
    breath = lambda a: between(wave(a, 3.0, -ASLEEP / 3.0), ASLEEP, WAKE, fade=0.3)
    t.add("body", "rotation", x=breath(0.6))
    t.add("neck", "rotation", x=breath(-0.4))
    t.add("head", "rotation", y=between(wave(18, 1.2, -(WAKE + 1.0) / 1.2), WAKE + 1.0, WAKE + 1.9, fade=0.2))
    shake = lambda a, lag, axis_period=0.2: between(wave(a, axis_period, -(WAKE + 3.3 + lag) / axis_period),
                                                    WAKE + 3.3 + lag, WAKE + 4.3, fade=0.35)
    t.add("head", "rotation", z=shake(10, 0.0))
    t.add("neck", "rotation", z=shake(4, 0.04))
    t.add("body", "rotation", z=shake(3, 0.08))
    t.add("wing_right", "rotation", z=shake(8, 0.1))
    t.add("wing_left", "rotation", z=shake(-8, 0.1))
    t.add("tail", "rotation", y=shake(10, 0.16))
    return t.write()
