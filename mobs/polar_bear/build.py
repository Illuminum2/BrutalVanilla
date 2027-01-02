"""The polar bear (sea ice, the main model): a rework of vanilla's polar bear.

Note 15: the brown bear's layout (mobs/bear/build.py: chest + rump, skull + snout, ears, legs,
tail; the same part names and pivots at the same joints) about 15% larger, so its
animations carry over; with the polar bear's own features: flatter shoulders, a neck box,
a muzzle on a jaw.

Size: card 2.4 x 1.4 x 0.9 blocks -> about 38 long, 22 high, 14 wide texels. A real male is
2.4-2.6 m head and body and 1.3-1.6 m at the shoulder (Wikipedia), larger than the brown bear
(our `bear`: 16 x 21 x 34 texels); here 16 x 21 x 37: longer, the shoulders a texel above the rump
instead of two.

Part list (texels, w x h x l; the brown bear's in brackets):
  body              chest 16x11x14 (16x12x13), rump 14x10x13 (14x10x12): 1 narrower each side, 1 lower (note 17)
    neck            pivot where its top leaves the chest's front (notes 23, 24); carries the head
      neck_slope    neck 6x6x8 (4 showing, 4 back in the chest), resting 15 degrees nose down, its end inside the skull
      head          pivot at the neck-skull joint
        skull 8x7x6 (8x7x6), muzzle 4x3x3 on a jaw 4x1x2 (snout 4x4x3): the mouth line
        ear_right/left  2x2x1 each, on the skull's top corners (as the bear's)
    front_leg_right/left  6x11x6 (6x10x6): 10 below the belly as the bear's
    hind_leg_right/left   6x11x6
    tail            stub 4x3x2 (4x3x2)
  13 boxes (the brown bear has 11: without neck and jaw).

Proportion sheet (against the body length 26 = chest 14 + rump 13 - 1 overlap):
  head 9 long (skull + muzzle) = 0.35, plus the neck 4 (about 1-2 showing); brown bear 9/24 = 0.38
  head width 8 / body 16 = 0.5 (the brown bear the same)
  leg 11 high (10 below the belly) = 0.42 of the body length (brown bear 0.42); body depth 11 = 0.42
  legs 6 wide on a 16-wide body, 4 apart (as the bear's)
  back: chest top 21, rump top 20 (the brown bear's 21 and 19); head top 19, below the back

Signature features: the neck carried low, the narrower long head, a level back with no
shoulder hump, the heavy wide body on straight legs with big paws (painted).

Face (front of the skull, 8 wide x 7 high, top row first; M muzzle, E eye), as the brown bear's:
  . . . . . . . .   y 18
  . . . . . . . .   y 17
  . E . . . . E .   y 16   eyes at x -3 and +2 (columns 1 and 6), 4 apart
  . . M M M M . .   y 15   muzzle 4 wide, centred (x -2..2), rows y 13..15, 3 long
  . . M M M M . .   y 14
  . . M M M M . .   y 13
  . . J J J J . .   y 12   jaw (J) under it, 1 shorter: the mouth line
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import own_scale, REST, Pose, Timeline, between, curve, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form (texels, w x h x l). The adult is the brown bear's layout about 15% larger
# (note 15); the old bear is heavier, a wider chest and rump on the same legs; the cub is small and
# round, on short legs, with a large round head and a short muzzle. skull_up: the skull's top above
# the neck's pivot (the cub carries its head level and a little up).
ADULT = dict(
    chest=(16, 11, 14),
    rump=(14, 10, 13),               # a step smaller than the chest, so the two read apart (notes 11, 17)
    leg=(6, 11, 6),                  # every leg, 1 of it inside the body; 10 below the belly as the brown bear's
    neck=(6, 6, 4),                  # narrower than the skull, so no side lies in its plane and the lowered neck passes between the forelegs (note 18); its end 1.9 inside the skull
    drop=-15,                        # the neck's rest angle: nose down
    skull=(8, 7, 6),                 # as the brown bear's; 7 high, so the sloping neck (6.4 high across) ends inside it
    skull_up=0,
    muzzle=(4, 3, 3),                # note 12
    jaw=(4, 1, 2),
    tail=(4, 3, 2),
    eat=(-10, -26, -1.5, -3),        # eating: the body's dip, the neck's turn, and how far it slides down and out of the chest (poses())
)
OLD = {**ADULT, **dict(chest=(18, 11, 14), rump=(16, 10, 13))}   # heavier: 2 wider, the same legs and head
# The cub's neck is the adult's scaled by its legs (7/11): 6x6x4 -> 4x4x3, the same slope.
CUB = dict(chest=(10, 7, 9), rump=(10, 7, 8), leg=(4, 7, 4), neck=(4, 4, 3), drop=-15, skull=(6, 6, 5), skull_up=1,
           muzzle=(2, 2, 2), jaw=(2, 1, 1), tail=(2, 2, 2),
           eat=(-5, -14, -1.2, -4.5))   # its large head hangs lower: held higher and further out
BODY = {None: ADULT, "old": OLD, "young": CUB}

# Poses (offsets from rest), ported from the brown bear's (mobs/bear/build.py) and written for the
# adult; poses() fits them to the model being built (FIT): positions at its scale (its legs' length
# against the adult's), the body turning about its own hind hips. +x rotation tips a part's top
# backwards, so on a part hanging below its pivot it swings the lower end forward.
REAR_ANGLE = 60                     # a polar bear stands fully up to look over the ice (behaviour.md)
HALF_ANGLE = 38
FIT = {"k": 1.0, "hips": (0, 11, 9), "reach": 18, "eat": ADULT["eat"],
       "belly": 10, "paw": 6, "chin": 4.1, "out": 1.5}   # the adult's: leg scale, hind hips, hind to front hips; lying: see poses()


def poses():
    """The poses for the model being built (FIT)."""
    (dip, turn, down, out), chin = FIT["eat"], FIT["chin"]
    k, hips = FIT["k"], FIT["hips"]
    P = lambda x=0, y=0, z=0: pos(x * k, y * k, z * k)
    lunge = 3 * k                    # texels forward at the attack's slam
    # Lying (as the brown bear): the body sinks until the belly is on the ground, the legs lie flat on it
    # pointing forward, the forelegs in front, the hind legs beside the flanks, the chin on the forepaws:
    # the neck comes up level under the back's top edge and the skull is raised the rest of the way on it.
    flat = FIT["paw"] / 2 - 1        # the hips are 1 above the belly, a flat leg's middle half its width above the ground
    laid = pos(0, chin / 3, 0)
    haunch = rot(90) + pos(FIT["out"], flat, 2 * k)
    sitting = FIT["belly"] - 2 * k   # getting up, it sits first: the rump this far down, the forelegs straight
    front_angle = math.degrees(math.asin(sitting / FIT["reach"]))
    seat = rot(90 - front_angle) + pos(FIT["out"], 0, 2 * k)
    lying = Pose(
        body=pos(0, -FIT["belly"], 0),
        neck=laid + rot(14), head=rot(-14) + pos(0, chin / 3, 0),
        front_leg_right=rot(90) + pos(0, flat, 0), front_leg_left=rot(90) + pos(0, flat, 0),
        hind_leg_right=haunch, hind_leg_left=haunch.mirrored(),
        tail=rot(-15), ear_right=rot(-10), ear_left=rot(-10),
    )
    return {
        "crouch": Pose(neck=rot(10), ear_right=rot(-15), ear_left=rot(-15)),   # head down, ears back: gathering
        "reared": Pose(
            body=rot(REAR_ANGLE, about=hips),
            neck=rot(-REAR_ANGLE + 44) + P(0, -1.2, -1.5),  # the nose well up, scenting; neck and head share the
            head=rot(-14),                                  # bend, so the neck's end stays inside the chest
            hind_leg_right=rot(-REAR_ANGLE), hind_leg_left=rot(-REAR_ANGLE),   # hind legs stay upright
            front_leg_right=rot(-REAR_ANGLE + 25, 0, 4), front_leg_left=rot(-REAR_ANGLE + 28, 0, -4),  # forelegs hang
            tail=rot(-20),
        ),
        # The attack (behaviour.md): up on the hind legs with both forepaws raised, then down hard
        # with both forepaws together, the head biting forward; the hind hips stay, the body lunges.
        "half_reared": Pose(
            body=rot(HALF_ANGLE, about=hips),
            neck=rot(-HALF_ANGLE + 26) + P(0, -0.5, 0),       # clear of the chest
            hind_leg_right=rot(-HALF_ANGLE), hind_leg_left=rot(-HALF_ANGLE),
            front_leg_right=rot(-HALF_ANGLE + 62, 0, 10), front_leg_left=rot(-HALF_ANGLE + 62, 0, -10),
            ear_right=rot(-20), ear_left=rot(-20),
        ),
        "slam": Pose(
            body=pos(0, 0, -lunge),
            neck=rot(-14) + P(0, -1, -1.5),                   # the bite, forward and down
            hind_leg_right=rot(-12) + P(0, 0.45, 1.5), hind_leg_left=rot(-12) + P(0, 0.45, 1.5),
            front_leg_right=rot(-6) + P(0, 0.5, 0), front_leg_left=rot(-6) + P(0, 0.5, 0),
            ear_right=rot(-20), ear_left=rot(-20),
        ),
        # Eating at a kill: the front low, the forepaws forward holding it down, the head down to it.
        "eating": Pose(
            body=rot(dip, about=hips),                       # the front dips: the forepaws reach forward (note 22)
            neck=rot(turn) + P(0, down, out),                # the neck slides out of the chest, in front of the forelegs
            head=rot(-14),                                  # and the head bends further on it (notes 23, 24)
            front_leg_right=rot(14 - dip), front_leg_left=rot(14 - dip),
            ear_right=rot(-6), ear_left=rot(-6),
        ),
        # Sleep (behaviour.md): on the belly, all four legs forward, the chin on the forepaws.
        "lying": lying,
        "sleeping": lying | Pose(ear_right=rot(-18, 0, -8), ear_left=rot(-18, 0, 8)),
        "lying_down": REST.blend(lying, 0.5) | Pose(neck=rot(10) + pos(0, chin / 6, 0), head=rot(-12)),
        "awake": lying | Pose(neck=laid + rot(17), head=rot(-10) + pos(0, chin / 3, 0)),
        # Getting up: the forelegs straight under the front first, the body turned about the hind hips.
        "front_up": Pose(
            body=rot(front_angle, about=hips) + pos(0, -sitting, 0),
            neck=rot(-front_angle + 14) + P(0, -0.5, 0), head=rot(-8),
            front_leg_right=rot(-front_angle), front_leg_left=rot(-front_angle),
            hind_leg_right=seat, hind_leg_left=seat.mirrored(),
            tail=rot(-10),
        ),
        "stretch": Pose(
            body=rot(-1.5, about=hips),
            neck=rot(16) + P(0, 1, -0.5),
            front_leg_right=rot(28), front_leg_left=rot(28),
            ear_right=rot(-8), ear_left=rot(-8), tail=rot(15),
        ),
    }


POSES = poses()   # the adult's, for preview --pose and measure --pose
PZ = dict(POSES)  # the poses of the model being built


def build(form=None):
    mob = Model("polar_bear")
    d = BODY[form]
    cl, rl = d["chest"][2], d["rump"][2]
    belly = d["leg"][1] - 1
    front = -((cl + rl - 1) // 2)
    top = belly + d["chest"][1]

    body = mob.add(Part("body", pivot=(0, belly + round(5 * d["leg"][1] / ADULT["leg"][1]), 0)))
    chest = body.add(Box("chest", d["chest"])).at((-d["chest"][0] // 2, belly, front))
    rump = body.add(Box("rump", d["rump"])).attach(chest, "back", align=["bottom"], inset=1)

    # The neck (notes 23, 24): one box, its own part on the body, carrying the head. It turns about
    # the point where its top leaves the chest's front, so its back end swings down into the chest and
    # never opens a gap there; the head turns on it about the neck-skull joint. Every animation turns
    # the neck with the head on it (as the head alone turned before); eating bends both, the neck less.
    neck_pivot = (0, top - 2, front + 1)                       # the slope's pivot
    neck = body.add(Part("neck", pivot=(0, top - 3, front)))
    slope = neck.add(Part("neck_slope", pivot=neck_pivot, rotation=(d["drop"], 0, 0)))
    nw, nh, nl = d["neck"]
    # 4 longer than it shows, back into the chest: its end stays inside when the neck turns down or slides out to eat
    slope.add(Box("neck", (nw, nh, nl + 4))).at((-nw // 2, neck_pivot[1] - nh, neck_pivot[2] - nl))
    head = neck.add(Part("head", pivot=(0, top - 4, front - 2)))  # the neck-skull joint, inside both
    # The adult's neck meets the skull's back at y 12.3..18.5, inside its 12..19; lowest corner 12.16 (notes 4, 5, 7).
    sw, sh, sl = d["skull"]
    skull = head.add(Box("skull", d["skull"])).at((-sw // 2, neck_pivot[1] - sh + d["skull_up"], front - 1 - sl))
    head.add(Box("muzzle", d["muzzle"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    head.add(Box("jaw", d["jaw"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, hip, end in (("front_leg", chest, "front"), ("hind_leg", rump, "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", d["leg"])).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", d["tail"])).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front")

    _, hy, hz = mob.part("hind_leg_right").pivot
    FIT.update(k=d["leg"][1] / ADULT["leg"][1], hips=(0, hy, hz), reach=hz - mob.part("front_leg_right").pivot[2],
               eat=d["eat"], belly=belly, paw=d["leg"][0],
               chin=d["leg"][0] + 0.1 - (skull.point("front", "bottom")[1] - belly),
               out=(d["chest"][0] - d["rump"][0]) / 2 + 0.5)
    PZ.clear()
    PZ.update(poses())

    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    sniff(mob)
    swim(mob)
    shake(mob)
    rear(mob)
    attack(mob)
    eat_ground(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form, scale=FIT["k"]))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form, scale=FIT["k"]))
    return mob



CLOSE = {"rotation": 0.1, "position": 0.01}   # fitted this closely, a loop section's two ends meet


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait), the rolling gait: the body rolls toward the
    planted side and dips onto each front footfall; the tool solves the legs under it."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=14, body=gait.body_motion(roll=2.0, pitch=1.0, heave=0.3 * FIT["k"], surge=0.3 * FIT["k"]))
    # The low head nods and swings once a cycle; ears and tail follow later and smaller.
    curve(anim, "neck", "rotation", x=wave(2, 1.0, -0.1), y=wave(5, 1.0, -0.05), z=wave(1.5, 1.0, 0.05))
    curve(anim, "tail", "rotation", x=wave(3, 1.0, -0.25), y=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 1.0, -0.3))


# Transverse gallop (behaviour.md, Gait): the hind feet close together, then the fore feet, a
# flight; it begins with the left hind foot like the walk.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.42  # seconds a gallop stride: with swing 36, near the plan's 7.3 blocks/s (#253)


def run(mob):
    """A short heavy gallop, head low and stretched: the body heaves, the neck holds the head
    against it; ears and tail rock once a stride."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=36, body=gait.body_motion(heave=0.2 * FIT["k"]))
    curve(anim, "neck", "rotation", x=-6 + wave(1.5, RUN, -0.05))
    curve(anim, "tail", "rotation", x=10 + wave(5, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-18 + wave(3, RUN, -0.15))


def breathe(mob):
    """Standing: the barrel widens and settles, one breath in 2.5 s, height a third of the width."""
    anim = mob.animation("breathe", 2.5, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.0033 + wave(0.0033, 2.5))


def sway(mob):
    """Standing at ease: the low head drifts side to side on the neck and nods a little."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "neck", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(6, 8.0))


def sniff(mob):
    """The gesture (behaviour.md): the nose lifts into the wind once; its keenest sense.
    1.1 s, rest to rest."""
    anim = mob.animation("sniff", 1.1, "once")
    lift = lambda s: 9 * np.sin(np.pi * np.clip(s / 1.1, 0, 1)) ** 2
    curve(anim, "neck", "rotation", x=lift)


SWIM_PERIOD = 0.57   # seconds a stroke cycle (both forepaws): the plan's 2.6 blocks/s (#253)


def swim(mob):
    """Swimming (behaviour.md): the big forepaws stroke in turn, reaching forward and pulling back,
    the hind legs trailing together straight back as rudders; the body low and level, the head
    held up out of the water, rolling a little with each stroke."""
    anim = mob.animation("swim", SWIM_PERIOD, "loop")
    curve(anim, "body", "rotation", x=2, z=wave(2, SWIM_PERIOD, -0.3))
    curve(anim, "neck", "rotation", x=10 + wave(1, SWIM_PERIOD, -0.2))
    for leg, phase in (("front_leg_left", 0.0), ("front_leg_right", 0.5)):
        curve(anim, leg, "rotation", x=12 + wave(32, SWIM_PERIOD, -phase))
    for leg, sign in (("hind_leg_right", 1), ("hind_leg_left", -1)):
        curve(anim, leg, "rotation", x=-50 + wave(4, SWIM_PERIOD, -0.3), z=sign * 3)
    curve(anim, "tail", "rotation", x=-12 + wave(3, SWIM_PERIOD, -0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-12 + wave(3, SWIM_PERIOD, -0.35))


def shaking(t, start, length=1.3, body=4):
    """A shake from the head back to the tail: each part twists side to side, later the further back,
    dying away over `length` seconds."""
    decay = lambda s: np.clip(1 - (s - start) / (length - 0.2), 0, 1)
    for part, amount, delay in (("neck", 14, 0.0), ("body", body, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("tail", 12, 0.22)):
        shake_wave = wave(amount, 0.32, -(start + delay) / 0.32)
        t.add(part, "rotation", z=between(lambda s, f=shake_wave: f(s) * decay(s), start, start + length, fade=0.1))


def shake(mob):
    """Climbing out of water (behaviour.md): feet planted wide, a hard twisting shake from the head
    back to the rump, water flying; then it stands."""
    anim = mob.animation("shake", 1.8, "once")
    t = Timeline(anim, planted=("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.2, PZ["crouch"]).at(0.35, REST).hold(until=1.8, lag={})
    shaking(t, 0.3, length=1.3)
    t.write()


def bump(amount, start, end):
    """One movement out and back between two moments."""
    return lambda s: amount * np.sin(np.pi * np.clip((np.asarray(s) - start) / (end - start), 0, 1)) ** 2


def rear(mob):
    """Up on the hind legs to look and scent over the ice, or to threaten: gather, rise, hold
    scenting the air (the loop section holds one slow sniff, 1.25 to 2.45 s), drop back heavily. The game turns the head to look."""
    anim = mob.animation("rear", 3.1, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.3, PZ["crouch"])
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15}
    t.at(1.0, PZ["reared"], ease="in_out", lag=late)
    t.hold(until=2.5, lag={})
    t.at(2.95, REST, ease="in", lag=late)   # falls: speeds up into the ground
    t.add("neck", "rotation", x=bump(4, 1.3, 2.4))     # the nose lifts into the wind once
    t.write()


def attack(mob):
    """Defending its cub: gather, rise onto the hind legs with both forepaws up, come down hard and
    forward on both together with a bite, then back to the stance."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    late = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.1}
    t.at(0, REST).at(0.2, PZ["crouch"])
    t.at(0.5, PZ["half_reared"], ease="in_out", lag=late)
    t.at(0.68, PZ["slam"], ease="in", lag=late)       # falls onto the forepaws
    t.hold(until=0.85, lag={})
    t.at(1.25, REST, ease="in_out", lag=late)
    t.write()


def eat_ground(mob):
    """Down to the kill, held between the forepaws: a tearing jerk of the head, up and to the side,
    then chewing nods (the loop section, 1.2 to 2.8 s, one tear), then up again."""
    anim = mob.animation("eat_ground", 3.8, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), ground=True, tolerance=CLOSE)
    late = {"ear_right": 0.08, "ear_left": 0.08}
    t.at(0, REST).at(0.8, PZ["eating"], lag=late)
    t.hold(until=2.9, lag={})
    t.at(3.6, REST, lag=late)
    t.add("neck", "rotation", x=lambda s: bump(7, 1.3, 1.9)(s) + bump(-2, 2.0, 2.35)(s) + bump(-2, 2.35, 2.7)(s),
          y=bump(6, 1.3, 1.9))
    t.write()


def sleep(mob):
    """Lies down on its belly, the muzzle on the forepaws (the way in), sleeps breathing slowly with
    an ear twitch (the loop section), then wakes and looks round, gets up front first (the card's
    hurry stretch), stretches the forelegs with a yawn, and shakes."""
    anim = mob.animation("sleep", 19.3, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    late = {"neck": 0.1, "ear_right": 0.15, "ear_left": 0.15, "tail": 0.2}
    t.at(0, REST)
    t.at(1.4, PZ["lying_down"], lag=late)
    t.at(2.6, PZ["lying"], ease="in", lag=late)                               # the weight drops onto the belly
    t.at(3.4, PZ["sleeping"], lag=late)
    asleep = (3.6, 9.9)                                                 # the loop section 3.75 to 9.75 s inside
    t.hold(until=asleep[1], lag={})
    wake = 10.7
    t.at(wake, PZ["awake"], lag={})        # wakes, the head comes up
    t.hold(until=12.3, lag={})                                          # and looks round
    t.at(13.9, PZ["front_up"], lag=late)                                       # up in front first
    t.at(15.3, REST, lag=late)                                           # then the rump: it stands
    t.hold(until=15.6, lag={})
    t.at(16.5, PZ["stretch"], lag=late)                                        # the stretch and the yawn
    t.hold(until=17.1, lag={})
    t.at(17.7, REST, lag=late)
    t.hold(until=19.3, lag={})
    t.add("body", "scale", x=between(wave(0.015, 3.0), *asleep))             # slow breathing, 3 s a breath
    t.add("neck", "rotation", x=between(wave(1, 3.0, -0.1), *asleep),
          y=between(wave(12, 1.6, -wake / 1.6), wake, 12.3))
    t.add("ear_left", "rotation", x=twitch(6.6, -12))
    shaking(t, 18.0)
    t.write()

