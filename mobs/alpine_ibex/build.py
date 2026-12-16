"""The Alpine ibex (the main model: the male).

Size: card 1.4 x 1.0 x 0.5 blocks -> about 22 long, 16 high at the back, 8 wide texels.
The head and the horns stand above the back.

Part list (texels, w x h x l):
  body              chest 8x10x8, rump 8x8x6
    neck            base 6x6x6 (thick, as the male's), throat 4x4x5 above it
      head          skull 6x6x5, muzzle 4x3x3
        jaw         4x1x3 under the muzzle, for chewing
          beard     plane 0x3x2 hanging under the jaw
        horn_right/left  5 boxes each in steps: 2x4x3, 2x3x3, 2x2x4, 2x2x3, tip 1x2x2
        ear_right/left   3x2x1 each, sideways under the horns
    front_leg_right/left  3x9x3 each
    hind_leg_right/left   3x9x3 each
    tail            2x3x1
  25 boxes, 10 of them the horns, the signature feature.

Proportion sheet (against the body length 14 = chest 8 + rump 6):
  head 8 long (skull + muzzle) = 0.57; vanilla heads are large against the body
  leg 7 visible under the chest, 8 under the rump = 0.5 to 0.57; cow 12/18 = 0.67: sturdier
  chest top 17, rump top 16: a low shoulder; skull y 18..24: the head carried above the back
  horns: top y 31, back end z 1, the middle of the body (z -6..8)

Signature features: the two long stepped horns, the thick neck, the short sturdy legs.

Face (front of the skull, 6 wide x 6 high, top row first; H horn base behind, E eye, M muzzle, J jaw):
  H H . . H H   y 23   horn bases at x 1..3 and -3..-1
  . . . . . .   y 22
  E M M M M E   y 21   eyes at x 2 and -3 (columns 5 and 0); muzzle 4 wide, y 19..21, 3 long
  . M M M M .   y 20
  . M M M M .   y 19   nostrils on the muzzle's front at y 20
  . J J J J .   y 18
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}

# A gallop: the hind feet land one after the other, then the front feet (behaviour.md, Gait).
RUN_DUTY, RUN_SWING = 0.28, 30   # a short duty and a long reach: a longer stride (#253)
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.275   # seconds a gallop stride: near the plan's 7.6 blocks/s (#253)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward. Turning the body about a hip and the legs there back by the same angle keeps those feet put.
HIND_HIPS, FRONT_HIPS = (0, 9, 5), (0, 9, -4)


def legs(front=None, hind=None):
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


CROUCH = Pose(body=pos(0, -2, 0), neck=rot(-10), head=rot(8)) | legs(pos(0, 2, 0), pos(0, 2, 0))
LAUNCH = Pose(body=rot(24, about=HIND_HIPS), neck=rot(-6), head=rot(-12), tail=rot(-20)) | legs(rot(40), rot(-44))
AIR = Pose(body=rot(3, about=(0, 12, 1)), neck=rot(-2), head=rot(0), tail=rot(-30)) | legs(rot(-25), rot(20))
REACH = Pose(body=rot(-14, about=(0, 12, 1)), neck=rot(8), head=rot(6), tail=rot(-25)) | legs(rot(30), rot(-25))
LAND = Pose(body=rot(-12, about=FRONT_HIPS), neck=rot(8), head=rot(4), tail=rot(-10)) | legs(rot(12), rot(-20))
REARED = Pose(body=rot(45, about=HIND_HIPS), neck=rot(-18), head=rot(-18, 0, 10), tail=rot(-15)) | legs(rot(-35), rot(-45))
# The beard hangs straight down while the head points down, so it stays clear of the neck.
STRIKE = Pose(neck=rot(-28), head=rot(-20, 0, 6), beard=rot(40), tail=rot(-10),
              coat_winter_ruff=rot(28), coat_winter_ruff_right=rot(28), coat_winter_ruff_left=rot(28))   # the winter ruff hangs down too
# The beard is pushed up and back where the chin is near the ground, so the old form's longer one
# stays above it too. Head down to the grass: body, neck and head share the bend; all four feet stay put (planted).
GRAZING = Pose(body=rot(-9, about=HIND_HIPS), neck=rot(-78) + pos(0, -1.8, -2.2), head=rot(8),
               beard=rot(-14) + pos(0, 0.8, 0), tail=rot(-5)) | legs(rot(9) + pos(0, 1.45, 0), rot(9))


def folded(front, hind):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    return right | right.mirrored()


# On the belly, the legs folded under the body: forelegs back, hind legs forward. The legs slide
# apart along the body so they do not cross, and a little sideways so no faces are flush.
LYING = Pose(body=pos(0, -6.8, 0), neck=rot(-93), head=rot(76), beard=rot(-78) + pos(0, 1.6, 0), tail=rot(10),
             ear_right=rot(0, 0, -15), ear_left=rot(0, 0, 15)) | folded(
    rot(-90) + pos(-0.5, -1.2, -4.6), rot(90) + pos(0.9, -0.2, 2.6))
# A goat lies down and gets up front end last: kneeling in front, the rump still (or already) high.
KNEEL = Pose(body=rot(-30, about=HIND_HIPS), neck=rot(22), head=rot(6), tail=rot(-10)) | folded(
    rot(-60) + pos(-0.25, -1.26, -4.2), rot(30))
LYING_AWAKE = LYING | Pose(neck=rot(-6), head=rot(0), beard=rot(0))
STRETCH = Pose(body=rot(-10, about=HIND_HIPS), neck=rot(14), head=rot(8), tail=rot(-35)) | folded(rot(28) + pos(0, 1.75, 0), rot(10))
POSES = {"grazing": GRAZING, "lying": LYING, "kneel": KNEEL, "lying_awake": LYING_AWAKE, "stretch": STRETCH,
         "crouch": CROUCH, "launch": LAUNCH, "air": AIR, "reach": REACH, "land": LAND, "reared": REARED, "strike": STRIKE}


# The parts the model being built has (the female has no beard); the animations skip the others.
PRESENT = set()


def C(anim, part, channel, **axes):
    if part in PRESENT:
        curve(anim, part, channel, **axes)


def P(pose):
    return Pose(**{k: v for k, v in pose.parts.items() if k in PRESENT})


def L(lag):
    return {k: v for k, v in lag.items() if k in PRESENT}


# The horns' steps from the skull up and back (size, corner of the right one); they touch without overlapping.
MALE_HORN = (((2, 4, 3), (1, 23, -11)), ((2, 3, 3), (1, 27, -10)), ((2, 2, 4), (1, 29, -7)),
             ((2, 2, 3), (1, 28, -3)), ((1, 2, 2), (2, 26, -1)))
OLD_HORN = (((2, 4, 3), (1, 23, -11)), ((2, 4, 3), (1, 27, -10)), ((2, 2, 4), (1, 30, -7)),
            ((2, 2, 4), (1, 29, -3)), ((2, 2, 3), (1, 28, 1)), ((1, 3, 2), (2, 25, 2)))
FEMALE_HORN = (((1, 4, 3), (1, 23, -11)), ((1, 2, 3), (1, 27, -10)))
HORN_STEPS = {"female": FEMALE_HORN, "old": OLD_HORN}


def build(form=None):
    """The main model (the male), or a form: "female" (short thin horns, no beard, lighter coat) or
    "old" (longer horns, a longer pale beard, a pale face and a patchy coat; note 3). Every model has
    the winter coat as a texture, with its fur planes under the neck in coat_winter_* groups."""
    mob = Model("alpine_ibex")

    body = mob.add(Part("body", pivot=(0, 12, 1)))
    body.add(Box("chest", (8, 10, 8))).at((-4, 7, -6))
    body.add(Box("rump", (8, 8, 6))).at((-4, 8, 2))

    neck = body.add(Part("neck", pivot=(0, 14, -4)))
    neck.add(Box("neck", (6, 6, 6))).at((-3, 12, -9))
    neck.add(Box("throat", (4, 4, 5))).at((-2, 17, -9))

    head = neck.add(Part("head", pivot=(0, 20, -7)))
    head.add(Box("skull", (6, 6, 5))).at((-3, 18, -11))
    head.add(Box("muzzle", (4, 3, 3))).at((-2, 19, -14))
    jaw = head.add(Part("jaw", pivot=(0, 19, -11)))
    jaw.add(Box("jaw", (4, 1, 3))).at((-2, 18, -14))
    if form != "female":
        beard = jaw.add(Part("beard", pivot=(0, 18, -12)))
        size = (0, 5, 3) if form == "old" else (0, 3, 2)
        beard.add(Box("beard", size)).at((0, 18 - size[1], -11 - size[2]))
    ruff(neck)

    horn = head.add(Part("horn_right", pivot=(2, 24, -9), rotation=(0, 0, -12)))
    for i, (size, corner) in enumerate(HORN_STEPS.get(form, MALE_HORN), 1):
        horn.add(Box(f"horn_{i}_right", size)).at(corner)
    head.add(mirror(horn))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).at((3, 20, -8))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides and one texel in from its ends; 3 wide and deep, so the pivot
    # sits half a texel off the middle to stay on whole texels.
    for name, z in (("front_leg", -5), ("hind_leg", 4)):
        leg = Part(f"{name}_right", pivot=(2, 9, z + 1))
        leg.add(Box(f"{name}_right", (3, 9, 3))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 16, 8)))
    tail.add(Box("tail", (2, 3, 1))).at((-1, 13, 8))

    PRESENT.clear()
    PRESENT.update(part.name for top in mob.parts for part in top.parts())
    for animate in (walk, run, breathe, sway, gestures, graze, sleep, leap, clash):
        animate(mob)

    name = "alpine_ibex" if form is None else f"alpine_ibex_{form}"
    for coat in (None, "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def ruff(neck):
    """The winter coat's fur planes hanging under the neck, front and sides."""
    front = neck.add(Part("coat_winter_ruff", pivot=(0, 12, -9)))
    front.add(Box("coat_winter_ruff", (6, 3, 0))).at((-3, 9, -9))
    side = Part("coat_winter_ruff_right", pivot=(3, 12, -8))
    side.add(Box("coat_winter_ruff_right", (0, 3, 3))).at((3, 9, -9))
    neck.add(side)
    neck.add(mirror(side))


def walk(mob):
    """A calm four-beat walk; the head nods after each front footfall, beard, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, GAIT, swing=20, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    C(anim, "neck", "rotation", x=wave(2, 0.5, -0.1))
    C(anim, "head", "rotation", x=wave(1.5, 0.5, -0.2), y=wave(2, 1.0, -0.05))
    C(anim, "beard", "rotation", z=wave(6, 1.0, -0.25))
    C(anim, "tail", "rotation", z=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=wave(4, 0.5, -0.3))
    C(anim, "coat_winter_ruff", "rotation", x=wave(4, 0.5, -0.3))
    for side in ("coat_winter_ruff_right", "coat_winter_ruff_left"):
        C(anim, side, "rotation", z=wave(4, 1.0, -0.3))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s (a medium animal, docs/mobs/animating.md,
    Ambients; the red deer's numbers); the height by a third as much. The parts hanging from the
    body keep size and place."""
    anim = mob.animation("breathe", 3.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the beard a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    C(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1.25, 1.5, 0.3))
    C(anim, "beard", "rotation", x=wave(2, 3.0, 0.05))


def gestures(mob):
    """Short one-shots on a part, from rest to rest, which the game plays at random on top of whatever
    the mob does: an ear flicks back and out; the short tail flicks to the side (the old idle's flicks)."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        C(anim, f"ear_{side}", "rotation", x=twitch(0.05, EAR_BACK), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.6, "once")
    C(anim, "tail", "rotation", z=twitch(0.05, 22, length=0.5))


EAR_BACK = 18   # pitch: the top of the ear back (docs/vocabulary.md, Turns)


LATE = {"beard": 0.06, "coat_winter_ruff": 0.06, "coat_winter_ruff_right": 0.06, "coat_winter_ruff_left": 0.06, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}


LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 12, 0.46, 1.14   # texels, seconds


def arc(s):
    """The body's height in the leap: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def leap(mob):
    """A high hop: crouch, push off stretched, legs gathered at the top, reach, land on the front legs."""
    anim = mob.animation("leap", 1.7, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.3, P(CROUCH), ease="out")
    t.at(TAKEOFF, P(LAUNCH), ease="in", lag=L(LATE))
    t.at(0.8, P(AIR), lag=L(LATE)).at(1.02, P(REACH), lag=L(LATE)).at(TOUCHDOWN, P(LAND), lag=L(LATE))
    t.at(1.32, P(CROUCH), ease="out").at(1.65, REST)
    t.add("body", "position", y=arc)
    return t.write()


def clash(mob):
    """Rises on the hind legs, holds with the head tilted, then drops onto its horns."""
    anim = mob.animation("clash", 2.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.25, P(CROUCH))
    t.at(0.85, P(REARED), ease="out", lag=L(LATE))
    t.hold(until=1.2, lag={})
    t.at(1.45, P(STRIKE), ease="in", lag=L(LATE))
    t.hold(until=1.75, lag={})
    t.at(2.3, REST, lag=L(LATE))
    t.write()


FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def run(mob):
    """Fleeing uphill at a gallop: head held level, horns back, ears back, tail up."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(heave=0.3, pitch=lambda t: 2 * np.sin(2 * np.pi * (t / RUN + 0.1))))
    C(anim, "neck", "rotation", x=-6 + wave(3, RUN, -0.3))
    C(anim, "head", "rotation", x=4 + wave(3, RUN, -0.45))
    C(anim, "beard", "rotation", x=-25 + wave(10, RUN, -0.3))
    C(anim, "tail", "rotation", x=-35 + wave(8, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=-12 + wave(5, RUN, -0.2))
    for plane in ("coat_winter_ruff", "coat_winter_ruff_right", "coat_winter_ruff_left"):
        C(anim, plane, "rotation", x=-10 + wave(6, RUN, -0.25))
    return result


ASLEEP = (3.6, 9.6)   # the sleep's loop section: two slow breaths


def graze(mob):
    """Head down to the grass; then the loop section: a burst of tearing tugs, chewing with the head low,
    the neck sweeping slowly to each side all the while; up again."""
    anim = mob.animation("graze", 6.8, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.1, P(GRAZING), lag=L(LATE))
    t.hold(until=5.6, lag={})
    t.at(6.6, REST, lag=L(LATE))
    t.add("head", "rotation", x=between(wave(4, 0.6), 1.3, 2.5))
    t.add("neck", "rotation", y=between(wave(5, 4.0), 0.8, 5.6, fade=0.4))   # full over the whole loop section
    chew = lambda f: between(f, 2.6, 5.1)        # the old idle's chewing: the jaw grinds in a small circle
    t.add("jaw", "position", x=chew(wave(0.4, 0.5)))
    t.add("jaw", "rotation", x=chew(lambda s: -3 + wave(3, 0.5, 0.25)(s)))
    if "beard" in PRESENT:
        t.add("beard", "rotation", z=chew(wave(5, 0.5, -0.2)))
    t.write()


def sleep(mob):
    """Down on the knees of the forelegs first, then the rump, the chin last (the way in). Asleep on the
    belly: slow breathing and one ear twitch (the loop section). Then unhurried: the head comes up and
    looks round; it gets up rump first as all goats, then the front (the card's hurry stretch); a long
    stretch with the forelegs out, then a shake from head to tail."""
    anim = mob.animation("sleep", 17.4, "once")
    t = Timeline(anim, ground=True, loose=("neck",), tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.9, P(KNEEL), lag=L(LATE))
    t.at(1.9, P(LYING_AWAKE), lag=L(LATE))
    t.hold(until=2.2, lag={})
    t.at(3.2, P(LYING), lag=L(LATE))
    t.hold(until=9.9, lag={})                                             # asleep
    t.at(11.0, P(LYING_AWAKE), lag=L(LATE))                              # wakes, the head comes up
    t.hold(until=12.4, lag={})
    t.at(13.3, P(KNEEL), lag=L(LATE))                                    # rump first
    t.at(14.1, REST, lag=L(LATE))                                        # stands at 14.18
    t.at(14.9, P(STRETCH), lag=L(LATE))
    t.hold(until=15.4, lag={})
    t.at(15.9, REST, lag=L(LATE))
    t.hold(until=17.4, lag={})
    start = ASLEEP[0] - 0.3                                              # the breath is full from ASLEEP[0]
    breath = lambda s: 0.12 * (1 - np.cos(2 * np.pi * (s - start) / 3))   # rises from the lying pose
    t.add("body", "position", y=between(breath, start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("head", "rotation", x=between(wave(0.8, 3, -0.35 - start / 3), start, ASLEEP[1] + 0.3, fade=0.3))
    t.add("ear_left", "rotation", x=twitch(ASLEEP[0] + 4.2, -14))
    t.add("neck", "rotation", y=between(wave(16, 1.4, -9.9 / 1.4), 11.0, 12.4, fade=0.3))   # looks round
    shake_at = 16.0
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.2, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("body", 4, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("beard", 16, 0.1), ("coat_winter_ruff", 8, 0.12), ("tail", 14, 0.2)):
        if part in PRESENT:
            shake = wave(amount, 0.22, -(delay + shake_at - 6.0) / 0.22)
            t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.2, fade=0.1))
    t.write()
