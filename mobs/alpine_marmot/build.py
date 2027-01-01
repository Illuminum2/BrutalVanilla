"""The marmot (the main model).

Size: card 0.6 x 0.3 x 0.3 blocks -> about 10 long, 5 high, 5 wide texels. Kept a little
larger (nose to rump 10, 6 high, 6 wide) so the head and legs read at vanilla scale; the tail
comes on top of the length.

The small-mammal build, shared by marmot, skunk, otter, platypus, armadillo, badger, beaver and capybara:
one body box, one head box with a snout box, ears a texel deep, four straight legs of one box, all alike
(2x2, or 3x3 under the long heavy badger and capybara), their sides flush with the body's; no slabs on the back,
no toes. What makes the species is its proportions, its tail and its paint.

Part list (texels, w x h x l):
  body              torso 6x5x7
    head            skull 4x3x4, two texels of it inside the torso; its top a texel above the back
      muzzle        2x2x1, blunt
      ear_right/left  1x1x1 each on the skull's back top corners: small, low
    front_leg_right/left, hind_leg_right/left  2x3x2 each, flush with the torso's sides, 1 texel showing
    tail            2x2x3, off the torso's back, drooping 15 degrees
    coat_autumn_belly     8x5x7, the autumn coat's body: a texel wider on each side (only that coat)
  10 boxes, and the autumn belly.

Coats: pale and dark are textures only; autumn is the main coat's colours with the wider belly.

Proportions against the body length 7: head 0.43 out of the body and 0.67 of its width; legs 0.14 showing:
a belly near the ground. Next to the beaver (body 8x6x8) it reads smaller and lighter.

Signature features: the heavy body; the small flat head with a blunt muzzle, eyes set high and small ears;
the short bushy tail.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front):
  E . . E   y 6    eyes on the skull's sides, the front column, wrapping a texel onto the front
  . M M .   y 5    muzzle 2 wide, centred, rows y 4..5, 1 long
  . M M .   y 4
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
MARMOT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run (behaviour.md, Gait): a half-bound. Both hind feet land together and push off, a moment in the air, then
# the fore feet land one after the other. It begins with the left hind foot landing, like the walk. The short stance
# is what makes the stride long on such short legs.
RUN_DUTY, RUN_SWING = 0.18, 30
MARMOT_BOUND = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.0, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.35   # seconds a bound: the stride over the plan's 3.4 blocks/s (#253)

# Poses (offsets from rest). On the head, which reaches forward from its pivot, -x tips the muzzle down.
REAR, FACE = 80, -70     # the body's tilt on watch, and the head against it: the face forward, the nose a little raised
NECK_OUT = pos(0, -0.8, -1)  # reared, the head is drawn out of the body along its length, so the skull does not sink into the torso (note 7)
HIP = (0, 3, 2)           # the hind legs' pivots: it sits back about them, the feet staying put
UPRIGHT = Pose(
    body=rot(REAR, about=HIP) + pos(0, -0.6, 0.7),
    head=rot(FACE) + NECK_OUT,
    front_leg_right=rot(-68) + pos(-0.3, -2.2, 0.3), front_leg_left=rot(-68) + pos(0.3, -2.2, 0.3),   # forepaws hanging at the chest
    hind_leg_right=rot(-REAR), hind_leg_left=rot(-REAR),      # the feet flat on the ground
    tail=rot(-95) + pos(0, 1, -1.3),                 # back along the ground behind, a prop; lifted out of it
)
NIBBLE = Pose(head=rot(-40) + pos(0, -1.4, -0.6))    # the muzzle in the grass, ahead of the forefeet
JERK = Pose(head=rot(8))                         # the whistle: the head thrown up 8 degrees, on top of whatever pose it is in
# Sleep: flat on the belly with the legs drawn up under it, the head laid down in front, turned a little to the left, the
# tail round to the same side.
_IN = {"front_leg_right": -0.4, "front_leg_left": 0.4, "hind_leg_right": -0.4, "hind_leg_left": 0.4}   # clear of the body's sides
_TUCKED = {leg: pos(x, 1.4, 0.4 if "front" in leg else 0) for leg, x in _IN.items()}
SETTLE = Pose(head=rot(-12))                                  # a look at the spot
DOWN = Pose(body=pos(0, -1, 0), head=rot(-8), **_TUCKED)       # on the belly, the legs under it
CURLED = DOWN | Pose(head=rot(0, 30, 0) + pos(-0.5, -3, 0), tail=rot(-10, -50, 0))   # the chin on the ground
WAKING = DOWN | Pose(head=rot(4, 20, 0) + pos(-0.3, -1, 0), tail=rot(-10, -40, 0))   # the head lifts, still turned: getting up starts here
POSES = {"upright": UPRIGHT, "nibble": NIBBLE, "jerk": JERK, "down": DOWN, "curled": CURLED, "waking": WAKING}
LEGS = tuple(_TUCKED)
HIND = ("hind_leg_right", "hind_leg_left")


COATS = (None, "pale", "dark", "autumn")


def build(form=None):
    mob = Model("alpine_marmot")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    torso = body.add(Box("torso", (6, 5, 7))).at((-3, 1, -3))

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, inside the torso's front
    head.add(Box("skull", (4, 3, 4))).at((-2, 4, -5))
    head.add(Box("muzzle", (2, 2, 1))).at((-1, 4, -6))
    ear = head.add(Part("ear_right", pivot=(2, 7, -3)))
    ear.add(Box("ear_right", (1, 1, 1))).at((1, 7, -4))
    head.add(mirror(ear))

    for name, z in (("front_leg", -2), ("hind_leg", 1)):       # pivots high in the body: a long reach on short legs
        leg = Part(f"{name}_right", pivot=(2, 3, z + 1))
        leg.add(Box(f"{name}_right", (2, 3, 2))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    # The autumn coat's belly, fattened up before hibernation: a texel wider on each side, shown only with that coat.
    belly = body.add(Part("coat_autumn_belly", pivot=(0, 3, 1)))
    belly.add(Box("belly", (8, 5, 7))).at((-4, 1, -2))

    tail = body.add(Part("tail", rotation=(15, 0, 0)))   # trails low behind, not flat
    tail_box = tail.add(Box("tail", (2, 2, 3))).attach(torso, "back", align=["top"], offset={"bottom": 1})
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
    curve(anim, "head", "rotation", x=wave(1.5, 1.0, -0.1), z=wave(1.5, 1.0, -0.1))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.2))


def run(mob):
    """The dash to the burrow, a low half-bound: both hind feet push off together, the fore feet land one after
    the other. The body rocks once a cycle (nose up as the hind feet push, down onto the fore feet) and is highest
    in the air between; the head is held low and level against the rocking, the tail bobs up behind, late."""
    anim = mob.animation("run", RUN, "loop")
    rock = wave(2.5, RUN, 0.05)
    gait.walk(mob, anim, MARMOT_BOUND, swing=RUN_SWING,
              body=gait.body_motion(pitch=rock, heave=wave(0.3, RUN, -0.125)))
    curve(anim, "head", "rotation", x=-6 + wave(-2.5, RUN, 0.0))
    bob = sorted((time, value[1]) for (part, channel, time), (value, _) in anim.keys.items()
                 if (part, channel) == ("body", "position"))
    curve(anim, "head", "position",                                    # held against the body's bob and rocking
          y=lambda t: -0.7 * (np.interp(t, *zip(*bob)) + 3 * np.sin(np.radians(rock(t)))))
    curve(anim, "tail", "rotation", x=-12 + wave(10, RUN, -0.3))


def breathe(mob):
    """Breathing while it stands: the round body widens and narrows fast, one breath a second, and rises a third as
    much; head and tail keep their size and place (own_scale's inverse scale and position, written out here so that
    the autumn coat's belly swells with the body, and the legs, whose sides lie in the body's, go with it)."""
    anim = mob.animation("breathe", 1.0, "loop")
    width, height = 1.0175 + wave(0.0175, 1.0), 1.005 + wave(0.005, 1.0)
    curve(anim, "body", "scale", x=width, y=height)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and c.name in ("head", "tail")):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), y=lambda t: 1 / height(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              y=lambda t, d=arm[1]: (1 / height(t) - 1) * d)


def tail_swish(mob):
    """A gesture: the tail flicks to one side and back."""
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", y=between(14, 0, 0.5, fade=0.25))


def graze(mob):
    """Nibbling grass on all fours: the muzzle goes down into the grass (the way in, 0.6 s), chews (the loop
    section, 0.75 to 1.75 s, one slow nod), then the head comes up again. Only the head moves."""
    anim = mob.animation("graze", 2.5, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})   # so the loop section closes
    t.at(0, REST).at(0.6, NIBBLE).hold(until=1.95)
    t.at(2.5, REST, ease="out")
    t.add("head", "rotation", x=between(wave(3, 1.0, -0.25), 0.6, 1.95, fade=0.1))   # chewing, from when the muzzle is down
    t.write()


def sleep(mob):
    """Curls up (the way in): a look at the spot, down onto the belly with the legs drawn under it, then the head
    tucks round to the flank and the tail wraps after it. Asleep (the loop section, 2.0 to 4.0 s): one slow
    breath. The way out in three parts, one after the other: it wakes and lifts the head, gets up (the card's
    hurry stretch, 5.2 to 6.2 s), and shakes its head once."""
    anim = mob.animation("sleep", 7.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.4, SETTLE)
    t.at(0.9, DOWN, ease="in")                                           # drops onto the belly
    t.at(1.6, CURLED, lag={"tail": 0.15})
    t.hold(until=4.2, lag={})                                            # asleep
    t.at(4.8, WAKING, ease="out")                                        # wakes, the head comes up
    t.hold(until=5.2)
    t.at(6.2, REST, lag={"tail": 0.1})                                   # uncurls and stands up
    t.hold(until=7.0, lag={})
    t.add("body", "scale", x=between(0.0125 + wave(0.0125, 2.0, -0.25), 1.7, 4.2))         # slow breathing
    t.add("head", "rotation", z=between(wave(10, 0.4), 6.3, 7.0, fade=0.2))
    t.write()


def look(turn, body=REAR, head=FACE):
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
