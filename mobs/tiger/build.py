"""The tiger (the main model): a long, low, heavy cat. A few clean boxes; the stripes, the white
cheeks and eye spots, the dark ear backs, the paws and the ringed tail are painted.

Size: card 2.5 x 1.0 x 0.6 blocks (length with the hanging tail x height to the ear tips x width)
-> about 40 long, 16 high, 10 wide texels. The real animal: a male is about 1.7-2.2 m from nose to
rump, 0.9-1.1 m at the shoulder, the tail about 1 m more. Here: nose to rump 28 texels = 1.75
blocks (note 5: shorter, as a tigress; it was 31), the back at 15 = 0.94 blocks.

Part list (texels, w x h x l; the mob faces -z):
  body              chest 10x8x11 (y 7..15) and rump 10x7x10 (y 8..15): one level back line, the
                    belly rising a texel behind the deep chest
    head            skull 8x6x6 (y 8..14), 1 into the chest's front, its top 1 below the back
                    (the head is carried low); muzzle 4x2x2 on its front, 1 above its bottom
      jaw           4x1x2 under the muzzle, the hinge at its top back edge
      ear_right/left  2x2x1 on the skull's top outer back corners: small, round, set wide
                    cheek ruffs 1x4x3 on the skull's sides, standing out from the face
    front_leg_right/left  plain columns 4x8x4, flush with the chest's sides, 1 back from its front
    hind_leg_right/left   plain columns 4x9x4, flush with the rump's sides and back
    tail            2x2x5 from a texel inside the rump, at the back's height, hanging down 60 deg
      tail_mid      2x2x5, 25 deg back up
        tail_tip    2x2x5, 25 more, nearly level above the hocks; each turns about its lower edge
  16 boxes in 12 groups (bear 16 in 12, lynx 13 in 9).

Proportion sheet (against the body length 21; the closest mobs: bear, lynx; vanilla ocelot, panda):
  head 6 + muzzle 2 = 8 long = 0.38 of the body (bear 9/24 = 0.38); 8 wide on the 10-wide body = 0.8
  (bear 8/14), 10 wide across the cheek ruffs
  legs 7 below the chest, 7 below the rump: 0.47 of the 15 to the back (a real tiger's chest is
  about half its shoulder height); front and hind 4x4 = 0.4 of the body's width (bear 6/14 = 0.43)
  back 15, head top 14, ear tips 16; tail 15 long (life: about half the head and body)

Signature features: the round, broad head with the white cheek ruffs standing out; the long, low
body; the long tail hanging in a curve. The stripes are painted.

Face (front of the skull, 8 wide x 6 high, top row first; s stripe, W white spot, E eye, P pupil,
C white cheek, M muzzle front, N nose pad, J jaw; R the ruffs beside the skull):
      . s . s s . s .     y 13   forehead stripes
      . W W . . W W .     y 12   white spots over the eyes
    R c E P . . P E c R   y 11   eyes 2 wide, amber, 2 apart, a cheek column outside each
    R C C N N N N C C R   y 10   the muzzle 4 wide, rows y 9..10, 2 out in front; nose pad on top
    R C C M M M M C C R   y 9
      C C J J J J C C     y 8    the jaw 4 wide under the muzzle
"""

import numpy as np

from brutalvanilla import climb, gait
from brutalvanilla.animate import REST, Move, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


BACK = 15                   # the back line, texels
# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
TIGER_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a rotary gallop (behaviour.md, Gait): the hind feet land a tenth apart, then the fore
# feet in the order that goes round (right after right, left last); it begins with the left hind
# foot like the walk.
GALLOP = {"hind_left": (0.0, 0.22), "hind_right": (0.08, 0.22), "fore_right": (0.42, 0.22), "fore_left": (0.52, 0.22)}
RUN = 0.4                                  # seconds a gallop stride: with swing 38 a 3.38 block stride, the plan's 8.5 blocks/s (#253)
RUN_SWING = 38                             # hip angle each way in the gallop
SWIM = 0.63                                # seconds a paddle cycle: the plan's 1.7 blocks/s (#253)
EARS = ("ear_right", "ear_left")
TAILS = ("tail", "tail_mid", "tail_tip")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
FRONT_LEGS = ("front_leg_right", "front_leg_left")
HIND_LEGS = ("hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 9, 7)                      # the hind legs' pivots
FRONT_HIPS = (0, 8, -8)                    # the front legs' pivots
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.08, "tail_mid": 0.14, "tail_tip": 0.2}   # passive parts follow

TAIL_REST = (60, -25, -25)   # the tail's rest pitch per segment, degrees: down, then bending back in a
                             # smooth curve, the tip nearly level just above the hocks (note 2)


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


# Signs (docs/building.md): +x on the head lifts the nose, on the jaw closes it, on an ear lays it
# back, on a leg swings the foot forward, on the body lifts the front; +y turns the nose to the
# mob's left; +z lifts the right side.

# Pounce: gather low, the hind-end wiggle, push off with the hind legs, the forelegs reaching to grab,
# land on the forepaws. The game moves the mob; the clip lifts it in a low arc.
CROUCH = Pose(body=pos(0, -2, 1), head=rot(-6) + pos(0, -1, 0), ear_right=rot(14), ear_left=rot(14),
              tail=rot(8)) | legs(rot(7) + pos(0, 2.2, 0), rot(7) + pos(0, 2.2, 0))
LEAP = Pose(body=rot(20, about=HIND_HIPS), head=rot(-14) + pos(0, 1.5, -0.5),   # head up: the forelegs pass under it
            ear_right=rot(18), ear_left=rot(18),
            tail=rot(-25)) | legs(rot(60), rot(-35))
AIR = Pose(body=rot(5, about=(0, 11, 0)), head=rot(-8) + pos(0, 1.2, -0.5), ear_right=rot(18), ear_left=rot(18),
           tail=rot(-30)) | legs(rot(55), rot(-40))
REACH = Pose(body=rot(-8, about=(0, 11, 0)), head=rot(-6), ear_right=rot(15), ear_left=rot(15),
             tail=rot(-20)) | legs(rot(32), rot(-30))
LAND = Pose(body=rot(-8, about=FRONT_HIPS), head=rot(-8), ear_right=rot(10), ear_left=rot(10),
            tail=rot(5)) | legs(rot(8), rot(-12))
LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 5, 1.55, 2.1   # texels, seconds: g = 8 h / T^2 = 132, a heavy cat's low leap

# Attack: the right forepaw rises and swipes down and in, then the bite with the jaw wide.
GATHER = Pose(head=rot(8) + pos(0, 1.5, 0.6),   # the head up and back: the raised paw passes under it
               ear_right=rot(20), ear_left=rot(20),
              front_leg_right=rot(50, 0, 6) + pos(0, 1.0, 0))
SWIPE = Pose(head=rot(2), ear_right=rot(22), ear_left=rot(22), front_leg_right=rot(12, 0, -12) + pos(0, 0.6, 0))
BITE = Pose(head=rot(-14) + pos(0, -0.5, -1.0), jaw=rot(-30), ear_right=rot(22), ear_left=rot(22),
            front_leg_right=rot(6, 0, -6) + pos(0, 0.3, 0))

SIT = Pose(body=rot(25, about=FRONT_HIPS), head=rot(-18)) | legs(rot(-25), rot(60) + pos(0, 1, 1.5))


def lay_tail(height, length, pitch=0, yaw=0):
    """The tail down on the ground behind and along it: the root goes down from `height`, the middle half as
    steeply, the tip lies level. `pitch` is the body's."""
    angles = np.radians(np.linspace(0, 80, 161))
    steep = np.degrees(np.interp(max(height, 0), length * (np.sin(angles) + np.sin(angles / 2)), angles))
    return Pose(tail=rot(steep - pitch - TAIL_REST[0], yaw, 0), tail_mid=rot(-steep / 2 - TAIL_REST[1], yaw, 0),
                tail_tip=rot(-steep / 2 - TAIL_REST[2], yaw, 0))


def make_rest_poses(fore, hind, tail, segment, belly, chin):
    """Lying and what is done lying, in the texels of a model: `fore` and `hind` the legs' pivots, `tail` the
    tail's and `segment` its parts' length, `belly` the chest's underside, `chin` how far the head lifts to rest
    on the forepaws. On the belly like a sphinx: the forelegs straight forward, the hind legs folded forward
    along the flanks (half a texel out, so no faces are flush). None for chin: the cub, its big head on
    the ground and the short forelegs folded under the chest."""
    folded = chin is None
    lying = Pose(body=pos(0, -belly, 0), head=pos(0, 1 if folded else chin + 1, 0)) | sides(
        front_leg_right=rot(90) + pos(0.5 if folded else -0.5, 2 - (fore[1] - belly), 3 if folded else 0),
        hind_leg_right=rot(90) + pos(0.5, 2 - (hind[1] - belly), 0)) | lay_tail(tail[1] - belly, segment, yaw=16)
    rest = 1 if folded else chin
    # Feeding, the adult draws its forelegs back under the chest, so its muzzle comes down to the ground between the paws.
    drawn = Pose() if folded else sides(front_leg_right=rot(90) + pos(0.5, 2 - (fore[1] - belly), 4))
    a = np.radians(25)
    sit_height = fore[1] + (tail[1] - fore[1]) * np.cos(a) - (tail[2] - fore[2]) * np.sin(a)
    return {"lying": lying,
            "sleeping": lying | Pose(head=pos(0, rest, 0), ear_right=rot(8), ear_left=rot(8)),
            "feeding": lying | drawn | Pose(head=rot(-14) + pos(0, 1.5 if folded else 0.5, 0), ear_right=rot(6), ear_left=rot(6)),
            "yawn": lying | Pose(head=rot(20) + pos(0, rest + 1.5, 0), jaw=rot(-40), ear_right=rot(15), ear_left=rot(15)),
            "sit": lay_tail(sit_height, segment, pitch=25)}


STRETCH = Pose(body=rot(-12, about=HIND_HIPS), head=rot(10), tail=rot(-25)) | legs(rot(70), rot(12))

# Rub: leaning into a trunk on its left, the cheek and neck pressed to it, the head turned in.
LEAN = Pose(body=rot(0, 0, 4), head=rot(-4, 12, 10) + pos(0, 0, -0.8), ear_right=rot(10), ear_left=rot(16))

# Roar: a breath in with the head up a little, then the call with the head forward and down, the
# jaw wide and the ears flat.
INHALE = Pose(head=rot(6) + pos(0, 0.2, 0.3), body=pos(0, 0, 0.4), ear_right=rot(8), ear_left=rot(8))
ROARING = Pose(head=rot(-6) + pos(0, -0.3, -0.8), jaw=rot(-38), body=pos(0, 0, -0.4),
               ear_right=rot(26), ear_left=rot(26))

# Scratch: up on the hind legs against a trunk in front, the forepaws high on the bark.
UP = Pose(body=rot(55, about=HIND_HIPS), head=rot(-28) + pos(0, 0.5, 0.6), tail=rot(-90), tail_mid=rot(25), tail_tip=rot(30),
          ear_right=rot(6), ear_left=rot(6)) | legs(rot(35), rot(-55))

POSES = {"crouch": CROUCH, "leap": LEAP, "air": AIR, "reach": REACH, "land": LAND, "gather": GATHER,
         "swipe": SWIPE, "bite": BITE, "sit": SIT, "stretch": STRETCH, "lean": LEAN,
         "inhale": INHALE, "roaring": ROARING, "up": UP,
         **make_rest_poses((0, 8, -8), (0, 9, 7), (0, 13, 9), 5, 7, 3)}


# The body per form (texels). The adult's numbers are the main model's; the old tiger has the adult's
# body; the cub (a few months old) is about
# 0.7 of the adult's height and 0.6 of its length, with the adult's head width on a narrower body, legs
# as thick as the adult's (the big paws) but short, a short tail and no cheek ruffs.
ADULT = dict(back=15, body_pivot=11, width=10, chest=(8, 11), rump=(7, 10), skull=(8, 6, 6), skull_drop=1,
             muzzle=(4, 2, 2), jaw=(4, 1, 2), ruff=(1, 4, 3), ear=(2, 2, 1), fore=(4, 8, 4), hind=(4, 9, 4),
             tail=5, chin=3, fore_back=1)
CUB = dict(back=10, body_pivot=7, width=8, chest=(5, 7), rump=(5, 6), skull=(8, 6, 5), skull_drop=0,
           muzzle=(4, 2, 1), jaw=(4, 1, 1), ruff=None, ear=(2, 2, 1), fore=(4, 6, 4), hind=(4, 6, 4),
           tail=3, chin=None, fore_back=2)   # forelegs 1 further back: clear of the big head
BODY = {None: ADULT, "old": ADULT, "young": CUB}
COATS = (None, "pale", "snow")   # the card's [coats]: textures painted by texture.paint(coat=...)

# How the model being built differs from the adult the poses are written for (set by build()):
# k, its scale for moves in texels (the cub's legs and body are about 0.7 of the adult's); and the
# points poses turn about, read from its own model.
FIT = {"k": 1.0, "about": {}, "head_lift": 0.0}   # head_lift: texels more where a pose lifts the head (the cub's)


def K():
    """The scale of moves in texels for the model being built (1 for the adult)."""
    return FIT["k"]


def P(pose):
    """The pose for the model being built: every move in texels at its scale (the head's at the
    adult's), a turn about the adult's hips or body pivot about its own."""
    k = FIT["k"]
    if k == 1.0:
        return pose
    out = {}
    for part, move in pose.parts.items():
        about = FIT["about"].get(move.about, move.about)
        # the cub's head is the adult's size: its moves keep the adult's texels, so it clears the paws
        m = 1.0 if part in ("head", "jaw") else k
        position = tuple(c * m for c in move.position)
        if part == "head" and move.position[1] > 0:   # a lifted head: the cub's big head higher still
            position = (position[0], position[1] + FIT["head_lift"], position[2])
        out[part] = Move(move.rotation, position, move.scale, about)
    return Pose(**out)


def build(form=None):
    """The main model (the adult male), or a form: "old" (the adult's body; a faded
    coat, scars) or "young" (the cub: a big head, short legs, a short tail, no ruffs). Every
    model has the coats as textures, the snow coat's longer ruff in coat_snow_ruff."""
    mob = Model("tiger")
    d = BODY[form]
    back, half = d["back"], d["width"] // 2
    (chest_h, chest_l), (rump_h, rump_l) = d["chest"], d["rump"]

    body = mob.add(Part("body", pivot=(0, d["body_pivot"], 0)))
    chest = body.add(Box("chest", (d["width"], chest_h, chest_l))).at((-half, back - chest_h, -chest_l))   # note 5: shorter
    rump = body.add(Box("rump", (d["width"], rump_h, rump_l))).at((-half, back - rump_h, 0))

    head = body.add(Part("head", pivot=(0, d["body_pivot"], -chest_l)))   # the neck, at the chest's front face
    skull = head.add(Box("skull", d["skull"])).attach(chest, "front", align=["top"], inset=1, offset={"bottom": d["skull_drop"]})
    muzzle = head.add(Box("muzzle", d["muzzle"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    jaw = head.add(Part("jaw"))
    chin = jaw.add(Box("jaw", d["jaw"])).attach(muzzle, "bottom", align=["front"])
    jaw.pivot = chin.point("top", "back")
    if d["ruff"]:
        head.add(Box("ruff_right", d["ruff"])).attach(skull, "right", align=["bottom", "back"], offset={"front": 1})
        head.add(Box("ruff_left", d["ruff"])).attach(skull, "left", align=["bottom", "back"], offset={"front": 1})
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", d["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))
    # The snow coat's longer fur: a fringe hanging from the back of the jaw line (shown with that coat only).
    snow = head.add(Part("coat_snow_ruff"))
    fringe = snow.add(Box("coat_snow_ruff", (skull.size[0], 2, 0))).attach(skull, "bottom", align=["back"], offset={"front": 4 if form == "young" else 2})   # 1 in front of the chest; the cub's out of its legs' reach
    snow.pivot = fringe.point("top")

    front = Part("front_leg_right")
    fore_box = front.add(Box("front_leg_right", d["fore"])).attach(chest, "bottom", align=["right", "front"], inset=1,
                                                               offset={"back": d["fore_back"]})
    front.pivot = fore_box.point("top")
    hind = Part("hind_leg_right")
    hind_box = hind.add(Box("hind_leg_right", d["hind"])).attach(rump, "bottom", align=["right", "back"], inset=1,
                                                             offset={"front": 1})
    hind.pivot = hind_box.point("top")
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    # The tail: three segments in a chain, each laid out straight back and bent at rest by its part's pitch.
    # The root begins a texel inside the rump at the back's height and turns about its bottom edge there, so it
    # neither lifts off nor comes through the back; the others turn about their bottom edges too.
    segment = d["tail"]
    tail = body.add(Part("tail", rotation=(TAIL_REST[0], 0, 0)))
    base = tail.add(Box("tail", (2, 2, segment))).attach(rump, "back", align=["top"], inset=1)
    tail.pivot = base.point("bottom", "front")
    mid = tail.add(Part("tail_mid", rotation=(TAIL_REST[1], 0, 0)))
    middle = mid.add(Box("tail_mid", (2, 2, segment))).attach(base, "back", align=["top"])
    mid.pivot = middle.point("bottom", "front")
    tip = mid.add(Part("tail_tip", rotation=(TAIL_REST[2], 0, 0)))
    tip.pivot = tip.add(Box("tail_tip", (2, 2, segment))).attach(middle, "back", align=["top"]).point("bottom", "front")

    k = 1.0 if form != "young" else (back - chest_h) / (ADULT["back"] - ADULT["chest"][0])   # chest height: 5/7
    FIT["k"] = k
    FIT["head_lift"] = 1.0 if form == "young" else 0.0
    FIT["about"] = {HIND_HIPS: (0,) + tuple(hind.pivot[1:]), FRONT_HIPS: (0,) + tuple(front.pivot[1:]),
                    (0, 11, 0): body.pivot}
    for animate in (walk, run, stalk, swim, breathe, sway, gestures, pounce, attack, rub, roar, scratch):
        animate(mob)
    rest = make_rest_poses(front.pivot, hind.pivot, tail.pivot, segment, back - chest_h, d["chin"])
    for animate in (eat_ground, sleep):
        animate(mob, rest)
    FIT["k"], FIT["about"], FIT["head_lift"] = 1.0, {}, 0.0
    climb.write_clips(mob, ease=0.8, haste=1.4)     # the plan's speeds

    geo = dict(back=back, half=half, belly=back - chest_h, rump_belly=back - rump_h, skull_front=skull.from_[2],
               skull_bottom=skull.from_[1], fore_front=fore_box.from_[2], hind_front=hind_box.from_[2],
               tail_pivot=(tail.pivot[1], tail.pivot[2]),
               tail_steps=(segment,) * 3)
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, geo, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, geo, form=form, coat=coat, blink=True))
    return mob


def tail_follow(anim, length, x=(0, 0, 0), y=(0, 0, 0), period=None, phase=0.0):
    """The tail's three segments swinging after one another: each a little later than the one before
    (a wave running down the tail), amplitudes per segment in degrees."""
    period = period or length
    for i, part in enumerate(TAILS):
        curve(anim, part, "rotation", x=wave(x[i], period, phase - 0.08 * i), y=wave(y[i], period, phase - 0.1 * i))


def walk(mob):
    """A slow, heavy cat walk: lateral sequence, the shoulders rolling and the body sinking onto each
    fore foot, the head low and nodding a little after it, the tail swinging slowly a beat behind the
    hips, the curve running down it."""
    anim = mob.animation("walk", 1.2, "loop")
    result = gait.walk(mob, anim, TIGER_WALK, swing=18,
                       body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3 * K(), surge=0.3 * K(), sway=0.2 * K()))
    curve(anim, "head", "rotation", x=wave(1.5, 0.6, -0.12), y=wave(2.5, 1.2, -0.1), z=wave(-1.0, 1.2, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, 1.2, -0.25), z=side * wave(2, 1.2, -0.3))
    tail_follow(anim, 1.2, x=(2, 3, 4), y=(6, 8, 10), phase=-0.2)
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
    """The rush: a rotary gallop, the head low and held steady against the body's one rock a stride, the ears back,
    the tail out behind for balance."""
    anim = mob.animation("run", RUN, "loop")
    rock, jolt = wave(2, RUN, 0.05), landing_jolt(mob, GALLOP, RUN_SWING, RUN)
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=rock, heave=lambda s: (-0.6 + wave(0.4, RUN, 0.85)(s)) * K() - jolt(s)))
    curve(anim, "head", "rotation", x=lambda s: -6 - 1.3 * rock(s))
    for ear in EARS:
        curve(anim, ear, "rotation", x=20)
    curve(anim, "tail", "rotation", x=-40 + wave(4, RUN, -0.2))      # lifted out behind
    curve(anim, "tail_mid", "rotation", x=15 + wave(4, RUN, -0.3))   # nearly straight
    curve(anim, "tail_tip", "rotation", x=15 + wave(4, RUN, -0.4))
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body a little lower and nose down, the head low and
    forward, the ears forward, the tail low and still but for its tip."""
    anim = mob.animation("stalk", 2.0, "loop")
    result = gait.walk(mob, anim, TIGER_WALK, swing=12,
                       body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.3 * K()))
    curve(anim, "head", "position", y=-1.5 * K(), z=-0.5 * K())
    curve(anim, "head", "rotation", x=-4)
    for ear in EARS:
        curve(anim, ear, "rotation", x=-8)
    curve(anim, "tail", "rotation", x=12)
    curve(anim, "tail_tip", "rotation", y=wave(8, 2.0))   # only the tip moves
    return result


def swim(mob):
    """Paddling: the fore legs reach and pull in turn, the hind legs kick half a beat later, smaller;
    the body level and a little low, the head up out of the water, the tail trailing straight back."""
    length = SWIM   # the plan's 1.7 blocks/s (#253)
    anim = mob.animation("swim", length, "loop")
    curve(anim, "front_leg_right", "rotation", x=15 + wave(35, length, 0.0))
    curve(anim, "front_leg_left", "rotation", x=15 + wave(35, length, 0.5))
    curve(anim, "hind_leg_right", "rotation", x=-25 + wave(25, length, 0.25))
    curve(anim, "hind_leg_left", "rotation", x=-25 + wave(25, length, 0.75))
    curve(anim, "body", "rotation", x=3, z=wave(1.5, length, 0.1))      # the front a little higher
    curve(anim, "body", "position", y=wave(0.3 * K(), length, 0.1))
    curve(anim, "head", "rotation", x=10 + wave(1.5, length, -0.05))   # nose up out of the water
    if FIT["head_lift"]:
        curve(anim, "head", "position", y=FIT["head_lift"])                 # the cub's big head clear of the paws
    curve(anim, "tail", "rotation", x=-50, y=wave(6, length, -0.2))
    curve(anim, "tail_mid", "rotation", x=25, y=wave(8, length, -0.3))
    curve(anim, "tail_tip", "rotation", x=25, y=wave(10, length, -0.4))
    for ear in EARS:
        curve(anim, ear, "rotation", x=10)


def breathe(mob):
    """Breathing while it stands (the Ambients table's large row): the body widens 0 to 2 % and rises
    a third as much, one breath in 2.5 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 2.5, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side, nods and tilts, out of step."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.3), y=wave(5, 8.0), z=wave(1.2, 8.0, 0.05))


def gestures(mob):
    """Short flicks from rest to rest, played by the game at random on top of what the mob does: an
    ear flicks back and out; the tail's tip flicks to one side and back, the middle a little with it."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.0, "once")
    curve(anim, "tail_mid", "rotation", y=twitch(0.05, 10, length=0.6))
    curve(anim, "tail_tip", "rotation", y=twitch(0.1, 28, length=0.7))


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, K() * LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """The leap that ends a rush: gather low, one wiggle of the hind end (the loop section), push off, the forelegs
    reaching to grab, land on the forepaws, settle back to rest."""
    anim = mob.animation("pounce", 3.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.45, P(CROUCH), lag=LATE)
    t.hold(until=1.35, lag={})
    t.at(TAKEOFF, P(LEAP), ease="in", lag=LATE)
    t.at(1.8, P(AIR), lag=LATE).at(2.0, P(REACH), lag=LATE)
    t.at(TOUCHDOWN, P(LAND), ease="in", lag=LATE)
    t.at(2.75, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc)
    t.add("body", "rotation", y=between(lambda s: 2.5 * np.sin(2 * np.pi * (s - 0.65) / 0.6), 0.65, 1.25))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(lambda s: 6 * np.sin(2 * np.pi * (s - 0.65) / 0.6), 0.65, 1.25))
    return t.write()


def attack(mob):
    """A forepaw swipe, then the bite: the right paw rises, swipes down and in, the head draws back and
    bites forward and down with the jaw wide (the hit), holds the grip a moment and lets go."""
    anim = mob.animation("attack", 1.3, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.18, P(GATHER), ease="out")
    t.at(0.34, P(SWIPE), ease="in")
    t.at(0.5, P(BITE), ease="in")
    t.hold(until=0.62, lag={})
    t.at(1.2, REST, ease="in_out", lag={"ear_right": 0.05, "ear_left": 0.05})
    return t.write()


def eat_ground(mob, rest):
    """Lies down over the kill like a sphinx, the forepaws at it, and tears: one tug up and back, the head tilted to
    shear with the side teeth, the jaw working (the loop section); gets up again."""
    anim = mob.animation("eat_ground", 4.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.2, rest["feeding"], ease="in_out", lag=LATE)
    t.hold(until=2.6, lag={})
    t.at(3.7, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", x=between(lambda s: 4 * (1 - np.cos(2 * np.pi * (s - 1.5))), 1.5, 2.5),
          z=between(lambda s: 6 * np.sin(2 * np.pi * (s - 1.5)), 1.5, 2.5))
    t.add("jaw", "rotation", x=between(lambda s: -8 * (1 - np.cos(2 * np.pi * (s - 1.5))), 1.5, 2.5))
    return t.write()


def sleep(mob, rest):
    """Lies down like a cat (the way in): a look at the spot, the hind end sits, the front slides down until it
    lies on its belly, the chin sinks onto the forepaws. Asleep (the loop section): one slow breath. The way out:
    lifts the head and yawns, gets up front first through the sit (the card's hurry stretch), and stretches,
    forelegs out and rump high."""
    anim = mob.animation("sleep", 13.4, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, Pose(head=rot(-12)))
    t.at(1.5, P(SIT) | rest["sit"], ease="in_out", lag=LATE)              # the hind end down
    t.at(2.6, rest["lying"], ease="in", lag=LATE)                         # the front slides down
    t.at(3.5, rest["sleeping"], lag=LATE)                                 # the chin onto the paws
    t.hold(until=7.0, lag={})                                             # asleep
    t.at(7.6, rest["lying"], ease="out", lag={})                          # the head comes up
    t.at(8.1, rest["yawn"], ease="out", lag={}).hold(until=8.5, lag={})   # the yawn
    t.at(9.0, rest["lying"], ease="in_out", lag={})
    t.at(10.0, P(SIT) | rest["sit"], ease="in_out", lag=LATE)             # up front first
    t.at(10.85, REST, ease="in_out", lag=LATE).hold(until=11.1, lag={})    # then the hind end
    t.at(11.9, P(STRETCH), ease="in_out", lag=LATE).hold(until=12.4, lag={})
    t.at(13.2, REST, ease="in_out", lag={})
    t.add("body", "scale", x=between(lambda s: 0.0125 * (1 - np.cos(2 * np.pi * (s - 3.8) / 3.0)), 3.8, 6.8))
    return t.write()


def rub(mob):
    """Marking a trunk on its left: it leans in and presses the cheek and neck to the bark, then slides
    along it, forward and back, the head rolling against it (the loop section, one stroke); straightens
    up again. The feet stay where they stand."""
    anim = mob.animation("rub", 3.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.8, P(LEAN), ease="in_out", lag=LATE)
    t.hold(until=2.6, lag={})
    t.at(3.3, REST, ease="in_out", lag=LATE)
    stroke = lambda s: np.sin(2 * np.pi * (s - 1.0) / 1.6)
    t.add("body", "position", z=between(lambda s: 1.6 * K() * stroke(s), 1.0, 2.6))
    t.add("head", "rotation", z=between(lambda s: 5 * stroke(s), 1.0, 2.6), y=between(lambda s: -4 * stroke(s), 1.0, 2.6))
    return t.write()


def roar(mob):
    """A breath in, the head up a little, then the call: the head forward and down, the jaw wide, the
    ears flat, the body pushing the call out in one long heave; the jaw closes and it settles."""
    anim = mob.animation("roar", 2.6, "once")
    t = Timeline(anim, planted=LEGS)
    t.at(0, REST).at(0.4, P(INHALE), ease="in_out")
    t.at(0.65, P(ROARING), ease="out")
    t.hold(until=1.75, lag={})
    t.at(2.4, REST, ease="in_out", lag={"ear_right": 0.08, "ear_left": 0.08})
    t.add("body", "position", z=between(lambda s: -0.25 * K() * (1 - np.cos(2 * np.pi * (s - 0.7) / 1.05)), 0.7, 1.75))
    return t.write()


def scratch(mob):
    """Marking a trunk in front: it rises on its hind legs, the forepaws high on the bark, rakes the
    claws down it, one paw after the other (the loop section, one rake each), and drops back."""
    anim = mob.animation("scratch", 3.5, "once")
    t = Timeline(anim, planted=HIND_LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.0, P(UP), ease="in_out", lag=LATE)
    t.hold(until=2.3, lag={})
    t.at(3.2, REST, ease="in", lag=LATE)                              # drops back onto the forepaws
    rake = lambda amount: between(lambda s: amount * np.sin(2 * np.pi * (s - 1.2)), 1.2, 2.2)
    t.add("front_leg_right", "rotation", x=rake(14))
    t.add("front_leg_left", "rotation", x=rake(-14))
    t.add("head", "rotation", x=rake(2))
    t.add("tail_tip", "rotation", y=rake(8))
    return t.write()
