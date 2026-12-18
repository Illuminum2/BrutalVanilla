"""The marmot (the main model).

Size: card 0.6 x 0.3 x 0.3 blocks -> about 10 long, 5 high, 5 wide texels. Kept a little
larger (nose to rump 10, 6 high, 6 wide) so the head and legs read at vanilla scale; the tail
comes on top of the length.

Part list (texels, w x h x l):
  body              torso 6x4x7, back 4x1x6 on it (the rounded back, built as the beaver's: it runs
                    from inside the skull to a texel short of the rump's end, so the head sits on the
                    body with no notch at the neck, and the rump rounds off behind)
    head            skull 4x3x3, muzzle 2x2x1, ears 1x1x1 on the skull's top corners
    front_leg_right/left  2x2x2 each, flush with the torso's sides and front, 1 texel showing
    hind_leg_right/left   2x3x2 each, flush with the torso's sides, 1 in from its back, 1 texel showing
    tail            2x2x3, low off the torso's back, drooping 15 degrees
    coat_autumn_belly     8x4x4, the autumn coat's belly: a texel wider on each side (only that coat)
  11 boxes, and the autumn belly.

Coats: pale and dark are textures only; autumn is the main coat's colours with the wider belly.

Proportion sheet (against the body length 7):
  head 4 long (skull 3 + muzzle 1) = 0.57 of the body; vanilla pig 8/16 = 0.5, fox 6/11 = 0.55
  head 4 wide of the body's 6 = 0.67 (cow 8/12 = 0.67): a small flat head
  legs 2 and 3 high, 1 texel showing below the belly = 0.14 of the body: a belly near the ground
  back top 6, its ends 5, skull top 7 (ears to 8): the head held a texel above the back (note 4)
  next to the beaver (#20: body 8x6x8, nose to rump 12, 8 high): the marmot's body 6x5x7, nose
  to rump 10, 6 high, so it reads smaller and lighter; real Alpine marmot about 50 cm and 3 to 7 kg,
  Eurasian beaver about 80 to 100 cm and 15 to 30 kg

Signature features: the round pear-shaped body, heavy behind; the small flat head with a
blunt muzzle and eyes set high; the short bushy tail.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front):
  E . . E   y 6    eyes at x -2 and +1 (columns 0 and 3), high and wide-set
  . M M .   y 5    muzzle 2 wide, centred, rows y 4..5, 1 long
  . M M .   y 4
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
MARMOT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run (behaviour.md, Gait): a half-bound. Both hind feet land together and push off, a moment in the air, then
# the fore feet land one after the other. It begins with the left hind foot landing, like the walk.
RUN_DUTY, RUN_SWING = 0.25, 24   # under 0.25 the short legs swing back in the air
MARMOT_BOUND = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.0, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.19   # seconds a bound: stride 0.65 blocks, the plan's 3.4 blocks/s (#253)

# Poses (offsets from rest). On the head, which reaches forward from its pivot, -x tips the muzzle down.
NECK_OUT = pos(0, 0, -1)  # reared, the head is drawn out of the body along its length, so the skull does not sink into the torso (note 7)
SEAT = (0, 1, 3)          # under the rump, a texel in from its back: it sits back on its haunches about here
UPRIGHT = Pose(
    body=rot(80, about=SEAT),
    head=rot(-60) + NECK_OUT,                                 # the face up again, the nose a little raised
    front_leg_right=rot(-20), front_leg_left=rot(-20),   # forepaws held in at the chest
    tail=rot(-95) + pos(0, 1, -1.3),                 # back along the ground behind, a prop; lifted out of it
)
NIBBLE = Pose(head=rot(-26))                     # muzzle in the grass
JERK = Pose(head=rot(8))                         # the whistle: the head thrown up 8 degrees, on top of whatever pose it is in
# Sleep: flat on the belly with the legs drawn up under it, the head tucked round to the left flank, the tail
# wrapped round to the same side.
_TUCKED = {leg: pos(0, 1, 0) for leg in ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")}
SETTLE = Pose(head=rot(-12))                                  # a look at the spot
DOWN = Pose(body=pos(0, -1, 0), head=rot(-8), **_TUCKED)       # on the belly, the legs under it
CURLED = DOWN | Pose(head=rot(-22, 62, 0) + pos(-0.5, 0, 0.5), tail=rot(-10, -70, 0))
WAKING = DOWN | Pose(head=rot(-4, 45, 0), tail=rot(-10, -60, 0))   # the head lifts, still turned: getting up starts here
POSES = {"upright": UPRIGHT, "nibble": NIBBLE, "jerk": JERK, "down": DOWN, "curled": CURLED, "waking": WAKING}
LEGS = tuple(_TUCKED)
HIND = ("hind_leg_right", "hind_leg_left")


COATS = (None, "pale", "dark", "autumn")


def build(form=None):
    mob = Model("alpine_marmot")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    torso = body.add(Box("torso", (6, 4, 7))).at((-3, 1, -3))
    body.add(Box("back", (4, 1, 6))).at((-2, 5, -3))   # inside the skull in front: fills the neck when it rears

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, inside the torso's front
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 4, -5))   # note 4: a texel higher
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("ear_right", (1, 1, 1))).attach(skull, "top", align=["right", "back"])
    head.add(Box("ear_left", (1, 1, 1))).attach(skull, "top", align=["left", "back"])

    for name, size, z in (("front_leg", (2, 2, 2), -3), ("hind_leg", (2, 3, 2), 1)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    # The autumn coat's belly, fattened up before hibernation: a texel wider on each side, shown only with that coat.
    belly = body.add(Part("coat_autumn_belly", pivot=(0, 3, 1)))
    belly.add(Box("belly", (8, 4, 4))).at((-4, 1, -1))

    tail = body.add(Part("tail", rotation=(15, 0, 0)))   # trails low behind, not flat
    tail_box = tail.add(Box("tail", (2, 2, 3))).attach(torso, "back", align=["bottom"], offset={"top": 1})
    tail.pivot = tail_box.point("front", "top")

    walk(mob)
    run(mob)
    breathe(mob)
    graze(mob)
    sleep(mob)
    lookout(mob)
    whistle(mob)
    tail_swish(mob)

    for coat in COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob


def walk(mob):
    """Short quick steps, the round body swaying over its planted legs; head nods late, tail trails."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, MARMOT_WALK, swing=24, body=gait.body_motion(roll=0.8, sway=0.1, pitch=0.5, heave=0.1))
    curve(anim, "head", "rotation", x=wave(2, 0.5, -0.1), z=wave(2, 1.0, -0.1))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.2), x=wave(3, 0.5, -0.25))


def run(mob):
    """The dash to the burrow, a low half-bound: both hind feet push off together, the fore feet land one after
    the other. The body rocks once a cycle (nose up as the hind feet push, down onto the fore feet) and is highest
    in the air between; the head is held low and level against the rocking, the tail bobs up behind, late."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, MARMOT_BOUND, swing=RUN_SWING,
              body=gait.body_motion(pitch=wave(2.5, RUN, 0.05), heave=wave(0.3, RUN, -0.125)))
    curve(anim, "head", "rotation", x=-6 + wave(-2.5, RUN, 0.0))
    curve(anim, "tail", "rotation", x=-12 + wave(10, RUN, -0.3))


def breathe(mob):
    """Breathing while it stands: the round body widens and narrows fast, one breath a second, and rises a third as
    much; head, legs and tail keep their size and place (own_scale's inverse scale and position, written out here
    so that the autumn coat's belly is left to swell with the body)."""
    anim = mob.animation("breathe", 2.0, "loop")
    width, height = 1.0175 + wave(0.0175, 1.0), 1.005 + wave(0.005, 1.0)
    curve(anim, "body", "scale", x=width, y=height)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and not c.name.startswith("coat_")):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), y=lambda t: 1 / height(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              y=lambda t, d=arm[1]: (1 / height(t) - 1) * d)


def tail_swish(mob):
    """A gesture: the tail flicks to one side and, smaller, to the other. The two flicks of the old idle, joined."""
    anim = mob.animation("tail_swish", 0.7, "once")
    curve(anim, "tail", "rotation", y=twitch(0.05, 12) + twitch(0.35, -10))


def graze(mob):
    """Nibbling grass on all fours: the muzzle goes down into the grass (the way in, 0.6 s), quick chewing nods
    (the loop section, 0.75 to 2.75 s, eight nods), then the head comes up again. Only the head moves."""
    anim = mob.animation("graze", 3.4, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})   # so the loop section closes
    t.at(0, REST).at(0.6, NIBBLE).hold(until=2.9)
    t.at(3.4, REST, ease="out")
    t.add("head", "rotation", x=between(wave(3, 0.25), 0.6, 2.9))   # chewing, from when the muzzle is down
    t.write()


def sleep(mob):
    """Curls up (the way in): a look at the spot, down onto the belly with the legs drawn under it, then the head
    tucks round to the flank and the tail wraps after it. Asleep (the loop section, 2.0 to 6.0 s): slow breathing,
    one breath in 2 s, and a twitch of the tail. The way out in three parts, one after the other: it wakes and
    lifts the head, gets up (the card's hurry stretch, 7.6 to 8.6 s), and shakes itself, head first."""
    anim = mob.animation("sleep", 9.5, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.4, SETTLE)
    t.at(0.9, DOWN, ease="in")                                           # drops onto the belly
    t.at(1.6, CURLED, lag={"tail": 0.15})
    t.hold(until=6.4, lag={})                                            # asleep
    t.at(7.0, WAKING, ease="out")                                        # wakes, the head comes up
    t.hold(until=7.6)
    t.at(8.5, REST, lag={"tail": 0.1})                                   # uncurls and stands up
    t.hold(until=9.5, lag={})
    t.add("body", "scale", x=between(wave(0.025, 2.0), 1.7, 6.3))         # slow breathing
    t.add("tail", "rotation", y=twitch(3.3, 8))
    t.add("head", "rotation", y=between(wave(8, 0.6), 7.0, 7.6, fade=0.1))   # looks about as it wakes
    decay = lambda s: np.clip(1 - (s - 8.6) / 0.8, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("tail", 14, 0.1)):   # the shake, head first
        shake = wave(amount, 0.2, -delay / 0.2)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), 8.6, 9.5, fade=0.08))
    t.write()


def look(turn, body=80, head=-60):
    """The head's rotation that turns the face `turn` degrees about the world's up axis while the body is reared
    `body` degrees and the head pitched `head` against it. A plain yaw of the head would turn it about the reared
    body's long axis, which tips the head sideways instead of turning it."""
    m = rotation(-body, 0, 0) @ rotation(0, turn, 0) @ rotation(body + head, 0, 0)   # Rz . Ry . Rx
    return rot(math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(-m[2, 0])),
               math.degrees(math.atan2(m[1, 0], m[0, 0])))


def lookout(mob):
    """Rears up on the hind legs, forepaws at the chest; the standing watch (the loop section, 0.6 to 4.3 s): the
    head turns from side to side in short jerks; then back down. The card claims body, legs and tail for it, not
    the head, so the whistle's jerk plays on top of the watch."""
    anim = mob.animation("lookout", 4.7, "once")
    t = Timeline(anim, planted=HIND)
    late = {"tail": 0.05, "front_leg_right": 0.06, "front_leg_left": 0.06}
    t.at(0, REST).at(0.5, UPRIGHT, ease="overshoot", amount=0.06, lag=late)
    t.hold(until=0.7, lag={})                                          # upright and still: the loop section starts here
    for start, turn in ((1.0, 40), (1.9, -40), (2.9, 15), (3.6, 0)):   # left, right, a glance back left, ahead
        t.at(start + 0.12, UPRIGHT | Pose(head=look(turn) + NECK_OUT), ease="out").hold(until=start + 0.7)
    t.at(4.6, REST, lag=late)                                          # drops back down (the way out)
    t.hold(until=4.7, lag={})
    t.write()


def whistle(mob):
    """The alarm whistle, a gesture: one sharp jerk of the head alone, up and back with a small wobble. The game
    starts it over the standing watch (lookout leaves the head unclaimed) or over standing on all fours."""
    anim = mob.animation("whistle", 0.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.05, REST)
    t.at(0.15, JERK, ease="out")
    t.at(0.4, REST, ease="settle", amount=0.1)
    t.hold(until=0.5)
    t.write()
