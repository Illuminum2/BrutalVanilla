"""The European rabbit (the main model): a rework of vanilla's rabbit, a model of our own.

Size: card 0.5 x 0.4 x 0.3 blocks -> 8 long, 6.4 high, 4.8 wide texels. The real rabbit is about 0.4 m nose to rump;
here 10 (0.62 m): smaller than the marmot, as in life. Its back stands 6 high (0.38 blocks); the ears come on top.

Built like the other small mammals (alpine_marmot/build.py): one body box, one head box with a snout box, ears
a texel deep, four straight legs of one box flush with the body's sides; only the hind legs have a flat foot box.

Part list (texels, w x h x l):
  body              torso 6x4x6 (y 2..6, z -2..4)
    head            skull 4x3x4 (1 in the torso), its top a texel above the back; snout 2x2x1
      ear_right/left  2x4x1 each, side by side on the skull's back top row, tipped back 10 degrees and
                    splayed out 8: the signature
    front_leg_right/left  2x3x2, 1 texel in the torso, 2 showing
    hind_leg_right/left   2x2x2 over a foot 2x1x3 lying flat on the ground and reaching a texel forward of it
    tail            2x2x2 on the rump's back, a texel in it, tipped up 25 degrees: the white scut
  12 boxes.

Proportions against the body length 6: the head 4 long = 0.67 (squirrel 0.67, marmot 0.57), 4 wide of the body's 6;
the ears 4 high = the head's length: long, as on the real rabbit; the hind foot 3.

Forms and coats (GEOM, texture.COATS): the young (a kit) has a torso 4x3x5, the adult's head, ears 2x2x1 and legs a
texel wide: 9 long and 5 high. Every animation is keyed from the body's own measures (poses(g)), so one set fits both.
The coats dark, snow, spotted, gold and salt are textures of both models.

Signature features: the long upright ears; the long flat hind feet; the white scut tipped up at the back.

Face (front of the skull, 4 wide x 3 high, top row first; E eye on the side, M snout in front):
  E . . E   y 6    eyes on the skull's sides, the front column, wrapping a texel onto the front
  . M M .   y 5    snout 2 wide, centred, rows y 4..5, 1 long; the nose on its top front
  . M M .   y 4
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.geometry import rotation

import texture

# The bodies, as measures (texels): the adult (None) and the kit (young), a head as large as the
# adult's, short ears and short legs. Boxes are (w x h x l), (left, bottom, front) corner.
GEOM = {
    None: dict(k=1.0, torso=((6, 4, 6), (-3, 2, -2)), skull=((4, 3, 4), (-2, 4, -5)), ear=((2, 4, 1), (0, 7, -3)),
               front=((2, 3, 2), (1, 0, -2)), hind=((2, 2, 2), (1, 1, 2)), foot=((2, 1, 3), (1, 0, 1)),
               tail=((2, 2, 2), (-1, 3, 3)), graze=(-55, -1), bound=(0.12, 32)),
    "young": dict(k=0.7, torso=((4, 3, 5), (-2, 1, -2)), skull=((4, 3, 3), (-2, 2, -4)), ear=((2, 2, 1), (0, 5, -3)),
                  front=((1, 2, 1), (1, 0, -1)), hind=((1, 1, 1), (1, 1, 2)), foot=((1, 1, 2), (1, 0, 1)),
                  tail=((2, 2, 1), (-1, 2, 3)), graze=(-45, -0.3), bound=(0.12, 28)),
}
EAR_TILT = (10, 0, -8)    # right ear: tipped back, splayed out

# The walk (behaviour.md, Gait): a slow hop. Both hind feet land together, the fore feet one after the other
# a little under half a cycle later; begins with the left hind foot landing, like the run.
HOP = {"hind_left": (0.0, 0.6), "hind_right": (0.0, 0.6), "fore_left": (0.45, 0.55), "fore_right": (0.55, 0.55)}
WALK = 0.7      # seconds a hop
# The run: a bound with a long flight, the touch-downs; GEOM's "bound" has the share of the
# cycle each foot is down, and the swing: a short stance is what makes the stride long on such short legs.
BOUND = {"hind_left": 0.0, "hind_right": 0.0, "fore_left": 0.45, "fore_right": 0.53}
RUN = 0.34     # seconds a bound: the stride over the plan's 7.3 blocks/s (#253)

HIND = ("hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
EARS = ("ear_right", "ear_left")
SEAM = {"rotation": 0.1, "position": 0.01}
REAR = 70               # the body's tilt sitting up
HEAD_UP = -65           # the head against the reared body: the face forward and level again


def pivot(box):
    """A leg's pivot: the middle of its top."""
    (w, h, length), (x, y, z) = box
    return (x + w // 2, y + h, z + length // 2)


def poses(g):
    """The poses (offsets from rest) for a body `g`; texel offsets scale with its size k. On the head, which reaches
    forward from its pivot, -x tips the muzzle down; on an ear +x lays it back. On a leg +x swings the foot forward."""
    k = g["k"]
    (_, height, length), (_, belly, front) = g["torso"]
    hip = pivot(g["hind"])                   # it sits back about the hips, the long feet staying put
    neck_out = pos(0, 0, -1 * k)             # reared, the head drawn out along the body so the snout clears the forepaws
    ears = lambda tilt: Pose(ear_right=rot(tilt), ear_left=rot(tilt))
    tucked = {leg: pos(-0.4 if leg.endswith("right") else 0.4, belly + 0.4, 0) for leg in HIND + FRONT}   # wholly inside the body
    down = Pose(body=pos(0, -belly, 0), head=pos(0, -belly * 0.9, 0), **tucked) | ears(60)
    tip, sink = g["graze"]
    return {
        "nibble": Pose(head=rot(tip) + pos(0, sink, 0)) | ears(45),   # the snout at the grass, ahead of the feet
        "upright": Pose(
            body=rot(REAR, about=(0, hip[1], hip[2])),
            head=rot(HEAD_UP) + neck_out,
            front_leg_right=rot(-60), front_leg_left=rot(-60),           # forepaws hanging at the chest
            hind_leg_right=rot(-REAR), hind_leg_left=rot(-REAR),          # the long feet flat on the ground
            tail=rot(-20),
        ),
        "freeze": Pose(body=pos(0, -0.3 * k, 0), head=rot(10), tail=rot(-15),
                       **{leg: pos(0, 0.3 * k, 0) for leg in FRONT + HIND}) | ears(-12),   # crouched, feet kept down
        "settle": Pose(head=rot(-10)),
        "down": down,
        "waking": down | Pose(head=rot(6)) | ears(15),
        # The stretch: front low and the paws reaching forward, the head up off them.
        "stretch": Pose(body=rot(-10, about=(0, 0, front + length - 1)), head=rot(18),
                        front_leg_right=rot(50) + pos(0, 0.9 * k, 0), front_leg_left=rot(50) + pos(0, 0.9 * k, 0),
                        hind_leg_right=rot(10) + pos(0, 0.3 * k, 0), hind_leg_left=rot(10) + pos(0, 0.3 * k, 0)) | ears(25),
        "neck_out": neck_out, "k": k, "bound": g["bound"],
    }


POSES = {name: pose for name, pose in poses(GEOM[None]).items() if isinstance(pose, Pose)}


def build(form=None):
    g = GEOM[form]
    P = poses(g)
    mob = Model("european_rabbit")

    size, corner = g["torso"]
    top, front = corner[1] + size[1], corner[2]
    body = mob.add(Part("body", pivot=(0, corner[1] + 2, 1)))
    body.add(Box("torso", size)).at(corner)

    size, corner = g["skull"]
    head = body.add(Part("head", pivot=(0, top - 1, front)))            # the neck, at the torso's front top
    skull = head.add(Box("skull", size)).at(corner)
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])

    size, corner = g["ear"]
    ear = head.add(Part("ear_right", pivot=(1, corner[1], corner[2] + 1), rotation=EAR_TILT))
    ear.add(Box("ear_right", size)).at(corner)
    head.add(mirror(ear))

    fore = Part("front_leg_right", pivot=pivot(g["front"]))
    fore.add(Box("front_leg_right", g["front"][0])).at(g["front"][1])
    hind = Part("hind_leg_right", pivot=pivot(g["hind"]))
    hind.add(Box("hind_leg_right", g["hind"][0])).at(g["hind"][1])
    hind.add(Box("hind_foot_right", g["foot"][0])).at(g["foot"][1])
    for leg in (fore, hind):
        body.add(leg)
        body.add(mirror(leg))

    size, corner = g["tail"]
    tail = body.add(Part("tail", pivot=(0, corner[1] + 1, corner[2] + 1), rotation=(-25, 0, 0)))
    tail.add(Box("tail", size)).at(corner)

    walk(mob, P)
    run(mob, P)
    breathe(mob)
    graze(mob, P)
    sleep(mob, P)
    lookout(mob, P)
    alert(mob, P)
    gestures(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, g, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, g, blink=True, coat=coat))
    return mob


def walk(mob, P):
    """The slow hop: both hind feet swing past together, the back arches and stretches once a hop, the head
    steadies against it, the ears follow late."""
    anim = mob.animation("walk", WALK, "loop")
    rock = wave(3, WALK, 0.05)
    result = gait.walk(mob, anim, HOP, swing=20, lift=P["k"],      # note 5: the kit's short legs lift less
                       body=gait.body_motion(pitch=rock, heave=wave(0.3, WALK, -0.125)))
    curve(anim, "head", "rotation", x=lambda t: -0.8 * rock(t))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(5, WALK, -0.15))
    curve(anim, "tail", "rotation", x=wave(4, WALK, -0.1))
    return result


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


def run(mob, P):
    """The dash: a bound with a long flight, the ears laid back, the scut up showing its white."""
    anim = mob.animation("run", RUN, "loop")
    rock = wave(3 * P["k"], RUN, 0.05)
    duty, swing = P["bound"]
    result = gait.walk(mob, anim, {leg: (down, duty) for leg, down in BOUND.items()}, swing=swing, lift=1.3 * P["k"],
                       body=gait.body_motion(pitch=rock, heave=wave(0.3, RUN, -0.125)))
    for leg, down in BOUND.items():
        one_swing(anim, gait.roles(mob)[leg], down, duty)
    calm_body(anim, HIND + FRONT, clear={leg: (duty * RUN, 0.8 * P["k"]) for leg in HIND})
    curve(anim, "head", "rotation", x=lambda t: -0.8 * rock(t))                 # level against the rocking body, and
    bob = sorted((time, value[1]) for (part, channel, time), (value, _) in anim.keys.items()      # held against its bob
                 if (part, channel) == ("body", "position"))
    curve(anim, "head", "position", y=lambda t: -0.7 * (np.interp(t, *zip(*bob)) + 3 * np.sin(np.radians(rock(t)))))
    for ear in EARS:
        curve(anim, ear, "rotation", x=40 + wave(4, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-30 + wave(4, RUN, -0.12))
    return result


def breathe(mob):
    """Fast breathing while it stands: the body up to 3 % wider, one breath a second."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 1.0), y=1.005 + wave(0.005, 1.0))


def graze(mob, P):
    """The snout down to the grass (the way in), one bite, the snout lifting a little and sinking (the loop section), the
    head up again. Only the head and ears: it plays over the slow hop."""
    anim = mob.animation("graze", 2.0, "once")
    t = Timeline(anim, tolerance=SEAM)
    late = {"ear_right": 0.08, "ear_left": 0.08}
    t.at(0, REST).at(0.4, P["nibble"], lag=late)
    t.hold(until=0.5, lag={}).hold(until=1.5, lag={}).hold(until=1.6, lag={})
    t.at(2.0, REST, ease="out")
    t.add("head", "rotation", x=between(2.5 - wave(2.5, 1.0, 0.25 - 0.5), 0.5, 1.5, fade=0.01))   # only ever up from the grass
    t.write()


def look(turn, body=REAR, head=HEAD_UP):
    """The head's rotation that turns the face `turn` degrees about the world's up axis while the body is reared
    `body` degrees and the head pitched `head` against it (the marmot's look())."""
    m = rotation(-body, 0, 0) @ rotation(0, turn, 0) @ rotation(body + head, 0, 0)
    return rot(math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(-m[2, 0])),
               math.degrees(math.atan2(m[1, 0], m[0, 0])))


def lookout(mob, P):
    """Sits up tall on the haunches, forepaws at the chest; on watch (the loop section) the head turns to one side, to
    the other and back; then drops back down. Claims the body, legs and tail, not the head."""
    anim = mob.animation("lookout", 3.6, "once")
    t = Timeline(anim, planted=HIND, tolerance=SEAM)
    late = {"front_leg_right": 0.06, "front_leg_left": 0.06, "ear_right": 0.08, "ear_left": 0.08}
    t.at(0, REST).at(0.4, P["upright"], ease="overshoot", amount=0.06, lag=late)
    t.hold(until=0.7, lag={})
    for start, turn in ((0.8, 30), (1.5, -30), (2.4, 0)):
        t.at(start + 0.2, P["upright"] | Pose(head=look(turn) + P["neck_out"]), lag={}).hold(until=start + 0.6)
    t.at(3.5, REST, lag=late)
    t.hold(until=3.6, lag={})
    t.write()


def thump(t, start, length=0.2, height=0.7):
    """Both hind feet lifted and slammed down together, once."""
    for leg in HIND:
        t.add(leg, "position", y=lambda x: height * np.sin(np.pi * np.clip((x - start) / length, 0, 1)))
        t.add(leg, "rotation", x=lambda x: -8 * np.sin(np.pi * np.clip((x - start) / length, 0, 1)))


def alert(mob, P):
    """Freezes low with the head and ears up (the way in), thumps the ground once with both hind feet, holds still and
    listens (the loop section), then relaxes. The game turns the head towards the noise."""
    anim = mob.animation("alert", 2.3, "once")
    t = Timeline(anim, tolerance=SEAM)
    t.at(0, REST).at(0.25, P["freeze"], ease="out", lag={"ear_right": 0.04, "ear_left": 0.04, "tail": 0.06})
    t.hold(until=1.8, lag={})
    t.at(2.3, REST, lag={})
    thump(t, 0.4, height=0.7 * P["k"])
    t.write()


def sleep(mob, P):
    """Settles (the way in): a look at the spot, down flat on the belly with the legs drawn up inside it, the chin on
    the ground, the ears laid back. Asleep (the loop section): one slow breath. The way out: the head comes up, it
    gets up (the card's hurry stretch), stretches with the front low and shakes its head once, the ears after it."""
    anim = mob.animation("sleep", 7.8, "once")
    t = Timeline(anim, ground=True, tolerance=SEAM | {"scale": 0.0005})
    late = {"ear_right": 0.12, "ear_left": 0.12}
    t.at(0, REST).at(0.4, P["settle"])
    t.at(1.2, P["down"], ease="in", lag=late)
    t.hold(until=1.6, lag={}).hold(until=3.6, lag={})                     # asleep: keys on the loop's ends
    t.at(4.4, P["waking"], ease="out", lag=late)
    t.hold(until=4.8, lag={})
    t.at(5.5, REST)
    t.at(6.1, P["stretch"], lag=late)
    t.hold(until=6.5, lag={})
    t.at(6.9, REST, lag={})
    t.hold(until=7.8)
    t.add("body", "scale", x=between(0.012 - wave(0.012, 2.0, 0.25 - 0.8), 1.6, 3.6, fade=0.01))
    for part, amount, delay in (("head", 12, 0.0), ("ear_right", 14, 0.08), ("ear_left", 14, 0.08)):
        t.add(part, "rotation", z=between(wave(amount, 0.5, -(7.0 + delay) / 0.5), 7.0 + delay, 7.5 + delay, fade=0.15))
    t.write()


def gestures(mob):
    """Played by the game at random: an ear flicks back and out once; the nose lifts once."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.5, "once")
        curve(anim, f"ear_{side}", "rotation", x=between(16, 0.0, 0.5, fade=0.22), z=between(9 * sign, 0.0, 0.5, fade=0.22))
    anim = mob.animation("sniff", 1.0, "once")
    curve(anim, "head", "rotation", x=between(8, 0.0, 1.0, fade=0.4))
