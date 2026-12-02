"""The Eurasian beaver (the main model).

Size: card 1.0 x 0.45 x 0.45 blocks -> about 16 long, 7 high, 7 wide texels.
The width is 8 because pivots on the middle line need an even width.

Part list (texels, w x h x l):
  body              torso 8x4x8, back 6x2x6 on it (the rounded back)
    head            skull 6x4x4, snout 4x2x1, teeth flat 2x1x0 under its front edge (note 3)
      ear_right/left  2x2x1 each, half sunk, one texel out at the sides
    front_leg_right/left  2x3x2 each
    hind_leg_right/left   2x3x4 each (long hind feet)
    tail            flat box 6x1x6, resting 15 degrees down
  12 boxes, one of them flat. (A rounder version with 18 boxes was tried for note 1 and taken back for note 2.)

Proportion sheet (against the body length 8):
  head 5 long (skull + snout) = 0.62; vanilla fox about 0.55, heads are large
  head width 6 = 0.75 of the body's 8
  leg 3 high, 2 of them visible = 0.25 of the body length: low on the ground
  back top 8, head top 7: the head is carried below the back, as in the photos
  tail 6 wide = 0.75 of the body's width, 5 of its 6 texels free

Signature features: broad flat tail, rounded back, light front teeth.

Face (front of the skull, 6 wide x 4 high, top row first; S snout, E eye):
  . . . . . .   y 6
  E . . . . E   y 5   eyes at x -3 and +2 (columns 0 and 5), 4 apart
  . S S S S .   y 4   snout 4 wide, rows y 3..4, 1 long
  . S S S S .   y 3
      T T       y 2   teeth 2 wide, flat, under the snout
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Poses: offsets from rest. +x raises the front of the body, swings a leg's foot forward
# and lowers the tail.
HIPS = (0, 3, 2)      # the hind legs' pivots: the beaver sits up about them
SIT_ANGLE = 50
_PAW = Pose(front_leg_right=rot(20, 0, -15))          # front paws forward and inward, to the mouth
SIT = Pose(
    body=rot(SIT_ANGLE, about=HIPS),
    head=rot(-SIT_ANGLE + 20),                        # the face looks forward and a little up
    hind_leg_right=rot(-SIT_ANGLE), hind_leg_left=rot(-SIT_ANGLE),
    tail=rot(-SIT_ANGLE - 3),                         # flat on the ground behind it
) | _PAW | _PAW.mirrored()
TAIL_UP = Pose(body=rot(6, about=HIPS), hind_leg_right=rot(-6), hind_leg_left=rot(-6), head=rot(-4), tail=rot(-50))
TAIL_DOWN = Pose(body=rot(-18), head=rot(-8), tail=rot(22), hind_leg_right=rot(-25), hind_leg_left=rot(-25),
                 front_leg_right=rot(-20), front_leg_left=rot(-20))
POSES = {"sit": SIT, "tail_up": TAIL_UP, "tail_down": TAIL_DOWN}


def build(variant=None):
    mob = Model("beaver")

    body = mob.add(Part("body", pivot=(0, 5, 0)))
    torso = body.add(Box("torso", (8, 4, 8))).at((-4, 2, -4))
    body.add(Box("back", (6, 2, 6))).at((-3, 6, -3))

    head = body.add(Part("head", pivot=(0, 5, -3)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (6, 4, 4))).at((-3, 3, -7))
    snout = head.add(Box("snout", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("teeth", (2, 1, 0))).attach(snout, "bottom", align=["front"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], inset=1,
                                                          offset={"right": 1, "front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, length, end, offset in (("front_leg", 2, "front", {"back": 1}), ("hind_leg", 4, "back", {})):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (2, 3, length))).attach(torso, "bottom", align=["right", end], inset=1,
                                                                   offset=offset)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 4, 4), rotation=(15, 0, 0)))   # hangs towards the ground
    tail.add(Box("tail", (6, 1, 6))).at((-3, 3, 3))
    walk(mob)
    idle(mob)
    gnaw(mob)
    swim(mob)
    tail_slap(mob)

    name = f"beaver_{variant}" if variant else "beaver"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def walk(mob):
    """A slow waddle: the body rolls over its planted legs; head, tail and ears follow late."""
    anim = mob.animation("walk", 0.8, "loop")
    # 10 degrees is the widest swing at which the front and hind legs do not meet. The sway goes
    # against the roll, so the short legs stay nearly upright.
    gait.walk(mob, anim, gait.WALK, swing=10, body=gait.body_motion(roll=3, yaw=1, heave=0.1, sway=-0.25))
    curve(anim, "head", "rotation", x=wave(2, 0.4, -0.1), y=wave(3, 0.8, -0.05))
    curve(anim, "tail", "rotation", x=wave(2, 0.4, -0.25), y=wave(8, 0.8, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.4, -0.3))


def idle(mob):
    """Standing: breathing, a slow look around, two short sniffs, a rare ear flick."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.012 + wave(0.012, 2), y=1.006 + wave(0.006, 2))
    curve(anim, "head", "rotation", x=between(wave(2.5, 0.4), 1.2, 2.4) + between(wave(2.5, 0.4), 5.6, 6.4),
          y=wave(7, 8) + wave(2, 4, 0.3))
    curve(anim, "ear_right", "rotation", x=twitch(4.3, -18))
    curve(anim, "ear_left", "rotation", x=twitch(4.4, -8))
    curve(anim, "tail", "rotation", x=wave(1, 4), y=wave(2, 8, 0.2))


def gnaw(mob):
    """Sits up on the hind feet, gnaws in three bursts, drops back to all fours."""
    anim = mob.animation("gnaw", 6.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    late = {"tail": 0.1, "ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(0.9, SIT, lag=late)
    t.hold(until=5.0, lag={})
    t.at(5.8, REST, lag=late)
    nod = wave(4, 0.2)
    t.add("head", "rotation", x=between(nod, 1.1, 2.2) + between(nod, 2.7, 3.4) + between(nod, 3.9, 4.9))
    for paw in ("front_leg_right", "front_leg_left"):
        t.add(paw, "rotation", x=between(wave(2, 0.4), 1.1, 4.9))
    t.write()


def swim(mob):
    """Swims low: hind feet paddle in turn, front paws tucked back, the tail steers."""
    anim = mob.animation("swim", 1.0, "loop")
    curve(anim, "body", "rotation", y=wave(3, 1), z=wave(2, 1, 0.1))
    curve(anim, "head", "rotation", x=8 + wave(1.5, 0.5), y=wave(-2, 1))
    curve(anim, "hind_leg_right", "rotation", x=-25 + wave(25, 1))
    curve(anim, "hind_leg_left", "rotation", x=-25 + wave(25, 1, 0.5))
    for paw in ("front_leg_right", "front_leg_left"):
        curve(anim, paw, "rotation", x=-35 + wave(2, 1))
    curve(anim, "tail", "rotation", x=-12 + wave(3, 1, -0.1), y=wave(10, 1, -0.2))


def tail_slap(mob):
    """The alarm: the tail rises, strikes flat and fast, the body tips nose-down."""
    anim = mob.animation("tail_slap", 1.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.35, TAIL_UP)
    t.at(0.5, TAIL_DOWN, ease="in", lag={"head": 0.05, "ear_right": 0.05, "ear_left": 0.05})
    t.hold(until=0.75, lag={})
    t.at(1.3, REST)
    t.write()
