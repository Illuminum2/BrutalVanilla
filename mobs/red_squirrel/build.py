"""The red squirrel (the main model).

Size: card 0.5 x 0.35 x 0.25 blocks -> about 8 long, 5.6 high, 4 wide texels. Nose to rump 9
(head 4 overhanging the body 6, 1 overlap), 4 wide, 6 across the haunches; the head's top at 7 and the ears to 9
stand above the card's height so the head and tufts read at vanilla scale, as the rabbit's do.
The tail, standing up behind, comes on top of the height.

Built like the other small mammals (alpine_marmot/build.py): one body box, one head box with a snout box, ears
a texel deep, four straight legs of one box flush with the body's sides; only the hind legs have a flat foot box.

Part list (texels, w x h x l):
  body              torso 4x3x6 (slim, belly 2 above the ground)
    head            skull 4x3x3 (a texel inside the torso's front); muzzle 2x2x1
      ear_right/left  1x2x1 on the skull's top corners, a texel in from its back; the tuft is painted on its top texel
        coat_winter_tuft_right/left  1x1x1 on the ear's top: the winter coat's long tuft, shown only with that coat
    front_leg_right/left  1x3x2, 1 texel in the torso
    hind_leg_right/left   1x2x2 over a foot 1x1x3 lying flat on the ground and reaching a texel forward of it
    tail, tail_mid, tail_tip  4x3x3, 4x3x4, 4x3x3, rooted a texel inside the rump, each inside the one before, bent
                    -70, -20, +20: up behind the back in a soft S, one thickness all along
  14 boxes, and the winter coat's two tufts.

Coats: dark and winter are other ramps (texture.py); winter adds the long ear tufts.

Proportion sheet (against the body length 6):
  head 4 long (skull 3 + muzzle 1) = 0.67 of the body; vanilla fox 6/11 = 0.55, rabbit 5/10 = 0.5;
    a squirrel's head is large and round for its body
  head 4 wide of the body's 4 = 1.0 (fox 8/6 > 1): the head as wide as the slim body
  legs 3 high, 2 texels showing below the belly = 0.33 of the body: crouched, short-looking legs
  tail 3+3+2 = 8 along its curve, nearly nose to rump; 4 wide, as the body: the signature

Signature features: the big bushy tail standing up behind in an S; the tufted ears; the round
head with large dark eyes held high.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front, N nose):
  . . . .   y 6    the forehead
  E N N E   y 5    eyes at x -2 and +1 (columns 0 and 3), wrapping round to the skull's sides; the nose
  . M M .   y 4
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The tail's sections from the rump out: name, length, bend from the one before (degrees, -x lifts the far end). All 4
# wide and 3 thick, each overlapping the one before by a texel: up behind the back, the tip leaning back (note 7).
TAIL = (("tail", 3, -70), ("tail_mid", 4, -20), ("tail_tip", 3, 20))

# The walk (behaviour.md, Gait): a half-bound. The front feet land just apart, the hind feet
# together half a cycle later, each foot down a little under half the cycle.
HOP = {"fore_left": (0.0, 0.45), "fore_right": (0.08, 0.45), "hind_left": (0.55, 0.40), "hind_right": (0.55, 0.40)}
SWING = 20
RUN, RUN_DUTY, RUN_SWING = 0.3, 0.2, 40   # the bound: stride 1.41 blocks, 3 bounds a second at the plan's 4.3 blocks/s (#253)

def stance(tilt, about, drop=0.0, hind=(0, 0, 0), front=(0, 0, 0), swing=0, splay=0, twist=0):
    """The body turned `tilt` degrees about a point and lowered by `drop`, the legs kept on the ground
    under it. hind, front: where the hips stand, moved from rest (x outwards); swing: the front legs forward;
    splay: all feet apart; twist: the front toes turned out."""
    c, s = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
    legs = {}
    for name, (y, z), (out, up, back), turn, yaw in (("hind_leg", (3, 1), hind, 0, 0), ("front_leg", (3, -2), front, swing, twist)):
        ry, rz = y - about[1], z - about[2]
        dy = y + up - (about[1] + ry * c - rz * s - drop)      # from where the body carries the hip
        dz = z + back - (about[2] + ry * s + rz * c)
        for side, sign in (("right", 1), ("left", -1)):
            legs[f"{name}_{side}"] = rot(turn - tilt, sign * yaw, sign * splay) + pos(sign * out, dy * c + dz * s, dz * c - dy * s)
    return Pose(body=rot(tilt, about=about) + pos(0, -drop, 0), **legs)


# Poses (offsets from rest). The body sits back about the hind feet; on the head, which reaches
# forward from its pivot, -x tips the muzzle down, +x up. The tail is turned back by most of the
# body's tilt so it keeps standing up behind. On a leg, +x swings the foot forward (towards the head),
# +z on a right leg (-z on a left one) splays it outwards.
SEAT = (0, 3, 1)          # the hind hips: the body rears about them, the legs stay flat (note 11)
HIND = ("hind_leg_right", "hind_leg_left")
SIT = Pose(
    body=rot(55, about=SEAT),
    head=rot(-45),
    front_leg_right=rot(-20), front_leg_left=rot(-20),   # paws hanging at the chest
    hind_leg_right=rot(-55), hind_leg_left=rot(-55),     # the long feet flat on the ground (notes 11, 12)
    tail=rot(-35), tail_mid=rot(-20),                    # out behind low, then up
)
EAT = SIT | Pose(
    head=rot(-50),
    front_leg_right=rot(27, 0, -8), front_leg_left=rot(27, 0, 8),     # paws up under the mouth
)
# Digging: the front down on its paws, spread a little and twisted toes-out (notes 14, 15, 17); PUSH: lower still, the
# nose at the ground in front of the paws.
DIG_TAIL = dict(tail=rot(8), tail_mid=rot(-6))
DIG = stance(-13, SEAT, front=(0.2, 0.16, 0), hind=(0.2, 0, 0), swing=12, splay=4, twist=12) | Pose(head=rot(-26), **DIG_TAIL)
PUSH = stance(-19, SEAT, front=(0.2, 0.1, 0), hind=(0.2, 0, 0), swing=-8, splay=4, twist=12) | Pose(head=rot(-28), **DIG_TAIL)
CLING = Pose(   # flat on the bark, which the game turns under it: the belly a texel lower, the legs drawn up as much
    body=pos(0, -1, 0),
    front_leg_right=pos(0, 1, 0), front_leg_left=pos(0, 1, 0), hind_leg_right=pos(0, 1, 0), hind_leg_left=pos(0, 1, 0),
    tail=rot(61), tail_mid=rot(24), tail_tip=rot(-12),   # straight out behind (notes 20 to 24)
)


# Asleep: flat on the belly like the other small mammals, the legs drawn up wholly inside the body, the chin on the
# ground, and the tail folded forward over the back as a blanket.
CURLED = Pose(
    body=pos(0, -2, 0), head=pos(0, -2, 0), ear_right=rot(80) + pos(-0.3, 0, 0), ear_left=rot(80) + pos(0.3, 0, 0),   # under the tail
    front_leg_right=pos(-0.4, 2.2, 0.4), front_leg_left=pos(0.4, 2.2, 0.4),
    hind_leg_right=pos(-0.4, 2.2, -0.4), hind_leg_left=pos(0.4, 2.2, -0.4),
    tail=rot(-25) + pos(0, 0.2, -0.4), tail_mid=rot(-68), tail_tip=rot(-17),
)
REST_EAR = rot(0) + pos(0, 0, 0)
DROWSY = CURLED | Pose(head=pos(0, -1.2, 0) + rot(8), ear_right=REST_EAR, ear_left=REST_EAR,      # awake, still lying
                       tail=rot(-10), tail_mid=rot(-10), tail_tip=rot(-10))
STRETCH = stance(-14, (0, 3, 1), front=(0, -0.31, 0), swing=50) | Pose(   # front down, paws far forward, rump up
    head=rot(16), ear_right=rot(15), ear_left=rot(15), tail=rot(-8), tail_mid=rot(10), tail_tip=rot(20),
)
POSES = {"sit": SIT, "eat": EAT, "dig": DIG, "cling": CLING, "curled": CURLED,
         "drowsy": DROWSY, "stretch": STRETCH}
TAIL_PARTS = ("tail", "tail_mid", "tail_tip")


def build(form=None):
    mob = Model("red_squirrel")

    body = mob.add(Part("body", pivot=(0, 3, 1)))
    torso = body.add(Box("torso", (4, 3, 6))).at((-2, 2, -3))

    head = body.add(Part("head", pivot=(0, 5, -2)))   # the neck, at the torso's front top
    head.add(Box("skull", (4, 3, 3))).at((-2, 4, -5))
    head.add(Box("muzzle", (2, 2, 1))).at((-1, 4, -6))
    for side in ("right", "left"):
        x = 1 if side == "right" else -2
        inner = x + (0 if side == "right" else 1)
        ear = head.add(Part(f"ear_{side}", pivot=(inner, 7, -3)))      # its inner bottom edge
        ear.add(Box(f"ear_{side}", (1, 2, 1))).at((x, 7, -4))
        # the winter coat's long tuft: a texel on the ear's top, shown only with that coat
        tuft = ear.add(Part(f"coat_winter_tuft_{side}", pivot=(inner, 9, -3)))
        tuft.add(Box(f"tuft_{side}", (1, 1, 1))).at((x, 9, -4))

    for name, size, x, z in (("front_leg", (1, 3, 2), 1, -3), ("hind_leg", (1, 2, 2), 1, 1)):
        leg = Part(f"{name}_right")
        leg.add(Box(f"{name}_right", size)).at((x, 3 - size[1], z))
        if name == "hind_leg":   # note 10: the thigh's front-low texel gone, the long foot reaching forward
            leg.add(Box("hind_foot_right", (1, 1, 3))).at((x, 0, 0))
        leg.pivot = (x + size[0] // 2, 3, 1 if name == "hind_leg" else z + 1)
        body.add(leg)
        body.add(mirror(leg))

    parent, z = body, 2          # rooted a texel inside the rump: no corner hangs out behind it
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
    rock = wave(2.5, 0.6, 0.5)          # once a hop, the nose lowest on the fore feet
    result = gait.walk(mob, anim, HOP, swing=SWING, body=gait.body_motion(pitch=rock, heave=wave(0.25, 0.6, 0.375)))
    curve(anim, "head", "rotation", x=lambda t: -0.8 * rock(t))        # steadies against the pitch
    for i, part in enumerate(TAIL_PARTS):                              # each section later and larger
        curve(anim, part, "rotation", x=wave(2 + 1.5 * i, 0.6, -0.1 - 0.08 * i))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=wave(3, 0.6, -0.15))
    return result


def flick(start):
    """The alarm flick: each tail section jerks up a little after the one below, then settles."""
    return {part: twitch(start + 0.05 * i, -14 - 3 * i, 0.4) for i, part in enumerate(TAIL_PARTS)}


# A loop section's two ends must agree within 0.2 degree and 0.02 texel: fit the keys that closely.
SEAM = {"rotation": 0.1, "position": 0.01}
LATE = {"tail": 0.08, "tail_mid": 0.12, "tail_tip": 0.16}


def breathe(mob):
    """Breathing while it stands: the slim body widens by up to 4 % (0.16 texel), one breath a second; head, legs
    and tail keep their size and place."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 1.0))


def gestures(mob):
    """Played by the game at random on top of anything that leaves the part free: an ear flicks back once, and the
    alarm flick runs up the tail once."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 20, 0.3), z=twitch(0.05, 10 * sign, 0.3))
    anim = mob.animation("tail_swish", 0.6, "once")
    for part, f in flick(0.05).items():
        curve(anim, part, "rotation", x=f)


def eat_held(mob):
    """Sits up with the food in the paws at the mouth (the way in), one bite as the paws turn it (the loop section),
    down again (the way out)."""
    anim = mob.animation("eat_held", 2.4, "once")
    t = Timeline(anim, tolerance=SEAM)
    t.at(0, REST).at(0.5, EAT, lag=LATE)
    t.hold(until=0.7, lag={}).hold(until=1.7, lag={})
    t.at(2.2, REST, lag=LATE)
    t.hold(until=2.4, lag={})
    bite = lambda f: between(f, 0.7, 1.7, fade=0.01)
    t.add("head", "rotation", x=bite(wave(4, 1.0, -0.7)))
    for leg in FRONT:
        t.add(leg, "rotation", x=bite(wave(4, 1.0, -0.7)))
    t.write()


def one_swing(anim, leg, down, duty):
    """In the air a leg goes from its last angle on the ground to its first in one smooth swing. The gait tool's own
    recovery meets the ground at the ground's speed and swings on past both ends: twice to and fro, in so short a step."""
    length = anim.length
    keys = {time: np.array(value) for (part, channel, time), (value, _) in anim.keys.items()
            if (part, channel) == (leg, "rotation")}
    angle = lambda s: np.array([np.interp(s % length, sorted(keys), [keys[at][i] for at in sorted(keys)]) for i in range(3)])
    lift, land = (down + duty) * length, (down + 1) * length
    first, last = angle(lift), angle(land)
    in_air = lambda s: first + (last - first) * (1 - np.cos(np.pi * (s - lift) / (land - lift))) / 2
    for at in keys:
        if 0 < at < length and (at - lift) % length < land - lift:
            del anim.keys[(leg, "rotation", at)]
    swing = {float(s % length): in_air(s) for s in np.linspace(lift, land, 9)}
    if lift < length < land:
        swing |= {0.0: in_air(length), length: in_air(length)}
    for at, value in swing.items():
        at = next((known for known in keys if abs(known - at) < 1e-3), at)
        anim.keys.pop((leg, "rotation", at), None)
        anim.key(leg, "rotation", at, tuple(float(v) for v in value))


def calm_body(anim, legs, clear=None):
    """The body rises and sinks in one smooth wave a cycle, in place of the small steps the footfalls cut into its bob;
    the legs take up the difference, so the feet stay where they are. clear: texels a foot lifts more just after the
    push-off, {leg: (lift-off, texels)}."""
    keys = {part: {time: np.array(value) for (name, channel, time), (value, _) in anim.keys.items()
                   if (name, channel) == (part, "position")} for part in ("body", *legs)}
    at = lambda part, s: np.array([np.interp(s, sorted(keys[part]), [keys[part][k][i] for k in sorted(keys[part])]) for i in range(3)])
    phase = np.linspace(0, 2 * np.pi, 64, endpoint=False)
    bob = np.array([at("body", p / 2 / np.pi * anim.length)[1] for p in phase])
    mean, c, s = bob.mean(), 2 * (bob * np.cos(phase)).mean(), 2 * (bob * np.sin(phase)).mean()
    smooth = lambda t: mean + c * np.cos(2 * np.pi * t / anim.length) + s * np.sin(2 * np.pi * t / anim.length)
    for part in keys:
        for time in keys[part]:
            del anim.keys[(part, "position", time)]
    for time in np.linspace(0, anim.length, 13):
        x, _, z = at("body", time)
        anim.key("body", "position", float(time), (float(x), float(smooth(time)), float(z)))
    for leg in legs:
        lift_off, texels = (clear or {}).get(leg, (0, 0))
        for time in sorted(set(keys[leg]) | set(keys["body"])):
            x, y, z = at(leg, time)
            air = ((time - lift_off) % anim.length) / anim.length
            y += at("body", time)[1] - smooth(time) + texels * np.sin(np.pi * np.clip(air / 0.4, 0, 1))
            anim.key(leg, "position", time, (float(x), float(y), float(z)))


def run(mob):
    """The dash: long bounds with a flight, the hind pair pushing off, then the fore feet; the body rocks once a bound,
    the head glides level against it, the tail streams out behind and follows late."""
    anim = mob.animation("run", RUN, "loop")
    d = RUN_DUTY
    bound = {"hind_left": (0.0, d), "hind_right": (0.03, d), "fore_left": (0.45, d), "fore_right": (0.52, d)}
    rock = wave(3, RUN, 0.05)
    gait.walk(mob, anim, bound, swing=RUN_SWING, lift=1.2, body=gait.body_motion(pitch=rock, heave=wave(0.3, RUN, -0.125)))
    for role, (down, duty) in bound.items():
        one_swing(anim, gait.roles(mob)[role], down, duty)
    calm_body(anim, HIND + FRONT, clear={leg: (d * RUN, 0.6) for leg in HIND})
    curve(anim, "head", "rotation", x=lambda t: -0.8 * rock(t))
    for i, (part, rest) in enumerate(zip(TAIL_PARTS, (35, 15, -5))):   # back, flatter behind
        curve(anim, part, "rotation", x=lambda t, r=rest, i=i: r + wave(3 + i, RUN, -0.15 - 0.08 * i)(t))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=15 + wave(3, RUN, -0.15))


def bury(mob):
    """Leans in (the way in); one scrape of each front paw, the snout pushes the food in and the paws pat it down once
    (the loop section, from the dig pose back to it, all still at both ends); stands up (the way out)."""
    anim = mob.animation("bury", 2.8, "once")
    t = Timeline(anim, planted=HIND, tolerance=SEAM)
    t.at(0, REST).at(0.35, DIG)
    t.hold(until=1.1)
    t.at(1.4, PUSH, ease="out")   # the snout pushes in
    t.at(1.7, DIG)
    t.hold(until=2.1)
    t.at(2.6, REST, lag=LATE)
    t.hold(until=2.8, lag={})
    for leg, start in (("front_leg_right", 0.4), ("front_leg_left", 0.7)):
        t.add(leg, "rotation", x=twitch(start, 30, 0.35))
    for leg in FRONT:
        t.add(leg, "rotation", x=twitch(1.72, 16, 0.3))   # the pat
    t.write()


# The climb is a bound, the fore paws together and then the hind ones. The paws hold the bark: a gripping leg slides
# back along the body (z, towards the tail) as the body climbs past it, CLIMB_REACH in CLIMB_DUTY * CLIMB_CYCLE:
# 56 texels a second, 3.5 blocks, the plan's climb (#253).
CLIMB_CYCLE = 0.3
CLIMB_DUTY = 0.2        # short: a longer grip would slide the paws out from under it
CLIMB_REACH = 3.5 * 16 * CLIMB_DUTY * CLIMB_CYCLE


def climb(mob):
    """Up or head first down a trunk, flat as on the ground: the game turns the whole squirrel to the bark. One bound:
    the fore paws grip, then the hind ones, a gripping paw sliding back along the body as the game moves the squirrel
    on; the tail straight out behind. Played by time. The body does not roll or rock: that moved the gripping paws."""
    anim = mob.animation("climb", CLIMB_CYCLE, "loop")
    t = Timeline(anim)
    t.at(0, CLING).hold(until=CLIMB_CYCLE)
    for part, td in (("front_leg_right", 0), ("front_leg_left", 0), ("hind_leg_right", 0.5), ("hind_leg_left", 0.5)):
        t.add(part, "rotation", x=lambda x, td=td: 14 * _climb_lift(x, td))   # reaches ahead
        t.add(part, "position", y=lambda x, td=td: 0.8 * _climb_lift(x, td),   # off the bark
              z=lambda x, td=td: _climb_slide(x, td))
    t.add("tail_tip", "rotation", x=wave(3, CLIMB_CYCLE, -0.1))
    t.write()


def _climb_reach(x, td):
    """0 while the paw grips, then 0 to 1 over the reach up."""
    ph = np.mod(np.asarray(x) / CLIMB_CYCLE - td, 1.0)
    return np.clip((ph - CLIMB_DUTY) / (1 - CLIMB_DUTY), 0, 1)


def _climb_lift(x, td):
    """How far a paw is off the bark, 0 to 1: it skims the bark at both ends of the reach, so that one pair always
    touches it while the other changes over."""
    u = np.clip((_climb_reach(x, td) - 0.15) / 0.7, 0, 1)
    return (1 - np.cos(2 * np.pi * u)) / 2


def _climb_slide(x, td):
    """A paw's position along the body: steady back while it grips, eased forward again over the reach."""
    ph = np.mod(np.asarray(x) / CLIMB_CYCLE - td, 1.0)
    back = (1 - np.cos(np.pi * _climb_reach(x, td))) / 2
    return np.where(ph < CLIMB_DUTY, -CLIMB_REACH / 2 + CLIMB_REACH * ph / CLIMB_DUTY,
                    CLIMB_REACH / 2 - CLIMB_REACH * back)


def alert(mob):
    """Sits up on the hind legs and holds still, watching (the loop section; the game turns the head to look); down
    again. The sit-up is the old idle's."""
    anim = mob.animation("alert", 2.6, "once")
    t = Timeline(anim, planted=HIND, tolerance=SEAM)
    t.at(0, REST).at(0.4, SIT, ease="overshoot", amount=0.06, lag=LATE)
    t.hold(until=2.0, lag={})
    t.at(2.4, REST, lag=LATE)
    t.hold(until=2.6, lag={})
    t.write()


FRONT = ("front_leg_right", "front_leg_left")
TAIL_LATE = {"tail": 0.1, "tail_mid": 0.2, "tail_tip": 0.3}


def sleep(mob):
    """Sinks flat onto its belly, chin to the ground, and folds the tail over its back (the way in). Asleep (the loop
    section): one slow breath, the tail rising and sinking with it. The way out: the tail unfolds and the head comes
    up; it gets up (the card's hurry stretch), stretches with the front low and shakes its head once."""
    anim = mob.animation("sleep", 8.2, "once")
    t = Timeline(anim, tolerance=SEAM | {"scale": 0.0005})
    t.at(0, REST).at(1.2, CURLED, lag=TAIL_LATE)
    t.hold(until=1.8, lag={}).hold(until=3.8, lag={})                     # asleep: keys on the loop's ends
    t.at(4.7, DROWSY, lag={"head": 0.1, "ear_right": 0.15, "ear_left": 0.15})
    t.hold(until=5.2, lag={})
    t.at(5.9, REST)
    t.at(6.5, STRETCH, lag=TAIL_LATE)
    t.hold(until=7.0, lag={})
    t.at(7.4, REST, lag={})
    t.hold(until=8.2)
    asleep = lambda amount: between(amount - wave(amount, 2.0, 0.25 - 0.9), 1.8, 3.8, fade=0.01)
    t.add("body", "scale", x=asleep(0.015))
    t.add("tail", "rotation", x=asleep(-1.0))
    t.add("head", "rotation", z=between(wave(12, 0.5, -7.5 / 0.5), 7.5, 8.0, fade=0.15))
    t.write()
