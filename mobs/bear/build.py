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

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import own_scale, REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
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
# Eating: the front low and the forepaws forward, pinning the food between them; the head down
# to it. The paws reach the ground through the legs' sockets (Timeline ground=True). The reach comes
# from the front dipping; the head turns about its top back edge, kept inside the chest, so no
# notch opens between neck and body, not at the tears' turns to the side either (#385).
EATING = Pose(
    body=rot(-12, about=HIND_HIPS),
    head=rot(-20, about=(0, 17, -11)) + pos(0, -0.7, -0.5),
    front_leg_right=rot(12) + pos(0, 0, 0.5), front_leg_left=rot(12) + pos(0, 0, 0.5),   # clear of the skull
    ear_right=rot(-6), ear_left=rot(-6), ruff=rot(20),
)
# Sleep (behaviour.md): on the belly, the forelegs folded forward and the hind legs stretched
# back, the head low on the forepaws; the planes folded out of the ground.
LIE_DOWN = 7                      # texels the body sinks: the belly two above the ground, the legs flat
LYING = Pose(
    body=pos(0, -LIE_DOWN, 0),
    head=rot(-4) + pos(0, 3, -1),
    front_leg_right=rot(90), front_leg_left=rot(90),
    hind_leg_right=rot(-90), hind_leg_left=rot(-90),
    fringe_right=rot(0, 0, 12), fringe_left=rot(0, 0, -12),
    ruff=rot(155), tail=rot(-15), ear_right=rot(-10), ear_left=rot(-10),   # the ruff up against the chest, clear of the forelegs
)
SLEEPING = LYING | Pose(head=rot(-6) + pos(0, 3, -1), ear_right=rot(-18, 0, -8), ear_left=rot(-18, 0, 8))
LYING_DOWN = REST.blend(LYING, 0.5) | Pose(head=rot(-8) + pos(0, 3, -1))   # halfway down, the head watching the spot, clear of the forelegs
# Getting up: the forelegs straight under the front first, the body turned about the hind hips,
# which are still down; the hind legs still flat back.
FRONT_ANGLE = 26                  # sin(26) * 16 texels between the hips lifts the shoulders back to 10
FRONT_UP = Pose(
    body=rot(FRONT_ANGLE, about=HIND_HIPS) + pos(0, -LIE_DOWN, 0),
    head=rot(-FRONT_ANGLE + 6),
    front_leg_right=rot(-FRONT_ANGLE), front_leg_left=rot(-FRONT_ANGLE),
    hind_leg_right=rot(-90 - FRONT_ANGLE), hind_leg_left=rot(-90 - FRONT_ANGLE),
    ruff=rot(-10), tail=rot(-10),
)
# Awake: the long stretch of the forelegs, paws reaching forward, the chest low, and the yawn,
# the nose raised high.
STRETCH = Pose(
    body=rot(-1.5, about=HIND_HIPS),
    head=rot(16) + pos(0, 1, -0.5),
    front_leg_right=rot(28), front_leg_left=rot(28),
    ear_right=rot(-8), ear_left=rot(-8), tail=rot(15), ruff=rot(-15),
)
# Rubbing its back on a trunk behind it: up on the hind legs, leaning back, the forelegs loose.
RUB_ANGLE = 75
RUBBING = Pose(
    body=rot(RUB_ANGLE, about=HIND_HIPS),
    head=rot(-RUB_ANGLE + 12),                                          # the nose raised, eyes half shut
    hind_leg_right=rot(-RUB_ANGLE), hind_leg_left=rot(-RUB_ANGLE),
    front_leg_right=rot(-RUB_ANGLE + 40, 0, 6), front_leg_left=rot(-RUB_ANGLE + 40, 0, -6),
    tail=rot(-30), ruff=rot(-60),
)
# Climbing: flat on the bark, which the game turns under it: the belly low, the forelegs reaching ahead and
# out round the trunk, the hind legs gripping out beside the rump (_climb_paw sets their paws on the bark).
CLINGING = Pose(
    body=pos(0, -3, 0), head=rot(4),
    front_leg_right=rot(16, 0, 24), front_leg_left=rot(16, 0, -24),
    hind_leg_right=rot(-6, 0, 18), hind_leg_left=rot(-6, 0, -18),
    tail=rot(-10),
)
CLIMB_REACH = {"front": 20, "hind": 18}                                  # degrees a leg swings either side of its cling pose
CLIMB_LIFT = 1.5                                                         # texels off the bark as a paw reaches ahead
# Fishing (pounce), from the former coastal_bear, fitted to this bear's 10-texel legs (its were
# 12: leg offsets 5/6 of its) and 25-texel body (its 29): watching the water, the front low;
# gathering back onto the hind legs; up and forward with the forelegs reaching; down onto the fish,
# the paws pinning it ahead and the head plunging in. The ruff swings forward-up clear of the
# reaching forelegs, as in the run. It waits standing in water a block deep: the head is held
# high until the plunge, so that nose and eyes stay out of it.
WATCH = Pose(body=rot(-3, about=HIND_HIPS), head=rot(10) + pos(0, 1.5, 0), ear_right=rot(-8), ear_left=rot(-8),   # ears forward
             front_leg_right=rot(3) + pos(0, 0.8, 0), front_leg_left=rot(3) + pos(0, 0.8, 0),   # elbows give
             ruff=rot(10))
GATHER = Pose(body=rot(4, about=HIND_HIPS) + pos(0, -0.5, 1), head=rot(0) + pos(0, 1, 0), ear_right=rot(-10), ear_left=rot(-10),
              front_leg_right=rot(-4), front_leg_left=rot(-4))
LEAP_LUNGE = 4   # texels forward at the plunge
LEAP = Pose(body=rot(18, about=HIND_HIPS) + pos(0, 1, -LEAP_LUNGE / 2), head=rot(-22),
            front_leg_right=rot(40, 0, 8), front_leg_left=rot(46, 0, -8),   # forelegs reaching forward, out past the head
            hind_leg_right=rot(-18), hind_leg_left=rot(-18), ear_right=rot(-20), ear_left=rot(-20), tail=rot(10),
            ruff=rot(60))
PIN = Pose(body=rot(-11, about=HIND_HIPS) + pos(0, 0, -LEAP_LUNGE),
           head=rot(-20) + pos(0, 0.38, 0.81),   # its top back edge stays in the chest, as in EATING; no about=, which the poses before would take over
           front_leg_right=rot(24) + pos(0, 0, 0.5), front_leg_left=rot(20) + pos(0, 0, 0.5),   # paws ahead on the fish
           hind_leg_right=rot(-8) + pos(0, 0, LEAP_LUNGE / 2), hind_leg_left=rot(-8) + pos(0, 0, LEAP_LUNGE / 2),
           ear_right=rot(-12), ear_left=rot(-12), ruff=rot(35))
COATS = (None, "coastal", "dark")   # the card's [coats]: textures painted by texture.paint(coat=...)
POSES = {"crouch": CROUCH, "reared": REARED, "half_reared": HALF_REARED, "slam": SLAM, "eating": EATING,
         "lying": LYING, "sleeping": SLEEPING, "lying_down": LYING_DOWN, "front_up": FRONT_UP,
         "stretch": STRETCH, "rubbing": RUBBING, "clinging": CLINGING, "watch": WATCH, "gather": GATHER,
         "leap": LEAP, "pin": PIN}


def build(form=None):
    mob = Model("bear")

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
    run(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    rear(mob)
    attack(mob)
    eat_ground(mob)
    rub(mob)
    # The plan's climb and scramble (#253): the forelegs in turn at its ease, in bounds from danger.
    climb(mob, "climb", 0.56, 0.6, 1.3, dict(front_leg_right=0.0, front_leg_left=0.5, hind_leg_left=0.15, hind_leg_right=0.65))
    climb(mob, "scramble", 0.4, 0.55, 2.0, dict(front_leg_right=0.0, front_leg_left=0.1, hind_leg_left=0.5, hind_leg_right=0.6))
    sleep(mob)
    swim(mob)
    pounce(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, old=form == "old"))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, old=form == "old"))
    return mob


CLOSE = {"rotation": 0.1, "position": 0.01}   # fitted this closely, a loop section's two ends meet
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


# Transverse gallop (behaviour.md, Gait): the hind feet close together, then the fore feet, a flight;
# it begins with the left hind foot like the walk.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.305  # seconds a gallop stride: with swing 30, near the plan's 7.9 blocks/s (#253)


def run(mob):
    """A heavy gallop, head low: the body heaves, head, ears and fur rock at twice the cycle's rate."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=30, body=gait.body_motion(heave=0.3))   # a pitch here sinks a forefoot
    curve(anim, "head", "rotation", x=-8 + wave(-4, RUN / 2, -0.05))
    curve(anim, "tail", "rotation", x=10 + wave(5, RUN / 2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-18 + wave(4, RUN / 2, -0.15))
    curve(anim, "ruff", "rotation", x=60 + wave(6, RUN / 2, -0.25))   # streams forward-up, clear of the forelegs
    for plane, sign in (("fringe_right", 1), ("fringe_left", -1)):
        curve(anim, plane, "rotation", z=sign * 10 + wave(8 * sign, RUN / 2, -0.25 - PLANE_LAG[plane]))


def breathe(mob):
    """Standing: the barrel widens and settles, one breath in 2.5 s, height a third of the width;
    the fur under it rocks with the breath, a little late."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.0033 + wave(0.0033, 2.5))
    curve(anim, "ruff", "rotation", x=wave(1.5, 2.5, -PLANE_LAG["ruff"] / 2))
    for plane in ("fringe_right", "fringe_left"):
        curve(anim, plane, "rotation", z=wave(1.5, 2.5, -PLANE_LAG[plane] / 2))


def sway(mob):
    """Standing at ease: the low head drifts a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))


def gestures(mob):
    """The ear flick of the old idle, one ear per clip; the game plays them at random."""
    for side, sign in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, -18), z=twitch(0.05, 10 * sign))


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
    """The warning: gather, rise onto the hind legs, hold scenting the air (the loop section holds
    both bursts of sniffs, 1.25 to 3.65 s), drop back heavily. The game turns the head to look."""
    anim = mob.animation("rear", 4.3, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.3, CROUCH)
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15, "ruff": 0.15, "fringe_right": 0.2, "fringe_left": 0.2}
    t.at(1.0, REARED, ease="in_out", lag=late)
    t.hold(until=3.65, lag={})
    t.at(4.1, REST, ease="in", lag=late)   # falls: speeds up into the ground
    # Up there it scents the air: short sniffs (quick small nods with the nose up) in two bursts
    # (note 12), 1.2 s apart, so the loop section's round of two closes on itself.
    t.add("head", "rotation", x=between(wave(2.5, 0.25), 1.3, 1.9) + between(wave(2.5, 0.25), 2.5, 3.1))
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


def eat_ground(mob):
    """Down to food on the ground, held between the forepaws: tearing jerks of the head, up and to
    the side, with chewing nods between (the loop section, 1.05 to 3.45 s, three tears), then up
    again. The tearing starts as the ruff arrives, its fades lying in the half round between two
    tears."""
    anim = mob.animation("eat_ground", 4.4, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), ground=True, tolerance=CLOSE)
    late = {"ear_right": 0.08, "ear_left": 0.08, "ruff": 0.1}
    t.at(0, REST).at(0.8, EATING, lag=late)
    t.hold(until=3.6, lag={})
    t.at(4.3, REST, lag=late)
    tearing = (0.9, 3.6)
    # A quick pull up, then down again; the first from 1.2 s, the half round before it quiet.
    tear = lambda s: 6 * np.maximum(0, np.sin(2 * np.pi * (s - 0.4) / 0.8)) ** 3
    t.add("head", "rotation", x=between(lambda s: tear(s) + wave(1.5, 0.4, 0.25)(s), *tearing),
          y=between(wave(5, 0.8, -0.4), *tearing))
    t.write()


def rub(mob):
    """Up on the hind legs against a trunk behind it, the back working side to side and up and
    down on the bark (the loop section, 1.55 to 4.75 s, two rubs), then down onto all fours."""
    anim = mob.animation("rub", 6.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15, "ruff": 0.15, "front_leg_right": 0.15,
            "front_leg_left": 0.2}
    t.at(0, REST).at(0.3, CROUCH)
    t.at(1.2, RUBBING, lag=late)
    t.hold(until=4.9, lag={})
    t.at(5.8, REST, ease="in", lag=late)
    rubbing = (1.4, 4.9)   # from when the last foreleg has arrived; the waves start there
    rub_wave = lambda amount, period, phase=0: wave(amount, period, phase - rubbing[0] / period)
    t.add("body", "rotation", z=between(rub_wave(5, 1.6), *rubbing))
    t.add("body", "position", y=between(rub_wave(0.6, 0.8, 0.25), *rubbing))
    t.add("head", "rotation", z=between(rub_wave(-3, 1.6, -0.08), *rubbing))
    for leg, phase in (("front_leg_right", -0.1), ("front_leg_left", -0.15)):
        t.add(leg, "rotation", z=between(rub_wave(-4, 1.6, phase), *rubbing))
    t.write()


def climb(mob, name, cycle, duty, speed, touch_down):
    """Up or head first down a trunk, flat as on the ground and hugging it: the game turns the whole bear to the
    bark. The forelegs reach ahead and pull, the hind legs push after them, each taking hold at its `touch_down` of
    the cycle for `duty` of it; a gripping paw moves back along the body at `speed`, the plan's in blocks a second,
    so it holds the bark. The body does not heave or roll: either moved the gripping paws."""
    anim = mob.animation(name, cycle, "loop")
    t = Timeline(anim)
    t.at(0, CLINGING).hold(until=cycle)
    travel = speed * 16 * duty * cycle
    for leg, td in touch_down.items():
        pitch, height, slide = _climb_paw(cycle, duty, travel, td, CLINGING.move(leg).rotation,
                                          CLIMB_REACH[leg.split("_")[0]])
        t.add(leg, "rotation", x=pitch)
        t.add(leg, "position", y=height, z=slide)
    t.add("head", "rotation", x=wave(2, cycle / 2, -0.2))
    t.write()


def _climb_paw(cycle, duty, travel, td, rest, sweep, size=(6, 10, 6)):
    """(pitch, height, slide) of a leg over the climb, as functions of time: it swings `sweep` degrees either side
    of its cling pose `rest`, its lowest edge on the bark while it grips and CLIMB_LIFT off it halfway through the
    reach, the middle of its paw moving `travel` texels back at one speed and eased forward again."""
    width, length, depth = size
    splay = math.radians(abs(rest[2]))
    def reach(x):
        return np.clip((np.mod(np.asarray(x) / cycle - td, 1.0) - duty) / (1 - duty), 0, 1)
    def back(x):    # 0 as the paw takes hold, 1 as it lets go
        grip = np.clip(np.mod(np.asarray(x) / cycle - td, 1.0) / duty, 0, 1)
        return np.where(grip < 1, grip, (1 + np.cos(np.pi * reach(x))) / 2)
    def pitch(x):
        return sweep * (1 - 2 * back(x))
    def turned(x):
        return np.radians(rest[0] + pitch(x))
    def height(x):
        a = turned(x)
        lowest = (length * np.cos(a) + depth / 2 * np.abs(np.sin(a))) * math.cos(splay) + width / 2 * math.sin(splay)
        return lowest - HIND_HIPS[1] - CLINGING.move("body").position[1] + CLIMB_LIFT * np.sin(np.pi * reach(x))
    def slide(x):   # the pitch about the shoulder moves the paw too
        return travel * (back(x) - 0.5) + length * (np.sin(turned(x)) - math.sin(math.radians(rest[0])))
    return pitch, height, slide


def sleep(mob):
    """Lies down on its belly (the way in), sleeps with slow breathing and an ear twitch (the loop
    section), then the way out one part after the other: it wakes and looks round, gets up front
    first (the card's hurry stretch), stretches the forelegs long with a yawn, and shakes."""
    anim = mob.animation("sleep", 19.3, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    late = {"head": 0.1, "ear_right": 0.15, "ear_left": 0.15, "tail": 0.2, "ruff": 0.15,
            "fringe_right": 0.2, "fringe_left": 0.2}
    t.at(0, REST)
    t.at(1.4, LYING_DOWN, lag=late)
    t.at(2.6, LYING, ease="in", lag=late)                               # the weight drops onto the belly
    t.at(3.4, SLEEPING, lag=late)
    asleep = (3.6, 9.9)                                                 # the loop section 3.75 to 9.75 s inside
    t.hold(until=asleep[1], lag={})
    wake = 10.7
    t.at(wake, LYING | Pose(head=rot(5) + pos(0, 3, -1)), lag={})        # wakes, the head comes up
    t.hold(until=12.3, lag={})                                          # and looks round
    t.at(13.9, FRONT_UP, lag=late)                                       # up in front first
    t.at(15.3, REST, lag=late)                                           # then the rump: it stands
    t.hold(until=15.6, lag={})
    t.at(16.5, STRETCH, lag=late)                                        # the long stretch and the yawn
    t.hold(until=17.1, lag={})
    t.at(17.7, REST, lag=late)
    t.hold(until=19.3, lag={})
    t.add("body", "scale", x=between(wave(0.015, 3.0), *asleep))             # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), *asleep),
          y=between(wave(12, 1.6, -wake / 1.6), wake, 12.3))
    t.add("ear_left", "rotation", x=twitch(6.6, -12))
    shake_at = 18.0
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 4, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("ruff", 10, 0.12), ("fringe_right", 14, 0.2), ("fringe_left", 14, 0.2),
                                ("tail", 12, 0.22)):
        shake = wave(amount, 0.22, -(shake_at + delay) / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.3, fade=0.1))
    t.write()


SWIM_PERIOD = 1.5   # seconds a paddle cycle: the plan's 0.86 blocks/s (#253)


def swim(mob):
    """A dog paddle (from the former coastal_bear): the front a little up, the head held up out of
    the water, the legs paddling in walk order (hind left, fore left, hind right, fore right), wide
    strokes in front, shorter kicks behind; the body rolls a little with the strokes. The ruff
    trails back in the water and the fringes waver."""
    anim = mob.animation("swim", SWIM_PERIOD, "loop")
    curve(anim, "body", "rotation", x=6 + wave(1, SWIM_PERIOD / 2, -0.1), z=wave(2, SWIM_PERIOD, -0.3))
    curve(anim, "head", "rotation", x=8 + wave(3, SWIM_PERIOD / 2, -0.2))
    for leg, phase, amount in (("hind_leg_left", 0.0, 24), ("front_leg_left", 0.25, 34),
                               ("hind_leg_right", 0.5, 24), ("front_leg_right", 0.75, 34)):
        bend = 10 if leg.startswith("front") else -14   # fore paws reach forward, hind feet trail back
        curve(anim, leg, "rotation", x=bend + wave(amount, SWIM_PERIOD, -phase))
    curve(anim, "tail", "rotation", x=-10 + wave(4, SWIM_PERIOD / 2, -0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-10 + wave(3, SWIM_PERIOD / 2, -0.35))
    curve(anim, "ruff", "rotation", x=55 + wave(4, SWIM_PERIOD / 2, -0.3 - PLANE_LAG["ruff"]))
    for plane, sign in (("fringe_right", 1), ("fringe_left", -1)):
        curve(anim, plane, "rotation", z=sign * 8 + wave(5 * sign, SWIM_PERIOD / 2, -0.2 - PLANE_LAG[plane]))


def pounce(mob):
    """Fishing in the current (from the former coastal_bear): watching the water, head up, with small
    head turns (the loop section, 0.75 to 1.85 s, one turn each way), gathering, the plunge forward with
    the forelegs reaching, the paws pinning the fish and the head plunging in, a few tugs, then back."""
    anim = mob.animation("pounce", 4.3, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), ground=True, tolerance=CLOSE)
    late = {"ear_right": 0.08, "ear_left": 0.1, "tail": 0.15, "ruff": 0.1, "fringe_right": 0.15, "fringe_left": 0.15}
    quick = {p: lag / 2 for p, lag in late.items()}
    t.at(0, REST).at(0.5, WATCH, lag=late)
    t.hold(until=2.0, lag={})
    t.at(2.3, GATHER, ease="in_out", lag=quick)
    t.at(2.52, LEAP, ease="out", lag={})
    t.at(2.72, PIN, ease="in", lag=quick)
    t.hold(until=3.3, lag={})
    t.at(4.0, REST, lag=late)
    t.hold(until=4.3, lag={})
    t.add("head", "rotation", y=between(wave(6, 1.1), 0.5, 2.0),
          x=between(wave(5, 0.25), 2.8, 3.3))          # tugs at the fish under the paws
    t.write()
