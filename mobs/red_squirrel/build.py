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
        coat_winter_tuft_right/left  plane 1x1x0 on the ear's top: the winter coat's long tuft,
                      shown only with that coat
    front_leg_right/left  2x3x2, flush with the torso's sides, 2 texels showing
    hind_leg_right/left   thigh 2x2x2 over a foot 2x1x3 reaching a texel further forward (note 10),
                          flush with the torso's sides at its back
    tail, tail_mid, tail_tip  4x3x3, 4x3x4, 4x3x3 (notes 3 to 7), each a texel inside the one
                    before, bent -70, -25, +45: straight up behind the back, the tip flipping back
  12 boxes (with the two ear planes), and the winter coat's two tufts.

Coats: dark and winter are other ramps (texture.py); winter adds the long ear tufts.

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

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, twitch, wave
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
RUN, RUN_DUTY, RUN_SWING = 0.2, 0.25, 32   # the bound: stride 0.87 blocks in 0.2 s, the plan's 4.3 blocks/s (#253)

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
CLING = Pose(   # flat on the bark, which the game turns under it: the belly a texel lower, the paws out beside it
    body=pos(0, -1, 0),
    head=REST_HEAD,                     # note 9: in line with the body, looking along the trunk
    front_leg_right=rot(0, 0, 15) + pos(0.5, 1.16, 0), front_leg_left=rot(0, 0, -15) + pos(-0.5, 1.16, 0),
    hind_leg_right=rot(0, 0, 15) + pos(0.5, 1.16, 0), hind_leg_left=rot(0, 0, -15) + pos(-0.5, 1.16, 0),
    # straight out behind; notes 20 to 24: the first section turned 8 degrees clockwise seen from the
    # mob's right; tail_mid turned back by as much, so it and tail_tip keep their angle and move back
    # a little with the first section's end
    tail=rot(61), tail_mid=rot(29), tail_tip=rot(-35),
)


def stance(tilt, about, drop=0.0, hind=(0, 0, 0), front=(0, 0, 0), swing=0):
    """The body turned `tilt` degrees about a point and lowered by `drop`, the legs kept on the ground
    under it. hind, front: where the hips stand, moved from rest (x outwards); swing: the front legs forward."""
    c, s = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
    legs = {}
    for name, (y, z), (out, up, back), turn in (("hind_leg", (3, 1), hind, 0), ("front_leg", (3, -2), front, swing)):
        ry, rz = y - about[1], z - about[2]
        dy = y + up - (about[1] + ry * c - rz * s - drop)      # from where the body carries the hip
        dz = z + back - (about[2] + ry * s + rz * c)
        for side, sign in (("right", 1), ("left", -1)):
            legs[f"{name}_{side}"] = rot(turn - tilt) + pos(sign * out, dy * c + dz * s, dz * c - dy * s)
    return Pose(body=rot(tilt, about=about) + pos(0, -drop, 0), **legs)


# Asleep: a low ball, belly on the ground, the nose tucked down to the paws, the tail folded forward
# over back and head as a blanket. The ears lie back under it, the winter tufts too. The tail is fluffed
# a little wider section by section, so its sides do not lie in one plane with the torso's and the head's.
RUMP = (0, 2, 3)          # the torso's lower back edge: it comes down to the ground
FEET = {"hind": (0.8, 0, -0.5), "front": (0.15, 0, 1.0)}      # drawn together under the ball, the hind feet outside
CURLED = stance(8, RUMP, 2, **FEET) | Pose(
    head=rot(-42) + pos(0, -0.42, 1.25) + scale(1.03, 1, 1), ear_right=rot(85), ear_left=rot(85),
    tail=rot(-45) + pos(0, 0.6, -1.2) + scale(1.06, 1, 1), tail_mid=rot(-55) + scale(1.03, 1, 1),
    tail_tip=rot(-60) + scale(1.03, 1, 1),
)
HIND_IN = stance(0, RUMP, hind=FEET["hind"])                     # the hind feet step first, then the front ones
GATHERED = stance(10, RUMP, 0.6, **FEET) | Pose(head=rot(-14))   # the feet already where the ball sits on them
DROWSY = stance(8, RUMP, 2, **FEET) | Pose(head=rot(-6), tail_mid=rot(-15), tail_tip=rot(-10))   # awake, still lying in a ball
STRETCH = stance(-14, (0, 3, 1), front=(0, -0.31, 0), swing=50) | Pose(   # front down, paws far forward, rump up
    head=rot(16), ear_right=rot(15), ear_left=rot(15), tail=rot(-8), tail_mid=rot(10), tail_tip=rot(20),
)
POSES = {"sit": SIT, "eat": EAT, "dig": DIG, "cling": CLING, "curled": CURLED, "gathered": GATHERED,
         "drowsy": DROWSY, "stretch": STRETCH}
TAIL_PARTS = ("tail", "tail_mid", "tail_tip")


def build(form=None):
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
        # the winter coat's long tuft: a texel on the ear's top, shown only with that coat
        tuft = ear.add(Part(f"coat_winter_tuft_{side}", pivot=(ear.pivot[0], 9, -3)))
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
    run(mob)
    climb(mob)
    breathe(mob)
    eat_held(mob)
    bury(mob)
    alert(mob)
    sleep(mob)
    gestures(mob)

    for coat in texture.COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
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


# A loop section's two ends must agree within 0.2 degree and 0.02 texel: fit the keys that closely.
SEAM = {"rotation": 0.1, "position": 0.01}
LATE = {"tail": 0.08, "tail_mid": 0.12, "tail_tip": 0.16}


def breathe(mob):
    """Breathing while it stands: the slim body widens by up to 4 % (0.16 texel), one breath in 0.8 s, fast as a
    small animal breathes; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 1.6, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 0.8))


def gestures(mob):
    """The idle's twitches, now played by the game at random on top of anything that leaves the part free: an ear
    twitches back and out, and the alarm flick runs up the tail in quick waves."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 20, 0.25), z=twitch(0.05, 10 * sign, 0.25))
    anim = mob.animation("tail_swish", 0.9, "once")
    for part, f in flick(0.05).items():
        curve(anim, part, "rotation", x=f + twitch(0.55, -8, 0.3))


def eat_held(mob):
    """Sits up with the food in the paws at the mouth (the way in), quick nibbles with the paws turning it (the loop
    section, 0.75 to 2.75 s: the nibbling fades in before it and out after it), down again (the way out)."""
    anim = mob.animation("eat_held", 3.7, "once")
    t = Timeline(anim, tolerance=SEAM)
    t.at(0, REST).at(0.5, EAT, lag=LATE)
    t.hold(until=3.0, lag={})
    t.at(3.5, REST, lag=LATE)
    t.hold(until=3.7, lag={})
    nibble = lambda f: between(f, 0.55, 2.95)
    t.add("head", "rotation", x=nibble(wave(3, 0.25)))                          # quick bites
    t.add("front_leg_right", "rotation", x=nibble(wave(4, 1.0)), z=nibble(wave(3, 1.0, 0.25)))
    t.add("front_leg_left", "rotation", x=nibble(wave(4, 1.0, 0.5)), z=nibble(wave(3, 1.0, 0.75)))
    t.add("ear_right", "rotation", x=nibble(wave(2, 0.25, -0.1)))
    t.add("ear_left", "rotation", x=nibble(wave(2, 0.25, -0.1)))
    t.add("tail_tip", "rotation", x=nibble(wave(4, 2.0)))
    t.write()


def run(mob):
    """The dash: a full bound, the body stretching and bunching, the tail streaming out behind."""
    anim = mob.animation("run", RUN, "loop")
    d = RUN_DUTY
    bound = {"fore_left": (0.0, d), "fore_right": (0.06, d), "hind_left": (0.5, d), "hind_right": (0.53, d)}
    # little heave, feet lifted higher: with more heave the swinging front feet dip into the ground
    gait.walk(mob, anim, bound, swing=RUN_SWING, lift=1.3, body=gait.body_motion(pitch=3, heave=0.1))
    curve(anim, "head", "rotation", x=wave(-3, RUN / 2, -0.05))
    for i, (part, rest) in enumerate(zip(TAIL_PARTS, (35, 20, -25))):   # back, flatter behind
        curve(anim, part, "rotation", x=lambda t, r=rest, i=i: r + wave(5 + 3 * i, RUN / 2, -0.12 - 0.05 * i)(t))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=-15 + wave(4, RUN / 2, -0.15))


def bury(mob):
    """Leans in (the way in); scrapes with the front paws in turn, pushes the food in with the snout and pats it down
    (the loop section, 0.35 to 2.9 s, from the dig pose back to it, all still at both ends); stands up (the way out)."""
    anim = mob.animation("bury", 3.6, "once")
    t = Timeline(anim, planted=HIND, tolerance=SEAM)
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
    t.add("tail_tip", "rotation", x=between(wave(6, 0.6), 0.4, 2.85))
    t.write()


# The climb's paws hold the bark: a gripping leg slides back along the body (z, towards the tail) as the
# body climbs past it, CLIMB_REACH in CLIMB_DUTY * CLIMB_CYCLE: 56 texels a second, 3.5 blocks, the
# plan's climb (#253).
CLIMB_CYCLE = 0.15      # between six and seven strides a second
CLIMB_DUTY = 0.4        # shorter than half: a longer grip would slide the paws out from under it
CLIMB_REACH = 3.5 * 16 * CLIMB_DUTY * CLIMB_CYCLE


def climb(mob):
    """Up or head first down a trunk, flat as on the ground: the game turns the whole squirrel to the bark. Legs
    gripping in short quick strides, a gripping paw sliding back along the body as the game moves the squirrel on,
    so it holds the bark at the plan's climb; the tail straight out behind. Played by time. The body does not roll:
    that moved the gripping paws on the bark."""
    anim = mob.animation("climb", 1.2, "loop")
    t = Timeline(anim)
    t.at(0, CLING).hold(until=1.2)
    for part, td in (("front_leg_right", 0), ("hind_leg_left", 0.1), ("front_leg_left", 0.5),
                     ("hind_leg_right", 0.6)):
        t.add(part, "rotation", x=lambda x, td=td: 14 * np.sin(np.pi * _climb_reach(x, td)))   # reaches ahead
        t.add(part, "position", y=lambda x, td=td: 0.8 * np.sin(np.pi * _climb_reach(x, td)),   # off the bark
              z=lambda x, td=td: _climb_slide(x, td))
    t.add("tail_tip", "rotation", x=wave(5, 1.2, -0.1))
    t.write()


def _climb_reach(x, td):
    """0 while the paw grips, then 0 to 1 over the reach up."""
    ph = np.mod(np.asarray(x) / CLIMB_CYCLE - td, 1.0)
    return np.clip((ph - CLIMB_DUTY) / (1 - CLIMB_DUTY), 0, 1)


def _climb_slide(x, td):
    """A paw's position along the body: steady back while it grips, eased forward again over the reach."""
    ph = np.mod(np.asarray(x) / CLIMB_CYCLE - td, 1.0)
    back = (1 - np.cos(np.pi * _climb_reach(x, td))) / 2
    return np.where(ph < CLIMB_DUTY, -CLIMB_REACH / 2 + CLIMB_REACH * ph / CLIMB_DUTY,
                    CLIMB_REACH / 2 - CLIMB_REACH * back)


def alert(mob):
    """Sits up on the hind legs and holds still, watching (the loop section, 0.6 to 2.0 s; the game turns the head
    to look); down again, and a stamp of the right front foot. The sit-up and the stamp are the old idle's."""
    anim = mob.animation("alert", 3.0, "once")
    t = Timeline(anim, planted=HIND, tolerance=SEAM)
    t.at(0, REST).at(0.4, SIT, ease="overshoot", amount=0.06, lag=LATE)
    t.hold(until=2.0, lag={})
    t.at(2.4, REST, lag=LATE)
    t.hold(until=3.0, lag={})
    t.add("front_leg_right", "rotation", x=twitch(2.7, -18, 0.25))      # the stamp, swung back
    step(t, ("front_leg_right",), 2.7, 0.25, 0.8)                        # and lifted: no toe through the ground
    t.write()


def step(t, legs, start, length=0.3, height=0.5):
    """A leg lifts its foot while it is set down elsewhere."""
    for leg in legs:
        t.add(leg, "position", y=lambda x: height * np.sin(np.pi * np.clip((x - start) / length, 0, 1)))


FRONT = ("front_leg_right", "front_leg_left")
TAIL_LATE = {"tail": 0.1, "tail_mid": 0.2, "tail_tip": 0.3}
WAKE = 9.0      # sleep: the way out begins


def sleep(mob):
    """One action of three parts, the old fall_asleep, sleep and wake_up in a row.
    The way in, 0 to 2.3 s: gathers its feet under it, sinks onto its belly, tucks the nose to the paws and folds
    the tail over back and head. Asleep (the loop section, 2.7 to 8.7 s, two breaths): slow breathing, the tail
    and head rising and sinking with it, once the tail tip twitches. The way out, unhurried, from 9.0 s: the tail
    unfolds, the head comes up and looks round; it gets up (the card's hurry stretch, 11.4 to 12.55 s); a long
    stretch with the front low, a shake, and the tail flicks."""
    anim = mob.animation("sleep", WAKE + 6.6, "once")
    t = Timeline(anim, tolerance=SEAM)
    t.at(0, REST).at(0.25, HIND_IN).at(0.55, GATHERED)
    t.hold(until=0.75)
    t.at(2.0, CURLED, lag=TAIL_LATE)
    t.hold(until=WAKE + 0.2, lag={})
    step(t, HIND, 0, 0.25)
    step(t, FRONT, 0.25, 0.3)

    asleep = lambda f: between(f, 2.4, WAKE)                  # WAKE is a whole number of each period
    t.add("body", "scale", x=asleep(wave(0.02, 3)), y=asleep(wave(0.012, 3)))
    t.add("tail", "rotation", x=asleep(wave(1.2, 3)))
    t.add("head", "rotation", x=asleep(wave(1, 3)))
    t.add("tail_tip", "rotation", x=twitch(7.2, 7, 0.4))

    w = WAKE
    t.at(w + 1.2, DROWSY, lag={"head": 0.3, "ear_right": 0.3, "ear_left": 0.35})
    t.hold(until=w + 2.3, lag={})
    t.at(w + 3.0, GATHERED, lag={})
    t.at(w + 3.3, HIND_IN).at(w + 3.55, REST)
    t.at(w + 4.2, STRETCH, lag=TAIL_LATE)
    t.hold(until=w + 4.8, lag={})
    t.at(w + 5.3, REST)
    t.hold(until=w + 6.6)
    step(t, FRONT, w + 3.0, 0.3)
    step(t, HIND, w + 3.3, 0.25)
    step(t, FRONT, w + 3.55, 0.65, 0.6)
    step(t, FRONT, w + 4.8, 0.5, 0.6)
    t.add("head", "rotation", y=between(wave(16, 0.9), w + 1.5, w + 2.4))          # looks round as it wakes
    t.add("head", "rotation", z=between(wave(12, 0.2), w + 5.35, w + 5.85))        # the shake, head to tail
    t.add("tail", "rotation", z=between(wave(9, 0.2, 0.3), w + 5.45, w + 5.95))
    for part, f in flick(w + 5.95).items():
        t.add(part, "rotation", x=f)
    t.write()
