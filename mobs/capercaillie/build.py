"""The capercaillie cock, the main model (the hen would need a smaller body of its own).

Size: the card's 0.8 x 0.7 x 0.45 blocks. The body is 6 high on 3-texel legs
and the head tops out at 11 (0.69 blocks); the tail fan behind the rump makes
the model longer than the card (see measure).

Part list (texels, w x h x l):
  body              6 x 6 x 5
    breast          4 x 3 x 4 on its front, up to y 6, 1 texel in from each side
                    and 1 forward: the big chest
    belly           2 x 1 x 4 under the body, between the legs: the little big belly
    neck            2 x 2 x 1 on the breast's top, inside the head's back at rest, so
                    no gap opens there when the head moves forward or pecks
  head              4 x 5 x 3 at the body's front top, reaching down to the breast so
                    no slit shows between chest and head
    beak            2 x 2 x 2 on its front
  tail              base 4 x 1 x 1 at the rump, and four plates 4 x 0 x 9
                    radiating from its rear end, bunched at rest: tail_outer_left -28,
                    tail_left -9, tail_right +9, tail_outer_right +28 degrees
                    (twice that in the display), each in its
                    own part so a display can close or spread them; stacked
                    by pitch, 1.5 degrees apart (middle ones on top), so where
                    they overlap they cannot flicker
  wing_right/left   1 x 4 x 6 along the flanks, flush with the body's sides
  leg_right/left    1 x 3 x 2 under the breast, flush with the body's sides
  12 boxes in 9 parts.

Proportion sheet (against the body length 6, breast front to rump):
  head 3 long + beak 2 = 5, 0.83 of the body; vanilla parrots and chickens
  carry large heads, and the capercaillie's head reads small, so the skull is
  3 long and the heavy beak adds 2.
  leg 3 high, 2 texels of it below the body: the bird sits low, as a grouse does.
  body 6 high + the knees inside it: the back stands at 8, the head 3 above it.
  tail: four flat feather plates 4 x 9 radiating from the rump, bunched at rest (-28, -9, +9,
  +28 degrees) and spread to twice that in the display, the whole fan tilted 24 degrees up from the rear end of the tail base (y 8, z 3); the fan is longer and wider
  than the body, as the photographs of the displaying cock show, and it sets
  the model's size.

Signature features: the deep chest, the small head on a thick neck, the fan
tail behind, the red brow above the eye.

Face (front of the head, 4 wide x 4 high, top row first; R red brow,
K beak; the eyes sit on the side faces, 1 texel behind the front edge):
  R  .  .  R    y 10
  .  K  K  .    y 9
  .  K  K  .    y 8
  .  .  .  .    y 7
"""
import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

TILT = 24   # degrees the whole tail fan stands up from the horizontal
# The fan's plates: name, yaw, and extra pitch up in degrees. The plates overlap from the root
# to near the tip; each stands a little steeper than the one below, so they stack (the middle
# ones on top) and cannot flicker. Boxes take whole texels only, so pitch, not a lift, parts them.
FAN = (("tail_outer_left", -28, 0.0), ("tail_outer_right", 28, 1.5),
       ("tail_left", -9, 3.0), ("tail_right", 9, 4.5))


def build(variant=None):
    mob = Model("capercaillie")

    body = mob.add(Part("body", pivot=(0, 3, 0)))
    body.add(Box("body", (6, 6, 5))).at((-3, 2, -3))
    body.add(Box("breast", (4, 3, 4))).at((-2, 3, -4))
    body.add(Box("belly", (2, 1, 4))).at((-1, 1, -2))
    body.add(Box("neck", (2, 2, 1))).at((-1, 6, -4))   # inside the head at rest; fills the gap when it moves

    head = body.add(Part("head", pivot=(0, 7, -3)))
    head.add(Box("head", (4, 5, 3))).at((-2, 6, -6))
    head.add(Box("beak", (2, 2, 2))).at((-1, 8, -8))

    body.add(Box("tail_base", (4, 1, 1))).at((-2, 7, 2))   # stays on the rump while the fan turns
    tail = body.add(Part("tail", pivot=(0, 8, 3), rotation=(-TILT, 0, 0)))
    for name, angle, pitch in FAN:
        plate = tail.add(Part(name, pivot=(0, 8, 3), rotation=(-pitch, angle, 0)))
        plate.add(Box(name, (4, 0, 9))).at((-2, 8, 3))

    wing = Part("wing_right", pivot=(3, 8, -2))
    wing.add(Box("wing_right", (1, 4, 6))).at((3, 4, -2))
    body.add(wing)
    body.add(mirror(wing))

    leg = Part("leg_right", pivot=(2, 3, 0))
    leg.add(Box("leg_right", (1, 3, 2))).at((2, 0, -1))
    body.add(leg)
    body.add(mirror(leg))

    walk_anim(mob)
    idle(mob)
    display(mob)
    fly(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob


CROUCH = Pose(body=rot(3), head=rot(8), tail=rot(6), wing_right=rot(6), wing_left=rot(6))
# The display: neck stretched, beak at the sky, the fan turned up like a wheel, wings trailing.
DISPLAY = Pose(
    body=rot(-4),
    head=rot(-34),
    tail=rot(-66),   # with the rest tilt of 24: the fan stands at 90 degrees
    # spread from the bunched rest (-28/-9/+9/+28) to a wide wheel (-56/-18/+18/+56)
    tail_outer_left=rot(0, -28, 0), tail_left=rot(0, -9, 0),
    tail_right=rot(0, 9, 0), tail_outer_right=rot(0, 28, 0),
    wing_right=rot(-12, 0, 8), wing_left=rot(-12, 0, -8),
)
POSES = {"crouch": CROUCH, "display": DISPLAY}


def walk_anim(mob):
    """The strut of behaviour.md: two legs half a cycle apart, the head held still."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.BIPED_WALK, swing=22,
              body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.2, surge=0.2))
    nod = wave(1.5, 0.5, 0.1)
    curve(anim, "head", "rotation", x=nod, y=wave(3, 1.0, -0.1))
    curve(anim, "head", "position", z=wave(0.6, 0.5, 0.0))
    # The fan bobs up and down with each step, a little after the body: about 7 degrees in all.
    gait.follow(anim, "tail", "body", lag=0.08, scale=(-30, 0, 0), source_channel="position",
                source_axis="y")
    for wing in ("wing_right", "wing_left"):
        gait.follow(anim, wing, "body", lag=0.1, scale=(0, 0, 3), source_channel="position",
                    source_axis="y")


def peck(t):
    """The head down to the ground and up again, twice in the idle's cycle."""
    t = np.asarray(t, dtype=float)
    out = np.zeros_like(t)
    for start in (2.2, 5.6):
        s = np.clip((t - start) / 1.0, 0.0, 1.0)
        inside = (t >= start) & (t <= start + 1.0)
        out = out + np.where(inside, -32 * np.sin(np.pi * s) ** 2, 0.0)
    return out


def idle(mob):
    """Standing: breathing, two pecks, a slow look around, the fan stirring."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.010 + wave(0.010, 2), y=1.006 + wave(0.006, 2))
    nod = wave(1.5, 4, 0.1)
    curve(anim, "head", "rotation", x=lambda t: nod(t) + peck(t), y=wave(7, 8, 0.2))
    curve(anim, "tail", "rotation", x=wave(2, 8, 0.3))
    curve(anim, "wing_right", "rotation", z=wave(1.5, 4, 0.1))
    curve(anim, "wing_left", "rotation", z=wave(-1.5, 4, 0.1))


def display(mob):
    """The cock's display: gather, rise into the fan, a slow turn, back down."""
    anim = mob.animation("display", 4.0, "once")
    t = Timeline(anim, planted=("leg_right", "leg_left"))
    late = {"tail": 0.12, "tail_outer_left": 0.2, "tail_outer_right": 0.2, "head": 0.08}
    t.at(0, REST).at(0.6, CROUCH)
    t.at(1.5, DISPLAY, ease="in_out", lag=late)
    t.hold(until=3.1, lag={})
    t.at(3.8, REST, ease="in")
    t.add("body", "rotation", y=between(wave(8, 1.6), 1.5, 3.1))   # a slow turn up there
    t.write()


def fly(mob):
    """A short heavy flight: the wings whirring, legs tucked, the fan flared."""
    anim = mob.animation("fly", 0.6, "loop")
    beat = wave(1, 0.3)
    curve(anim, "wing_right", "rotation", z=lambda t: 30 + 25 * beat(t))
    curve(anim, "wing_left", "rotation", z=lambda t: -30 - 25 * beat(t))
    curve(anim, "body", "rotation", x=wave(4, 0.3, 0.1))
    curve(anim, "head", "rotation", x=-6 + wave(3, 0.3, 0.2))
    curve(anim, "leg_right", "rotation", x=-35)
    curve(anim, "leg_left", "rotation", x=-35)
    curve(anim, "tail", "rotation", x=-20 + wave(4, 0.3, 0.1))
