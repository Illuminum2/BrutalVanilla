"""The sabre-toothed tiger (Smilodon fatalis; the main model, the sexes look alike): a heavy cat
built like a bear in front. A few clean boxes; the coat, the pale belly and muzzle, the paws and
the face are painted. Starts from the tiger's script (mob/tiger, PR #124).

Size: card 2.0 x 1.1 x 0.7 blocks (length with the tail x height to the ear tips x width) -> about
32 long, 17.6 high, 11 wide texels. The real animal: about 1.75 m from nose to rump, 1.0 m at the
shoulder; the tiger (1.7-2.2 m, 0.9-1.1 m) is 28 long with its back at 15. Here: nose to rump 28
texels = 1.75 blocks, the withers at 16 = 1.0 block, the hips at 14.

Part list (texels, w x h x l; the mob faces -z):
  body              chest 10x9x12 (y 7..16) and rump 8x6x9 (y 8..14) behind it (note 2: thinner, 12
                    and 10 before): the back drops 2 from the withers to the hips, the rump 2
                    narrower than the deep chest, the
                    belly rising 1 behind it (the hyena's chest-and-rump build)
    head            skull 8x6x6 (y 9..15), 1 into the chest's front, its top 1 below the withers
                    (carried low); muzzle 4x3x2 on its front, 1 above its bottom (the deep snout)
      jaw           2x1x3 under the muzzle's middle, 1 back from its front, its underside flush
                    with the skull's (note 5: not a tongue); the hinge at its top back edge; narrow,
                    so the sabres hang outside it and stay when it opens wide
      sabre_right/left  1x4x1 under the muzzle's outer columns, 1 behind its front, tipped back 15
                    degrees (note 7): upper canines, part of the head, reaching 3 below the chin
      ear_right/left  2x2x1 on the skull's top outer corners, 1 in front of the chest: small and round
    front_leg_right/left  columns 4x8x4 (note 6: 6 deep before), flush with the chest's sides, 1 back from its front
    hind_leg_right/left   lighter columns 3x9x4, flush with the rump's sides and back
    tail            2x2x4 from the rump's top back edge, hanging 40 degrees down: the bob
  14 boxes in 10 groups (tiger 16 in 12, bear 16 in 12, lynx 13 in 9).

Proportion sheet (against the body length 21 = chest 12 + rump 9; the closest mobs: the tiger,
the bear, the lynx; vanilla polar bear and ocelot):
  head 6 + muzzle 2 = 8 long = 0.38 of the body (tiger 8/21, bear 9/24 = 0.38); 8 wide on the
  10-wide chest = 0.8 (tiger 8/10, bear 8/14 = 0.57)
  front legs 7 below the chest, 4x4 = 0.4 of the chest's width (bear 6/14 = 0.43, tiger 4/10);
  hind legs 8 below the rump, 3x4, 3 = 0.38 of the rump's width; chest 9 deep of the 16 at the withers
  withers 16, hips 14, skull top 15, ear tips 17; tail 4 (life: about 0.25 m, a bob)

Signature features: the heavy forequarters (the deep chest on thick forelegs) with the back
sloping to the lower, narrower rump; the two sabres below the chin; the bobbed tail. Coat colour,
belly and face are painted.

Face (front of the head, 8 wide, top row first; E eye, P pupil, M muzzle front, N nose pad,
S sabre, J jaw; the skull is 8 wide, the muzzle 4 wide and 2 out in front):
    . . . . . . . .     y 14   brow
    . E P . . P E .     y 13   eyes 2 wide, 2 apart, over the muzzle's outer columns
    . . N N N N . .     y 12   the muzzle 4 wide, rows y 10..12; nose pad on top
    . . M M M M . .     y 11
    . . M M M M . .     y 10
    . . S J J S . .     y  9   the jaw 2 wide between the sabres, 1 high, 1 back
    . . S . . S . .     y  8
    . . S . . S . .     y  7   the sabre tips, 2 below the chin
    . . S . . S . .     y  6
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Move, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

TAIL_HANG = 40      # degrees; the bob at rest, hanging back and down
SABRE_TILT = -15    # degrees; the sabres at rest, the tips back (note 7)
# The walk (behaviour.md, Gait): lateral sequence, each foot down 68 % of the cycle.
CAT_WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
# The run, a rotary gallop (the tiger's): the hind feet land a tenth apart, then the fore feet in the
# order that goes round; it begins with the left hind foot like the walk. Each foot is down 30 % of the
# stride, longer than the hyena's 28: a heavy cat.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_right": (0.45, 0.3), "fore_left": (0.57, 0.3)}
RUN = 0.26                                 # seconds a gallop stride: with swing 30 a 1.99 block stride, the plan's 7.6 blocks/s (#253)
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
FRONT_LEGS = ("front_leg_right", "front_leg_left")
HIND_LEGS = ("hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 9, 6)                      # the hind legs' pivots (y, z)
FRONT_HIPS = (0, 8, -9)                    # the front legs' pivots
BODY_PIVOT = (0, 11, 0)
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.1}   # passive parts follow


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


def sides(**right):
    """A pose given for the right side, with its mirror on the left."""
    pose = Pose(**right)
    return pose | pose.mirrored()


# Signs (docs/mobs/building.md): +x on the head lifts the nose, on the jaw closes it, on an ear lays it
# back, on a leg swings the foot forward, on the body lifts the front, on the tail lowers it.

# Pounce (the tiger's): gather low, the hind-end wiggle, push off with the hind legs, the forelegs
# reaching to grab, land on the forepaws. Lower and heavier: leap 4 texels high, not 5.
CROUCH = Pose(body=pos(0, -2, 1), head=rot(-6) + pos(0, -1, 0), ear_right=rot(14), ear_left=rot(14),
              tail=rot(8)) | legs(rot(7) + pos(0, 2.2, 0), rot(7) + pos(0, 2.2, 0))
LEAP = Pose(body=rot(18, about=HIND_HIPS), head=rot(-14) + pos(0, 1.5, -0.5),
            ear_right=rot(18), ear_left=rot(18), tail=rot(-20)) | legs(rot(60), rot(-35))
AIR = Pose(body=rot(5, about=BODY_PIVOT), head=rot(-8) + pos(0, 1.2, -0.5), ear_right=rot(18), ear_left=rot(18),
           tail=rot(-25)) | legs(rot(55), rot(-40))
REACH = Pose(body=rot(-8, about=BODY_PIVOT), head=rot(-6), ear_right=rot(15), ear_left=rot(15),
             tail=rot(-15)) | legs(rot(32), rot(-30))
LAND = Pose(body=rot(-8, about=FRONT_HIPS), head=rot(-8), ear_right=rot(10), ear_left=rot(10),
            tail=rot(5)) | legs(rot(8), rot(-12))
LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 4, 2.3, 2.85   # texels, seconds

# Attack: the grapple, then the bite. It rears a little on the hind legs, both forelegs reach out
# and over the prey, pull it down, and the head stabs down and forward with the jaw wide (the hit).
REAR = Pose(body=rot(16, about=HIND_HIPS), head=rot(6) + pos(0, 0.5, 0.3), ear_right=rot(20), ear_left=rot(20),
            tail=rot(-10)) | legs(rot(55))
GRAB = Pose(body=rot(4, about=HIND_HIPS), head=rot(4), jaw=rot(-35), ear_right=rot(24), ear_left=rot(24),
            tail=rot(-5)) | legs(rot(30))
BITE = Pose(body=rot(-3, about=HIND_HIPS), head=rot(-28) + pos(0, -0.8, -0.8), jaw=rot(-20), ear_right=rot(24),
            ear_left=rot(24)) | legs(rot(14) + pos(0, 1.2, 0))   # the forepaws drawn up 1.2: the chest is 0.7 lower

# Warn: crouched a little, head low and forward, ears flat, the jaw open very wide to bare the sabres.
SNARL = Pose(body=pos(0, -1.2, 0.5) + rot(-3), head=rot(-10) + pos(0, -0.6, -0.6), jaw=rot(-60),
             ear_right=rot(32), ear_left=rot(32)) | legs(pos(0, 1.8, 0), pos(0, 1.0, 0))   # stills; the clip plants the feet

# Roar: a breath in, then the call with the head up and forward, the jaw wide, the ears back.
INHALE = Pose(head=rot(4) + pos(0, 0.2, 0.3), body=pos(0, 0, 0.4), ear_right=rot(8), ear_left=rot(8))
ROARING = Pose(head=rot(10) + pos(0, 0.3, -0.8), jaw=rot(-50), body=pos(0, 0, -0.4), ear_right=rot(22),
               ear_left=rot(22))

# Lying on the belly like a sphinx: the body down onto the ground, the forelegs straight forward,
# the hind legs folded forward along the flanks.
# The head held up 4 texels, so the skull (y 2..8 when the body drops) clears the forepaws, which lie
# at y 1..5, 1 further apart than standing (x 2..6); the hind legs 2 out, along the flanks rather than inside the chest.
LYING = Pose(body=pos(0, -7, 0), head=pos(0, 4, 0), tail=rot(-25)) | sides(
    front_leg_right=rot(90) + pos(1, 2, 0), hind_leg_right=rot(90) + pos(2, 2, 0))   # forepaws 1 apart: clear of the sabres
FEEDING = LYING | Pose(head=rot(-15) + pos(0, 5.5, -0.5), ear_right=rot(6), ear_left=rot(6))
# Sleep: from the sphinx it rolls onto its left side, the legs out to the right, the head laid down.
SIDE = Pose(body=pos(0, -4.5, 0) + rot(0, 0, 82), head=rot(-6, 0, -8) + pos(0, 1, 0), tail=rot(-20), ear_right=rot(8),
            ear_left=rot(8), front_leg_right=rot(10, 0, -18), hind_leg_right=rot(-12, 0, -18),
            front_leg_left=rot(10), hind_leg_left=rot(-12))
SLEEPING = SIDE | Pose(head=rot(-8, 0, -10) + pos(0, 1, 0), ear_right=rot(12), ear_left=rot(12))
YAWN = LYING | Pose(head=rot(22) + pos(0, 4, 0), jaw=rot(-60), ear_right=rot(15), ear_left=rot(15))
SIT = Pose(body=rot(25, about=FRONT_HIPS), head=rot(-18), tail=rot(-30)) | legs(rot(-25), rot(60) + pos(0, 1, 1.5))
STRETCH = Pose(body=rot(-12, about=HIND_HIPS), head=rot(10) + pos(0, 2.5, 0), tail=rot(-20))   # head over the forepaws | legs(rot(70), rot(12))

POSES = {"crouch": CROUCH, "leap": LEAP, "air": AIR, "reach": REACH, "land": LAND, "rear": REAR, "grab": GRAB,
         "bite": BITE, "snarl": SNARL, "inhale": INHALE, "roaring": ROARING, "lying": LYING, "feeding": FEEDING,
         "side": SIDE, "sleeping": SLEEPING, "yawn": YAWN, "sit": SIT, "stretch": STRETCH}

# How the model being built differs from the adult the poses are written for (set by build()):
# k, its scale for moves in texels; and the points poses turn about, read from its own model.
FIT = {"k": 1.0, "about": {}, "head_floor": 0.0}   # head_floor: the head's lift while lying (the cub's; 0: as posed)


def K():
    """The scale of moves in texels for the model being built (1 for the adult)."""
    return FIT["k"]


def P(pose):
    """The pose for the model being built: every move in texels at its scale (the head's at the
    adult's: the cub's head is nearly the adult's size, so a lift that clears the paws must not
    shrink; see head_floor), a turn about the adult's hips or body pivot about its own."""
    k = FIT["k"]
    if k == 1.0 and not FIT["about"]:
        return pose
    out = {}
    lying = "body" in pose.parts and pose.parts["body"].position[1] <= -6   # on the belly (not on the side)
    for part, move in pose.parts.items():
        about = FIT["about"].get(move.about, move.about)
        m = 1.0 if part in ("head", "jaw") else k
        position = tuple(c * m for c in move.position)
        if part == "head" and lying and FIT["head_floor"]:   # the cub's big head on its paws: one height
            position = (position[0], FIT["head_floor"], position[2])
        out[part] = Move(move.rotation, position, move.scale, about)
    return Pose(**out)

# The body per form (texels, w x h x l); jaw_back and sabre_back: how far behind the muzzle's front.
ADULT = dict(body_pivot=(0, 11, 0), chest=(10, 9, 12), withers=16, rump=(8, 6, 9), hips=14, skull=(8, 6, 6),
             skull_drop=1, muzzle=(4, 3, 2), jaw=(2, 1, 3), jaw_back=1, sabre=(1, 4, 1), sabre_back=1, broken=None,
             ear=(2, 2, 1), fore=(4, 8, 4), fore_back=1, hind=(3, 9, 4), tail=(2, 2, 4))
# The old animal: the adult's body with the right sabre broken off half way (2 of 4 texels left); its
# grey muzzle and the scars on the shoulders are painted.
OLD = {**ADULT, "broken": (1, 2, 1)}
# The cub of a few months: withers 10 (0.63 of the adult's 16), 13 long (the rump 6, so the legs clear
# one another in the walk); the head nearly the adult's
# size (8x6x5) on an 8-wide body, so it looks round and big; thick legs for its size (3x6x4 in front:
# the big paws), the forelegs 2 back and the head 1 above the withers to clear the big head; short milk sabres 1x2x1 under a
# 2-high muzzle; a 2-long bob. Its spots are painted.
CUB = dict(body_pivot=(0, 7, 0), chest=(8, 5, 7), withers=10, rump=(6, 4, 6), hips=9, skull=(8, 6, 5),
           skull_drop=-1, muzzle=(4, 2, 1), jaw=(2, 1, 2), jaw_back=0, sabre=(1, 2, 1), sabre_back=0, broken=None,
           ear=(2, 2, 1), fore=(3, 6, 4), fore_back=2, hind=(2, 6, 4), tail=(2, 2, 2))
BODY = {None: ADULT, "old": OLD, "young": CUB}
COATS = (None, "spotted", "snow", "winter")   # the card's [coats]: textures painted by texture.paint(coat=...)


def build(form=None):
    """The main model (the adult), or a form: "old" (one sabre broken; grey muzzle and scars painted)
    or "young" (the cub). Every model has the coats as textures."""
    mob = Model("sabre_toothed_tiger")
    d = BODY[form]
    (cw, ch, cl), (rw, rh, rl) = d["chest"], d["rump"]

    body = mob.add(Part("body", pivot=d["body_pivot"]))
    chest = body.add(Box("chest", d["chest"])).at((-cw // 2, d["withers"] - ch, -cl))
    rump = body.add(Box("rump", d["rump"])).at((-rw // 2, d["hips"] - rh, 0))

    head = body.add(Part("head", pivot=(0, d["withers"] - 3, -cl)))   # the neck, at the chest's front face
    skull = head.add(Box("skull", d["skull"])).attach(chest, "front", align=["top"], inset=1,
                                                      offset={"bottom": d["skull_drop"]})
    muzzle = head.add(Box("muzzle", d["muzzle"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    jaw = head.add(Part("jaw"))
    chin = jaw.add(Box("jaw", d["jaw"])).attach(muzzle, "bottom", align=["front"], offset={"back": d["jaw_back"]})   # note 5
    jaw.pivot = chin.point("top", "back")
    sabre = head.add(Part("sabre_right", rotation=(SABRE_TILT, 0, 0)))
    fang = sabre.add(Box("sabre_right", d["sabre"])).attach(muzzle, "bottom", align=["right", "front"],
                                                            offset={"back": d["sabre_back"]})
    sabre.pivot = fang.point("top", "right", "front")   # tipped back about its root's front edge; a part of its own
                                                        # also so the old form can shorten one
    head.add(mirror(sabre))
    if d["broken"]:   # the old animal's right sabre, broken off: the left twin was copied whole above
        top = fang.to[1]
        fang.size = d["broken"]
        fang.from_ = (fang.from_[0], top - fang.size[1], fang.from_[2])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", d["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 2})   # 1 clear of the chest
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", d["fore"])).attach(chest, "bottom", align=["right", "front"], inset=1,
                                                               offset={"back": d["fore_back"]})
    front.pivot = column.point("top") if d["fore"][0] % 2 == 0 else column.point("top", "right")   # whole texels
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", d["hind"])).attach(rump, "bottom", align=["right", "back"], inset=1,
                                                             offset={"front": 1})
    hind.pivot = column.point("top", "right")   # the outer edge: the 3-wide column has no whole middle
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    bob = tail.add(Box("tail", d["tail"])).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = bob.point("front")

    FIT["k"] = (d["withers"] - ch) / (ADULT["withers"] - ADULT["chest"][1])   # the legs' length: 1, or 5/7 for the cub
    FIT["head_floor"] = 4.5 if form == "young" else 0.0   # the paws lie at y 0.4..4.4, the skull 5 above its rest
    FIT["about"] = {HIND_HIPS: (0,) + tuple(hind.pivot[1:]), FRONT_HIPS: (0,) + tuple(front.pivot[1:]),
                    BODY_PIVOT: body.pivot}
    for animate in (walk, run, stalk, breathe, sway, gestures, pounce, attack, warn, roar, eat_ground, sleep):
        animate(mob)
    FIT["k"], FIT["about"], FIT["head_floor"] = 1.0, {}, 0.0

    geo = dict(withers=d["withers"], half=cw // 2, belly=d["withers"] - ch, rump_belly=d["hips"] - rh,
               skull_front=skull.from_[2], skull_bottom=skull.from_[1], tail_pivot=(tail.pivot[1], tail.pivot[2]),
               tail_hang=TAIL_HANG, tail_len=d["tail"][2], muzzle_h=d["muzzle"][1])
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, geo, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, geo, form=form, coat=coat, blink=True))
    return mob


def walk(mob):
    """A slow, heavy cat walk: lateral sequence, the big shoulders rolling and the body sinking onto
    each fore foot, the head low and nodding a little after it, the bob swinging a beat behind."""
    anim = mob.animation("walk", 1.3, "loop")
    result = gait.walk(mob, anim, CAT_WALK, swing=16,
                       body=gait.body_motion(roll=1.8, pitch=0.8, heave=0.35 * K(), surge=0.3 * K(), sway=0.2 * K()))
    curve(anim, "head", "rotation", x=wave(1.5, 0.65, -0.12), y=wave(2.0, 1.3, -0.1), z=wave(-1.0, 1.3, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, 0.65, -0.25), z=side * wave(2, 1.3, -0.3))
    curve(anim, "tail", "rotation", x=wave(3, 0.65, -0.3), y=wave(6, 1.3, -0.3))
    return result


def run(mob):
    """The rush: a rotary gallop, the body flexing once a stride, the head low and level, the ears
    back, the bob lifted out behind."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=30,
                       body=gait.body_motion(pitch=wave(2.0, RUN, 0.05), heave=wave(0.3 * K(), RUN, -0.125)))
    curve(anim, "head", "rotation", x=-6 + wave(-2.0, RUN, 0.0))
    for ear in EARS:
        curve(anim, ear, "rotation", x=20 + wave(3, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-25 + wave(6, RUN, -0.2))
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body lower and nose down, the head low and forward, the
    ears forward, the bob still and low."""
    anim = mob.animation("stalk", 2.0, "loop")
    result = gait.walk(mob, anim, CAT_WALK, swing=11,
                       body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.4 * K()))
    curve(anim, "head", "position", y=-1.5 * K(), z=-0.5 * K())
    curve(anim, "head", "rotation", x=-4 + wave(-0.4, 1.0, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-8)
    curve(anim, "tail", "rotation", x=10, y=wave(4, 1.0) + wave(2, 0.5, 0.2))
    return result


def breathe(mob):
    """Breathing while it stands (the Ambients table's large row): the body widens 0 to 2 % and rises
    a third as much, one breath in 2.5 s."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side, nods and tilts, out of step."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.2, 2.0, 0.3), z=wave(1.2, 8.0, 0.05))


def gestures(mob):
    """Short flicks from rest to rest, played at random: an ear flicks back and out; the bob flicks up
    and to one side."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.8, "once")
    curve(anim, "tail", "rotation", x=twitch(0.05, -18, length=0.6), y=twitch(0.05, 14, length=0.6))


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, K() * LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """The leap that ends a rush: gather low, the hind-end wiggle (the loop section, four wiggles),
    push off, the forelegs reaching to grab, land on the forepaws, settle back to rest."""
    anim = mob.animation("pounce", 3.8, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.45, P(CROUCH), lag=LATE)
    t.hold(until=2.1, lag={})
    t.at(TAKEOFF, P(LEAP), ease="in", lag=LATE)
    t.at(2.55, P(AIR), lag=LATE).at(2.75, P(REACH), lag=LATE)
    t.at(TOUCHDOWN, P(LAND), ease="in", lag=LATE)
    t.at(3.5, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc)
    t.add("body", "rotation", y=between(wave(2.5, 0.3), 0.6, 2.1, fade=0.1))      # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(10, 0.3, -0.15), 0.6, 2.1, fade=0.1))
    return t.write()


def attack(mob):
    """The grapple and the bite: it rears a little, both forelegs reach out over the prey and pull it
    down, the jaw opening wide; the head stabs down and forward (the hit), holds, and lets go."""
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim, planted=HIND_LEGS)
    t.at(0, REST).at(0.25, P(REAR), ease="out", lag={"tail": 0.08})
    t.at(0.45, P(GRAB), ease="in")
    t.at(0.6, P(BITE), ease="in")
    t.hold(until=0.75, lag={})
    t.at(1.4, REST, ease="in_out", lag={"ear_right": 0.05, "ear_left": 0.05, "tail": 0.08})
    return t.write()


def warn(mob):
    """The threat: it sinks a little, the head low and forward, the ears flat, and opens the jaw very
    wide to bare the sabres; a slow snarl, the jaw working and the head jerking a little (the loop
    section, two snarls); it closes the jaw and stands up again."""
    anim = mob.animation("warn", 4.7, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.05, "position": 0.005})   # finer keys: the loop's seam closes
    t.at(0, REST).at(0.6, P(SNARL), ease="out", lag=LATE)
    t.hold(until=3.9, lag={})
    t.at(4.6, REST, ease="in_out", lag=LATE)
    t.add("jaw", "rotation", x=between(wave(6, 1.1, 0.25), 0.6, 3.9, fade=0.2))   # two full snarls in the loop 1.3..3.5
    t.add("head", "rotation", x=between(twitch(1.4, -4, length=0.3) + twitch(2.5, -4, length=0.3), 0.6, 3.9, fade=0.1))
    return t.write()


def roar(mob):
    """A breath in, then the call: the head up and forward, the jaw wide, the ears back, the body
    pushing the call out in two heaves; the jaw closes and it settles."""
    anim = mob.animation("roar", 2.6, "once")
    t = Timeline(anim, planted=LEGS)
    t.at(0, REST).at(0.4, P(INHALE), ease="in_out")
    t.at(0.65, P(ROARING), ease="out")
    t.hold(until=1.75, lag={})
    t.at(2.4, REST, ease="in_out", lag={"ear_right": 0.08, "ear_left": 0.08})
    t.add("head", "rotation", x=between(wave(2, 0.55), 0.7, 1.75, fade=0.1))
    t.add("body", "position", z=between(wave(-0.3 * K(), 0.55, 0.1), 0.7, 1.75, fade=0.1))
    return t.write()


def eat_ground(mob):
    """Lies down over the kill like a sphinx, the forepaws round it; tears at it with tugs up and back,
    the head tilted, the jaw working (the loop section, two rounds); gets up again."""
    anim = mob.animation("eat_ground", 6.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.3, P(FEEDING), ease="in_out", lag=LATE)
    t.hold(until=4.6, lag={})
    t.at(5.8, REST, ease="in_out", lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(wave(7, 1.0, -0.25) + 7, 1.6, 4.6, fade=0.2),
          z=between(wave(10, 2.0), 1.6, 4.6, fade=0.2))
    t.add("jaw", "rotation", x=between(wave(-10, 0.5) - 10, 1.6, 4.6, fade=0.2))
    return t.write()


def sleep(mob):
    """Lies down onto its belly, then rolls onto its left side, the head laid down. Asleep (the loop
    section): slow breathing, one breath in 3 s, an ear twitch. The way out: it rolls back onto its
    belly and yawns wide; gets up front first through the sit, and stretches."""
    anim = mob.animation("sleep", 17.2, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.6, P(LYING), ease="in_out", lag=LATE)
    t.at(2.9, P(SIDE), ease="in_out", lag=LATE)
    t.at(3.5, P(SLEEPING), lag=LATE)
    t.hold(until=10.2, lag={})                                       # asleep
    t.at(11.3, P(LYING), ease="in_out", lag=LATE)                       # rolls back onto its belly
    t.at(11.9, P(YAWN), ease="out", lag={}).hold(until=12.3, lag={})    # the yawn
    t.at(12.8, P(LYING), ease="in_out", lag={})
    t.at(14.0, P(SIT), ease="in_out", lag=LATE)                         # up front first
    t.at(15.1, REST, ease="in_out", lag=LATE)                        # then the hind end
    t.at(15.9, P(STRETCH), ease="in_out", lag=LATE)
    t.hold(until=16.3, lag={})
    t.at(16.95, REST, ease="in_out", lag={})
    t.add("body", "scale", x=between(wave(0.02, 3.0, 0.25), 3.8, 10.4, fade=0.1))   # slow breathing
    t.add("ear_left", "rotation", x=twitch(5.6, 12))
    t.add("tail", "rotation", y=twitch(8.2, 12, length=0.6))
    return t.write()
