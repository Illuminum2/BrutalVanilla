"""The Eurasian otter (the main model).

Size: 18 long nose to rump (26 with the tail), 7 high, 6 wide texels: about 1.13 (1.6) x 0.44 x 0.38
blocks, as on the card. The real otter is 0.6 to 0.9 m nose to rump with a
0.35 to 0.45 m tail and about 0.3 m at the shoulder; the badger (real 0.75 m nose to rump) is 1.1 blocks
here and the beaver 0.8, so the otter, longer than both in life, stays a little longer than the badger.

Built like the other small mammals (alpine_marmot/build.py): one body box, one head box with a muzzle box, ears
a texel deep, four straight legs of one box flush with the body's sides.

Signature features, where the boxes go: the long tube of a body on short legs, nearly as deep as wide, the broad flat
head on a neck as thick as itself, with a short blunt muzzle, and the thick tail, two thirds as long as the body, that
goes on from the back and tapers once. The pale throat, whisker pads and dark feet are painted.

Proportion sheet (ratios of the torso's length, 12):
  torso         12 long, 5 high (0.42), 6 wide (0.5): a long tube, not a plank
  head          neck and skull 5 + muzzle 1 = 6 long (0.5), 4 wide: long and flat; head/body width 0.67
  legs          2 texels below the belly (0.2), 2x2 columns: short, as the badger's
  tail          8 out of the body (0.67), 4x3 at the rump, 2x2 at the end

Part list (texels, w x h x l):
  body              torso 6x5x12 (y 2..7, z -6..6); pivot y 4, z 0
    head            pivot at the nape, y 6
      skull         4x3x6 (y 3..6, z -11..-5, 1 in the torso): neck and skull in one
      muzzle        4x2x1 (y 3..5, z -12..-11): short and blunt
      ear_right     1x1x1 on the skull's side, top, back (x 2..3, y 5..6, z -8..-7); ear_left mirrored.
                    Boxes of the head, not parts: they barely move (behaviour.md)
    front_leg_*     2x3x2 (y 0..3, 1 in the torso), flush with the torso's side; pivot at its top middle
    hind_leg_*      2x3x2, the same at the back
    tail            4x3x5 (1 in the torso), its top going on from the back's, hanging 20 degrees; pivot on that top edge
      tail_tip      2x2x5 (1 in the tail), 5 degrees flatter, the tops in one line

Face (the front of the head, from the mob's left to its right, y from 6 down; skull row behind):
  y 5..6   E . . E    skull's front row above the muzzle: eyes at the outer columns
  y 4..5   . N N .    muzzle front: the nose pad, 2 wide, in the middle
  y 3..4   w w w w    whisker pads, pale
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

TORSO = (6, 5, 12)
LEG = (2, 3, 2)
# The tail from the rump out: name, (width, height), the angle it hangs from the part before. Each overlaps the
# one before by a texel, and turns about its own top front edge.
TAIL = (("tail", (4, 3), 20), ("tail_tip", (2, 2), -5))
INWARD = {"front": "back", "back": "front"}   # legs 1 texel in from the torso's ends

HIND = ("hind_leg_right", "hind_leg_left")
LEGS = ("front_leg_right", "front_leg_left") + HIND

# The run (behaviour.md, Gait): a half-bound. The hind feet land almost together and push off, a moment in the
# air, then the fore feet land one after the other. It begins with the left hind foot landing, like the walk.
BOUND = {"hind_left": (0.0, 0.25), "hind_right": (0.05, 0.25), "fore_left": (0.45, 0.23), "fore_right": (0.58, 0.23)}
RUN, RUN_SWING = 0.385, 37   # seconds a bound, degrees of leg swing: the plan's 2.6 blocks/s (#253)
WALK = 0.65  # seconds a walk cycle
SWIM, STROKE_SWING = 0.4, 55     # seconds a paddle stroke and a wave of the body, degrees each way

# Poses (offsets from rest). On the neck and head, which reach forward from their pivots, -x tips the muzzle down;
# on the tail, which reaches back, -x lifts it.
REAR = 70                    # degrees the body rears for the lookout
NOSE_UP = 10                 # and the face looks ahead, the nose a little raised
# The muzzle down at the food in front of the paws: the head tips about the nape, so nothing rises above the back.
EATING = Pose(head=rot(-30) + pos(0, -1.4, 0), tail=rot(-4))
# Sleep: flat on the belly with the legs drawn up wholly inside the body, the chin on the ground, the head turned a little
# and the tail laid round to the same side on the ground.
LOW = 2
_TUCKED = Pose(front_leg_right=pos(-0.4, LOW + 0.4, 0), hind_leg_right=pos(-0.4, LOW + 0.4, 0))
TUCKED = _TUCKED | _TUCKED.mirrored()
SETTLE = Pose(head=rot(-12))                                    # a look at the spot
DOWN = Pose(body=pos(0, -LOW, 0), head=pos(0, -1, 0)) | TUCKED
CURLED = DOWN | Pose(head=pos(0, -1, 0) + rot(0, 25, 0), tail=rot(0, -35, 0), tail_tip=rot(0, -40, 0))
WAKING = DOWN | Pose(head=rot(10, -20, 0), tail=rot(0, -20, 0), tail_tip=rot(0, -25, 0))   # the head lifts and looks


def look(turn):
    """The head's rotation that turns the face `turn` degrees about the world's up axis while the body is reared
    (the marmot's lookout): a plain yaw of the head would turn it about the body's long axis, which tips the head
    sideways instead of turning it."""
    m = rotation(-REAR, 0, 0) @ rotation(0, turn, 0) @ rotation(NOSE_UP, 0, 0)
    return rot(math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(-m[2, 0])),
               math.degrees(math.atan2(m[1, 0], m[0, 0])))


def poses(back=5, hip=3):
    """The poses that turn about a point of the body, for a torso ending at z = back and hind hips at z = hip
    (the adult's by default; the cub's torso is shorter)."""
    seat = (0, 2, back - 1)      # under the rump, a texel in from its back: it sits back on its haunches about here
    upright = Pose(
        body=rot(REAR, about=seat) + pos(0, -1, 0), head=look(0),
        front_leg_right=rot(-REAR + 15), front_leg_left=rot(-REAR + 15),   # forepaws hanging at the chest
        tail=rot(-REAR - 19) + pos(0, 0, -1.7), tail_tip=rot(5),  # along the ground, a prop
    )
    stretch = Pose(body=rot(-6, about=(0, 2, hip)), head=rot(12), tail=rot(-10))   # chest down, the rump up
    return {"upright": upright, "eating": EATING, "down": DOWN, "curled": CURLED, "waking": WAKING, "stretch": stretch}


POSES = poses()

# The body per form (texels): the cub's torso, skull and tail are shorter, its skull higher and rounder.
SIZES = {None: {"torso": TORSO[2], "skull": (4, 3, 6), "tail": (5, 5)},
         "young": {"torso": 9, "skull": (4, 4, 5), "tail": (4, 3)}}


def leg(name, torso, end):
    part = Part(name)
    box = part.add(Box(name, LEG)).attach(torso, "bottom", align=["right", end], inset=1, offset={INWARD[end]: 1})
    part.pivot = box.point("top")
    return part


def build(form=None):
    """The main model (the adult), or the form "young" (the cub: a shorter torso and tail, a rounder, higher
    skull; greyer, fluffier fur)."""
    size = SIZES[form]
    front = -((size["torso"] + 1) // 2)
    back = front + size["torso"]
    mob = Model("eurasian_otter")
    body = mob.add(Part("body", pivot=(0, 4, 0)))
    torso = body.add(Box("torso", (TORSO[0], TORSO[1], size["torso"]))).at((-3, 2, front))

    head = body.add(Part("head", pivot=(0, 6, front)))      # the nape
    skull = head.add(Box("skull", size["skull"])).at((-2, 3, front + 1 - size["skull"][2]))
    head.add(Box("muzzle", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    for side in ("right", "left"):      # at eye height: on the cub's higher skull below the crown
        head.add(Box(f"ear_{side}", (1, 1, 1))).attach(skull, side, align=["bottom", "back"], offset={"top": 2, "front": 2})

    for end, name in (("front", "front_leg"), ("back", "hind_leg")):
        right = body.add(leg(f"{name}_right", torso, end))
        body.add(mirror(right))

    parent, z = body, back - 1
    for (name, (wide, high), hang), length in zip(TAIL, size["tail"]):
        part = parent.add(Part(name, pivot=(0, 7, z), rotation=(hang, 0, 0)))
        part.add(Box(name, (wide, high, length))).at((-wide // 2, 7 - high, z))
        parent, z = part, z + length - 1
    pose = poses(back, mob.part("hind_leg_right").pivot[2])

    walk(mob)
    run(mob)
    swim(mob)
    breathe(mob)
    sway(mob)
    sniff(mob)
    lookout(mob, pose)
    eat_ground(mob)
    sleep(mob, pose)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def walk(mob):
    """Lateral-sequence walk (behaviour.md, Gait), the long body dipping a little onto each fore foot; the head
    nods small and low, the tail swings late behind."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, gait.WALK, swing=22, body=gait.body_motion(roll=1, pitch=0.6, heave=0.1, surge=0.15))
    curve(anim, "head", "rotation", x=wave(1.5, WALK, -0.1))
    for i, (part, _, _) in enumerate(TAIL):       # the end later
        curve(anim, part, "rotation", y=wave(6, WALK, -0.25 - 0.1 * i))


def run(mob):
    """The humping half-bound: both hind feet push off nearly together, the fore feet land one after the other.
    The body rocks once a bound (nose up as the hind feet push, down onto the fore feet) and is highest in the air
    between; the head is held level against the rocking, the tail waves up and down behind, late."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, BOUND, swing=RUN_SWING,
              body=gait.body_motion(pitch=wave(2.7, RUN, 0.05), heave=wave(0.3, RUN, -0.125)))
    curve(anim, "head", "rotation", x=wave(-2.7, RUN, 0.05))
    for i, (part, _, _) in enumerate(TAIL):
        curve(anim, part, "rotation", x=-8 + 3 * i + wave(6, RUN, -0.2 - 0.1 * i))


def swim(mob):
    """Swimming: the hind feet paddle in turn, the front paws tucked back to the chest; body and tail undulate up
    and down, a wave running back from the body to the tail; the head held up, level, against it.
    One stroke of each hind foot and one wave a cycle."""
    anim = mob.animation("swim", SWIM, "loop")
    curve(anim, "body", "rotation", x=wave(2, SWIM))
    curve(anim, "head", "rotation", x=8 + wave(-2, SWIM, 0.05))
    curve(anim, "hind_leg_right", "rotation", x=-30 + wave(STROKE_SWING, SWIM))
    curve(anim, "hind_leg_left", "rotation", x=-30 + wave(STROKE_SWING, SWIM, 0.5))
    for paw in ("front_leg_right", "front_leg_left"):
        curve(anim, paw, "rotation", x=-60 + wave(3, SWIM))
    for i, (part, _, _) in enumerate(TAIL):
        curve(anim, part, "rotation", x=(-14, 2)[i] + wave(8, SWIM, -0.2 - 0.1 * i))


def breathe(mob):
    """Breathing while it stands: the long body widens and narrows, one breath in 1.5 s, and rises a third as
    much; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 1.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """At ease: the head drifts a little to each side and nods; looking round is the game's."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 6.0, 0.1), y=wave(4, 6.0))


def sniff(mob):
    """A gesture: the nose lifts into the air once and comes back."""
    anim = mob.animation("sniff", 1.0, "once")
    curve(anim, "head", "rotation", x=between(12, 0.0, 1.0, fade=0.4))


def lookout(mob, pose):
    """Rears up on the hind legs, forepaws hanging at the chest, the tail a prop behind; the watch (the loop
    section): the head turns to one side and to the other in short jerks; then back down."""
    anim = mob.animation("lookout", 4.2, "once")
    t = Timeline(anim, planted=HIND)
    late = {"tail": 0.08, "front_leg_right": 0.06, "front_leg_left": 0.06}
    t.at(0, REST).at(0.55, pose["upright"], ease="overshoot", amount=0.06, lag=late)
    t.hold(until=0.8, lag={}).hold(until=1.0, lag={})                  # upright and still: the loop section starts at 0.8
    for start, turn in ((1.0, 35), (2.0, -35), (3.0, 0)):              # left, right, ahead
        t.at(start + 0.15, pose["upright"] | Pose(head=look(turn)), ease="out").hold(until=start + 0.8)
    t.at(4.1, REST, lag=late)                                          # drops back onto the fore feet (the way out)
    t.hold(until=4.2, lag={})
    t.write()


def eat_ground(mob):
    """The muzzle down to the food in front of the paws (the way in); one tug up from the food and down to it again, the
    head a little to the side (the loop section); the head up again. Only the head and tail move: the paws stay planted."""
    anim = mob.animation("eat_ground", 2.1, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.5, EATING)
    t.hold(until=0.6, lag={}).hold(until=1.6, lag={})   # keys on the loop's ends
    t.at(2.1, REST, lag={})
    tug = wave(1, 1.0, -0.6 - 0.25)
    t.add("head", "rotation", x=between(lambda s: 4 + 4 * tug(s), 0.6, 1.6, fade=0.01),
          z=between(lambda s: 4 + 4 * tug(s), 0.6, 1.6, fade=0.01))
    t.write()


def sleep(mob, pose):
    """A look at the spot, down onto the belly with the legs drawn up under it, the head turned a little to the left and
    the tail laid round that side on the ground. Asleep (the loop section): one slow breath. The way out: it lifts the
    head and looks round; gets up (the card's hurry stretch); stretches forward and shakes itself once, head first."""
    anim = mob.animation("sleep", 8.4, "once")
    t = Timeline(anim, ground=True, tolerance={"scale": 0.0005})
    late = {"tail": 0.1, "tail_tip": 0.2}
    t.at(0, REST).at(0.4, SETTLE)
    t.at(1.0, DOWN, ease="in")                                           # drops onto the belly
    t.at(1.8, CURLED, lag=late)
    t.hold(until=2.2, lag={}).hold(until=4.2, lag={})                    # asleep: keys on the loop's ends
    t.at(5.0, WAKING, lag=late).hold(until=5.5, lag={})
    t.at(6.3, REST, lag=late)                                            # stands up
    t.at(6.8, pose["stretch"], lag=late).hold(until=7.2, lag={})
    t.at(7.6, REST, lag=late).hold(until=8.4, lag={})
    t.add("body", "scale", x=between(0.012 - wave(0.012, 2.0, 0.25 - 1.1), 2.2, 4.2, fade=0.01))
    for part, amount, delay in (("head", 12, 0.0), ("tail", 8, 0.1), ("tail_tip", 8, 0.16)):   # the shake, head first
        t.add(part, "rotation", z=between(wave(amount, 0.5, -(7.6 + delay) / 0.5), 7.6 + delay, 8.1 + delay, fade=0.15))
    t.write()
