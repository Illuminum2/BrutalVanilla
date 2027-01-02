"""The capercaillie cock, the main model, and the hen, the form female (BODIES below).

Size: the card's 0.8 x 0.7 x 0.45 blocks. The body is 6 high, 2 texels of shank and a foot under it, and the
head tops out at 12 (0.75 blocks); the tail fan behind the rump makes the model longer than the card (see measure).

Part list (texels, w x h x l):
  body              one box 6 x 6 x 7: deep in the chest
    neck            4 x 5 x 3, a texel behind the chest's front, its lower 3 rows inside the body: it slides out of
                    there to peck and to display, so no gap opens at the shoulders
      head          4 x 3 x 4, its lowest row over the neck's top: the small head on the thick neck
        beak        2 x 1 x 2 over a beak_lower 2 x 1 x 1, slanting 20 degrees down from the brow: deep, pale, the
                    upper mandible hooked over the lower
    tail            three boxes a texel thick, 4 x 1 x 9: tail_fan in the middle, flush with the back, and
                    tail_outer_left and tail_outer_right a texel under it, side by side and 6 degrees apart from it
                    at rest; the display turns them out by OPEN. Each lies in a layer of its own, so none can flicker
    wing_right/left 1 x 4 x 6 along the flanks
    leg_right/left  shank 2 x 3 x 2, 1 into the body, over one flat foot box 2 x 1 x 4: the legs of every large bird here

Proportion sheet (against the body length 7):
  head 4 long + beak 2 = 6, only 3 high on a body 6 high: the capercaillie's head reads small.
  leg 3 of it below the body: the bird sits low, as a grouse does.
  tail 8 behind the rump, longer than the body, as the photographs of the displaying cock show; the whole fan
  tilted 14 degrees up from the back's rear edge.

The hen (build(form="female")): body 4 x 5 x 6, a slim neck 2 x 4 x 2, head 4 x 3 x 3 with a 2 x 1 x 1 bill, a
fan of three 2 x 1 x 5 boxes held 10 degrees up, wings 1 x 3 x 5, the small birds' legs (shank 1, foot 2 x 1 x 3).

Signature features: the deep chest, the small head on a thick neck, the hooked pale beak, the fan
tail behind, the red brow above the eye.

Face (side of the head, front to the left, top row first; R red brow, E eye, K beak):
      .  R  R  .    y 11
K  K  .  E  .  .    y 10
   K  .  .  .  .    y 9
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.wingbeat import Beat, still, strokes, wing_trims

import texture

TILT = 14   # degrees the cock's whole fan stands up from the horizontal
REST_YAW = 6   # degrees the outer plates lie apart from the middle one, folded

# Each form's boxes as (size, corner) and its pivots, texels. The hen is about three quarters of
# the cock's length (54-64 cm against 74-85 cm; Wikipedia, Western capercaillie) and half his
# weight: a body 4 wide and 5 high instead of 6 and 6, a smaller head with a short bill, and a
# short rounded tail held low that hardly spreads (`open`, the degrees the display turns the outer
# plates out). Her hips are as high as his, so both walk alike.
BODIES = {
    None: dict(body=((6, 6, 7), (-3, 3, -5)),
               neck_pivot=(0, 7, -3), neck=((4, 5, 3), (-2, 5, -4)),
               head_pivot=(0, 10, -3), head=((4, 3, 4), (-2, 9, -6)),
               beak=((2, 1, 2), (-1, 10, -8)), beak_lower=((2, 1, 1), (-1, 9, -7)),
               beak_pivot=(0, 11, -6), beak_slant=20,
               tail_pivot=(0, 9, 2), tilt=TILT, plate=(4, 1, 9), open=16,
               wing_pivot=(3, 9, -3), wing=((1, 4, 6), (3, 5, -3)),
               leg_pivot=(2, 4, 0), leg=((2, 3, 2), (1, 1, -1)), foot=((2, 1, 4), (1, 0, -3))),
    "female": dict(body=((4, 5, 6), (-2, 3, -4)),
                   neck_pivot=(0, 7, -3), neck=((2, 4, 2), (-1, 5, -3)),
                   head_pivot=(0, 9, -3), head=((4, 3, 3), (-2, 8, -5)),
                   beak=((2, 1, 1), (-1, 9, -6)), beak_lower=None,
                   beak_pivot=(0, 10, -5), beak_slant=0,
                   tail_pivot=(0, 8, 2), tilt=10, plate=(2, 1, 5), open=8,
                   wing_pivot=(2, 8, -2), wing=((1, 3, 5), (2, 5, -2)),
                   leg_pivot=(1, 4, 0), leg=((1, 3, 1), (1, 1, -1)), foot=((2, 1, 3), (1, 0, -3))),
}


def box(name, shape):
    size, corner = shape
    return Box(name, size).at(corner)


def build(form=None):
    mob = Model("western_capercaillie")
    shape = BODIES[form]

    body = mob.add(Part("body", pivot=(0, 3, 0)))
    body.add(box("body", shape["body"]))

    neck = body.add(Part("neck", pivot=shape["neck_pivot"]))
    neck.add(box("neck", shape["neck"]))   # its lower rows inside the body
    head = neck.add(Part("head", pivot=shape["head_pivot"]))
    head.add(box("head", shape["head"]))
    beak = head.add(Part("beak", pivot=shape["beak_pivot"], rotation=(-shape["beak_slant"], 0, 0)))
    beak.add(box("beak", shape["beak"]))
    if shape["beak_lower"]:
        beak.add(box("beak_lower", shape["beak_lower"]))

    root = shape["tail_pivot"]
    tail = body.add(Part("tail", pivot=root, rotation=(-shape["tilt"], 0, 0)))
    width, _, length = shape["plate"]
    tail.add(Box("tail_fan", shape["plate"])).at((-width // 2, root[1] - 1, root[2] - 1))    # 1 into the body
    outer = Part("tail_outer_right", pivot=root, rotation=(0, REST_YAW, 0))
    outer.add(Box("tail_outer_right", shape["plate"])).at((0, root[1] - 2, root[2] - 1))
    tail.add(outer)
    tail.add(mirror(outer))

    wing = Part("wing_right", pivot=shape["wing_pivot"])
    wing.add(box("wing_right", shape["wing"]))
    body.add(wing)
    body.add(mirror(wing))

    leg = Part("leg_right", pivot=shape["leg_pivot"])
    leg.add(box("leg_right", shape["leg"]))
    leg.add(box("foot_right", shape["foot"]))
    body.add(leg)
    body.add(mirror(leg))

    walk_anim(mob)
    breathe(mob)
    graze(mob)
    display(mob, form)
    take_off(mob)
    fly(mob)
    glide(mob)
    brake(mob, form)
    wing_trims(mob, both(legs(rot(45))), hand=False)
    land(mob, form)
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


def flying_wings(roll, sweep=0, twist=0):
    """The wings spread: roll 0 hangs down the flank, 90 is straight out."""
    return {"wing_right": rot(sweep, twist, roll) + scale(1, SPAN, 1)}


def fan_of(form):
    """The form's fan: how far it stands up from the horizontal, and how far the display opens it."""
    return BODIES[form]["tilt"], BODIES[form]["open"]


def spread(degrees):
    """The outer plates turned out."""
    one = Pose(tail_outer_right=rot(0, degrees, 0))
    return one | one.mirrored()


def display_pose(tilt, open_):
    """The display: neck stretched up out of the chest, the beak at the sky, the fan turned up to stand at 90 degrees
    and opened, wings trailing."""
    return Pose(body=rot(4), neck=rot(4) + pos(0, 1.6, -0.2), head=rot(42), tail=rot(-(90 - tilt))) | spread(open_) | both(
        {"wing_right": rot(14, 0, 10)})


def body_drop(mob):
    """How far the body sinks to sit on the ground: the height of its lowest box."""
    return min(b.from_[1] for b in mob.part("body").children if isinstance(b, Box))


# The cock's poses. A pose that depends on the form is made from the form's own parts in its
# clip; these are the main model's, for preview and measure.
CROUCH = Pose(body=rot(-3), neck=rot(-6) + pos(0, -0.6, 0), head=rot(8), tail=rot(6), wing_right=rot(6), wing_left=rot(6))
DISPLAY = display_pose(*fan_of(None))
# Crouched: the body 0.8 lower, the legs drawn 0.8 into it, so the feet stay where they are.
LOW = both(legs(rot(8) + pos(0, 0.8, 0)), body=rot(-8) + pos(0, -0.8, 0), neck=rot(-10), head=rot(18), tail=rot(4)) | both(wings(8))
# Pecking: the body tips forward over the legs (they turn back to stay upright), the neck slides out
# of the chest and reaches down, and the head counters it so that the beak meets the ground at a slant.
# PECK is laid on the stance in graze: the neck, the head (degrees) and the neck's way out (texels, y and z).
STANCE = {"neck": -22, "head": 12, "out": (0.2, -0.4)}
PECK = {"neck": -36, "head": 10, "out": (0.0, -1.2)}


def forage(tilt, peck=0.0):
    """Tipped forward by tilt (negative) about the body's pivot, which lies on the hip axis; peck 0 the
    stance, 1 the bottom of a peck."""
    at = {part: STANCE[part] + peck * PECK[part] for part in ("neck", "head")}
    y, z = (a + peck * b for a, b in zip(STANCE["out"], PECK["out"]))
    return both(legs(rot(-tilt)), body=rot(tilt), neck=rot(at["neck"]) + pos(0, y, z), head=rot(at["head"]))


FORAGE = forage(-24)          # the cock's
PECKING = forage(-24, 1.0)    # the bottom of a peck
# Roosting on its belly: the body down by its own height above the ground, the legs drawn up into
# it, the head drawn into the shoulders and the fan lowered.
DRAWN_IN = Pose(neck=pos(0, -1, 0.4), head=rot(-6) + pos(0, -0.6, 0.6))


def roost(drop):
    return both(legs(pos(-1.2, drop + 0.4, 0)), body=pos(0, -drop, 0), tail=rot(12)) | DRAWN_IN


ROOST = roost(3)

FLAP = 0.3     # one wing beat in fly, seconds
SPAN = 1.45    # the wing is this much longer spread than folded
STROKE = 88    # the roll of the wings in the middle of a beat
DEPTH = 40     # and how far they go up and down from there
# In the air: the neck stretched, the tail in line, the feet up in the belly.
LEVEL = both(legs(pos(-1.2, 3.3, 0)), neck=rot(-38) + pos(0, 0.4, -0.8), head=rot(35), tail=rot(TILT - 6))
FLYING = LEVEL | both(flying_wings(STROKE))      # fly's first frame: take_off ends in it, land starts from it
GLIDE = LEVEL | both(flying_wings(80, 0, -3))    # stiff, slightly bowed
BRAKING = both(legs(rot(25)), body=rot(30), neck=rot(-14) + pos(0, 0.6, 0), head=rot(-14), tail=rot(20))   # body up, feet forward

POSES = {"crouch": CROUCH, "display": DISPLAY, "low": LOW, "forage": FORAGE, "peck": PECKING, "roost": ROOST,
         "flying": FLYING}


WALK = 0.73          # one walk cycle, seconds
WALK_SWING = 28       # degrees each way: with the 0.73 s cycle a 0.32 block stride, the plan's 0.43 blocks/s (#253)


def walk_anim(mob):
    """The strut of behaviour.md: two legs half a cycle apart, the head held still."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, gait.BIPED_WALK, swing=WALK_SWING,
              body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.2, surge=0.2))
    curve(anim, "head", "rotation", y=wave(3, WALK, -0.1))
    curve(anim, "tail", "rotation", y=wave(3, WALK, -0.2))   # the fan sways once a stride


def breathe(mob):
    """Breathing, a small bird's: the body 0 to 3 % wider (0.18 texel), one breath a second; the
    parts hanging from it keep their size and place."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 1.0))


def turned(points, pitch, pivot):
    """(y, z) points turned by pitch degrees (positive: the front up) about a (y, z) pivot."""
    a = np.radians(pitch)
    y, z = points[:, 0] - pivot[0], points[:, 1] - pivot[1]
    return np.stack([y * np.cos(a) - z * np.sin(a) + pivot[0], y * np.sin(a) + z * np.cos(a) + pivot[1]], axis=1)


def beak_low(mob, tilt):
    """The lowest point of the beak at the bottom of a peck with the body tipped by tilt, as in forage():
    read from the form's own beak and pivots."""
    pose = forage(tilt, 1.0)
    beak = mob.part("beak")
    points = np.array([(y, z) for b in beak.boxes() for y in (b.from_[1], b.to[1]) for z in (b.from_[2], b.to[2])], float)
    points = turned(points, beak.rotation[0], beak.pivot[1:])
    for name in ("head", "neck", "body"):
        move = pose.move(name)
        points = turned(points, move.rotation[0], mob.part(name).pivot[1:]) + np.array(move.position[1:])
    return points[:, 0].min()


def forage_tilt(mob, clearance=0.3):
    """How far the body tips forward to graze: the least tilt, from 18 degrees on, at which the
    bottom of a peck brings the beak within `clearance` texels of the ground (a hen, shorter in the
    neck, tips further)."""
    for tilt in range(-18, -46, -1):
        if beak_low(mob, tilt) <= clearance:
            return tilt
    return -45


def pecks(t):
    """From 1 s to 3 s: a peck over 1 s (0 the stance, 1 its bottom), then the head comes up and
    looks over the ground for a second (down to -0.45: the neck drawn back)."""
    t = np.asarray(t, dtype=float)
    c = t - 1.0
    shape = np.where(c < 1.0, np.sin(np.pi * c) ** 2, -0.45 * np.sin(np.pi * (c - 1.0)) ** 2)
    return np.where((t >= 1.0) & (t <= 3.0), shape, 0.0)


def graze(mob):
    """Pecking pine shoots and berries from the ground: the body tips forward, one peck and a look
    up (the loop section, 1 to 3 s), back up."""
    anim = mob.animation("graze", 4.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01})   # the loop section's ends meet
    t.at(0, REST).at(0.8, forage(forage_tilt(mob)))
    t.hold(until=3.2)
    t.at(4.0, REST)
    for part in ("neck", "head"):
        t.add(part, "rotation", x=lambda s, size=PECK[part]: size * pecks(s))
    t.add("neck", "position", y=lambda s: PECK["out"][0] * pecks(s), z=lambda s: PECK["out"][1] * pecks(s))
    t.write()


def display(mob, form):
    """The cock's display: gather, rise into the fan, one slow turn to each side and back
    (the loop section, 1.75 to 4.95 s), back down."""
    anim = mob.animation("display", 6.1, "once")
    t = Timeline(anim, planted=("leg_right", "leg_left"), tolerance={"rotation": 0.05, "position": 0.005})
    late = {"tail": 0.12, "tail_outer_left": 0.2, "tail_outer_right": 0.2, "neck": 0.04, "head": 0.08}
    t.at(0, REST).at(0.6, CROUCH)
    t.at(1.5, display_pose(*fan_of(form)), ease="in_out", lag=late)
    t.hold(until=5.2, lag={})
    t.at(5.9, REST, ease="in")
    t.add("body", "rotation", y=between(wave(8, 3.2, -1.75 / 3.2), 1.75, 4.95, fade=0.1))   # a slow turn up there
    t.write()


def beating(t, size):
    """Lays fly's beat on a Timeline, `size(s)` degrees deep at time s; one beat ends at the clip's end."""
    t.add("wing_right", "rotation", z=lambda s: -size(s) * np.sin(2 * np.pi * np.asarray(s, dtype=float) / FLAP))
    t.add("wing_left", "rotation", z=lambda s: size(s) * np.sin(2 * np.pi * np.asarray(s, dtype=float) / FLAP))


def take_off(mob):
    """Off the ground: a crouch, the legs push off as the wings come up, then a burst of whirring
    beats bigger than fly's that settles into fly's own; it ends in fly's first frame, moving as
    fly moves there. The game lifts the mob; the body's rise is the push."""
    length = 4 * FLAP
    t = Timeline(mob.animation("take_off", length, "once"))
    t.at(0, REST).at(0.28, LOW)
    t.at(0.45, both(legs(rot(-12)) | flying_wings(STROKE), body=rot(8) + pos(0, 1.0, 0), neck=rot(-10) + pos(0, 0.8, 0), head=rot(6), tail=rot(6)),
         ease="out")
    t.at(length, FLYING)
    beating(t, lambda s: 55 * smooth(s, 0.3, 0.5) - (55 - DEPTH) * smooth(s, 0.6, 1.0))
    t.write()


def fly(mob):
    """A heavy whirring flight. The body is still: the way it flies is the game's."""
    strokes(mob, "fly", Beat(FLAP), LEVEL | both(flying_wings(STROKE + DEPTH, 0, 9)),
            LEVEL | both(flying_wings(STROKE - DEPTH, 0, -9)))


def glide(mob):
    still(mob, "glide", GLIDE)


def brake(mob, form):
    """Big strokes against the way, the body up and still, the feet forward, the fan spread half."""
    held = BRAKING | spread(fan_of(form)[1] / 2)
    strokes(mob, "brake", Beat(FLAP), held | both(flying_wings(STROKE + 45, -12, 14)),
            held | both(flying_wings(STROKE - 35, -20, -4)))


def land(mob, form):
    """From fly's first frame onto the ground or a branch: the body tips up and the wings brake with
    big strokes while the legs swing forward and the fan spreads half and turns down; the feet touch
    down at 0.8 s, the body dips over them and the wings fold."""
    _, open_ = fan_of(form)
    length = 1.5
    anim = mob.animation("land", length, "once")
    t = Timeline(anim)
    t.at(0, FLYING)
    t.at(0.35, BRAKING | both(flying_wings(STROKE + 5, -14, 4)) | spread(open_ / 2))
    t.hold(until=0.6)
    t.at(0.8, both(legs(rot(-10)) | flying_wings(60, -8), body=rot(10), neck=rot(-6), head=rot(-3), tail=rot(10)) | spread(open_ / 3))
    t.at(1.0, both(legs(rot(3) + pos(0, 0.8, 0)) | wings(8), body=rot(-3) + pos(0, -0.8, 0), neck=pos(0, -0.3, 0), head=rot(2),
                   tail=rot(-4)), ease="out")
    t.at(1.4, REST, lag={"tail": 0.08})
    beating(t, lambda s: DEPTH * (1 - smooth(s, 0.6, 0.85)))
    t.write()


def sleep(mob):
    """Roosting: it settles onto its belly, the legs drawn up, the head drawn into the shoulders and
    the fan lowered (the way in, 0 to 1.3 s); asleep, breathing slowly, one breath in 4 s (the loop
    section, 1.6 to 5.6 s); the head comes up (6.0 to 6.6 s), it gets up (6.8 to 8.2 s, the hurry
    stretch), and shakes its feathers."""
    down = roost(body_drop(mob))
    anim = mob.animation("sleep", 9.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01, "scale": 0.001})   # the loop section's ends meet
    t.at(0, REST)
    t.at(1.0, down, ease="in", lag={"neck": 0.3, "head": 0.3, "tail": 0.2})
    t.hold(until=6.0, lag={})
    t.at(6.6, down | Pose(neck=pos(0, 0, 0), head=rot(4)), lag={})
    t.hold(until=6.8, lag={})
    up = 8.2
    t.at(up, REST, lag={})
    t.hold(until=9.2, lag={})
    t.add("body", "scale", x=between(wave(0.02, 4.0, -0.4), 1.6, 5.6, fade=0.1))
    t.add("head", "rotation", x=between(wave(1, 4.0, -0.4), 1.6, 5.6, fade=0.1))
    decay = lambda s: np.clip(1 - (np.asarray(s, dtype=float) - up) / 0.8, 0, 1)
    for part, amount, delay in (("head", 10, 0.0), ("tail", 6, 0.1)):
        shake = wave(amount, 0.4, -(up + delay) / 0.4)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 0.9, fade=0.08))
    t.write()
