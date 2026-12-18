"""The European herring gull (the main model).

Size: card 0.6 x 0.5 x 0.25 blocks (length x height x width) -> about 10 long, 8 high, 4 wide texels.
The real gull is 0.55-0.65 m long; at the golden eagle's scale (0.85 m real -> 0.93 blocks) that is
about 0.6 blocks, as the card says. The folded wings lie outside the 4-wide torso, so the model is
6 wide.

The body is built level and tipped up PERCH degrees about the hips at rest (a gull stands with its
back sloping gently down to the tail, far flatter than the eagle's 45); the head turns back by the
same angle so it sits level.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     leg 1x2x1, 1 into the body; webbed foot 2x1x3 under it, toes forward
  body               torso 4x4x5
    head             skull 4x3x3; beak (upper mandible) 2x1x2
      bill           lower mandible 2x1x2 under the beak, hinged at its back: opens in the call
    tail             a slab 4x1x3 from the torso's back, 1 of it inside
    wing_right/left  inner wing 4 span (1 into the shoulder) x 4 chord x 1 thick, from the shoulder at the torso's top edge
      wing_tip_right/left  hand 4 span x 2 chord x 1: the narrow black tips, reaching 1 past the tail when folded
  Wings are modelled spread (span along x, chord along z) and folded at rest by the part rotation FOLD,
  as the golden eagle's. 13 boxes (golden eagle 20, vanilla chicken 8, parrot 11).

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3; golden eagle:
skull 4x5x4 on a torso 6x5x9, legs 2x6x2):
  head 4 wide = the torso, 0.67 of the 6-wide body with the folded wings (chicken 0.67, eagle 0.67)
  skull 3 long + beak 2 = 5 = 0.83 of the 5-long torso: long for the eagle's rule, kept so the yellow bill reads (chicken 0.83, eagle 0.78)
  legs: 3 from hip to ground of a ~9 height (chicken 5 of 16): a gull stands on short legs
  folded wing 8 long from 1 in front of the shoulder: the tips cross 1 past the tail's end
  spread span 2 x (3 + 4) x SPAN + 4 = 22.9 texels = 1.4 blocks, 2.1 x the length (real gull 1.4 m / 0.6 m = 2.3)

Signature features: the long wings with black tips past the tail, the yellow bill with the red spot
(texture), the white head on a pale grey back (texture), the level, horizontal stance.

Face (front of the skull, 4 wide x 3 high, top row first; E eye at the front corners on the skull's
sides, K beak, L lower mandible; centred columns 1-2):
  E . . E   row 0   eye, columns 0 and 3 (texture; pale yellow iris)
  . K K .   row 1   beak 2x1x2, 1 above the skull's bottom
  . L L .   row 2   bill 2x1x2, level with the skull's bottom (red spot near its tip, texture)
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 15            # degrees the body is tipped up about the hips at rest
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank
SPAN = 1.35           # spread wings stretched along the span: folded at rest they are shorter, as a real wing

# The adult and the young form's chick (texels, w x h x l). sink: how far the skull sits below
# the torso's top (the chick's head sits low on its round body, without a neck).
ADULT = dict(leg=(1, 2, 1), foot=(2, 1, 3), torso=(4, 4, 5), skull=(4, 3, 3), sink=0, beak=2, tail=(4, 1, 3),
             wing=(4, 1, 4), tip=(4, 1, 2), peck=-46, sit=-1.6)
CHICK = dict(leg=(1, 1, 1), foot=(2, 1, 2), torso=(4, 3, 4), skull=(4, 3, 3), sink=1, beak=1, tail=(4, 1, 2),
             wing=(2, 1, 2), tip=(1, 1, 1), peck=-28, sit=-0.9)
# peck: the body's tip forward that brings the bill to the ground; sit: how far the body sinks to sit

WALK_SWING = 32       # degrees each way: with the 0.44 s cycle a 0.38 block stride, the plan's 0.86 blocks/s (#253)
STROKE = 0.47         # seconds a paddle cycle: the 0.405 block stroke at the plan's 0.86 blocks/s (#253)
TUCK = -80            # legs swung back under the tail in flight
STRIDE = {"left": (0.0, 0.6), "right": (0.5, 0.6)}   # behaviour.md, Gait: alternating, each foot down 60 %
WAKE = 9.0            # sleep: the way out begins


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
# the arm lifted z degrees (+z up); the body's rest is PERCH, so rot(-PERCH) lays it level.
LEVEL = Pose(body=rot(-PERCH), head=rot(PERCH) + pos(0, 0, -0.5)) | legs(rot(TUCK, 15, 6))
GLIDE = LEVEL | wings(rot(0, 90, -82), tip=rot(0, -8, -8))   # the gull's flat M: arm a little up, hand down and back
FLARE = Pose(body=rot(25), head=rot(-25)) | legs(rot(45)) | wings(rot(0, 100, -70))   # braking: body up, wings forward
UNFOLD = Pose(body=rot(-5)) | wings(rot(0, 45, 0), span=1.1)             # take-off: wings opened out from the flank
RAISED = Pose(body=rot(-12) + pos(0, -0.6, 0), head=rot(8)) | wings(rot(0, 90, -25))   # crouched, wings high
PUSH = Pose(body=rot(-20), head=rot(15)) | wings(rot(0, 90, -125))         # the first downbeat, the hop
LIFT = LEVEL.blend(REST, 0.3) | wings(rot(0, 90, -30))                     # second upstroke, legs trailing
BEAT = LEVEL | wings(rot(0, 90, -115))                                     # second downbeat, level
BACKBEAT = Pose(body=rot(35), head=rot(-35)) | legs(rot(40)) | wings(rot(0, 112, -105))   # braking stroke
TOUCH = Pose(body=rot(5), head=rot(-5)) | wings(rot(0, 95, -50))           # feet down, wings held up
GIVE = Pose(body=rot(-14) + pos(0, -0.5, 0), head=rot(12)) | wings(rot(0, 88, -35), span=1.25)

# Eating: tipped forward about the hips, the bill down to the ground.
def peck(d):
    return Pose(body=rot(d["peck"]) + pos(0, -0.15, 0), head=rot(-10), tail=rot(10))


def tug(d):
    return Pose(body=rot(d["peck"] + 8) + pos(0, -0.2, 0), head=rot(12), tail=rot(6), bill=rot(-8))


PECK, TUG = peck(ADULT), tug(ADULT)
GULP = Pose(body=rot(-5), head=rot(35), bill=rot(-6))

# The long call: the head dips low, then is thrown up and back, the bill wide open.
DIP = Pose(body=rot(-12), head=rot(-40), tail=rot(6))
THROWN = Pose(body=rot(10), head=rot(60) + pos(0, 0.3, 0.3), tail=rot(-6), bill=rot(-30))

# Asleep: sat down on the belly, the head turned back onto the back, the bill in the back feathers.
def asleep_pose(d):
    return Pose(body=rot(-PERCH + 3) + pos(0, d["sit"], 0) + scale(1.05, 1, 1),
                head=rot(PERCH, 165, 0) + pos(0, 0.75 * d["sit"], 0.8), tail=rot(4))


ASLEEP = asleep_pose(ADULT)
SIDE_STRETCH = (Pose(body=rot(-6, 0, 3), head=rot(6, 0, -3), leg_left=rot(-35) + pos(0, 0.6, 0),
                     wing_left=rot(90, -40, 84) + scale(1.25, 1, 1)))
PUFFED = Pose(body=scale(1.08, 1, 1))                       # the rousing shake: feathers on end

# On the water: the body level and a little lower, the tail up; the feet paddle under it.
FLOAT = Pose(body=rot(-PERCH + 3), head=rot(PERCH - 3), tail=rot(-8))

POSES = {"level": LEVEL, "glide": GLIDE, "flare": FLARE, "unfold": UNFOLD, "raised": RAISED, "push": PUSH,
         "lift": LIFT, "beat": BEAT, "backbeat": BACKBEAT, "touch": TOUCH, "give": GIVE, "peck": PECK, "tug": TUG,
         "gulp": GULP, "dip": DIP, "thrown": THROWN, "asleep": ASLEEP, "side_stretch": SIDE_STRETCH, "float": FLOAT}


def walk(mob):
    """A bipedal walk (behaviour.md, Gait): the body rolls a little over the planted foot, the head
    holds level and still (gulls do not bob the head), the tail rocks late and small."""
    anim = mob.animation("walk", 0.44, "loop")
    result = gait.walk(mob, anim, STRIDE, swing=WALK_SWING, body=gait.body_motion(roll=3, heave=0.2))
    gait.follow(anim, "head", "body", lag=0.0, scale=(0, 0, -0.8))       # the head stays level
    gait.follow(anim, "tail", "body", lag=0.1, scale=(0, -1.2, 0.5))
    return result


def breathe(mob):
    """Breathing while it stands: the body widens and narrows, one breath in 1.2 s, 0 to 4 % (0.16 texel on
    the 4-wide torso, the floor of the ambients). Head and tail keep their size."""
    anim = mob.animation("breathe", 2.4, "loop")
    width = 1.02 + wave(0.02, 1.2)
    curve(anim, "body", "scale", x=width)
    for part in ("head", "tail"):
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


def swim(mob):
    """Floating high on the water and paddling: the feet push back in turn under the body, one stroke
    each per STROKE; the body bobs with each push, the tail held up. The feet push back past the body
    as fast as the game moves it (#253)."""
    length = STROKE
    anim = mob.animation("swim", length, "loop")
    curve(anim, "body", "rotation", x=-PERCH + 3 + wave(1.5, length / 2))   # FLOAT's body
    curve(anim, "body", "position", y=wave(0.15, length / 2))
    curve(anim, "head", "rotation", x=PERCH - 3 - wave(1.5, length / 2))
    curve(anim, "tail", "rotation", x=-8 + wave(2, length / 2, 0.2))
    curve(anim, "leg_right", "rotation", x=-10 + wave(28, length))
    curve(anim, "leg_left", "rotation", x=-10 + wave(28, length, 0.5))


def fly(mob):
    """Flapping flight: easy, even beats, about three a second. The downstroke is a little quicker, the
    hand folds down and back on the upstroke. At 0 s every part is in GLIDE, so take_off and glide join it."""
    beat, length = 0.36, 0.72
    anim = mob.animation("fly", length, "loop")
    angle = lambda t: 2 * np.pi * np.asarray(t) / beat
    stroke = lambda t: np.sin(angle(t) + 0.2 * np.sin(angle(t)))          # +1 bottom, -1 top; fastest going down
    up = lambda t: (1 - np.cos(angle(t))) / 2                             # 0 mid downstroke, 1 mid upstroke
    rise = lambda t: 0.5 * up(t)
    curve(anim, "body", "rotation", x=lambda t: -PERCH + 1.5 * np.sin(angle(t)))
    curve(anim, "body", "position", y=rise)
    curve(anim, "head", "rotation", x=lambda t: PERCH - 1.5 * np.sin(angle(t)))
    curve(anim, "head", "position", y=lambda t: -0.5 * rise(t), z=-0.5)
    curve(anim, "tail", "rotation", x=lambda t: 2 * np.sin(angle(t)))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "scale", x=SPAN)
        curve(anim, f"wing_{side}", "rotation", x=lambda t: 8 * up(t),
              y=lambda t, s=sign: s * (90 - 8 * up(t)), z=lambda t, s=sign: s * (-82 - 30 * stroke(t)))
        curve(anim, f"wing_tip_{side}", "rotation", y=lambda t, s=sign: s * (-8 - 14 * up(t)),
              z=lambda t, s=sign: s * (-8 - 18 * up(t)))
        curve(anim, f"leg_{side}", "rotation", x=TUCK, y=15 * sign, z=6 * sign)
        curve(anim, f"leg_{side}", "position", y=rise)


def glide(mob):
    """Gliding on stiff, slightly bent wings along the shore: no beats, small corrections of the hands
    and a slow bank, the tail steering."""
    length = 4.0
    anim = mob.animation("glide", length, "loop")
    bank = wave(6, length)
    curve(anim, "body", "rotation", x=-PERCH, z=bank)
    curve(anim, "head", "rotation", x=PERCH, z=-0.8 * bank)
    curve(anim, "head", "position", z=-0.5)
    curve(anim, "tail", "rotation", y=wave(4, length, 0.1), x=wave(2, length / 2))
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "scale", x=SPAN)
        curve(anim, f"wing_{side}", "rotation", y=90 * sign, z=sign * (-82 + wave(2, length / 2, 0.1 if sign > 0 else 0.35)))
        curve(anim, f"wing_tip_{side}", "rotation", y=-8 * sign, z=sign * (-8 + wave(3, 1.0, 0.2 if sign > 0 else 0.6)))
        curve(anim, f"leg_{side}", "rotation", x=TUCK, y=15 * sign, z=6 * sign)


def take_off(mob):
    """Into the wind: a crouch with the wings opening, two quick running steps, a hop on the first
    downbeat, a second beat with the legs trailing, into the glide pose fly starts with."""
    anim = mob.animation("take_off", 1.4, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05, "tail": 0.06}
    t.at(0, REST).at(0.15, UNFOLD, ease="in").at(0.35, RAISED, ease="out", lag=tips)
    t.at(0.55, PUSH, ease="in", lag=tips)
    t.at(0.8, LIFT, lag=tips)
    t.at(1.0, BEAT, ease="in", lag=tips)
    t.at(1.3, GLIDE, lag=tips).hold(until=1.4, lag={})
    steps = between(wave(25, 0.3), 0.05, 0.5, fade=0.05)                 # the two running steps
    t.add("leg_right", "rotation", x=steps)
    t.add("leg_left", "rotation", x=lambda u: -steps(u))
    t.write()


def land(mob):
    """From the glide: the body rears up and the feet swing forward, one braking stroke, the feet
    touch down at 0.8 s; the body gives over them, the wings fold."""
    anim = mob.animation("land", 1.8, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05, "tail": 0.06}
    t.at(0, GLIDE).at(0.3, FLARE, lag=tips).at(0.5, BACKBEAT, ease="in", lag=tips)
    t.at(0.8, TOUCH, ease="in", lag=tips)
    t.at(1.0, GIVE, ease="out", lag=tips)
    t.at(1.25, UNFOLD, ease="in", lag=tips).at(1.55, REST, ease="out", lag={"tail": 0.08})
    t.hold(until=1.8, lag={})
    for part in ("body", "leg_right", "leg_left"):        # it comes down the last texel, so the feet swing clear of the ground
        t.add(part, "position", y=lambda u: 1.0 * np.sin(np.pi * np.clip(u / 0.8, 0, 1)) ** 2 * (u < 0.8))
    t.write()


def eat_ground(mob, d):
    """Snatching a scrap: a quick peck down, the bill grabs, tugs at it with jerks (the loop section,
    two tugs, 0.25 to 1.45 s), then the head comes up and is thrown back to gulp it down."""
    anim = mob.animation("eat_ground", 3.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"tail": 0.06, "wing_right": 0.05, "wing_left": 0.05}
    PECK, TUG = peck(d), tug(d)
    t.at(0, REST).at(0.25, PECK, ease="in")                     # no lag in the tugs: the loop section closes
    for start in (0.25, 0.85):
        t.at(start + 0.3, TUG, ease="out").at(start + 0.6, PECK, ease="in")
    t.hold(until=1.6)
    t.at(2.1, GULP, lag=late).hold(until=2.9)
    t.at(3.4, REST, lag=late).hold(until=3.6, lag={})
    t.add("head", "rotation", x=between(wave(12, 0.25), 2.1, 2.9, fade=0.08))      # gulps
    t.write()


def call(mob):
    """The long call: the head dips low, is thrown up and back with the bill wide open, and holds there
    through a run of cries, the bill snapping open and shut with each (the loop section, four cries);
    then the head comes back down to rest."""
    anim = mob.animation("call", 3.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, DIP, ease="in", lag={"tail": 0.06})
    t.at(0.75, THROWN, ease="overshoot", amount=0.1, lag={"tail": 0.08}).hold(until=2.95, lag={})
    t.at(3.45, REST, lag={"tail": 0.06}).hold(until=3.6, lag={})
    cries = between(wave(14, 0.4), 0.95, 2.95, fade=0.1)
    t.add("bill", "rotation", x=cries)
    t.add("head", "rotation", x=lambda u: 0.3 * cries(u))
    t.add("body", "scale", x=between(wave(0.02, 0.4, 0.25), 0.95, 2.95, fade=0.1))
    t.write()


def sleep(mob, d):
    """The way in: it shifts its weight, sits down on its belly and turns the head back, tucking the
    bill into the back feathers. Asleep (the loop section, two breaths): slow breathing under puffed
    feathers. The way out, unhurried: the head comes out and looks round, it stands up (the hurry
    stretch), stretches the left wing and leg back, and shakes its feathers right."""
    anim = mob.animation("sleep", 16.5, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})   # so the loop section closes
    ASLEEP = asleep_pose(d)
    t.at(0, REST).at(1.2, REST.blend(ASLEEP, 0.4), lag={"head": 0.15})
    t.at(2.6, ASLEEP, lag={"head": 0.4}).hold(until=WAKE, lag={})
    t.add("body", "rotation", z=between(wave(2, 0.6), 0.2, 1.4, fade=0.2))
    asleep = lambda f: between(f, 3.0, WAKE, fade=0.3)          # the sleeping breath, one in 3 s
    t.add("body", "scale", x=asleep(wave(0.015, 3)))
    t.add("body", "position", y=asleep(wave(0.1, 3)))
    t.add("tail", "rotation", y=twitch(6.6, 5, 0.4))

    w = WAKE
    t.at(w + 1.0, ASLEEP.blend(REST, 0.6)).hold(until=w + 2.4)     # awake: the head out, looking round
    t.at(w + 3.2, REST).hold(until=w + 3.6)                       # stands up: the hurry stretch
    t.at(w + 4.3, SIDE_STRETCH, lag={"wing_left": 0.1}).hold(until=w + 5.0)
    t.at(w + 5.6, REST, lag={"wing_left": 0.08}).hold(until=w + 5.8, lag={})
    t.at(w + 6.1, PUFFED).hold(until=w + 6.6)
    t.at(w + 7.0, REST).hold(until=w + 7.5)
    t.add("head", "rotation", y=between(wave(25, 1.4, -w / 1.4), w + 1.0, w + 2.4, fade=0.2),
          z=between(wave(12, 0.16, 0.5 - w / 0.16), w + 6.05, w + 6.7, fade=0.1))
    t.add("body", "rotation", z=between(wave(5, 0.16, -w / 0.16), w + 6.1, w + 6.8, fade=0.1))
    t.add("tail", "rotation", y=between(wave(10, 0.16, 0.25 - w / 0.16), w + 6.2, w + 7.0, fade=0.1))
    t.write()


def build(form=None):
    mob = Model("european_herring_gull")
    d = ADULT if form is None else CHICK

    # Legs at the root, as the golden eagle's: the body tips, the legs stand.
    hip = d["leg"][1] + 1
    leg = Part("leg_right", pivot=(1, hip, 0))
    leg.add(Box("leg_right", d["leg"])).at((1, 1, 0))
    leg.add(Box("foot_right", d["foot"])).at((1, 0, 1 - d["foot"][2]))   # a box, not a plane (note 7)
    mob.add(leg)
    mob.add(mirror(leg))

    w, h, l = d["torso"]
    body = mob.add(Part("body", pivot=(0, hip, 0), rotation=(PERCH, 0, 0)))
    body.add(Box("torso", d["torso"])).at((-2, hip - 1, -3 if form is None else -2))
    top, front, back = hip - 1 + h, -3 if form is None else -2, (-3 if form is None else -2) + l

    head = body.add(Part("head", pivot=(0, top, front), rotation=(-PERCH, 0, 0)))   # the neck, at the chest's top
    skull = head.add(Box("skull", d["skull"])).at((-2, top - 1 - d["sink"], front - 2))
    beak_length = d["beak"]
    head.add(Box("beak", (2, 1, beak_length))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    bill = head.add(Part("bill", pivot=(0, top - d["sink"], front - 2)))
    bill.add(Box("bill", (2, 1, beak_length))).attach(skull, "front", align=["bottom"])

    tail = body.add(Part("tail", pivot=(0, top - 1, back - 1)))
    tail.add(Box("tail", d["tail"])).at((-2, top - 2, back - 1))   # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top; the shoulder pivot is on the torso's top edge.
    span, chord = d["wing"][0], d["wing"][2]
    wing = Part("wing_right", pivot=(2, top, front + 1), rotation=FOLD)
    wing.add(Box("wing_right", d["wing"])).at((1, top - 1, front + 1))   # 1 into the shoulder
    tip = wing.add(Part("wing_tip_right", pivot=(1 + span, top, front + 1)))
    tip.add(Box("wing_tip_right", d["tip"])).at((1 + span, top - 1, front + 1))
    body.add(wing)
    body.add(mirror(wing))

    walk(mob)
    breathe(mob)
    swim(mob)
    take_off(mob)
    fly(mob)
    glide(mob)
    land(mob)
    eat_ground(mob, d)
    call(mob)
    sleep(mob, d)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "juvenile", "winter"):        # the card's [coats]: a texture each, after the main one
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, form=form))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, form=form))
    return mob
