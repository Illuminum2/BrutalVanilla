"""The grey heron (the main model).

Size: card 1.0 x 1.1 x 0.4 blocks -> 18 high, 6 wide, 15 long from the bill's tip to the
torso's end (18 with the wing tips). Update 3 sized it down from 21 high (1.31 blocks) to
the real bird, which stands about 1 m: every part about 0.85 of what it was where whole
texels allow; the parts already at their thinnest (neck and head 2 wide, legs 1, the
bill 1 high and 5 long, the skull 3 high) stay as they were rather than being lost.

Approach (update 1, the owner's request in #70): a few clean boxes, the detail painted.
The closest mob is the golden eagle (20 boxes, legs 2x2, head 4 wide on a 6-wide body);
its way of shaping is used here: whole boxes set at an angle, no steps. The torso rests
sloping down to the tail, the neck's S is two boxes leaning forward and back.

Part list (texels, w x h x l; corners in build(), in each part's own straight frame):
  body                no box of its own: it stays level, so every pose's angle is an angle
                      to the ground
    torso             4x4x8, sloping TILT degrees down to the back
      tail            4x1x3 under the wing tips
      wing_right/left 1x3x7 on the flank, a texel lower than the back; spread it is
                      stretched by SPAN, as the eagle's
        wing_tip_...  1x2x4, the black primaries over the tail
    neck              (neck_low: 2x5x2, leaning LEAN forward, two texels of it in the breast)
      neck_upper      (neck_high: 2x5x2, leaning LEAN_BACK back)
        head          skull 2x3x4, bill 2x1x5
          plume       a plane 0x1x4, in life thinner than a texel, from the crown back, hanging PLUME_DROOP
    leg_right/left    the leg 1x4x1; foot_right/left: its lower half 1x4x1 and the foot
                      2x1x3 (two boxes a leg, as it folds at the ankle in sleep)
  17 boxes.

Proportion sheet:
  legs 7 to the hip of 18 high = 0.39 (before: 8 of 21 = 0.38)
  torso 4 high of 8 long = 0.5; 4 wide, 6 with the folded wings
  neck 6 high from the shoulders (9) to the head (15); head 3 high, 4 long; bill 5
  head + bill 9 long = 1.1 of the torso; spread span 30 = 1.9 blocks

Signature features: the long bare legs, the S of the neck under a small head with the
long dagger bill, the black plume.

Side of the head (z -5..-1, y 18 down to 15; the front on the right; K black, Y iris, P pupil):
  K K K .
  . . Y P
  . . . .   the bill in front of this row
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.wingbeat import Beat, still, strokes

import texture

# The plume at rest, one straight plane in the middle of the crown's back. +x lowers a part reaching backwards.
PLUME_DROOP = 32
# The neck's S: degrees the lower half leans forward and the upper back. The parts turn about points on the halves'
# centre lines: the base (9, -2), the bend (12, -4) and the head's (16, -2). At the bend both boxes run on by 0.55
# texel, where their outer corners meet at the usual bend (55 to 65 degrees), so there is neither a step nor a notch; at the
# head the upper one ends on the pivot, a texel inside the skull, so its corners stay in the skull however the head turns.
LEAN, LEAN_BACK = 33.7, 26.6


# Poses (offsets from rest). +x rotation tips a part's top backwards: on the body, neck
# and head it lifts the beak; on a leg (hanging below its hip) it swings the foot
# forward; on the plume (reaching back) it lowers the tip. The beak is level at rest, so
# the sum of the x rotations of body, neck, neck_upper and head is the beak's angle.
LEGS = ("leg_right", "leg_left")
STALK = Pose(body=rot(-12), neck=rot(-22), neck_upper=rot(12), head=rot(20))   # beak level, -2
STRIKE = Pose(body=rot(-30), neck=rot(-45), neck_upper=rot(5), head=rot(0), plume=rot(20))    # beak 70 down
SWALLOW = Pose(body=rot(-4), neck=rot(6), neck_upper=rot(4), head=rot(34), plume=rot(-12))     # beak 40 up
# Spread: x -90 turns the folded wing's chord backwards, then z -90 swings its length out
# to the right, flat (R = Rz . Ry . Rx), its root at the flank (notes 12, 15). Spread it is
# stretched along the span by SPAN, as the golden eagle's: a folded wing is shorter (note 10).
# The folded wing reaches ROOT texels in front of its shoulder pivot; spread, that stub would lie
# inside the torso and, beating about the pivot, rise out through the back on the downstroke
# (note 18). So the spread wing moves out by the stub: by all of it when level or lowered, so
# the root end stays off the back; raised, by as much as keeps the root end on the flank. SPAN is
# 1.2 instead of 1.3, with the wing a texel further out. Since update 3 (the smaller bird) the wing
# tips reach 15.2 texels out (2 + 11 x 1.2), a span of 30.4 texels = 1.9 blocks; before, 17.6 (2.2 blocks).
TILT = 14     # degrees the torso (with the wings and the tail) slopes down to the back at rest
SPAN = 1.2
ROOT = 1


def spread(up=0, tip=0):
    """The right wing spread out, raised `up` degrees, its tip bent down `tip` degrees."""
    out = ROOT * SPAN * np.cos(np.radians(max(up, 0)))
    return Pose(wing_right=rot(-90, 0, -90 + up) + pos(out, 0.9, 0) + scale(1, 1, SPAN), wing_tip_right=rot(0, tip, 0))


# With the wings away the legs' tops show, in one plane with the torso's sides: a trace inwards.
INWARD = pos(-0.1, 0, 0)


def legs(angle):
    """Both legs turned `angle` degrees, a trace inwards."""
    right = Pose(leg_right=rot(angle) + INWARD)
    return right | right.mirrored()


def wings(up=0, tip=0):
    """Both wings spread, the torso turned level under them."""
    return Pose(torso=rot(-TILT)) | spread(up, tip) | spread(up, tip).mirrored()


CROUCH = Pose(body=rot(-14), neck=rot(-16), neck_upper=rot(10), head=rot(18)) | legs(14)   # the soles flat
RAISED = CROUCH | legs(14) | wings(60, -20)      # opened and raised for the first downstroke
ANKLE = (1.5, 3.5, -0.5)   # the middle of the texel the leg's two boxes share (right leg)
TRAIL = 93   # degrees the legs trail back in flight: straight behind the tail
TRAILING = Pose(leg_right=rot(-TRAIL) + pos(-0.1, -0.2, 3.5), foot_right=scale(1, 1, 0.5))   # the toes closed
TRAILING = TRAILING | TRAILING.mirrored()
# The neck folded in flight: the lower half forward, a keel before the breast, the upper half back over it, the head
# on the shoulders.
# Folded this far the two halves no longer meet corner to corner by themselves: the upper one also slides back until its
# front corner lies on the lower one's, so the keel is one smooth outline (the same asleep).
FOLDED = Pose(neck=rot(-46) + pos(0, -1.9, -0.6), neck_upper=rot(64.4) + pos(0, 0, 1.03), head=rot(-18.4),
              plume=rot(-14))       # the plume lifted off the back
FLYING = FOLDED | wings() | TRAILING
GLIDE = FOLDED | wings(9, 13) | TRAILING      # bowed: the arm raised, the hand hanging
REARED = 30   # degrees the body is tipped up as it brakes
BRAKING = (Pose(body=rot(REARED), neck=rot(-2), neck_upper=rot(4), head=rot(-REARED - 2), tail=rot(-14) + scale(1.35, 1, 1))
           | legs(4))
FLARE = BRAKING | wings(50, 16)                # brake: the wings drawn up, the hands trailing
BACKBEAT = BRAKING | wings(-16, -14)           # brake: beaten down against the way, the hands bent up
# Eating: the beak's tip at the ground ahead, the legs upright; the fish lifted; a toss that
# turns it head first; the throat stretched up while it slides down.
PICK = Pose(body=rot(-32), neck=rot(-64), neck_upper=rot(8), head=rot(21), plume=rot(34), leg_right=rot(32), leg_left=rot(32))
LIFT = Pose(body=rot(-6), neck=rot(-12), neck_upper=rot(6), head=rot(6))       # beak 6 down
TOSS = Pose(body=rot(-2), neck=rot(8), neck_upper=rot(4), head=rot(32), plume=rot(-12))        # beak 42 up
GULP = Pose(neck=rot(2), neck_upper=rot(8), head=rot(16))                      # beak 26 up
# Sleep: on the left leg, the body over it, the right leg folded at the ankle and drawn up to
# the belly, the neck sunk into the shoulders, the beak on the breast.
SHIFT = 1.0                # texels the body moves over the standing leg
SHIFTED = Pose(body=pos(-SHIFT, 0, 0), leg_right=rot(0, 0, 8.2) + pos(0, 0.06, 0))   # both feet still down
TUCKED = Pose(leg_right=rot(-62) + pos(-1, 0.3, 0), foot_right=rot(135, about=ANKLE))
SLEEPING = TUCKED | Pose(body=rot(6) + pos(-SHIFT, 0, 0), neck=rot(-37.3) + pos(0, -1.8, 0),
                         neck_upper=rot(46.7) + pos(0, 0.2, 1.32), head=rot(-32.4))
# Waking: the right wing and the right leg stretched back together, as herons do.
STRETCHED = Pose(body=rot(-8) + pos(-SHIFT, 0, 0), neck=rot(-8), neck_upper=rot(6), head=rot(8),
                 leg_right=rot(-48) + INWARD) | spread(-20, 12)
# Between standing and stretched, on the way there and back: the wing raised, opening upwards first,
# clear of the flank; the leg half back with the foot folded at the ankle.
HALF_STRETCHED = STRETCHED | spread(50, 12) | Pose(body=rot(-3) + pos(-SHIFT, 0, 0), leg_right=rot(-24, 0, 3),
                                                   foot_right=rot(40, about=ANKLE))
# Preening: the beak in the breast feathers, then along a wing, which swings its lower edge out
# WING_OUT degrees while it is combed (note 19); the right wing's pose is the left's mirrored.
CHEST = Pose(neck=rot(20), neck_upper=rot(-92), head=rot(-28), plume=rot(52))    # drawn back and bent, the tip on the breast
WING_OUT = 15
FLANK = Pose(neck=rot(20, 40, 0), neck_upper=rot(-32, 17, 0), head=rot(-50, 85, 0), plume=rot(34), wing_left=rot(0, 0, -WING_OUT))
FLANK_RIGHT = FLANK.mirrored()
POSES = {"stalk": STALK, "strike": STRIKE, "swallow": SWALLOW, "flying": FLYING, "glide": GLIDE, "flare": FLARE, "backbeat": BACKBEAT, "crouch": CROUCH,
         "raised": RAISED, "pick": PICK, "lift": LIFT, "toss": TOSS, "gulp": GULP, "shifted": SHIFTED,
         "sleeping": SLEEPING, "stretched": STRETCHED, "chest": CHEST, "flank": FLANK, "flank_right": FLANK_RIGHT}


def leg():
    """The right leg: one thin column in two boxes that share the ankle's texel, the lower one
    with the foot in a part of its own (foot_right): straight at rest and in every walk,
    folded when a leg is tucked up. The toes are painted."""
    part = Part("leg_right", pivot=(2, 7, -1))   # the hip
    part.add(Box("shank_right", (1, 4, 1))).at((1, 3, -1))
    foot = part.add(Part("foot_right", pivot=(2, 4, -1)))   # poses turn it about ANKLE
    foot.add(Box("shank_low_right", (1, 4, 1))).at((1, 0, -1))
    foot.add(Box("foot_right", (2, 1, 3))).at((1, 0, -3))
    return part


def wing():
    """The right wing folded on the torso's side, a texel lower than the back: the coverts from
    the shoulder, the black primaries behind them over the tail."""
    part = Part("wing_right", pivot=(2, 9, -2))   # the shoulder, a texel behind the wing's front
    part.add(Box("wing_right", (1, 3, 7))).at((2, 6, -3))
    tip = part.add(Part("wing_tip_right", pivot=(2, 8, 4)))   # the wrist
    tip.add(Box("wing_tip_right", (1, 2, 4))).at((2, 7, 4))
    return part


def build(variant=None):
    mob = Model("heron")

    # The body group itself stays untilted, so every pose's angles stay angles to the ground;
    # what rests at an angle (the torso, the neck's two boxes) hangs in a part of its own.
    body = mob.add(Part("body", pivot=(0, 7, -1)))
    torso = body.add(Part("torso", pivot=(0, 7, -1), rotation=(TILT, 0, 0)))
    torso.add(Box("torso", (4, 4, 8))).at((-2, 6, -4))
    tail = torso.add(Part("tail", pivot=(0, 8, 4)))
    tail.add(Box("tail", (4, 1, 3))).at((-2, 7, 3))   # under the crossed wing tips, 1 inside

    neck = body.add(Part("neck", pivot=(0, 9, -2)))   # the neck's base in the shoulders
    # The pivot beside the box sets it along its own line by a fraction of a texel, which whole corners cannot.
    lower = neck.add(Part("neck_low", pivot=(0, 15, -6), rotation=(-LEAN, 0, 0)))
    lower.add(Box("neck_lower", (2, 5, 2))).at((-1, 7, -7))
    upper = neck.add(Part("neck_upper", pivot=(0, 12, -4)))
    # Head first: of two boxes in one plane the build lets the earlier one lie in front, so the neck never covers the eye.
    head = upper.add(Part("head", pivot=(0, 16, -2)))
    head.add(Box("skull", (2, 3, 4))).at((-1, 15, -5))
    head.add(Box("bill", (2, 1, 5))).at((-1, 15, -10))

    plume = head.add(Part("plume", pivot=(0, 18, -1), rotation=(PLUME_DROOP, 0, 0)))
    plume.add(Box("plume", (0, 1, 4))).at((0, 17, -1))

    high = upper.add(Part("neck_high", pivot=(0, 16, -2), rotation=(LEAN_BACK, 0, 0)))
    high.add(Box("neck_upper", (2, 5, 2))).at((-1, 11, -3))

    right_wing = torso.add(wing())
    torso.add(mirror(right_wing))
    right_leg = body.add(leg())
    body.add(mirror(right_leg))

    walk(mob)
    breathe(mob)
    strike(mob)
    fly(mob)
    still(mob, "glide", GLIDE)
    brake(mob)
    trims(mob)
    take_off(mob)
    land(mob)
    eat_ground(mob)
    sleep(mob)
    preen(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob


GAIT = {"left": (0.0, 0.65), "right": (0.5, 0.65)}   # behaviour.md, Gait
WALK_SWING = 22                                       # degrees each way: long light legs
WALK_LIFT = 1                                         # texels (2 first: the hip rose 2 texels, note 14)
WALK_BODY = dict(roll=2.5, sway=0.1, heave=0.15, surge=0.15)   # the waddle (note 14): the
                                                      # most roll before the legs splay over 4 deg


def head_bob(t, period=0.5, thrust=0.3):
    """The head bob of a walking bird, -1 (back) .. 1 (forward), once per step: a quick
    smooth thrust forward right after each footfall, then the head holds still in the
    world while the body walks under it, i.e. drifts back against the body."""
    u = np.mod(np.asarray(t, dtype=float) / period, 1)
    return np.where(u < thrust, -np.cos(np.pi * u / thrust), 1 - 2 * (u - thrust) / (1 - thrust))


def walk(mob):
    """Slow bipedal walk, feet lifted high; the head bob comes from the neck leaning
    forward and back while neck_upper and head turn against it (the beak stays level);
    the plume and tail follow late and small, once a stride. The bob is the one movement that comes twice
    a cycle: a walking heron thrusts its head at every step."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, GAIT, swing=WALK_SWING, lift=WALK_LIFT,
                       body=gait.body_motion(**WALK_BODY))
    bob = lambda t: head_bob(t)
    # The body rolls -2.5 sin(2 pi (t - 0.07)) (read back with measure); the neck rolls
    # against it a little late so the head stays upright, the tail follows it.
    curve(anim, "neck", "rotation", x=lambda t: -6 * bob(t), z=wave(1.5, 1.0, -0.11))
    curve(anim, "neck_upper", "rotation", x=lambda t: 3 * bob(t))
    curve(anim, "head", "rotation", x=lambda t: 3 * bob(t))
    curve(anim, "plume", "rotation", x=wave(3, 1.0, -0.15))
    curve(anim, "tail", "rotation", y=wave(2, 1.0, -0.15), z=wave(-1.5, 1.0, -0.17))
    return result


BREATH = 1.2   # seconds a breath: the golden eagle's, a bird of the same length


def breathe(mob):
    """Breathing while it stands: the torso widens and narrows, one breath in 1.2 s, 0 to 3 % (0.12 texel
    on the 4-wide torso). The body has no box of its own, so its scale carries the breath to the torso and
    the folded wings, which ride out on the flanks with it; the neck, the legs and the tail keep their size
    and place. Keyed on the body, so every gait (which claims the body) quiets it: in flight the body's
    width would stretch the spread wings' span."""
    anim = mob.animation("breathe", BREATH, "loop")
    width = 1.015 + wave(0.015, BREATH)
    curve(anim, "body", "scale", x=width)
    for part in ("neck", "leg_right", "leg_left"):          # hanging from the body: as own_scale does
        arm = mob.part(part).pivot[0] - mob.part("body").pivot[0]
        curve(anim, part, "scale", x=lambda t: 1 / width(t))
        if arm:
            curve(anim, part, "position", x=lambda t, d=arm: (1 / width(t) - 1) * d)
    curve(anim, "tail", "scale", x=lambda t: 1 / width(t))   # on the centre line, turned about x only


def strike(mob):
    """The strike: a slow lean in with the neck stretched and the beak level, a pause,
    the flash strike down into the water ahead (beak 70 degrees down, its tip about 2
    texels above the ground, 13 ahead), a moment there, then up with the beak
    raised to swallow, and back. The feet stay planted throughout. The loop section is the wait in
    the lean, 1.0 to 2.0 s, when every lagged part has arrived: the strike is the way out."""
    anim = mob.animation("strike", 3.5, "once")
    t = Timeline(anim, planted=LEGS, tolerance=FIT)
    late = {"plume": 0.08, "tail": 0.1}
    t.at(0, REST).at(0.8, STALK, lag=late)
    t.hold(until=2.0)
    t.at(2.1, STRIKE, ease="in", lag={})                   # two ticks
    t.hold(until=2.35)
    t.at(2.7, SWALLOW, ease="overshoot", amount=0.1, lag=late)
    t.hold(until=2.9, lag={})
    t.at(3.35, REST, lag=late)
    return t.write()


BEAT = Beat(0.8, slow_down=0.15)   # one wing beat: slow and deep
HAND = 0.1                         # of a beat the hand follows the arm late


def fly_wing(sign):
    """The beat of one wing on top of FLYING (`sign` 1 right, -1 left). On the downstroke it is stretched, its leading
    edge down and the hand bent up by the load; on the upstroke it is drawn in, the leading edge up, the hand hanging."""
    side = "right" if sign > 0 else "left"
    lift = lambda t: -36 * BEAT.stroke(t)
    return (
        (f"wing_{side}", "rotation", {"y": lambda t: sign * (5 - 15 * BEAT.up(t)), "z": lambda t: sign * lift(t)}),
        (f"wing_{side}", "position", {"x": lambda t: sign * ROOT * SPAN * (np.cos(np.radians(np.maximum(lift(t), 0))) - 1)}),
        (f"wing_{side}", "scale", {"z": lambda t: 0.03 - 0.17 * BEAT.up(t)}),
        (f"wing_tip_{side}", "rotation", {"y": lambda t: sign * (-10 + 42 * BEAT.up(t, HAND))}),
        (f"leg_{side}", "rotation", {"x": lambda t: 1.5 * BEAT.stroke(t, 0.2)}))


# fly's motion on top of FLYING, per part and channel: take_off fades it in towards its end and land
# fades it out from its start, so both meet fly in its first pose and moving as it moves there.
FLY_MOTION = (*fly_wing(1), *fly_wing(-1),
              ("plume", "rotation", {"x": lambda t: 4 * BEAT.stroke(t, 0.1)}))
FIT = {"rotation": 0.1, "position": 0.01}   # a loop section's ends, and the joins to fly, meet within 0.2 deg


def fly_motion(t, share=lambda tt: 1, shift=0.0):
    """Add fly's motion to timeline t, weighted by share(time) and shifted so that fly's time 0 falls at
    `shift` seconds of this clip."""
    for part, channel, axes in FLY_MOTION:
        t.add(part, channel, **{axis: (lambda tt, f=f: share(tt) * f(np.asarray(tt) - shift))
                                for axis, f in axes.items()})


def fly(mob):
    """Flight: the wings beat slow and deep, the hands following late; the neck folded onto the shoulders, the legs
    trailing. The body is still: the way it flies is the game's (docs/behaviour/working/flight.md)."""
    t = Timeline(mob.animation("fly", BEAT.length, "loop"), tolerance=FIT)
    t.at(0, FLYING).hold(until=BEAT.length)
    fly_motion(t)
    return t.write()


def brake(mob):
    """Before a landing: tipped up and still, the neck coming out, the legs reaching down, the tail fanned; the wings
    beat against the way, 0 s in the middle of the downstroke as in fly."""
    strokes(mob, "brake", Beat(0.7), FLARE, BACKBEAT, late={"wing_tip_right": 0.1, "wing_tip_left": 0.1})


def trims(mob):
    """What the flight lays on its gaits, for the right side and mirrored. Turning, the tail twists into the turn and the
    trailing legs swing out of it, the head looks into it and stays more level, the inner hand is drawn in. In a stall
    one wing drops with its hand bent up, the other reaches out, and the body twists after it. Under load the wings bend
    up, the hands most; just off the ground the legs still hang from the push."""
    turn = Pose(tail=rot(0, 7, -14) + scale(1.15, 1, 1), head=rot(0, -8, 12), wing_tip_right=rot(0, 9, 0),
                wing_right=rot(0, -4, 0), wing_left=rot(0, -4, 0), leg_right=rot(0, 5, 0), leg_left=rot(0, 5, 0))
    stall = Pose(body=rot(0, -3, 5), head=rot(0, 3, -5), tail=rot(-8, 6, -10) + scale(1.2, 1, 1),
                 wing_right=rot(0, -8, -22), wing_tip_right=rot(0, -20, 0), wing_left=rot(0, -5, -8))
    for name, pose in (("trim_turn", turn), ("trim_stall", stall)):
        still(mob, f"{name}_right", pose)
        still(mob, f"{name}_left", pose.mirrored())
    load = Pose(wing_right=rot(0, 0, 5), wing_tip_right=rot(0, -11, 0))
    still(mob, "trim_strain", load | load.mirrored())
    still(mob, "trim_push", legs(32))


def take_off(mob):
    """Take-off (note 10): a crouch with the neck forward, the wings open and unfold up,
    two deep downstrokes that push the body up and forward while the legs swing back
    to trail, and the neck folds back; it ends in the flight loop's first pose and moving as fly
    moves there (fly's motion faded in over the second stroke), so fly follows without a jump.
    The game lifts the mob; the body's own rise is the push."""
    anim = mob.animation("take_off", 1.6, "once")
    t = Timeline(anim, tolerance=FIT)
    late = {"plume": 0.06, "tail": 0.06,
            "wing_tip_right": 0.05, "wing_tip_left": 0.05}
    t.at(0, REST).at(0.3, CROUCH, lag=late)
    t.at(0.55, RAISED, ease="out", lag=late)                       # unfold and raise
    t.at(0.8, CROUCH.blend(FOLDED, 0.35) | wings(-30, -10) | legs(-32), ease="in", lag=late)   # the push: off the ground
    t.at(1.05, CROUCH.blend(FOLDED, 0.7) | wings(50, 18) | legs(-62), lag=late)
    t.at(1.6, FLYING, lag={})                                       # the second stroke into fly
    t.add("body", "position", y=between(lambda tt: 1.7 * np.sin(np.pi * np.clip((tt - 0.55) / 1.05, 0, 1)),
                                        0.5, 1.6, fade=0.05))
    fly_motion(t, share=lambda tt: ease(tt, 1.1, 1.6), shift=1.6)   # the second stroke runs into fly's beat
    return t.write()


def ease(t, start, end):
    """0 before start, 1 after end, smooth between."""
    return (1 - np.cos(np.pi * np.clip((np.asarray(t, dtype=float) - start) / (end - start), 0, 1))) / 2


TOUCHDOWN = 1.0    # seconds into land
REACH = 22         # degrees the legs are ahead at touchdown
SETTLED = 1.45     # the body has come over the feet


def land(mob):
    """Landing, from the flight loop's first pose and its motion there: the body tips up and the spread wings brake
    with two strokes while the legs swing from behind to the front; the feet touch down
    ahead of the body, which comes over them and dips; the wings fold once it stands. The
    feet stay on their spot from the touchdown on: the hips ride over the soles as in the
    walk (gait.Leg), the legs turned against the body's tilt (its pivot is at the hips)."""
    anim = mob.animation("land", 2.2, "once")
    sole = gait.leg(mob, "leg_right")
    behind = float(np.interp(REACH, sole.stance_angle(np.linspace(0, -6, 601)), np.linspace(0, 6, 601)))
    upright = lambda pitch: Pose(body=rot(pitch)) | legs(-pitch)
    t = Timeline(anim, tolerance=FIT)
    t.at(0, FLYING | Pose(**{leg: rot(0) + pos(*TRAILING.move(leg).position) for leg in LEGS}))
    t.at(0.4, upright(26) | wings(50, -14) | Pose(neck=rot(16), neck_upper=rot(-4), head=rot(-34)))
    t.at(0.65, upright(32) | wings(-18, 10) | Pose(neck=rot(6), head=rot(-34)), ease="in")
    t.at(0.9, upright(28) | wings(52, -14) | Pose(neck=rot(0), head=rot(-28)))
    t.at(1.2, upright(6) | wings(0, 8) | Pose(neck=rot(-10), neck_upper=rot(4), head=rot(2)))
    t.at(1.45, upright(-6) | wings(45, -10) | Pose(neck=rot(-12), neck_upper=rot(6), head=rot(12)))
    t.at(1.95, REST)
    t.hold(until=2.2)
    # How far the hips are behind the feet, and the leg's angle to the ground.
    lag = lambda tt: behind * (ease(tt, 0.2, TOUCHDOWN) - ease(tt, TOUCHDOWN, SETTLED))
    def angle(tt):
        swing = -TRAIL + (TRAIL + REACH) * ease(tt, 0.15, TOUCHDOWN - 0.1)
        return np.where(np.asarray(tt) < TOUCHDOWN, swing, sole.stance_angle(-lag(tt)))
    dip = lambda tt: 0.6 * np.sin(np.pi * np.clip((np.asarray(tt) - TOUCHDOWN) / 0.7, 0, 1)) ** 2
    flare = lambda tt: 2.6 * np.sin(np.pi * np.clip(np.asarray(tt) / TOUCHDOWN, 0, 1))
    stand = lambda tt: (sole.hip_height(angle(tt)) - sole.length) * ease(tt, 0.4, TOUCHDOWN)
    t.add("body", "position", y=lambda tt: flare(tt) + stand(tt) - dip(tt), z=lag)
    for leg in LEGS:
        t.add(leg, "rotation", x=angle)
        t.add(leg, "position", y=dip)
    fly_motion(t, share=lambda tt: 1 - ease(tt, 0, 0.35))        # fly's beat dies away into the braking
    return t.write()


LATE = {"plume": 0.08, "tail": 0.1}


def eat_ground(mob):
    """A fish picked up from the ground and swallowed whole: the beak goes down to it without
    haste, takes it in a nip and lifts it (the way in). Held, the heron turns the fish head
    first with a toss (the loop section, 2.2 to 3.4 s). The
    way out: the throat stretches up and gulps it down, and back. The feet stay planted."""
    anim = mob.animation("eat_ground", 5.55, "once")
    t = Timeline(anim, planted=LEGS, tolerance=FIT)
    t.at(0, REST).at(0.8, PICK, lag=LATE)
    t.hold(until=1.4, lag={})
    t.at(2.0, LIFT, lag=LATE)
    t.hold(until=2.45, lag={})
    t.at(2.75, TOSS, ease="out", lag=LATE)
    t.at(3.1, LIFT, lag=LATE)
    t.hold(until=3.4, lag={})
    t.at(3.75, GULP, lag=LATE)
    t.hold(until=4.65, lag={})
    t.at(5.25, REST, lag=LATE)
    t.hold(until=5.55, lag={})
    t.add("head", "rotation", x=between(wave(5, 0.5, -0.85 / 0.5), 0.85, 1.35, fade=0.1))            # the nip
    t.add("neck", "rotation", x=between(wave(-4, 0.8, -3.75 / 0.8), 3.75, 4.55, fade=0.1))           # the gulp
    t.add("neck_upper", "rotation", x=between(wave(6, 0.8, -3.75 / 0.8), 3.75, 4.55, fade=0.1))
    return t.write()


ASLEEP = 3.4          # sleep: the loop section begins, every lag arrived
SLEPT = ASLEEP + 4.0  # sleep: it ends, one sleeping breath later
WAKE = SLEPT + 0.3    # sleep: the breaths have faded out, the way out begins


def sleep(mob):
    """One action. The way in: the weight goes over the left leg, the right one folds up to the belly,
    the neck sinks into the shoulders and the beak onto the breast. Asleep (the loop section, one breath): slow
    breathing that lifts the breast and the head on it. The way out, unhurried: the neck comes up and the head looks round; it gets up,
    the folded leg coming down and the body back over both feet (the hurry stretch); then the right wing
    and the right leg stretch back together, long, and fold again; a shake runs from the head to the
    tail."""
    w = WAKE
    anim = mob.animation("sleep", w + 10.85, "once")
    t = Timeline(anim, planted=("leg_left",), tolerance=FIT)
    t.at(0, REST).at(0.7, SHIFTED)
    t.at(1.5, TUCKED | Pose(body=rot(3) + pos(-SHIFT, 0, 0), neck=rot(4) + pos(0, -0.5, 0.2), head=rot(-7)), lag=LATE)
    t.at(3.0, SLEEPING, lag=LATE)
    t.hold(until=w, lag={})

    asleep = lambda f: between(f, 3.0, w, fade=0.3)     # 0 at the loop's two ends, the same motion at both
    t.add("body", "rotation", x=asleep(wave(0.9, 4.0, -ASLEEP / 4.0)))
    t.add("neck", "position", y=asleep(wave(0.15, 4.0, -ASLEEP / 4.0)))
    t.add("head", "rotation", x=asleep(wave(-1.2, 4.0, -ASLEEP / 4.0)))

    awake = TUCKED | Pose(body=rot(2) + pos(-SHIFT, 0, 0), neck=rot(0), head=rot(-2))
    t.at(w + 1.4, awake, lag=LATE)
    t.hold(until=w + 2.6, lag={})                       # looks round, then gets up
    t.add("head", "rotation", y=between(wave(16, 1.6, -(w + 0.9) / 1.6), w + 0.9, w + 2.5, fade=0.3))
    t.at(w + 3.7, SHIFTED, lag=LATE)                    # the hurry stretch: the leg comes down
    t.at(w + 4.5, REST, lag=LATE)                       # and the body goes back over both feet
    t.hold(until=w + 4.9, lag={})
    t.at(w + 5.5, SHIFTED)                              # the weight onto the left leg for the stretch
    t.at(w + 6.0, HALF_STRETCHED, ease="in", lag=LATE)
    t.at(w + 6.55, STRETCHED, ease="out", lag=LATE | {"wing_tip_right": 0.1})
    t.hold(until=w + 7.55, lag={})
    t.at(w + 8.0, HALF_STRETCHED, ease="in", lag=LATE)
    t.at(w + 8.5, SHIFTED, ease="out", lag=LATE)
    t.at(w + 8.95, REST, lag=LATE)
    t.hold(until=w + 10.85, lag={})
    shake(t, w + 9.05)
    return t.write()


def shake(t, start, length=1.2, phase=0.0):
    """A rousing shake from the head back to the tail, dying away; `phase` (in periods) turns which way
    it swings first."""
    fade = lambda delay: (lambda tt: ease(tt, start + delay, start + delay + 0.1)
                          * np.clip(1 - (np.asarray(tt) - start - delay) / length, 0, 1))
    for part, amount, delay in (("head", 12, 0.0), ("neck", 4, 0.04), ("tail", 8, 0.16)):
        swing = wave(amount, 0.4, phase - (start + delay) / 0.4)
        t.add(part, "rotation", **{"y" if part == "tail" else "z": swing * fade(delay)})
    for part, sign in (("wing_right", 1), ("wing_left", -1)):     # the wings loosen and close
        t.add(part, "rotation", z=lambda tt, s=sign: s * 6 * np.abs(np.sin(np.pi * (np.asarray(tt) - start) / 0.4))
              * fade(0.1)(tt))


def preen(mob):
    """The beak goes to the breast (the way in). The loop section, 1.0 to 4.9 s, goes round once from the
    breast: it combs the breast feathers in slow nibbles, runs along the left wing, held a little out, from
    the shoulder back, and returns to the breast. The way out: the head comes up as the nibbles die away,
    and a rousing shake settles the feathers."""
    anim = mob.animation("preen", 7.3, "once")
    t = Timeline(anim, planted=LEGS, tolerance=FIT)
    t.at(0, REST).at(0.8, CHEST, lag=LATE)
    t.hold(until=1.7, lag={})
    t.at(2.6, FLANK, lag=LATE)
    t.hold(until=3.8, lag={})
    t.at(4.7, CHEST, lag=LATE)
    t.hold(until=4.9, lag={})                  # the loop ends 0.2 s into the breast; the nibbles die away after
    t.at(5.7, REST, lag=LATE)
    t.hold(until=7.3, lag={})
    # The nibbles begin at the loop's ends (1.0 and 4.9 s, ten of them apart): their keys run straight across the seam.
    nibble = wave(5, 0.39, -1.0 / 0.39)
    t.add("head", "rotation", x=between(nibble, 0.8, 1.7, fade=0.15) + between(wave(4, 0.4, -2.6 / 0.4), 2.6, 3.8, fade=0.15)
          + between(nibble, 4.7, 5.3, fade=0.15))
    t.add("neck", "rotation", y=between(wave(7, 1.2, -2.6 / 1.2), 2.6, 3.8, fade=0.2))      # once along the wing
    shake(t, 5.8)
    return t.write()
