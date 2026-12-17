"""The capercaillie cock, the main model, and the hen, the form female (BODIES below).

Size: the card's 0.8 x 0.7 x 0.45 blocks. The body is 6 high on 3-texel legs
and the head tops out at 11 (0.69 blocks); the tail fan behind the rump makes
the model longer than the card (see measure).

Part list (texels, w x h x l):
  body              6 x 6 x 5
    breast          4 x 3 x 4 on its front, up to y 6, 1 texel in from each side
                    and 1 forward: the big chest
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
  11 boxes in 9 parts.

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

The hen (build(form="female")): body 4 x 5 x 5, breast 2 x 3 x 2, head 2 x 3 x 4 with a
2 x 1 x 1 bill, a fan of four 2 x 0 x 5 plates held 10 degrees up, wings 1 x 3 x 5, the
cock's legs: 0.38 x 0.56 x 0.94 blocks against his 0.75 x 0.77 x 1.2.

Signature features: the deep chest, the small head on a thick neck, the fan
tail behind, the red brow above the eye.

Face (front of the head, 4 wide x 4 high, top row first; R red brow,
K beak; the eyes sit on the side faces, 1 texel behind the front edge):
  R  .  .  R    y 10
  .  K  K  .    y 9
  .  K  K  .    y 8
  .  .  .  .    y 7
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The fans' plates: name, yaw, and extra pitch up in degrees. The plates overlap from the root
# to near the tip; each stands a little steeper than the one below, so they stack (the middle
# ones on top) and cannot flicker. Boxes take whole texels only, so pitch, not a lift, parts them.
FAN = (("tail_outer_left", -28, 0.0), ("tail_outer_right", 28, 1.5),
       ("tail_left", -9, 3.0), ("tail_right", 9, 4.5))
TILT = 24   # degrees the cock's whole fan stands up from the horizontal

# Each form's boxes as (size, corner) and its pivots, texels. The hen is about three quarters of
# the cock's length (54-64 cm against 74-85 cm; Wikipedia, Western capercaillie) and half his
# weight: a body 4 wide and 5 high instead of 6 and 6, a smaller head with a short bill, and a
# short rounded tail held low (10 degrees) that hardly spreads: her plates stand 3 and 9 degrees
# apart instead of 9 and 28, so the display, which turns each plate on by its rest yaw, opens it
# only a little. The legs are the cock's, so both walk alike. Her head reaches 1 texel into the
# body at rest (its narrow back would leave the body's front in the walk's head push otherwise), and
# her breast stops 1 texel short of the legs, which would open from its corner in flight.
BODIES = {
    None: dict(body=((6, 6, 5), (-3, 2, -3)), breast=((4, 3, 4), (-2, 3, -4)), neck=((2, 2, 1), (-1, 6, -4)),
               head_pivot=(0, 7, -3), head=((4, 5, 3), (-2, 6, -6)), beak=((2, 2, 2), (-1, 8, -8)),
               tail_base=((4, 1, 1), (-2, 7, 2)), tail_pivot=(0, 8, 3), tilt=TILT, plate=(4, 0, 9), fan=FAN,
               wing_pivot=(3, 8, -2), wing=((1, 4, 6), (3, 4, -2)), leg_pivot=(2, 3, 0), leg=((1, 3, 2), (2, 0, -1))),
    "female": dict(body=((4, 5, 5), (-2, 2, -3)), breast=((2, 3, 2), (-1, 3, -4)), neck=((2, 1, 1), (-1, 6, -4)),
                   head_pivot=(0, 7, -3), head=((2, 3, 4), (-1, 6, -6)), beak=((2, 1, 1), (-1, 7, -7)),
                   tail_base=((2, 1, 1), (-1, 6, 2)), tail_pivot=(0, 7, 3), tilt=10, plate=(2, 0, 5),
                   fan=(("tail_outer_left", -9, 0.0), ("tail_outer_right", 9, 1.5),
                        ("tail_left", -3, 3.0), ("tail_right", 3, 4.5)),
                   wing_pivot=(2, 7, -2), wing=((1, 3, 5), (2, 4, -2)), leg_pivot=(1, 3, 0),
                   leg=((1, 3, 2), (1, 0, -1))),
}


def box(name, shape):
    size, corner = shape
    return Box(name, size).at(corner)


def build(form=None):
    mob = Model("western_capercaillie")
    shape = BODIES[form]

    body = mob.add(Part("body", pivot=(0, 3, 0)))
    body.add(box("body", shape["body"]))
    body.add(box("breast", shape["breast"]))
    body.add(box("neck", shape["neck"]))   # inside the head at rest; fills the gap when it moves

    head = body.add(Part("head", pivot=shape["head_pivot"]))
    head.add(box("head", shape["head"]))
    head.add(box("beak", shape["beak"]))

    body.add(box("tail_base", shape["tail_base"]))   # stays on the rump while the fan turns
    root = shape["tail_pivot"]
    tail = body.add(Part("tail", pivot=root, rotation=(-shape["tilt"], 0, 0)))
    width, _, length = shape["plate"]
    for name, angle, pitch in shape["fan"]:
        plate = tail.add(Part(name, pivot=root, rotation=(-pitch, angle, 0)))
        plate.add(Box(name, (width, 0, length))).at((-width // 2, root[1], root[2]))

    wing = Part("wing_right", pivot=shape["wing_pivot"])
    wing.add(box("wing_right", shape["wing"]))
    body.add(wing)
    body.add(mirror(wing))

    leg = Part("leg_right", pivot=shape["leg_pivot"])
    leg.add(box("leg_right", shape["leg"]))
    body.add(leg)
    body.add(mirror(leg))

    walk_anim(mob)
    breathe(mob)
    graze(mob)
    display(mob)
    take_off(mob)
    fly(mob)
    land(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def smooth(t, start, end):
    """0 before start, 1 after end, an S-curve between."""
    s = np.clip((np.asarray(t, dtype=float) - start) / (end - start), 0.0, 1.0)
    return (1 - np.cos(np.pi * s)) / 2


def both(right, **rest):
    """A pose with the right side as given and the left side its mirror image."""
    one = Pose(**right)
    return one | one.mirrored() | Pose(**rest)


def legs(move):
    return {"leg_right": move}


def wings(roll):
    return {"wing_right": rot(0, 0, roll)}


def fan_of(mob):
    """The fan as built: how far it stands up from the horizontal, and each plate's rest yaw. The
    display spreads every plate to twice its rest yaw, so a form with a tighter tail spreads less."""
    tail = mob.part("tail")
    return -tail.rotation[0], [(p.name, p.rotation[1]) for p in tail.children if isinstance(p, Part)]


def spread(fan, share=1.0):
    """Each plate turned on by `share` of its rest yaw."""
    return Pose(**{name: rot(0, share * yaw, 0) for name, yaw in fan})


def display_pose(tilt, fan):
    """The display: neck stretched, the fan turned up to stand at 90 degrees and spread to twice
    its rest yaw, wings trailing."""
    return Pose(body=rot(-4), head=rot(-34), tail=rot(-(90 - tilt))) | spread(fan) | both(
        {"wing_right": rot(-12, 0, 8)})


def body_drop(mob):
    """How far the body sinks to sit on the ground: the height of its lowest box."""
    return min(b.from_[1] for b in mob.part("body").children if isinstance(b, Box))


# The cock's poses. A pose that depends on the form is made from the form's own parts in its
# clip; these are the main model's, for preview and measure.
CROUCH = Pose(body=rot(3), head=rot(8), tail=rot(6), wing_right=rot(6), wing_left=rot(6))
DISPLAY = display_pose(TILT, [(name, angle) for name, angle, _ in FAN])
# Crouched: the body 0.8 lower, the legs drawn 0.8 into it, so the feet stay where they are.
LOW = both(legs(rot(8) + pos(0, 0.8, 0)), body=rot(-8) + pos(0, -0.8, 0), head=rot(10), tail=rot(4)) | both(wings(8))
# Pecking: the body tips forward over the legs (they turn back to stay upright) and the head goes
# down; the peck itself is added in graze.
FORAGE_HEAD, PECK, NUDGE = -22, -32, -0.4   # the head in the stance, a peck on top, the head forward


def forage(tilt):
    """Tipped forward by tilt (negative) about the body's pivot, which lies on the hip axis."""
    return both(legs(rot(-tilt)), body=rot(tilt), head=rot(FORAGE_HEAD) + pos(0, 0, NUDGE))


FORAGE = forage(-26)                                                   # the cock's
PECKING = FORAGE | Pose(head=rot(FORAGE_HEAD + PECK) + pos(0, 0, NUDGE))   # the bottom of a peck
# Roosting on its belly: the body down by its own height above the ground, the legs drawn up into
# it, the head drawn into the shoulders and the fan lowered.
ROOST = both(legs(pos(0, 2, 0)), body=pos(0, -2, 0), head=rot(-6) + pos(0, -0.8, 0.6), tail=rot(14))

FLAP = 0.3   # one wing beat in fly, seconds


def fly_wing(t):
    return 30 + 25 * np.sin(2 * np.pi * np.asarray(t, dtype=float) / FLAP)


def fly_body(t):
    return 4 * np.sin(2 * np.pi * (np.asarray(t, dtype=float) / FLAP + 0.1))


def fly_head(t):
    return -6 + 3 * np.sin(2 * np.pi * (np.asarray(t, dtype=float) / FLAP + 0.2))


def fly_tail(t):
    return -20 + 4 * np.sin(2 * np.pi * (np.asarray(t, dtype=float) / FLAP + 0.1))


FLY_LEGS = -35
# fly's first frame: take_off ends in it, land starts from it.
FLYING = both(legs(rot(FLY_LEGS)) | wings(float(fly_wing(0))), body=rot(float(fly_body(0))),
              head=rot(float(fly_head(0))), tail=rot(float(fly_tail(0))))
FLIGHT = {"body": fly_body, "head": fly_head, "tail": fly_tail}   # the parts fly moves besides wings and legs

POSES = {"crouch": CROUCH, "display": DISPLAY, "low": LOW, "forage": FORAGE, "peck": PECKING, "roost": ROOST,
         "flying": FLYING}


WALK = 0.73          # one walk cycle, seconds
WALK_SWING = 28       # degrees each way: with the 0.73 s cycle a 0.32 block stride, the plan's 0.43 blocks/s (#253)


def walk_anim(mob):
    """The strut of behaviour.md: two legs half a cycle apart, the head held still."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, gait.BIPED_WALK, swing=WALK_SWING,
              body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.2, surge=0.2))
    nod = wave(1.5, WALK / 2, 0.1)
    curve(anim, "head", "rotation", x=nod, y=wave(3, WALK, -0.1))
    curve(anim, "head", "position", z=wave(0.6, WALK / 2, 0.0))
    # The fan bobs up and down with each step, a little after the body: about 7 degrees in all.
    gait.follow(anim, "tail", "body", lag=0.08, scale=(-30, 0, 0), source_channel="position",
                source_axis="y")
    for wing in ("wing_right", "wing_left"):
        gait.follow(anim, wing, "body", lag=0.1, scale=(0, 0, 3), source_channel="position",
                    source_axis="y")


def breathe(mob):
    """Breathing, a small bird's: the body 0 to 3 % wider (0.18 texel), one breath a second; the
    parts hanging from it keep their size and place."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 1.0))


def turned(points, pitch, pivot):
    """(y, z) points turned by pitch degrees (positive: the front up) about a (y, z) pivot."""
    a = np.radians(pitch)
    y, z = points[:, 0] - pivot[0], points[:, 1] - pivot[1]
    return np.stack([y * np.cos(a) - z * np.sin(a) + pivot[0], y * np.sin(a) + z * np.cos(a) + pivot[1]], axis=1)


def beak_low(mob, tilt, pitch):
    """The lowest point of the beak with the body tipped by tilt and the head turned to pitch, as in
    forage(): read from the form's own beak and pivots."""
    beak = next(b for b in mob.part("head").boxes() if b.name == "beak")
    corners = np.array([(y, z) for y in (beak.from_[1], beak.to[1]) for z in (beak.from_[2], beak.to[2])], float)
    head, body = mob.part("head").pivot, mob.part("body").pivot
    return turned(turned(corners, pitch, head[1:]) + (0, NUDGE), tilt, body[1:])[:, 0].min()


def forage_tilt(mob, clearance=0.4):
    """How far the body tips forward to graze: the least tilt, from the cock's 26 degrees on, at which
    the bottom of a peck brings the beak within `clearance` texels of the ground (a hen, shorter in
    the neck, tips further)."""
    for tilt in range(-26, -46, -1):
        if beak_low(mob, tilt, FORAGE_HEAD + PECK) <= clearance:
            return tilt
    return -45


def pecks(t):
    """From 1 s to 5 s, twice: a peck (the old idle's, 32 degrees over 1 s), then the head comes up
    20 degrees and looks over the ground for a second."""
    t = np.asarray(t, dtype=float)
    c = np.mod(t - 1.0, 2.0)
    shape = np.where(c < 1.0, PECK * np.sin(np.pi * c) ** 2, 20 * np.sin(np.pi * (c - 1.0)) ** 2)
    return np.where((t >= 1.0) & (t <= 5.0), shape, 0.0)


def graze(mob):
    """Pecking pine shoots and berries from the ground: the body tips forward, two pecks with a look
    up between (the loop section, 1 to 5 s), back up."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.8, forage(forage_tilt(mob)))
    t.hold(until=5.2)
    t.at(6.0, REST)
    t.add("head", "rotation", x=pecks)
    t.write()


def display(mob):
    """The cock's display: gather, rise into the fan, a slow turn to each side and back, twice
    (the loop section, 1.75 to 4.95 s), back down."""
    tilt, fan = fan_of(mob)
    anim = mob.animation("display", 6.1, "once")
    t = Timeline(anim, planted=("leg_right", "leg_left"), tolerance={"rotation": 0.1})
    late = {"tail": 0.12, "tail_outer_left": 0.2, "tail_outer_right": 0.2, "head": 0.08}
    t.at(0, REST).at(0.6, CROUCH)
    t.at(1.5, display_pose(tilt, fan), ease="in_out", lag=late)
    t.hold(until=5.2, lag={})
    t.at(5.9, REST, ease="in")
    t.add("body", "rotation", y=between(wave(8, 1.6), 1.5, 5.2))   # a slow turn up there
    t.write()


def take_off(mob):
    """Off the ground: a crouch, the legs push off as the wings come up, then a burst of whirring
    beats bigger than fly's that settles into fly's own; it ends in fly's first frame, moving as
    fly moves there. The game lifts the mob; the body's rise is the push."""
    length = 1.25
    anim = mob.animation("take_off", length, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.3, LOW)
    t.at(0.5, both(legs(rot(-10)) | wings(40), body=rot(-2) + pos(0, 1.0, 0), head=rot(0), tail=rot(-10)),
         ease="out")
    t.at(0.95, FLYING | Pose(body=rot(float(fly_body(0))) + pos(0, 0.6, 0)))
    t.at(length, FLYING)
    beat = lambda s: np.sin(2 * np.pi * (np.asarray(s, dtype=float) - length) / FLAP)
    size = lambda s: 38 * smooth(s, 0.3, 0.5) - 13 * smooth(s, 0.6, 0.95)   # 25 from 0.95 s, as fly
    t.add("wing_right", "rotation", z=lambda s: size(s) * beat(s))
    t.add("wing_left", "rotation", z=lambda s: -size(s) * beat(s))
    for part, f in FLIGHT.items():
        t.add(part, "rotation", x=lambda s, f=f: smooth(s, 0.7, length) * (f(s - length) - f(0)))
    t.write()


def fly(mob):
    """A short heavy flight: the wings whirring, legs tucked, the fan flared."""
    anim = mob.animation("fly", 2 * FLAP, "loop")
    curve(anim, "wing_right", "rotation", z=fly_wing)
    curve(anim, "wing_left", "rotation", z=lambda t: -fly_wing(t))
    curve(anim, "body", "rotation", x=fly_body)
    curve(anim, "head", "rotation", x=fly_head)
    curve(anim, "leg_right", "rotation", x=FLY_LEGS)
    curve(anim, "leg_left", "rotation", x=FLY_LEGS)
    curve(anim, "tail", "rotation", x=fly_tail)


def land(mob):
    """From fly's first frame onto the ground or a branch: the body tips up and the wings brake with
    big strokes while the legs swing forward and the fan spreads half and turns down; the feet touch
    down at 0.8 s, the body dips over them and the wings fold."""
    _, fan = fan_of(mob)
    length = 1.5
    anim = mob.animation("land", length, "once")
    t = Timeline(anim)
    t.at(0, FLYING)
    t.at(0.35, both(legs(rot(0)) | wings(50), body=rot(25) + pos(0, 1.5, 0), head=rot(-20), tail=rot(18))
         | spread(fan, 0.5))
    t.hold(until=0.6)
    t.at(0.8, both(legs(rot(-10)) | wings(35), body=rot(10), head=rot(-8), tail=rot(10)) | spread(fan, 0.3))
    t.at(1.0, both(legs(rot(3) + pos(0, 0.8, 0)) | wings(8), body=rot(-3) + pos(0, -0.8, 0), head=rot(4),
                   tail=rot(-4)), ease="out")
    t.at(1.4, REST, lag={"tail": 0.08})
    beat = lambda s: np.sin(2 * np.pi * np.asarray(s, dtype=float) / FLAP)
    size = lambda s: 25 + 15 * smooth(s, 0.05, 0.3) - 40 * smooth(s, 0.6, 0.85)   # fly's 25 at the start
    t.add("wing_right", "rotation", z=lambda s: size(s) * beat(s))
    t.add("wing_left", "rotation", z=lambda s: -size(s) * beat(s))
    for part, f in FLIGHT.items():
        t.add(part, "rotation", x=lambda s, f=f: (1 - smooth(s, 0, 0.3)) * (f(s) - f(0)))
    t.write()


def sleep(mob):
    """Roosting: it settles onto its belly, the legs drawn up, the head drawn into the shoulders and
    the fan lowered (the way in, 0 to 1.3 s); asleep, breathing slowly, one breath in 2 s (the loop
    section, 1.6 to 5.6 s); the head comes up (6.0 to 6.6 s), it gets up (6.8 to 8.2 s, the hurry
    stretch), and shakes its feathers."""
    drop = body_drop(mob)
    roost = both(legs(pos(0, drop, 0)), body=pos(0, -drop, 0), head=rot(-6) + pos(0, -0.8, 0.6), tail=rot(14))
    anim = mob.animation("sleep", 9.2, "once")
    t = Timeline(anim)
    t.at(0, REST)
    t.at(1.0, roost, ease="in", lag={"head": 0.3, "tail": 0.2})
    t.hold(until=6.0, lag={})
    t.at(6.6, roost | Pose(head=rot(4)), lag={})
    t.hold(until=6.8, lag={})
    up = 8.2
    t.at(up, REST, lag={})
    t.hold(until=9.2, lag={})
    t.add("body", "scale", x=between(wave(0.02, 2.0), 1.4, 5.9))
    t.add("head", "rotation", x=between(wave(1, 2.0, -0.1), 1.4, 5.9))
    decay = lambda s: np.clip(1 - (np.asarray(s, dtype=float) - up) / 0.8, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("wing_right", 8, 0.04), ("wing_left", -8, 0.04),
                                ("tail", 8, 0.08)):
        shake = wave(amount, 0.15, -delay / 0.15)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 0.9, fade=0.08))
    t.write()
