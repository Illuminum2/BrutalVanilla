"""The European herring gull (the main model).

Size: card 0.6 x 0.5 x 0.25 blocks (length x height x width) -> about 10 long, 9 high, 4 wide texels.
The real gull is 0.55-0.65 m long; at the golden eagle's scale (0.85 m real -> 0.93 blocks) that is
about 0.6 blocks, as the card says. The folded wings lie outside the 4-wide torso, so the model is
6 wide.

The body is built level and tipped up PERCH degrees about the hips at rest (a gull stands with its
back sloping gently down to the tail, far flatter than the eagle's 45); the head turns back by the
same angle so it sits level.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     shank 1x3x1, 1 into the body; the webbed foot one flat box 2x1x3 under it,
                     two texels ahead of the shank: the legs of every bird here
  body               torso 4x4x5
    neck             4x3x4, from its root in the chest up into the skull: nape and throat slope; it slides out where
                     the head reaches forward, down or up (reach)
    head             skull 4x3x3; beak (upper mandible) 2x1x3
      bill           lower mandible 2x1x2 under the beak, 1 shorter, so the beak's tip hooks over it; hinged at its back
    tail             a slab 4x1x3 from the torso's back, 1 of it inside
    wing_right/left  inner wing 4 span (1 into the shoulder) x 4 chord x 1 thick, from the shoulder at the torso's top edge
      wing_tip_right/left  hand 4 span x 2 chord x 1: the narrow black tips, reaching 1 past the tail when folded
  Wings are modelled spread (span along x, chord along z) and folded at rest by the part rotation FOLD,
  as the golden eagle's. 14 boxes (vanilla chicken 8, parrot 11).

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3):
  head 4 wide = the torso, 0.67 of the 6-wide body with the folded wings (chicken 0.67, eagle 0.67)
  beak 3 = the skull's length and 1 high at its tip: a gull's long, slim bill (real bill about 0.85 of the skull)
  legs: 3 texels show under the belly, as the chicken's
  folded wing 8 long from 1 in front of the shoulder: the tips cross 1 past the tail's end
  spread span 2 x (3 + 4) x SPAN + 4 = 22.9 texels = 1.4 blocks, 2.1 x the length (real gull 1.4 m / 0.6 m = 2.3)

Signature features: the long wings with black tips past the tail, the yellow bill with the red spot
(texture), the white head on a pale grey back (texture), the level, horizontal stance.

Face (front of the skull, 4 wide x 3 high, top row first; E eye at the front corners on the skull's
sides, K beak, L lower mandible; centred columns 1-2):
  E . . E   row 0   eye, columns 0 and 3 (texture)
  . K K .   row 1   beak 2x1x3, 1 above the skull's bottom
  . L L .   row 2   bill 2x1x2, level with the skull's bottom (red spot at its tip, texture)
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.wingbeat import Beat, SideWing, wing_trims, still, strokes

import texture

PERCH = 15            # degrees the body is tipped up about the hips at rest
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank
SPAN = 1.35           # spread wings stretched along the span: folded at rest they are shorter, as a real wing

# The adult and the young form's chick (texels, w x h x l). sink: how far the skull sits below
# the torso's top (the chick's head sits low on its round body, without a neck).
ADULT = dict(leg=(1, 3, 1), foot=(2, 1, 3), torso=(4, 4, 5), front=-3, skull=(4, 3, 3), sink=0, beak=3, bill=2,
             root=(4, -1), neck=(4, 3, 4), tail=(4, 1, 3), wing=(4, 1, 4), tip=(4, 1, 2), slim=1, peck=-34, sit=-2.7, tuck=1.5)
CHICK = dict(leg=(1, 1, 1), foot=(2, 1, 2), torso=(4, 3, 4), front=-2, skull=(4, 3, 3), sink=1, beak=2, bill=1,
             root=(3, 0), neck=(4, 2, 2), tail=(4, 1, 2), wing=(2, 1, 2), tip=(1, 1, 1), slim=0.88, peck=-16, sit=-0.8, tuck=0.5)
# beak, bill: how long the upper and the lower mandible are; root: (y, z) of the neck's pivot in the chest;
# peck: the body's tip forward as the bill reaches the ground; sit: how far the body sinks to sit;
# tuck: how far the feet are drawn up into the belly in flight; slim: the neck's width when it reaches out: the
# chick's is as wide as its skull and would lie in the planes of its cheeks

NAPE = 7              # degrees the neck lies below the line to the skull's centre, so its top edge ends inside the skull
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


def turned(degrees, y, z):
    """The point (y, z) turned about x, + lifts the nose."""
    c, n = np.cos(np.radians(degrees)), np.sin(np.radians(degrees))
    return np.array((y * c - z * n, y * n + z * c))


def frame(d):
    """(hip height, the head's pivot, the skull's centre from that pivot), points as (y, z)."""
    hip = d["leg"][1] + 1
    _, height, length = d["skull"]
    return hip, np.array((hip - 1 + d["torso"][1], d["front"])), np.array((height / 2 - 1 - d["sink"], 1 - length / 2))


def neck_line(d):
    """(angle, length) of the line from the neck's root to the skull's centre at rest, in the body's frame."""
    _, pivot, centre = frame(d)
    y, z = pivot + turned(-PERCH, *centre) - d["root"]
    return np.degrees(np.arctan2(y, -z)), np.hypot(y, z)


def reach(d, turn, out, pitch):
    """The neck at `turn` degrees against the body and slid `out` texels out of the chest, the head on its end at
    `pitch` degrees against the body (0 is in line with the back)."""
    rest, length = neck_line(d)
    _, pivot, centre = frame(d)
    y, z = d["root"] + turned(turn, 0, -length - out) - pivot - turned(pitch, *centre)
    slide = turned(turn, 0, -out) - (0.4 * np.clip((25 - turn) / 15, 0, 1), 0)   # a level neck lies just under the back
    return Pose(neck=rot(turn - rest) + pos(0, *slide) + scale(d["slim"], 1, 1), head=rot(pitch + PERCH) + pos(0, y, z))


def bill_down(d, body, out, pitch, above=0.05):
    """The body tipped `body` degrees forward of rest, the head at `pitch` degrees to the ground and the neck reaching
    just so far down that the bill's lowest corner is `above` the ground."""
    tip, (hip, _, _) = PERCH + body, frame(d)
    _, height, length = d["skull"]
    corners = [(1 - height / 2, -length / 2 - d["beak"]), (-height / 2, -length / 2 - d["bill"])]
    skull = above - min(turned(pitch, *corner)[0] for corner in corners)      # the height of the skull's centre
    root = hip + turned(tip, d["root"][0] - hip, d["root"][1])[0]
    turn = np.degrees(np.arcsin((skull - root) / (neck_line(d)[1] + out)))    # against the ground
    return Pose(body=rot(body)) | reach(d, turn - tip, out, pitch - tip)


# Poses (offsets from rest). The wing's rest is FOLD, so rot(0, 90, -90 + z) spreads it level with
# the arm lifted z degrees (+z up); the body's rest is PERCH, so rot(-PERCH) lays it level.
BEATING = SideWing(Beat(0.36, slow_down=0.1), span=SPAN, raised=9, depth=30, hand=(2, -34), back=(10, 30))


def poses(d):
    """Every pose by name, for the adult or the chick."""
    p = {}
    # Flight: the head carried in line in front of the body, on the neck, the bill a little down.
    p["level"] = level = (Pose(body=rot(-PERCH)) | reach(d, 7, 0.4, -6) | legs(rot(TUCK, 0, 0) + pos(-1.3, d["tuck"], -1.5)))
    p["glide"] = level | wings(rot(0, 90, -82), tip=rot(0, -16, -12))   # the gull's flat M: arm a little up, hand down and back
    p["stretched"] = level | BEATING.pose()   # fly at 0 s: the middle of the downstroke
    braking = (Pose(body=rot(28), tail=rot(-6) + scale(1.3, 1, 1)) | reach(d, -5, 0.3, -PERCH - 28)
               | legs(rot(42)))   # body up, feet forward
    p["flare"] = braking | wings(rot(0, 100, -52), tip=rot(0, -14, -22))
    p["backbeat"] = braking | wings(rot(0, 112, -108), tip=rot(0, -4, 12))   # braking stroke
    p["unfold"] = Pose(body=rot(-5)) | wings(rot(0, 45, 0), span=1.1)        # take-off: wings opened out from the flank
    p["raised"] = Pose(body=rot(-12) + pos(0, -0.6, 0), head=rot(8)) | wings(rot(0, 90, -25))   # crouched, wings high
    p["push"] = Pose(body=rot(-20)) | reach(d, 22, 0.2, 0) | wings(rot(0, 90, -115))   # the first downbeat, the hop
    p["lift"] = level.blend(REST, 0.3) | wings(rot(0, 90, -30), tip=rot(0, -10, -14))              # second upstroke, legs trailing
    p["beat"] = level | wings(rot(0, 90, -115), tip=rot(0, -6, 10))                              # second downbeat, level
    p["touch"] = Pose(body=rot(5), head=rot(-5)) | wings(rot(0, 95, -50))    # feet down, wings held up
    p["give"] = Pose(body=rot(-14) + pos(0, -0.5, 0), head=rot(12)) | wings(rot(0, 88, -35), span=1.25)
    # Eating: tipped forward about the hips, the neck out, the bill down in front of the feet.
    p["peck"] = bill_down(d, d["peck"], 0.8, -58) | Pose(tail=rot(8))
    p["tug"] = bill_down(d, d["peck"] + 8, 0.2, -44, above=0.6) | Pose(tail=rot(4), bill=rot(-6))
    p["gulp"] = Pose(body=rot(-5), bill=rot(-6)) | reach(d, 50, 0.4, 25)
    # The long call: the head dips low, then is thrown up and back, the bill wide open.
    p["dip"] = Pose(body=rot(-12), tail=rot(6)) | reach(d, 0, 0.8, -52)
    p["thrown"] = Pose(body=rot(8), tail=rot(-6), bill=rot(-26)) | reach(d, 48, 0.9, 22)
    # Asleep: sat down on the belly, the legs folded inside it, the head drawn back into the shoulders (as every
    # bird here sleeps; turned onto the back the short neck left a headless block).
    hip = frame(d)[0]
    p["asleep"] = (Pose(body=rot(-PERCH + 3) + pos(0, d["sit"], 0) + scale(1.05, 1, 1), tail=rot(4),
                        neck=pos(0, -0.6, 0.8), head=rot(PERCH - 6) + pos(0, -0.8, 0.9))
                   | legs(pos(-1.3, 0.6 - 0.3 * hip, 0) + scale(1, 0.7, 1)))
    p["side_stretch"] = Pose(body=rot(-6, 0, 3), head=rot(6, 0, -3), leg_left=rot(-35) + pos(0, 0.8, 0),
                             wing_left=rot(90, -40, 84) + scale(1.25, 1, 1))
    p["puffed"] = Pose(body=scale(1.08, 1, 1))                       # the rousing shake: feathers on end
    # On the water: the body level and a little lower, the tail up; the feet paddle under it.
    p["float"] = Pose(body=rot(-PERCH + 3), head=rot(PERCH - 3), tail=rot(-8))
    return p


POSES = poses(ADULT)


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
    anim = mob.animation("breathe", 1.2, "loop")
    width = 1.02 + wave(0.02, 1.2)
    curve(anim, "body", "scale", x=width)
    for part in ("neck", "head", "tail"):
        curve(anim, part, "scale", x=lambda t: 1 / width(t))


def swim(mob):
    """Floating high on the water and paddling: the feet push back in turn under the body, one stroke
    each per STROKE; the body bobs once a stroke, the tail held up. The feet push back past the body
    as fast as the game moves it (#253)."""
    length = STROKE
    anim = mob.animation("swim", length, "loop")
    curve(anim, "body", "rotation", x=-PERCH + 3)   # FLOAT's body
    curve(anim, "body", "position", y=wave(0.1, length))
    curve(anim, "head", "rotation", x=PERCH - 3)
    curve(anim, "tail", "rotation", x=-8, y=wave(2, length, 0.2))
    curve(anim, "leg_right", "rotation", x=-10 + wave(28, length))
    curve(anim, "leg_left", "rotation", x=-10 + wave(28, length, 0.5))


def fly(mob, p):
    """Flapping flight: easy, even beats, about three a second, the hand folding down and back on the upstroke.
    The body is still: the way it flies is the game's."""
    BEATING.fly(mob, p["level"])


def take_off(mob, p):
    """Into the wind: a crouch with the wings opening, two quick running steps, a hop on the first
    downbeat, a second beat with the legs trailing, into the pose fly starts with."""
    anim = mob.animation("take_off", 1.4, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05, "tail": 0.06}
    t.at(0, REST).at(0.15, p["unfold"], ease="in").at(0.35, p["raised"], ease="out", lag=tips)
    t.at(0.55, p["push"], ease="in", lag=tips)
    t.at(0.8, p["lift"], lag=tips)
    t.at(1.0, p["beat"], ease="in", lag=tips)
    t.at(1.3, p["stretched"], lag=tips).hold(until=1.4, lag={})
    steps = between(wave(25, 0.45, -0.05 / 0.45), 0.05, 0.5, fade=0.05)  # the two running steps
    t.add("leg_right", "rotation", x=steps)
    t.add("leg_left", "rotation", x=lambda u: -steps(u))
    for part in ("leg_right", "leg_left"):                               # so a swung foot's toes stay out of the ground
        t.add(part, "position", y=lambda u: np.abs(steps(u)) / 45)
    t.write()


def land(mob, p):
    """From the glide: the body rears up and the feet swing forward, one braking stroke, the feet
    touch down at 0.8 s; the body gives over them, the wings fold."""
    anim = mob.animation("land", 1.8, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05, "tail": 0.06}
    t.at(0, p["stretched"]).at(0.3, p["flare"], lag=tips).at(0.5, p["backbeat"], ease="in", lag=tips)
    t.at(0.8, p["touch"], ease="in", lag=tips)
    t.at(1.0, p["give"], ease="out", lag=tips)
    t.at(1.25, p["unfold"], ease="in", lag=tips).at(1.55, REST, ease="out", lag={"tail": 0.08})
    t.hold(until=1.8, lag={})
    for part in ("body", "leg_right", "leg_left"):        # it comes down the last texel, so the feet swing clear of the ground
        t.add(part, "position", y=lambda u: 1.0 * np.sin(np.pi * np.clip(u / 0.8, 0, 1)) ** 2 * (u < 0.8))
    t.write()


def eat_ground(mob, p):
    """Snatching a scrap: a quick peck down, the bill grabs, tugs at it (the loop section,
    one tug, 0.25 to 1.25 s), then the head comes up and is thrown back to gulp it down."""
    anim = mob.animation("eat_ground", 3.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"tail": 0.06, "wing_right": 0.05, "wing_left": 0.05}
    t.at(0, REST).at(0.25, p["peck"], ease="in")                     # no lag in the tugs: the loop section closes
    t.hold(until=0.4).at(0.8, p["tug"], ease="out").at(1.25, p["peck"], ease="in")
    t.hold(until=1.4)
    t.at(1.9, p["gulp"], lag=late).hold(until=2.5)
    t.at(3.0, REST, lag=late).hold(until=3.2, lag={})
    t.add("head", "rotation", x=twitch(1.95, 12, 0.5))      # the gulp
    t.write()


def call(mob, p):
    """The long call: the head dips low, is thrown up and back with the bill wide open, and holds there
    while it cries, the bill opening and closing once (the loop section, one cry of 1 s); then the head comes back down to rest."""
    anim = mob.animation("call", 2.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.4, p["dip"], ease="in", lag={"tail": 0.06})
    t.at(0.75, p["thrown"], ease="overshoot", amount=0.1, lag={"tail": 0.08}).hold(until=1.95, lag={})
    t.at(2.45, REST, lag={"tail": 0.06}).hold(until=2.6, lag={})
    cries = between(wave(14, 1.0, -0.95), 0.95, 1.95, fade=0.05)
    t.add("bill", "rotation", x=cries)
    t.add("head", "rotation", x=lambda u: 0.3 * cries(u))
    t.write()


def sleep(mob, p):
    """The way in: it shifts its weight, sits down on its belly and draws the head back into
    the shoulders. Asleep (the loop section, two breaths): slow breathing under puffed
    feathers. The way out, unhurried: the head comes up and looks round, it stands up (the hurry
    stretch), stretches the left wing and leg back, and shakes its feathers right."""
    anim = mob.animation("sleep", 16.5, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})   # so the loop section closes
    t.at(0, REST).at(1.2, REST.blend(p["asleep"], 0.4), lag={"head": 0.15})
    t.at(2.6, p["asleep"], lag={"head": 0.4}).hold(until=WAKE, lag={})
    t.add("body", "rotation", z=between(wave(2, 1.2, -0.2 / 1.2), 0.2, 1.4, fade=0.2))
    asleep = lambda f: between(f, 3.0, WAKE, fade=0.3)          # the sleeping breath, one in 3 s
    t.add("body", "scale", x=asleep(wave(0.015, 3)))
    t.add("body", "position", y=asleep(wave(0.1, 3)))
    t.add("tail", "rotation", y=twitch(6.6, 5, 0.4))

    w = WAKE
    t.at(w + 1.0, p["asleep"].blend(REST, 0.6)).hold(until=w + 2.4)     # awake: the head out, looking round
    t.at(w + 3.2, REST).hold(until=w + 3.6)                       # stands up: the hurry stretch
    t.at(w + 4.3, p["side_stretch"], lag={"wing_left": 0.1}).hold(until=w + 5.0)
    t.at(w + 5.6, REST, lag={"wing_left": 0.08}).hold(until=w + 5.8, lag={})
    t.at(w + 6.1, p["puffed"]).hold(until=w + 6.6)
    t.at(w + 7.0, REST).hold(until=w + 7.5)
    t.add("head", "rotation", y=between(wave(25, 1.4, -w / 1.4), w + 1.0, w + 2.4, fade=0.2),
          z=between(wave(12, 0.4, -(w + 6.05) / 0.4), w + 6.05, w + 6.85, fade=0.1))
    t.add("body", "rotation", z=between(wave(4, 0.4, -(w + 6.15) / 0.4), w + 6.15, w + 6.95, fade=0.1))
    t.add("tail", "rotation", y=between(wave(8, 0.4, -(w + 6.25) / 0.4), w + 6.25, w + 7.05, fade=0.1))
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

    _, h, l = d["torso"]
    front, back, top = d["front"], d["front"] + l, hip - 1 + h
    body = mob.add(Part("body", pivot=(0, hip, 0), rotation=(PERCH, 0, 0)))
    body.add(Box("torso", d["torso"])).at((-2, hip - 1, front))

    # The neck: from its root in the chest up to the middle of the skull, so nape and throat slope
    w, _, length = d["neck"]
    y, z = d["root"]
    neck = body.add(Part("neck", pivot=(0, y, z), rotation=(neck_line(d)[0] - NAPE, 0, 0)))
    neck.add(Box("neck", d["neck"])).at((-w // 2, y - 1, z - length))

    head = body.add(Part("head", pivot=(0, top, front), rotation=(-PERCH, 0, 0)))   # at the chest's top
    w, _, length = d["skull"]
    skull = head.add(Box("skull", d["skull"])).at((-w // 2, top - 1 - d["sink"], front + 1 - length))
    head.add(Box("beak", (2, 1, d["beak"]))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    bill = head.add(Part("bill", pivot=(0, top - d["sink"], front + 1 - length)))
    bill.add(Box("bill", (2, 1, d["bill"]))).attach(skull, "front", align=["bottom"])

    tail = body.add(Part("tail", pivot=(0, top - 1, back - 1)))
    tail.add(Box("tail", d["tail"])).at((-2, top - 2, back - 1))   # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top surface
    # level with the torso's top; the shoulder pivot is on the torso's top edge.
    span, chord = d["wing"][0], d["wing"][2]
    wing = Part("wing_right", pivot=(2, top, front), rotation=FOLD)
    wing.add(Box("wing_right", d["wing"])).at((2, top - 1, front))   # from the shoulder: a root inside would come up through the back
    tip = wing.add(Part("wing_tip_right", pivot=(2 + span, top, front)))
    tip.add(Box("wing_tip_right", d["tip"])).at((2 + span, top - 1, front))
    body.add(wing)
    body.add(mirror(wing))

    p = poses(d)
    walk(mob)
    breathe(mob)
    swim(mob)
    take_off(mob, p)
    fly(mob, p)
    still(mob, "glide", p["glide"])
    strokes(mob, "brake", Beat(0.4), p["flare"], p["backbeat"], late={"wing_tip_right": 0.1, "wing_tip_left": 0.1})
    wing_trims(mob, Pose(tail=rot(-6)) | legs(rot(40)))
    land(mob, p)
    eat_ground(mob, p)
    call(mob, p)
    sleep(mob, p)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "juvenile", "winter"):        # the card's [coats]: a texture each, after the main one
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, form=form))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, form=form))
    return mob
