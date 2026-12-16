"""The horse: the main model (the adult, chestnut). A rework of vanilla's horse: its silhouette
(a long head on a high neck, a deep barrel on long legs, a full tail) with a model of our own.

Size: card 2.2 x 1.6 x 0.7 blocks. A real horse stands about 1.55 m at the withers with a body
(point of shoulder to buttock) of about 1.6 m and a trunk about 2 m long: 25 texels at the withers,
26 for the body, 12 wide; the plains zebra (real 1.3 m) is 22 at the withers with a 22 body, so
the horse stands a little taller and longer than it, as in life.

Approach: blocky, as the style guide asks. The body two boxes (a deep chest, a slightly narrower
rump), the neck one box set at its rise, the head a skull and a muzzle, so the face slopes. Each leg
an upper box and a lower one at the knee or hock (the contributor's choice), as the moose's front
legs: the lower 1 thinner, so the forearm and gaskin read heavier than the cannon. Mane, hooves,
eyes, nostrils and the tail's hair are painted. No thigh box (it swung through the flank on the
reindeer).

Part list (texels, w x h x l):
  body                chest 12x11x14, rump 10x10x12 (y 14..25 and 15..25: one back line)
    neck              6x9x6, rising from the chest's front, leaning forward NECK_LEAN
      mane            2x9x2 on the neck's crest, standing 1 proud: streams in trot and gallop
      head            skull 6x6x7 at the poll; NECK_LEAN + HEAD_TILT nose-down
        muzzle        4x5x6 in front of the skull, flush with its bottom: the long face
        ear_right/left       2x3x1, upright on the skull's back top corners
    front_leg_right/left     4x9x4, pivot at the shoulder (y 17), the top 3 inside the chest
      front_shin_right/left  3x9x3, the knee at y 8, reaching 1 into the leg above
    hind_leg_right/left      3x9x5, pivot at the hip (y 19), the top 4 inside the rump
      hind_shin_right/left   3x11x3, the hock at y 10
    tail              4x13x2, hanging from the croup, tipped TAIL_LIFT back
  17 boxes in 15 groups: the plains zebra 17 (one box per leg plus thighs, a jaw, a tuft plane),
  the moose without its antlers 20. Vanilla's horse has about 20.

Proportion sheet (against the body length 26 = chest 14 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.5; zebra 0.55, red deer 0.52; vanilla's horse head is long
  leg 14 under the chest = 0.54 of the body length; legs / withers 14/25 = 0.56 (real 0.55-0.6)
  front knee at y 8 = 0.32 of the withers, hock at y 10 = 0.4 (real about 0.3 and 0.38)
  body 12 wide, 11 deep at the chest: zebra 8 x 9, moose 10 x 13
  withers 25, croup 25; poll about 32 with the neck raised, as vanilla's horse carries it

Signature features: the long sloping face, the high arched neck with its mane, the deep barrel on
long legs with knees and hocks, the long full tail.

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle in front):
  e . . . . e   ears on the back top corners (x 1..3 and -3..-1)
  E . . . . E   eyes on the skull's sides, 1 below its top, 2 behind its front
  . M M M M .   muzzle 4 wide (x -2..2), y 24..29 in head space, flush with the skull's bottom
  . M M M M .
  . M M M M .   nostrils painted on the muzzle's front, mouth on its bottom front row
  . M M M M .
  (head-local, before the neck's lean and the head's tilt)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -40   # the neck's top forward from upright, towards the head (note 7): rising about 50 degrees
HEAD_TILT = 0     # the head in line with the neck (note 7): the face about 40 degrees down
NECK_WIDTH, NECK_DEPTH, NECK_LENGTH = 6, 6, 9   # note 6: shorter and slimmer than 12 long and 9 deep
NECK_BASE = 21    # the neck's bottom in the chest: high, so the short neck still lifts the head
EAR_TIP = 40      # the ears back against the head's tilt, so they stand upright
TAIL_LIFT = -18   # the tail's end back from hanging straight

# Legs: (name, upper box (w, h, l) and corner, pivot, joint height, lower box (w, l) and corner x, z)
LEGS = (
    ("front", (4, 9, 4), (1, 8, -12), (3, 17, -10), 8, (3, 3), (2, -11)),
    ("hind", (3, 9, 5), (1, 10, 6), (3, 19, 8), 10, (3, 3), (1, 7)),
)
# The foal (form young): the same leg lengths under a body 4 shorter and 2 shallower, so the legs read
# very long; the legs a texel slimmer, the cannons spindly; the hind legs 4 further forward with the rump.
FOAL_LEGS = (
    ("front", (3, 10, 3), (1, 8, -12), (3, 17, -10), 8, (2, 2), (2, -11)),
    ("hind", (3, 10, 4), (1, 10, 2), (3, 19, 4), 10, (2, 2), (2, 3)),
)


def build(form=None):
    """The main model (the adult), or the form "young": the foal, with very long legs, a short body
    and a short brush of a mane and tail."""
    foal = form == "young"
    mob = Model("horse")

    body = mob.add(Part("body", pivot=(0, 20, 0)))
    if foal:
        body.add(Box("chest", (10, 9, 11))).at((-5, 16, -14))
        body.add(Box("rump", (10, 8, 10))).at((-5, 17, -3))
    else:
        body.add(Box("chest", (12, 11, 14))).at((-6, 14, -14))
        body.add(Box("rump", (10, 10, 12))).at((-5, 15, 0))

    # The neck turns about the middle of its base, so the base stays in the chest from graze to rear.
    neck = body.add(Part("neck", pivot=(0, NECK_BASE + 2, -10), rotation=(NECK_LEAN, 0, 0)))
    # 3 rows more inside the chest than show at rest: what shows when the neck slides out to graze.
    neck.add(Box("neck", (NECK_WIDTH, NECK_LENGTH + 3, NECK_DEPTH))).at((-NECK_WIDTH // 2, NECK_BASE - 3, -7 - NECK_DEPTH))
    top = NECK_BASE + NECK_LENGTH
    mane = neck.add(Part("mane", pivot=(0, top, -7)))
    mane.add(Box("mane", (2, NECK_LENGTH, 2))).at((-1, NECK_BASE, -8))   # 1 inside the neck's back, 1 proud (the foal's brush painted)

    head = neck.add(Part("head", pivot=(0, top, -11), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, 7))).at((-3, top - 3, -15))   # back on the mane: no step on the neck's top (note 8)
    muzzle = head.add(Part("muzzle", pivot=(0, top - 3, -15)))
    muzzle.add(Box("muzzle", (4, 5, 6))).at((-2, top - 3, -21))
    ear = head.add(Part("ear_right", pivot=(2, top + 2, -10), rotation=(EAR_TIP, 0, -10)))
    ear.add(Box("ear_right", (2, 3, 1))).at((1, top + 2, -10))   # one row inside the skull's top
    head.add(mirror(ear))

    for end, size, corner, pivot, joint, (sw, sl), (sx, sz) in FOAL_LEGS if foal else LEGS:
        x, y, z = corner
        leg = Part(f"{end}_leg_right", pivot=pivot)
        leg.add(Box(f"{end}_leg_right", size)).at(corner)
        shin = leg.add(Part(f"{end}_shin_right", pivot=(pivot[0], joint, pivot[2])))
        shin.add(Box(f"{end}_shin_right", (sw, joint + 1, sl))).at((sx, 0, sz))
        body.add(leg)
        body.add(mirror(leg))

    back = 8 if foal else 12   # the rump's back
    tail = body.add(Part("tail", pivot=(0, 24, back), rotation=(TAIL_LIFT, 0, 0)))
    tail.add(Box("tail", (4, 7 if foal else 13, 2))).at((-2, 17 if foal else 12, back - 1))   # its top 1 inside the rump's back

    for animate in (walk, trot, run, breathe, sway, gestures, graze, rear, leap, sleep):
        animate(mob)

    # One texture per coat of the card, for every model: the main one and the foal's (building.md).
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# --- animations (docs/mobs/animating.md) -------------------------------------------------------

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, twitch, wave

# Lateral-sequence walk (behaviour.md, Gait): touch-down and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.0, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.5, 0.42)}   # diagonal pairs
# Transverse gallop: the hind feet land one after the other, then the fore feet; the left hind first,
# as in the walk and the trot, so the legs agree while the game fades from one gait to the next.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.35, 0.28), "fore_right": (0.45, 0.28)}
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 19, 8)
# In the air the front knee folds (the hoof back, -x) and the hock flexes (the hoof forward, +x).
KNEE, HOCK = -1, 1


def in_air(table, role, bend, length):
    """A knee's bend over a gait: zero while the foot is down, so it cannot slide."""
    down_at, duty = table[role]

    def f(t):
        s = ((np.asarray(t) / length - down_at - duty) % 1.0) / (1 - duty)     # 0..1 while the foot is in the air
        return np.where(s < 1, bend * np.sin(np.pi * np.minimum(s, 1.0)) ** 2, 0.0)
    return f


def joints_in_air(anim, table, length, front, hind):
    for side in ("right", "left"):
        curve(anim, f"front_shin_{side}", "rotation", x=in_air(table, f"fore_{side}", KNEE * front, length), tolerance=0.2)
        curve(anim, f"hind_shin_{side}", "rotation", x=in_air(table, f"hind_{side}", HOCK * hind, length), tolerance=0.2)


def walk(mob):
    """Four-beat walk; the head and neck nod down as each front foot lands (twice a cycle), mane,
    ears and tail swing late."""
    length = 1.2
    anim = mob.animation("walk", length, "loop")
    result = gait.walk(mob, anim, WALK, swing=18, lift=2, body=gait.body_motion(roll=1, pitch=0.5, heave=0.2, surge=0.2))
    joints_in_air(anim, WALK, length, 30, 20)
    # Front feet land at 0.25 and 0.75 of the cycle: the nod's low point a little after each.
    curve(anim, "neck", "rotation", x=wave(3, length / 2, -0.35))
    curve(anim, "head", "rotation", x=wave(2, length / 2, -0.45))
    curve(anim, "mane", "rotation", x=wave(3, length / 2, -0.55))
    curve(anim, "tail", "rotation", z=wave(5, length, -0.2), x=wave(2, length / 2, -0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, length / 2, -0.6))
    return result


def trot(mob):
    """Diagonal pairs with a short float; the head held steady, mane and tail bounce on each beat."""
    length = 0.7
    anim = mob.animation("trot", length, "loop")
    result = gait.walk(mob, anim, TROT, swing=22, lift=3, body=gait.body_motion(heave=0.5, roll=0.5))
    joints_in_air(anim, TROT, length, 60, 40)
    curve(anim, "neck", "rotation", x=wave(1, length / 2, -0.1))
    curve(anim, "mane", "rotation", x=-6 + wave(5, length / 2, -0.25))
    curve(anim, "tail", "rotation", x=-15 + wave(6, length / 2, -0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, length / 2, -0.4))
    return result


def run(mob):
    """A gallop: the body rocks once a stride, the neck reaches and nods with it, mane and tail stream,
    ears back."""
    length = 0.53
    anim = mob.animation("run", length, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=30, lift=3,
                       body=gait.body_motion(pitch=wave(3, length, 0.1), heave=wave(0.5, length, 0.35)))
    joints_in_air(anim, GALLOP, length, 80, 50)
    curve(anim, "neck", "rotation", x=-12 + wave(6, length, 0.2))
    curve(anim, "head", "rotation", x=4 + wave(3, length, 0.3))
    curve(anim, "mane", "rotation", x=-5 + wave(4, length, 0.05))   # more lifts its root off the withers
    curve(anim, "tail", "rotation", x=-50 + wave(8, length, 0.4))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=30 + wave(4, length, 0.3), z=-10 * sign)
    return result


def breathe(mob):
    """The barrel widens and settles, one breath in 2.5 s, the parts on it keeping their size and place."""
    anim = mob.animation("breathe", 5.0, "loop")
    width, height = 1.01 + wave(0.01, 2.5), 1.003 + wave(0.003, 2.5)
    curve(anim, "body", "scale", x=width, y=height)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part)):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), y=lambda t: 1 / height(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              y=lambda t, d=arm[1]: (1 / height(t) - 1) * d)


def sway(mob):
    """At ease: the head drifts slowly a little to each side and nods, the mane with it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))
    curve(anim, "mane", "rotation", z=wave(1.5, 8.0, -0.05))


def gestures(mob):
    """An ear flicks back (+x tips the upright ear back) and out; the tail swishes to one side and back."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 25), z=twitch(0.05, 12 * out))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 28, length=0.6) + twitch(0.75, -18, length=0.5), x=twitch(0.05, -8, length=0.6))


FRONT_HIPS = (0, 17, -10)
LATE = {"mane": 0.08, "ear_right": 0.06, "ear_left": 0.06, "tail": 0.1}
EARS_BACK = Pose(ear_right=rot(-30, 0, 10), ear_left=rot(-30, 0, -10))


def legs(front, hind, front_shin=None, hind_shin=None):
    """Both sides' legs (and shins) from one move each."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    if front_shin is not None:
        right = right | Pose(front_shin_right=front_shin)
    if hind_shin is not None:
        right = right | Pose(hind_shin_right=hind_shin)
    return right | right.mirrored()


def make_poses(hind=HIND_HIPS, front=FRONT_HIPS, drop=9):
    """The action poses for a model with these hip pivots, its body lowered by `drop` lying down
    (the main model's or a form's, so the poses fit every form)."""
    # Grazing: the long neck down to the grass, the right foreleg a step forward (as horses stand to graze).
    # The short neck (note 6) reaches the grass only by sliding forward and down as it turns (its base
    # is 4 deep in the chest at rest): 7 forward keeps its base 2 deep in the chest's front (note 12)
    # and the head clear of the forelegs; muzzle at y 0.8.
    GRAZE = Pose(neck=rot(-108) + pos(0, -6, -7), head=rot(30), mane=rot(4), front_leg_right=rot(22) + pos(0, -0.5, 0))
    GRAZE_PULL = GRAZE | Pose(neck=rot(-100) + pos(0, -6, -7), head=rot(36))
    # Rearing: the body up about the hind hips, the hind legs under it, the forelegs tucked and pawing.
    REARED = (Pose(body=rot(45, about=hind), neck=rot(-20), head=rot(-10), tail=rot(-35)) | EARS_BACK
              | legs(rot(40), rot(-45), rot(-90), rot(20)))
    PAW = REARED | legs(rot(10), rot(-45), rot(-60), rot(20))
    # Bucking as it drops back: the front down, the hind legs kicking out behind.
    BUCK = (Pose(body=rot(-14, about=front), neck=rot(-10), head=rot(-10), tail=rot(-40)) | EARS_BACK
            | legs(rot(10), rot(-40), rot(0), rot(10)))
    # The jump under a rider: the game lifts the horse, so the poses only (no arc; clips/leap.md).
    GATHER = Pose(body=rot(8, about=hind), neck=rot(8), head=rot(4)) | legs(rot(10), rot(-8), rot(-30), None)
    TAKE_OFF = Pose(body=rot(20, about=hind), neck=rot(-6), tail=rot(-20)) | legs(rot(40), rot(-35), rot(-100), rot(0))
    TUCKED = Pose(body=rot(0), neck=rot(-10), head=rot(-4), tail=rot(-30)) | legs(rot(45), rot(-10), rot(-110), rot(60))
    REACH = Pose(body=rot(-12, about=front), neck=rot(6), head=rot(4), tail=rot(-25)) | legs(rot(25), rot(-30), rot(-10), rot(30))
    LAND = Pose(body=rot(-6, about=front), neck=rot(4), tail=rot(-10)) | legs(rot(5), rot(-15), rot(0), rot(10))
    # Lying down, front first: onto the knees, then the hind end sinks; legs folded under (behaviour.md).
    KNEEL = Pose(body=rot(-23, about=hind), neck=rot(14), head=rot(4)) | legs(rot(23), rot(23), rot(-95), None)
    SINK = Pose(body=rot(-10, about=hind) + pos(0, -5, 2), neck=rot(8)) | legs(rot(50), rot(40, -5, 0), rot(-130), rot(-90))
    # Lying: the forearms forward, the cannons folded back under them; the gaskins forward along the
    # belly, the cannons folded back under the hocks (a grid search over the angles for the feet on the
    # ground and the least of the folded legs inside the body).
    LYING_AWAKE = (Pose(body=pos(0, -drop, 3), neck=rot(6), head=rot(2), tail=rot(8))
                   | legs(rot(70), rot(50, -10, 0), rot(-150), rot(-120)))
    LYING = LYING_AWAKE | Pose(neck=rot(-14), head=rot(-6), ear_right=rot(-10, -20, 15), ear_left=rot(-10, 20, -15))
    STRETCH = Pose(neck=rot(14), head=rot(10)) | EARS_BACK
    return {"graze": GRAZE, "graze_pull": GRAZE_PULL, "reared": REARED, "paw": PAW, "buck": BUCK, "gather": GATHER,
            "take_off": TAKE_OFF, "tucked": TUCKED, "reach": REACH, "land": LAND, "kneel": KNEEL, "sink": SINK,
            "lying_awake": LYING_AWAKE, "lying": LYING, "stretch": STRETCH}


POSES = make_poses()


def poses_of(mob):
    hind, front = mob.part("hind_leg_right").pivot, mob.part("front_leg_right").pivot
    return make_poses((0, hind[1], hind[2]), (0, front[1], front[2]))   # the same drop: the legs are as long


CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's 0.2 degree and 0.02 texel


def graze(mob):
    """Neck down to the grass (the way in), pulls and chewing (the loop section: three pulls), up again."""
    anim = mob.animation("graze", 5.6, "once")
    P = poses_of(mob)
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(1.3, P["graze"], ease="in_out", lag=LATE)
    t.hold(until=1.5, lag={})
    for start in (1.5, 2.4, 3.3):        # a pull every 0.9 s: up in 0.55 s, down in 0.35 s
        t.at(start + 0.55, P["graze_pull"], ease="in_out").at(start + 0.9, P["graze"], ease="in_out")
    t.at(5.4, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", y=between(wave(2, 0.45), 1.5, 4.2))   # chewing
    t.write()


def rear(mob):
    """Up on the hind legs pawing (the loop section: two strikes of the forelegs), drops back into a
    buck with both hind hooves kicking out, back to rest: throwing a rider."""
    anim = mob.animation("rear", 3.4, "once")
    P = poses_of(mob)
    # Not planted: the poses turn the hind legs back against the body, so the hooves stay put while it
    # rears, and in the buck they leave the ground (planted, they were drawn out of the rump: note 13).
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.6, P["reared"], ease="out", lag=LATE)
    t.hold(until=0.8, lag={})
    for start in (0.8, 1.4):
        t.at(start + 0.3, P["paw"]).at(start + 0.6, P["reared"])
    t.at(2.35, REST, ease="in", lag=LATE)
    t.at(2.7, P["buck"], ease="out", lag=LATE).at(3.3, REST, ease="in_out", lag=LATE)
    t.write()


def leap(mob):
    """The rider's jump: gathers on the hind legs, pushes off, forelegs tucked, reaches and lands front first."""
    anim = mob.animation("leap", 1.4, "once")
    P = poses_of(mob)
    t = Timeline(anim)
    t.at(0, REST).at(0.2, P["gather"], ease="out").at(0.4, P["take_off"], ease="in", lag=LATE)
    t.at(0.7, P["tucked"], lag=LATE).at(0.9, P["reach"], lag=LATE).at(1.05, P["land"], lag=LATE).at(1.35, REST, ease="out")
    t.write()


ASLEEP_AT, WAKING_AT = 4.0, 10.0    # the loop section: two breaths of 3 s


def sleep(mob):
    """Down onto the knees, the hind end sinks, the head settles (the way in); asleep with slow
    breathing and an ear twitch (the loop section); wakes, gets up front first (the hurry stretch),
    then a stretch of the neck and a shake."""
    anim = mob.animation("sleep", 17.0, "once")
    P = poses_of(mob)
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.1, P["kneel"], lag=LATE).at(1.7, P["sink"]).at(2.3, P["lying_awake"], lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.8, P["lying"], lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    w = WAKING_AT
    t.at(w + 1.0, P["lying_awake"], lag=LATE)
    t.hold(until=w + 1.6, lag={})
    t.at(w + 2.4, P["sink"]).at(w + 3.2, P["kneel"]).at(w + 4.2, REST, lag=LATE)       # getting up: 2.6 s
    t.at(w + 4.8, P["stretch"], lag=LATE)
    t.hold(until=w + 5.3, lag={})
    t.at(w + 5.8, REST, lag=LATE)
    t.hold(until=17.0, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 3), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 4.2, -14))
    for part, size, late in (("neck", 4, 0.0), ("head", 12, 0.06), ("mane", 20, 0.12), ("ear_right", 16, 0.1), ("ear_left", 16, 0.1)):
        t.add(part, "rotation", z=between(wave(size, 0.3, -(w + 5.9 + late) / 0.3), w + 5.9, w + 7.0, fade=0.2))
    t.write()
