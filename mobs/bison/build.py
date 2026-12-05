"""The European bison (the main model).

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
  20 boxes.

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
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# Poses (offsets from rest). On the head +x rotation lifts the nose; on a part hanging
# below its pivot (legs, tail, hair) +x swings the lower end forward.
HIND_HIPS = (0, 13, 10)
HAIR = ("mane", "beard", "shag", "shag_right", "shag_left")

GRAZING = Pose(head=rot(-55, about=(0, 15, -16)) + pos(0, -4, 0), neck=rot(-33) + pos(0, 0, -2), beard=rot(45), mane=rot(-20), ear_right=rot(0, 0, -10), ear_left=rot(0, 0, 10))
# Wallow: down onto the chest with all legs folded under the body (forelegs back, hind legs
# forward; they cross inside the body, where nothing shows), then rolled onto the left side
# about the left lower edge of the body.
LYING = Pose(
    body=pos(0, -7, 0),
    front_leg_right=rot(-80), front_leg_left=rot(-80),
    hind_leg_right=rot(80), hind_leg_left=rot(80),
    head=rot(5) + pos(0, 1, -1), beard=rot(60), mane=rot(-40), tail=rot(-10),
)
ROLLED = LYING | Pose(body=rot(0, 0, 35, about=(-8, 4, 0)) + pos(0, -7, 0), head=rot(5, 0, -20) + pos(0, 1, -1))
# Lying down and getting up as cattle do (behaviour.md): down onto the folded forelegs first, the
# hind end still up (kneeling); getting up the other way round, hind end first.
KNEEL = Pose(
    body=rot(-23, about=HIND_HIPS),
    front_leg_right=rot(-80), front_leg_left=rot(-80),
    hind_leg_right=rot(23), hind_leg_left=rot(23),
    head=rot(18), beard=rot(60), mane=rot(-75),
)
SLEEPING = LYING | Pose(head=rot(-6) + pos(0, -1, -1), ear_right=rot(0, 0, -15), ear_left=rot(0, 0, 15), tail=rot(-25), mane=rot(-55))
# Charge: the warning (head low, horns forward, tail up stiff), the paw, then the rush.
THREAT = Pose(head=rot(-20) + pos(0, -1, -1), tail=rot(-70), ear_right=rot(-20), ear_left=rot(-20), beard=rot(20))
PAW_UP = THREAT | Pose(front_leg_right=rot(-6) + pos(0, 1, 0))
PAW_BACK = THREAT | Pose(front_leg_right=rot(-20))
GATHER = THREAT | Pose(body=pos(0, -1, 1), head=rot(-24) + pos(0, -1, -1))
LUNGE = 4   # texels forward
RUSH = THREAT | Pose(body=pos(0, 0, -LUNGE) + rot(-3), head=rot(-26) + pos(0, -1, -1), tail=rot(-80))
# Attack: the horns dip, then hook upward and forward.
DIP = THREAT | Pose(body=pos(0, -1, 0), head=rot(-30) + pos(0, -1, -2))
HOOK = THREAT | Pose(body=pos(0, 0, -2), head=rot(25) + pos(0, 1, -1), tail=rot(-80))
POSES = {"grazing": GRAZING, "lying": LYING, "rolled": ROLLED, "kneel": KNEEL, "sleeping": SLEEPING, "threat": THREAT,
         "paw_up": PAW_UP, "rush": RUSH, "dip": DIP, "hook": HOOK}


def build(variant=None):
    """The main model, or a variant: "winter" (longer mane, beard and shag, frost-pale tips) or
    "calf" (no hump, mane, beard, shag or horn tips; reddish)."""
    mob = Model("bison")
    calf, longer = variant == "calf", 2 if variant == "winter" else 0
    # The calf is slimmer from the front (note 21): chest and rump 12 wide, skull 8, muzzle 6, forelegs 4.
    chest_w, rump_w, skull_w, muzzle_w, neck_w, fore_w = (12, 12, 8, 6, 6, 4) if calf else (16, 14, 10, 8, 8, 6)
    # ... and shorter and shallower from the side (notes 22, 23), shortened at the back so head,
    # neck and poses keep their place at the chest's front.
    chest_h, chest_l, rump_h, rump_l = (11, 14, 9, 13) if calf else (14, 16, 11, 15)

    body = mob.add(Part("body", pivot=(0, 18, -2)))
    chest = body.add(Box("chest", (chest_w, chest_h, chest_l))).at((-chest_w // 2, 11, -16))
    if not calf:
        body.add(Box("hump", (14, 4, 12))).at((-7, 25, -15))
    rump = body.add(Box("rump", (rump_w, rump_h, rump_l))).at((-rump_w // 2, 12, -17 + chest_l))

    # The neck (notes 17, 18): its own part, inside the chest at rest; while grazing it tilts
    # about half as far as the head, so it fills the gap without its end leaving the chest.
    neck = body.add(Part("neck", pivot=(0, 14, -9)))
    neck.add(Box("neck", (neck_w, 8, 7))).at((-neck_w // 2, 14, -16))
    head = body.add(Part("head", pivot=(0, 20, -15)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (skull_w, 10, 8))).at((-skull_w // 2, 13, -23))
    head.add(Box("muzzle", (muzzle_w, 6, 3))).attach(skull, "front", align=["bottom"])
    half = skull_w // 2
    for side, sign in (("right", 1), ("left", -1)):
        x = half if sign > 0 else -half - 2
        head.add(Box(f"horn_{side}", (2, 2, 2))).at((x, 20, -21))
        if not calf:
            head.add(Box(f"horn_tip_{side}", (1, 2, 1))).at((x + (1 if sign > 0 else 0), 22, -21))
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).at((half, 17, -19))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))
    if not calf:
        hair(mob, body, head, longer)

    leg_d = 5 if calf else 6   # the calf's legs a texel slimmer from the side (note 24)
    for name, hip, end, size in (("front_leg", chest, "front", (fore_w, 12, leg_d)), ("hind_leg", rump, "back", (4, 13, leg_d))):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", size)).attach(hip, "bottom", align=["right", end], inset=1,
                                                         offset={**inward, "left": 1})
        if leg_d % 2:   # odd depth: the pivot on whole texels, half a texel ahead of the middle
            x, y, z = box.point("top", "front")
            leg.pivot = (x, y, z + leg_d // 2)
        else:
            leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    back = -17 + chest_l + rump_l           # the rump's back face: z 14, the calf's 10
    tail_box = tail.add(Box("tail", (2, 10, 2))).at((-1, 10, back))
    # The tuft: one hair plane across the tail's end, not a block (notes 2 and 4)
    tail.add(Box("tail_tuft", (4, 5, 0))).at((-2, 6, back + 1))
    tail.pivot = tail_box.point("top", "front")

    PRESENT.clear()
    PRESENT.update(p.name for top in mob.parts for p in top.parts())
    walk(mob)
    idle(mob)
    graze(mob)
    for animate in (trot, run, wallow, charge, attack, fall_asleep, sleep, wake_up):
        animate(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob



def hair(mob, body, head, longer=0):
    """The hair planes: beard, shag over the back and the hump's sides, mane; `longer` texels more
    for the winter coat (their top edges, the pivots, stay where they are)."""
    beard = head.add(Part("beard"))
    beard_plane = beard.add(Box("beard", (6, 4 + longer, 0))).at((-3, 9 - longer, -20))
    beard.pivot = beard_plane.point("top")

    # Hair hanging back from the hump's top edge over the back, for tufts in the texture (note 1)
    shag = body.add(Part("shag", rotation=(-45, 0, 0)))
    shag_plane = shag.add(Box("shag", (14, 6 + longer, 0))).at((-7, 23 - longer, -3))   # 6 -> 8 long (note 10), 8 -> 6 (notes 12, 13)
    shag.pivot = shag_plane.point("top")
    # Fluffier (note 10): hair hanging from the hump's side top edges, splayed out a little
    side = body.add(Part("shag_right", rotation=(0, 0, 20)))
    side_plane = side.add(Box("shag_right", (0, 5 + longer, 12))).at((7, 24 - longer, -15))
    side.pivot = side_plane.point("top")
    body.add(mirror(side))

    mane = body.add(Part("mane", rotation=(15, 0, 0)))   # hangs a little forward, clear of the swinging forelegs (note 16)
    mane_plane = mane.add(Box("mane", (14, 5 + longer, 0))).at((-7, 6 - longer, -16))
    mane.pivot = mane_plane.point("top")


LATE = {"tail": 0.15, "beard": 0.1, "mane": 0.12, "shag": 0.15, "shag_right": 0.15, "shag_left": 0.15}

# The parts the model being built has (a variant may lack some); the animations skip the others.
PRESENT = set()


def C(anim, part, channel, **axes):
    if part in PRESENT:
        curve(anim, part, channel, **axes)


def P(pose):
    return Pose(**{k: v for k, v in pose.parts.items() if k in PRESENT})


def L(lag):
    return {k: v for k, v in lag.items() if k in PRESENT}


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait); the heavy head nods, hair and tail follow."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=15, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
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


def idle(mob):
    """Standing: slow breathing, a slow look around, an ear flick, a tail swish against flies."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.0), y=1.005 + wave(0.005, 2.0))
    C(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(10, 8.0) + wave(2, 2.0, 0.3))
    C(anim, "ear_right", "rotation", x=twitch(2.7, -18), z=twitch(2.7, -10))
    C(anim, "ear_left", "rotation", x=twitch(6.1, -12))
    C(anim, "tail", "rotation", z=twitch(4.2, 25, length=0.6) + twitch(4.9, -15, length=0.5))
    C(anim, "beard", "rotation", x=wave(2, 4.0, -0.05))
    C(anim, "mane", "rotation", x=wave(1.5, 2.0, -0.1))


def graze(mob):
    """Head down to the grass, slow chewing nods, then up again."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim)
    late = {"beard": 0.15, "mane": 0.2, "ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(1.0, P(GRAZING), ease="in_out", lag=L(late))
    t.hold(until=4.9, lag={})
    t.at(5.8, REST, ease="in_out", lag=L(late))
    t.add("head", "rotation", x=between(wave(3, 0.8), 1.3, 4.7))      # chewing nods, a tug at the grass
    if "beard" in PRESENT:
        t.add("beard", "rotation", x=between(wave(4, 0.8, -0.1), 1.3, 4.7))
    t.write()


def wallow(mob):
    """Lies down, rolls onto its left side and rubs its hump in the dust, kicks, gets up."""
    anim = mob.animation("wallow", 7.0, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "beard": 0.15, "mane": 0.15, "shag": 0.2, "shag_right": 0.2, "shag_left": 0.2}
    t.at(0, REST).at(1.2, P(LYING), ease="in", lag=L(late))        # drops heavily, speeds up into the ground
    t.at(2.0, P(ROLLED), ease="in_out", lag=L(late))
    t.hold(until=5.0, lag={})
    t.at(5.8, P(LYING), ease="in_out", lag=L(late))
    t.at(6.8, REST, ease="out", lag=L(late))                     # pushes up, slows into the stance
    # Rubbing: the body rocks on its shoulder, the free legs kick.
    t.add("body", "rotation", z=between(wave(6, 0.9), 2.1, 4.9), x=between(wave(3, 0.9, 0.25), 2.1, 4.9))
    t.add("front_leg_right", "rotation", x=between(wave(15, 0.45), 2.3, 4.7))
    t.add("hind_leg_right", "rotation", x=between(wave(15, 0.45, 0.5), 2.3, 4.7))
    t.write()


def charge(mob):
    """The warning (head low, tail up, the right forefoot paws twice), then the rush: it gathers
    on its hind legs and launches forward, horns low. The hook itself is attack."""
    anim = mob.animation("charge", 2.7, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_left"))
    t.at(0, REST).at(0.5, P(THREAT), ease="in_out", lag=L(LATE))
    t.at(0.75, P(PAW_UP)).at(0.95, P(PAW_BACK), ease="in").at(1.15, P(PAW_UP)).at(1.35, P(PAW_BACK), ease="in")
    t.at(1.6, P(GATHER), lag=L(LATE))
    t.at(1.9, P(RUSH), ease="in", lag=L(LATE))                        # explodes forward
    t.at(2.5, REST, ease="out", lag=L(LATE))                           # into the run
    t.hold(until=2.7, lag={})
    t.write()


def attack(mob):
    """The hit: the horns dip, then hook upward and forward, and back."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_right", "front_leg_left"))
    quick = {p: lag / 2 for p, lag in LATE.items()}
    t.at(0, REST).at(0.3, P(DIP), lag=L(quick))
    t.at(0.5, P(HOOK), ease="in", lag=L(quick))                        # the hook, fast into the top
    t.hold(until=0.65, lag={})
    t.at(1.1, REST, lag=L(quick))
    t.hold(until=1.2, lag={})
    t.write()


# Transverse gallop (behaviour.md, Gait): hind feet close together, then the fore feet, a flight.
GALLOP = {"hind_left": (0.0, 0.35), "hind_right": (0.1, 0.35), "fore_left": (0.45, 0.35), "fore_right": (0.55, 0.35)}


def trot(mob):
    """Diagonal pairs together: the body bobs twice a cycle, the head nods less than in the walk."""
    anim = mob.animation("trot", 0.7, "loop")
    gait.walk(mob, anim, gait.TROT, swing=15, body=gait.body_motion(pitch=1.0, heave=0.3))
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
    """The gallop for chasing and fleeing: the heavy front rocks, the head low and level, the tail
    up, the hair streaming back."""
    anim = mob.animation("run", 0.6, "loop")
    gait.walk(mob, anim, GALLOP, swing=18, body=gait.body_motion(heave=0.25))   # a pitch here sinks a forefoot (0.7 texel at 1 degree)
    C(anim, "head", "rotation", x=-8 + wave(-5, 0.3, -0.05))
    C(anim, "tail", "rotation", x=-35 + wave(8, 0.3, -0.2))
    for ear in ("ear_right", "ear_left"):
        C(anim, ear, "rotation", x=-20 + wave(4, 0.3, -0.15))
    C(anim, "beard", "rotation", x=30 + wave(8, 0.3, -0.25))
    C(anim, "mane", "rotation", x=-10 + wave(5, 0.3, -0.3))
    C(anim, "shag", "rotation", x=-10 + wave(6, 0.3, -0.35))
    C(anim, "shag_right", "rotation", z=8 + wave(6, 0.6, -0.3))
    C(anim, "shag_left", "rotation", z=-8 + wave(6, 0.6, -0.35))


def fall_asleep(mob):
    """Lies down as cattle do: the front sinks onto the folded forelegs first, then the hind end
    drops and the hind legs fold under. Ends in the pose sleep starts from."""
    anim = mob.animation("fall_asleep", 3.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.4, P(REST | Pose(head=rot(-12) + pos(0, 0, -1))), lag={})       # looks down at the spot
    t.at(1.4, P(KNEEL), ease="in", lag=L(LATE))                         # drops onto the knees
    t.hold(until=1.7, lag={})
    t.at(2.6, P(LYING), ease="in", lag=L(LATE))                         # the hind end sinks heavily
    t.at(3.2, P(SLEEPING), lag=L(LATE))
    t.hold(until=3.4, lag={})
    t.write()


def sleep(mob):
    """Asleep lying on the folded legs: slow breathing, now and then an ear twitch and a tail flick."""
    anim = mob.animation("sleep", 6.0, "loop")
    t = Timeline(anim)
    t.at(0, P(SLEEPING)).hold(until=6.0)
    t.add("body", "position", y=wave(0.15, 3.0))
    t.add("head", "rotation", x=wave(1, 3.0, -0.1))
    if "ear_left" in PRESENT:
        t.add("ear_left", "rotation", x=twitch(4.2, -12))
    t.add("tail", "rotation", z=twitch(2.1, 12, length=0.5))
    t.write()


def wake_up(mob):
    """Gets up as cattle do, slower than lying down: the head comes up and looks round, the hind
    end rises first onto the hind legs while it still kneels, then the forelegs come up one after
    the other; a stretch, then a shake from the head back along the shag."""
    anim = mob.animation("wake_up", 7.0, "once")
    t = Timeline(anim)
    t.at(0, P(SLEEPING)).at(0.8, P(LYING | Pose(head=rot(6))), lag={})
    t.hold(until=1.8, lag={})
    t.at(3.0, P(KNEEL), ease="in_out", lag=L(LATE))                    # hind end up first
    t.hold(until=3.4, lag={})
    t.at(3.9, P(KNEEL | Pose(front_leg_right=rot(-20))), lag=L(LATE))    # one foreleg forward ...
    t.at(4.7, REST, ease="in_out", lag=L(LATE))                        # ... and up
    t.hold(until=5.4, lag={})
    t.at(7.0, REST, lag={})
    t.add("head", "rotation", y=between(wave(12, 1.6), 0.8, 2.4))
    decay = lambda t: np.clip(1 - (t - 5.4) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 3, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("beard", 16, 0.08), ("mane", 10, 0.12), ("shag_right", 7, 0.14),
                                ("shag_left", 7, 0.14), ("shag", 6, 0.16), ("tail", 12, 0.22)):
        if part in PRESENT:
            shake = wave(amount, 0.22, -delay / 0.22)
            t.add(part, "rotation", z=between(lambda t, s=shake: s(t) * decay(t), 5.4, 6.7, fade=0.1))
    t.write()
