"""Cattle: the vanilla cow reworked. The main model is the cow (with udder); the forms male (the
bull) and young (the calf) are BODY's MALE and YOUNG below, with their own boxes and the same
animations, posed from each model's own pivots (poses(), fit()). The coats are textures
(texture.py); the Highland coat's forelock and long horns are coat_highland_* parts (highland()).

Size: card 2.0 x 1.4 x 0.7 blocks -> about 32 long, 22 high, 11 wide texels. Against the bison
(real 3.0 m head and body, 1.88 m at the withers; model 42 x 29, so 0.87 and 0.96 of life),
a cow of about 2.4 m and 1.40 m at the withers comes to 33 x 21: kept at 32 x 22, the vanilla
cow's height; then a texel lower on shorter legs (note 7): 34 x 21 x 12 to the back, the horn
tips 23. 12 wide, as vanilla's body, so the legs and the head turn about whole texels.

Part list (texels, w x h x l):
  body              barrel 12x11x22 (y 10..21), the udder 4x2x5 under its back half
                    (the hip bones are painted: a hips box was removed, note 3)
    neck            6x7x6 (y 13..20), its back half inside the barrel's front; shows 3 texels, reaches down to graze;
                    the dewlap 2x3x6 under it, its back 3 under the barrel (the brisket)
    head            skull 8x7x5 (y 14..21, raised 2 against the body, note 7), muzzle 6x4x3 on the skull's front, bottom flush;
                    horn 2x1x1 out of each top corner, horn_tip 1x2x1 up from its end (boxes of the head)
      ear_right/left  3x2x1 each, out of the skull's sides below the horns
    front_leg_right/left  4x6x4, flush with the barrel's sides, one texel in from its front
      front_shin_right/left  4x6x4 below the knee (y 5), a texel up into the leg (#346)
    hind_leg_right/left   4x5x4, flush with the sides, one texel in from its back
      hind_shin_right/left   4x7x4 below the hock (y 6), a texel up into the leg (#346)
    tail            2x12x1 from the barrel's top back edge down to the hocks; the switch 2x3x2 at its end
  The udder and the dewlap are parts of their own: lying, the ground presses them up (#346).
  22 boxes (vanilla cow 10, bison 23, musk ox 18).

Proportion sheet (against the barrel's length 22):
  head 8 long (skull 5 + muzzle 3) = 0.36; vanilla cow 6/18 = 0.33, bison 0.37
  head 8 wide / barrel 12 = 0.67 (vanilla 8/12); head 7 high / barrel 11 = 0.64 (vanilla 8/10)
  leg 10 under the barrel = 0.45 of its length; vanilla 12/18 = 0.67, bison 0.35: a cow stands
    on longer legs than a bison; real cow: chest about half the withers height, so 10 of 21
  back 21 above the ground, skull top 21: the head level with the back line (note 7)
  legs 4x4 as vanilla's (bison 6x6 fore, musk ox 4x4)

Signature features: the long, level box of a back on four straight legs; the large blunt
head with a broad muzzle; short horns curving up and the ears out sideways below them;
the udder.

Face (front of the head, 8 wide, top row first; E eye on the skull's front corner, H horn
beside it, M muzzle, N nostril):
  H . . . . . . . . H   y 20   horns stick out sideways at y 20..21, tips up to y 23
    . . . . . . . .     y 19   forehead (curls painted)
    E . . . . . . E     y 18   eyes at x -4 and +3 (columns 0 and 7), on the skull's front corners
    . M M M M M M .     y 17   muzzle 6 wide, centred, y 14..18, 3 long
    . M N M M N M .     y 16   nostrils at x -2 and +1
    . M M M M M M .     y 15
    . M M M M M M .     y 14
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# Gaits (behaviour.md, Gait), each beginning with the left hind foot.
WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.42   # seconds a gallop stride: with swing 34, near the plan's 6.9 blocks/s (#253)

# Poses (offsets from rest). On the head +x lifts the nose; on a hanging part (legs, tail) +x swings
# the lower end forward; +y turns the nose to the mob's left. The neck is a filler half inside the
# barrel: it tips about half as far as the head, so no gap opens behind the head when it goes down.
# Every pose is made for one model (poses() below): its pivots, and its legs' length against the
# cow's (k), so the same animations fit the bull and the calf.
LEG = 11                                             # the cow's legs, texels
NECK_PIVOT, HEAD_PIVOT, HIND_HIPS = (0, 16, -8), (0, 17, -13), (0, 11, 8)   # the cow's, at rest


def on_neck(neck_angle, head_angle, neck_shift=(0, 0, 0), neck=NECK_PIVOT, head=HEAD_PIVOT, yaw=False):
    """Neck and head moves for a pose that turns the neck by `neck_angle` (pitch, or yaw with
    yaw=True; moved by `neck_shift`) and the head by `head_angle` in all: the head's pivot goes
    where the turned neck carries it, so the skull stays on the neck's front end."""
    a = np.radians(neck_angle)
    dy, dz = head[1] - neck[1], head[2] - neck[2]
    if yaw:   # about y: the neck's front end swings to the side
        x, y, z = dz * np.sin(a), dy, dz * np.cos(a)   # +y: the front swings to the left (-x)
        turn = lambda angle: rot(0, angle, 0)
    else:     # about x, nose down for a negative angle
        x, y, z = 0.0, dy * np.cos(a) - dz * np.sin(a), dy * np.sin(a) + dz * np.cos(a)
        turn = lambda angle: rot(angle)
    shift = tuple(float(c) for c in neck_shift)
    move = tuple(round(float(c), 2) for c in (x + shift[0], y - dy + shift[1], z - dz + shift[2]))
    return dict(neck=turn(neck_angle) + pos(*shift), head=turn(head_angle) + pos(*move))


ASIDE = 0.15     # texels a bent leg and shin move out, so their sides do not flicker in the barrel's and each other's


def turned(point, about, angle):
    """Where a pitch of `angle` about `about` takes a point of the body: (y, z)."""
    a, dy, dz = np.radians(angle), point[0] - about[0], point[1] - about[1]
    return about[0] + dy * np.cos(a) - dz * np.sin(a), about[1] + dy * np.sin(a) + dz * np.cos(a)


def two_bones(hip, foot, upper, lower, bend):
    """The pitches in the world of a leg of two boxes from `hip` to the sole's middle `foot` (y, z);
    the joint between them bends forward (bend 1: a knee) or back (-1: a hock)."""
    dy, dz = hip[0] - foot[0], hip[1] - foot[1]
    reach = min(np.hypot(dy, dz), upper + lower - 1e-6)
    at_hip = np.degrees(np.arccos(np.clip((upper ** 2 + reach ** 2 - lower ** 2) / (2 * upper * reach), -1, 1)))
    leg = np.degrees(np.arctan2(dz, dy)) + bend * at_hip
    joint = hip[0] - upper * np.cos(np.radians(leg)), hip[1] - upper * np.sin(np.radians(leg))
    return leg, np.degrees(np.arctan2(joint[1] - foot[1], joint[0] - foot[0]))


def poses(m=None):
    """The poses for a model with the measures `m` (fit() reads them; the cow's if left out). Lying
    down and getting up (#346) are worked out from the model's own heights: each leg's two boxes
    are set from where its knee, hock or hoof is on the ground, so every form's do.
    On a leg and a shin +x swings the lower end forward."""
    m = {**MEASURES, **(m or {})}
    neck, head, k = m["neck"], m["head"], m["k"]
    fore, hind, half, chest = m["fore"], m["hind"], m["half"], m["belly"]
    fore_upper, hind_upper = fore[0] - m["knee"], hind[0] - m["hock"]
    grazing = Pose(**on_neck(-45 - m["reach"], -72 - m["reach"], (0, -3 * k, -3 * k), neck, head),
                   ear_right=rot(0, 0, -10), ear_left=rot(0, 0, 10))
    look_down = Pose(head=rot(-12) + pos(0, -1 * k, 0))

    def legs(name, hip, tip, drop, at, leg, shin, out=0.0):
        """Both legs of a pair with the leg and the shin at these pitches in the world, the hip at
        `at` (y, z), under a body tipped by `tip` about the hind hips and `drop` lower."""
        y, z = turned(hip, hind, tip)
        y, z = turned((at[0] - (y - drop), at[1] - z), (0, 0), -tip)       # the shift in the body's frame
        right = Pose(**{f"{name}_leg_right": rot(round(leg - tip, 2)) + pos(max(out, ASIDE), round(y, 2), round(z, 2)),
                        f"{name}_shin_right": rot(round(shin - leg, 2)) + pos(ASIDE, 0, 0)})
        return right | right.mirrored()

    def standing(name, tip, drop, foot, ahead=0.0, up=0.0, out=0.0):
        """Both legs of a pair bent so the soles stay on the ground, their middle at z `foot`; the
        hips moved `ahead` and `up` against the body."""
        hip, upper, lower, bend = ((fore, fore_upper, m["knee"], 1) if name == "front" else
                                   (hind, hind_upper, m["hock"], -1))
        y, z = turned(hip, hind, tip)
        at, sole = (y - drop + up, z - ahead), 0.0
        if np.hypot(at[0], at[1] - foot) > upper + lower - 0.01:     # straight, on the whole sole
            leg = np.degrees(np.arctan2(at[1] - foot, at[0]))
            return legs(name, hip, tip, drop, at, leg, leg, out)
        for _ in range(20):                    # a tilted sole stands on its edge, its middle higher
            leg, shin = two_bones(at, (sole, foot), upper, lower, bend)
            sole = half * np.sin(np.radians(abs(shin)))
        return legs(name, hip, tip, drop, at, leg, shin, out)

    def on_knees(tip, drop, leg, knee_z, out=0.0):
        """Both forelegs on their knees, the shins back along the ground, the forearms at `leg`."""
        a = np.radians(leg)
        at = half + fore_upper * np.cos(a), knee_z + fore_upper * np.sin(a)
        return legs("front", fore, tip, drop, at, leg, -90, out)

    def tipped(tip, drop):
        return Pose(body=rot(tip, about=(0, *hind)) + pos(0, -drop, 0))

    # Down front end first: the knees bend over the standing hooves, then the body tips forward
    # about the hind hips onto the knees, the hind end still up.
    span = hind[1] - fore[1]
    first = -float(np.degrees(np.arcsin(1.5 * k / span)))
    knees_bend = look_down | tipped(first, 0) | standing("front", first, 0, fore[1]) | standing("hind", first, 0, hind[1])
    lean = 40                                                        # the forearms' slope on the knees
    down = fore[0] - half - fore_upper * np.cos(np.radians(lean))    # the front end, down on its knees
    tip = -float(np.degrees(np.arcsin(down / span)))
    knee_z = turned(fore, hind, tip)[1] - fore_upper * np.sin(np.radians(lean))
    kneel = (tipped(tip, 0) | on_knees(tip, 0, lean, knee_z) | standing("hind", tip, 0, hind[1])
             | Pose(head=rot(16), tail=rot(tip / 2)))
    # The hocks bend and the hind end sinks, the hind hooves stepping forward under the belly, the
    # hips carried forward so the hocks do not swing out behind the rump: on the way (share 0.4 of
    # it), then bent.
    def sinking(share):
        lower, over, out, step = chest * 0.45 * share, tip * (1 - 0.4 * share), share / 2, share ** 0.5
        return (tipped(over, lower)
                | on_knees(over, lower, lean + 12 * share, knee_z + (m["front"] - knee_z) / 2 * share, m["fore_out"] * out)
                | standing("hind", over, lower, hind[1] - 4 * k * step, 2 * k * step, 1.5 * k * share, m["hind_out"] * out)
                | Pose(head=rot(16 - 6 * share), tail=rot(tip / 2 * (1 - share) - 15 * share, 0, 25 * share),
                       udder=pos(0, m["udder"] * out, 0)))
    sink, hocks = sinking(0.4), sinking(1)
    # Lying, the belly on the ground: the knees under the chest's front, the shins folded back
    # beneath it; the hind legs fold beside the belly, the hock under the rump and the shin
    # forward along the ground. The udder and the dewlap are pressed up, the tail lies aside.
    thigh = np.radians(-50)
    hip = half + hind_upper * np.cos(thigh), m["rump"] - half + hind_upper * np.sin(thigh)
    lying = (tipped(0, chest) | on_knees(0, chest, 60, m["front"] + 2.5 * k, m["fore_out"])
             | legs("hind", hind, 0, chest, hip, -50, 90, m["hind_out"])
             | Pose(head=rot(4), tail=rot(*m["tail_aside"]), udder=pos(0, m["udder"], 0), dewlap=pos(0, m["dewlap"], 0)))
    # Asleep: neck and head turn to the left, the chin on the ground beside the left shoulder; the
    # neck stretched a little, so it clears the folded left foreleg.
    asleep = on_neck(20, 60, (0, 0, -2 * k), neck, head, yaw=True)
    sleeping = lying | Pose(neck=asleep["neck"], head=rot(-10, 0, 0) + asleep["head"] + pos(0, m["chin"], -2.2 * k),
                            ear_right=rot(0, 0, -15), ear_left=rot(0, 0, 15))
    # Getting up, the hind end already up: the right foreleg steps forward onto its hoof, the left
    # comes off its knee after it.
    half_up = tip * 0.45
    step = standing("front", half_up, 0, fore[1] - 3 * k)
    push = standing("front", half_up, 0, fore[1] + 3 * k)
    front_up = (tipped(half_up, 0) | standing("hind", half_up, 0, hind[1]) | Pose(head=rot(6))
                | Pose(**{n: v for n, v in step.parts.items() if n.endswith("_right")})
                | Pose(**{n: v for n, v in push.parts.items() if n.endswith("_left")}))
    return dict(grazing=grazing, look_down=look_down, knees_bend=knees_bend, kneel=kneel, sink=sink, hocks=hocks,
                lying=lying, sleeping=sleeping, front_up=front_up)


# What poses() reads off a model, here the cow's: pivots (y, z for the legs), the legs' length
# against the cow's, half a leg's thickness, the joints' heights, the belly, the barrel's ends; how
# far the udder and dewlap hang below the belly; degrees more the neck tips to graze; how far the
# folded legs lie out from under the body; the tail's place lying and how
# far the head comes down to rest its chin on the ground.
MEASURES = dict(neck=NECK_PIVOT, head=HEAD_PIVOT, fore=(11, -8), hind=(11, 8), k=1.0, half=2, knee=5, hock=6,
                belly=10, front=-11, rump=11, udder=2, dewlap=0, reach=0, fore_out=1, hind_out=2,
                tail_aside=(-15, 0, 45), chin=-2.5)
POSES = poses()
LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.1}
FIT = {"k": 1.0, "poses": POSES}                  # the model being built; build() sets it


def fit(mob, form):
    """Read the measures of the model just built and make its poses."""
    size = BODY[form]
    pivot = lambda name: mob.part(name).pivot
    leg = lambda name: (pivot(name)[1], pivot(name)[2])
    k, belly, front = size["leg"][1] / LEG, size["belly"], -size["barrel"][2] // 2
    FIT.update(k=k, poses=poses(dict(
        neck=pivot("neck"), head=pivot("head"), fore=leg("front_leg_right"), hind=leg("hind_leg_right"),
        k=k, half=size["leg"][2] / 2, knee=size["knee"], hock=size["hock"], belly=belly, front=front,
        rump=front + size["barrel"][2], udder=size["udder"][1] if size["udder"] else 0,
        dewlap=max(0, size["dewlap"][1] - size["neck_up"]) if size["dewlap"] else 0, **size.get("lying", {}))))


# The body (texels). Sizes w x h x l; a form changes these.
COW = dict(
    barrel=(12, 11, 22), belly=10,
    neck=(6, 7, 6), neck_up=3,
    skull=(8, 7, 5), muzzle=(6, 4, 3), skull_up=4,
    horn=(2, 1, 1), horn_tip=(1, 2, 1),
    ear=(3, 2, 1),
    leg=(4, 11, 4), knee=5, hock=6,
    udder=(4, 2, 5),
    dewlap=(2, 3, 6),
    tail=(2, 12, 1), switch=(2, 3, 2),
)
# The bull: a barrel 2 wider, a texel deeper and 2 longer; a thick crested neck standing a texel
# above the head (the crest) and down into a deeper dewlap; thicker horns; no udder. Legs the
# cow's length, so every pose fits; real bulls are 10 to 15 % taller at the withers, which the
# game may scale.
MALE = {**COW, **dict(barrel=(14, 12, 24), neck=(8, 9, 6), neck_up=2, skull=(8, 7, 5), skull_up=3,
                      horn=(3, 2, 2), horn_tip=(2, 2, 2), dewlap=(2, 4, 6), udder=None, lying=dict(chin=-1.5))}
# The calf of a few months: about 0.6 of the cow's length on legs 9 long (0.82 of hers, so the
# legs are longer for the body: 8 of 15 texels of height under the barrel against 10 of 21), a
# larger head for the body (6 of 13 long against 8 of 22), no horns, no udder, no dewlap.
YOUNG = dict(barrel=(8, 7, 13), belly=8, neck=(4, 5, 4), neck_up=2, skull=(6, 6, 4), muzzle=(4, 3, 2), skull_up=3,
             horn=None, horn_tip=None, ear=(2, 2, 1), leg=(2, 9, 2), knee=4, hock=5, udder=None, dewlap=None,
             tail=(2, 7, 1), switch=(2, 2, 2), lying=dict(reach=8, chin=-1.78, tail_aside=(-15, 0, 48)))
BODY = {None: COW, "male": MALE, "young": YOUNG}
COATS = (None, "dark", "spotted", "highland")


def build(form=None):
    """The main model, the cow, or a form: "male" (the bull) or "young" (the calf)."""
    mob = Model("cattle")
    size = BODY[form]
    barrel_w, barrel_h, barrel_l = size["barrel"]
    belly = size["belly"]
    front = -barrel_l // 2

    body = mob.add(Part("body", pivot=(0, belly + barrel_h // 2, 0)))
    barrel = body.add(Box("barrel", size["barrel"])).at((-barrel_w // 2, belly, front))

    # The neck: its own part, half inside the barrel at rest; grazing tips it down.
    neck_w, neck_h, neck_l = size["neck"]
    neck_y = belly + size["neck_up"]
    neck = body.add(Part("neck", pivot=(0, neck_y + neck_h // 2, front + neck_l // 2)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, neck_y, front - neck_l // 2))
    # The dewlap: the fold of skin under the throat, down to the brisket (note 2).
    if size["dewlap"]:
        dewlap_w, dewlap_h, dewlap_l = size["dewlap"]
        dewlap = neck.add(Part("dewlap", pivot=(0, neck_y, front)))
        dewlap.add(Box("dewlap", size["dewlap"])).at((-dewlap_w // 2, neck_y - dewlap_h, front - neck_l // 2))

    # The head hangs from the neck's front end.
    skull_w, skull_h, skull_l = size["skull"]
    neck_front = front - neck_l // 2
    head = body.add(Part("head", pivot=(0, neck_y + neck_h // 2 + 1, neck_front + 1)))
    skull = head.add(Box("skull", size["skull"])).at((-skull_w // 2, belly + size["skull_up"], neck_front + 1 - skull_l))
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    half, top, face = skull_w // 2, skull.to[1], skull.from_[2]
    if size["horn"]:
        horn_w, horn_h, horn_l = size["horn"]
        tip_w = size["horn_tip"][0]
        for side, sign in (("right", 1), ("left", -1)):
            x = half if sign > 0 else -half - horn_w
            tip_x = x + horn_w - tip_w if sign > 0 else x
            head.add(Box(f"horn_{side}", size["horn"])).at((x, top - horn_h, face + 2))
            head.add(Box(f"horn_tip_{side}", size["horn_tip"])).at((tip_x, top, face + 2))
    highland(head, size, half, top, face)
    ear = head.add(Part("ear_right"))
    ear_drop = 4 if size["skull"][1] >= 7 else 3
    ear_box = ear.add(Box("ear_right", size["ear"])).at((half, top - ear_drop, face + min(3, size["skull"][2] - 1)))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))

    # The udder under the barrel's back half, in front of the hind legs.
    leg_w, leg_h, leg_l = size["leg"]
    back = front + barrel_l
    if size["udder"]:
        udder_w, udder_h, udder_l = size["udder"]
        udder = body.add(Part("udder", pivot=(0, belly, back - 1 - leg_l - udder_l // 2)))
        udder.add(Box("udder", size["udder"])).at((-udder_w // 2, belly - udder_h, back - 1 - leg_l - udder_l))

    # Each leg splits at the knee (front) or hock (hind) into the leg above and a shin below that
    # bends for lying down and getting up (#346). The shin reaches a texel up into the leg, so the
    # joint shows no gap when it bends.
    for name, end, joint in (("front", "front", size["knee"]), ("hind", "back", size["hock"])):
        leg = Part(f"{name}_leg_right")
        inward = {"back": 1} if end == "front" else {"front": 1}
        box = leg.add(Box(f"{name}_leg_right", (leg_w, leg_h - joint, leg_l))).attach(
            barrel, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        shin = leg.add(Part(f"{name}_shin_right", pivot=box.point("bottom")))
        shin.add(Box(f"{name}_shin_right", (leg_w, joint + 1, leg_l))).at((box.from_[0], 0, box.from_[2]))
        body.add(leg)
        body.add(mirror(leg))

    tail_w, tail_h, tail_l = size["tail"]
    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", size["tail"])).at((-tail_w // 2, belly + barrel_h - 1 - tail_h, back))
    # The switch: the tuft at the tail's end, thicker than the tail (note 2).
    switch_w, switch_h, switch_l = size["switch"]
    tail.add(Box("switch", size["switch"])).at((-switch_w // 2, tail_box.from_[1] - 1, back))
    tail.pivot = tail_box.point("top", "front")

    fit(mob, form)
    for animate in (walk, trot, run, breathe, sway, gestures, graze, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat_name=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat_name=coat))
    return mob


def highland(head, size, half, top, face):
    """The Highland coat's own parts, shown only with that coat: a forelock hanging over the eyes
    from the skull's top front edge, tipped 15 degrees forward off the face, and, where the model
    has horns, a longer horn: from each tip's top outwards, then up again."""
    skull_w = size["skull"][0]
    lock = head.add(Part("coat_highland_fringe", rotation=(15, 0, 0)))
    plane = lock.add(Box("coat_highland_fringe", (skull_w, 3, 0))).at((-half, top - 3, face))
    lock.pivot = plane.point("top")
    if not size["horn"]:
        return
    horn_w, _, _ = size["horn"]
    tip_w, tip_h, _ = size["tip"] if "tip" in size else size["horn_tip"]
    outer = half + horn_w                     # the right tip's outer face
    longer = head.add(Part("coat_highland_horn_right"))
    out = longer.add(Box("coat_highland_horn_right", (3, tip_w, tip_w))).at((outer, top + tip_h - tip_w, face + 2))
    longer.add(Box("coat_highland_tip_right", (tip_w, 2, tip_w))).at((outer + 3 - tip_w, top + tip_h, face + 2))
    longer.pivot = out.point("left", "bottom", "front")
    head.add(mirror(longer))


def walk(mob):
    """Slow lateral-sequence walk: the head nods after each front footfall, ears and tail follow."""
    anim = mob.animation("walk", 1.0, "loop")
    k = FIT["k"]
    gait.walk(mob, anim, WALK, swing=16, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * k, surge=0.3 * k))
    curve(anim, "head", "rotation", x=wave(4, 0.5, -0.1), y=wave(2, 1.0, -0.05))
    curve(anim, "neck", "rotation", x=wave(1.5, 0.5, -0.05))
    # The tail swings back only: forward of its rest line it would go into the barrel (note 6).
    curve(anim, "tail", "rotation", x=-4 + wave(3, 0.5, -0.25), z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(6, 0.5, -0.3))


def trot(mob):
    """Heavy diagonal trot: the body bobs twice a cycle, the head nods less than in the walk."""
    anim = mob.animation("trot", 0.7, "loop")
    gait.walk(mob, anim, TROT, swing=16, body=gait.body_motion(pitch=1.0, heave=0.3 * FIT["k"]))
    curve(anim, "head", "rotation", x=wave(3, 0.35, -0.1))
    curve(anim, "tail", "rotation", x=-8 + wave(4, 0.35, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-8 + wave(5, 0.35, -0.3))


def run(mob):
    """The short heavy gallop of a panic: head low and level, tail up, ears back."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.25 * FIT["k"]))
    curve(anim, "head", "rotation", x=-8 + wave(-5, RUN / 2, -0.05))
    curve(anim, "neck", "rotation", x=-3 + wave(-2, RUN / 2, -0.05))
    curve(anim, "tail", "rotation", x=-35 + wave(8, RUN / 2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-20 + wave(4, RUN / 2, -0.15))


def breathe(mob):
    """One breath in 3 s: the barrel 0 to 2 % wider, the parts hanging from it keep their size."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0), y=1.002 + wave(0.002, 3.0))


def sway(mob):
    """Standing at ease: the head drifts slowly to each side and nods, the ears a little after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", z=wave(3 * sign, 4.0, -0.05))


def gestures(mob):
    """An ear flicks back; the tail swishes to one flank and back, against flies."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, -18), z=twitch(0.05, 12 * sign))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 28, length=0.6) + twitch(0.75, -16, length=0.5))


def graze(mob):
    """Head down to the grass, a tearing jerk, then chewing nods (the loop section, 1.35 to 4.55 s:
    four nods) and up again. Only head, neck and ears move, so it plays over the walk."""
    anim = mob.animation("graze", 5.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.0, FIT["poses"]["grazing"], ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=4.75, lag={})
    t.at(5.5, REST, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    chewing = (1.15, 4.75)
    t.add("head", "rotation", x=between(wave(3, 0.8), *chewing), y=between(wave(4, 3.2), *chewing))
    t.write()


def lie_down(t, start, p):
    """Front knees first, then the hind end; returns when it lies on its folded legs."""
    t.at(start + 0.4, p["look_down"], lag={})
    t.at(start + 0.8, p["knees_bend"], lag={})
    t.at(start + 1.5, p["kneel"], ease="in", lag=LATE)
    t.hold(until=start + 1.8, lag={})
    # the hind end goes down in one move through the bending hocks, gathering speed
    t.at(start + 2.1, p["sink"], ease="in", lag={})
    t.at(start + 2.35, p["hocks"], ease="linear", lag={})
    t.at(start + 2.85, p["lying"], ease="linear", lag={"ear_right": 0.1, "ear_left": 0.1})
    return start + 2.85


def get_up(t, start, p):
    """Hind end first while it kneels, then the forelegs one after the other; slower than lying down."""
    t.at(start + 0.8, p["hocks"], ease="in", lag={})
    t.at(start + 1.2, p["sink"], ease="linear", lag={})
    t.at(start + 1.6, p["kneel"], ease="out", lag={})
    t.hold(until=start + 2.0, lag={})
    t.at(start + 3.0, p["front_up"], ease="in_out", lag={**LATE, "front_leg_right": 0.25, "front_shin_right": 0.25,
                                                           "front_leg_left": 0.3, "front_shin_left": 0.3})
    t.at(start + 3.6, REST, ease="in_out", lag={"front_leg_left": 0.2, "front_shin_left": 0.2})
    return start + 3.8


def sleep(mob):
    """Lies down as cattle do, turns the head to the left and rests it low beside the shoulder, and sleeps with slow breathing,
    an ear twitch and a tail flick (the loop section); wakes, the head comes forward, gets up
    (the hurry stretch) and shakes from the head back to the tail."""
    anim = mob.animation("sleep", 18.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST)
    p = FIT["poses"]
    lying = lie_down(t, 0, p)
    t.at(lying + 0.9, p["sleeping"], lag=LATE)
    t.hold(until=10.4, lag={})
    t.at(11.4, p["lying"] | Pose(head=rot(6)), lag={})
    t.hold(until=12.8, lag={})
    up = get_up(t, 12.8, p)
    t.hold(until=18.0, lag={})
    t.add("body", "scale", x=between(wave(0.015, 3.0), 3.6, 10.4))
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), 3.6, 10.4), y=between(wave(12, 1.4), 11.4, 12.8))
    t.add("ear_left", "rotation", x=twitch(6.6, -12))
    t.add("tail", "rotation", z=twitch(8.1, 12, length=0.5))
    decay = lambda s: np.clip(1 - (s - up) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1), ("tail", 12, 0.22)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 1.3, fade=0.1))
    t.write()
