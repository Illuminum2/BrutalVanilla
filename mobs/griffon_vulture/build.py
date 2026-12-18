"""The griffon vulture (the main model).

Size: card 1.1 x 1.0 x 0.5 blocks (length x height x width) -> about 18 long, 16 high, 8 wide texels.
Real bird 93-122 cm long, 6-11 kg; the golden eagle (66-102 cm, 3-6 kg) is 0.9 blocks here, so 1.1
keeps the pair in scale.

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest, as
the golden eagle; the vulture stands lower and more hunched than the eagle's upright perch, so PERCH
is smaller. The neck and head turn back so the head is carried forward, a little above the shoulders.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     leg 2x6x2 (grey, feathered at the top), foot 2x1x3 under it; at the root, as the eagle's
  body               torso 6x6x11
    neck             2x2x5, 1 of it inside the torso, from the torso's top front edge (the ruff is painted
                     around its base); it slides into the torso and stretches out of it
      head           skull 4x4x4; beak 2x2x2 in front; hook 2x2x1 in front of the beak, hanging 1 below it
    tail             a slab 4x1x4 from the torso's back, 1 of it inside; short and square
    wing_right/left  inner wing 6 span (1 of it into the shoulder) x 8 chord x 1 thick
      wing_tip_right/left  hand 4 x 7 x 1 from the wrist; one finger plane 4 x 7 beyond it, the fingers painted
                     with transparent gaps (note 2: four 1-wide planes before)
  Wings are modelled spread (span along x, chord along z) and folded at rest by FOLD, as the eagle's.
  14 boxes and 2 finger planes (the eagle: 15 boxes and 6 planes).

Closest mobs: golden_eagle (20 cubes in 9 groups, legs 2x2, head 4 wide on a 6-wide torso 9 long,
head/body length 0.71) and heron (18 cubes, the neck as its own boxes, 2 wide).

Proportion sheet (against the golden eagle, 1.2 x its size, and vanilla's chicken: head 4x6x3 on 6x8x6):
  torso 6x6x11: the eagle's 6x5x9, longer and deeper; 6 wide so the folded wings make the card's 8
  head 4x4x4 + beak 3 = 7 long, 0.64 of the torso (eagle 0.78): the vulture's head is small, its neck long
  neck 4 out of the torso: its length shows only when stretched (+3 by moving it out)
  legs: 7 from hip to ground, as the eagle's; the folded wing hangs 3 below the torso
  folded wing 5 + 4 + fingers 4 = 13 from the shoulder: the longest fingers 3 past the tail's end, the plane's
  transparent gaps shorten the rest
  spread span 2 x (5 + 4 + 4) + 6 = 32 texels, x SPAN 1.3 = 42 = 2.6 blocks, 2.5 x the length (real 2.3-2.8 m on 1 m)

Signature features: the long bare white neck out of the pale ruff, the hunched stance, broad
dark-edged wings with finger feathers, the heavy pale horn bill.

Face (front of the skull, 4 wide x 4 high, top row first; E eye at the front corners, on the skull's
sides, K beak, H hook):
  . . . .   row 0   white down
  E . . E   row 1   eye, columns 0 and 3
  . K K .   row 2   beak box 2x2x2, rows 2-3 (y 0-1 above the skull's bottom), centred
  . K K .   row 3
  . H H .   below   hook 2x2x1 in front of the beak, from its top to 1 below it
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 30            # degrees the body is tipped up about the hips at rest (the eagle: 45)
TAIL = 25             # degrees the tail is raised against the body line, to clear the ground
NECK = -10            # the neck's rest pitch against the body: 20 degrees above level
HEAD = -PERCH - NECK  # the head carried level
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank

NECK_LENGTH = 5       # the neck box, 3 of it inside the torso at rest
SKULL = (4, 4, 4)
WING_SPAN = 6         # the inner wing, 1 of it into the shoulder
WING_CHORD = 8
HAND = 4
FINGERS = 4           # the finger plane's length past the hand; the separate primaries are painted with gaps (note 2)
BEAK = (2, 2, 2)

WALK_SWING = 18       # degrees each way: a heavy short-legged bird's step (the eagle: 20)
WALK = 0.86           # seconds a stride: a 0.37 block stride, the plan's 0.43 blocks/s (#253)
SPAN = 1.3            # spread wings stretched along the span: folded at rest they are shorter, as a real wing
DIP = 8               # in flight the body is 8 degrees nose down
TUCK = -85            # legs swung back under the tail in flight
STRIDE = {"left": (0.0, 0.65), "right": (0.5, 0.65)}   # behaviour.md, Gait: alternating, each foot down 65 %
WAKE = 10.0           # sleep: the way out begins
OUT = 2.5             # how far the neck slides out of the torso when stretched (texels)


def wings(right, tip=None, span=None):
    """Both wings in one pose: `right` the right wing's offset, the left one mirrored; spread wings
    are stretched along their span by SPAN (or `span`)."""
    right = right + scale(SPAN if span is None else span, 1, 1)
    pose = Pose(wing_right=right) if tip is None else Pose(wing_right=right, wing_tip_right=tip)
    return pose | pose.mirrored()


def legs(move):
    """Both legs: `move` for the right leg, the left one mirrored."""
    pose = Pose(leg_right=move)
    return pose | pose.mirrored()


def stretched(amount=1.0):
    """The neck slid out of the torso along its own line (it points 10 degrees below the body line)."""
    return pos(0, -0.17 * OUT * amount, -OUT * amount)


# Poses (offsets from rest). The wing's rest is FOLD, so rot(0, 90, -90 + z) spreads it level with
# the hand lifted z degrees (+z up); the body's rest is PERCH, so rot(-PERCH) lays it level.
# In flight the neck is drawn in and the head carried a little below the shoulders, level.
LEVEL = (Pose(body=rot(-PERCH - DIP), neck=rot(8), head=rot(PERCH + DIP - 8), tail=rot(TAIL - 10))
         | legs(rot(TUCK, 20, 8)))
GLIDE = LEVEL | wings(rot(0, 90, -84))                      # spread, a slight upward bend
FLARE = (Pose(body=rot(-PERCH + 35), neck=rot(-10), head=rot(PERCH - 25), tail=rot(TAIL - 20)) | legs(rot(50))
         | wings(rot(0, 100, -70)))                         # braking: body up, wings forward and up, feet forward
BACKBEAT = (Pose(body=rot(-PERCH + 45), neck=rot(-10), head=rot(PERCH - 35), tail=rot(TAIL - 35)) | legs(rot(40))
            | wings(rot(0, 115, -105)))                     # the braking stroke: wings forward and down
TOUCH = Pose(body=rot(5), head=rot(-5), tail=rot(-5)) | wings(rot(0, 95, -50))       # feet down, wings held up
GIVE = (Pose(body=rot(-18) + pos(0, -0.8, 0), neck=rot(-5), head=rot(20), tail=rot(-8))
        | wings(rot(0, 88, -35), span=1.2))
UNFOLD = Pose(body=rot(-8)) | wings(rot(0, 45, 0), span=1.1)                  # wings opened out from the flank
RAISED = Pose(body=rot(-5)) | wings(rot(0, 90, -20))     # wings up and out: from spread to the flank through here, not through the body
CROUCH = (Pose(body=rot(-18) + pos(0, -1, 0), neck=rot(-10) + stretched(0.6), head=rot(25), tail=rot(-10))
          | wings(rot(0, 90, -20)))                                           # take-off: low and forward, wings high
PUSH = (Pose(body=rot(-30), neck=rot(-5) + stretched(0.6), head=rot(30), tail=rot(-5))
        | wings(rot(0, 90, -125)))                                            # a hard downbeat on the ground
HOPUP = CROUCH | wings(rot(0, 90, -30))                                       # the wings up again between the hops
LIFT = LEVEL.blend(REST, 0.3) | wings(rot(0, 90, -25))                        # upstroke, legs trailing
BEAT = LEVEL | wings(rot(0, 90, -118))                                        # downbeat, level

# Eating: tipped forward, the neck thrust out and down into the carcass, the wings half open (as the
# real vulture holds them over a carcass against the others).
HALF = wings(rot(0, 35, -10), span=1.05)
BITE = (Pose(body=rot(-28) + pos(0, -0.6, 0), neck=rot(-35) + stretched(1.0), head=rot(25), tail=rot(10)) | HALF)
PULL = (Pose(body=rot(-18) + pos(0, -0.3, 0), neck=rot(-18) + stretched(0.7), head=rot(5), tail=rot(6)) | HALF)
SWALLOW = Pose(body=rot(-5), neck=rot(25) + stretched(0.8), head=rot(-10))   # head up, the neck long

# Threat at food: neck low and forward, wings half raised, tail cocked up, bill towards the rival.
THREAT = (Pose(body=rot(-15) + pos(0, -0.5, 0), neck=rot(-15) + stretched(1.0), head=rot(12), tail=rot(-15))
          | wings(rot(0, 90, -45), tip=rot(0, 0, 20), span=1.1) | legs(rot(0)))      # the feet stand between the hops
LUNGE = (Pose(body=rot(-24) + pos(0, 0.6, -1.2), neck=rot(-10) + stretched(1.0), head=rot(8), tail=rot(-18))
         | wings(rot(0, 95, -60), tip=rot(0, 0, 25), span=1.15) | legs(rot(-15) + pos(0, 0.6, -1.2)))

# Sunning: upright, wings spread wide to each side and held, hands and fingers open, tail fanned down.
BASK = (Pose(body=rot(10), neck=rot(-5), head=rot(-5), tail=rot(10))
        | wings(rot(0, 90, -78), tip=rot(0, 0, -6), span=1.3))

# Asleep: settled on its legs, the neck drawn into the ruff, the head sunk and the bill on the chest.
ASLEEP = (Pose(body=rot(-10) + pos(0, -1.4, 0) + scale(1.05, 1, 1), neck=rot(-25) + pos(0, 0.3, 0.6),
               head=rot(26), tail=rot(2)))
# Waking: the neck stretched up long, then both wings arched over the back.
LONG_NECK = Pose(body=rot(5), neck=rot(30) + stretched(1.0), head=rot(-20))
ARCH = (Pose(body=rot(-12), neck=rot(10), head=rot(5), tail=rot(10))
        | wings(rot(20, 60, -45), tip=rot(0, -35, 0), span=1.1))
PUFFED = Pose(body=scale(1.08, 1, 1))                       # the rousing shake: feathers on end
POSES = {"level": LEVEL, "glide": GLIDE, "flare": FLARE, "backbeat": BACKBEAT, "touch": TOUCH, "give": GIVE,
         "unfold": UNFOLD, "crouch": CROUCH, "push": PUSH, "lift": LIFT, "beat": BEAT, "bite": BITE, "pull": PULL,
         "swallow": SWALLOW, "threat": THREAT, "lunge": LUNGE, "bask": BASK, "asleep": ASLEEP,
         "long_neck": LONG_NECK, "arch": ARCH, "raised": RAISED}


def walk(mob):
    """A slow rolling stride on alternating feet (behaviour.md, Gait): the body rolls over the planted
    foot, the neck holds the head steady against it, the tail follows late and small."""
    anim = mob.animation("walk", WALK, "loop")
    result = gait.walk(mob, anim, STRIDE, swing=WALK_SWING, body=gait.body_motion(roll=3, heave=0.25))
    gait.follow(anim, "neck", "body", lag=0.0, scale=(0, 0, -0.8))        # the head stays level
    gait.follow(anim, "tail", "body", lag=0.12, scale=(0, -1.2, 0.5))
    return result


def breathe(mob):
    """The body widens and narrows, one breath in 1.6 s (a 1.1-block bird, slower than the eagle's 1.2 s),
    0 to 3 %; neck and tail keep their size (their pivots are on the centre line)."""
    anim = mob.animation("breathe", 3.2, "loop")
    width = 1.015 + wave(0.015, 1.6)
    curve(anim, "body", "scale", x=width)
    for part in ("neck", "tail"):
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


def sway(mob):
    """Standing hunched, the long neck drifts a little: yaw 3 degrees each way over 8 s with a small
    second wave, a nod of 1.5 over 4 s; the head a little late. Smaller than a mammal's: a bird holds
    its head still, but the vulture's neck is long and loose."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "neck", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(3, 8.0) + wave(1, 2.0, 0.3))
    curve(anim, "head", "rotation", x=wave(1, 4.0, 0.0), y=wave(1.5, 8.0, -0.05))


def flap(amount, period, start, end, delay=0.0):
    """Slow deep wing beats between start and end, faded in and out: + up, - down."""
    return between(wave(amount, period, -delay / period), start, end, fade=0.2)


def glide(mob):
    """Soaring: wings spread with a slight upward bend, held long, one slow beat; the body banks slowly
    in the wide circles, the head stays level, the tail steers, the fingers flex."""
    length = 6.0
    anim = mob.animation("glide", length, "loop")
    bank = wave(10, length)
    beat, tip_beat = flap(26, 1.0, 0.3, 1.3), flap(14, 1.0, 0.3, 1.3, delay=0.1)
    curve(anim, "body", "rotation", x=-PERCH - DIP + flap(3, 1.0, 0.3, 1.3, delay=0.2), z=bank)
    curve(anim, "neck", "rotation", x=8)
    curve(anim, "head", "rotation", x=PERCH + DIP - 8, z=-0.8 * bank)
    curve(anim, "tail", "rotation", x=TAIL - 10 + wave(3, length, 0.25), y=wave(5, length, 0.1))
    for side in ("right", "left"):
        curve(anim, f"wing_{side}", "scale", x=SPAN)
    curve(anim, "wing_right", "rotation", y=90, z=-84 + beat)
    curve(anim, "wing_left", "rotation", y=-90, z=84 - beat)
    curve(anim, "wing_tip_right", "rotation", z=tip_beat + wave(3, 2))
    curve(anim, "wing_tip_left", "rotation", z=-tip_beat - wave(3, 2, 0.3))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"leg_{side}", "rotation", x=TUCK, y=20 * sign, z=8 * sign)


def fly(mob):
    """Heavy flapping flight: slow deep beats, 0.7 s each (the real bird about 2-3 a second; slowed to
    read as heavy). A quick downstroke with the wing flat and stretched, a slower upstroke with the hand
    bent down and back. At 0 s every part is exactly in GLIDE, so take_off and glide join it."""
    beat, length = 0.7, 1.4
    anim = mob.animation("fly", length, "loop")
    angle = lambda t: 2 * np.pi * np.asarray(t) / beat
    stroke = lambda t: np.sin(angle(t) + 0.2 * np.sin(angle(t)))          # +1 bottom, -1 top; fastest going down
    reach = lambda t: 6 * stroke(t) * (1 + stroke(t))                     # the wing sweeps forward at the bottom
    out = lambda t: 0.25 * np.sin(angle(t)) ** 2
    up = lambda t: (1 - np.cos(angle(t))) / 2                             # 0 mid downstroke, 1 mid upstroke
    rise = lambda t: 0.9 * up(t)
    bank = wave(1.5, length)
    curve(anim, "body", "rotation", x=lambda t: -PERCH - DIP + 2 * np.sin(angle(t)), z=bank)
    curve(anim, "body", "position", y=rise)
    curve(anim, "neck", "rotation", x=lambda t: 8 - 2 * np.sin(angle(t)))
    curve(anim, "head", "rotation", x=PERCH + DIP - 8, z=-0.8 * bank)
    curve(anim, "head", "position", y=lambda t: -0.4 * rise(t))
    curve(anim, "tail", "rotation", x=lambda t: TAIL - 10 + 3 * np.sin(angle(t)), y=wave(4, length))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "scale", x=SPAN)
        curve(anim, f"wing_{side}", "rotation", x=lambda t: 12 * up(t),
              y=lambda t, s=sign: s * (90 + reach(t)), z=lambda t, s=sign: s * (-84 - 38 * stroke(t) + 10 * up(t)))
        curve(anim, f"wing_{side}", "position", x=lambda t, s=sign: s * out(t))
        curve(anim, f"wing_tip_{side}", "rotation", y=lambda t, s=sign: -18 * s * up(t), z=lambda t, s=sign: -26 * s * up(t))
        curve(anim, f"leg_{side}", "rotation", x=TUCK, y=20 * sign, z=8 * sign)
        curve(anim, f"leg_{side}", "position", y=rise)


def take_off(mob):
    """A heavy bird off flat ground: crouched with the wings high and the neck forward, two hops with hard
    downbeats, then a level beat with the legs trailing, into the glide."""
    anim = mob.animation("take_off", 2.2, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.06, "wing_tip_left": 0.06, "tail": 0.08}
    t.at(0, REST).at(0.2, UNFOLD, ease="in").at(0.4, CROUCH, ease="out", lag=tips)
    t.at(0.6, PUSH, ease="in", lag=tips).at(0.85, HOPUP, lag=tips)
    t.at(1.05, PUSH, ease="in", lag=tips)
    t.at(1.4, LIFT, lag=tips)
    t.at(1.7, BEAT, ease="in", lag=tips)
    t.at(2.1, GLIDE, lag=tips).hold(until=2.2, lag={})
    hops = lambda t: 1.5 * (np.sin(np.pi * np.clip((t - 0.55) / 0.3, 0, 1)) + np.sin(np.pi * np.clip((t - 1.0) / 0.3, 0, 1)))
    for part in ("body", "leg_right", "leg_left"):        # the whole bird leaves the ground on each downbeat
        t.add(part, "position", y=hops)
    t.write()


def land(mob):
    """From the glide: the body rears up and the feet swing forward, two braking strokes, the feet touch
    down at 1.0 s and stand from then on; the body gives over them, the wings fold."""
    anim = mob.animation("land", 2.2, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05, "tail": 0.06}
    t.at(0, GLIDE).at(0.35, FLARE, lag=tips).at(0.55, BACKBEAT, ease="in", lag=tips)
    t.at(0.78, FLARE, lag=tips)
    t.at(1.0, TOUCH, ease="in", lag=tips)
    t.at(1.2, GIVE, ease="out", lag=tips)
    t.at(1.5, UNFOLD, ease="in", lag=tips).at(1.85, REST, ease="out", lag={"tail": 0.1})
    t.hold(until=2.2, lag={})
    t.add("tail", "rotation", y=between(wave(8, 0.16), 1.85, 2.15, fade=0.1))      # the feathers settle
    for part in ("body", "leg_right", "leg_left"):        # it comes down the last 1.5 texels
        t.add(part, "position", y=lambda t: 1.5 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)
    t.write()


def eat_ground(mob):
    """At a carcass: the neck thrust out and down into it, tugs, then a pull up and back, a bite every
    1.2 s (two bites and pulls are the loop section, 0.72 to 3.12 s); then the head comes up and the long
    neck swallows in jerks. The wings stay half open over the food."""
    anim = mob.animation("eat_ground", 5.72, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"wing_right": 0.06, "wing_left": 0.06, "tail": 0.08, "head": 0.04}
    t.at(0, REST)
    bites = (0.55, 1.75, 2.95)
    for bite in bites[:2]:
        t.at(bite, BITE, lag=late).hold(until=bite + 0.45)
        t.at(bite + 0.65, PULL, ease="out", lag=late).hold(until=bite + 0.85)
    t.at(bites[2], BITE, lag=late).hold(until=3.12)
    out = 0.72
    t.at(2.95 + out, SWALLOW, lag=late).hold(until=4.2 + out)
    t.at(4.8 + out, REST, lag=late).hold(until=5.0 + out, lag={})
    tugs = sum((between(wave(8, 0.24), bite, bite + 0.45, fade=0.08) for bite in bites[:2]), start=0)
    tugs = tugs + between(wave(8, 0.24), bites[2], 3.2, fade=0.08)
    t.add("head", "rotation", x=tugs, z=between(wave(5, 0.4), 0.6, 3.22, fade=0.1))
    t.add("neck", "rotation", x=between(wave(6, 0.3, -out / 0.3), 3.0 + out, 3.9 + out, fade=0.08))   # swallowing
    t.write()


def warn(mob):
    """Squabbling at food: into the threat (neck low and long, wings half raised, tail up), then two
    hops at the rival with the wings flared and the bill forward, back into the threat each time (the
    loop section, 0.8 to 2.8 s, from the still threat to the still threat); then the wings fold back."""
    anim = mob.animation("warn", 3.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    tips = {"wing_tip_right": 0.06, "wing_tip_left": 0.06, "tail": 0.08}
    t.at(0, REST).at(0.25, RAISED, ease="in").at(0.6, THREAT, ease="out", lag=tips).hold(until=0.8, lag={})
    for start in (0.8, 1.8):
        t.at(start + 0.3, LUNGE, ease="in", lag=tips)
        t.at(start + 0.7, THREAT, ease="settle", lag=tips).hold(until=start + 1.0, lag={})
    t.at(3.1, RAISED, ease="in", lag=tips).at(3.4, REST, ease="out").hold(until=3.6, lag={})
    t.add("head", "rotation", x=between(wave(6, 0.2), 0.9, 2.7, fade=0.1))     # bill jabbing
    t.write()


def bask(mob):
    """Sunning: it stands up a little and opens the wings wide to each side, the hands and fingers spread
    and the tail fanned down, and holds it, the wings shifting slowly (the loop section, 1.4 to 7.4 s,
    two shifts); then it folds them again."""
    anim = mob.animation("bask", 8.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    tips = {"wing_tip_right": 0.1, "wing_tip_left": 0.1, "tail": 0.1}
    t.at(0, REST).at(0.5, RAISED, ease="in").at(1.4, BASK, ease="out", lag=tips).hold(until=7.4, lag={})
    t.at(7.9, RAISED, ease="in", lag=tips).at(8.4, REST, ease="out").hold(until=8.6, lag={})
    t.add("wing_right", "rotation", z=between(wave(3, 3.0), 1.4, 7.4, fade=0.3))
    t.add("wing_left", "rotation", z=between(-wave(3, 3.0, 0.15), 1.4, 7.4, fade=0.3))
    t.write()


def sleep(mob):
    """On a ledge, one action. The way in: it shifts from foot to foot, settles onto its legs, the
    feathers puff, the neck sinks into the ruff and the bill comes to rest on the chest. Asleep (the loop
    section, two breaths): slow breathing, the head riding on it, one flick of the tail. The way out,
    unhurried: the head comes up and looks round, it stands up (the hurry stretch), stretches the neck
    up long, arches both wings over the back and shakes its feathers right."""
    anim = mob.animation("sleep", 19.3, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})
    settle = {"neck": 0.15, "head": 0.25, "tail": 0.1}
    t.at(0, REST).at(1.4, REST.blend(ASLEEP, 0.45), lag=settle)
    t.at(1.8, REST.blend(ASLEEP, 0.35), lag=settle)            # nods, catches itself
    t.at(2.8, ASLEEP, lag=settle).hold(until=WAKE, lag={})
    t.add("body", "rotation", z=between(wave(2, 0.7), 0.3, 1.7, fade=0.3))
    asleep = lambda f: between(f, 3.0, WAKE, fade=0.3)          # the sleeping breath, one in 3 s
    t.add("body", "scale", x=asleep(wave(0.015, 3)))
    t.add("body", "position", y=asleep(wave(0.12, 3)))
    t.add("head", "rotation", x=asleep(wave(1, 3)))
    t.add("tail", "rotation", y=twitch(7.7, 5, 0.5))

    w = WAKE
    tips = {"wing_tip_right": 0.1, "wing_tip_left": 0.1, "tail": 0.1}
    t.at(w + 0.9, ASLEEP.blend(REST, 0.5)).hold(until=w + 2.5)     # awake: the head up, looking round
    t.at(w + 3.3, REST).hold(until=w + 3.8)                       # stands up: the hurry stretch
    t.at(w + 4.6, LONG_NECK, lag={"head": 0.1}).hold(until=w + 5.4)
    t.at(w + 6.0, REST, lag={"head": 0.08}).hold(until=w + 6.15, lag={})
    t.at(w + 6.8, ARCH, lag=tips).hold(until=w + 7.3)
    t.at(w + 7.8, REST, lag=tips)
    t.at(w + 8.1, PUFFED).hold(until=w + 8.7)
    t.at(w + 9.1, REST).hold(until=w + 9.3)
    t.add("neck", "rotation", y=between(wave(15, 1.6, -w / 1.6), w + 0.9, w + 2.5, fade=0.2))   # 25 brought the head into the chest
    t.add("head", "rotation", z=between(wave(12, 0.16, 0.5 - w / 0.16), w + 8.05, w + 8.8, fade=0.1))
    t.add("body", "rotation", z=between(wave(5, 0.16, -w / 0.16), w + 8.1, w + 8.9, fade=0.1))
    t.add("tail", "rotation", y=between(wave(10, 0.16, 0.25 - w / 0.16), w + 8.2, w + 9.1, fade=0.1))
    t.write()



def build():
    mob = Model("griffon_vulture")

    # Legs at the root, as the eagle's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(2, 6, 0))
    leg.add(Box("leg_right", (2, 6, 2))).at((1, 1, -1))
    leg.add(Box("foot_right", (2, 1, 3))).at((1, 0, -2))
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 11))).at((-3, 6, -7))     # z -7..4

    # The neck out of the torso's front, its top 1 below the torso's top, so the part inside, which rises
    # as the neck's front tips down, stays under the back (note 3: flush with the top, it came through).
    neck = body.add(Part("neck", pivot=(0, 10, -7), rotation=(NECK, 0, 0)))
    neck.add(Box("neck", (2, 2, NECK_LENGTH))).at((-1, 9, -9))      # z -9..-4: 2 out of the torso's front at rest

    head = neck.add(Part("head", pivot=(0, 10, -9), rotation=(HEAD, 0, 0)))
    skull = head.add(Box("skull", SKULL)).at((-2, 8, -12))          # z -12..-8: 1 over the neck's end
    beak = head.add(Box("beak", BEAK)).attach(skull, "front", align=["bottom"])
    head.add(Box("hook", (2, 3, 1))).attach(beak, "front", align=["top"])

    tail = body.add(Part("tail", pivot=(0, 7, 4), rotation=(-TAIL, 0, 0)))
    tail.add(Box("tail", (4, 1, 4))).at((-2, 6, 3))                 # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top; folded by FOLD onto the flank.
    wing = Part("wing_right", pivot=(3, 12, -5), rotation=FOLD)
    wing.add(Box("wing_right", (WING_SPAN, 1, WING_CHORD))).at((2, 11, -5))          # 1 into the shoulder
    wrist = 2 + WING_SPAN
    tip = wing.add(Part("wing_tip_right", pivot=(wrist, 12, -5)))
    tip.add(Box("wing_tip_right", (HAND, 1, WING_CHORD - 1))).at((wrist, 11, -5))
    tip.add(Box("fingers_right", (FINGERS, 0, WING_CHORD - 1))).at((wrist + HAND, 12, -5))   # one plane, transparent between the fingers
    body.add(wing)
    body.add(mirror(wing))

    walk(mob)
    breathe(mob)
    sway(mob)
    glide(mob)
    fly(mob)
    take_off(mob)
    land(mob)
    eat_ground(mob)
    warn(mob)
    bask(mob)
    sleep(mob)

    for coat in (None, "juvenile"):                    # the card's [coats]: a texture each, after the main one
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob
