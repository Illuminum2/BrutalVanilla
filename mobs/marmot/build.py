"""The marmot (the main model).

Size: card 0.6 x 0.3 x 0.3 blocks -> about 10 long, 5 high, 5 wide texels. Kept a little
larger (nose to rump 11, 6 high, 6 wide) so the head and legs read at vanilla scale; the tail
comes on top of the length.

Part list (texels, w x h x l):
  body              chest 6x4x3, rump 6x5x6 (a texel higher: the pear shape, heavy behind),
                    withers 4x1x1 on the chest in front of the rump's top (note 3), nape 2x1x1 in front
                    of it, inside the skull at rest (note 6)
    head            skull 4x3x3, muzzle 2x2x1, ears 1x1x1 on the skull's top corners
    front_leg_right/left  2x2x2 each, flush with the chest's sides, 1 texel showing
    hind_leg_right/left   2x3x2 each, flush with the rump's sides, 1 in from its back, 1 texel showing
    tail            2x2x3, low off the rump's back, drooping 15 degrees
  13 boxes.

Variants (after the animation stage): pale and dark are texture only; autumn_fat makes the
rump a texel wider on each side (8 wide) in a box of its own outside the rig's parts.

Proportion sheet (against the body length 8 = chest 3 + rump 6 - 1 overlap):
  head 4 long (skull 3 + muzzle 1) = 0.5 of the body; vanilla pig 8/16 = 0.5, fox 6/11 = 0.55
  head 4 wide of the body's 6 = 0.67 (cow 8/12 = 0.67): a small flat head
  legs 2 and 3 high, 1 texel showing below the belly = 0.13 of the body: a belly near the ground
  rump top 6, chest top 5, skull top 7 (ears to 8): the head held a texel above the back (note 4)

Signature features: the round pear-shaped body, heavy behind; the small flat head with a
blunt muzzle and eyes set high; the short bushy tail.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front):
  E . . E   y 6    eyes at x -2 and +1 (columns 0 and 3), high and wide-set
  . M M .   y 5    muzzle 2 wide, centred, rows y 4..5, 1 long
  . M M .   y 4
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
MARMOT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}

# Poses (offsets from rest). On the head, which reaches forward from its pivot, -x tips the muzzle down.
SEAT = (0, 1, 4)          # under the rump, a texel in from its back: it sits back on its haunches about here
UPRIGHT = Pose(
    body=rot(80, about=SEAT),
    head=rot(-60),                                   # the face up again, the nose a little raised
    front_leg_right=rot(-20), front_leg_left=rot(-20),   # forepaws held in at the chest
    tail=rot(-95) + pos(0, 1, -1.3),                 # back along the ground behind, a prop; lifted out of it
)
NIBBLE = Pose(head=rot(-26))                     # muzzle in the grass
WHISTLE = UPRIGHT | Pose(head=rot(-52), body=rot(70, about=SEAT), tail=rot(-105) + pos(0, 1, -1.3))   # a sharp jerk forward, tail up
POSES = {"upright": UPRIGHT, "nibble": NIBBLE, "whistle": WHISTLE}
HIND = ("hind_leg_right", "hind_leg_left")


def build(variant=None):
    mob = Model("marmot")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    chest = body.add(Box("chest", (6, 4, 3))).at((-3, 1, -3))
    rump = body.add(Box("rump", (6, 5, 6))).at((-3, 1, -1))
    withers = body.add(Box("withers", (4, 1, 1))).attach(rump, "front", align=["top"])   # note 3: softens the step up to the rump
    body.add(Box("nape", (2, 1, 1))).attach(withers, "front", align=["top"])   # note 6: inside the head at rest, fills the neck when it rears

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 4, -5))   # note 4: a texel higher
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("ear_right", (1, 1, 1))).attach(skull, "top", align=["right", "back"])
    head.add(Box("ear_left", (1, 1, 1))).attach(skull, "top", align=["left", "back"])

    for name, hip, size, z in (("front_leg", chest, (2, 2, 2), -3), ("hind_leg", rump, (2, 3, 2), 2)):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", size)).at((1, 0, z))
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    if variant == "autumn_fat":   # a texel wider on each side, in a part of its own: the rig's boxes stay
        fat = body.add(Part("fat", pivot=(0, 3, 1)))
        fat.add(Box("fat", (8, 4, 5))).at((-4, 1, -1))

    tail = body.add(Part("tail", rotation=(15, 0, 0)))   # trails low behind, not flat
    tail_box = tail.add(Box("tail", (2, 2, 3))).attach(rump, "back", align=["bottom"], offset={"top": 1})
    tail.pivot = tail_box.point("front", "top")

    walk(mob)
    idle(mob)
    lookout(mob)
    whistle(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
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


def lookout(mob):
    """Rears up on the hind legs, forepaws at the chest; the head turns in short jerks; back down."""
    anim = mob.animation("lookout", 5.0, "once")
    t = Timeline(anim, planted=HIND)
    late = {"tail": 0.05, "front_leg_right": 0.06, "front_leg_left": 0.06}
    t.at(0, REST).at(0.5, UPRIGHT, ease="overshoot", amount=0.06, lag=late)
    for start, turn in ((1.0, 30), (1.9, -28), (2.9, 10), (3.6, 0)):
        t.at(start + 0.12, UPRIGHT | Pose(head=rot(-60, turn, 0)), ease="out").hold(until=start + 0.7)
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
