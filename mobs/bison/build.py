"""The European bison: the main model (the bull) and its forms, the cow, the old bull and the calf
(BODY and build() below); the part list and the sheets here are the bull's.

Size: card 2.6 x 1.8 x 1.0 blocks -> about 42 long, 29 high, 16 wide texels.

Part list (texels, w x h x l):
  body              chest 16x14x16, rump 14x12x15
    hump            16x2x14, upright on the chest, flush with its sides and front
    hump_top        16x2x8 on it, its top at 29 over the shoulders; the back steps down to the rump
    neck            8x8x14, hidden in the chest at rest; to graze it slides out along its slope
    head            skull 10x10x8, muzzle 8x6x3,  horns 2x2x2 + tip 1x2x1 each side (boxes of the head)
      ear_right/left  3x2x1 each, below the horns
      beard         plane 6x4 hanging under the skull
    mane            plane 14x5 hanging from the chest's lower front edge, in front of the legs
    front_leg_right/left, hind_leg_right/left  5x12x6 each
    tail            2x9x1 with the tuft 2x4x2 at its end
    coat_winter_beard/mane  the winter coat's longer end of each hair plane, 2 texels in the same plane
                    below it, inside the plane's part
  19 boxes, and the winter coat's 2.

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
from brutalvanilla.animate import REST, Curve, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# Poses (offsets from rest). On the head +x rotation lifts the nose; on a part hanging
# below its pivot (legs, tail, hair) +x swings the lower end forward.
HAIR = ("mane", "beard")
LATE = {"tail": 0.15, "beard": 0.1, "mane": 0.12}
LEG = 12       # the bull's legs' length: the poses' moves are written for it
BELLY = 0.2    # the lying body's height
CLEAR = 0.4    # texels the folded legs lie above the underside of the body, hidden in it


def graze_pose(size):
    """Head down to the grass in front of the forelegs: the muzzle's lower edge just over the ground, the
    skull's back lower corner before the chest's front, and the neck sliding out of the chest along its
    slope into the skull. Made from the form's own boxes (BODY), so it needs no scaling (P)."""
    nose, slope = size["graze"]
    a = np.radians(nose)

    def turned(y, z):   # a point of the head, from its pivot, once the nose is down
        return y * np.cos(a) + z * np.sin(a), z * np.cos(a) - y * np.sin(a)

    head_y, front = size["belly"] + size["head_up"], size["front"]
    under, over = size["skull_up"] - size["head_up"], size["skull_up"] - size["head_up"] + size["skull"][1]
    chin_y, _ = turned(under, -size["skull"][2] - size["muzzle"][2])
    _, jaw_z = turned(under, 0)
    y, z = 0.6 - chin_y, front - 1.5 - jaw_z                              # where the head's pivot goes
    in_y, in_z = turned(over - size["neck"][1] / 2, -1.5)                 # the neck's front end, inside the skull
    neck_y = size["belly"] + size["neck_up"] + size["neck"][1] / 2
    move = lambda *shift: pos(*(round(float(c), 2) for c in shift))
    return Pose(head=rot(-nose) + move(0, y - head_y, z - front - 1), neck=rot(-slope) + move(0, y + in_y - neck_y, z + in_z - front),
                beard=rot(nose - 5), mane=rot(-15), ear_right=rot(0, 0, -10), ear_left=rot(0, 0, 10))


LUNGE = 3   # texels the neck comes forward out of the chest in the attack; the head one more


def poses(size, hips, kneel, edge):
    """The poses for a form: its measures (BODY), the point between its hind hips (kneeling turns the body
    about it), its kneeling angle and the chest's lower left edge (the wallow rolls over it)."""
    leg_w, leg_h, leg_l = size["leg"]
    k = leg_h / LEG

    def at(x, y, z):
        return pos(x * k, y * k, z * k)

    # Lying down and getting up as cattle do (behaviour.md): down onto the folded forelegs first, the
    # hind end still up (kneeling); getting up the other way round, hind end first.
    # The hind legs come out beside the flanks while they still stand, not when they lie along them.
    aside = size["aside"] + 0.5
    look_down = Pose(head=rot(-12) + at(0, 0, -1))
    kneeling = Pose(body=rot(-kneel, about=hips), front_leg_right=rot(-80), front_leg_left=rot(-80),
                    hind_leg_right=rot(kneel) + pos(aside, 0, 0), hind_leg_left=rot(kneel) + pos(-aside, 0, 0), head=rot(18), beard=rot(-60), mane=rot(-88))
    # On the belly: the forelegs folded back inside the body, the hind legs forward beside it, half a texel
    # of them and the hooves showing; the chin on the ground to sleep.
    fold = leg_l / 2 + size["belly"] - hips[1] + CLEAR
    down = size["belly"] - BELLY
    lying = Pose(body=pos(0, -down, 0), front_leg_right=rot(-90) + pos(0, fold, 0), front_leg_left=rot(-90) + pos(0, fold, 0),
                 hind_leg_right=rot(90) + pos(aside, fold - CLEAR, 0), hind_leg_left=rot(90) + pos(-aside, fold - CLEAR, 0),
                 beard=rot(-84), mane=rot(-102), tail=rot(-38))
    chin = size["belly"] + size["skull_up"] - down - BELLY
    # The wallow: from the belly, rolled onto the left side about the chest's lower left edge. The upper legs
    # unfold during the roll, the lower ones once the body lies on them; on the side all point away from the
    # belly, the fore a little forward, the hind a little back.
    rolling = lying | Pose(body=rot(0, 0, 45, about=edge) + pos(0, -down * 0.64, 0), front_leg_right=rot(-40), hind_leg_right=rot(40),
                           head=rot(8, 0, -10) + at(0, 1, -1), tail=rot(-10))
    side = Pose(body=rot(0, 0, 88, about=edge) + pos(0, -size["belly"], 0),
                front_leg_right=rot(18), front_leg_left=rot(12, 0, 3), hind_leg_right=rot(-18), hind_leg_left=rot(-12, 0, 3),
                head=rot(8, 0, -20) + at(0, 1, -1), beard=rot(30), mane=rot(25), tail=rot(-10, 0, -20),
                ear_right=rot(0, 0, -10), ear_left=rot(0, 0, -30))
    # The threat: head low, horns forward, tail up stiff; the right forefoot paws.
    threat = Pose(head=rot(-20) + at(0, -1, -1), tail=rot(-70), ear_right=rot(-20), ear_left=rot(-20), beard=rot(20))
    out = {
        "grazing": graze_pose(size),
        "look_down": look_down,
        "knees_bend": look_down | Pose(front_leg_right=rot(-40), front_leg_left=rot(-40)),
        "kneel": kneeling,
        "hocks": kneeling | Pose(hind_leg_right=rot(60) + pos(aside, 0, 0), hind_leg_left=rot(60) + pos(-aside, 0, 0)),
        "lying": lying,
        "awake": lying | Pose(head=rot(6)),
        "sleeping": lying | Pose(head=pos(0, -chin, 0), beard=rot(-88), ear_right=rot(0, 0, -15), ear_left=rot(0, 0, 15)),
        "front_up": Pose(front_leg_right=rot(-25), front_leg_left=rot(-45), head=rot(6), mane=rot(-20)),
        "rolling": rolling,
        "side": side,
        "threat": threat,
        "paw_up": threat | Pose(front_leg_right=rot(-6) + at(0, 1, 0)),
        "paw_back": threat | Pose(front_leg_right=rot(-20) + at(0, 0.4, 0)),   # up a little: the swung box would dip 0.37 texel
        # Attack: the horns dip, then the head drives forward on the neck and hooks up. Body and legs stay
        # the gait's (the attack plays over standing, walk, trot or run); the game moves the mob forward
        # during the drive (the card's travel), so the head itself goes forward only a little.
        "butt_low": threat | Pose(head=rot(-24) + at(0, -1, -2), neck=rot(-8) + at(0, 0, -1)),
        "hook": threat | Pose(head=rot(20) + at(0, 1, -LUNGE - 1), neck=at(0, 2, -LUNGE), tail=rot(-80), mane=rot(-12)),
        # Alert: head up, ears pricked forward, tail a little raised; held while the mob listens.
        "alert": Pose(head=rot(12) + at(0, 1, 0), ear_right=rot(20, 0, 14), ear_left=rot(20, 0, -14), tail=rot(-15), beard=rot(-8)),
    }
    return {name: Pose(**{part: move for part, move in pose.parts.items() if part not in size["without"]}) for name, pose in out.items()}


# The body per form (texels, w x h x l). pivot: the body's; belly: its underside; front: the chest's front face;
# hump: the heights and lengths of its steps, on the chest from its front back; neck_up, head_up, skull_up: the neck's underside,
# the head's pivot and the skull's underside above the belly; ear: its size, how far under the skull's top and
# behind its front; aside: texels the legs stand in from the body's sides; without: the parts the form lacks.
# The cow is smaller where whole texels allow: the hump top 26 against the bull's 29 (0.90; real
# cows reach 1.67 m at the withers, bulls 1.88 m), 14 wide against 16, the body 28 long against 30,
# on legs of the same length, so every pose fits both.
BULL = dict(pivot=(0, 18, -2), chest=(16, 14, 16), belly=11, front=-16, hump=((2, 14), (2, 8)), rump=(14, 12, 15),
            skull=(10, 10, 8), muzzle=(8, 6, 3), neck=(8, 8, 14), neck_up=3, head_up=9, skull_up=2, ear=((3, 2, 1), 6, 4),
            leg=(5, 12, 6), aside=1, tail=9, tuft=4, beard=(6, 4), mane=5, graze=(62, 45), without=())
COW = {**BULL, **dict(chest=(14, 13, 15), hump=((2, 11),), rump=(12, 11, 14), skull=(8, 9, 8), muzzle=(6, 5, 3),
                      neck=(6, 8, 13), leg=(4, 12, 6), beard=(4, 3), mane=4)}
# The calf of a few months: the back 17 high (0.59 of the bull's hump top, 0.65 of the cow's), the body
# 16 long (0.53, 0.57) and 8 wide; a larger head for the body (7 of 16 long against the bull's 11 of
# 30), longer legs for it (9 of the 17 show under the chest against 11 of 29), no hump, no mane,
# beard or tail tuft, a horn bud each side. Its legs are 10 long against 12, so its poses are the
# bull's at 10/12 (poses()).
CALF = dict(pivot=(0, 13, -1), chest=(8, 8, 8), belly=9, front=-9, hump=(), rump=(8, 7, 9), skull=(6, 6, 5),
            muzzle=(4, 3, 2), neck=(4, 6, 7), neck_up=1, head_up=5, skull_up=1, ear=((2, 2, 1), 4, 3),
            leg=(2, 10, 3), aside=1, tail=5, tuft=0, graze=(62, 45), without=HAIR)
BODY = {None: BULL, "old": BULL, "female": COW, "young": CALF}
COATS = (None, "winter")
WINTER = 2   # texels the winter coat's mane and beard are longer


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
    rump = body.add(Box("rump", size["rump"])).at((-rump_w // 2, belly, front - 1 + chest_l))

    back = belly + chest_h
    for name, (height, length) in zip(("hump", "hump_top"), size["hump"]):   # as wide as the shoulders, upright
        body.add(Box(name, (chest_w, height, length))).at((-chest_w // 2, back, front))
        back += height

    # The neck (notes 17, 18): its own part, inside the chest at rest; while grazing it slides
    # out along its slope and carries the head (graze_pose), its back end staying in the chest.
    neck_w, _, neck_l = size["neck"]
    neck = body.add(Part("neck", pivot=(0, belly + size["neck_up"] + size["neck"][1] / 2, front)))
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
        hair(body, head, size)

    for name, hip, end in (("front", chest, "front"), ("hind", rump, "back")):
        (leg_w, leg_h, leg_l), half = size["leg"], hip.size[0] // 2
        z = front + 1 if end == "front" else rump.to[2] - 1 - leg_l      # a texel in from the body's end
        leg = body.add(Part(f"{name}_leg_right", pivot=(half - size["aside"] - leg_w // 2, leg_h, z + leg_l // 2)))
        leg.add(Box(f"{name}_leg_right", size["leg"])).at((half - size["aside"] - leg_w, 0, z))
        body.add(mirror(leg))

    # The tail: a stick flat on the rump's back, the tuft a box at its end
    root, back = rump.to[1] - 1, rump.to[2]
    tail = body.add(Part("tail", pivot=(0, root, back)))
    tail.add(Box("tail", (2, size["tail"], 1))).at((-1, root - size["tail"], back))
    if size["tuft"]:
        tail.add(Box("tail_tuft", (2, size["tuft"], 2))).at((-1, root - size["tail"] - size["tuft"], back))

    POSES.clear()
    POSES.update(fit(mob, size))
    for animate in (walk, trot, run, breathe, sway, gestures, graze, alert, warn, attack, wallow, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def hair(body, head, size):
    """The hair planes: beard and mane. Each carries the winter coat's longer end, WINTER texels in the
    same plane below it, in a coat_winter_* group of its own inside the plane's part, so it swings with it
    and shows only with that coat."""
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
    # The mane hangs a little forward, clear of the swinging forelegs (note 16)
    plane(body, "mane", (size["chest"][0] - 2, size["mane"], 0), (1 - size["chest"][0] // 2, 11 - size["mane"], -16), rotation=(15, 0, 0))


def fit(mob, size):
    """The poses for the model being built: its hind hips, its chest's lower left edge and its kneel, the
    steepest up to 30 degrees that keeps the chest's lower front edge 0.75 texel above the ground."""
    chest = next(b for b in mob.boxes() if b.name == "chest")
    _, y, z = mob.part("hind_leg_right").pivot
    dy, dz, angle = chest.from_[1] - y, chest.from_[2] - z, 30
    while y + dy * np.cos(np.radians(angle)) + dz * np.sin(np.radians(angle)) < 0.75:
        angle -= 0.5
    return poses(size, (0, y, z), angle, (chest.from_[0], chest.from_[1], 0))


POSES = {}     # the poses of the model being built


def has(mob, name):
    return any(p.name == name for top in mob.parts for p in top.parts())


def scale(mob):
    """The model's legs against the bull's: 1 for the adults, 10/12 for the calf."""
    return mob.part("front_leg_right").pivot[1] / LEG


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait); the heavy head nods, hair and tail follow."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=15, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * scale(mob), surge=0.3 * scale(mob)))
    curve(anim, "head", "rotation", x=wave(2, 1.0, -0.1), y=wave(2, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(5, 1.0, -0.3))
    # Hair swings across its own surface, after the nod
    if has(mob, "beard"):
        curve(anim, "beard", "rotation", x=wave(8, 1.0, -0.25))
        curve(anim, "mane", "rotation", x=wave(3, 1.0, -0.35))


# Transverse gallop (behaviour.md, Gait): hind feet close together, then the fore feet, a flight.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
TROT = 0.7
RUN = 0.48   # seconds a gallop stride: with swing 40, near the plan's 8.2 blocks/s (#253)


def trot(mob):
    """Diagonal pairs together, the body rolling a little; the head is held still."""
    anim = mob.animation("trot", TROT, "loop")
    gait.walk(mob, anim, gait.TROT, swing=15, body=gait.body_motion(roll=1.0))
    curve(anim, "head", "rotation", x=-3)
    curve(anim, "tail", "rotation", x=-10 + wave(4, TROT, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-8 + wave(4, TROT, -0.3))
    if has(mob, "beard"):
        curve(anim, "beard", "rotation", x=10 + wave(8, TROT, -0.25))
        curve(anim, "mane", "rotation", x=wave(4, TROT, -0.35))


def calm_gallop(mob, anim, table, length, heave, body=None, **legs):
    """gait.walk with the body rising once a stride: a gallop's footfalls alone would lift it at each of them, and head
    and ears would shake with it. The legs make up the difference."""
    result = gait.walk(mob, anim, table, body=gait.body_motion(heave=heave, **(body or {})), **legs)
    heights = sorted((k[2], v[1]) for k, (v, _) in anim.keys.items() if k[:2] == ("body", "position"))
    times = np.arange(120) / 120
    waves = np.fft.rfft(np.interp(times * length, *np.array(heights, dtype=float).T))
    waves[:2] = 0
    extra = np.append(small := np.fft.irfft(waves, 120), small[0])
    anim.keys = {}
    calm = Curve(lambda t: heave(t) - 0.5 * np.interp((np.asarray(t) / length) % 1.0, np.linspace(0, 1, 121), extra))
    return gait.walk(mob, anim, table, body=gait.body_motion(heave=calm, **(body or {})), **legs)


def run(mob):
    """The gallop for chasing, fleeing and the charge's rush: the heavy front rocks, the head low and
    level, the tail up, the hair streaming back."""
    anim = mob.animation("run", RUN, "loop")
    calm_gallop(mob, anim, GALLOP, RUN, wave(0.4 * scale(mob), RUN, -0.1), swing=40, lift=1.6)
    curve(anim, "head", "rotation", x=-8 + wave(-2, RUN, -0.05))   # one slow nod a stride
    curve(anim, "tail", "rotation", x=-35 + wave(6, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-20 + wave(3, RUN, -0.15))
    if has(mob, "beard"):
        curve(anim, "beard", "rotation", x=30 + wave(8, RUN, -0.25))
        curve(anim, "mane", "rotation", x=20 + wave(5, RUN, -0.3))   # forward: the long swing reaches the mane


def breathe(mob):
    """Breathing while it stands: the barrel widens and narrows, one breath in 2 s; the parts hanging
    from the body keep their size and place, except the legs, which widen with it by a fiftieth (a
    taller swell would push the hooves into the ground). The mane sways with the breath."""
    anim = mob.animation("breathe", 2.0, "loop")
    width = 1.01 + wave(0.01, 2.0)
    curve(anim, "body", "scale", x=width)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and "leg" not in c.name):
        arm = child.pivot[0] - body.pivot[0]
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t))
        if arm:
            curve(anim, child.name, "position", x=lambda t, arm=arm: (1 / width(t) - 1) * arm)
    if has(mob, "mane"):
        curve(anim, "mane", "rotation", x=wave(1.5, 2.0, -0.1))


def sway(mob):
    """Standing at ease: the head turns slowly a little to each side and nods, the beard after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(6, 8.0))
    if has(mob, "beard"):
        curve(anim, "beard", "rotation", x=wave(2, 8.0, 0.05))


def gestures(mob):
    """Short one-shots on a part, from rest to rest; the game plays them at random on top of whatever
    the mob is doing, unless something claims the part."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, -18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.9, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.8))


def graze(mob):
    """Head down to the grass, one slow tug at it (the loop section, 1.35 to 2.75 s), then up again; the
    tug fades in as the hair arrives and out before the head lifts. Only head, neck, ears and hair
    move, so it plays over the walk: the bison steps on while it grazes."""
    p = POSES
    anim = mob.animation("graze", 4.05, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    late = {"beard": 0.15, "mane": 0.2, "ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(1.0, p["grazing"], ease="in_out", lag=late)
    t.hold(until=2.95, lag={})
    t.at(3.85, REST, ease="in_out", lag=late)
    tug = (1.15, 2.95)
    t.add("head", "rotation", x=between(wave(3, 1.4), *tug))
    if has(mob, "beard"):
        t.add("beard", "rotation", x=between(wave(4, 1.4, -0.1), *tug))
    t.write()


def alert(mob):
    """Head up, ears forward, still (the loop: it listens for as long as the game holds it), then relaxing."""
    anim = mob.animation("alert", 2.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.35, POSES["alert"], ease="out", lag={"tail": 0.1, "beard": 0.1})
    t.hold(until=1.5, lag={})
    t.at(2.0, REST, ease="in_out")
    t.write()


def warn(mob):
    """The threat: head low, tail up stiff, the right forefoot paws once (the loop section, 0.7 to 2.1 s),
    then back to rest."""
    p = POSES
    anim = mob.animation("warn", 2.9, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_left"))
    t.at(0, REST).at(0.5, p["threat"], ease="in_out", lag=LATE)
    t.at(0.7, p["threat"], lag={})
    t.at(1.05, p["paw_up"]).at(1.4, p["paw_back"], ease="in").at(1.75, p["paw_up"])
    t.at(2.1, p["threat"])
    t.at(2.7, REST, ease="in_out", lag=LATE)
    t.write()


def attack(mob):
    """The hit, a butt of head and neck alone: the horns drop, then drive forward and hook up. It plays
    over the gaits; the game carries the mob forward during the drive (the card's travel)."""
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.2, POSES["butt_low"], ease="in_out")
    t.at(0.5, POSES["hook"], ease="in", lag=LATE)                      # explodes forward, the head hooks up
    t.hold(until=0.7, lag={})
    t.at(1.3, REST, ease="in_out", lag=LATE)
    t.write()


def lie_down(t, start: float) -> float:
    """Add lying down to a timeline from `start`: a look at the spot, down onto the knees, then the
    hind end; returns when it lies on its chest. Each pair of legs starts folding before the body
    comes down onto it, so their ends never go through the ground (a leg is one box: folding it is
    the bent knee)."""
    t.at(start + 0.4, POSES["look_down"], lag={})
    t.at(start + 0.8, POSES["knees_bend"], lag={})
    t.at(start + 1.5, POSES["kneel"], ease="in", lag=LATE)          # drops onto the knees
    t.hold(until=start + 1.8, lag={})
    t.at(start + 2.1, POSES["hocks"], lag={})
    t.at(start + 2.7, POSES["lying"], ease="in", lag=LATE)                # the hind end sinks heavily
    return start + 2.7


def get_up(t, start: float) -> float:
    """Add getting up to a timeline from `start` (its last pose lying on the chest): the hind end first
    while it still kneels, then the front, the forelegs one after the other; slower than lying down,
    and each leg straightens a little after the body has made room for it. Returns when it stands."""
    t.at(start + 1.1, POSES["hocks"], ease="in_out", lag=LATE)   # hind end up first
    t.at(start + 1.6, POSES["kneel"], ease="in_out")
    t.hold(until=start + 2.0, lag={})
    t.at(start + 3.0, POSES["front_up"], ease="in_out", lag={**LATE, "front_leg_right": 0.25, "front_leg_left": 0.3})
    t.at(start + 3.6, REST, ease="in_out", lag={"front_leg_left": 0.2})
    return start + 3.8


def wallow(mob):
    """Lies down, rolls onto its left side and rubs shoulder and hump in the dust, the upper legs
    kicking (the loop section, 4.2 to 6.1 s: one rock), rolls back onto its chest and gets up."""
    anim = mob.animation("wallow", 11.5, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.15, "position": 0.01})   # so the loop section closes
    t.at(0, REST)
    lying = lie_down(t, 0)
    upper, lower = {"front_leg_right": 0.25, "hind_leg_right": 0.25}, {"front_leg_left": 0.3, "hind_leg_left": 0.3}
    body = {"body": 0.3, "neck": 0.3, "head": 0.3}
    t.at(lying + 0.5, POSES["rolling"], ease="in", lag={**LATE, **upper})   # over onto the side, the upper legs unfolding
    t.at(lying + 1.1, POSES["side"], ease="out", lag={**LATE, **lower})     # the lower legs stretch out on the ground
    t.hold(until=6.3, lag={})
    t.at(6.7, POSES["rolling"], ease="in", lag={**LATE, **body})     # the lower legs fold, then it rolls back
    t.at(7.2, POSES["lying"], ease="out", lag={**LATE, **body})
    get_up(t, 7.5)
    t.hold(until=11.5, lag={})
    # The rub: the body rocks on its shoulder, one rock in 1.9 s; the upper legs kick with it, out of
    # step; the head rubs with the body. Faded in as the lower legs arrive (4.1 s), out after
    # the loop section.
    rub = (3.9, 6.3)
    t.add("body", "rotation", z=between(wave(6, 1.9), *rub, fade=0.2), x=between(wave(3, 1.9, 0.25), *rub, fade=0.2))
    t.add("head", "rotation", z=between(wave(5, 1.9, 0.1), *rub, fade=0.2))
    t.add("front_leg_right", "rotation", x=between(wave(16, 1.9), *rub, fade=0.2))
    t.add("hind_leg_right", "rotation", x=between(wave(16, 1.9, 0.35), *rub, fade=0.2))
    t.write()


def sleep(mob):
    """Lies down as cattle do (the way in), sleeps on its folded legs with slow breathing (the
    loop section, 4.0 to 8.0 s: one breath), then the way out in three parts, one after the
    other: it wakes and looks round, gets up, slower than it lay down (the card's hurry stretch),
    and shakes from the head back."""
    anim = mob.animation("sleep", 16.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST)
    lying = lie_down(t, 0)
    t.at(lying + 0.6, POSES["sleeping"], lag=LATE)
    t.hold(until=8.4, lag={})                                          # asleep
    t.at(9.2, POSES["awake"], lag={})                     # wakes, the head comes up
    t.hold(until=10.8, lag={})                                          # and looks round
    up = get_up(t, 10.8)                                               # stands at 14.6
    t.hold(until=16.0, lag={})
    t.add("body", "scale", x=between(wave(0.015, 4.0), 3.7, 8.3))           # slow breathing, 4 s a breath
    t.add("head", "rotation", y=between(wave(12, 1.6), 9.2, 10.8))
    decay = lambda s: np.clip(1 - (s - up) / 0.9, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 1, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("beard", 16, 0.08), ("mane", 10, 0.12), ("tail", 12, 0.22)):
        if has(mob, part):
            shake = wave(amount, 0.45, -delay / 0.45)
            t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 1.3, fade=0.1))
    t.write()
