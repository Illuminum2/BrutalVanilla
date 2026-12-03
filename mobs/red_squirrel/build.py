"""The red squirrel (the main model).

Size: card 0.5 x 0.35 x 0.25 blocks -> about 8 long, 5.6 high, 4 wide texels. Nose to rump 9
(head 4 overhanging the body 6, 1 overlap), 4 wide; the head's top at 7 and the ears to 9
stand above the card's height so the head and tufts read at vanilla scale, as the rabbit's do.
The tail, standing up behind, comes on top of the height.

Part list (texels, w x h x l):
  body              torso 4x3x6 (slim, belly 2 above the ground)
    head            skull 4x3x3 (a texel inside the torso's front), muzzle 2x2x1
      ear_right/left  plane 1x2x0 on the skull's top corners, a texel in from its back (note 2);
                      the tuft is painted on its top texel
    front_leg_right/left  2x3x2, flush with the torso's sides, 2 texels showing
    hind_leg_right/left   thigh 2x2x2 over a foot 2x1x3 reaching a texel further forward (note 10),
                          flush with the torso's sides at its back
    tail, tail_mid, tail_tip  4x3x3, 4x3x4, 4x3x3 (notes 3 to 7), each a texel inside the one
                    before, bent -70, -25, +45: straight up behind the back, the tip flipping back
  12 boxes (with the two ear planes).

Proportion sheet (against the body length 6):
  head 4 long (skull 3 + muzzle 1) = 0.67 of the body; vanilla fox 6/11 = 0.55, rabbit 5/10 = 0.5;
    a squirrel's head is large and round for its body
  head 4 wide of the body's 4 = 1.0 (fox 8/6 > 1): the head as wide as the slim body
  legs 3 high, 2 texels showing below the belly = 0.33 of the body: crouched, short-looking legs
  hind legs 3 long against the front's 2: the long hind feet and big thighs
  tail 3+3+2 = 8 along its curve (to 12.6 high), nearly nose to rump; 4 wide, as the body: the signature

Signature features: the big bushy tail standing up behind in an S; the tufted ears; the round
head with large dark eyes held high.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front):
  E . . E   y 6    eyes at x -2 and +1 (columns 0 and 3), wrapping round to the skull's sides
  . M M .   y 5    muzzle 2 wide, centred, rows y 4..5, 1 long, nose on its top front
  . M M .   y 4
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The tail's sections from the rump out: name, length, bend from the one before (degrees, -x lifts
# the far end). All 4 wide and 3 thick, each overlapping the one before by a texel. Note 7 took the
# S-curve: straight up close behind the back, the tip flipping backwards.
TAIL = (("tail", 3, -70), ("tail_mid", 4, -25), ("tail_tip", 3, 45))

# The walk (behaviour.md, Gait): a half-bound. The front feet land just apart, the hind feet
# together half a cycle later, each foot down a little under half the cycle.
HOP = {"fore_left": (0.0, 0.45), "fore_right": (0.08, 0.45), "hind_left": (0.55, 0.40), "hind_right": (0.55, 0.40)}
# 20 degrees each way: the tool warns that fore and hind legs of a side overlap at the ends of their
# swing (they are 1 texel apart), but those ends never meet in this gait: joints --animation walk
# finds no penetration between them.
SWING = 20

# Poses (offsets from rest). The body sits back about the hind feet; on the head, which reaches
# forward from its pivot, -x tips the muzzle down, +x up. The tail is turned back by most of the
# body's tilt so it keeps standing up behind. On a leg, +x swings the foot forward (towards the head),
# +z on a right leg (-z on a left one) splays it outwards.
SEAT = (0, 3, 1)          # the hind hips: the body rears about them, the legs stay flat (note 11)
HIND = ("hind_leg_right", "hind_leg_left")
SIT = Pose(
    body=rot(55, about=SEAT),
    head=rot(-45),
    front_leg_right=rot(28), front_leg_left=rot(28),     # paws held in against the chest
    hind_leg_right=rot(-47, 0, 4) + pos(0.3, 0, 0), hind_leg_left=rot(-47, 0, -4) + pos(-0.3, 0, 0),   # back by most of the body's tilt: feet nearly flat
                                                                   # (notes 11, 12), splayed a little apart (note 13)
    tail=rot(0), tail_mid=rot(-35),                     # out behind low, then up: clear of the thighs
)
EAT = SIT | Pose(
    head=rot(-32),                      # muzzle a little up, over the paws
    front_leg_right=rot(48, 0, 14), front_leg_left=rot(48, 0, -14),     # paws up under the mouth
    # Not planted (eat_held holds still): the feet set apart and lifted onto the ground (note 13)
    hind_leg_right=rot(-47, 0, 4) + pos(0.2, 0.45, 0), hind_leg_left=rot(-47, 0, -4) + pos(-0.2, 0.45, 0),
)
DIG = Pose(
    body=rot(-12, about=(0, 0, -3)),    # about the front toes: the rump goes up
    head=rot(-20),
    # notes 14, 15, 17: spread a little and twisted toes-out (+y turns a right leg's front outwards)
    front_leg_right=rot(-15, 12, 4) + pos(0.2, 0, 0), front_leg_left=rot(-15, -12, -4) + pos(-0.2, 0, 0),
    hind_leg_right=rot(0, 0, 4) + pos(0.2, 0, 0), hind_leg_left=rot(0, 0, -4) + pos(-0.2, 0, 0),   # planted: no twist
    tail=rot(-10), tail_mid=rot(-10),
)
REST_HEAD = rot(0)   # any pitch here turns the skull's buried back out through the torso's top
CLING = Pose(
    body=rot(85, about=(0, 2, 0)) + pos(0, 9, 0),   # belly to the trunk in front, nose up, kept above the ground
    head=REST_HEAD,                     # note 9: in line with the body, looking up the trunk
    front_leg_right=rot(-40, 0, 25), front_leg_left=rot(-40, 0, -25),
    hind_leg_right=rot(-30, 0, 20), hind_leg_left=rot(-30, 0, -20),
    # hangs down the trunk; notes 20 to 24: the first section turned 8 degrees clockwise seen from the
    # mob's right; tail_mid turned back by as much, so it and tail_tip keep their angle and move back
    # a little with the first section's end
    tail=rot(61), tail_mid=rot(29), tail_tip=rot(-35),
)
POSES = {"sit": SIT, "eat": EAT, "dig": DIG, "cling": CLING}
TAIL_PARTS = ("tail", "tail_mid", "tail_tip")


def build(variant=None):
    mob = Model("red_squirrel")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    torso = body.add(Box("torso", (4, 3, 6))).at((-2, 2, -3))

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, at the torso's front top
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 4, -5))
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])
    for side in ("right", "left"):
        ear = head.add(Part(f"ear_{side}"))
        x = 1 if side == "right" else -2
        ear.add(Box(f"ear_{side}", (1, 2, 0))).at((x, 7, -3))   # note 2: a plane, the tuft painted on its tip
        ear.pivot = (x + (0 if side == "right" else 1), 7, -3)   # its inner bottom edge
        if variant == "winter":   # the winter coat's long tuft: a texel on the ear's top, its own part
            tuft = ear.add(Part(f"tuft_{side}", pivot=(ear.pivot[0], 9, -3)))
            tuft.add(Box(f"tuft_{side}", (1, 1, 0))).at((x, 9, -3))

    for name, size, z in (("front_leg", (2, 3, 2), -3), ("hind_leg", (2, 2, 2), 1)):
        leg = Part(f"{name}_right")
        leg.add(Box(f"{name}_right", size)).at((0, 3 - size[1], z))
        if name == "hind_leg":   # note 10: the thigh's front-low texel gone, the long foot reaching forward
            leg.add(Box("hind_foot_right", (2, 1, 3))).at((0, 0, 0))
        leg.pivot = (1, 3, 1 if name == "hind_leg" else z + 1)
        body.add(leg)
        body.add(mirror(leg))

    parent, z = body, 3
    for i, (name, length, bend) in enumerate(TAIL):
        section = parent.add(Part(name, pivot=(0, 4, z + (1 if i else 0)), rotation=(bend, 0, 0)))
        section.add(Box(name, (4, 3, length))).at((-2, 3, z))
        parent, z = section, z + length - 1

    walk(mob)
    idle(mob)
    eat_held(mob)
    run(mob)
    bury(mob)
    climb(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def walk(mob):
    """Slow hops: the back arches and stretches with each bound, the tail rolls through it late."""
    anim = mob.animation("walk", 0.6, "loop")
    result = gait.walk(mob, anim, HOP, swing=SWING, body=gait.body_motion(pitch=2.5, heave=0.25))
    curve(anim, "head", "rotation", x=wave(-2, 0.3, -0.05))           # steadies against the pitch
    for i, part in enumerate(TAIL_PARTS):                              # each section later and larger
        curve(anim, part, "rotation", x=wave(3 + 2 * i, 0.3, -0.1 - 0.06 * i))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=wave(4, 0.3, -0.15))
    return result


def flick(start):
    """The alarm flick: each tail section jerks up a little after the one below, then settles."""
    return {part: twitch(start + 0.05 * i, -14 - 6 * i, 0.35) for i, part in enumerate(TAIL_PARTS)}


def idle(mob):
    """Sits up and looks round in short turns, ears twitching; down again, a tail flick and a stamp."""
    anim = mob.animation("idle", 7.0, "loop")
    t = Timeline(anim, planted=HIND)
    late = {"tail": 0.08, "tail_mid": 0.12, "tail_tip": 0.16}
    t.at(0, REST).hold(until=0.6)
    t.at(1.0, SIT, ease="overshoot", amount=0.06, lag=late)
    for start, turn in ((1.5, 35), (2.4, -30), (3.3, 10), (3.9, 0)):
        t.at(start + 0.12, SIT | Pose(head=rot(-45, turn, 0)), ease="out").hold(until=start + 0.6)
    t.at(4.9, REST, lag=late)
    t.hold(until=7.0, lag={})
    t.add("ear_right", "rotation", x=twitch(2.0, -20, 0.25))
    t.add("ear_left", "rotation", x=twitch(3.6, -20, 0.25))
    for part, f in flick(5.6).items():
        t.add(part, "rotation", x=f + twitch(6.1, -8, 0.3))
    t.add("front_leg_right", "rotation", x=twitch(5.7, -18, 0.25))   # the stamp
    t.write()


def eat_held(mob):
    """Sitting up, food in the paws at the mouth: quick nibbles, the paws turning it."""
    anim = mob.animation("eat_held", 2.0, "loop")
    t = Timeline(anim)
    t.at(0, EAT).hold(until=2.0)
    t.add("head", "rotation", x=wave(3, 0.25))                          # quick bites
    t.add("front_leg_right", "rotation", x=wave(4, 1.0), z=wave(3, 1.0, 0.25))
    t.add("front_leg_left", "rotation", x=wave(4, 1.0, 0.5), z=wave(3, 1.0, 0.75))
    t.add("ear_right", "rotation", x=wave(2, 0.25, -0.1))
    t.add("ear_left", "rotation", x=wave(2, 0.25, -0.1))
    t.add("tail_tip", "rotation", x=wave(4, 2.0))
    t.write()


def run(mob):
    """The dash: a full bound, the body stretching and bunching, the tail streaming out behind."""
    anim = mob.animation("run", 0.4, "loop")
    bound = {"fore_left": (0.0, 0.3), "fore_right": (0.06, 0.3), "hind_left": (0.5, 0.3), "hind_right": (0.53, 0.3)}
    gait.walk(mob, anim, bound, swing=SWING + 6, body=gait.body_motion(pitch=3, heave=0.3))
    curve(anim, "head", "rotation", x=wave(-3, 0.2, -0.05))
    for i, (part, rest) in enumerate(zip(TAIL_PARTS, (35, 20, -25))):   # back, flatter behind
        curve(anim, part, "rotation", x=lambda t, r=rest, i=i: r + wave(5 + 3 * i, 0.2, -0.12 - 0.05 * i)(t))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=-15 + wave(4, 0.2, -0.15))


def bury(mob):
    """Leans in, scrapes with the front paws in turn, pushes the food in with the snout, pats it down."""
    anim = mob.animation("bury", 3.6, "once")
    t = Timeline(anim, planted=HIND)
    t.at(0, REST).at(0.35, DIG)
    t.hold(until=1.6)
    t.at(1.9, DIG | Pose(head=rot(-35) + pos(0, -0.5, -0.5)), ease="out")   # the snout pushes in
    t.at(2.2, DIG)
    t.hold(until=2.9)
    t.at(3.4, REST, lag={"tail": 0.08, "tail_mid": 0.12, "tail_tip": 0.16})
    t.hold(until=3.6, lag={})
    t.add("front_leg_right", "rotation", x=between(wave(30, 0.3), 0.4, 1.6))
    t.add("front_leg_left", "rotation", x=between(wave(30, 0.3, 0.5), 0.4, 1.6))
    t.add("front_leg_right", "rotation", x=between(wave(-12, 0.25), 2.25, 2.85))   # pats
    t.add("front_leg_left", "rotation", x=between(wave(-12, 0.25), 2.25, 2.85))
    t.add("head", "rotation", x=between(wave(4, 0.3), 0.4, 1.6))
    t.add("tail_tip", "rotation", x=between(wave(6, 0.6), 0.4, 2.9))
    t.write()


def climb(mob):
    """On the trunk: legs gripping in short bursts, head looking round, the tail hanging down."""
    anim = mob.animation("climb", 1.2, "loop")
    t = Timeline(anim)
    t.at(0, CLING).hold(until=1.2)
    for i, (part, phase) in enumerate((("front_leg_right", 0), ("hind_leg_left", 0.1),
                                       ("front_leg_left", 0.5), ("hind_leg_right", 0.6))):
        t.add(part, "rotation", x=wave(14, 0.6, phase))
    t.add("body", "rotation", z=wave(3, 1.2))
    t.add("head", "rotation", y=wave(15, 1.2, 0.25))
    t.add("tail_tip", "rotation", x=wave(5, 1.2, -0.1))
    t.write()
