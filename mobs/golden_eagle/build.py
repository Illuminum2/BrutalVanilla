"""The golden eagle (the main model).

Size: card 0.9 x 0.8 x 0.5 blocks (length x height x width) -> about 14 long, 13 high, 8 wide texels.

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest
(as vanilla's parrot); the head turns back by the same angle so it sits level. Flying turns the
body back down to level.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     feathered leg ("trousers") 2x6x2, 1 into the body; foot 2x1x3 with the talons (3x1x4 until note 18)
  body               torso 6x5x9 (6 high until note 17)
    head             skull 4x5x4; beak 2x2x2; hook 2x3x1 in front of the beak, hanging 1 below it
    tail             a slab 4x1x5 from the torso's back, 1 of it inside; a feather plane 4x3 at its end (note 15)
    wing_right/left  inner wing 6 span (1 of it into the shoulder) x 7 chord (note 10: 6 -> 7) x 1 thick, from the shoulder at the torso's top edge
      wing_tip_right/left  hand 5 x 6 x 1 from the wrist (note 10: 5 -> 6); three finger planes 1 wide, 3-4 long
  Wings are modelled spread (span along x, chord along z) and folded at rest by the part rotation
  FOLD: swept back along the body and rolled down to hang over the flank.
  15 boxes and 6 finger planes.

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3):
  head 4 wide on a 6-wide body, as the chicken; head 5 high
  torso 9 long: head length 4 + beak 3 = 0.78 of it (chicken 0.83); the beak is the eagle's mark
  legs: 7 from hip to ground of a 17 height (chicken 5 of 16); 1 longer than first built, so the folded wing tips clear the ground at the 45 degree perch (note 2)
  folded wing 13 long = torso 9 + tail 6 - 2 (shoulder 2 behind the chest): tips reach the tail's end
  spread span 2 x (1 + 13) + 6 = 34 texels = 2.1 blocks, 2.4 x the length (real eagle about 2.4)

Signature features: the heavy hooked beak, the upright perch, broad wings with finger feathers
(the spread wing), feathered legs, the golden nape (texture).

Face (front of the skull, 4 wide x 5 high, top row first; B brow, E eye at the front corners,
K beak, H hook; the eyes sit on the skull's sides at its front, seen at the corners from the front):
  . . . .   row 0
  B . . B   row 1   brow ridge over the eye (texture)
  E . . E   row 2   eye, columns 0 and 3
  . K K .   row 3   beak box 2x2x2, rows 3-4 (y 1-2 above the skull's bottom), centred
  . K K .   row 4
  . H H .   below   hook 2x3x1 in front of the beak, from its top to 1 below it
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 45            # degrees the body is tipped up about the hips at rest
TAIL = 35             # degrees the tail is raised against the body line, to clear the ground
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank

WALK_SWING = 20       # degrees each way: a short-legged bird's step
SPAN = 1.35           # spread wings stretched along the span: folded at rest they are shorter, as a real wing (note 13)
DIP = 10              # in flight the body is 10 degrees nose down, the head level and 1 forward (note 14)
TUCK = -85            # legs swung back under the tail in flight
STRIDE = {"left": (0.0, 0.65), "right": (0.5, 0.65)}   # behaviour.md, Gait: alternating, each foot down 65 %
WAKE = 10.0           # sleep: the way out begins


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


# Poses (offsets from rest). The wing's rest is FOLD, so rot(0, 90, -90 + z) spreads it level with
# the hand lifted z degrees (+z up); the body's rest is PERCH, so rot(-PERCH) lays it level.
# In flight the legs (at the root) swing back under the tail, turned out 20 degrees to clear it.
LEVEL = Pose(body=rot(-PERCH - DIP), head=rot(PERCH + DIP) + pos(0, 0, -1), tail=rot(TAIL - 10)) | legs(rot(TUCK, 20, 8))
GLIDE = LEVEL | wings(rot(0, 90, -85))                      # spread, a slight upward bend
STOOP = (Pose(body=rot(-PERCH - 40), head=rot(PERCH - 10), tail=rot(TAIL)) | legs(rot(TUCK - 20, 20, 8))
         | wings(rot(0, 30, 0), tip=rot(0, -20, 0), span=1.1))        # half folded: opened 30 from the flank, chord straight down
TUCKING = GLIDE.blend(STOOP, 0.3) | wings(rot(0, 90, -15))   # stoop: the wings roll down before they sweep back
OPENING = STOOP.blend(GLIDE, 0.4) | wings(rot(0, 90, -15))    # stoop: the wings swing forward rolled down, then open
FLARE = (Pose(body=rot(-PERCH + 40), head=rot(PERCH - 40), tail=rot(TAIL - 20)) | legs(rot(50))
         | wings(rot(0, 100, -70)))                         # braking: body up, wings forward and up, feet forward
UNFOLD = Pose(body=rot(-8)) | wings(rot(0, 45, 0), span=1.1)             # take-off: wings opened out from the flank first
RAISED = Pose(body=rot(-15), tail=rot(-10)) | wings(rot(0, 90, -20))     # take-off: crouched forward, wings high
PUSH = Pose(body=rot(-30), head=rot(10)) | wings(rot(0, 90, -125))       # first downbeat, still on the ground
LIFT = LEVEL.blend(REST, 0.3) | wings(rot(0, 90, -25))                   # second upstroke, legs trailing
BEAT = LEVEL | wings(rot(0, 90, -115))                                   # second downbeat, level
MANTLE = (Pose(body=rot(-25), head=rot(5), tail=rot(15))
          | wings(rot(0, 100, -125), tip=rot(0, 0, -25)))   # wings spread low over prey, hunched
CHEST = Pose(head=rot(-42))                                 # preen: beak into the chest feathers
FLANK = Pose(head=rot(10, 100, 0), wing_left=rot(0, -12, 0))   # preen: beak to the left wing, lifted a little

# Landing: the legs at rest from the touchdown on, so the feet stand while the body gives over them.
BACKBEAT = (Pose(body=rot(-PERCH + 48), head=rot(PERCH - 48), tail=rot(TAIL - 35)) | legs(rot(40))
            | wings(rot(0, 115, -105)))                        # the braking stroke: wings forward and down
TOUCH = (Pose(body=rot(5), head=rot(-5), tail=rot(-5)) | wings(rot(0, 95, -50)))     # feet down, wings held up
GIVE = (Pose(body=rot(-22) + pos(0, -0.8, 0), head=rot(18), tail=rot(-8)) | wings(rot(0, 88, -35), span=1.25))

# Eating: tipped forward about the hips over the prey under its feet, the beak down to it.
BITE = (Pose(body=rot(-78) + pos(0, -0.8, 0), head=rot(-22), tail=rot(15)) | wings(rot(0, 8, 0), span=1))
PULL = (Pose(body=rot(-58) + pos(0, -0.4, 0), head=rot(8), tail=rot(8)) | wings(rot(0, 12, 0), span=1))
SWALLOW = Pose(body=rot(-18), head=rot(26), tail=rot(0))

# Asleep: settled on its legs, the head sunk into the shoulders, feathers puffed.
ASLEEP = Pose(body=rot(-12) + pos(0, -1.4, 0) + scale(1.05, 1, 1), head=rot(4) + pos(0, -1.7, 0.6), tail=rot(2))

# Waking: one wing and the leg of its side stretched out back, then both wings arched over the back.
SIDE_STRETCH = Pose(body=rot(-12, 0, 4), head=rot(10, 0, -4), tail=rot(8, -14, 0), leg_left=rot(-40) + pos(0, 1, 0),
                    wing_left=rot(90, -40, 84) + scale(1.3, 1, 1))
ARCH = (Pose(body=rot(-38), head=rot(26) + pos(0, 0, -0.5), tail=rot(10))
        | wings(rot(20, 60, -45), tip=rot(0, -35, 0), span=1.1))
PUFFED = Pose(body=scale(1.08, 1, 1))                       # the rousing shake: feathers on end
POSES = {"backbeat": BACKBEAT, "touch": TOUCH, "give": GIVE, "bite": BITE, "pull": PULL, "swallow": SWALLOW,
         "asleep": ASLEEP, "side_stretch": SIDE_STRETCH, "arch": ARCH, "level": LEVEL, "glide": GLIDE, "stoop": STOOP, "tucking": TUCKING, "opening": OPENING, "flare": FLARE, "unfold": UNFOLD, "raised": RAISED, "push": PUSH,
         "lift": LIFT, "beat": BEAT, "mantle": MANTLE, "chest": CHEST, "flank": FLANK}


def walk(mob):
    """A slow rolling stride on alternating feet (behaviour.md, Gait): the body rolls over the planted
    foot, the head holds still against it, the tail and the folded wings follow late and small."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, STRIDE, swing=WALK_SWING, body=gait.body_motion(roll=3, heave=0.25))   # roll 3 keeps the legs' lean under 3 degrees; sway would add more
    gait.follow(anim, "head", "body", lag=0.0, scale=(0, 0, -0.8))       # the head stays level
    gait.follow(anim, "tail", "body", lag=0.12, scale=(0, -1.2, 0.5))
    return anim


def breathe(mob):
    """Breathing while it stands: the body widens and narrows, one breath in 1.2 s, 0 to 3 % (0.18 texel on the
    6-wide torso; the small row of the ambients for a 0.9-block mob, its slow end for a large bird). Head and tail
    keep their size and place. The folded wings are not counter-scaled: they ride out on the flanks with the body
    (own_scale would scale them along the wrong axis, since their rest rotation turns the body's width into their
    thickness)."""
    anim = mob.animation("breathe", 2.4, "loop")
    width = 1.015 + wave(0.015, 1.2)
    curve(anim, "body", "scale", x=width)
    for part in ("head", "tail"):                     # pivots on the body's centre line: no position to keep
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


def preen(mob):
    """Beak through the chest in nibbles, then along the left wing, back to the chest: the loop section,
    0.625 to 3.875 s, goes round once from the chest. The way out lowers the head and gives a whole-body
    rouse shake."""
    anim = mob.animation("preen", 5.9, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    t.at(0, REST).at(0.5, CHEST).hold(until=1.6)
    t.at(2.1, FLANK, lag={"wing_left": 0.15}).hold(until=3.1)
    t.at(3.6, CHEST, lag={"wing_left": 0.1}).hold(until=4.0, lag={})
    out = 0.9                                  # the rouse shake as it was, 0.9 s later
    t.at(3.5 + out, REST)
    nibbles = wave(6, 0.25)                    # 13 nibbles apart at the seam
    t.add("head", "rotation", x=between(nibbles, 0.5, 1.6, fade=0.1) + between(wave(5, 0.3), 2.1, 3.1, fade=0.1)
          + between(nibbles, 3.6, 4.0, fade=0.1))
    t.add("body", "rotation", z=between(wave(5, 0.16, -out / 0.16), 3.7 + out, 4.5 + out, fade=0.1))
    t.add("tail", "rotation", y=between(wave(10, 0.16, 0.25 - out / 0.16), 3.8 + out, 4.7 + out, fade=0.1))
    t.write()
    own_scale(anim, "body", x=1 + between(wave(0.06, 1.6, 0.25 - out / 1.6) + 0.06, 3.5 + out, 4.7 + out, fade=0.3) * 0.5)   # feathers puffed


def flap(amount, period, start, end, delay=0.0):
    """Slow deep wing beats between start and end, faded in and out: + up, - down."""
    return between(wave(amount, period, -delay / period), start, end, fade=0.2)


def glide(mob):
    """Soaring: wings spread with a slight upward bend, two slow deep beats, then a long glide;
    the body banks slowly, the head stays level, the tail steers."""
    length = 4.0
    anim = mob.animation("glide", length, "loop")
    bank = wave(8, length)
    beat, tip_beat = flap(32, 0.8, 0.2, 1.8), flap(18, 0.8, 0.2, 1.8, delay=0.08)
    curve(anim, "body", "rotation", x=-PERCH - DIP + flap(3, 0.8, 0.2, 1.8, delay=0.2), z=bank)
    curve(anim, "head", "rotation", x=PERCH + DIP, z=-0.8 * bank)
    curve(anim, "head", "position", z=-1)                                  # the head reaches out (note 14)
    curve(anim, "tail", "rotation", x=TAIL - 10 + wave(3, length, 0.25), y=wave(5, length, 0.1))
    for side in ("right", "left"):
        curve(anim, f"wing_{side}", "scale", x=SPAN)
    curve(anim, "wing_right", "rotation", y=90, z=-85 + beat)
    curve(anim, "wing_left", "rotation", y=-90, z=85 - beat)
    curve(anim, "wing_tip_right", "rotation", z=tip_beat + wave(2, 2))
    curve(anim, "wing_tip_left", "rotation", z=-tip_beat - wave(2, 2, 0.3))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"leg_{side}", "rotation", x=TUCK, y=20 * sign, z=8 * sign)


def fly(mob):
    """Flapping flight: deep, laboured beats (the real eagle: 6-8 of them between glides). A quick downstroke with
    the wing flat and stretched, a slower upstroke with the wing turned up at its leading edge and the
    hand bent down and back. At 0 s every part is exactly in GLIDE, so take_off and glide join it."""
    beat, length = 0.6, 1.2
    anim = mob.animation("fly", length, "loop")
    angle = lambda t: 2 * np.pi * np.asarray(t) / beat
    stroke = lambda t: np.sin(angle(t) + 0.2 * np.sin(angle(t)))          # +1 bottom, -1 top; fastest going down
    reach = lambda t: 6 * stroke(t) * (1 + stroke(t))                     # the wing sweeps 12 degrees forward at the bottom
    out = lambda t: 0.25 * np.sin(angle(t)) ** 2                          # the shoulder gives, so the wing sinks less into the body
    up = lambda t: (1 - np.cos(angle(t))) / 2                             # 0 mid downstroke, 1 mid upstroke
    rise = lambda t: 0.9 * up(t)                                          # the downstroke lifts the body, the upstroke lets it sink
    bank = wave(1.5, length)
    curve(anim, "body", "rotation", x=lambda t: -PERCH - DIP + 2 * np.sin(angle(t)), z=bank)
    curve(anim, "body", "position", y=rise)
    curve(anim, "head", "rotation", x=lambda t: PERCH + DIP - 2 * np.sin(angle(t)), z=-0.8 * bank)   # held level
    curve(anim, "head", "position", y=lambda t: -0.6 * rise(t), z=-1)     # the neck takes up most of the bob
    curve(anim, "tail", "rotation", x=lambda t: TAIL - 10 + 3 * np.sin(angle(t)), y=wave(4, length))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "scale", x=SPAN)
        curve(anim, f"wing_{side}", "rotation", x=lambda t: 12 * up(t),
              y=lambda t, s=sign: s * (90 + reach(t)), z=lambda t, s=sign: s * (-85 - 38 * stroke(t) + 10 * up(t)))
        curve(anim, f"wing_{side}", "position", x=lambda t, s=sign: s * out(t))
        curve(anim, f"wing_tip_{side}", "rotation", y=lambda t, s=sign: -18 * s * up(t), z=lambda t, s=sign: -26 * s * up(t))
        curve(anim, f"leg_{side}", "rotation", x=TUCK, y=20 * sign, z=8 * sign)
        curve(anim, f"leg_{side}", "position", y=rise)                    # the legs are at the root: they go with the body


def land(mob):
    """From the glide: the body rears up and the feet swing forward, two braking strokes, the feet
    touch down at 1.0 s and stand from then on; the body gives over them, the wings fold."""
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
    for part in ("body", "leg_right", "leg_left"):        # it comes down the last 1.5 texels, so the feet swing clear of the ground
        t.add(part, "position", y=lambda t: 1.5 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)
    t.write()


def eat_ground(mob):
    """Tearing at prey held under its feet: the beak goes down to it, two short tugs and a long pull up
    and back each time, a bite every 1.2 s (two bites and pulls are the loop section, 0.72 to 3.12 s); from
    the third bite the head comes up to swallow in jerks."""
    anim = mob.animation("eat_ground", 5.72, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"wing_right": 0.06, "wing_left": 0.06, "tail": 0.08}
    t.at(0, REST)
    bites = (0.55, 1.75, 2.95)
    for bite in bites[:2]:
        t.at(bite, BITE, lag=late).hold(until=bite + 0.45)
        t.at(bite + 0.65, PULL, ease="out", lag=late).hold(until=bite + 0.85)
    t.at(bites[2], BITE, lag=late).hold(until=3.12)
    out = 0.72                                                 # the swallow as it was, 0.72 s later
    t.at(2.95 + out, SWALLOW, lag=late).hold(until=4.2 + out)
    t.at(4.8 + out, REST, lag=late).hold(until=5.0 + out, lag={})
    tugs = sum((between(wave(7, 0.24), bite, bite + 0.45, fade=0.08) for bite in bites[:2]), start=0)
    tugs = tugs + between(wave(7, 0.24), bites[2], 3.2, fade=0.08)   # the seam where a tug passes the middle
    t.add("head", "rotation", x=tugs + between(wave(9, 0.3, -out / 0.3), 3.0 + out, 3.6 + out, fade=0.08),
          z=between(wave(5, 0.4), 0.6, 3.22, fade=0.1))
    t.write()

def sleep(mob):
    """Perched, one action. The way in: it shifts its weight from foot to foot, settles onto its legs, the
    feathers puff and the head sinks into the shoulders. Asleep (the loop section, two breaths): slow
    breathing under puffed feathers, the head riding on it, one flick of the tail. The way out, unhurried:
    the head comes out of the shoulders and looks round, it stands up (the hurry stretch), the left wing
    and leg are stretched back, then both wings arched over the back, and a rousing shake puts the
    feathers right."""
    anim = mob.animation("sleep", 19.3, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})   # so the loop section closes
    settle = {"head": 0.2, "tail": 0.1}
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
    t.at(w + 0.9, ASLEEP.blend(REST, 0.5)).hold(until=w + 2.5)     # awake: the head out, looking round
    t.at(w + 3.3, REST).hold(until=w + 3.8)                       # stands up: the hurry stretch
    t.at(w + 4.6, SIDE_STRETCH, lag={"wing_left": 0.1}).hold(until=w + 5.4)
    t.at(w + 6.0, REST, lag={"wing_left": 0.08}).hold(until=w + 6.15, lag={})
    t.at(w + 6.8, ARCH, lag=tips).hold(until=w + 7.3)
    t.at(w + 7.8, REST, lag=tips)
    t.at(w + 8.1, PUFFED).hold(until=w + 8.7)
    t.at(w + 9.1, REST).hold(until=w + 9.3)
    t.add("head", "rotation", y=between(wave(28, 1.6, -w / 1.6), w + 0.9, w + 2.5, fade=0.2),
          z=between(wave(12, 0.16, 0.5 - w / 0.16), w + 8.05, w + 8.8, fade=0.1))
    t.add("body", "rotation", z=between(wave(5, 0.16, -w / 0.16), w + 8.1, w + 8.9, fade=0.1))
    t.add("tail", "rotation", y=between(wave(10, 0.16, 0.25 - w / 0.16), w + 8.2, w + 9.1, fade=0.1))
    t.write()

def stoop(mob):
    """From the glide: wings half folded, the dive held, then the wings open and the feet swing forward;
    it pulls out of the dive back into the glide, the pose fly starts with."""
    anim = mob.animation("stoop", 3.0, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.08, "wing_tip_left": 0.08, "tail": 0.1}
    feet = {**tips, "leg_right": 0.1, "leg_left": 0.1}
    t.at(0, GLIDE).at(0.2, TUCKING, ease="in").at(0.5, STOOP, ease="out", lag={"tail": 0.1}).hold(until=1.6)
    t.at(1.75, OPENING, ease="in")
    t.at(1.95, FLARE, ease="overshoot", amount=0.08, lag=feet).hold(until=2.3, lag={})
    t.at(2.85, GLIDE, lag=feet).hold(until=3.0, lag={})
    t.write()

def take_off(mob):
    """A crouch with the wings raised, a hard first downbeat, a second beat with the legs trailing,
    into the glide."""
    anim = mob.animation("take_off", 1.6, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.06, "wing_tip_left": 0.06, "tail": 0.08}
    t.at(0, REST).at(0.15, UNFOLD, ease="in").at(0.3, RAISED, ease="out", lag=tips)
    t.at(0.5, PUSH, ease="in", lag=tips)
    t.at(0.85, LIFT, lag=tips)
    t.at(1.1, BEAT, ease="in", lag=tips)
    t.at(1.5, GLIDE, lag=tips)
    t.write()


def mantle(mob):
    """Wings spread low over prey and hunched (the way in), held with the wings shifting (the loop section,
    two of their waves), folded again (the way out). The head is left to the game, which looks round."""
    anim = mob.animation("mantle", 6.8, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    tips = {"wing_tip_right": 0.08, "wing_tip_left": 0.08}
    # through take_off's RAISED, wings up and out: straight from the flank they would pass 2.5 texels through the body
    t.at(0, REST).at(0.35, RAISED, ease="in").at(1.0, MANTLE, ease="out", lag=tips).hold(until=5.8, lag={})
    t.at(6.3, RAISED, ease="in", lag=tips).at(6.7, REST, ease="out").hold(until=6.8, lag={})
    t.add("wing_right", "rotation", z=between(wave(2, 2), 1.0, 5.8, fade=0.3))
    t.add("wing_left", "rotation", z=between(-wave(2, 2, 0.1), 1.0, 5.8, fade=0.3))
    t.write()

def build():
    mob = Model("golden_eagle")

    # Legs at the root, as the goblin's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(2, 6, 0))
    leg.add(Box("leg_right", (2, 6, 2))).at((1, 1, -1))
    leg.add(Box("foot_right", (2, 1, 3))).at((1, 0, -2))   # 2x1x3 under the leg (note 18: 3x1x4)
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (6, 5, 9))).at((-3, 6, -6))   # 5 high, slimmer (note 17); the belly 1 higher

    head = body.add(Part("head", pivot=(0, 11, -5), rotation=(-PERCH, 0, 0)))   # the neck, at the chest's top
    skull = head.add(Box("skull", (4, 5, 4))).at((-2, 10, -7))
    beak = head.add(Box("beak", (2, 2, 2))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    # The hook: a 2x3x1 block in front of the beak, from its top to 1 below it, the beak's grey
    # (a plane was tried in notes 4 and 11; back to a block in note 12)
    head.add(Box("hook", (2, 3, 1))).attach(beak, "front", align=["top"])

    tail = body.add(Part("tail", pivot=(0, 7, 3), rotation=(-TAIL, 0, 0)))
    tail_box = tail.add(Box("tail", (4, 1, 5))).at((-2, 6, 2))   # 1 into the torso
    # The feather ends: a plane continuing the tail's underside, its end ragged in the texture (note 15)
    tail.add(Box("tail_feathers", (4, 0, 3))).attach(tail_box, "back", align=["bottom"])

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top. The shoulder pivot is on the torso's top edge, so the wing turns
    # about the edge it meets the body at (note 19); folded, the wing lies on the flank as before.
    wing = Part("wing_right", pivot=(3, 11, -4), rotation=FOLD)
    wing.add(Box("wing_right", (6, 1, 7))).at((2, 10, -4))   # 1 into the shoulder
    tip = wing.add(Part("wing_tip_right", pivot=(8, 11, -4)))
    tip.add(Box("wing_tip_right", (5, 1, 6))).at((8, 10, -4))
    for n, (z, length) in enumerate(((-4, 3), (-2, 4), (0, 3))):
        tip.add(Box(f"finger_{n}_right", (length, 0, 1))).at((13, 11, z))
    body.add(wing)
    body.add(mirror(wing))

    walk(mob)
    breathe(mob)
    preen(mob)
    glide(mob)
    fly(mob)
    stoop(mob)
    take_off(mob)
    land(mob)
    mantle(mob)
    eat_ground(mob)
    sleep(mob)

    for coat in (None, "juvenile"):                    # the card's [coats]: a texture each, after the main one
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob
