"""The lynx (the main model).

Size (note 2: about twice as long, 1.5 times as high and wide as the idea's 1.2 x 0.75 x 0.4):
card 2.4 x 1.2 x 0.6 blocks -> about 38 long, 19 high, 10 wide texels.

Part list (texels, w x h x l):
  body              chest 10x9x12, shoulders 8x1x6, waist 8x7x8 (the tuck-up), rump 10x7x10 under hips 8x2x8
                    (round top, a texel higher than the chest)
    head            skull 8x7x7, muzzle 6x3x3, chin 4x1x2, ruffs 2x4x4 on the skull's lower back sides, each on a 1x1x3 tip (rounded)
      ear_right/left  3x4x1 upright on the skull, each with a black tuft plane 1x3 on top
    front_leg_right/left  column 3x8x3 on a big paw 3x2x5 (2 longer forwards)
    hind_leg_right/left   thigh stepping back 3x2x6, 3x2x5, 3x1x4, hock 3x4x3, big paw 3x2x5 (longer than the front legs)
    tail            base 2x2x8, black tip 2x2x3; hanging back and down
  24 boxes (2 of them tuft planes).

Proportion sheet (against the body length 28 = chest 12 + waist 8 + rump 10 - 2 overlaps):
  head 10 long out of the chest (skull 7 - 1 + muzzle 3 + 1 for the chin's lip) = 0.36; vanilla cat 6/16 = 0.38
  front leg 10 high = 0.36, hind leg 11 high = 0.39 of the body length; body depth 9 = 0.32
  chest top 18, rump top 19, head top 22, ear tips 26, tuft tips 29
  legs 3 wide (note 12); paws as wide and 5 long: longer forwards only (note 11)

Signature features: tall legs on big paws, black ear tufts, wide cheek ruffs, the short black-tipped tail.

Face (front of the skull, 8 wide x 7 high, top row first; E eye, M muzzle; R ruff beside the skull):
      . . . . . . . .         y 21
      . . . . . . . .         y 20
      . E E . . E E .         y 19   eyes 2 wide at x -3..-1 and 1..3, 2 apart
      . . . . . . . .         y 18
  R R . M M M M M M . R R     y 17   muzzle 6 wide, centred, rows y 15..17, 3 long
  R R . M M M M M M . R R     y 16   ruffs 2 wide on each side, rows y 13..17, reaching 2 below the skull
  R R . M M M M M M . R R     y 15   chin 4 wide under the muzzle, row y 14
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
LYNX_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
EARS = ("ear_right", "ear_left")
HIND_HIPS = (0, 11, 10)    # the hind legs' pivots
FRONT_HIPS = (0, 10, -10)  # the front legs' pivots

# Lying down, head up (idle, note 22): the body drops onto its belly, the forelegs lie forward,
# the hind legs fold forward under the haunches; the head stays up, the tail rests on the ground.
LIE = Pose(
    body=pos(0, -8, 0),
    front_leg_right=rot(90), front_leg_left=rot(90),
    hind_leg_right=rot(90), hind_leg_left=rot(90),
    head=rot(-4), tail=rot(20),
)

# Pounce: gather onto the haunches with the head low, leap with the forelegs reaching far
# forward (the hind feet stay planted; the game moves the mob), land nose down.
CROUCH = Pose(   # rigid legs cannot let the body sink: it shifts back onto the haunches, the head goes low
    body=pos(0, 0, 1),
    front_leg_right=rot(5), front_leg_left=rot(5),
    head=rot(4) + pos(0, -2, 0), ear_right=rot(-12), ear_left=rot(-12), tail=rot(15),
)
LEAP = Pose(
    body=rot(18, about=HIND_HIPS),
    front_leg_right=rot(55), front_leg_left=rot(55),
    head=rot(-14), ear_right=rot(-15), ear_left=rot(-15), tail=rot(-25),
)
LAND = Pose(    # nose down onto the forepaws; lifted 0.8 so the pitch does not sink the forefeet
    body=rot(-2, about=HIND_HIPS) + pos(0, 0.8, 0),
    front_leg_right=rot(5), front_leg_left=rot(5),
    head=rot(-8), ear_right=rot(-8), ear_left=rot(-8), tail=rot(5),
)
POSES = {"lie": LIE, "crouch": CROUCH, "leap": LEAP, "land": LAND}


def _hip(box):
    """The top middle of a 3-wide leg box has no whole-texel x (nor z when 3 long): the pivot sits half
    a texel towards the mob's middle (and the front), the same on both sides through the mirror."""
    return (box.from_[0] + 1, box.to[1], (box.from_[2] + box.to[2]) // 2)


def build(variant=None):
    mob = Model("lynx")

    body = mob.add(Part("body", pivot=(0, 14, 0)))
    chest = body.add(Box("chest", (10, 9, 12))).at((-5, 9, -14))
    waist = body.add(Box("waist", (8, 7, 8))).attach(chest, "back", align=["top"], inset=1, offset={"bottom": 1})
    rump = body.add(Box("rump", (10, 7, 10))).attach(waist, "back", align=["bottom"], inset=1)
    hips = body.add(Box("hips", (8, 2, 8))).attach(rump, "top")   # a narrower, shorter top layer: the rump's round top (note 4)
    body.add(Box("shoulders", (8, 1, 6))).attach(chest, "top", align=["front"], offset={"back": 1})   # the shoulder blades


    head = body.add(Part("head", pivot=(0, 16, -13)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (8, 7, 7))).attach(chest, "front", align=["top"], inset=1, offset={"top": 4})
    muzzle = head.add(Box("muzzle", (6, 3, 3))).attach(skull, "front", align=["bottom"])
    head.add(Box("chin", (4, 1, 2))).attach(muzzle, "bottom", align=["front"])
    for side, inner in (("right", "left"), ("left", "right")):
        longer = variant == "snow"   # the winter coat's ruffs reach a texel lower (variants note 23)
        ruff = head.add(Box(f"ruff_{side}", (2, 5 if longer else 4, 4))).attach(
            skull, side, align=["bottom", "back"], inset=1, offset={"bottom": 2 if longer else 1})
        # The bottom row only on the inner texel and a texel shorter: the ruff's lower outer corner rounded (note 9).
        head.add(Box(f"ruff_tip_{side}", (1, 1, 3))).attach(ruff, "bottom", align=[inner, "back"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 4, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.add(Box("tuft_right", (1, 3, 0))).attach(ear_box, "top", align=["right", "back"])
    ear.pivot = ear_box.point("bottom", "back", "left")   # its inner back corner: odd width
    head.add(mirror(ear))

    # Legs 3 wide (note 12), flush with the body's sides; paws as wide, 1 longer forwards (note 11).
    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (3, 8, 3))).attach(chest, "bottom", align=["right", "front"], inset=1,
                                                                 offset={"back": 3, "left": 1})   # front row off (note 13), 1 in (note 18)
    front.add(Box("front_paw_right", (3, 2, 5))).attach(column, "bottom", align=["back"])
    front.pivot = _hip(column)

    hind = Part("hind_leg_right")
    thigh = hind.add(Box("hind_leg_right", (3, 2, 6))).attach(rump, "bottom", align=["right", "back"], inset=1,
                                                             offset={"front": 1})
    # The thigh steps back towards the hock, one texel per layer (note 5): 6, 5, 4 long, then the hock 3.
    shank = hind.add(Box("shank_right", (3, 2, 5))).attach(thigh, "bottom", align=["back"])
    lower = hind.add(Box("shank_lower_right", (3, 1, 4))).attach(shank, "bottom", align=["back"])
    hock = hind.add(Box("hock_right", (3, 4, 3))).attach(lower, "bottom", align=["back"])
    hind.add(Box("hind_paw_right", (3, 2, 5))).attach(hock, "bottom", align=["back"])
    hind.pivot = _hip(thigh)

    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(35, 0, 0)))   # hangs back and down
    tail_base = tail.add(Box("tail", (2, 2, 8))).attach(hips, "back", align=["top"], inset=1)   # note 10: 2 thinner, 3 longer
    tail.add(Box("tail_tip", (2, 2, 3))).attach(tail_base, "back")
    tail.pivot = tail_base.point("top", "front")

    walk(mob)
    idle(mob)
    stalk(mob)
    pounce(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def walk(mob):
    """Slow lateral-sequence cat walk: the shoulders roll, the head stays level, the tail swings a little."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, LYNX_WALK, swing=24, body=gait.body_motion(roll=1.0, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "head", "rotation", x=wave(-0.6, 0.5, -0.05))          # holds the head level against the pitch
    curve(anim, "tail", "rotation", y=wave(6, 1.0, -0.2), x=wave(2, 0.5, -0.15))
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body a little lower and nose down, the head low and
    forward, the tail low and still, the ears forward."""
    anim = mob.animation("stalk", 1.6, "loop")
    gait.walk(mob, anim, LYNX_WALK, swing=16,
              body=gait.body_motion(roll=0.6, pitch=lambda t: -1.5, heave=lambda t: -0.3))
    curve(anim, "head", "position", y=-1.0, z=-1.0)
    curve(anim, "head", "rotation", x=1.5 + wave(-0.4, 0.8, -0.05))   # level against the body's pitch
    curve(anim, "tail", "rotation", x=18 + wave(1, 0.8, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)


def pounce(mob):
    """Gather low, wiggle the hind end, leap with the forelegs reaching, land nose down, recover."""
    anim = mob.animation("pounce", 2.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    late = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.1}
    t.at(0, REST).at(0.4, CROUCH, lag=late)
    t.hold(until=0.95, lag={})
    t.at(1.15, LEAP, ease="out", lag=late)                 # the push: fast out of the crouch
    t.at(1.4, LAND, ease="in", lag=late)                   # comes down onto the forepaws
    t.at(1.9, REST, ease="settle", amount=0.08, lag=late)
    t.add("body", "rotation", y=between(wave(3, 0.25), 0.45, 0.95, fade=0.1))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(8, 0.25, -0.1), 0.45, 0.95, fade=0.1))
    t.write()


def idle(mob):
    """Lying down, head up, watching: slow breathing, the head looks around slowly, the ears turn
    one at a time towards sounds, the tail tip flicks now and then; uneven times, no clock."""
    anim = mob.animation("idle", 9.0, "loop")
    t = Timeline(anim)
    t.at(0, LIE).hold(until=9.0)
    t.add("head", "rotation", y=wave(14, 9.0) + wave(3, 3.0, 0.2), x=wave(1.5, 4.5, 0.1))
    t.add("ear_right", "rotation", y=twitch(1.3, 25, length=1.2) + twitch(6.1, -15, length=0.8), x=twitch(4.4, -10))
    t.add("ear_left", "rotation", y=twitch(2.9, -25, length=1.4) + twitch(7.3, 12, length=0.6))
    t.add("tail", "rotation", y=twitch(2.2, 12) + twitch(5.0, -10) + twitch(7.9, 9))
    t.write()
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0), y=1.006 + wave(0.006, 3.0))   # breathing
