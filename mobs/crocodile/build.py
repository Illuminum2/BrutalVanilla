"""The Nile crocodile (the main model).

Size: card 3.6 x 0.75 x 1.0 blocks -> 58 long, 12 high, 16 wide texels (update 1: about 1.2 times
the first model's 48 x 10 x 14, part by part to whole texels).
It stands in the high walk: belly 4 texels off the ground.

Part list (texels, w x h x l):
  body              torso 12x6x20, back 10x1x18 on it, scutes_right/left planes 0x1x18
    head            skull 10x4x8 (6 in front of the torso), snout 8x3x8, nostrils 4x1x2,
                    eye_right/left 2x1x3, upper teeth: two side planes 0x1x8, front plane 8x1
      jaw           jaw_back 10x2x7 (1 inside the torso), jaw_front 6x2x7, lower teeth: two side planes 0x1x7, front plane 6x1
        tongue      plane 2x0x8, resting 4 degrees up
    front_leg_right/left  5x6x5 each
    hind_leg_right/left   5x7x5 each
    tail            8x6x8, crest planes 0x1x8 right and left
      tail_mid      6x5x8, crest plane 0x2x7
        tail_tip    4x4x5, then tail_end 2x3x7, crest plane 0x2x10
  18 boxes and 12 planes. A signature mob: the jaws and the tail take most of them.

Proportion sheet (against the body length 20):
  head 14 long in front of the torso = 0.7; long for a vanilla head, as the wedge is the signature
  skull width 10 = 0.83 of the body's 12
  tail 24 long behind the torso = 1.2: "as long as the body" and a little more
  leg 6 and 7 high, 4 visible below the belly = 0.2: low on the ground
  back top 11 (scutes 12), head top 9 (eyes 10): the head is carried below the back

Signature features: flat wedge head with teeth, two rows of back scutes, long deep tail.

Face (front, 10 wide, top row first; E eye bump, N nostrils, S snout, T teeth, J jaw):
  E E . . . . . . E E   y 9   eye bumps on the skull's outer edges, 6 apart
  # # # N N N N # # #   y 8   skull 10 wide; nostrils 4 wide on the snout's tip
  # S S S S S S S S #   y 7   snout 8 wide, 8 long
  # S S S S S S S S #   y 6
  # S S S S S S S S #   y 5
  # T T T T T T T T #   y 4   upper teeth hang outside the narrower jaw
  # # J J J J J J # #   y 3   jaw 6 wide in front, 10 at the cheeks
"""

import math

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Offsets from rest. +x raises the front of a part and swings a leg's foot forward; -x opens
# the jaw; on a right leg +z spreads the foot outward.
HIPS = (0, 7, 6)      # the hind legs' pivots
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
DROP = 4              # from the high walk down to the belly on the ground
GAIT = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}

GATHER = Pose(body=pos(0, -1, 1.8), head=rot(-3), tail=rot(0, 4),
              front_leg_right=pos(0, 1, 0), front_leg_left=pos(0, 1, 0))
STRIKE = Pose(body=rot(5, about=HIPS) + pos(0, 0, -4), head=rot(12), jaw=rot(-34),
              front_leg_right=rot(18), front_leg_left=rot(14), tail=rot(0, -6), tail_mid=rot(0, -8), tail_tip=rot(0, -10))
SNAP = Pose(body=pos(0, -0.6, -4), head=rot(3), front_leg_right=pos(0, 0.6, 0), front_leg_left=pos(0, 0.6, 0),
            tail=rot(0, 5), tail_mid=rot(0, 8), tail_tip=rot(0, 10))
STEP_BACK = Pose(body=pos(0, 0, -1.8), front_leg_right=rot(6) + pos(0, 1.2, 0), front_leg_left=rot(-4) + pos(0, 1.2, 0))
HISS = Pose(body=rot(5, about=HIPS), head=rot(16), jaw=rot(-30), tail=rot(-4, 5), tail_mid=rot(0, 8), tail_tip=rot(0, 10))
# Flat on the bank: the belly down, the legs spread, the jaws a little open (the lower one on the ground).
# The legs lie on their sides with the upper half in the flank: a leg is 5 texels thick, so only level does it stay
# lower than the back, and pushed in it does not show beyond the back to someone standing on the other side.
_FLAT_RIGHT = Pose(front_leg_right=rot(0, 0, 90) + pos(-2.5, 1.06, 0), hind_leg_right=rot(0, 0, 90) + pos(-3, 0.06, 0))
FLAT = Pose(body=pos(0, -DROP, 0), head=rot(1) + pos(0, 1.05, 0), jaw=rot(-1), tail=rot(0, 2), tail_mid=rot(0, 5),
            tail_tip=rot(0, 8) + pos(0, 1.05, 0)) | _FLAT_RIGHT | _FLAT_RIGHT.mirrored()
# Asleep it lies as in bask, but the jaws are nearly shut (4 degrees apart) and the head lies low.
ASLEEP = FLAT | Pose(head=rot(2) + pos(0, 1.05, 0), jaw=rot(-2))
# Basking with the mouth held open: the upper head lifted 19 degrees, the lower jaw on the ground. The head a
# little narrower: the old form's is as wide as the torso, and its back end lay in the planes of the flanks.
GAPING = FLAT | Pose(head=rot(19) + pos(0, 1.05, 0) + scale(0.95, 1, 1), jaw=rot(-19))
YAWN = FLAT | Pose(head=rot(22) + pos(0, 1.05, 0), jaw=rot(-22))
# Eating: the front sinks, the lower jaw reaches under the food at the ground, the upper one shuts on it.
_LOW = Pose(body=rot(-4, about=HIPS))
REACH = _LOW | Pose(head=rot(13), jaw=rot(-16))
BITE = _LOW | Pose(head=rot(-3), jaw=rot(-1))
TOSS = Pose(body=rot(4, about=HIPS), head=rot(24), jaw=rot(-8))
# Legs back along the body; the hind ones a little out, beside the tail's root (it is a texel wider than their inner side).
SPLAY = {"hind_leg_right": 8, "hind_leg_left": -8}
TUCK, RISE = -85, {"front_leg_right": 0.8, "front_leg_left": 0.8}    # nearly level, the fore legs lifted clear of the belly
TUCKED = Pose(**{leg: rot(TUCK, SPLAY.get(leg, 0), 0) + pos(0, RISE.get(leg, 0), 0) for leg in LEGS}, jaw=rot(-6), tongue=rot(6))   # the tongue up in the closed mouth
POSES = {"gather": GATHER, "strike": STRIKE, "snap": SNAP, "hiss": HISS, "flat": FLAT, "gaping": GAPING,
         "asleep": ASLEEP, "yawn": YAWN, "reach": REACH, "bite": BITE, "toss": TOSS, "tucked": TUCKED}
DASH = {"hind_left": (0.0, 0.3), "fore_right": (0.0, 0.3), "hind_right": (0.5, 0.3), "fore_left": (0.5, 0.3)}
RUN = 0.39    # seconds a dash stride: with swing 25, near the plan's 3.4 blocks/s (#253)
# The loop sections must close within check's 0.2 degree, 0.02 texel and 0.002 of scale.
CLOSE = {"rotation": 0.15, "position": 0.01, "scale": 0.001}


def build(form=None):
    """The main model, or with form="old" the old crocodile: a head 2 texels broader (snout 8 -> 10, skull 10 -> 12)."""
    mob = Model("crocodile")
    w = 1 if form == "old" else 0                     # texels added on each side of the head

    body = mob.add(Part("body", pivot=(0, 7, 0)))
    body.add(Box("torso", (12, 6, 20))).at((-6, 4, -10))
    body.add(Box("back", (10, 1, 18))).at((-5, 10, -9))
    body.add(Box("scutes_right", (0, 1, 18))).at((3, 11, -9))
    body.add(Box("scutes_left", (0, 1, 18))).at((-3, 11, -9))

    head = body.add(Part("head", pivot=(0, 7, -9)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (10 + 2 * w, 4, 8))).at((-5 - w, 5, -16))
    snout = head.add(Box("snout", (8 + 2 * w, 3, 8))).attach(skull, "front", align=["bottom"])
    head.add(Box("nostrils", (4, 1, 2))).attach(snout, "top", align=["front"])
    head.add(Box("eye_right", (2, 1, 3))).attach(skull, "top", align=["right", "front"], offset={"back": 1})
    head.add(Box("eye_left", (2, 1, 3))).attach(skull, "top", align=["left", "front"], offset={"back": 1})
    head.add(Box("upper_teeth_right", (0, 1, 8))).at((4 + w, 4, -24))
    head.add(Box("upper_teeth_left", (0, 1, 8))).at((-4 - w, 4, -24))
    head.add(Box("upper_teeth_front", (8 + 2 * w, 1, 0))).at((-4 - w, 4, -24))

    jaw = head.add(Part("jaw", pivot=(0, 5, -10)))    # the jaw joint, at the back of the skull
    jaw.add(Box("jaw_back", (10 + 2 * w, 2, 7))).at((-5 - w, 3, -16))
    jaw.add(Box("jaw_front", (6 + 2 * w, 2, 7))).at((-3 - w, 3, -23))
    # A thin plane on the jaw, its tip raised a little, hidden while the mouth is shut (notes 2 and 3).
    tongue = jaw.add(Part("tongue", pivot=(0, 5, -10), rotation=(4, 0, 0)))
    tongue.add(Box("tongue", (2, 0, 8))).at((-1, 5, -18))
    # Inside the snout while the mouth is shut, as the real lower teeth sit in the upper jaw.
    jaw.add(Box("lower_teeth_right", (0, 1, 7))).at((3 + w, 5, -23))
    jaw.add(Box("lower_teeth_left", (0, 1, 7))).at((-3 - w, 5, -23))
    jaw.add(Box("lower_teeth_front", (6 + 2 * w, 1, 0))).at((-3 - w, 5, -23))

    # 5 wide and long, 2 texels outside the torso; the hip is in the torso's side, 2 texels behind the
    # leg's front: a whole texel next to its middle.
    for name, height, z, hip in (("front_leg", 6, -9, -7), ("hind_leg", 7, 4, 6)):
        leg = Part(f"{name}_right", pivot=(6, height, hip))
        leg.add(Box(f"{name}_right", (5, height, 5))).at((3, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    # Each tail part starts a texel inside the one before it and sits a little lower.
    tail = body.add(Part("tail", pivot=(0, 7, 10)))
    tail.add(Box("tail", (8, 6, 8))).at((-4, 5, 9))
    tail.add(Box("tail_crest_right", (0, 1, 8))).at((3, 11, 9))
    tail.add(Box("tail_crest_left", (0, 1, 8))).at((-3, 11, 9))
    mid = tail.add(Part("tail_mid", pivot=(0, 6, 17)))
    mid.add(Box("tail_mid", (6, 5, 8))).at((-3, 4, 16))
    mid.add(Box("tail_mid_crest", (0, 2, 7))).at((0, 9, 17))
    tip = mid.add(Part("tail_tip", pivot=(0, 5, 24)))
    tip.add(Box("tail_tip", (4, 4, 5))).at((-2, 3, 23))
    tip.add(Box("tail_end", (2, 3, 7))).at((-1, 4, 27))
    tip.add(Box("tail_tip_crest", (0, 2, 10))).at((0, 7, 24))

    for animate in (walk, breathe, swim, attack, hiss, run, eat_ground, death_roll, bask, sleep):
        animate(mob)

    name = f"crocodile_{form}" if form else "crocodile"
    mob.add_texture(name, texture.paint(mob, old=form == "old"))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, old=form == "old"))
    return mob


def walk(mob):
    """The high walk: hind foot, then the fore foot of the same side; the tail is a late wave."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, GAIT, swing=20, body=gait.body_motion(roll=1.2, yaw=1.5, heave=0.15, sway=0.1))
    curve(anim, "head", "rotation", y=wave(2, 1.2, 0.45), z=wave(1, 1.2, 0.5))
    curve(anim, "tail", "rotation", y=wave(5, 1.2, -0.1))
    curve(anim, "tail_mid", "rotation", y=wave(7, 1.2, -0.25))
    curve(anim, "tail_tip", "rotation", y=wave(9, 1.2, -0.4))
    return result


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the flanks widen
    and settle, one slow breath; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0))           # 0 to 2 % wider


def swim(mob):
    """The tail sweeps as a wave that grows to its tip; the legs lie back against the body. One sweep
    takes 0.8 s, chosen by eye at the plan's 6.2 blocks/s: 0.41 s looked frantic (#253)."""
    length = 0.8
    anim = mob.animation("swim", length, "loop")
    curve(anim, "body", "rotation", y=wave(3, length, 0.5))
    curve(anim, "head", "rotation", x=2, y=wave(3, length, 0))      # steady: against the body's sway
    curve(anim, "tail", "rotation", y=wave(9, length, 0))
    curve(anim, "tail_mid", "rotation", y=wave(16, length, -0.15))
    curve(anim, "tail_tip", "rotation", y=wave(20, length, -0.3))
    for i, leg in enumerate(LEGS):
        curve(anim, leg, "rotation", x=TUCK + wave(3, length, 0.25 * i), y=SPLAY.get(leg, 0))
        if leg in RISE:
            curve(anim, leg, "position", y=RISE[leg])


def attack(mob):
    """A short pull back, a burst forward with the mouth wide, a snap, a step back."""
    anim = mob.animation("attack", 1.6, "once")
    late = {"tail": 0.06, "tail_mid": 0.1, "tail_tip": 0.14}
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.3, GATHER)
    t.at(0.46, STRIKE, ease="out", lag=late)
    t.at(0.58, SNAP, ease="in", lag=late)
    t.hold(until=0.95)
    t.at(1.2, STEP_BACK)
    t.at(1.5, REST, lag={"tail_tip": 0.05})
    return t.write()


def hiss(mob):
    """Front raised on all four feet, mouth wide, one swing of the head and the tail tip with the
    breath in the throat (the loop section), then down again."""
    anim = mob.animation("hiss", 3.35, "once")
    t = Timeline(anim, planted=LEGS, tolerance=CLOSE)
    t.at(0, REST)
    t.at(0.5, HISS, ease="overshoot", amount=0.06, lag={"tail": 0.08, "tail_mid": 0.14, "tail_tip": 0.2})
    t.hold(until=2.8, lag={})
    t.at(3.35, REST)
    # The loop section (the card's [play], 1.0 to 2.6 s) is one swing of the head.
    t.add("jaw", "rotation", x=between(wave(2, 1.6), 0.7, 2.75))
    t.add("head", "rotation", y=between(wave(3, 1.6), 0.7, 2.75))
    t.add("tail_tip", "rotation", y=between(wave(9, 1.6), 0.8, 2.75))
    return t.write()


def run(mob):
    """A short dash in the high walk: diagonal legs together, the tail whipping behind."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, DASH, swing=25, body=gait.body_motion(yaw=2, heave=0.2))
    curve(anim, "head", "rotation", x=3, y=wave(2, RUN, 0.45))
    curve(anim, "head", "position", z=-0.6)   # neck stretched: the jaw clears the reaching forelegs
    curve(anim, "tail", "rotation", y=wave(7, RUN, -0.1))
    curve(anim, "tail_mid", "rotation", y=wave(10, RUN, -0.25))
    curve(anim, "tail_tip", "rotation", y=wave(12, RUN, -0.4))
    return result


def eat_ground(mob):
    """Lowers its front, shuts its jaws on the food at the ground, lifts it and swallows with the head
    tossed back, the jaws working once: one bite and toss are the loop section (0.5 to 2.2 s, from one
    bite to the next), the last toss leads back to rest."""
    anim = mob.animation("eat_ground", 4.2, "once")
    t = Timeline(anim, planted=LEGS, tolerance=CLOSE)
    t.at(0, REST)
    for bite in (0.5, 2.2):
        t.at(bite - 0.18, REACH)
        t.at(bite, BITE, ease="in").hold(until=bite + 0.2)
        t.at(bite + 0.65, TOSS, ease="out").hold(until=bite + 1.25)
        gulp = lambda s, start=bite + 0.65: -5 * (1 - math.cos(2 * math.pi * (s - start) / 0.6))
        t.add("jaw", "rotation", x=between(gulp, bite + 0.65, bite + 1.25, fade=0.1))
    t.at(4.2, REST)
    return t.write()


def death_roll(mob):
    """One turn about its length in the water, the legs tucked back, the tail trailing."""
    anim = mob.animation("death_roll", 1.6, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.4, TUCKED)
    t.at(1.2, TUCKED | Pose(body=rot(0, 0, 360)))
    t.at(1.6, Pose(body=rot(0, 0, 360)))                          # a whole turn: the rest pose again
    t.add("tail", "rotation", y=between(wave(8, 0.8), 0.4, 1.2))
    t.add("tail_mid", "rotation", y=between(wave(12, 0.8, -0.15), 0.4, 1.2))
    t.add("tail_tip", "rotation", y=between(wave(16, 0.8, -0.3), 0.4, 1.2))
    return t.write()


def bask(mob):
    """Down onto the belly, the legs sliding out to the sides; the mouth opens slowly and is held
    open in the sun with one slow breath, the head and tail drifting a little (the loop section); then
    it shuts and the crocodile lifts itself onto its legs (the hurry stretch)."""
    anim = mob.animation("bask", 12.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.6, FLAT)
    t.at(4.0, GAPING).hold(until=9.6)                            # the slow gape: 2.4 s
    t.at(10.8, FLAT)
    t.at(12.6, REST)
    life = (1.6, 9.6)                                            # the loop section 4.4 to 9.4: one breath
    t.add("body", "scale", x=between(0.008 + wave(0.008, 5), *life))
    t.add("head", "rotation", y=between(wave(1, 5), *life))
    t.add("tail", "rotation", y=between(wave(1, 5), *life))
    t.add("tail_mid", "rotation", y=between(wave(2, 5, -0.15), *life))
    t.add("tail_tip", "rotation", y=between(wave(4, 5, -0.3), *life))
    return t.write()


def sleep(mob):
    """Sinks onto its belly, the legs slide out (the way in); asleep flat on the bank with the jaws
    nearly shut, nothing moving but the slow breath (the loop section); a wide yawn, a slow look
    round, then up onto its legs (the hurry stretch)."""
    anim = mob.animation("sleep", 13.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.6, FLAT)
    t.at(2.7, ASLEEP).hold(until=7.6)
    t.at(8.8, YAWN).hold(until=9.4)
    t.at(10.2, FLAT).hold(until=11.2)
    t.at(13.0, REST)
    t.add("body", "scale", x=between(0.012 + wave(0.012, 4.0), 3.0, 7.4))    # the loop 3.2 to 7.2: one breath
    t.add("head", "rotation", y=between(wave(6, 1.0), 10.2, 11.2))           # looks round before it gets up
    return t.write()
