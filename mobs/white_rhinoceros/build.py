"""The white rhinoceros: the main model, and its old form.

Size: card 3.2 x 1.7 x 1.2 blocks -> about 51 long, 26 high, 18 wide texels.

Approach: blocky, as the style guide asks: two boxes for the body, one for each leg; the skin folds,
wrinkles, toenails and ear tips are painted. One build with the woolly rhinoceros
(mobs/woolly_rhinoceros/build.py), which has a hump and a longer horn.

Part list (texels, w x h x l):
  body              chest 18x18x16, 2 above the rump: the high shoulders; rump 18x16x18 (BODY)
    head            neck 14x12x9 (a texel over the skull, behind the ears), skull 12x12x8, muzzle 10x8x3,
                    rear horn 2x4x3 (HEAD)
      horn          the long front horn: a base 4x5x4 and the tip on it, bent back 2x7x2 (HORN; OLD_HORN)
      ear_right/left  3x4x1; the opening and the dark tip are painted
    front_leg_right/left, hind_leg_right/left   7x12x8 each, 4 of it inside the body; nails painted
    tail            2x10x2 and a tuft 2x3x3, leaning back off the rump (TAIL_LEAN)
  16 boxes.

Proportion sheet (body 34 long, z -16..18):
  body 16 deep (y 8..24), the chest to 26; 18 wide
  legs 8 showing under the belly = 0.31
  head 0.67 of the body's length with the neck; vanilla cow 0.33: the rhino's long head

Signature features: the long low head with two horns, the barrel body with high shoulders
on short pillar legs, the tube ears.

Face (head-local, before the tilt). Front of the muzzle, x -5..5, top row first (N nostril):
  . . . H H H H . . .   y 21..22   the front horn's base, filling the step to the skull's top
  . . . . . . . . . .   y 18..20
  N N . . . . . . N N   y 16..17   nostrils at the lips' outer corners
  . . . . . . . . . .   y 15
  - - - - - - - - - -   y 14       the mouth line
  . . . . . . . . . .   y 13       the lower lip
Side: the eye on the skull's side near its front (z -27..-25, y 19..21), below the rear horn.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 18, 8, 26, -16, 0),
    ("rump", 18, 8, 24, 0, 18),
)

# The head, built straight along -z and tilted HEAD_TILT (nose down) about the neck pivot.
# Head-local: (name, width, y bottom, y top, z front, z back), centred on x = 0.
HEAD_TILT = -30
NECK = (0, 17, -14)
HEAD = (
    ("neck", 14, 12, 24, -20, -11),            # its back inside the chest: the head lifts without a gap
    ("skull", 12, 11, 23, -28, -20),
    ("muzzle", 10, 13, 21, -31, -28),          # the broad square lip
)
REAR_HORN = ((2, 4, 3), (-1, 23, -27))       # its size and place, head-local; a part of its own, as it is no muzzle
# The front horn, two boxes: the base, leaning forward, and the tip on it, bent back:
# (base w x h x l, tip w x h x l).
HORN_AT, HORN_LEAN, HORN_BEND = (0, 21, -30), -12, 20
HORN = ((4, 5, 4), (2, 7, 2))
OLD_HORN = ((4, 6, 4), (2, 11, 2))        # the old form's: longer
# Every leg one box (w x h x l), its hip at HIP above the ground, the belly BELLY above it.
LEG, HIP, BELLY = (7, 12, 8), 12, 8
TAIL_LEAN = -14              # degrees the hanging tail stands back, so that it is clear of the rump


def folded(angle, hip=HIP - BELLY, out=0, lean=0):
    """A leg turned to `angle` from upright (`lean` of it is the body's) that lies on the ground: moved up
    or down so its lowest corner is there, with its hip `hip` above the ground, and `out` to the side."""
    a = np.radians(abs(angle))
    return rot(angle - lean) + pos(out, LEG[1] * np.cos(a) + LEG[2] / 2 * np.sin(a) - hip, 0)


# Poses (offsets from rest). +x lifts the nose; on a part hanging below its pivot (legs, tail)
# it swings the lower end forward; +z lifts the right side.
HIND_HIPS = (0, 12, 10)
LEFT_EDGE = (-9, 8, 0)      # the lower left edge of chest and rump: the wallow rolls over it
_EARS_FORWARD = Pose(ear_right=rot(-18, 0, 8), ear_left=rot(-18, 0, -8))
_EARS_BACK = Pose(ear_right=rot(35), ear_left=rot(35))
# Grazing: the head reaches forward as it goes down, so the lips crop the grass well in front of the forefeet.
GRAZING = Pose(head=rot(-19) + pos(0, -1.2, -1.5), ear_right=rot(10), ear_left=rot(10))
# Alert: the head up, ears pricked, the tail curled up. No turn of the head: the game turns it
# towards the noise.
ALERT = Pose(head=rot(28), tail=rot(-86)) | _EARS_FORWARD
SNORT = ALERT | Pose(head=rot(19))
# The threat: head low with the horn forward, ears back, the tail up; a forefoot stamps.
THREAT = Pose(head=rot(-10), tail=rot(-96)) | _EARS_BACK
STAMP = THREAT | Pose(front_leg_right=rot(22) + pos(0, 2, 0))
TOSS = Pose(head=rot(32), tail=rot(-96), ear_right=rot(0), ear_left=rot(0))   # ears up, clear of the chest
# Lying down: onto the knees, down until the belly is on the ground; up again in front first. The forelegs
# fold wholly under the chest, the hind legs lie forward beside the flanks.
HAUNCH = folded(90, out=2)
KNEE = folded(-85, hip=6.4, lean=-18)
KNEEL = Pose(body=rot(-18, about=HIND_HIPS), hind_leg_right=rot(18), hind_leg_left=rot(18),
             front_leg_right=KNEE, front_leg_left=KNEE, head=rot(38))
LYING = Pose(body=pos(0, -BELLY, 0), front_leg_right=folded(-90), front_leg_left=folded(-90),
             hind_leg_right=HAUNCH, hind_leg_left=HAUNCH.mirrored(), head=rot(18), tail=rot(-6))
ASLEEP = LYING | Pose(head=rot(15.5))                 # the chin on the ground
RISE = 3                                            # sitting up tips the end of the rump down by this much
SEAT = folded(82, hip=HIP - BELLY + RISE, out=2, lean=22)
SITTING = Pose(body=rot(22, about=HIND_HIPS) + pos(0, RISE - BELLY, 0), front_leg_right=folded(0, hip=10.7 + RISE, lean=22),
               front_leg_left=folded(0, hip=10.7 + RISE, lean=22), hind_leg_right=SEAT, hind_leg_left=SEAT.mirrored(),
               head=rot(-5), tail=rot(-50))         # up in front first
# Wallow: from the belly over the lower left edge onto the left side. The upper (right) legs unfold
# during the roll, the lower ones once the body lies on its side; there all four point away from
# the belly, nearly straight, the fore a little forward, the hind a little back, and the head
# and the tail sink to the ground.
ROLLING = LYING | Pose(body=rot(0, 0, 45, about=LEFT_EDGE) + pos(0, -BELLY, 0),
                       front_leg_right=rot(-40), hind_leg_right=rot(40))
SIDE = Pose(body=rot(0, 0, 88, about=LEFT_EDGE) + pos(0, -BELLY, 0),
            front_leg_right=rot(15, 0, -6), hind_leg_right=rot(-15, 0, -6),
            front_leg_left=rot(10, 0, 3), hind_leg_left=rot(-10, 0, 3),
            head=rot(13, 10, 0), tail=rot(-10, 0, -30))
POSES = {"grazing": GRAZING, "alert": ALERT, "threat": THREAT, "stamp": STAMP, "toss": TOSS,
         "kneel": KNEEL, "lying": LYING, "asleep": ASLEEP, "rolling": ROLLING, "side": SIDE, "sitting": SITTING}


def leg(end, z):
    """A leg on the right side: one box, a texel inside the body's side, its top well inside the body."""
    part = Part(f"{end}_leg_right", pivot=(4, HIP, z))
    part.add(Box(f"{end}_leg_right", LEG)).at((1, 0, z - LEG[2] // 2))
    return part


def build(form=None):
    mob = Model("white_rhinoceros")

    body = mob.add(Part("body", pivot=(0, 17, 2)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK, rotation=(HEAD_TILT, 0, 0)))
    for name, w, y0, y1, z0, z1 in HEAD:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    rear = head.add(Part("rear_horn", pivot=(0, 23, -25)))
    rear.add(Box("rear_horn", REAR_HORN[0])).at(REAR_HORN[1])

    base, tip = OLD_HORN if form == "old" else HORN
    x, y, z = HORN_AT
    horn = head.add(Part("horn", pivot=HORN_AT, rotation=(HORN_LEAN, 0, 0)))
    horn.add(Box("horn_1", base)).at((-base[0] // 2, y, z - 2))
    bend = horn.add(Part("horn_tip", pivot=(0, y + base[1] - 1, z), rotation=(HORN_BEND, 0, 0)))
    bend.add(Box("horn_2", tip)).at((-tip[0] // 2, y + base[1] - 1, z - 1))

    # +40 undoes the head's tilt and leans the ear back 10.
    ear = head.add(Part("ear_right", pivot=(4, 24, -19), rotation=(40, 0, -15)))
    ear.add(Box("ear_right", (3, 4, 1))).at((3, 24, -20))
    head.add(mirror(ear))

    for end, z in (("front", -8), ("hind", 10)):
        right = body.add(leg(end, z))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 23, 17), rotation=(TAIL_LEAN, 0, 0)))
    tail.add(Box("tail", (2, 10, 2))).at((-1, 13, 17))
    tail.add(Box("tail_tuft", (2, 3, 3))).at((-1, 10, 17))

    for animate in (walk, trot, run, breathe, sway, gestures, graze, alert, warn, attack, wallow, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Lateral sequence, a heavy animal's long stance (behaviour.md, Gait): (touchdown, duty).
GAIT = {"hind_left": (0.0, 0.7), "fore_left": (0.22, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.72, 0.7)}


def walk(mob):
    """Slow and heavy: the body rolls and dips under the planted legs, the head nods and swings
    once a stride, ears and tail follow late."""
    anim = mob.animation("walk", 1.2, "loop")
    gait.walk(mob, anim, GAIT, swing=15, body=gait.body_motion(roll=1.5, pitch=0.8, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.8, 1.2, -0.1), y=wave(2, 1.2, -0.05))
    curve(anim, "tail", "rotation", x=-4, z=wave(7, 1.2, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 1.2, -0.3))


def trot(mob):
    """Hurrying: diagonal pairs, the head held a little up and the tail curled over the rump."""
    anim = mob.animation("trot", 0.8, "loop")
    gait.walk(mob, anim, gait.TROT, swing=17, body=gait.body_motion(heave=0.4, pitch=0.5))
    curve(anim, "head", "rotation", x=4 + wave(1.2, 0.8, -0.1))
    curve(anim, "tail", "rotation", x=-81 + wave(5, 0.8, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.8, -0.25))


# A gallop: the hind feet close together, then the fore feet; like every gait here it begins with
# the left hind foot. The order is from memory, not footage.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.12, 0.28), "fore_left": (0.48, 0.28), "fore_right": (0.6, 0.28)}
RUN = 0.41   # seconds a gallop stride: with swing 33, near the plan's 7.8 blocks/s (#253)


def run(mob):
    """The gallop, for chasing, fleeing and the rush of a charge: the neck holds the heavy head
    against the body's heave, with one small nod a stride; the ears back, the tail curled up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=33, body=gait.body_motion(heave=0.2, pitch=0.3))
    curve(anim, "head", "rotation", x=wave(1.5, RUN, -0.05))
    curve(anim, "tail", "rotation", x=-91 + wave(5, RUN, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=28 + wave(3, RUN, -0.15))


def breathe(mob):
    """Breathing, on top of standing and of everything that leaves the body alone: the barrel
    widens and settles, one breath in 2.5 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 2.5, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))      # 0 to 2 % wider, 0.6 % taller


def sway(mob):
    """At ease: the low head drifts slowly a little to each side and nods (the guide's figures for
    a large mob, the owner's choice on the page)."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(6, 8.0))


def gestures(mob):
    """Short one-shots of one part, from rest to rest; the game plays them at random on top of
    whatever the mob does, unless an action claims the part."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 15), z=twitch(0.05, 10 * out))   # back and out
    anim = mob.animation("tail_swish", 1.0, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 24, length=0.9))


def graze(mob):
    """Lips to the grass, a slow sweep from side to side with one cropping nod (the loop section), then up again. Only the head and the ears move, so it plays over the walk."""
    anim = mob.animation("graze", 6.7, "once")
    t = Timeline(anim)
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(1.2, GRAZING, ease="in_out", lag=late)
    t.hold(until=5.4, lag={})
    t.at(6.4, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(1.5 + wave(1.5, 3.2), 1.2, 5.4), y=between(wave(7, 3.2), 1.2, 5.4))
    t.write()


def alert(mob):
    """The head comes up, ears forward, tail curled up; a snort, then still (the loop section:
    it listens for as long as the game holds it, 1.25 to 2.25 s) and relaxing."""
    anim = mob.animation("alert", 3.25, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "ear_right": -0.05, "ear_left": 0.0}
    t.at(0, REST).at(0.5, ALERT, ease="overshoot", amount=0.06, lag=late)
    t.at(0.9, ALERT).at(1.0, SNORT).at(1.2, ALERT)
    t.hold(until=2.35, lag={})
    t.at(3.05, REST, ease="in_out", lag={"tail": 0.15})
    t.write()


def warn(mob):
    """The threat before a charge: head low, ears back, the tail up, a snort (the way in); the
    right forefoot stamps and it snorts (the loop section, 0.95 to 2.05 s); back to rest. The rush is the run, the hit the attack."""
    anim = mob.animation("warn", 2.85, "once")
    t = Timeline(anim, tolerance={"position": 0.01})                 # so the loop section closes
    late = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.05}
    t.at(0, REST).at(0.5, THREAT, ease="in_out", lag=late)
    t.hold(until=0.95, lag={})
    t.at(1.25, STAMP).at(1.4, THREAT, ease="in")
    t.hold(until=2.05, lag={})
    t.at(2.65, REST, ease="in_out", lag=late)
    for snort in (0.55, 1.5):
        t.add("head", "rotation", x=twitch(snort, 9, length=0.35))
    t.write()


# Fast, rough motion needs no half-degree fit: fewer keys, a quicker build.
LOOSE = {"rotation": 1.5, "position": 0.12}


def attack(mob):
    """The horn toss: the head drops under the target and hooks up hard. Head, ears and tail only,
    so it plays over standing and every gait."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.28, THREAT, ease="out")
    t.at(0.48, TOSS, ease="overshoot", amount=0.1)                   # the hit lands here (the card's mark)
    t.hold(until=0.62, lag={})
    t.at(1.05, REST, ease="in_out", lag={"tail": 0.1})
    t.write()


LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
# The loop sections must close within check's 0.2 degree and 0.02 texel
CLOSE = {"rotation": 0.15, "position": 0.01}


def wallow(mob):
    """Down on its knees, onto the belly, over onto the left side with the legs stretched out; it
    lies there and rubs a little, the upper legs kicking (the loop section: one rock); back onto
    the belly and up front first."""
    anim = mob.animation("wallow", 8.4, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    upper, lower = {"front_leg_right": 0.2, "hind_leg_right": 0.2}, {"front_leg_left": 0.3, "hind_leg_left": 0.3}
    t.at(0, REST).at(1.0, KNEEL, ease="in_out", lag=LATE)
    t.at(1.9, LYING, ease="in", lag=LATE)
    t.at(2.4, ROLLING, ease="in", lag={**LATE, **upper})             # over the edge, the upper legs unfolding
    t.at(3.0, SIDE, ease="out", lag={**LATE, **lower})               # the lower legs stretch out on the ground
    t.hold(until=5.2, lag={})
    turning = {"body": 0.2, "head": 0.2}                             # the lower legs fold, then it rolls back
    t.at(5.65, ROLLING, ease="in", lag={**LATE, **turning})
    t.at(6.1, LYING, ease="out", lag={**LATE, **turning})
    t.at(7.1, SITTING, ease="in_out", lag=LATE)
    t.at(8.2, REST, ease="out", lag=LATE)
    # The rub: the body rocks on its side, one rock in 1.2 s; the upper legs kick once a rock, out of step.
    rub = (3.3, 5.1)
    t.add("body", "rotation", z=between(wave(5, 1.2), *rub, fade=0.2), x=between(wave(1.5, 1.2, 0.25), *rub, fade=0.2))
    t.add("front_leg_right", "rotation", x=between(wave(12, 1.2), *rub, fade=0.2))
    t.add("hind_leg_right", "rotation", x=between(wave(12, 1.2, 0.35), *rub, fade=0.2))
    t.write()


ASLEEP_AT, WAKING_AT = 2.9, 10.9      # the loop section: two breaths of 4 s, once everything lies


def sleep(mob):
    """Onto its knees, down on the belly, the chin to the ground (the way in); asleep with slow
    breathing and an ear flick (the loop section); then unhurried: the head lifts and looks round,
    up in front first, then the rump (the card's hurry stretch), a pause, and a shake of the head
    with the ears flapping."""
    anim = mob.animation("sleep", WAKING_AT + 8.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.4, KNEEL, ease="in_out", lag=LATE)
    t.at(2.66, ASLEEP, ease="in", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 1.0, LYING | Pose(head=rot(25)), ease="in_out")
    t.hold(until=WAKING_AT + 2.4, lag={})
    t.at(WAKING_AT + 4.0, SITTING, ease="in_out", lag=LATE)
    t.at(WAKING_AT + 5.8, REST, ease="out", lag=LATE)
    t.hold(until=WAKING_AT + 8.0, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 4), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s),
          y=between(wave(14, 1.4, -WAKING_AT / 1.4), WAKING_AT + 1.0, WAKING_AT + 2.4))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 5.2, -16))
    for part, amount, delay in (("head", 11, 0.0), ("ear_right", 24, 0.08), ("ear_left", 24, 0.08)):
        t.add(part, "rotation", z=between(wave(amount, 0.28, -(WAKING_AT + delay) / 0.28), WAKING_AT + 6.5, WAKING_AT + 7.6, fade=0.3))
    t.write()
