"""The brown bear (forest, the main model).

Size: card 2.1 x 1.5 x 0.9 blocks -> about 34 long, 24 high, 14 wide texels; 23 high after note 3 (one layer off the body).

Part list (texels, w x h x l):
  body              chest 14x10x13, shoulders 12x2x13 on it, hump 8x2x8 on top, rump 14x10x12
    head            skull 8x7x6, snout 4x4x3
      ear_right/left  2x2x1 each, wide apart at the back of the skull
    front_leg_right/left  6x10x6 each
    hind_leg_right/left   6x10x6 each
    tail            stub 4x3x2
    ruff            plane 8x3 hanging from the chest's lower front edge
    fringe_right/left  planes 0x2x10 hanging straight from the belly's side edges, between the legs
  16 boxes.

Proportion sheet (against the body length 25 = chest 13 + rump 12):
  head 9 long (skull + snout) = 0.36; vanilla polar bear about 0.37
  leg 10 high = 0.40 of the body length; body depth 12 = 0.48
  shoulder (hump top) 23 above the ground, rump top 19: the hump stands 4 higher
  head top 17: carried below the back, as the idea asks

Signature features: shoulder hump, low head with a short broad snout,
small round ears set wide, thick straight legs.

Face (front of the skull, 8 wide x 7 high, top row first; S snout, E eye):
  . . . . . . . .   y 16
  . . . . . . . .   y 15
  . E . . . . E .   y 14   eyes at x -3 and +2 (columns 1 and 6), 4 apart
  . . S S S S . .   y 13   snout 4 wide, centred, rows y 10..13, 3 long
  . . S S S S . .   y 12
  . . S S S S . .   y 11
  . . S S S S . .   y 10
"""

import math

from brutalvanilla import gait
from brutalvanilla.animate import own_scale, REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Poses (offsets from rest). +x rotation tips a part's top backwards, so on a part
# hanging below its pivot it swings the lower end forward.
REAR_ANGLE = 55
HIND_HIPS = (0, 10, 8)   # the hind legs' pivots: the bear rears about them


def _hip_kept(angle, pivot=(15, 0), hip=(10, 8)):
    """Body position (y, z) that keeps the hind hips in place when the body turns `angle`
    about its pivot: the bear rears about its hind legs, not about its middle."""
    a = math.radians(angle)
    y, z = hip[0] - pivot[0], hip[1] - pivot[1]
    turned = (y * math.cos(a) - z * math.sin(a), z * math.cos(a) + y * math.sin(a))
    return y - turned[0], z - turned[1]


CROUCH = Pose(head=rot(10), ear_right=rot(-15), ear_left=rot(-15))   # head down, ears back: gathering
REARED = Pose(
    body=rot(REAR_ANGLE, about=HIND_HIPS),
    head=rot(-REAR_ANGLE + 10),                       # the face stays level, nose slightly up
    hind_leg_right=rot(-REAR_ANGLE), hind_leg_left=rot(-REAR_ANGLE),   # hind legs stay upright
    front_leg_right=rot(-REAR_ANGLE + 25, 0, 4), front_leg_left=rot(-REAR_ANGLE + 30, 0, -4),  # forelegs hang, paws a little forward
    tail=rot(-20),
    ruff=rot(-REAR_ANGLE + 5), fringe_right=rot(0, 0, 0), fringe_left=rot(0, 0, 0),
)
# The attack: a short lunge that rises half onto the hind legs, both forepaws up, then
# comes down hard and forward onto them, the right paw swatting across (note 13). Hind
# hips stay where they are while the body tilts; the lunge moves the whole body forward.
HALF_ANGLE = 35
LUNGE = 3   # texels forward at the slam
HALF_REARED = Pose(
    body=rot(HALF_ANGLE, about=HIND_HIPS),
    head=rot(-HALF_ANGLE + 12, -6),
    hind_leg_right=rot(-HALF_ANGLE), hind_leg_left=rot(-HALF_ANGLE),
    front_leg_right=rot(-HALF_ANGLE + 70, 0, 35), front_leg_left=rot(-HALF_ANGLE + 45, 0, -12),
    ear_right=rot(-20), ear_left=rot(-20), ruff=rot(-HALF_ANGLE + 25),
)
SLAM = Pose(
    body=pos(0, 0, -LUNGE),
    head=rot(-6, 12),
    hind_leg_right=rot(-12) + pos(0, 0.45, LUNGE / 2), hind_leg_left=rot(-12) + pos(0, 0.45, LUNGE / 2),
    front_leg_right=rot(-6, 0, -8) + pos(0, 0.6, 0), front_leg_left=rot(8) + pos(0, 0.35, 0),
    ear_right=rot(-20), ear_left=rot(-20),
)
POSES = {"crouch": CROUCH, "reared": REARED, "half_reared": HALF_REARED, "slam": SLAM}


def build(variant="forest"):
    mob = Model("bear" if variant == "forest" else f"bear_{variant}")

    body = mob.add(Part("body", pivot=(0, 15, 0)))
    chest = body.add(Box("chest", (14, 10, 13))).at((-7, 9, -12))
    body.add(Box("shoulders", (12, 2, 13))).at((-6, 19, -12))   # the chest's top 2 layers, narrower (note 5)
    body.add(Box("hump", (8, 2, 8))).at((-4, 21, -10))
    rump = body.add(Box("rump", (14, 10, 12))).attach(chest, "back", align=["bottom"], inset=1)

    head = body.add(Part("head", pivot=(0, 13, -10)))   # the neck, a little inside the chest
    skull = head.add(Box("skull", (8, 7, 6))).attach(chest, "front", align=["bottom"], inset=1, offset={"top": 1})
    head.add(Box("snout", (4, 4, 3))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, hip, end in (("front_leg", chest, "front"), ("hind_leg", rump, "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", (6, 10, 6))).attach(hip, "bottom", align=["right", end], inset=1,
                                                               offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", (4, 3, 2))).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front")

    fringe = Part("fringe_right")   # a short straight flank fringe between the legs (note 1)
    fringe_plane = fringe.add(Box("fringe_right", (0, 2, 10))).at((7, 7, -5))
    fringe.pivot = fringe_plane.point("top")
    body.add(fringe)
    body.add(mirror(fringe))

    ruff = body.add(Part("ruff", rotation=(15, 0, 0)))
    ruff_plane = ruff.add(Box("ruff", (8, 3, 0))).attach(chest, "bottom", align=["front"])
    ruff.pivot = ruff_plane.point("top")

    walk(mob)
    idle(mob)
    rear(mob)
    attack(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob


PLANE_LAG = {"ruff": 0.12, "fringe_right": 0.15, "fringe_left": 0.18}


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait); passive parts follow the bob."""
    anim = mob.animation("walk", 1.0, "loop")
    # The body rolls, dips onto each front footfall and sways a little fore and aft; the tool
    # solves the legs against it, so the feet stay planted (notes 10, 14 and 16).
    gait.walk(mob, anim, gait.WALK, swing=15, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    # The parts that carry no leg add to it: the head nods after each front footfall (0.25,
    # 0.75) and swings once a cycle; ears, tail and fur swing after it, later and smaller.
    curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1), y=wave(6, 1.0, -0.05), z=wave(2, 1.0, 0.05))
    curve(anim, "tail", "rotation", x=wave(4, 0.5, -0.25), y=wave(8, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(8, 0.5, -0.3), z=wave(5, 1.0, -0.2))
    # Fur only swings across its own surface, in and out (note 14): the side fringes about z,
    # the ruff about x, after the roll.
    curve(anim, "ruff", "rotation", x=wave(5, 0.5, -0.3 - PLANE_LAG["ruff"]))
    curve(anim, "fringe_right", "rotation", z=wave(6, 1.0, -0.15 - PLANE_LAG["fringe_right"]))
    curve(anim, "fringe_left", "rotation", z=wave(6, 1.0, -0.15 - PLANE_LAG["fringe_left"]))


def idle(mob):
    """Standing: slow breathing, a slow look around, one ear flick in the cycle."""
    anim = mob.animation("idle", 8.0, "loop")
    chest_x, chest_y = 1.012 + wave(0.012, 2), 1.006 + wave(0.006, 2)
    own_scale(anim, "body", x=chest_x, y=chest_y)   # the chest breathes; legs, head and fur keep size and place
    curve(anim, "head", "rotation", x=wave(1.5, 4, 0.1), y=wave(9, 8) + wave(2, 2, 0.3))
    curve(anim, "ear_right", "rotation", x=twitch(5.2, -18), z=twitch(5.2, 10))
    curve(anim, "ear_left", "rotation", x=twitch(5.3, -6))
    curve(anim, "ruff", "rotation", x=wave(1.5, 2, -PLANE_LAG["ruff"] / 2))
    for plane in ("fringe_right", "fringe_left"):
        curve(anim, plane, "rotation", z=wave(1.5, 2, -PLANE_LAG[plane] / 2))


def tilting(start, end, angles, f, lunge=(0, 0)):
    """The pose `f` of the way from `start` to `end` while the body tilts from angles[0] to
    angles[1] about the hind hips (and moves lunge[0] to lunge[1] texels forward). A timeline
    blends position and rotation linearly, which lets the hind feet sink mid-rise (0.9 texel
    at 55 degrees), so rises and falls go through such in-between poses."""
    angle = angles[0] + (angles[1] - angles[0]) * f
    y, z = _hip_kept(angle)
    forward = lunge[0] + (lunge[1] - lunge[0]) * f
    return start.blend(end, f) | Pose(body=rot(angle) + pos(0, y, z - forward))


def rear(mob):
    """The warning: gather, rise onto the hind legs, hold looking, drop back heavily."""
    anim = mob.animation("rear", 4.2, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.3, CROUCH)
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15, "ruff": 0.15, "fringe_right": 0.2, "fringe_left": 0.2}
    t.at(1.0, REARED, ease="in_out", lag=late)
    t.hold(until=3.3, lag={})
    t.at(3.75, REST, ease="in", lag=late)   # falls: speeds up into the ground
    # Up there it looks around and scents the air: a slow look side to side, and short
    # sniffs (quick small nods with the nose up) in two bursts (note 12).
    t.add("head", "rotation", y=between(wave(12, 2.2), 1.1, 3.3),
          x=between(wave(2.5, 0.25), 1.3, 1.9) + between(wave(2.5, 0.25), 2.5, 3.1))
    t.write()


def attack(mob):
    """Lunge and swat: gather, rise half onto the hind legs with the forepaws up, come down
    hard and forward, the right paw swatting across, then step back to the stance."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    late = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.1, "ruff": 0.1, "fringe_right": 0.12, "fringe_left": 0.12}
    t.at(0, REST).at(0.2, CROUCH)
    t.at(0.5, HALF_REARED, ease="in_out", lag=late)
    t.at(0.68, SLAM, ease="in", lag=late)       # falls onto the forepaws
    t.hold(until=0.85, lag={})
    t.at(1.25, REST, ease="in_out", lag=late)
    t.write()
