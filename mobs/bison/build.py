"""The European bison: the main model (the bull) and its forms, the cow, the old bull and the calf
(BODY and build() below); the part list and the sheets here are the bull's.

Size: card 2.6 x 1.8 x 1.0 blocks -> about 42 long, 29 high, 16 wide texels.

Part list (texels, w x h x l):
  body              chest 16x14x16, hump 14x4x12 on its front, rump 14x11x15
    neck            8x8x7, hidden in the chest at rest, shown when grazing
    head            skull 10x10x8, muzzle 8x6x3,  horns 2x2x2 + tip 1x2x1 each side (boxes of the head)
      ear_right/left  3x2x1 each, below the horns
      beard         plane 6x4 hanging under the skull
    shag            plane 14x6 hanging back from the hump's top back edge at 45 degrees, over the back
    shag_right/left planes 0x5x12 hanging from the hump's side top edges, splayed out 20 degrees
    mane            plane 14x5 hanging from the chest's lower front edge, in front of the legs
    front_leg_right/left  6x12x6 each
    hind_leg_right/left   4x13x6 each
    tail            2x10x2 with a tuft plane 4x5 across its end
    coat_winter_beard/shag/shag_right/shag_left/mane  the winter coat's longer end of each hair plane,
                    2 texels in the same plane below it, inside the plane's part
  23 boxes, and the winter coat's 5.

Proportion sheet (against the body length 31 = chest 16 + rump 15):
  head 11 long (skull + muzzle) = 0.35; vanilla cow 6/18 = 0.33, a bison's head is heavier
  leg 11 visible under the chest = 0.35; cow 12/18 = 0.67: the bison is all body
  hump top 29 above the ground, rump top 23: the hump stands 6 higher
  head top 23, its bottom 2 above the chest's (11): below the hump, as in the side references (note 3)
  chest 16 wide, rump 14: the small, smooth rear

Signature features: the shoulder hump, the low heavy head with short upcurved
horns, the shaggy front (mane, beard) against the small rear.

Face (front of the skull, 10 wide x 10 high, top row first; M muzzle, E eye, H horn base beside):
  H . . . . . . . . . H   y 22   horns stick out sideways at y 20..22
    . . . . . . . . . .   y 21   forehead curls
    E . . . . . . . . E   y 20   eyes at x -5 and +4 (columns 0 and 9), at the skull's front corners
    . M M M M M M M M .   y 18   muzzle 8 wide, centred, rows y 13..18, 3 long; nostrils on its front at y 16
    . M M M M M M M M .   ...
    . M M M M M M M M .   y 13
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Move, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# Poses (offsets from rest). On the head +x rotation lifts the nose; on a part hanging
# below its pivot (legs, tail, hair) +x swings the lower end forward.
HIND_HIPS = (0, 13, 10)           # the bull's; a form's are read from its model (hind_hips)
LEFT_EDGE = (-8, 11, 0)            # the chest's lower left edge: the wallow rolls over it (left_edge)
HAIR = ("mane", "beard", "shag", "shag_right", "shag_left")
LATE = {"tail": 0.15, "beard": 0.1, "mane": 0.12, "shag": 0.15, "shag_right": 0.15, "shag_left": 0.15}

# Graze: the head down to the grass, the neck filler half as far (docs/mobs/animating.md, a large gap).
GRAZING = Pose(head=rot(-55, about=(0, 15, -16)) + pos(0, -5, 0), neck=rot(-33) + pos(0, 0, -2), beard=rot(45),
               mane=rot(-20), ear_right=rot(0, 0, -10), ear_left=rot(0, 0, 10))
# Lying down and getting up as cattle do (behaviour.md): down onto the folded forelegs first, the
# hind end still up (kneeling); getting up the other way round, hind end first.
LOOK_DOWN = Pose(head=rot(-12) + pos(0, 0, -1))
def kneel(hips=HIND_HIPS, angle=23):
    return Pose(
        body=rot(-angle, about=hips),
        front_leg_right=rot(-80), front_leg_left=rot(-80),
        hind_leg_right=rot(angle), hind_leg_left=rot(angle),
        head=rot(18), beard=rot(60), mane=rot(-75),
    )


KNEEL = kneel()
# On the chest, all legs folded under the body (forelegs back, hind legs forward; they cross
# inside the body, where nothing shows).
LYING = Pose(
    body=pos(0, -7, 0),
    front_leg_right=rot(-80), front_leg_left=rot(-80),
    hind_leg_right=rot(80), hind_leg_left=rot(80),
    head=rot(5) + pos(0, 1, -1), beard=rot(60), mane=rot(-40), tail=rot(-10),
)
# The ways between them, each pair of legs folding ahead of the body or straightening after it
KNEES_BEND = LOOK_DOWN | Pose(front_leg_right=rot(-40), front_leg_left=rot(-40))
HOCKS = Pose(hind_leg_right=rot(60), hind_leg_left=rot(60))
FRONT_UP = Pose(front_leg_right=rot(-25), front_leg_left=rot(-45), head=rot(6), mane=rot(-20))
SLEEPING = LYING | Pose(head=rot(-6) + pos(0, -1, -1), ear_right=rot(0, 0, -15), ear_left=rot(0, 0, 15), tail=rot(-25),
                        mane=rot(-55))
# Wallow: from lying on the chest, rolled onto the left side about the chest's lower left edge,
# which comes down onto the ground as it rolls. The upper legs unfold during the roll, the lower
# ones once the body lies on them; on the side all point away from the belly, nearly straight, the
# fore a little forward, the hind a little back, the lower ones resting just above the ground.
def rolling(edge=LEFT_EDGE):
    return LYING | Pose(
        body=rot(0, 0, 45, about=edge) + pos(0, -7, 0),
        front_leg_right=rot(-40), hind_leg_right=rot(40),
        head=rot(8, 0, -10) + pos(0, 1, -1),
    )


def side(edge=LEFT_EDGE):
    return Pose(
        body=rot(0, 0, 88, about=edge) + pos(0, -11, 0),
        front_leg_right=rot(18), front_leg_left=rot(12, 0, 3),
        hind_leg_right=rot(-18), hind_leg_left=rot(-12, 0, 3),
        head=rot(8, 0, -20) + pos(0, 1, -1), beard=rot(30), mane=rot(25), tail=rot(-10, 0, -20),
        ear_right=rot(0, 0, -10), ear_left=rot(0, 0, -30),
    )


ROLLING, SIDE = rolling(), side()
# The threat: head low, horns forward, tail up stiff; the right forefoot paws.
THREAT = Pose(head=rot(-20) + pos(0, -1, -1), tail=rot(-70), ear_right=rot(-20), ear_left=rot(-20), beard=rot(20))
PAW_UP = THREAT | Pose(front_leg_right=rot(-6) + pos(0, 1, 0))
PAW_BACK = THREAT | Pose(front_leg_right=rot(-20) + pos(0, 0.4, 0))   # up a little: the swung box would dip 0.37 texel
# Attack: the horns dip, then the head drives forward on the neck and hooks up. Body and legs stay
# the gait's (the attack plays over standing, walk, trot or run); the game moves the mob forward
# during the drive (the card's travel), so the head itself goes forward only a little.
LUNGE = 3   # texels the neck comes forward out of the chest; the head one more
BUTT_LOW = THREAT | Pose(head=rot(-24) + pos(0, -1, -2), neck=rot(-8) + pos(0, 0, -1))
HOOK = THREAT | Pose(head=rot(20) + pos(0, 1, -LUNGE - 1), neck=pos(0, 2, -LUNGE), tail=rot(-80), mane=rot(-12))
# Alert: head up, ears pricked forward, tail a little raised; held while the mob listens.
ALERT = Pose(head=rot(12) + pos(0, 1, 0), ear_right=rot(20, 0, 14), ear_left=rot(20, 0, -14), tail=rot(-15), beard=rot(-8))
POSES = {"grazing": GRAZING, "kneel": KNEEL, "lying": LYING, "sleeping": SLEEPING,
         "rolling": ROLLING, "side": SIDE, "threat": THREAT, "paw_up": PAW_UP, "hook": HOOK, "alert": ALERT}


# The body per form (texels, w x h x l). pivot: the body's; belly: the chest's underside; front: the chest's front face;
# neck_up, head_up, skull_up: the neck's underside, the head's pivot and the skull's underside above
# the belly; ear: its size, how far under the skull's top and behind its front; fore, hind: the legs.
# The cow is smaller where whole texels allow: the hump top 26 against the bull's 29 (0.90; real
# cows reach 1.67 m at the withers, bulls 1.88 m), 14 wide against 16, the body 28 long against 30,
# on legs of the same length, so every pose fits both.
BULL = dict(pivot=(0, 18, -2), chest=(16, 14, 16), belly=11, front=-16, hump=(14, 4, 12), rump=(14, 11, 15), skull=(10, 10, 8),
            muzzle=(8, 6, 3), neck=(8, 8, 7), neck_up=3, head_up=9, skull_up=2, ear=((3, 2, 1), 6, 4),
            fore=(6, 12, 6), hind=(4, 13, 6), tail=(2, 10, 2), beard=(6, 4), shag=6, shag_side=5, mane=5)
COW = {**BULL, **dict(chest=(14, 13, 15), hump=(12, 2, 10), rump=(12, 10, 14), skull=(8, 9, 8), muzzle=(6, 5, 3),
                      neck=(6, 8, 7), beard=(4, 3), shag=5, shag_side=4, mane=4)}
# The calf of a few months: the back 17 high (0.59 of the bull's hump top, 0.65 of the cow's), the body
# 16 long (0.53, 0.57) and 8 wide; a larger head for the body (7 of 16 long against the bull's 11 of
# 30), longer legs for it (9 of the 17 show under the chest against 11 of 29), no hump, no mane,
# beard or shag, a horn bud each side. Its legs are 10 long against 12, so its poses are the
# bull's at 10/12 (P below).
CALF = dict(pivot=(0, 13, -1), chest=(8, 8, 8), belly=9, front=-9, hump=None, rump=(8, 6, 9), skull=(6, 6, 5),
            muzzle=(4, 3, 2), neck=(4, 5, 4), neck_up=2, head_up=5, skull_up=1, ear=((2, 2, 1), 4, 3),
            fore=(2, 10, 4), hind=(2, 11, 4), tail=(2, 5, 2))
BODY = {None: BULL, "old": BULL, "female": COW, "young": CALF}
BULL_HEAD = (0, BULL["belly"] + BULL["head_up"], BULL["front"] + 1)   # the bull's head pivot: poses turn the head about points near it
COATS = (None, "winter")
WINTER = 2   # texels the winter coat's mane, beard and shag are longer


def build(form=None):
    """The main model (the bull), or a form: "female" (a smaller body, a lower hump, a smaller beard,
    thin horns curving up), "old" (the bull with blunt worn horn tips, a patchy worn coat and scars)
    or "young" (the calf: small, leggy, a large head, no hump or long hair, horn buds, reddish).
    Every model has the winter coat as textures, with its longer hair in coat_winter_* groups."""
    mob = Model("bison")
    size = BODY[form]
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l), (skull_w, skull_h, skull_l) = size["chest"], size["rump"], size["skull"]
    belly, front = size["belly"], size["front"]

    body = mob.add(Part("body", pivot=size["pivot"]))
    chest = body.add(Box("chest", size["chest"])).at((-chest_w // 2, belly, front))
    hump = size["hump"] and body.add(Box("hump", size["hump"])).attach(chest, "top", align=["front"], offset={"back": 1})
    rump = body.add(Box("rump", size["rump"])).at((-rump_w // 2, belly + 1, front - 1 + chest_l))

    # The neck (notes 17, 18): its own part, inside the chest at rest; while grazing it tilts
    # about half as far as the head, so it fills the gap without its end leaving the chest.
    neck_w, _, neck_l = size["neck"]
    neck = body.add(Part("neck", pivot=(0, belly + size["neck_up"], front + neck_l)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, belly + size["neck_up"], front))
    head = body.add(Part("head", pivot=(0, belly + size["head_up"], front + 1)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", size["skull"])).at((-skull_w // 2, belly + size["skull_up"], front + 1 - skull_l))
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    half, top, face = skull_w // 2, skull.to[1], skull.from_[2]
    for side, sign in (("right", 1), ("left", -1)):
        x = half if sign > 0 else -half - 2
        outer = x + (1 if sign > 0 else 0)
        if form == "young":    # a bud at the skull's top corner
            head.add(Box(f"horn_{side}", (1, 1, 1))).at((half if sign > 0 else -half - 1, top - 1, face + 3))
        elif form == "female":   # thin, a texel thick: out sideways, then up beside the skull's top
            head.add(Box(f"horn_{side}", (2, 1, 1))).at((x, top - 3, face + 2))
            head.add(Box(f"horn_tip_{side}", (1, 2, 1))).at((outer, top - 2, face + 2))
        else:                  # the old bull's tips are worn down to a blunt texel
            head.add(Box(f"horn_{side}", (2, 2, 2))).at((x, top - 3, face + 2))
            head.add(Box(f"horn_tip_{side}", (1, 1 if form == "old" else 2, 1))).at((outer, top - 1, face + 2))
    ear_size, ear_drop, ear_back = size["ear"]
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", ear_size)).at((half, top - ear_drop, face + ear_back))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))
    if form != "young":
        hair(body, head, chest, hump, size)

    for name, hip, end, leg_size in (("front_leg", chest, "front", size["fore"]), ("hind_leg", rump, "back", size["hind"])):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        # ... and from its side, but the cow's forelegs: flush with her narrower chest, 2 texels apart like the bull's
        aside = 0 if form == "female" and end == "front" else 1
        box = leg.add(Box(f"{name}_right", leg_size)).attach(hip, "bottom", align=["right", end], inset=1,
                                                             offset={**inward, "left": aside})
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    back = front - 1 + chest_l + rump_l     # the rump's back face: z 14, the cow's 12, the calf's 7
    tail_box = tail.add(Box("tail", size["tail"])).at((-1, 10, back))
    if form != "young":
        # The tuft: one hair plane across the tail's end, not a block (notes 2 and 4)
        tail.add(Box("tail_tuft", (4, 5, 0))).at((-2, 6, back + 1))
    tail.pivot = tail_box.point("top", "front")

    PRESENT.clear()
    PRESENT.update(p.name for top in mob.parts for p in top.parts())
    FIT.update(scale=size["fore"][1] / BULL["fore"][1], head=head.pivot)
    for animate in (walk, trot, run, breathe, sway, gestures, graze, alert, warn, attack, wallow, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def hair(body, head, chest, hump, size):
    """The hair planes: beard, shag over the back and the hump's sides, mane. Each carries the winter
    coat's longer end, WINTER texels in the same plane below it, in a coat_winter_* group of its
    own inside the plane's part, so it swings with it and shows only with that coat."""
    def plane(holder, name, box, corner, rotation=(0, 0, 0)):
        part = holder.add(Part(name, rotation=rotation))
        base = part.add(Box(name, box)).at(corner)
        part.pivot = base.point("top")
        longer = part.add(Part(f"coat_winter_{name}", pivot=part.pivot))
        x, y, z = corner
        longer.add(Box(f"coat_winter_{name}", (box[0], WINTER, box[2]))).at((x, y - WINTER, z))
        return part

    beard_w, beard_h = size["beard"]
    plane(head, "beard", (beard_w, beard_h, 0), (-beard_w // 2, 13 - beard_h, -20))
    hump_w, hump_h, hump_l = hump.size
    crest, left = chest.to[1] + hump_h, -hump_w // 2      # the hump's top; its hair hangs from the top edges
    # Hair hanging back from the hump's top back edge over the back, for tufts in the texture (note 1)
    plane(body, "shag", (hump_w, size["shag"], 0), (left, crest - size["shag"], -15 + hump_l), rotation=(-45, 0, 0))
    # Fluffier (note 10): hair hanging from the hump's side top edges, splayed out a little
    side = plane(body, "shag_right", (0, size["shag_side"], hump_l), (-left, crest - size["shag_side"], -15), rotation=(0, 0, 20))
    body.add(mirror(side))
    # The mane hangs a little forward, clear of the swinging forelegs (note 16)
    plane(body, "mane", (hump_w, size["mane"], 0), (left, 11 - size["mane"], -16), rotation=(15, 0, 0))


# The parts the model being built has; the animations skip the others.
PRESENT = set()


def hind_hips(mob):
    """The point between the hind hips: kneeling turns the body about it."""
    _, y, z = mob.part("hind_leg_right").pivot
    return (0, y, z)


def kneeling(mob):
    """The kneel for this model: the body turns about the hind hips until the fore end is as far
    down as the bull's at 23 degrees (at the model's scale), at most 40 degrees."""
    hips = hind_hips(mob)
    reach = hips[2] - mob.part("front_leg_right").pivot[2]
    drop = 22 * np.sin(np.radians(23)) * FIT["scale"]
    return kneel(hips, min(round(float(np.degrees(np.arcsin(min(drop / reach, 1.0)))), 2), 40.0))


def left_edge(mob):
    """The middle of the chest's lower left edge: the wallow rolls over it."""
    chest = next(b for b in mob.boxes() if b.name == "chest")
    return (chest.from_[0], chest.from_[1], 0)


def C(anim, part, channel, **axes):
    if part in PRESENT:
        curve(anim, part, channel, **axes)


# How the model being built differs from the bull the poses are written for: scale, its legs'
# length against the bull's, and head, its head pivot.
FIT = {"scale": 1.0, "head": BULL_HEAD}


def P(pose):
    """The pose for the model being built: without the parts it lacks, and for a smaller form (the
    calf) with every move in texels at its scale; a point the head turns about keeps its place
    against the head's pivot."""
    k, out = FIT["scale"], {}
    for part, move in pose.parts.items():
        if part not in PRESENT:
            continue
        if k != 1:
            about = move.about
            if about is not None and part == "head":
                about = tuple(h + k * (a - b) for h, a, b in zip(FIT["head"], about, BULL_HEAD))
            move = Move(move.rotation, tuple(c * k for c in move.position), move.scale, about)
        out[part] = move
    return Pose(**out)


def L(lag):
    return {k: v for k, v in lag.items() if k in PRESENT}


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait); the heavy head nods, hair and tail follow."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=15, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * FIT["scale"], surge=0.3 * FIT["scale"]))
    # The head nods after each front footfall (0.25, 0.75), deeper than the bear's: the heavy head.
    C(anim, "head", "rotation", x=wave(4, 0.5, -0.1), y=wave(3, 1.0, -0.05))
    C(anim, "tail", "rotation", x=wave(3, 0.5, -0.25), z=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=wave(6, 0.5, -0.3))
    # Hair swings across its own surface, after the nod and the roll, later the further back.
    C(anim, "beard", "rotation", x=wave(8, 0.5, -0.25))
    C(anim, "mane", "rotation", x=wave(3, 0.5, -0.35))
    C(anim, "shag", "rotation", x=wave(4, 0.5, -0.4))
    C(anim, "shag_right", "rotation", z=wave(5, 1.0, -0.3))
    C(anim, "shag_left", "rotation", z=wave(5, 1.0, -0.35))


# Transverse gallop (behaviour.md, Gait): hind feet close together, then the fore feet, a flight.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.375   # seconds a gallop stride: with swing 30, near the plan's 8.2 blocks/s (#253)


def trot(mob):
    """Diagonal pairs together: the body bobs twice a cycle, the head nods less than in the walk."""
    anim = mob.animation("trot", 0.7, "loop")
    gait.walk(mob, anim, gait.TROT, swing=15, body=gait.body_motion(pitch=1.0, heave=0.3 * FIT["scale"]))
    C(anim, "head", "rotation", x=wave(3, 0.35, -0.1))
    C(anim, "tail", "rotation", x=-10 + wave(4, 0.35, -0.25))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=-8 + wave(5, 0.35, -0.3))
    C(anim, "beard", "rotation", x=10 + wave(8, 0.35, -0.25))
    C(anim, "mane", "rotation", x=wave(4, 0.35, -0.35))
    C(anim, "shag", "rotation", x=wave(5, 0.35, -0.4))
    C(anim, "shag_right", "rotation", z=wave(5, 0.7, -0.3))
    C(anim, "shag_left", "rotation", z=wave(5, 0.7, -0.35))


def run(mob):
    """The gallop for chasing, fleeing and the charge's rush: the heavy front rocks, the head low and
    level, the tail up, the hair streaming back."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=30, body=gait.body_motion(heave=0.25 * FIT["scale"]))   # a pitch here sinks a forefoot (0.7 texel at 1 degree)
    C(anim, "head", "rotation", x=-8 + wave(-5, RUN / 2, -0.05))
    C(anim, "tail", "rotation", x=-35 + wave(8, RUN / 2, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=-20 + wave(4, RUN / 2, -0.15))
    C(anim, "beard", "rotation", x=30 + wave(8, RUN / 2, -0.25))
    C(anim, "mane", "rotation", x=8 + wave(5, RUN / 2, -0.3))   # forward: the longer swing reaches the mane
    C(anim, "shag", "rotation", x=-10 + wave(6, RUN / 2, -0.35))
    C(anim, "shag_right", "rotation", z=8 + wave(6, RUN, -0.3))
    C(anim, "shag_left", "rotation", z=-8 + wave(6, RUN, -0.35))


def breathe(mob):
    """Breathing while it stands: the barrel widens and narrows, one breath in 2 s; the parts hanging
    from the body keep their size and place, except the legs, which widen with it by a fiftieth (a
    taller swell would push the hooves into the ground). The mane sways with the breath."""
    anim = mob.animation("breathe", 4.0, "loop")
    width = 1.01 + wave(0.01, 2.0)
    curve(anim, "body", "scale", x=width)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and "leg" not in c.name):
        arm = child.pivot[0] - body.pivot[0]
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t))
        if arm:
            curve(anim, child.name, "position", x=lambda t, arm=arm: (1 / width(t) - 1) * arm)
    C(anim, "mane", "rotation", x=wave(1.5, 2.0, -0.1))


def sway(mob):
    """Standing at ease: the head turns slowly a little to each side and nods, the beard after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))
    C(anim, "beard", "rotation", x=wave(2, 4.0, -0.05))


def gestures(mob):
    """Short one-shots on a part, from rest to rest; the game plays them at random on top of whatever
    the mob is doing, unless something claims the part."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, -18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))


def graze(mob):
    """Head down to the grass, slow chewing nods (the loop section, 1.35 to 3.75 s: three nods), then up
    again; the chewing fades in as the hair arrives and out before the head lifts. Only head, neck,
    ears and hair move, so it plays over the walk: the bison steps on while it grazes."""
    anim = mob.animation("graze", 5.05, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    late = {"beard": 0.15, "mane": 0.2, "ear_right": 0.1, "ear_left": 0.1}
    grazing = P(GRAZING)
    if "hump" not in {b.name for b in mob.boxes()}:
        # The calf's head hangs further below its short neck than the bull's: the neck tilts and
        # comes out further to fill the gap (texels at its own scale).
        grazing = grazing | Pose(neck=rot(-60) + pos(0, -2.5, -1.5))
    t.at(0, REST).at(1.0, grazing, ease="in_out", lag=L(late))
    t.hold(until=3.95, lag={})
    t.at(4.85, REST, ease="in_out", lag=L(late))
    chewing = (1.15, 3.95)
    t.add("head", "rotation", x=between(wave(3, 0.8), *chewing))      # chewing nods, a tug at the grass
    if "beard" in PRESENT:
        t.add("beard", "rotation", x=between(wave(4, 0.8, -0.1), *chewing))
    t.write()


def alert(mob):
    """Head up, ears forward, still (the loop: it listens for as long as the game holds it), then relaxing."""
    anim = mob.animation("alert", 2.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.35, P(ALERT), ease="out", lag=L({"tail": 0.1, "beard": 0.1}))
    t.hold(until=1.5, lag={})
    t.at(2.0, REST, ease="in_out")
    t.write()


def warn(mob):
    """The threat: head low, tail up stiff, the right forefoot paws (the loop section, 0.75 to 2.75 s:
    five strokes of 0.4 s), then it puts the foot down and goes back to rest."""
    anim = mob.animation("warn", 3.7, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_left"))
    t.at(0, REST).at(0.5, P(THREAT), ease="in_out", lag=L(LATE))
    t.at(0.75, P(PAW_UP))
    for stroke in range(5):
        start = 0.75 + 0.4 * stroke
        t.at(start + 0.2, P(PAW_BACK), ease="in").at(start + 0.4, P(PAW_UP))
    t.at(2.95, P(THREAT))
    t.at(3.55, REST, ease="in_out", lag=L(LATE))
    t.write()


def attack(mob):
    """The hit, a butt of head and neck alone: the horns drop, then drive forward and hook up. It plays
    over the gaits; the game carries the mob forward during the drive (the card's travel)."""
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.2, P(BUTT_LOW), ease="in_out")
    t.at(0.5, P(HOOK), ease="in", lag=L(LATE))                      # explodes forward, the head hooks up
    t.hold(until=0.7, lag={})
    t.at(1.3, REST, ease="in_out", lag=L(LATE))
    t.write()


def lie_down(t, start: float, kneel) -> float:
    """Add lying down to a timeline from `start`: a look at the spot, down onto the knees, then the
    hind end; returns when it lies on its chest. Each pair of legs starts folding before the body
    comes down onto it, so their ends never go through the ground (a leg is one box: folding it is
    the bent knee)."""
    t.at(start + 0.4, P(LOOK_DOWN), lag={})
    t.at(start + 0.8, P(KNEES_BEND), lag={})
    t.at(start + 1.5, P(kneel), ease="in", lag=L(LATE))          # drops onto the knees
    t.hold(until=start + 1.8, lag={})
    t.at(start + 2.1, P(kneel | HOCKS), lag={})
    t.at(start + 2.7, P(LYING), ease="in", lag=L(LATE))                # the hind end sinks heavily
    return start + 2.7


def get_up(t, start: float, kneel) -> float:
    """Add getting up to a timeline from `start` (its last pose lying on the chest): the hind end first
    while it still kneels, then the front, the forelegs one after the other; slower than lying down,
    and each leg straightens a little after the body has made room for it. Returns when it stands."""
    t.at(start + 1.1, P(kneel | HOCKS), ease="in_out", lag=L(LATE))   # hind end up first
    t.at(start + 1.6, P(kneel), ease="in_out")
    t.hold(until=start + 2.0, lag={})
    t.at(start + 3.0, P(FRONT_UP), ease="in_out", lag=L({**LATE, "front_leg_right": 0.25, "front_leg_left": 0.3}))
    t.at(start + 3.6, REST, ease="in_out", lag=L({"front_leg_left": 0.2}))
    return start + 3.8


def wallow(mob):
    """Lies down, rolls onto its left side and rubs shoulder and hump in the dust, the upper legs
    kicking (the loop section, 4.2 to 6.75 s: three rocks), rolls back onto its chest and gets up."""
    anim = mob.animation("wallow", 12.15, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.15, "position": 0.01})   # so the loop section closes
    t.at(0, REST)
    kneel, edge = kneeling(mob), left_edge(mob)
    lying = lie_down(t, 0, kneel)
    upper, lower = {"front_leg_right": 0.25, "hind_leg_right": 0.25}, {"front_leg_left": 0.3, "hind_leg_left": 0.3}
    body = {"body": 0.3, "neck": 0.3, "head": 0.3}
    t.at(lying + 0.5, P(rolling(edge)), ease="in", lag=L({**LATE, **upper}))   # over onto the side, the upper legs unfolding
    t.at(lying + 1.1, P(side(edge)), ease="out", lag=L({**LATE, **lower}))     # the lower legs stretch out on the ground
    t.hold(until=6.95, lag={})
    t.at(7.35, P(rolling(edge)), ease="in", lag=L({**LATE, **body}))     # the lower legs fold, then it rolls back
    t.at(7.85, P(LYING), ease="out", lag=L({**LATE, **body}))
    get_up(t, 8.15, kneel)
    t.hold(until=12.15, lag={})
    # The rub: the body rocks on its shoulder, one rock in 0.85 s; the upper legs kick twice a rock,
    # out of step; the head rubs with the body. Faded in as the lower legs arrive (4.1 s), out after
    # the loop section.
    rub = (3.9, 6.95)
    t.add("body", "rotation", z=between(wave(6, 0.85), *rub, fade=0.2), x=between(wave(3, 0.85, 0.25), *rub, fade=0.2))
    t.add("head", "rotation", z=between(wave(5, 0.85, 0.1), *rub, fade=0.2))
    t.add("front_leg_right", "rotation", x=between(wave(16, 0.425), *rub, fade=0.2))
    t.add("hind_leg_right", "rotation", x=between(wave(16, 0.425, 0.35), *rub, fade=0.2))
    t.write()


def sleep(mob):
    """Lies down as cattle do (the way in), sleeps on its folded legs with slow breathing, an ear
    twitch and a tail flick (the loop section), then the way out in three parts, one after the
    other: it wakes and looks round, gets up, slower than it lay down (the card's hurry stretch),
    and shakes from the head back along the shag."""
    anim = mob.animation("sleep", 18.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST)
    kneel = kneeling(mob)
    lying = lie_down(t, 0, kneel)
    t.at(lying + 0.6, P(SLEEPING), lag=L(LATE))
    t.hold(until=10.4, lag={})                                          # asleep
    t.at(11.2, P(LYING | Pose(head=rot(6))), lag={})                     # wakes, the head comes up
    t.hold(until=12.8, lag={})                                          # and looks round
    up = get_up(t, 12.8, kneel)                                               # stands at 16.6
    t.hold(until=18.0, lag={})
    t.add("body", "scale", x=between(wave(0.015, 3.0), 3.7, 10.3))           # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), 3.7, 10.3), y=between(wave(12, 1.6), 11.2, 12.8))
    if "ear_left" in PRESENT:
        t.add("ear_left", "rotation", x=twitch(6.6, -12))
    t.add("tail", "rotation", z=twitch(8.1, 12, length=0.5))
    decay = lambda s: np.clip(1 - (s - up) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 1, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("beard", 16, 0.08), ("mane", 10, 0.12), ("shag_right", 7, 0.14),
                                ("shag_left", 7, 0.14), ("shag", 6, 0.16), ("tail", 12, 0.22)):
        if part in PRESENT:
            shake = wave(amount, 0.22, -delay / 0.22)
            t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 1.3, fade=0.1))
    t.write()
