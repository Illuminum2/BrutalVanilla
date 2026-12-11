"""The Eurasian otter (the main model).

Size: 16 long nose to rump (22 with the tail), 7 high, 6 wide texels: about 1.0 (1.36) x 0.44 x 0.38
blocks. The card has 1.2 x 0.35 x 0.3 with the tail. The real otter is 0.6 to 0.9 m nose to rump with a
0.35 to 0.45 m tail and about 0.3 m at the shoulder; the badger (real 0.75 m nose to rump) is 1.1 blocks
here and the beaver 0.8, so the otter, longer than both in life, stays a little longer than the badger.

Closest mobs (measure): badger 21 cubes, legs 3x4 thick and 2 long, head/body width 0.75, length 0.36;
beaver 12 cubes, legs 2x2 (front) and 2x4 (hind), 3 long, head/body width 0.75, length 0.62. Vanilla fox:
head 8x6x6 on a 6x11x6 body, legs 2x6x2. The otter has 12 cubes, fewer than both.

Signature features, where the boxes go: the long tube of a body on short legs, nearly as deep as wide, the
thick neck tapering into the flat broad head with a blunt muzzle (a step down from the skull at each box), and the thick tail that tapers to a point and is held
low. The pale throat, whiskers, webbed toes and claws are painted.

Proportion sheet (ratios of the torso's length, 9):
  torso         9 long, 5 high (0.56), 6 wide (0.67): a round tube, not a plank
  head          neck 2 + skull 3 + muzzle 2 = 7 long (0.78); neck 4 high, skull 3, muzzle 2, all 4 wide: the
                profile steps down from the back to the nose; head/body width 0.67
  legs          2 texels below the belly (0.2), 2x2 columns: short, as the badger's
  tail          base 3 + tip 3 out of the body (0.67), 4x3 then 2x2: the base thick, as the hips' middle

Part list (texels, w x h x l):
  body              torso 6x5x9 (y 2..7, z -5..4); pivot y 4, z 0
    head            pivot at the torso's front, y 5
      neck          4x4x2 (y 3..7, z -7..-5), top level with the back
      skull         4x3x3 (y 3..6, z -10..-7), a step down from the neck
      muzzle        4x2x2 (y 3..5, z -12..-10), the skull's top row stepping down 1 at the front
      ear_right     1x1x1 on the skull's side, top, 1 in front of its back (x 2..3, y 5..6, z -9..-8); ear_left mirrored.
                    Boxes of the head, not parts: they barely move (behaviour.md)
    front_leg_*     2x3x2 (y 0..3, 1 in the torso), flush with the torso's side; pivot at its top middle
    hind_leg_*      2x3x2, the same at the back
    tail            base 4x3x4 (1 in the torso, y 3..6), hanging 15 degrees; pivot at the rump, y 5
      tail_tip      2x2x3, flush with the base's underside, a further 10 degrees down; pivot at the base's end

Face (the front of the head, x -2..2 from the mob's left to its right, y from 6 down; skull row behind):
  y 5..6   E . . E    skull's front row above the muzzle: eyes at the outer columns
  y 4..5   . N N .    muzzle front: the nose pad, 2 wide, in the middle
  y 3..4   w . . w    lip and whisker pads, pale
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

TORSO = (6, 5, 9)
LEG = (2, 3, 2)
TAIL_DROOP = 15     # degrees the tail base hangs at rest
TIP_DROOP = 10      # further degrees for the tip
INWARD = {"front": "back", "back": "front"}   # legs 1 texel in from the torso's ends

HIND = ("hind_leg_right", "hind_leg_left")
LEGS = ("front_leg_right", "front_leg_left") + HIND
TAIL = ("tail", "tail_tip")

# The run (behaviour.md, Gait): a half-bound. The hind feet land almost together and push off, a moment in the
# air, then the fore feet land one after the other. It begins with the left hind foot landing, like the walk.
BOUND = {"hind_left": (0.0, 0.28), "hind_right": (0.05, 0.28), "fore_left": (0.45, 0.25), "fore_right": (0.58, 0.25)}
RUN = 0.45   # seconds a bound

# Poses (offsets from rest). On the head, which reaches forward from its pivot, -x tips the muzzle down; on the
# tail, which reaches back, -x lifts it.
NECK_OUT = pos(0, 0, -1.5)   # reared, the head and neck are drawn out of the torso, so the skull does not sink into it
REAR = 70                    # degrees the body rears for the lookout
EATING = Pose(head=rot(-28) + pos(0, -0.3, -0.3), tail=rot(-4))   # the muzzle down at the food between the paws
# Sleep: flat on the belly with the legs drawn up under it, the head tucked round to the left flank, the tail
# wrapped round to the same side.
_TUCKED = {leg: pos(-0.3 if leg.endswith("right") else 0.3, 2, 0) for leg in LEGS}
SETTLE = Pose(head=rot(-12))                                    # a look at the spot
DOWN = Pose(body=pos(0, -2, 0), head=rot(-6), **_TUCKED)        # on the belly, the legs under it
CURLED = DOWN | Pose(head=rot(-10, 60, 0) + pos(-2.25, 0, 0), tail=rot(-14, -60, 0), tail_tip=rot(0, -45, 0))
WAKING = DOWN | Pose(head=rot(4, 40, 0) + pos(-1.5, 0, 0), tail=rot(-14, -50, 0), tail_tip=rot(0, -30, 0))   # the head lifts, still turned


def poses(back=5, hip=3):
    """The poses that turn about a point of the body, for a torso ending at z = back and hind hips at z = hip
    (the adult's by default; the cub's torso is shorter)."""
    seat = (0, 2, back - 1)      # under the rump, a texel in from its back: it sits back on its haunches about here
    upright = Pose(
        body=rot(REAR, about=seat),
        head=rot(-REAR + 10) + NECK_OUT,                         # the face forward again, the nose a little raised
        front_leg_right=rot(-REAR + 15), front_leg_left=rot(-REAR + 15),   # forepaws hanging at the chest
        tail=rot(-REAR - 10) + pos(0, 0.5, 0), tail_tip=rot(-8),  # back along the ground behind, a prop
    )
    stretch = Pose(body=rot(-6, about=(0, 2, hip)), head=rot(14), tail=rot(-10))   # chest down, the rump up
    return {"upright": upright, "eating": EATING, "down": DOWN, "curled": CURLED, "waking": WAKING, "stretch": stretch}


POSES = poses()

# The body per form (texels): the cub's torso, muzzle and tail are shorter, so the head is larger against it.
SIZES = {None: {"torso": TORSO[2], "neck": 2, "muzzle": 2, "tail": 4, "tip": 3},
         "young": {"torso": 7, "neck": 1, "muzzle": 1, "tail": 3, "tip": 2}}


def leg(name, torso, end):
    part = Part(name)
    box = part.add(Box(name, LEG)).attach(torso, "bottom", align=["right", end], inset=1, offset={INWARD[end]: 1})
    part.pivot = box.point("top")
    return part


def build(form=None):
    """The main model (the adult), or the form "young" (the cub: a shorter torso, muzzle and tail, so the head
    is larger against the body; greyer, fluffier fur)."""
    size = SIZES[form]
    front = -((size["torso"] + 1) // 2)
    back = front + size["torso"]
    mob = Model("eurasian_otter")
    body = mob.add(Part("body", pivot=(0, 4, 0)))
    torso = body.add(Box("torso", (TORSO[0], TORSO[1], size["torso"]))).at((-3, 2, front))

    head = body.add(Part("head", pivot=(0, 5, front)))
    neck = head.add(Box("neck", (4, 4, size["neck"]))).attach(torso, "front", align=["top"])
    skull = head.add(Box("skull", (4, 3, 3))).attach(neck, "front", align=["bottom"])
    head.add(Box("muzzle", (4, 2, size["muzzle"]))).attach(skull, "front", align=["bottom"])
    head.add(Box("ear_right", (1, 1, 1))).attach(skull, "right", align=["top", "back"], offset={"front": 1})
    head.add(Box("ear_left", (1, 1, 1))).attach(skull, "left", align=["top", "back"], offset={"front": 1})

    for end, name in (("front", "front_leg"), ("back", "hind_leg")):
        right = body.add(leg(f"{name}_right", torso, end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 5, back), rotation=(TAIL_DROOP, 0, 0)))
    base = tail.add(Box("tail", (4, 3, size["tail"]))).at((-2, 3, back - 1))
    tip = tail.add(Part("tail_tip", pivot=(0, 4, back - 1 + size["tail"]), rotation=(TIP_DROOP, 0, 0)))
    tip.add(Box("tail_tip", (2, 2, size["tip"]))).attach(base, "back", align=["bottom"])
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
    nods small and low, the tail swings late behind, its tip later still."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(roll=1, pitch=0.6, heave=0.1, surge=0.15))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.1), y=wave(2, 1.0, 0.5))
    curve(anim, "tail", "rotation", x=wave(2, 0.5, -0.25), y=wave(7, 1.0, -0.2))
    curve(anim, "tail_tip", "rotation", y=wave(8, 1.0, -0.3))


def run(mob):
    """The humping half-bound: both hind feet push off nearly together, the fore feet land one after the other.
    The body rocks once a bound (nose up as the hind feet push, down onto the fore feet) and is highest in the air
    between; the head is held level against the rocking, the tail waves up and down behind, late."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, BOUND, swing=26,
              body=gait.body_motion(pitch=wave(3, RUN, 0.05), heave=wave(0.3, RUN, -0.125)))
    curve(anim, "head", "rotation", x=-3 + wave(-3, RUN, 0.0))
    curve(anim, "tail", "rotation", x=-6 + wave(8, RUN, -0.2))
    curve(anim, "tail_tip", "rotation", x=wave(10, RUN, -0.35))


def swim(mob):
    """Swimming: the hind feet paddle in turn, the front paws tucked back to the chest; body and tail undulate up
    and down, a wave running back from the body to the tail's tip; the head held up, level, against it."""
    anim = mob.animation("swim", 1.0, "loop")
    curve(anim, "body", "rotation", x=wave(2, 1.0))
    curve(anim, "head", "rotation", x=8 + wave(-2, 1.0, 0.05))
    curve(anim, "hind_leg_right", "rotation", x=-30 + wave(25, 1.0))
    curve(anim, "hind_leg_left", "rotation", x=-30 + wave(25, 1.0, 0.5))
    for paw in ("front_leg_right", "front_leg_left"):
        curve(anim, paw, "rotation", x=-60 + wave(3, 1.0))
    curve(anim, "tail", "rotation", x=-12 + wave(8, 1.0, -0.15))
    curve(anim, "tail_tip", "rotation", x=wave(12, 1.0, -0.3))


def breathe(mob):
    """Breathing while it stands: the long body widens and narrows, one breath in 1.5 s, and rises a third as
    much; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def sway(mob):
    """At ease: the head drifts a little to each side and nods; looking round is the game's."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 2.0, 0.3))


def sniff(mob):
    """A gesture: the nose lifts and works the air in three quick small nods, then comes back."""
    anim = mob.animation("sniff", 1.2, "once")
    curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2, fade=0.35))


def look(turn, body=REAR, head=-REAR + 10):
    """The head's rotation that turns the face `turn` degrees about the world's up axis while the body is reared
    `body` degrees and the head pitched `head` against it (the marmot's lookout): a plain yaw of the head would
    turn it about the reared body's long axis, which tips the head sideways instead of turning it."""
    m = rotation(-body, 0, 0) @ rotation(0, turn, 0) @ rotation(body + head, 0, 0)
    return rot(math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(-m[2, 0])),
               math.degrees(math.atan2(m[1, 0], m[0, 0])))


def lookout(mob, pose):
    """Rears up on the hind legs, forepaws hanging at the chest, the tail a prop behind; the watch (the loop
    section, 0.7 to 4.3 s): the head turns from side to side in short jerks; then back down."""
    anim = mob.animation("lookout", 4.9, "once")
    t = Timeline(anim, planted=HIND)
    late = {"tail": 0.06, "tail_tip": 0.1, "front_leg_right": 0.06, "front_leg_left": 0.06}
    t.at(0, REST).at(0.55, pose["upright"], ease="overshoot", amount=0.06, lag=late)
    t.hold(until=1.0, lag={})                                          # upright and still: the loop section starts here, at 0.8
    for start, turn in ((1.0, 35), (1.9, -35), (2.9, 15), (3.6, 0)):   # left, right, a glance back left, ahead
        t.at(start + 0.12, pose["upright"] | Pose(head=look(turn) + NECK_OUT), ease="out").hold(until=start + 0.7)
    t.at(4.7, REST, lag=late)                                          # drops back onto the fore feet (the way out)
    t.hold(until=4.9, lag={})
    t.write()


def eat_ground(mob):
    """The muzzle down to the food between the front paws (the way in); a bite and a tug, then chewing with the
    head turned to the side, as an otter crunches a fish with its back teeth (the loop section, one such round);
    the head up again. Only the head and the tail move: the paws stay planted."""
    anim = mob.animation("eat_ground", 3.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.5, EATING, lag={"tail": 0.1})
    t.hold(until=0.7, lag={}).hold(until=2.9, lag={})   # keys on the loop's ends
    t.at(3.4, REST, lag={"tail": 0.1})
    t.hold(until=3.6, lag={})
    bite = between(wave(-5, 0.6, 0.25) - 5, 0.7, 1.5, fade=0.15)        # down into the food and a tug up
    chew = between(wave(3, 0.3), 1.6, 2.9, fade=0.25)                  # quick chewing nods
    t.add("head", "rotation", x=bite + chew, z=between(16, 1.5, 2.9, fade=0.3), y=between(-8, 1.5, 2.9, fade=0.3))
    t.write()


def sleep(mob, pose):
    """Curls up (the way in): a look at the spot, down onto the belly with the legs drawn under it, then the head
    tucks round to the flank and the tail wraps after it. Asleep (the loop section, 2.2 to 6.2 s): slow breathing,
    one breath in 2 s, and a twitch of the tail's tip. The way out, one part after the other: it wakes and lifts
    the head, gets up (the card's hurry stretch, 7.6 to 8.5 s), stretches forward and shakes itself, head first."""
    anim = mob.animation("sleep", 10.6, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.4, SETTLE)
    t.at(0.9, DOWN, ease="in")                                           # drops onto the belly
    t.at(1.7, CURLED, lag={"tail": 0.15, "tail_tip": 0.3})
    t.hold(until=6.6, lag={})                                            # asleep
    t.at(7.2, WAKING, ease="out", lag={"tail": 0.1, "tail_tip": 0.2})    # wakes, the head comes up
    t.hold(until=7.6, lag={})
    t.at(8.5, REST, lag={"tail": 0.1, "tail_tip": 0.15})                 # uncurls and stands up
    t.at(9.1, pose["stretch"]).at(9.5, REST)                                     # a stretch forward
    t.hold(until=10.6, lag={})
    t.add("body", "scale", x=between(wave(0.025, 2.0), 2.2, 6.2))         # slow breathing
    t.add("tail_tip", "rotation", y=twitch(4.0, 8))
    t.add("head", "rotation", y=between(wave(6, 0.6), 7.2, 7.6, fade=0.1))   # looks about as it wakes
    decay = lambda s: np.clip(1 - (s - 9.6) / 0.8, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("tail", 12, 0.1), ("tail_tip", 14, 0.16)):   # the shake
        shake = wave(amount, 0.2, -delay / 0.2)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), 9.6, 10.5, fade=0.08))
    t.write()
