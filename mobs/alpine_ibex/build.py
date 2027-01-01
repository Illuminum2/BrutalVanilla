"""The Alpine ibex (the main model: the male).

Size: card 1.4 x 1.0 x 0.5 blocks -> about 22 long, 16 high at the back, 8 wide texels.
The head and the horns stand above the back.

Part list (texels, w x h x l):
  body              chest 8x10x8 (the female's 8x9x8), rump 8x8x6
    neck            6x6x12 (thick, as the male's; the female's 4x5x12), one sloped box rising forward at 50 degrees from
                    inside the chest into the skull; it turns well inside the chest
      head          skull 6x6x5, muzzle 4x3x3
        jaw         4x1x3 under the muzzle, opens at the grass
          beard     2x3x2 hanging under the jaw (the old form's 2x5x2)
        horn_right/left  a chain of 4 turned segments each (MALE_HORN), from 2x6x3 to the tip 1x4x1
        ear_right/left   3x2x1 each, sideways under the horns
    front_leg_right/left  3x9x3 each, one straight box (a mob this small has no knees)
    hind_leg_right/left   3x9x3 each
    tail            2x3x1
    coat_winter_ruff  4x3x9 along the throat, only in the winter coat
  21 boxes, 8 of them the horns, the signature feature (the female 16 and 4), and the ruff.

Proportion sheet (against the body length 14 = chest 8 + rump 6):
  head 8 long (skull + muzzle) = 0.57; vanilla heads are large against the body
  leg 7 visible under the chest, 8 under the rump = 0.5 to 0.57; cow 12/18 = 0.67: sturdier
  chest top 17, rump top 16: a low shoulder; skull y 17..23: the head carried above the back
  horns: top y 31, back end z 3, past the middle of the body (z -6..8); the old form's z 7

Signature features: the two long ridged horns sweeping back, the thick neck, the short sturdy legs.

Face (front of the skull, 6 wide x 6 high, top row first; H horn base behind, E eye, M muzzle, J jaw):
  H H . . H H   y 22   horn bases at x 1..3 and -3..-1
  . . . . . .   y 21
  E M M M M E   y 20   eyes at x 2 and -3 (columns 5 and 0); muzzle 4 wide, y 18..20, 3 long
  . M M M M .   y 19
  . M M M M .   y 18   nostrils on the muzzle's front at y 19
  . J J J J .   y 17
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
GAIT = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}

# A gallop: the hind feet land one after the other, then the front feet (behaviour.md, Gait).
RUN_DUTY, RUN_SWING = 0.24, 36   # a short duty and a long reach: a longer stride (#253)
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.36   # seconds a gallop stride: near the plan's 7.6 blocks/s (#253) at 2.8 strides a second

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward. Turning the body about a hip and the legs there back by the same angle keeps those feet put.
HIP = 9
HIND_HIPS, FRONT_HIPS = (0, HIP, 5), (0, HIP, -4)
NECK_LIFT = 50   # pitch: the neck's front up at rest; the head turns back by as much, so it is level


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
STRIKE = Pose(neck=rot(-28), head=rot(-20, 0, 6), beard=rot(40), tail=rot(-10))
# Head down to the grass: the body leans forward about the hind hips and the neck turns down at the chest; all four
# feet stay put (planted). The beard trails back, clear of the ground.
DIP, GRAZE_NECK, GRAZE_HEAD = -5, -36, -62   # the angles from level of the body, the neck and the head
GRAZING = Pose(body=rot(DIP, about=HIND_HIPS), neck=rot(GRAZE_NECK - DIP - NECK_LIFT), head=rot(GRAZE_HEAD - GRAZE_NECK + NECK_LIFT),
               beard=rot(-32), tail=rot(-DIP))


def folded(front, hind):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    return right | right.mirrored()


# On the belly, all four legs straight forward along the ground: the forelegs under the chest with only the hooves
# looking out, the hind legs along the flanks. The chin rests on the beard, laid back under it.
def lying(belly):
    down, asleep = belly - 0.3, -23
    lift = 2.2 - HIP + down
    return Pose(body=pos(0, -down, 0), neck=rot(asleep - NECK_LIFT), head=rot(NECK_LIFT - asleep), beard=rot(-90), tail=rot(6),
                ear_right=rot(0, 0, -15), ear_left=rot(0, 0, 15)) | folded(
        rot(90) + pos(-0.3, lift, HIP - 4), rot(90) + pos(0.6, lift, 2))


# Front first, as all of them: the forelegs reach forward and the chest sinks, the rump still (or already) high.
LEAN = 26
KNEEL = Pose(body=rot(-LEAN, about=HIND_HIPS), neck=rot(6), head=rot(LEAN - 6), tail=rot(-LEAN / 2)) | folded(
    rot(55 + LEAN), rot(LEAN))
LYING = lying(7)
AWAKE = Pose(neck=rot(-6), head=rot(6), beard=rot(0))
POSES = {"grazing": GRAZING, "lying": LYING, "kneel": KNEEL, "lying_awake": LYING | AWAKE,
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


# A horn is a chain of segments from the skull up and back, each a part turned on its lower front edge, a texel
# inside the one below: (width, length, depth, turn). The turn's x bends the horn back, so the end below stands
# proud on the front as a ridge; z spreads it, a little at every joint, else the segments' sides lie in one plane.
MALE_HORN = ((2, 6, 3, (12, 0, -14)), (2, 6, 2, (30, 0, -4)), (2, 6, 2, (36, 0, 4)), (1, 4, 1, (34, 0, 4)))
OLD_HORN = ((2, 7, 3, (8, 0, -16)), (2, 7, 3, (26, 0, -4)), (2, 7, 2, (32, 0, 4)), (1, 5, 1, (34, 0, 4)))
FEMALE_HORN = ((1, 5, 2, (14, 0, -14)), (1, 4, 1, (28, 0, 4)))
HORNS = {"female": FEMALE_HORN, "old": OLD_HORN}
HORN_FOOT = (1, 16, -14)   # inner bottom front corner of the right one, a texel inside the skull and behind the face
# The female is slighter: a shallower chest (its underside level with the rump's) and a slim neck.
CHEST_DEPTH = {"female": 9}          # else 10
NECK_SIZE = {"female": (4, 5)}       # w x h, else 6 x 6
LEGS = (("front", -5), ("hind", 4))   # name, z of the leg's front

def build(form=None):
    """The main model (the male), or a form: "female" (short thin horns, no beard, lighter coat) or
    "old" (longer horns, a longer pale beard, a pale face and a patchy coat; note 3). Every model has
    the winter coat as a texture, with its fur planes under the neck in coat_winter_* groups."""
    mob = Model("alpine_ibex")

    body = mob.add(Part("body", pivot=(0, 12, 1)))
    depth = CHEST_DEPTH.get(form, 10)
    body.add(Box("chest", (8, depth, 8))).at((-4, 17 - depth, -6))
    body.add(Box("rump", (8, 8, 6))).at((-4, 8, 2))

    # The neck and what it carries are set out level here; NECK_LIFT raises them, and the head turns
    # back, which carries the skull to y 17..23, z -11..-6.
    neck = body.add(Part("neck", pivot=(0, 13, -4), rotation=(NECK_LIFT, 0, 0)))
    width, height = NECK_SIZE.get(form, (6, 6))
    neck.add(Box("neck", (width, height, 12))).at((-width // 2, 16 - height, -12))
    ruff(neck, width, 16 - height)

    head = neck.add(Part("head", pivot=(0, 14, -12), rotation=(-NECK_LIFT, 0, 0)))
    head.add(Box("skull", (6, 6, 5))).at((-3, 11, -15))
    head.add(Box("muzzle", (4, 3, 3))).at((-2, 12, -18))
    jaw = head.add(Part("jaw", pivot=(0, 12, -15)))
    jaw.add(Box("jaw", (4, 1, 3))).at((-2, 11, -18))
    if form != "female":
        beard = jaw.add(Part("beard", pivot=(0, 11, -16)))
        length = 5 if form == "old" else 3
        beard.add(Box("beard", (2, length, 2))).at((-1, 11 - length, -17))

    head.add(mirror(head.add(horn(form))))

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).at((3, 13, -12))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # Flush with the body's sides and one texel in from its ends; 3 wide and deep, so the pivot
    # sits half a texel off the middle to stay on whole texels.
    for name, z in LEGS:
        leg = Part(f"{name}_leg_right", pivot=(2, HIP, z + 1))
        leg.add(Box(f"{name}_leg_right", (3, HIP, 3))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 16, 8)))
    tail.add(Box("tail", (2, 3, 1))).at((-1, 13, 8))

    POSES["lying"] = lying(17 - depth)
    POSES["lying_awake"] = POSES["lying"] | AWAKE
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


def horn(form=None):
    """The right horn: its segments as a chain of parts, tapering from the back and the outer side."""
    root = parent = None
    x, y, z = HORN_FOOT
    for i, (width, length, depth, turn) in enumerate(HORNS.get(form, MALE_HORN), 1):
        part = Part("horn_right" if root is None else f"horn_{i}_right", pivot=(x, y, z), rotation=turn)
        part.add(Box(f"horn_{i}_right", (width, length, depth))).at((x, y, z))
        if root is None:
            root = part
        else:
            parent.add(part)
        parent, y = part, y + length - 1
    return root


def ruff(neck, width, bottom):
    """The winter coat's thicker throat: fur lying along the underside of the neck, deeper towards the chest."""
    fur = neck.add(Part("coat_winter_ruff", pivot=(0, bottom, -11), rotation=(9, 0, 0)))
    fur.add(Box("coat_winter_ruff", (width - 2, 3, 9))).at((1 - width // 2, bottom - 1, -11))


def take(anim, part, channel):
    """A part's keyed curves x, y and z, taken out of the clip so that they can be keyed again."""
    keys = sorted((float(t), tuple(v)) for (p, c, t), (v, _) in anim.keys.items() if (p, c) == (part, channel))
    anim.keys = {k: v for k, v in anim.keys.items() if k[:2] != (part, channel)}
    times, values = [t for t, _ in keys], np.array([v for _, v in keys], dtype=float)
    return [Curve(lambda t, a=a: np.interp(t, times, values[:, a])) for a in range(3)]


def calm_body(anim, rounds):
    """gait.walk carries the body on the mean height of the legs, which jerks at every footfall. The body keeps only the
    slow part, `rounds` swings a cycle; the legs take over the rest, so the feet stay where they were."""
    x, y, z = take(anim, "body", "position")
    t = np.linspace(0, anim.length, 241)
    spectrum = np.fft.rfft(y(t)[:-1])
    spectrum[rounds + 1:] = 0
    slow = np.fft.irfft(spectrum, 240)
    level = Curve(lambda s: np.interp(s, t, np.append(slow, slow[0])))
    curve(anim, "body", "position", x=x, y=level, z=z)
    for leg in FEET:
        leg_x, leg_y, leg_z = take(anim, leg, "position")
        curve(anim, leg, "position", x=leg_x, y=leg_y + y - level, z=leg_z)


def walk(mob):
    """A calm four-beat walk; the head nods once a stride, beard, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, GAIT, swing=20, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    calm_body(anim, 2)
    C(anim, "neck", "rotation", x=-3 + wave(1.5, 1.0, -0.1))
    C(anim, "head", "rotation", x=3 + wave(-1, 1.0, -0.1))
    C(anim, "beard", "rotation", z=wave(6, 1.0, -0.25))
    C(anim, "tail", "rotation", z=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=wave(3, 1.0, -0.3))
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s (a medium animal, docs/mobs/animating.md,
    Ambients; the red deer's numbers); the height by a third as much. The parts hanging from the
    body keep size and place."""
    anim = mob.animation("breathe", 1.75, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods, the beard a little late."""
    anim = mob.animation("sway", 6.0, "loop")
    C(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(5, 6.0))
    C(anim, "beard", "rotation", x=wave(2, 6.0, 0.02))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """Short one-shots on a part, from rest to rest, which the game plays at random on top of whatever
    the mob does: an ear flicks back and out; the short tail flicks to the side (the old idle's flicks)."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        C(anim, f"ear_{side}", "rotation", x=flick(0.03, EAR_BACK, 0.35), z=flick(0.03, 8 * sign, 0.35))
    anim = mob.animation("tail_swish", 0.6, "once")
    C(anim, "tail", "rotation", z=flick(0.03, 22, 0.55))


EAR_BACK = 18   # pitch: the top of the ear back (docs/vocabulary.md, Turns)


LATE = {"beard": 0.06, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}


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
    """Fleeing uphill at a gallop: the body rocks once a stride and the neck turns against it, so the
    head stays level; horns back, ears back, tail up."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, lift=2,
                       body=gait.body_motion(pitch=wave(2, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    calm_body(anim, 1)
    C(anim, "neck", "rotation", x=-14 + wave(-3, RUN, 0.1))
    C(anim, "head", "rotation", x=14 + wave(0.8, RUN, 0.1))
    C(anim, "beard", "rotation", x=-25 + wave(10, RUN, -0.3))
    C(anim, "tail", "rotation", x=-35 + wave(8, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=-12 + wave(5, RUN, -0.2))
    return result


GRAZE = (1.2, 2.6)    # the loop section: one tug at the grass
ASLEEP = (3.4, 6.4)   # the sleep's loop section: one slow breath


def graze(mob):
    """Head down to the grass; the loop section: the jaw opens, the head tugs once at the tuft; up again."""
    anim = mob.animation("graze", 3.8, "once")
    t = Timeline(anim, planted=FEET, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.0, P(GRAZING), lag=L(LATE))
    t.hold(until=GRAZE[1] + 0.05, lag={})
    t.at(3.7, REST, lag=L(LATE))
    t.add("head", "rotation", x=once(GRAZE, 5))
    t.add("jaw", "rotation", x=once((GRAZE[0], GRAZE[0] + 0.7), -10))
    t.write()


def sleep(mob):
    """The chest goes down first with the forelegs reaching forward, then the rump, the head last. Asleep on the belly,
    the chin on the ground: one slow breath (the loop section). The head comes up and looks to one side; up again rump
    first, then the front (the card's hurry stretch)."""
    anim = mob.animation("sleep", 10.2, "once")
    asleep, awake = P(POSES["lying"]), P(POSES["lying_awake"])
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.9, P(KNEEL), lag=L(LATE))
    t.at(1.8, awake, lag=L(LATE))
    t.hold(until=2.1, lag={})
    t.at(3.1, asleep, lag=L(LATE))
    t.hold(until=ASLEEP[1] + 0.1, lag={})
    t.at(7.5, awake, lag=L(LATE))
    t.hold(until=8.4, lag={})
    t.at(9.3, P(KNEEL), lag=L(LATE))
    t.at(10.1, REST, lag=L(LATE))
    t.add("body", "position", y=once(ASLEEP, 0.2))
    t.add("neck", "rotation", y=flick(7.2, 18, 1.4))
    t.write()
