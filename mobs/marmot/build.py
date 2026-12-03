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

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
MARMOT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}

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
WHISTLE = UPRIGHT | Pose(head=rot(-52) + NECK_OUT, body=rot(70, about=SEAT), tail=rot(-105) + pos(0, 1, -1.3))   # a sharp jerk forward, tail up
POSES = {"upright": UPRIGHT, "nibble": NIBBLE, "whistle": WHISTLE}
HIND = ("hind_leg_right", "hind_leg_left")


COATS = (None, "pale", "dark", "autumn")


def build(form=None):
    mob = Model("marmot")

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
    idle(mob)
    lookout(mob)
    whistle(mob)

    for coat in COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob


def walk(mob):
    """Short quick steps, the round body swaying over its planted legs; head nods late, tail trails."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, MARMOT_WALK, swing=24, body=gait.body_motion(roll=0.8, sway=0.1, pitch=0.5, heave=0.1))
    curve(anim, "head", "rotation", x=wave(2, 0.5, -0.1), z=wave(2, 1.0, -0.1))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.2), x=wave(3, 0.5, -0.25))


def idle(mob):
    """On all fours: nibbling with quick chews, then the head up to look round; breathing; tail sways."""
    anim = mob.animation("idle", 8.0, "loop")
    t = Timeline(anim)
    t.at(0, REST).at(0.6, NIBBLE).hold(until=3.0)
    t.at(3.5, REST, ease="out")
    t.at(8.0, REST)
    t.add("head", "rotation", x=between(wave(3, 0.25), 0.7, 2.9),                 # chewing
          y=between(wave(18, 4.0, 0.25), 3.6, 7.8) + between(twitch(5.2, -6), 3.6, 7.8))
    t.write()
    own_scale(anim, "body", x=1.015 + wave(0.015, 2), y=1.008 + wave(0.008, 2))
    curve(anim, "tail", "rotation", y=wave(6, 4) + twitch(2.0, 12) + twitch(6.3, -10))


def look(turn, body=80, head=-60):
    """The head's rotation that turns the face `turn` degrees about the world's up axis while the body is reared
    `body` degrees and the head pitched `head` against it. A plain yaw of the head would turn it about the reared
    body's long axis, which tips the head sideways instead of turning it."""
    m = rotation(-body, 0, 0) @ rotation(0, turn, 0) @ rotation(body + head, 0, 0)   # Rz . Ry . Rx
    return rot(math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(-m[2, 0])),
               math.degrees(math.atan2(m[1, 0], m[0, 0])))


def lookout(mob):
    """Rears up on the hind legs, forepaws at the chest; the head turns from side to side in short jerks; back down."""
    anim = mob.animation("lookout", 5.0, "once")
    t = Timeline(anim, planted=HIND)
    late = {"tail": 0.05, "front_leg_right": 0.06, "front_leg_left": 0.06}
    t.at(0, REST).at(0.5, UPRIGHT, ease="overshoot", amount=0.06, lag=late)
    for start, turn in ((1.0, 40), (1.9, -40), (2.9, 15), (3.6, 0)):   # left, right, a glance back left, ahead
        t.at(start + 0.12, UPRIGHT | Pose(head=look(turn) + NECK_OUT), ease="out").hold(until=start + 0.7)
    t.at(4.6, REST, lag=late)
    t.hold(until=5.0, lag={})
    t.write()


def whistle(mob):
    """From upright: a sharp jerk of head and body as it whistles, the tail flicks up, then down and off."""
    anim = mob.animation("whistle", 1.6, "once")
    t = Timeline(anim, planted=HIND)
    t.at(0, UPRIGHT).at(0.25, UPRIGHT)
    t.at(0.35, WHISTLE, ease="out", lag={"tail": 0.05})
    t.at(0.6, UPRIGHT, ease="settle", amount=0.1)
    t.at(1.4, REST, lag={"tail": 0.1})
    t.hold(until=1.6, lag={})
    t.write()
