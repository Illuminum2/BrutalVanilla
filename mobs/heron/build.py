"""The grey heron (the main model).

Size: card 0.9 x 1.3 x 0.4 blocks -> 14 long, 21 high, 6 wide texels. Height and width
are taken as they are; the length 14 is taken as the body with the tail (12) plus the
neck's forward lean: the head and the dagger beak reach 9 texels in front of the breast,
as the real bird's do (refs/side_walk.jpg: beak tip to tail 1.15 x the height), so beak
tip to tail is 22.

Approach: the outline in 1-texel steps, read from the side reference on a grid (one
cell about one texel at this height): the body tilted, high at the shoulders and
sloping down to the crossed wing tips over the tail; long bare legs (8 of 21); the neck
a gentle S of three 2x2 steps; a small rounded head with the beak.

Side view (z from the beak tip, -14, to the tail, 8; y up; photo at 21/22 texel per cell):
  top line      beak tip 19, beak 20, head 21 (z -9..-5), neck S, shoulders 13 (z -3..0),
                12 (z 1..2), 11, 11, 10; wing tips 10 and 9 over the tail at z 7
  underside     beak 18, head 18, neck front z -6 (y 11..13), -7 (13..15), -6 (15..18),
                breast 9 (z -5), 8 (z -4), belly 7 (z -3..2), rear 8 (z 3..5), tail 8 (z 6..8);
                legs 1..7 bare, feet 0..1  (photo: belly y 7, shoulders 13.5)
Top view, the width: beak 2, head 2 with 4-wide cheeks, neck 2, body 4, the folded wings
  outside it 6 (x -3..3), tail 4, the feet 8 (x -4..4).

Part list (texels, w x h x l; at() corners are the left, bottom, front corner):
  body                torso: 4 wide, stacked from BODY (below), 6 boxes rounding the
                      breast, shoulders and rear
    tail              4x1x2 under the wing tips
    neck              lower 2x2x2, bulge 2x2x2 (a texel forward); no breast plumes (note 4)
      neck_upper      2x3x2, a texel back again (the S)
        head          skull 2x3x4, cheeks 4x1x3 (the eyes on their sides), beak base 2x2x2,
                      beak tip 2x1x3 (its lower half: the dagger points a little down)
          plume       a plane 0x1x2 from the back of the crown in the middle, hanging
                      16 degrees, with
            plume_tip a plane 0x1x2 hanging 22 degrees more: the plume curving down
                      (notes 3, 5, 7)
    wing_right/left   arm 1x4x6 inside the torso at rest (x 1..2), the wing's inner third
                      once spread (note 10)
      wing_mid_right/left  coverts 1 wide on the body's side (x 2..3), from COVERT: a
                      texel lower than the back, which rounds over them; slides 6 out
                      along the arm when the wing spreads
        wing_tip_right/left  primaries from PRIMARIES, stepping down over the tail; in
                      flight they continue the wing outward from the wrist
    leg_right/left    thigh 2x2x2 (y 6..8, under the belly), shank 1x5x1, toes 1x1x3 and 2 x 1x1x2,
                      hind toe 1x1x2
  43 boxes.

Proportion sheet (against the body length 11, breast to rear):
  legs 7 bare + 1 thigh of 21 high = 0.38 (photo 0.35); hips at y 8
  body 6 deep (y 7..13) of 11 = 0.55 (note 13; 7 first); 4 wide, 6 with the folded wings
  neck 7 high (y 11..18), 5 showing above the shoulders; head 3 high, 4 long; beak 5 long
  = 1.25 x the head (photo 1.1); head + beak 9 in front of the breast = 0.82 of the body

Signature features: the long bare legs, the S of the neck under a small head with the
long dagger beak, the black plume, the folded wings sloping to the dark wing tips.

Face (the head from the front, x -2..2, top row first; H head, E the cheek with the eye on
its side face, B beak in front, . nothing):
  y 20..21   . H H .     crown
  y 19..20   E H H E     cheeks 4 wide; the eyes on the side faces at z -8 (front texel)
  y 18..19   . B B .     beak base, 2 wide, the tip below its middle
Side of the head (z -9..-5): eye at z -8..-7, y 19..20; the black stripe from above the
eye back to the plume at y 20..21 (texture stage).
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The plume at rest, one plane in the middle (note 7) of a base and a tip that hangs
# further: a curve (note 3). +x lowers a part reaching backwards.
PLUME_DROOP = 16
PLUME_TIP_DROOP = 22


# Poses (offsets from rest). +x rotation tips a part's top backwards: on the body, neck
# and head it lifts the beak; on a leg (hanging below its hip) it swings the foot
# forward; on the plume (reaching back) it lowers the tip. The beak is level at rest, so
# the sum of the x rotations of body, neck, neck_upper and head is the beak's angle.
LEGS = ("leg_right", "leg_left")
STALK = Pose(body=rot(-12), neck=rot(-22), neck_upper=rot(12), head=rot(20))   # beak level, -2
STRIKE = Pose(body=rot(-30), neck=rot(-45), neck_upper=rot(5), head=rot(0))    # beak 70 down
SWALLOW = Pose(body=rot(-4), neck=rot(6), neck_upper=rot(4), head=rot(34))     # beak 40 up
# Spread: x -90 turns the folded wing's chord backwards, then z -90 swings its length out
# to the right, flat (R = Rz . Ry . Rx); its root a texel in the flank (note 15), its top
# level with the back (note 12).
ARM = 6   # texels the spread wing gains: the arm, hidden in the body while folded
_WING = Pose(wing_right=rot(-90, 0, -90),
             wing_mid_right=pos(-1, 0, ARM),       # out along the arm, level with it
             leg_right=rot(-80))                  # legs trail back
# The wings opened but not yet spread out, raised for the first downstroke of the take-off.
_RAISED = Pose(wing_right=rot(-90, 0, -90 + 60), wing_mid_right=pos(-1, 0, ARM),
               wing_tip_right=rot(0, -20, 0))
CROUCH = Pose(body=rot(-14), neck=rot(-16), neck_upper=rot(10), head=rot(18))
RAISED = CROUCH | _RAISED | _RAISED.mirrored()
FLYING = Pose(neck=rot(35), neck_upper=rot(-10), head=rot(-25)) | _WING | _WING.mirrored()
POSES = {"stalk": STALK, "strike": STRIKE, "swallow": SWALLOW, "flying": FLYING, "crouch": CROUCH,
         "raised": RAISED}


ANKLE = (2.5, 3.5, -0.5)   # the middle of the texel the shank's two boxes share (right leg)


def leg():
    """The right leg: the feathered thigh half inside the belly, the bare shank, the
    three forward toes (the middle one longest) and the hind toe. The shank is two boxes
    that share the ankle's texel, the lower one with the toes in a part of its own
    (foot_right): straight at rest and in every walk, folded when a leg is tucked up."""
    part = Part("leg_right", pivot=(2, 8, -1))   # the hip, the thigh's top middle
    part.add(Box("thigh_right", (2, 2, 2))).at((1, 6, -2))
    part.add(Box("shank_right", (1, 3, 1))).at((2, 3, -1))
    foot = part.add(Part("foot_right", pivot=(2, 4, -1)))   # poses turn it about ANKLE
    foot.add(Box("shank_low_right", (1, 3, 1))).at((2, 1, -1))
    foot.add(Box("toe_mid_right", (1, 1, 3))).at((2, 0, -4))     # three toes (note 9): the middle
    foot.add(Box("toe_in_right", (1, 1, 2))).at((1, 0, -3))      # one longest, the inner and
    foot.add(Box("toe_out_right", (1, 1, 2))).at((3, 0, -3))     # outer a texel shorter
    foot.add(Box("hind_toe_right", (1, 1, 2))).at((2, 0, -1))
    return part


# Side profiles: z -> (bottom y, top y) of a column one texel long, read from the side
# reference. Consecutive equal columns become one box.
# The back a texel lower than first built (note 13: less fat): shoulders 13, not 14.
BODY = {-5: (9, 12), -4: (8, 12), -3: (7, 13), -2: (7, 13), -1: (7, 13), 0: (7, 13),
        1: (7, 12), 2: (7, 12), 3: (8, 11), 4: (8, 11), 5: (8, 10)}
COVERT = {-3: (9, 12), -2: (8, 12), -1: (8, 12), 0: (8, 12), 1: (8, 11), 2: (8, 11)}
PRIMARIES = {3: (8, 11), 4: (8, 11), 5: (8, 10), 6: (8, 10), 7: (8, 9)}


def stack(part, name, x, width, profile, side=""):
    """Boxes `width` wide from x, one per run of equal columns of `profile`, named
    name1, name2... (with `side`: name1_right...)."""
    runs, zs = [], sorted(profile)
    for z in zs:
        if runs and runs[-1][1] == z and profile[runs[-1][0]] == profile[z]:
            runs[-1][1] = z + 1
        else:
            runs.append([z, z + 1])
    for i, (z0, z1) in enumerate(runs):
        bottom, top = profile[z0]
        part.add(Box(f"{name}{i + 1}{side}", (width, top - bottom, z1 - z0))).at((x, bottom, z0))


def wing():
    """The right wing folded on the body's side, a texel lower than the back so the back
    rounds over it: the coverts from the shoulder, the primaries behind them stepping
    down over the tail. Unfolding (note 10): the arm, hidden inside the body at rest,
    is the wing's inner third in flight; the coverts and primaries (wing_mid) slide out
    along it by ARM texels, so the spread wing is 17 long instead of 11."""
    part = Part("wing_right", pivot=(2, 12, -2))   # the shoulder, the coverts' top front
    part.add(Box("arm_right", (1, 4, ARM))).at((1, 8, -3))   # inside the torso at rest
    mid = part.add(Part("wing_mid_right", pivot=(2, 12, -2)))
    stack(mid, "covert", 2, 1, COVERT, "_right")
    tip = mid.add(Part("wing_tip_right", pivot=(2, 11, 3)))   # the wrist, at the coverts' back
    stack(tip, "primaries", 2, 1, PRIMARIES, "_right")
    return part


def build(variant=None):
    mob = Model("heron")

    body = mob.add(Part("body", pivot=(0, 8, -1)))
    stack(body, "torso", -2, 4, BODY)

    tail = body.add(Part("tail", pivot=(0, 9, 6)))
    tail.add(Box("tail", (4, 1, 2))).at((-2, 8, 6))   # under the crossed wing tips

    neck = body.add(Part("neck", pivot=(0, 11, -4)))   # the neck's base in the shoulders
    neck.add(Box("neck_lower", (2, 2, 2))).at((-1, 11, -6))
    neck.add(Box("neck_bulge", (2, 2, 2))).at((-1, 13, -7))

    upper = neck.add(Part("neck_upper", pivot=(0, 15, -5)))
    upper.add(Box("neck_upper", (2, 3, 2))).at((-1, 15, -6))

    head = upper.add(Part("head", pivot=(0, 18, -5)))
    head.add(Box("skull", (2, 3, 4))).at((-1, 18, -9))
    head.add(Box("cheeks", (4, 1, 3))).at((-2, 19, -9))
    head.add(Box("beak_base", (2, 2, 2))).at((-1, 18, -11))
    head.add(Box("beak_tip", (2, 1, 3))).at((-1, 18, -14))

    plume = head.add(Part("plume", pivot=(0, 20, -5), rotation=(PLUME_DROOP, 0, 0)))
    plume.add(Box("plume", (0, 1, 2))).at((0, 19, -5))
    tip = plume.add(Part("plume_tip", pivot=(0, 20, -3), rotation=(PLUME_TIP_DROOP, 0, 0)))
    tip.add(Box("plume_tip", (0, 1, 2))).at((0, 19, -3))

    right_wing = body.add(wing())
    body.add(mirror(right_wing))
    right_leg = body.add(leg())
    body.add(mirror(right_leg))

    walk(mob)
    idle(mob)
    strike(mob)
    fly(mob)
    takeoff(mob)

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
    the plume and tail follow late and small."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, GAIT, swing=WALK_SWING, lift=WALK_LIFT,
                       body=gait.body_motion(**WALK_BODY))
    bob = lambda t: head_bob(t)
    # The body rolls -2.5 sin(2 pi (t - 0.07)) (read back with measure); the neck rolls
    # against it a little late so the head stays upright, the tail follows it.
    curve(anim, "neck", "rotation", x=lambda t: -6 * bob(t), z=wave(1.5, 1.0, -0.11))
    curve(anim, "neck_upper", "rotation", x=lambda t: 3 * bob(t))
    curve(anim, "head", "rotation", x=lambda t: 3 * bob(t))
    curve(anim, "plume", "rotation", x=wave(3, 0.5, -0.15))
    curve(anim, "plume_tip", "rotation", x=wave(4, 0.5, -0.25))
    curve(anim, "tail", "rotation", x=wave(1.5, 0.5, -0.1), y=wave(2, 1.0, -0.15),
          z=wave(-1.5, 1.0, -0.17))
    return result


def idle(mob):
    """Standing still in the water: slow breathing, the neck's S shifting a little, a slow
    look along the water to one side and the other with a tilt of the head (one eye
    on the water); the plume follows late."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.008 + wave(0.008, 2.0), y=1.004 + wave(0.004, 2.0))
    curve(anim, "neck", "rotation", x=wave(2.5, 8.0))
    curve(anim, "neck_upper", "rotation", x=wave(-1.5, 8.0, 0.05))
    look = between(wave(20, 4.0), 2.0, 6.0, fade=0.6)
    tilt = between(wave(7, 4.0, 0.02), 2.0, 6.0, fade=0.6)
    curve(anim, "head", "rotation", x=wave(-1.0, 8.0, 0.02) + wave(1.0, 2.0, 0.3),
          y=look, z=tilt)
    curve(anim, "plume", "rotation", x=wave(2, 4.0, -0.1),
          y=between(wave(-8, 4.0, -0.05), 2.0, 6.0, fade=0.6))
    curve(anim, "plume_tip", "rotation", x=wave(3, 4.0, -0.2),
          y=between(wave(-10, 4.0, -0.1), 2.0, 6.0, fade=0.6))
    curve(anim, "tail", "rotation", y=wave(1.5, 8.0, 0.3))


def strike(mob):
    """The strike: a slow lean in with the neck stretched and the beak level, a pause,
    the flash strike down into the water ahead (beak 70 degrees down, its tip 2 to 5
    texels above the ground, 14 to 16 ahead), a moment there, then up with a head toss
    to swallow, and back. The feet stay planted throughout."""
    anim = mob.animation("strike", 2.8, "once")
    t = Timeline(anim, planted=LEGS)
    late = {"plume": 0.08, "plume_tip": 0.14, "tail": 0.1}
    t.at(0, REST).at(0.8, STALK, lag=late)
    t.hold(until=1.3)
    t.at(1.4, STRIKE, ease="in", lag={})                   # two ticks
    t.hold(until=1.65)
    t.at(2.0, SWALLOW, ease="overshoot", amount=0.1, lag=late)
    t.hold(until=2.2, lag={})
    t.at(2.65, REST, lag=late)
    t.add("head", "rotation", x=between(wave(6, 0.12), 2.0, 2.25, fade=0.04))   # the toss
    return t.write()


FLAP = 0.8   # seconds per wingbeat: slow and deep


def fly(mob):
    """Flight: wings spread and beating slow and deep (28 degrees each way), the wing tips
    following late; the neck folded back onto the shoulders, the legs trailing; the body
    rises a little on each downstroke."""
    anim = mob.animation("fly", FLAP, "loop")
    t = Timeline(anim)
    t.at(0, FLYING).hold(until=FLAP)
    t.add("wing_right", "rotation", z=wave(28, FLAP))
    t.add("wing_left", "rotation", z=wave(-28, FLAP))
    t.add("wing_tip_right", "rotation", y=wave(14, FLAP, 0.2))    # +y bends the tip down
    t.add("wing_tip_left", "rotation", y=wave(-14, FLAP, 0.2))
    t.add("body", "position", y=wave(0.5, FLAP, 0.4))
    t.add("head", "rotation", x=wave(2, FLAP, 0.5))
    for leg in LEGS:
        t.add(leg, "rotation", x=wave(2, FLAP, 0.3))
    t.add("plume", "rotation", x=wave(4, FLAP, 0.1))
    t.add("plume_tip", "rotation", x=wave(5, FLAP, 0.0))
    return t.write()


def takeoff(mob):
    """Take-off (note 10): a crouch with the neck forward, the wings open and unfold up,
    two deep downstrokes that push the body up and forward while the legs swing back
    to trail, and the neck folds back; it ends in the flight loop's first pose, so fly
    follows without a jump. The game lifts the mob; the body's own rise is the push."""
    anim = mob.animation("takeoff", 1.6, "once")
    t = Timeline(anim)
    late = {"plume": 0.06, "plume_tip": 0.1, "tail": 0.06,
            "wing_tip_right": 0.05, "wing_tip_left": 0.05}
    t.at(0, REST).at(0.3, CROUCH, lag=late)
    t.at(0.55, RAISED, ease="out", lag=late)                       # unfold and raise
    t.at(0.8, FLYING | Pose(wing_right=rot(-90, 0, -90 - 30),
                            wing_left=rot(-90, 0, 90 + 30)), ease="in", lag=late)
    t.at(1.05, RAISED | Pose(neck=rot(20), neck_upper=rot(-5), head=rot(-15),
                             leg_right=rot(-60), leg_left=rot(-60)), lag=late)
    t.at(1.6, FLYING, lag={})                                       # the second stroke into fly
    t.add("body", "position", y=between(lambda tt: 2.0 * np.sin(np.pi * np.clip((tt - 0.55) / 1.05, 0, 1)),
                                        0.5, 1.6, fade=0.05))
    return t.write()
