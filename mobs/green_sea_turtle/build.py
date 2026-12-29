"""The green sea turtle (the main model: the adult female, the one that nests).

Size: card 1.3 x 0.45 x 1.1 blocks -> 21 long, 7 high, 18 wide texels. The shell is 16 long and 14
wide (1.0 x 0.88 m; a large adult's carapace is about 1.0 x 0.85 m); the head adds 5 in front.
The front flippers, swept back at rest, reach past the card's width (see measure).

Part list (texels, w x h x l):
  body                  belly 12x2x14 (the plastron), shell 14x2x16 (the carapace's rim), dome 12x3x14 on it
    head                head 6x4x6, 5 in front of the shell, 1 inside it
    front_leg_right/left  flipper 8x1x4, from the shoulder out, swept back 55 degrees, flat on the sand
    hind_leg_right/left   flipper 4x1x5, from the hip back, turned out 25 degrees
  8 boxes. A common mob; the vanilla cow has 10.

Proportion sheet (against the shell length 16):
  head 6 long = 0.38, 5 of it in front; 6 wide = 0.43 of the shell's width 14: a vanilla-large head
  front flipper 8 = 0.5 (real: about 0.5 of the carapace)
  hind flipper 5 = 0.31, 2 of it past the shell's back
  height 7 = 0.44: low, but domed: the rim's top at y 4, the dome's at y 7, the head's at y 5

Signature features: the wide shell, its dome rising 3 above a 2-high rim, the long swept-back front flippers, the
blunt head with a short beak (painted).

Face (front, 6 wide, top row first; E eye, B beak, M mouth line):
  # # # # # #   y 4   head top
  E # # # # E   y 3   eyes on the outer columns, 4 apart
  # B B B B #   y 2   beak 4 wide
  # M M M M #   y 1   mouth line under the beak
"""

import numpy as np

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHELL = (14, 2, 16)
# The flippers reach further into the belly than they show (front 4, hind 3 texels), so they can
# slide in and out of their socket in the walk without a gap opening.
FRONT_FLIPPER = (11, 1, 4)
FRONT_INSIDE = 4
FRONT_REACH = 7       # pivot to the flipper's tip
FRONT_SWEEP = 55      # degrees the front flippers are swept back at rest
HIND_FLIPPER = (4, 1, 7)
HIND_INSIDE = 3
HIND_REACH = 4
HIND_WIDTH = 4
HIND_TURN = 25        # degrees the hind flippers are turned out at rest

# The haul: one heave in 1.15 s, the plan's 0.17 blocks/s (#253). All four flippers are planted from 0 to DUTY of the cycle while
# their tips go back STRIDE texels in a straight line; then they lift and reach forward again.
HAUL = 1.15
DUTY = 0.7
STRIDE = 4.0
LIFT_FRONT = 25       # degrees the front flippers roll up while reaching forward
LIFT_HIND = 20
DROOP = 1.5           # degrees the tips press down while planted, so the tip is what stands

SWIM = 0.61           # one stroke of the front flippers: 0.7 of the 1.47-block body at the plan's 1.7 blocks/s (#253)
NECK = (0, 3, -8)


# The body by form: belly, shell, dome and head as (size, corner); the flippers' pivots. The young
# (a hatchling) has a smaller shell, domed as the adult's, so its head and flippers are large against it; the
# flippers keep their reach, so the walk fits every form. The male has the long tail.
BODIES = {
    None: {"belly": ((12, 2, 14), (-6, 0, -7)), "shell": (SHELL, (-7, 2, -8)), "dome": ((12, 3, 14), (-6, 4, -7)),
           "head": ((6, 4, 6), (-3, 1, -13)), "neck": NECK, "front": (6, 1, -4), "hind": (4, 1, 6)},
    "young": {"belly": ((8, 2, 10), (-4, 0, -5)), "shell": ((10, 1, 12), (-5, 2, -6)), "dome": ((8, 2, 10), (-4, 3, -5)),
              "head": ((6, 4, 5), (-3, 1, -10)), "neck": (0, 3, -6), "front": (4, 1, -3), "hind": (3, 1, 4)},
}
BODIES["male"] = BODIES[None]


def build(form=None):
    mob = Model("green_sea_turtle")
    shape = BODIES[form]
    body = mob.add(Part("body", pivot=(0, 3, 0)))
    for name in ("belly", "shell", "dome"):
        size, corner = shape[name]
        body.add(Box(name, size)).at(corner)

    head = body.add(Part("head", pivot=shape["neck"]))
    head.add(Box("head", shape["head"][0])).at(shape["head"][1])

    fx, fy, fz = shape["front"]
    front = Part("front_leg_right", pivot=shape["front"], rotation=(0, -FRONT_SWEEP, 0))
    front.add(Box("front_leg_right", FRONT_FLIPPER)).at((fx - FRONT_INSIDE, 0, fz - 2))
    body.add(front)
    body.add(mirror(front))

    hx, hy, hz = shape["hind"]
    hind = Part("hind_leg_right", pivot=shape["hind"], rotation=(0, HIND_TURN, 0))
    hind.add(Box("hind_leg_right", HIND_FLIPPER)).at((hx - 2, 0, hz - HIND_INSIDE))
    body.add(hind)
    body.add(mirror(hind))

    if form == "male":
        tail = body.add(Part("tail", pivot=(0, 2, 7)))
        tail.add(Box("tail", (2, 2, 7))).at((-1, 1, 6))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, form=form, blink=True))

    walk(mob)
    swim(mob)
    breathe(mob)
    sway(mob)
    graze(mob)
    dig(mob)
    sleep(mob)
    return mob


# The walk: each flipper's tip follows a straight line back while planted. The yaw that points
# the flipper at the tip and the slide along its own length that keeps the tip there are solved
# from that line, so the flipper turns as the body heaves forward past it.

def _phase(t):
    return np.mod(t / HAUL, 1.0)


def _tip_back(t):
    """How far back the tip is along its line, 0 .. STRIDE, and the lift (0 .. 1) while reaching."""
    s = _phase(t)
    planted = s < DUTY
    u = np.clip((s - DUTY) / (1 - DUTY), 0, 1)
    back = np.where(planted, STRIDE * s / DUTY, STRIDE * (1 + np.cos(np.pi * u)) / 2)
    lift = np.where(planted, 0.0, np.sin(np.pi * u))
    return back, lift


def _front(t):
    """Front right flipper: (yaw offset, roll, x, z, y) from rest; y lifts the pivot so the end inside the
    belly stays above the ground while the tip rolls up."""
    rest = np.radians(FRONT_SWEEP)
    x0, z0 = FRONT_REACH * np.cos(rest), FRONT_REACH * np.sin(rest)
    back, lift = _tip_back(t)
    z = z0 - STRIDE / 2 + back
    angle = np.arctan2(z, x0)
    slide = np.hypot(x0, z) - FRONT_REACH
    roll = LIFT_FRONT * lift - DROOP
    lift_y = np.where(roll > 0, (FRONT_INSIDE + 1) * np.sin(np.radians(roll)), 0.0)
    return (FRONT_SWEEP - np.degrees(angle), -roll, slide * np.cos(angle), slide * np.sin(angle),
            lift_y - (FRONT_REACH + slide) * np.sin(np.radians(np.minimum(roll, 0))))


def _hind(t):
    """Hind right flipper: (yaw offset, pitch, x, z, y) from rest, as _front. The tip's outer
    corner stands (the flipper leans out by DROOP), so that corner follows the line."""
    corner = np.arctan2(HIND_WIDTH / 2, HIND_REACH)
    reach = np.hypot(HIND_WIDTH / 2, HIND_REACH)
    rest = np.radians(HIND_TURN) + corner
    x0, z0 = reach * np.sin(rest), reach * np.cos(rest)
    back, lift = _tip_back(t)
    z = z0 - STRIDE / 2 + back
    angle = np.arctan2(x0, z)
    slide = np.hypot(x0, z) - reach
    axis = angle - corner
    pitch = LIFT_HIND * lift - DROOP
    lift_y = np.where(pitch > 0, (HIND_INSIDE + 1) * np.sin(np.radians(pitch)), 0.0)
    return (np.degrees(angle) - HIND_TURN - np.degrees(corner), pitch, slide * np.sin(axis), slide * np.cos(axis),
            lift_y - (HIND_REACH + slide) * np.sin(np.radians(np.minimum(pitch, 0))))


def walk(mob):
    anim = mob.animation("walk", HAUL, "loop")
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"front_leg_{side}", "rotation", y=lambda t, k=sign: k * _front(t)[0],
              z=lambda t, k=sign: k * _front(t)[1])
        curve(anim, f"front_leg_{side}", "position", x=lambda t, k=sign: k * _front(t)[2], y=lambda t: _front(t)[4],
              z=lambda t: _front(t)[3])
        curve(anim, f"hind_leg_{side}", "rotation", x=lambda t: _hind(t)[1], y=lambda t, k=sign: k * _hind(t)[0],
              z=-DROOP * sign)
        curve(anim, f"hind_leg_{side}", "position", x=lambda t, k=sign: k * _hind(t)[2], y=lambda t: _hind(t)[4],
              z=lambda t: _hind(t)[3])
    # The head dips at the pull and comes up in the rest, a little late.
    curve(anim, "head", "rotation", x=wave(4, HAUL, -0.05) + wave(1, HAUL / 2, 0.1))


def swim(mob):
    """Aquatic flight: both front flippers beat together, down and back on the power stroke, twisting;
    the hind flippers trail and steer; the body bobs against the stroke."""
    anim = mob.animation("swim", SWIM, "loop")
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"front_leg_{side}", "rotation", x=wave(12, SWIM, 0.25),
              y=wave(-22 * sign, SWIM, 0.0), z=wave(35 * sign, SWIM, 0.25))
        curve(anim, f"hind_leg_{side}", "rotation", x=wave(-8, SWIM, 0.35), y=wave(6 * sign, SWIM, 0.35))
    curve(anim, "body", "position", y=wave(-0.6, SWIM, 0.25))
    curve(anim, "body", "rotation", x=wave(2, SWIM, 0.35))
    curve(anim, "head", "rotation", x=wave(-1.5, SWIM, 0.4))


def breathe(mob):
    """The shell cannot swell: a breath pumps the head and the front flippers a little in and out."""
    anim = mob.animation("breathe", 4.0, "loop")
    curve(anim, "head", "position", z=wave(0.2, 4.0))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"front_leg_{side}", "rotation", y=wave(1.5 * sign, 4.0, 0.05))


def sway(mob):
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1) - 1.0 + wave(1.0, 8.0, 0.25),
          y=wave(4, 8.0) + wave(1, 2.0, 0.3))


GRAZING = Pose(head=rot(-14) + pos(0, -0.5, -0.5))
BITE = Pose(head=rot(-20) + pos(0, -0.8, -0.8))
SWEEP_FORWARD = Pose(front_leg_right=rot(0, 30, 0), front_leg_left=rot(0, -30, 0), body=rot(-2))
SWEEP_BACK = Pose(front_leg_right=rot(0, -15, 0), front_leg_left=rot(0, 15, 0), body=rot(-2))
_SCOOP = Pose(hind_leg_right=rot(-25, -20, 10))
DIGGING = Pose(body=rot(-4) + pos(0, 0.3, 0), head=rot(4))
SCOOP_RIGHT = DIGGING | _SCOOP
SCOOP_LEFT = DIGGING | _SCOOP.mirrored()
COVER = Pose(body=rot(-2), hind_leg_right=rot(-10, 25, 0), hind_leg_left=rot(-10, -25, 0))
ASLEEP = Pose(head=rot(-10) + pos(0, -0.6, 0.5), front_leg_right=rot(0, -6, 0), front_leg_left=rot(0, 6, 0),
              hind_leg_right=rot(0, 6, 0), hind_leg_left=rot(0, -6, 0))
LOOK_UP = Pose(head=rot(12))
POSES = {"grazing": GRAZING, "bite": BITE, "sweep_forward": SWEEP_FORWARD, "scoop_right": SCOOP_RIGHT,
         "scoop_left": SCOOP_LEFT, "cover": COVER, "asleep": ASLEEP, "look_up": LOOK_UP}
FLIPPERS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def graze(mob):
    """Head down to the seagrass; bites and a short tear back, about one in 0.6 s (the loop)."""
    anim = mob.animation("graze", 3.6, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.6, GRAZING)
    t.hold(until=3.0)
    t.at(3.6, REST)
    t.add("head", "rotation", x=between(wave(-3, 0.6), 0.6, 3.0, fade=0.1))
    t.add("head", "position", z=between(wave(0.4, 0.6, 0.25), 0.6, 3.0, fade=0.1))
    t.write()


def dig(mob):
    """The nest: one sweep of the front flippers to settle the body pit, then the hind flippers scoop
    the egg chamber in turn (the loop), then both push sand back over it."""
    anim = mob.animation("dig", 7.2, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.5, SWEEP_FORWARD).at(1.2, SWEEP_BACK).at(1.6, DIGGING)
    t.at(2.2, SCOOP_RIGHT).at(2.8, DIGGING).at(3.4, SCOOP_LEFT).at(4.0, DIGGING)
    t.at(4.6, SCOOP_RIGHT).at(5.2, DIGGING)
    t.at(5.8, COVER).at(6.4, DIGGING).at(7.2, REST)
    t.write()


def sleep(mob):
    """Settles flat, flippers slack, head down; slow breaths (the loop); lifts its head and stirs."""
    anim = mob.animation("sleep", 12.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.5, ASLEEP, lag={"head": 0.3})
    t.hold(until=9.8, lag={})
    t.at(10.8, LOOK_UP).at(12.0, REST)
    t.add("head", "position", z=between(wave(0.25, 4.0), 1.8, 9.8, fade=0.3))
    for side, sign in (("right", 1), ("left", -1)):
        t.add(f"front_leg_{side}", "rotation", z=twitch(11.0, 8 * sign, length=0.6))
    t.write()
