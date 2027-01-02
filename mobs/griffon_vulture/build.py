"""The griffon vulture (the main model).

Size: card 1.1 x 1.0 x 0.5 blocks (length x height x width) -> about 18 long, 16 high, 8 wide texels.
Real bird 93-122 cm long, 6-11 kg; the golden eagle (66-102 cm, 3-6 kg) is 0.9 blocks here, so 1.1
keeps the pair in scale.

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest, as
the golden eagle; the vulture stands lower and more hunched than the eagle's upright perch, so PERCH
is smaller. The neck and head turn back so the head is carried forward, a little above the shoulders.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     leg 2x6x2 (grey, feathered at the top), foot 2x1x4 under it; at the root, as the eagle's
  body               torso 6x6x11
    ruff             4x4x2, the pale collar round the neck's base, 1 of it out of the chest; it leans half as far as the neck
    neck             2x3x8, 5 of it inside the torso at rest, rising out of the chest; it slides into the torso and
                     out of it (2x2x5 along the back's line until December 2026: a grey stick behind a floating head)
      head           skull 4x3x5, long and flat; beak 2x2x2 in front; hook 2x2x1 in front of the beak, 1 lower than it
    tail             one box 4x1x6 from the torso's back, 1 of it inside; short and square
    wing_right/left  inner wing 6 span x 8 chord x 1 thick
      wing_tip_right/left  hand 6 x 7 x 1 from the wrist, its dark finger feathers painted
  Wings are modelled spread (span along x, chord along z) and folded at rest by FOLD, as the eagle's.
  15 boxes, no planes.

Proportion sheet (against the golden eagle, 1.2 x its size, and vanilla's chicken: head 4x6x3 on 6x8x6):
  torso 6x6x11: the eagle's 6x5x9, longer and deeper; 6 wide so the folded wings make the card's 8
  head 4x3x5 + beak 3 = 8 long and low, 0.73 of the torso (eagle 0.78): the vulture's head is small, its neck long
  neck 3 out of the torso: its length shows only when stretched (+3 by moving it out)
  legs: 7 from hip to ground, as the eagle's; the folded wing hangs 3 below the torso
  folded wing 12 from the shoulder: its tip lies beside the tail
  spread span 2 x 12 x SPAN + 6 = 37 texels = 2.3 blocks (real 2.3-2.8 m on 1 m)

Signature features: the long bare white neck out of the pale ruff, the hunched stance, broad
dark-edged wings with finger feathers, the heavy pale horn bill.

Face (front of the skull, 4 wide x 3 high, top row first; E eye at the front corners, on the skull's
sides, K beak, H hook):
  . . . .   row 0   white down
  E K K E   row 1   eye, columns 0 and 3; beak box 2x2x2, rows 1-2, centred
  . H H .   row 2   hook 2x2x1 in front of the beak, 1 lower than it: the bill curves down
  . H H .   below
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.wingbeat import Beat, SideWing, wing_trims, still, strokes

import texture

PERCH = 30            # degrees the body is tipped up about the hips at rest (the eagle: 45)
TAIL = 25             # degrees the tail is raised against the body line, to clear the ground
NECK = 10             # the neck's rest pitch against the body: it rises 40 degrees out of the ruff
HEAD = -PERCH - NECK  # the head carried level
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank

NECK_LENGTH = 8       # the neck box, 5 of it inside the torso at rest
SKULL = (4, 3, 5)
WING_SPAN = 6         # the inner wing
WING_CHORD = 8
HAND = 6              # its last texels the dark finger feathers (painted)
BEAK = (2, 2, 2)

WALK_SWING = 18       # degrees each way: a heavy short-legged bird's step (the eagle: 20)
WALK = 0.86           # seconds a stride: a 0.37 block stride, the plan's 0.43 blocks/s (#253)
SPAN = 1.3            # spread wings stretched along the span: folded at rest they are shorter, as a real wing
DIP = 8               # in flight the body is 8 degrees nose down
TUCK = -85            # legs swung back under the tail in flight
STRIDE = {"left": (0.0, 0.65), "right": (0.5, 0.65)}   # behaviour.md, Gait: alternating, each foot down 65 %
WAKE = 8.0            # sleep: the way out begins
OUT = 3               # how far the neck slides out of the torso when stretched (texels)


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


def carried(lean, turn=0, out=0.0, pitch=0):
    """The head carried on the neck while the body leans `lean`: the neck turned `turn` degrees (up is +) out of its rest
    line and slid `out` texels out of the chest along its own line, the head `pitch` degrees against the horizon.
    Turned down, the neck is lowered so its hidden end stays under the back (note 3); drawn in, the ruff puffs up
    round the head, a little below its top."""
    line = np.radians(NECK + turn)
    hidden_end = np.cos(line) - (NECK_LENGTH - 3 - out) * np.sin(line)       # how high its top edge rises over the pivot
    lowered = max(0.0, hidden_end - 1.6)                                     # the back is 2 above the pivot
    return Pose(neck=rot(turn) + pos(0, out * np.sin(line) - lowered, -out * np.cos(line)),
                ruff=rot(turn / 2) + pos(0, -lowered / 2 - (0.35 if out < 0 else 0), 0) + scale(1.12 if out < 0 else 1, 1, 1),
                head=rot(pitch - lean - turn))


# Poses (offsets from rest). The wing's rest is FOLD, so rot(0, 90, -90 + z) spreads it level with
# the hand lifted z degrees (+z up); the body's rest is PERCH, so rot(-PERCH) lays it level.
# In flight the neck is drawn in and the head carried a little below the shoulders, level.
LEVEL = (Pose(body=rot(-PERCH - DIP), tail=rot(TAIL - 10)) | carried(-PERCH - DIP, 2, -0.6)
         | legs(rot(TUCK, -2, 0) + pos(-0.4, 2.4, -3.5)))
GLIDE = LEVEL | wings(rot(0, 91, -85), tip=rot(0, -3, 5))   # soaring: broad and almost flat, the fingers bent up by the load
BEATING = SideWing(Beat(0.7, slow_down=0.12), span=SPAN, raised=7, depth=33, sweep=92, back=(0, 8))   # the hand hardly swept: over the arm the two would flicker
STRETCHED = LEVEL | BEATING.pose()                          # fly at 0 s: the middle of the downstroke
BRAKING = (Pose(body=rot(-PERCH + 40), tail=rot(TAIL - 30) + scale(1.3, 1, 1)) | carried(-PERCH + 40, -15)
           | legs(rot(45)))                                 # braking: body up and still, feet forward, tail fanned
FLARE = BRAKING | wings(rot(0, 100, -52), tip=rot(0, 0, -20))      # wings up and forward, the hands trailing
BACKBEAT = BRAKING | wings(rot(0, 114, -108), tip=rot(0, 0, 16))    # the braking stroke: forward and down
TOUCH = Pose(body=rot(5), tail=rot(-5)) | carried(5) | wings(rot(0, 95, -50))       # feet down, wings held up
GIVE = (Pose(body=rot(-18) + pos(0, -0.8, 0), tail=rot(-8)) | carried(-18, -2, 0, -3)
        | wings(rot(0, 88, -35), span=1.2))
UNFOLD = Pose(body=rot(-8)) | wings(rot(0, 45, 0), span=1.1)                  # wings opened out from the flank
RAISED = Pose(body=rot(-5)) | wings(rot(0, 90, -20))     # wings up and out: from spread to the flank through here, not through the body
CROUCH = (Pose(body=rot(-18) + pos(0, -1, 0), tail=rot(-10)) | carried(-18, -8, 0.6 * OUT, -3)
          | wings(rot(0, 90, -20)))                                           # take-off: low and forward, wings high
PUSH = (Pose(body=rot(-30), tail=rot(-5)) | carried(-30, 0, 0.6 * OUT, -4)
        | wings(rot(0, 90, -125)))                                            # a hard downbeat on the ground
HOPUP = CROUCH | wings(rot(0, 90, -30))                                       # the wings up again between the hops
LIFT = LEVEL.blend(REST, 0.3) | wings(rot(0, 90, -25))                        # upstroke, legs trailing
BEAT = LEVEL | wings(rot(0, 90, -118))                                        # downbeat, level

# Eating: tipped forward, the neck thrust out and down into the carcass, the wings half open (as the
# real vulture holds them over a carcass against the others).
HALF = wings(rot(0, 35, -10), span=1.05)
BITE = Pose(body=rot(-28) + pos(0, -0.6, 0), tail=rot(10)) | carried(-28, -52, OUT, -31) | HALF
PULL = Pose(body=rot(-18) + pos(0, -0.3, 0), tail=rot(6)) | carried(-18, -36, 0.7 * OUT, -34) | HALF
SWALLOW = Pose(body=rot(-5)) | carried(-5, 14, 0.8 * OUT, 12)   # head up, the neck long

# Threat at food: neck low and forward, wings half raised, tail cocked up, bill towards the rival.
THREAT = (Pose(body=rot(-15) + pos(0, -0.5, 0), tail=rot(-15)) | carried(-15, -28, OUT, -16)
          | wings(rot(0, 90, -45), tip=rot(0, 0, 20), span=1.1) | legs(rot(0)))      # the feet stand between the hops
LUNGE = (Pose(body=rot(-24) + pos(0, 0.6, -1.2), tail=rot(-18)) | carried(-24, -16, OUT, -20)
         | wings(rot(0, 95, -60), tip=rot(0, 0, 25), span=1.15) | legs(rot(-15) + pos(0, 0.6, -1.2)))

# Sunning: upright, wings spread wide to each side and held, hands and fingers open, tail fanned down.
BASK = (Pose(body=rot(10), tail=rot(10)) | carried(10, -4)
        | wings(rot(0, 90, -78), tip=rot(0, 0, -6), span=1.3))

# Asleep: settled on its legs, the neck drawn into the ruff, the head sunk and the bill on the chest.
ASLEEP = Pose(body=rot(-10) + pos(0, -1.4, 0) + scale(1.05, 1, 1), tail=rot(2)) | carried(-10, -8, -2, -18)
# Waking: the neck stretched up long, then both wings arched over the back.
LONG_NECK = Pose(body=rot(5)) | carried(5, 24, OUT, 14)
ARCH = (Pose(body=rot(-12), tail=rot(10)) | carried(-12, 6, 0, 3)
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
    0 to 3 %; neck, ruff and tail keep their size (their pivots are on the centre line)."""
    anim = mob.animation("breathe", 1.6, "loop")
    width = 1.015 + wave(0.015, 1.6)
    curve(anim, "body", "scale", x=width)
    for part in ("neck", "ruff", "tail"):
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


def sway(mob):
    """Standing hunched, the long neck drifts a little: yaw 3 degrees each way over 8 s, a nod of
    1.5 in the same time; the head a little late. Smaller than a mammal's: a bird holds
    its head still, but the vulture's neck is long and loose."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "neck", "rotation", x=wave(1.5, 8.0, 0.25), y=wave(3, 8.0))
    curve(anim, "head", "rotation", x=wave(1, 8.0, 0.2), y=wave(1.5, 8.0, -0.05))


def fly(mob):
    """Heavy flapping flight: slow deep beats, 0.7 s each (the real bird about 2-3 a second; slowed to
    read as heavy). The body is still: the way it flies is the game's."""
    BEATING.fly(mob, LEVEL)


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
    t.at(2.1, STRETCHED, lag=tips).hold(until=2.2, lag={})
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
    t.at(0, STRETCHED).at(0.35, FLARE, lag=tips).at(0.55, BACKBEAT, ease="in", lag=tips)
    t.at(0.78, FLARE, lag=tips)
    t.at(1.0, TOUCH, ease="in", lag=tips)
    t.at(1.2, GIVE, ease="out", lag=tips)
    t.at(1.5, UNFOLD, ease="in", lag=tips).at(1.85, REST, ease="out", lag={"tail": 0.1})
    t.hold(until=2.2, lag={})
    for part in ("body", "leg_right", "leg_left"):        # it comes down the last 1.5 texels
        t.add(part, "position", y=lambda t: 1.5 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)
    t.write()


def eat_ground(mob):
    """At a carcass: the neck thrust out and down into it, held, then pulled up and back (one bite and pull is the
    loop section, 0.72 to 1.92 s); then the head comes up and the long neck swallows. The wings stay half open
    over the food."""
    anim = mob.animation("eat_ground", 4.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"wing_right": 0.06, "wing_left": 0.06, "tail": 0.08, "head": 0.04}
    t.at(0, REST).at(0.55, BITE, lag=late).hold(until=1.0)
    t.at(1.25, PULL, ease="out", lag=late).hold(until=1.4)
    t.at(1.75, BITE, lag=late).hold(until=2.0)
    t.at(2.6, SWALLOW, lag=late).hold(until=3.8)
    t.at(4.4, REST, lag=late).hold(until=4.6, lag={})
    t.add("neck", "rotation", x=between(wave(5, 0.8, -2.7 / 0.8), 2.7, 3.5, fade=0.1))     # the gulp
    t.write()


def warn(mob):
    """Squabbling at food: into the threat (neck low and long, wings half raised, tail up), then a
    hop at the rival with the wings flared and the bill forward and back into the threat (the
    loop section, 0.8 to 1.8 s, from the still threat to the still threat); then the wings fold back."""
    anim = mob.animation("warn", 2.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    tips = {"wing_tip_right": 0.06, "wing_tip_left": 0.06, "tail": 0.08}
    t.at(0, REST).at(0.25, RAISED, ease="in").at(0.6, THREAT, ease="out", lag=tips).hold(until=0.8, lag={})
    t.at(1.1, LUNGE, ease="in", lag=tips).at(1.5, THREAT, ease="settle", lag=tips).hold(until=1.8, lag={})
    t.at(2.1, RAISED, ease="in", lag=tips).at(2.4, REST, ease="out").hold(until=2.6, lag={})
    t.write()


def bask(mob):
    """Sunning: it stands up a little and opens the wings wide to each side, the hands spread
    and the tail fanned down, and holds it, the wings shifting slowly (the loop section, 1.4 to 4.4 s,
    one shift); then it folds them again."""
    anim = mob.animation("bask", 5.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    tips = {"wing_tip_right": 0.1, "wing_tip_left": 0.1, "tail": 0.1}
    t.at(0, REST).at(0.5, RAISED, ease="in").at(1.4, BASK, ease="out", lag=tips).hold(until=4.4, lag={})
    t.at(4.9, RAISED, ease="in", lag=tips).at(5.4, REST, ease="out").hold(until=5.6, lag={})
    t.add("wing_right", "rotation", z=between(wave(3, 3.0, -1.4 / 3), 1.4, 4.4, fade=0.1))
    t.add("wing_left", "rotation", z=between(-wave(3, 3.0, -1.4 / 3), 1.4, 4.4, fade=0.1))
    t.write()


def sleep(mob):
    """On a ledge, one action. The way in: it shifts from foot to foot, settles onto its legs, the
    feathers puff, the neck sinks into the ruff and the bill comes to rest on the chest. Asleep (the loop
    section, one breath): slow breathing, the head riding on it. The way out,
    unhurried: the head comes up and looks round, it stands up (the hurry stretch), stretches the neck
    up long, arches both wings over the back and shakes its feathers right."""
    anim = mob.animation("sleep", 17.3, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})
    settle = {"neck": 0.15, "head": 0.25, "tail": 0.1}
    t.at(0, REST).at(1.4, REST.blend(ASLEEP, 0.45), lag=settle)
    t.at(1.8, REST.blend(ASLEEP, 0.35), lag=settle)            # nods, catches itself
    t.at(2.8, ASLEEP, lag=settle).hold(until=WAKE, lag={})
    t.add("body", "rotation", z=between(wave(2, 1.4, -0.3 / 1.4), 0.3, 1.7, fade=0.2))
    asleep = lambda f: between(f, 3.0, WAKE, fade=0.3)          # the sleeping breath, one in 4 s
    t.add("body", "scale", x=asleep(wave(0.015, 4)))
    t.add("body", "position", y=asleep(wave(0.12, 4)))
    t.add("head", "rotation", x=asleep(wave(1, 4)))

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
    t.add("head", "rotation", z=between(wave(8, 0.4, 0.4 - w / 0.4), w + 8.05, w + 8.85, fade=0.1))
    t.add("body", "rotation", z=between(wave(4, 0.4, -(w + 8.1) / 0.4), w + 8.1, w + 8.9, fade=0.1))
    t.add("tail", "rotation", y=between(wave(6, 0.4, -(w + 8.2) / 0.4), w + 8.2, w + 9.0, fade=0.1))
    t.write()



def build():
    mob = Model("griffon_vulture")

    # Legs at the root, as the eagle's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(2, 6, 0))
    leg.add(Box("leg_right", (2, 6, 2))).at((1, 1, -1))
    leg.add(Box("foot_right", (2, 1, 4))).at((1, 0, -3))         # one flat foot, two texels of it in front of the leg
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 11))).at((-3, 6, -7))     # z -7..4

    # The neck rises out of the chest, its hidden end sloping down into the torso, under the back (note 3: along the
    # back it came through when tipped).
    ruff = body.add(Part("ruff", pivot=(0, 10, -7), rotation=(NECK, 0, 0)))
    ruff.add(Box("ruff", (4, 4, 2))).at((-2, 8, -8))
    neck = body.add(Part("neck", pivot=(0, 10, -7), rotation=(NECK, 0, 0)))
    neck.add(Box("neck", (2, 3, NECK_LENGTH))).at((-1, 8, -10))

    head = neck.add(Part("head", pivot=(0, 10, -9), rotation=(HEAD, 0, 0)))
    skull = head.add(Box("skull", SKULL)).at((-2, 9, -13))          # 1 back over the neck's end
    beak = head.add(Box("beak", BEAK)).attach(skull, "front", align=["bottom"])
    head.add(Box("hook", (2, 2, 1))).attach(beak, "front", align=["top"], offset={"top": -1})

    tail = body.add(Part("tail", pivot=(0, 7, 4), rotation=(-TAIL, 0, 0)))
    tail.add(Box("tail", (4, 1, 6))).at((-2, 6, 3))                 # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top; folded by FOLD onto the flank.
    wing = Part("wing_right", pivot=(3, 12, -6), rotation=FOLD)
    wing.add(Box("wing_right", (WING_SPAN, 1, WING_CHORD))).at((3, 11, -6))          # from the shoulder on
    wrist = 3 + WING_SPAN
    tip = wing.add(Part("wing_tip_right", pivot=(wrist, 12, -6)))
    tip.add(Box("wing_tip_right", (HAND, 1, WING_CHORD - 1))).at((wrist, 11, -6))
    body.add(wing)
    body.add(mirror(wing))

    walk(mob)
    breathe(mob)
    sway(mob)
    still(mob, "glide", GLIDE)
    strokes(mob, "brake", Beat(0.7), FLARE, BACKBEAT, late={"wing_tip_right": 0.1, "wing_tip_left": 0.1})
    wing_trims(mob, Pose(tail=rot(-8)) | legs(rot(42)))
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
