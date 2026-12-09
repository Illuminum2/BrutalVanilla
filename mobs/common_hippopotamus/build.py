"""The common hippopotamus: the main model.

Size: 3.4 x 1.5 x 1.35 blocks (agreed on the page; the card's 4 x 1.6 would outsize the heavier
white rhinoceros, 3.45 x 1.69 x 1.25) -> 54 long, 24 high, 22 wide texels.

Approach: blocky, as the style guide asks. A barrel of two boxes on four short pillar legs, a
big square head of three boxes with its lower jaw as a part of its own (the yawn, the bite,
chewing), and the "periscope" eyes and small ears on top. Skin folds, pink creases, toes,
nostrils and the mouth line are painted.

Part list (texels, w x h x l):
  body              chest 22x17x19, rump 20x14x15 a texel in and lower: the back falls a little
                    to the tail (BODY)
    head            neck 16x12x6 (its back inside the chest), skull 16x9x6, muzzle 18x7x9,
                    eye bumps 3x2x3 on top of the skull (HEAD)
      jaw           the lower jaw 18x4x14, as wide as the muzzle, its front under it; the lower
                    canines 2x3x2, hidden inside the muzzle until the jaw opens (JAW)
      ear_right/left  2x2x1, at the back of the skull's top
    front_leg_right/left  a column 6x12x6, its top 5 inside the chest
    hind_leg_right/left   a column 6x12x6, its top 4 inside the rump
    tail            a short flat paddle 2x6x1
  17 boxes (white rhinoceros 25, bison 23, wild boar 14).

Proportion sheet (body 34 long, z -17..17):
  back 24 high at the shoulder, 23 over the rump; the belly 7 above the ground: legs show 7 of
  24 = 0.29 (rhino 0.26; real hippo about 0.3)
  head 23 long from the neck's back, 19 in front of the chest = 0.56 of the body (rhino 0.72
  with its long horned head, bison 0.37; vanilla cow 0.33)
  head 16 wide = 0.73 of the body's 22 (rhino 0.78); muzzle 18, wider than the skull
  the head's top 21 (eye bumps 23) under the back's 24: the head is carried low

Signature features: the huge square muzzle and the jaw that gapes; eyes, ears and nostrils on
top of the head; the long low barrel on short legs.

Face. Front of the muzzle, x -9..9, top row first (N nostril, on the top face's front edge):
  . . . N N . . . . . . . . N N . . .   y 19     nostrils 2 wide at x -6..-4 and 4..6
  . . . . . . . . . . . . . . . . . .   y 14..18
  - - - - - - - - - - - - - - - - - -   y 13     the mouth line (the muzzle's bottom edge)
  the jaw below, y 9..12, its front flush with the muzzle's (z -36)
Top: eye bumps x 4..7 and -7..-4, y 21..23, z -26..-23 (6 apart, on the skull's outer thirds);
ears x 5..7 and -7..-5, y 21..23, z -22..-21.
Side: the eye on the bump's side; the mouth line runs back to z -22 under the cheek.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 22, 7, 24, -17, 2),
    ("rump", 20, 8, 23, 2, 17),
)

# The head, built level along -z, turning about the neck pivot.
# (name, width, y bottom, y top, z front, z back), centred on x = 0.
NECK = (0, 16, -16)
HEAD = (
    ("neck", 16, 10, 22, -21, -15),            # its back 2 inside the chest, clear of the legs: the head lowers without a gap
    ("skull", 16, 12, 21, -27, -21),
    ("muzzle", 18, 13, 20, -36, -27),          # the broad square muzzle
)
EYE_BUMP = (3, 2, 3)                           # on top of the skull: (w, h, l)
EYE_X, EYE_Z = 4, -26                          # the right bump's inner side and front
# The lower jaw, hinged under the ear (JAW_HINGE); its front flush with the muzzle's.
JAW_HINGE = (0, 13, -22)
JAW = (18, 9, 13, -36, -22)                    # (width, y bottom, y top, z front, z back)
CANINE = (2, 3, 2)                             # lower canines, in the jaw, inside the muzzle at rest
CANINE_X, CANINE_Z = 6, -35
EAR = (2, 2, 1)
EAR_AT = (5, 21, -22)                          # the right ear's corner
# Legs: (pivot z, box size); every leg's top is at y 12, a texel in from the body's side.
LEGS = {"front": (-10, (6, 12, 6)), "hind": (11, (6, 12, 6))}
LEG_X = {"front": 4, "hind": 3}                # the right leg's inner side
TAIL_PIVOT = (0, 20, 17)
TAIL = (2, 6, 1)


def leg(end):
    z, size = LEGS[end]
    w, h, d = size
    x = LEG_X[end]
    part = Part(f"{end}_leg_right", pivot=(x + w // 2, h, z))
    part.add(Box(f"{end}_leg_right", size)).at((x, 0, z - d // 2))
    return part


def build(form=None):
    mob = Model("common_hippopotamus")

    body = mob.add(Part("body", pivot=(0, 16, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK))
    boxes = {}
    for name, w, y0, y1, z0, z1 in HEAD:
        boxes[name] = head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    ew, eh, el = EYE_BUMP
    head.add(Box("eye_bump_right", EYE_BUMP)).at((EYE_X, 21, EYE_Z))
    head.add(Box("eye_bump_left", EYE_BUMP)).at((-EYE_X - ew, 21, EYE_Z))

    jaw = head.add(Part("jaw", pivot=JAW_HINGE))
    w, y0, y1, z0, z1 = JAW
    jaw.add(Box("jaw", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    cw, ch, cl = CANINE
    jaw.add(Box("canine_right", CANINE)).at((CANINE_X, y1, CANINE_Z))
    jaw.add(Box("canine_left", CANINE)).at((-CANINE_X - cw, y1, CANINE_Z))

    ear = head.add(Part("ear_right", pivot=(EAR_AT[0] + 1, EAR_AT[1], EAR_AT[2] + 1)))
    ear.add(Box("ear_right", EAR)).at(EAR_AT)
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=TAIL_PIVOT))
    tw, th, tl = TAIL
    tail.add(Box("tail", TAIL)).at((-tw // 2, TAIL_PIVOT[1] - th, TAIL_PIVOT[2]))

    for animate in (walk, swim, run, breathe, sway, gestures, graze, warn, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Poses (offsets from rest). -x on the head lowers the nose; -x on the jaw opens it; on a part
# hanging below its pivot (legs, tail) +x swings the lower end forward; +z lifts the right side.
HIND_HIPS = (0, 12, 11)
_EARS_BACK = Pose(ear_right=rot(30), ear_left=rot(30))
# Grazing: the lips to the grass, the jaw's front 0.4 texel above the ground.
GRAZING = Pose(head=rot(-28), ear_right=rot(8), ear_left=rot(8))
# The threat yawn: head up, the jaw dropped; the ears laid back.
GAPE = Pose(head=rot(28), jaw=rot(-85)) | _EARS_BACK
# The bite: the jaw open, the head back a little, then a lunge forward and down with the jaw shut.
OPEN = Pose(head=rot(14), jaw=rot(-55)) | _EARS_BACK
BITE = Pose(head=rot(-8) + pos(0, 0, -2), jaw=rot(0)) | _EARS_BACK
# Lying down on the belly, as the rhinoceros does on legs of the same height: onto the knees,
# down on the belly; up again front first.
KNEEL = Pose(body=rot(-14, about=HIND_HIPS), hind_leg_right=rot(14), hind_leg_left=rot(14),
             front_leg_right=rot(-65) + pos(0, -1.7, 0), front_leg_left=rot(-65) + pos(0, -1.7, 0), head=rot(16))
LYING = Pose(body=pos(0, -7, 0), front_leg_right=rot(-82) + pos(0, -0.3, 0), front_leg_left=rot(-82) + pos(0, -0.3, 0),
             hind_leg_right=rot(82) + pos(0, 1, 0), hind_leg_left=rot(82) + pos(0, 1, 0), head=rot(-2), tail=rot(-10))
ASLEEP = LYING | Pose(head=rot(-6))                 # the chin on the ground
SITTING = Pose(body=rot(22, about=HIND_HIPS) + pos(0, -6, 0), front_leg_right=rot(-22) + pos(0, -1.95, 0),
               front_leg_left=rot(-22) + pos(0, -1.95, 0), hind_leg_right=rot(60) + pos(0, 0.5, 0),
               hind_leg_left=rot(60) + pos(0, 0.5, 0), head=rot(-5), tail=rot(-30))   # up in front first
POSES = {"grazing": GRAZING, "gape": GAPE, "open": OPEN, "bite": BITE,
         "kneel": KNEEL, "lying": LYING, "asleep": ASLEEP, "sitting": SITTING}

# The walk: diagonal couplets, each hind foot just before the opposite forefoot (behaviour.md, Gait).
WALK = {"hind_left": (0.0, 0.7), "fore_right": (0.08, 0.7), "hind_right": (0.5, 0.7), "fore_left": (0.58, 0.7)}
# The run: a trot, the diagonals together, a short flight phase.
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.02, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.52, 0.42)}
# Under water: the walk's order, slow, long suspended phases between the pushes.
BOUNCE = {"hind_left": (0.0, 0.35), "fore_right": (0.08, 0.35), "hind_right": (0.5, 0.35), "fore_left": (0.58, 0.35)}
EARS = ("ear_right", "ear_left")


def walk(mob):
    """Slow and heavy: the barrel rolls onto each supporting diagonal, the head nods a little after
    each forefoot, ears and tail follow late."""
    anim = mob.animation("walk", 1.2, "loop")
    gait.walk(mob, anim, WALK, swing=15, body=gait.body_motion(roll=1.8, pitch=0.6, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(2.5, 0.6, -0.1), y=wave(1.5, 1.2, -0.05))
    curve(anim, "tail", "rotation", x=wave(2, 0.6, -0.25), z=wave(8, 1.2, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(4, 0.6, -0.3))


def swim(mob):
    """Walking and bouncing along the bottom: a push off, a long float with the legs reaching,
    the body rising and sinking; the head level, the ears flat. Played by time."""
    anim = mob.animation("swim", 1.8, "loop")
    gait.walk(mob, anim, BOUNCE, swing=22, body=gait.body_motion(pitch=2, heave=1.2, surge=0.4))
    curve(anim, "head", "rotation", x=wave(3, 0.9, 0.15))
    curve(anim, "tail", "rotation", z=wave(6, 1.8, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=20 + wave(3, 0.9, -0.2))


def run(mob):
    """The trot, for fleeing and the charge's rush: the body heaves, the head low and forward,
    the ears back, the tail stiff."""
    anim = mob.animation("run", 0.6, "loop")
    gait.walk(mob, anim, TROT, swing=20, body=gait.body_motion(heave=0.5, pitch=0.8))
    curve(anim, "head", "rotation", x=-6 + wave(3, 0.3, 0.1))
    curve(anim, "tail", "rotation", z=wave(10, 0.6, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=25 + wave(4, 0.3, -0.15))


def breathe(mob):
    """Breathing: the barrel widens and settles, one breath in 3 s; the rest keeps its size."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0), y=1.003 + wave(0.003, 3.0))


def sway(mob):
    """At ease: the heavy head drifts a little to each side and nods, slower than the rhinoceros's."""
    anim = mob.animation("sway", 9.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.5, 0.1), y=wave(5, 9.0) + wave(1.2, 3.0, 0.3))


def gestures(mob):
    """The ear flick: a small ear twirls back and forth twice, fast, as after surfacing."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.5, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.04, 25, length=0.18) + twitch(0.24, 25, length=0.18),
              z=twitch(0.04, 12 * out, length=0.18) + twitch(0.24, 12 * out, length=0.18))


def graze(mob):
    """The lips to the grass, cropping: small sweeps of the head, the jaw snapping shut on each
    bite (the loop section: one sweep, four bites), then up again. Head, jaw and ears only, so it
    plays over the walk: a hippo crops as it walks on."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(1.1, GRAZING, ease="in_out", lag=late)
    t.hold(until=4.9, lag={})
    t.at(5.8, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(1.0 + wave(1.0, 0.8), 1.2, 5.0), y=between(wave(6, 3.2), 1.2, 5.0))
    t.add("jaw", "rotation", x=between(-4 + wave(4, 0.8, 0.25), 1.2, 5.0))
    t.write()


# The loop sections must close within check's 0.2 degree and 0.02 texel.
CLOSE = {"rotation": 0.15, "position": 0.01}


def warn(mob):
    """The threat yawn: the head comes up and the jaw drops (the way in); held wide open, the head
    swinging slowly from side to side (the loop section: one swing, 0.9 to 3.3 s); shut, back to
    rest. The rush is the run, the bite the attack."""
    anim = mob.animation("warn", 4.2, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.8, GAPE, ease="out", lag={"ear_right": 0.05, "ear_left": 0.05})
    t.hold(until=3.4, lag={})
    t.at(3.6, GAPE | Pose(jaw=rot(-20)), ease="in")                 # the jaw shuts first, fast
    t.at(4.1, REST, ease="in_out", lag={"ear_right": 0.08, "ear_left": 0.08})
    t.add("head", "rotation", y=between(wave(10, 2.4, -0.9 / 2.4), 0.9, 3.3))
    t.write()


LOOSE = {"rotation": 1.5, "position": 0.12}


def attack(mob):
    """The bite: the jaw opens wide as the head draws back, then the head lunges forward and down
    and the jaw snaps shut (the hit); head, jaw and ears only, so it plays over standing and the run."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.3, OPEN, ease="out")
    t.at(0.48, BITE, ease="in")                                      # the hit lands here (the card's mark)
    t.hold(until=0.62, lag={})
    t.at(1.05, REST, ease="in_out", lag={"ear_right": 0.06, "ear_left": 0.1})
    t.write()


LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
ASLEEP_AT, WAKING_AT = 2.9, 10.9      # the loop section: two breaths of 4 s, once everything lies


def sleep(mob):
    """Onto its knees, down on the belly, the chin to the ground (the way in); asleep, breathing
    slowly, an ear flicking (the loop section); then unhurried: the head lifts, up front first,
    then the rump (the hurry stretch), a pause, and a big yawn."""
    anim = mob.animation("sleep", WAKING_AT + 8.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.4, KNEEL, ease="in_out", lag=LATE)
    t.at(2.66, ASLEEP, ease="in", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 1.0, LYING | Pose(head=rot(10)), ease="in_out")
    t.hold(until=WAKING_AT + 2.4, lag={})
    t.at(WAKING_AT + 4.0, SITTING, ease="in_out", lag=LATE)
    t.at(WAKING_AT + 5.4, REST, ease="out", lag=LATE)
    t.at(WAKING_AT + 6.2, GAPE | Pose(jaw=rot(-60)), ease="in_out")   # the yawn after waking
    t.hold(until=WAKING_AT + 6.9, lag={})
    t.at(WAKING_AT + 7.7, REST, ease="in_out", lag=LATE)

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 4), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 5.2, -16))
    t.write()
