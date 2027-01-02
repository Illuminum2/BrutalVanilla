"""The green sea turtle (the main model: the adult female, the one that nests).

Size: card 1.3 x 0.45 x 1.1 blocks -> 21 long, 7 high, 18 wide texels. The shell is 16 long and 14
wide (1.0 x 0.88 m; a large adult's carapace is about 1.0 x 0.85 m); the head adds 5 in front.
The front flippers, swept back at rest, reach past the card's width (see measure).

Part list (texels, w x h x l):
  body                  belly 12x2x14 (the plastron); the carapace of two boxes: shell 14x3x16 and dome 10x2x12;
                        neck 4x2x5, from under the shell's front edge into the head
    head                head 6x4x5, in front of the shell
    front_leg_right/left  flipper 7 out of the shoulder, 4 wide; swept back 50 degrees, flat on the sand
    hind_leg_right/left   flipper 4x1x5, from the hip back, turned out 25 degrees

Proportion sheet (against the shell length 16):
  head 5 long = 0.31; 6 wide = 0.43 of the shell's width 14: a vanilla-large head
  front flipper 7 = 0.44 (real: about 0.5 of the carapace)
  hind flipper 5 = 0.31, 2 of it past the shell's back
  height 7 = 0.44: low, but domed: the shell's top at y 5, the dome's at y 7, the head's at y 5

Signature features: the wide shell with its dome, the long swept-back front flippers, the
blunt head with a short beak (painted).

Face (front, 6 wide, top row first; E eye, B beak, M mouth line):
  # # # # # #   y 4   head top
  E # # # # E   y 3   eyes on the outer columns, 4 apart
  # B B B B #   y 2   beak 4 wide
  . M B B M .   y 1   the beak's hooked tip between the mouth's dark corners, pale chin
"""

import numpy as np

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The flippers reach further into the belly than they show (3 texels), so they can
# slide in and out of their socket in the walk without a gap opening.
FRONT_INSIDE = 3
FRONT_REACH = 7       # pivot to the flipper's tip
FRONT_SWEEP = 50      # degrees the front flippers are swept back at rest
HIND_FLIPPER = (4, 1, 7)
HIND_INSIDE = 3
HIND_REACH = 4
HIND_WIDTH = 4
HIND_TURN = 25        # degrees the hind flippers are turned out at rest

# The haul: one heave in 2.3 s, which grips at the plan's 0.17 blocks/s (#253). All four flippers are planted from 0 to DUTY of the cycle while
# their tips go back STRIDE texels in a straight line; then they lift and reach forward again.
HAUL = 2.3
DUTY = 0.7
STRIDE = 4.0
LIFT_FRONT = 25       # degrees the front flippers roll up while reaching forward
LIFT_HIND = 20
DROOP = 1.5           # degrees the tips press down while planted, so the tip is what stands

SWIM = 0.61           # one stroke of the front flippers: 0.7 of the 1.47-block body at the plan's 1.7 blocks/s (#253)
NECK = (0, 3, -8)


# The body by form: its boxes and the head as (size, corner); the flippers' pivots. The young
# (a hatchling) has a smaller shell, domed as the adult's, so its head and flippers are large against it; the
# flippers keep their reach, so the walk fits every form. The male has the long tail.
BODIES = {
    None: {"body": {"belly": ((12, 2, 14), (-6, 0, -7)), "shell": ((14, 3, 16), (-7, 2, -8)),
                    "dome": ((10, 2, 12), (-5, 5, -6)), "neck": ((4, 2, 5), (-2, 1, -11))},
           "head": ((6, 4, 5), (-3, 1, -13)), "neck": NECK, "front": (6, 1, -5), "hind": (4, 1, 6)},
    "young": {"body": {"belly": ((8, 2, 10), (-4, 0, -5)), "shell": ((10, 2, 12), (-5, 2, -6)),
                       "dome": ((6, 2, 8), (-3, 4, -4)), "neck": ((4, 1, 4), (-2, 1, -8))},
              "head": ((6, 4, 5), (-3, 1, -11)), "neck": (0, 3, -6), "front": (4, 1, -3), "hind": (3, 1, 4)},
}
BODIES["male"] = BODIES[None]


def build(form=None):
    mob = Model("green_sea_turtle")
    shape = BODIES[form]
    body = mob.add(Part("body", pivot=(0, 3, 0)))
    for name, (size, corner) in shape["body"].items():
        body.add(Box(name, size)).at(corner)

    head = body.add(Part("head", pivot=shape["neck"]))
    head.add(Box("head", shape["head"][0])).at(shape["head"][1])

    fx, fy, fz = shape["front"]
    front = Part("front_leg_right", pivot=shape["front"], rotation=(0, -FRONT_SWEEP, 0))
    front.add(Box("front_leg_right", (FRONT_INSIDE + FRONT_REACH, 1, 4))).at((fx - FRONT_INSIDE, 0, fz - 2))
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
    return (FRONT_SWEEP - np.degrees(angle), roll, slide * np.cos(angle), slide * np.sin(angle),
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
    return (np.degrees(angle) - HIND_TURN - np.degrees(corner), -pitch, slide * np.sin(axis), slide * np.cos(axis),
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
    curve(anim, "head", "rotation", x=wave(2.5, HAUL, -0.05))


def swim(mob):
    """Aquatic flight: both front flippers beat together like wings, reaching forward as they rise and
    sweeping back as they press down, twisting with the stroke; the hind flippers trail behind and steer."""
    anim = mob.animation("swim", SWIM, "loop")
    for side, sign in (("right", 1), ("left", -1)):
        # The stroke starts from the shell's edge (x, y), so the inner end stays hidden in the body.
        curve(anim, f"front_leg_{side}", "position", x=0.8 * sign, y=wave(0.6, SWIM, 0.25) + 1.0)
        curve(anim, f"front_leg_{side}", "rotation", x=wave(20, SWIM, 0.0),
              y=wave(20 * sign, SWIM, 0.05) + 22 * sign, z=wave(42 * sign, SWIM, 0.25))
        curve(anim, f"hind_leg_{side}", "position", y=0.4)
        curve(anim, f"hind_leg_{side}", "rotation", x=wave(-8, SWIM, 0.35), y=wave(6 * sign, SWIM, 0.35) - 8 * sign)
    curve(anim, "body", "position", y=wave(-0.4, SWIM, 0.25))
    curve(anim, "body", "rotation", x=wave(1.5, SWIM, 0.35))
    curve(anim, "head", "rotation", x=wave(-1.5, SWIM, 0.35))


def breathe(mob):
    """The shell cannot swell: a breath pumps the head and the front flippers a little in and out."""
    anim = mob.animation("breathe", 4.0, "loop")
    curve(anim, "head", "position", z=wave(0.2, 4.0))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"front_leg_{side}", "rotation", y=wave(1.5 * sign, 4.0, 0.05))


def sway(mob):
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1) - 1.0, y=wave(4, 8.0))


GRAZING = Pose(head=rot(-22) + pos(0, 0.45, -0.8))
BITE = Pose(head=rot(-16) + pos(0, 0.6, -1))
SWEEP_FORWARD = Pose(front_leg_right=rot(0, 30, 0), front_leg_left=rot(0, -30, 0), body=rot(-2))
SWEEP_BACK = Pose(front_leg_right=rot(0, -9, 0), front_leg_left=rot(0, 9, 0), body=rot(-2))
_SCOOP = Pose(hind_leg_right=rot(-25, -12, 10) + pos(0, 0.8, 0))
DIGGING = Pose(body=rot(-4) + pos(0, 0.5, 0), head=rot(4))
SCOOP_RIGHT = DIGGING | _SCOOP
SCOOP_LEFT = DIGGING | _SCOOP.mirrored()
COVER = Pose(body=rot(-2), hind_leg_right=rot(-10, 25, 0) + pos(0, 0.4, 0),
             hind_leg_left=rot(-10, -25, 0) + pos(0, 0.4, 0))
ASLEEP = Pose(head=rot(-8) + pos(0, -0.25, 0), front_leg_right=rot(0, -6, 0), front_leg_left=rot(0, 6, 0),
              hind_leg_right=rot(0, 6, 0), hind_leg_left=rot(0, -6, 0))
LOOK_UP = Pose(head=rot(12))
POSES = {"grazing": GRAZING, "bite": BITE, "sweep_forward": SWEEP_FORWARD, "scoop_right": SCOOP_RIGHT,
         "scoop_left": SCOOP_LEFT, "cover": COVER, "asleep": ASLEEP, "look_up": LOOK_UP}
FLIPPERS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def graze(mob):
    """Head down to the seagrass; a bite and a short tear back (the loop)."""
    anim = mob.animation("graze", 2.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.6, GRAZING)
    t.hold(until=1.8)
    t.at(2.4, REST)
    t.add("head", "rotation", x=between(wave(-3, 1.2, -0.5), 0.6, 1.8, fade=0.1))
    t.add("head", "position", z=between(lambda x: 0.4 * (1 - np.cos(2 * np.pi * (x - 0.6) / 1.2)), 0.6, 1.8, fade=0.1))
    t.write()


def dig(mob):
    """The nest: one sweep of the front flippers to settle the body pit, then the hind flippers scoop
    the egg chamber, right and left once (the loop), then both push sand back over it."""
    anim = mob.animation("dig", 6.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.5, SWEEP_FORWARD).at(1.2, SWEEP_BACK).at(1.6, DIGGING)
    t.at(2.2, SCOOP_RIGHT).at(2.8, DIGGING).at(3.4, SCOOP_LEFT).at(4.0, DIGGING)
    t.at(4.6, COVER).at(5.2, DIGGING).at(6.0, REST)
    t.write()


def sleep(mob):
    """Settles flat, flippers slack, head down; one slow breath (the loop); lifts its head."""
    anim = mob.animation("sleep", 8.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})
    t.at(0, REST).at(1.4, ASLEEP, lag={"head": 0.3})
    t.hold(until=5.9, lag={})
    t.at(6.8, LOOK_UP).at(8.0, REST)
    t.add("head", "position", z=between(wave(0.25, 4.0, -1.8 / 4.0), 1.8, 5.8, fade=0.3))
    t.write()
