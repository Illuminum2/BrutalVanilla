"""The lion (the main model: the adult male), its forms (the lioness, the old male, the cub; their
measures in MALE, FEMALE, OLD, YOUNG below) and the pale coat (the white lion).

Size: card 2 x 1.2 x 0.7 blocks -> about 32 long, 19 high, 11 wide texels. A real male lion is
about 1.7-2.5 m head and body (tail not counted), 1.2 m at the shoulder; the bear (2 m real) is 33
long here, so the lion stays near 32. Measured: 12 wide (the mane), 20 to the mane top (21 to the
ear tips), 33 long without the tail.

Part list (texels, w x h x l):
  body              chest 10x9x12 (y 9..18), rump 10x8x11 (y 10..18: the belly tucked up 1 at the
                    loins); chest_mane 12x10x7 over the shoulders and down the chest (y 9..19): the
                    mane steps down onto the back
    head            skull 8x7x6 (y 12..19), muzzle 6x3x3 (the broad nose), carried low at the shoulder line
      jaw           the lower jaw, a plane 4x3 under the muzzle (note 9: a plane, not a box); opens
                    for roar, bite and yawn, the inside of the mouth dark
      beard         a hair plane 6x4 hanging under the chin, 1 behind the face (male and old only)
      mane          12x12x5 round the back of the skull: the face sticks out 3 + the muzzle 3; it hangs
                    1 below the chest as a throat beard (y 8..20)
      ear_right/left  2x2x1 round ears on the skull's top corners, in front of the mane
    front_leg_right/left  plain columns 4x10x4, flush with the body's sides
    hind_leg_right/left   plain columns 4x11x4 (1 into the tucked rump)
    tail            2x2x8 from a texel inside the rump, at the back's height, hanging down 62 deg
      tail_tip      2x2x6, 20 deg back up, turning about its lower edge; the dark tuft 2x3x4 at its end,
                    as wide as the tail and 1 fuller below (note 4: the 4x4x3 tuft looked bulky)
  16 boxes.

Proportion sheet (against the body length 23 = chest 12 + rump 11; the closest mobs: bear, lynx):
  head 9 long (skull 6 + muzzle 3) = 0.39 of the body (bear 0.38, lynx 0.58); skull 8 wide on the 10-wide body
  legs 10 below the body = 0.43 of its length (bear 0.40, lynx 0.5); 4x4 = 0.4 of the body width
    (bear 6/14 = 0.43, lynx 3/8 = 0.38)
  back 18; the mane 2 above it at the shoulders; head top 19, ears 21

Signature features: the mane round head, neck and chest; the long, level, low body on straight
legs; the tail with its dark tuft. Spots, the pale belly and the black ear backs are painted.

Face (front of the skull, 8 wide x 7 high, top row first; E eye, M muzzle, J jaw below it):
  . . . . . . . .   y 18
  . E . . . . E .   y 17   eyes at x -3 and +2 (columns 1 and 6), 4 apart
  . . . . . . . .   y 16   (the muzzle's top row in front: the nose bridge)
  . M M M M M M .   y 15   muzzle 6 wide, centred, rows y 13..15, 3 long
  . M M M M M M .   y 14
  . M M M M M M .   y 13
  . . . . . . . .   y 12   the skull's bottom row; the jaw 4 wide below it, y 11..12, in front of the skull
"""

import numpy as np

from brutalvanilla import climb, gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form, as names (texels, w x h x l). belly: the chest's underside; front: the chest's
# front face; pivot: the body's; head: the head's pivot; skull_y: the skull's underside; mane: the
# mane box and its underside and front (y, z), or None; neck: the neck box in the part "mane" where
# there is no mane, half inside the chest (it keeps the rig's parts and the animations the same for every form); k: the
# form's leg length against the male's, which scales the poses' positions.
MALE = dict(chest=(10, 9, 12), rump=(10, 8, 11), belly=9, front=-12, pivot=(0, 14, 0), head=(0, 16, -12),
            fore=(4, 10, 4), hind=(4, 11, 4), skull=(8, 7, 6), skull_y=12, muzzle=(6, 3, 3), jaw=(4, 0, 3),
            mane=((12, 12, 5), 8, -16), chest_mane=((12, 10, 7), 9, -13), neck=None, ear=((2, 2, 1), 2),
            tail=(2, 2, 8), tip=(2, 2, 6), tuft=(2, 3, 4), droop=62, bend=-20, k=1.0,
            run_swing=35,
            beard=(6, 4))
# The lioness: no mane, a body a texel lower (back 17 against 18), a smaller head (6 wide against 8)
# on a neck of its own; legs and tail as the male's, so her poses are his.
FEMALE = {**MALE, **dict(chest=(10, 8, 12), rump=(10, 7, 11), head=(0, 15, -12), skull=(6, 7, 6), skull_y=11, muzzle=(4, 3, 3),
                         mane=None, chest_mane=None, neck=((8, 6, 5), 10, -14), beard=None)}
# The old male: a fuller mane, a texel higher (to 21 against 20).
OLD = {**MALE, **dict(mane=((12, 13, 5), 8, -16), chest_mane=((12, 10, 7), 9, -13))}
# The cub of a few months: the back 12 high (0.67 of the male's 18), the body 14 long (against 23),
# 6 wide; a large head for it (skull 6x6x5 on a body 6 high), legs 7 and 8 long (0.7 of the male's,
# the poses' positions scale by that), round ears, a short tail with only a dark tip; no mane.
YOUNG = dict(chest=(6, 6, 7), rump=(6, 5, 7), belly=6, front=-7, pivot=(0, 9, 0), head=(0, 10, -7),
             fore=(2, 7, 2), hind=(2, 8, 2), skull=(6, 6, 5), skull_y=8, muzzle=(4, 2, 2), jaw=(2, 0, 2),
             mane=None, chest_mane=None, neck=((4, 4, 4), 7, -9), ear=((2, 2, 1), 1),
             tail=(2, 2, 4), tip=(2, 2, 3), tuft=(2, 2, 2), droop=55, bend=-20, k=0.7, run_swing=30, beard=None)
BODY = {None: MALE, "female": FEMALE, "old": OLD, "young": YOUNG}
TUFT_OVERLAP = 2  # texels of the tail tip inside the fuller tuft
COATS = (None, "pale")   # the card's [coats]: textures painted by texture.paint(coat=...)


def build(form=None):
    """The main model (the adult male) or a form: "female" (the lioness: no mane, lighter), "old" (a
    dark, fuller mane, scars) or "young" (the cub: small, a large head, faint spots). Every model has
    the pale coat (the white lion) as textures."""
    g = BODY[form]
    G.clear()
    G.update(g)
    P.clear()
    P.update(make_poses(g))
    mob = Model("lion")
    chest_w, chest_h, chest_l = g["chest"]
    belly, front = g["belly"], g["front"]

    body = mob.add(Part("body", pivot=g["pivot"]))
    chest = body.add(Box("chest", g["chest"])).at((-chest_w // 2, belly, front))
    rump = body.add(Box("rump", g["rump"])).attach(chest, "back", align=["top"])
    if g["chest_mane"]:
        size, y, z = g["chest_mane"]
        body.add(Box("chest_mane", size)).at((-size[0] // 2, y, z))

    head = body.add(Part("head", pivot=g["head"]))   # the neck, at the chest's front face
    skull_w, _, skull_l = g["skull"]
    skull = head.add(Box("skull", g["skull"])).at((-skull_w // 2, g["skull_y"], front - 1 - skull_l))
    muzzle = head.add(Box("muzzle", g["muzzle"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    jaw = head.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", g["jaw"])).attach(muzzle, "bottom", align=["front"])
    jaw.pivot = jaw_box.point("top", "back")

    if g["beard"]:   # the beard tuft: a hair plane hanging under the chin, behind the jaw (the contributor's request)
        head.add(Box("beard", (g["beard"][0], g["beard"][1], 0))).attach(skull, "bottom", align=["front"],
                                                                         offset={"back": 1})

    mane = head.add(Part("mane"))
    size, y, z = g["mane"] or g["neck"]
    mane_box = mane.add(Box("mane" if g["mane"] else "neck", size)).at((-size[0] // 2, y, z))
    mane.pivot = mane_box.point("top", "back")

    ear_size, ear_back = g["ear"]
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", ear_size)).attach(skull, "top", align=["right", "front"],
                                                         offset={"back": ear_back})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    fore = Part("front_leg_right")
    column = fore.add(Box("front_leg_right", g["fore"])).attach(chest, "bottom", align=["right", "front"],
                                                               inset=1, offset={"back": 1})
    fore.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", g["hind"])).attach(rump, "bottom", align=["right", "back"],
                                                              inset=1, offset={"front": 1})
    hind.pivot = column.point("top")
    for leg in (fore, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(g["droop"], 0, 0)))
    # The root begins a texel inside the rump at the back's height and turns about its bottom edge there, so it
    # neither lifts off nor comes through the back; the tip turns about its bottom edge too, the outside of the bend.
    root = tail.add(Box("tail", g["tail"])).attach(rump, "back", align=["top"], inset=1)
    tail.pivot = root.point("bottom", "front")
    tip = tail.add(Part("tail_tip", rotation=(g["bend"], 0, 0)))
    tip_box = tip.add(Box("tail_tip", g["tip"])).attach(root, "back", align=["top"])
    tip.pivot = tip_box.point("bottom", "front")
    tip.add(Box("tuft", g["tuft"])).attach(tip_box, "back", align=["top"],   # note 4
                                           inset=TUFT_OVERLAP if g["tuft"][1] > g["tip"][1] else 0)

    for animate in (walk, run, stalk, breathe, sway, gestures, roar, attack, pounce, eat_ground, sleep):
        animate(mob)
    climb.write_clips(mob, ease=0.8, haste=1.4)     # the plan's speeds

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, form=form, coat=coat, blink=True))
    return mob


# ---------------------------------------------------------------------------------------------------
# Animations (behaviour.md). +x rotation tips a part's top backwards: on a leg hanging below its pivot
# it swings the foot forward; on the body, the head and the jaw it lifts the front (negative: nose
# down, jaw open).

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
LION_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a rotary gallop: the hind feet one after the other, then the fore feet the other way
# round (right, then left), each down 30 %; it begins with the left hind foot like the walk.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.08, 0.3), "fore_right": (0.42, 0.3), "fore_left": (0.52, 0.3)}
WALK_T, RUN_T = 1.2, 0.33   # seconds per cycle; the run's with a 2.77 block stride, the plan's 8.5 blocks/s (#253)
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_LEGS = ("hind_leg_right", "hind_leg_left")
# Passive parts arrive a little after the rest: ears, mane, the tail and later its tip.
LATE = {"ear_right": 0.05, "ear_left": 0.05, "mane": 0.06, "tail": 0.1, "tail_tip": 0.18}
G, P = {}, {}   # the form being built and its poses (build() sets them)


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


def make_poses(g):
    """The poses for a form: rotations as the male's, positions scaled by the form's leg length k,
    turned about the form's own hips."""
    k = g["k"]
    back = g["front"] + g["chest"][2] + g["rump"][2]                                 # the rump's back face
    hind_hips = (0, g["belly"] + 2, back - 1 - g["hind"][2] // 2)                     # the hind legs' pivots
    front_hips = (0, g["belly"] + 1, g["front"] + 1 + g["fore"][2] // 2)              # the front legs' pivots
    middle = g["pivot"]
    belly = g["belly"]
    tail_root = (0, belly + g["chest"][1] - 2, back - 1)                              # the tail's pivot

    def lay_tail(height, pitch=0, yaw=0):
        """The tail down on the ground behind and along it: the root goes down from `height`, the tip half as
        steeply. `pitch` is the body's."""
        angles = np.radians(np.linspace(0, 80, 161))
        reach = g["tail"][2] * np.sin(angles) + (g["tip"][2] + 1) * np.sin(angles / 2)
        steep = np.degrees(np.interp(max(height, 0), reach, angles))
        return Pose(tail=rot(steep - pitch - g["droop"], yaw, 0), tail_tip=rot(-steep / 2 - g["bend"], yaw, 0))

    poses = {}
    # Roar: the head lowered and pushed forward, the ears back a little, the belly drawn in.
    poses["roaring"] = Pose(head=rot(-12) + pos(0, -0.6 * k, -0.8 * k), jaw=rot(-14), mane=rot(-3), ear_right=rot(12),
                            ear_left=rot(12), body=pos(0, -0.3 * k, 0))
    # Attack: up on the hind legs, forepaws raised and reaching, the mouth open; then down hard, paws and bite.
    poses["rear_up"] = Pose(body=rot(26, about=hind_hips), head=rot(-8),   # head up a little: the paws pass under the beard
                            jaw=rot(-22), mane=rot(4), ear_right=rot(20),
                            ear_left=rot(20), tail=rot(-30)) | legs(front=rot(55))
    poses["strike"] = Pose(body=rot(-4, about=hind_hips), head=rot(-22) + pos(0, -0.5 * k, -1 * k), jaw=rot(-26),
                           ear_right=rot(22), ear_left=rot(22), tail=rot(-15)) | legs(front=rot(22))
    poses["bite"] = Pose(body=rot(-4, about=hind_hips), head=rot(-26) + pos(0, -0.8 * k, -1.2 * k), jaw=rot(-2),
                         ear_right=rot(22), ear_left=rot(22), tail=rot(-15)) | legs(front=rot(18))
    # Pounce (the lynx's, scaled to legs 10 long instead of 7): gather low, the legs drawn up into the
    # body as bent knees; push off; fly with the forelegs reaching; land on the forepaws.
    poses["crouch"] = Pose(body=pos(0, -2.2 * k, 1 * k), head=rot(4) + pos(0, -1.2 * k, 0), ear_right=rot(-10),
                           ear_left=rot(-10), tail=rot(0)) | legs(rot(6.5) + pos(0, 2.4 * k, 0), rot(6.5) + pos(0, 2.4 * k, 0))
    poses["leap"] = Pose(body=rot(16, about=hind_hips), head=rot(-12), ear_right=rot(15), ear_left=rot(15),
                         tail=rot(-38), tail_tip=rot(8)) | legs(rot(55), rot(-30))
    poses["air"] = Pose(body=rot(4, about=middle), head=rot(-8), ear_right=rot(15), ear_left=rot(15),
                        tail=rot(-42), tail_tip=rot(8)) | legs(rot(50), rot(-35))
    poses["reach"] = Pose(body=rot(-8, about=middle), head=rot(4), jaw=rot(-14), ear_right=rot(12), ear_left=rot(12),
                          tail=rot(-32), tail_tip=rot(5)) | legs(rot(32), rot(-28))
    poses["land"] = Pose(body=rot(-7, about=front_hips), head=rot(-8), jaw=rot(-10), ear_right=rot(8), ear_left=rot(8),
                         tail=rot(-5)) | legs(rot(8), rot(-12))
    # Eating: crouched over the kill, the front low (the more the body tilts, the less the
    # mane folds against the chest), the head down at it. The mane swings forward
    # against the head tilt and the head reaches further out (note 6), so the lower edge of the mane
    # and the skull stay clear of the chest and the forelegs.
    poses["feeding"] = Pose(body=pos(0, -2 * k, 0) + rot(-9, about=hind_hips), head=rot(-28) + pos(0, -0.2 * k, 0 if g["mane"] else -2 * k),
                            mane=rot(26 if g["mane"] else 0) + pos(0, 0, 0.4 if g["mane"] else 0), ear_right=rot(6), ear_left=rot(6), tail=rot(-5)) | legs(pos(0, 2 * k, 0), pos(0, 2 * k, 0))
    # Sleep, lying like a cat: sitting on the way, then on the belly like a sphinx, the forelegs straight forward
    # (behind the beard), the hind legs folded forward along the flanks (half a texel out, so no faces are flush),
    # the tail down on the ground behind; the chin sinks onto the forepaws.
    fore_flat, hind_flat = g["fore"][2] // 2 - 1, g["hind"][2] // 2 - (hind_hips[1] - belly)
    chin = max(0, g["fore"][2] - (g["skull_y"] - belly))
    poses["look_down"] = Pose(head=rot(-14))
    a = np.radians(25)
    sit_height = front_hips[1] + (tail_root[1] - front_hips[1]) * np.cos(a) - (tail_root[2] - front_hips[2]) * np.sin(a)
    poses["sit"] = Pose(body=rot(25, about=front_hips), head=rot(-18)) | lay_tail(sit_height, pitch=25) | legs(
        rot(-25), rot(60) + pos(0, 1 * k, 1.5 * k))
    paws = Pose(front_leg_right=rot(90) + pos(-0.5, fore_flat, 2 if g["beard"] else 0),
                hind_leg_right=rot(90) + pos(0.5, hind_flat, 0))
    poses["lying"] = Pose(body=pos(0, -belly, 0), head=pos(0, chin + 1, 0)) | paws | paws.mirrored() | lay_tail(
        tail_root[1] - belly, yaw=20)
    poses["sleeping"] = poses["lying"] | Pose(head=pos(0, chin, 0), ear_right=rot(8), ear_left=rot(8))
    poses["yawn"] = poses["lying"] | Pose(head=rot(20) + pos(0, chin + 1.5, 0), jaw=rot(-30), ear_right=rot(14),
                                          ear_left=rot(14))
    poses["stretch"] = Pose(body=rot(-14, about=hind_hips), head=rot(16), ear_right=rot(14), ear_left=rot(14),
                            tail=rot(-35)) | legs(rot(70), rot(12))
    return poses


LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 6, 1.55, 2.05   # texels (the male's), seconds


def _warn(name, result):
    """Print the gait tool's warnings while building (none is expected)."""
    for line in result.lines():
        if "warning" in line:
            print(f"{name}: {line}")


def walk(mob):
    """Slow lateral-sequence cat walk with weight: the shoulders roll and the body sinks onto each
    fore foot; the head stays low and level, turning softly with the shoulders a little late; the
    mane bounces after the head, the tail sways and its tip follows later."""
    anim = mob.animation("walk", WALK_T, "loop")
    result = gait.walk(mob, anim, LION_WALK, swing=18,
                       body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3, sway=0.2))
    half = WALK_T / 2
    curve(anim, "head", "rotation", x=wave(-0.8, half, -0.05), y=wave(3, WALK_T, -0.1),
          z=wave(-1, WALK_T, -0.05))
    curve(anim, "mane", "rotation", x=wave(2, WALK_T, -0.2))
    curve(anim, "tail", "rotation", z=wave(6, WALK_T, -0.25))
    curve(anim, "tail_tip", "rotation", y=wave(8, WALK_T, -0.4))
    _warn("walk", result)
    return result


def landing_jolt(mob, footfalls, swing, cycle):
    """How far stiff legs push the body up and down at each landing, over a cycle: taken off the heave, the
    body rides on one smooth bound and the legs give way instead."""
    legs = {role: gait.leg(mob, name) for role, name in gait.roles(mob).items()}
    longest = max(footfalls, key=lambda role: legs[role].length)
    stride = gait.stride_from_swing(legs[longest], footfalls[longest][1], swing)
    phase = np.linspace(0, 1, 201)
    height = np.mean([gait.cycle(legs[role], *footfalls[role], stride, 1.0, phase)[1] for role in footfalls], axis=0)
    return lambda s: np.interp(np.asarray(s) / cycle % 1, phase, height)


def run(mob):
    """The rotary gallop: head low and forward and held steady against the body's one rock a stride, ears back,
    the tail streaming out behind."""
    anim = mob.animation("run", RUN_T, "loop")
    rock, jolt = wave(1.2, RUN_T, 0.05), landing_jolt(mob, GALLOP, G["run_swing"], RUN_T)
    result = gait.walk(mob, anim, GALLOP, swing=G["run_swing"],
                       body=gait.body_motion(pitch=rock, heave=lambda s: (-0.4 + wave(0.25, RUN_T, 0.85)(s)) * G["k"] - jolt(s)))
    curve(anim, "head", "rotation", x=lambda s: -6 - 1.3 * rock(s))
    for ear in EARS:
        curve(anim, ear, "rotation", x=18)
    curve(anim, "tail", "rotation", x=-42 + wave(4, RUN_T, -0.2))
    curve(anim, "tail_tip", "rotation", x=10 + wave(4, RUN_T, -0.35))
    _warn("run", result)
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body lower and nose down, the head below the shoulders
    and forward, the tail low, only its tip moving, the ears forward."""
    anim = mob.animation("stalk", 2.0, "loop")
    result = gait.walk(mob, anim, LION_WALK, swing=12,
                       body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3))
    _warn("stalk", result)
    curve(anim, "head", "position", y=-1.5 * G["k"])   # down only: forward would open a gap at the chest mane
    curve(anim, "head", "rotation", x=-3)
    curve(anim, "tail_tip", "rotation", y=wave(10, 2.0, -0.3))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)


def breathe(mob):
    """Breathing (the Ambients table's large row): the body widens 0 to 2 % and rises a third as much,
    one breath in 2.5 s; the mane rocks a little with it."""
    anim = mob.animation("breathe", 2.5, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))
    curve(anim, "mane", "rotation", x=wave(0.8, 2.5, -0.1))


def sway(mob):
    """Standing at ease: the heavy head drifts a little to each side and nods, the mane after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.3), y=wave(5, 8.0), z=wave(1, 8.0, 0.05))
    curve(anim, "mane", "rotation", x=wave(1, 8.0, 0.2), z=wave(1, 8.0, -0.05))


def gestures(mob):
    """Short flicks from rest to rest, played at random: a round ear flicks back and out; the tail
    swishes once to one side and back, the tufted tip after it."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.0, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 16, length=0.7))
    curve(anim, "tail_tip", "rotation", y=twitch(0.15, 20, length=0.7))


def roar(mob):
    """The roar: the head goes low and forward, the belly drawn in (the way in); then one long roaring
    grunt, the jaw opening wide, the belly pumping and the head pushing with it (the loop section); the
    jaw closes and the head comes back up (the way out)."""
    anim = mob.animation("roar", 2.3, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.42, P["roaring"], lag={"mane": 0.06, "ear_right": 0.05, "ear_left": 0.05})   # all there by 0.48
    t.hold(until=1.7, lag={})
    t.at(2.2, REST, ease="in_out", lag={"mane": 0.06, "ear_right": 0.05, "ear_left": 0.05})
    grunt = lambda amount: between(lambda s: amount * (1 - np.cos(2 * np.pi * (s - 0.5) / 1.2)), 0.5, 1.7)
    t.add("jaw", "rotation", x=grunt(-12))
    t.add("head", "rotation", x=grunt(-2))
    t.add("body", "scale", x=grunt(-0.015))
    t.add("mane", "rotation", x=grunt(-1.5))
    return t.write()


def attack(mob):
    """The hit at the end of a rush: up on the hind legs with the forepaws raised and the mouth
    open, then down hard, both forepaws striking and the bite closing (the hit), back to its feet."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, planted=HIND_LEGS, ground=True, loose=("tail", "tail_tip"),
                 tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.3, P["rear_up"], ease="out", lag={"mane": 0.04, "tail": 0.06, "tail_tip": 0.1})
    t.at(0.48, P["strike"], ease="in", lag={})                         # speeds up into the strike
    t.at(0.56, P["bite"], ease="out", lag={})
    t.hold(until=0.68, lag={})
    t.at(1.15, REST, ease="in_out", lag={"mane": 0.04, "ear_right": 0.04, "ear_left": 0.04})
    return t.write()


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * G["k"] * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """The end of a stalk: gather low, one wiggle of the hind end (the loop section), push off, fly with
    the forelegs reaching, land on the forepaws, settle back to rest."""
    anim = mob.animation("pounce", 2.9, "once")
    t = Timeline(anim, ground=True, loose=("tail", "tail_tip"), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.45, P["crouch"], lag=LATE)
    t.hold(until=1.35, lag={})
    t.at(TAKEOFF, P["leap"], ease="in", lag={"tail": 0.05, "tail_tip": 0.08})   # the push: fast out of the crouch
    t.at(1.75, P["air"], lag={}).at(1.93, P["reach"], lag={})
    t.at(TOUCHDOWN, P["land"], ease="in", lag={})                              # comes down onto the forepaws
    t.at(2.65, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc)
    wiggle = lambda amount: between(lambda s: amount * np.sin(2 * np.pi * (s - 0.65) / 0.6), 0.65, 1.25)
    t.add("body", "rotation", y=wiggle(2.5))
    t.add("tail", "rotation", z=wiggle(6))
    return t.write()


def eat_ground(mob):
    """Crouched over the kill: the head down at it, one tearing tug up and back with a twist, the jaw
    working (the loop section), then up again."""
    anim = mob.animation("eat_ground", 2.9, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.7, P["feeding"], lag=LATE)
    t.hold(until=2.0, lag={})
    t.at(2.7, REST, lag=LATE)
    turn = lambda s: 2 * np.pi * (s - 0.9)
    # A small tug (note 7: the head shook too much; was 6 up and down, 4 sideways, 8 tilted).
    t.add("head", "rotation", x=between(lambda s: 2.5 * (1 - np.cos(turn(s))), 0.9, 1.9),
          y=between(lambda s: 1.5 * np.sin(turn(s)), 0.9, 1.9), z=between(lambda s: 3 * np.sin(turn(s)), 0.9, 1.9))
    t.add("jaw", "rotation", x=between(lambda s: -5 * (1 - np.cos(turn(s))), 0.9, 1.9))
    return t.write()


def sleep(mob):
    """Lies down like a cat (the way in): a look at the spot, the hind end sits, the front slides down until it
    lies on its belly, the chin sinks onto the forepaws. Asleep (the loop section): one slow breath. The way out:
    lifts the head and yawns, gets up front first through the sit (the card's hurry stretch), and stretches,
    forelegs out and rump high."""
    anim = mob.animation("sleep", 13.4, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, P["look_down"])
    t.at(1.5, P["sit"], ease="in_out", lag=LATE)              # the hind end down
    t.at(2.6, P["lying"], ease="in", lag=LATE)                         # the front slides down
    t.at(3.5, P["sleeping"], lag=LATE)                                 # the chin onto the paws
    t.hold(until=7.0, lag={})                                             # asleep
    t.at(7.6, P["lying"], ease="out", lag={})                          # the head comes up
    t.at(8.1, P["yawn"], ease="out", lag={}).hold(until=8.5, lag={})   # the yawn
    t.at(9.0, P["lying"], ease="in_out", lag={})
    t.at(10.0, P["sit"], ease="in_out", lag=LATE)             # up front first
    t.at(10.85, REST, ease="in_out", lag=LATE).hold(until=11.1, lag={})    # then the hind end
    t.at(11.9, P["stretch"], ease="in_out", lag=LATE).hold(until=12.4, lag={})
    t.at(13.2, REST, ease="in_out", lag={})
    t.add("body", "scale", x=between(lambda s: 0.0125 * (1 - np.cos(2 * np.pi * (s - 3.8) / 3.0)), 3.8, 6.8))
    return t.write()


POSES = make_poses(MALE)   # the main model's, for preview and measure
