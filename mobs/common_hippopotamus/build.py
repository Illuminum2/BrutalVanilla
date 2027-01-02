"""The common hippopotamus: the main model.

Size: 3.25 x 1.5 x 1.35 blocks (3.4 agreed on the page; the card's 4 x 1.6 would outsize the
heavier white rhinoceros, 3.45 x 1.69 x 1.25; the owner's pass shortened the head to a quarter of
the length) -> 52 long, 24 high, 22 wide texels.

Approach: blocky, as the style guide asks. A body of two boxes on four short pillar legs, a
head of three boxes growing out of the shoulders (a short thick neck, a narrower skull, the
broad muzzle) with its lower jaw as a part of its own (the yawn, the bite, chewing), and the
"periscope" eyes and small ears on top. Skin folds, pink creases, toes, nostrils and the mouth
line are painted.

Part list (texels, w x h x l):
  body              barrel 22x17x27, the widest and highest; the rump 20x15x11 is a texel in at each
                    side and 2 lower (body)
    head            neck 16x11x5 (its back 3 inside the barrel), skull 12x8x5, muzzle 14x6x6;
                    eye bumps 3x2x3 on the skull's top outer edges; nostril pads 3x1x3 (head)
      jaw           the lower jaw 12x3x11 under the muzzle, a texel in on each side so the
                    upper lip hangs over it; the lower canines 2x3x2, hidden inside the muzzle
                    until the jaw opens (JAW)
      ear_right/left  2x2x1, on the skull's top a texel behind the eye bumps
    front_leg_right/left  a column 6x12x6, its top 5 inside the barrel, a texel in from its side
    hind_leg_right/left   a column 6x12x6, its top 5 inside the rump, a texel in from its side
    tail            a short stick 2x5x2 with a tuft 2x2x2, leaning back off the rump (TAIL_LEAN)
  20 boxes.

Proportion sheet (body 38 long, z -19..19):
  back 24 high at the shoulder, 22 over the rump; the belly 7 above the ground: legs show 7 of
  24 = 0.29 (rhino 0.26; real hippo about 0.3)
  head 13 in front of the chest = 0.25 of the whole 52 (real hippo about a quarter)
  from above: barrel 22, rump 20, neck 16, skull 12, muzzle 14 (0.64 of the body): narrow
  behind the muzzle, then widening in steps into the barrel
  from the side: back 24, neck 20, skull top 19, muzzle top 17, chin 8 (the knee is at 6): the
  head carried low, the muzzle with the jaw 9 deep against the body's 17 (0.53)

Signature features: the huge square muzzle and the jaw that gapes; eyes, ears and nostrils on
top of the head; the long low barrel on short legs.

Face. Front of the muzzle, x -7..7, top row first:
  . . . . . . . . . . . . . .   y 12..16  plain (the nostrils are on the pads on top)
  - - - - - - - - - - - - - -   y 11     the mouth line (the muzzle's bottom edge), one even shade
  the jaw below, y 8..10, x -6..6, its front flush with the muzzle's (z -32)
Top: eye bumps x 3..6 and -6..-3, y 19..21, z -26..-23 (6 apart, their outer sides flush with the
skull's); ears x 4..6 and -6..-4, y 19..21, z -22..-21; nostril pads x 3..6 and -6..-3, y 17, z -31..-28.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form. Boxes are (name, width, y bottom, y top, z front, z back), centred on x = 0;
# the head is built level along -z and turns about the neck pivot.
ADULT = dict(
    body_pivot=(0, 16, 0),
    body=(("barrel", 22, 7, 24, -19, 8), ("rump", 20, 7, 22, 8, 19)),
    neck=(0, 15, -20),                                 # at the chest's front: the ears clear it when the head lifts
    head=(("neck", 16, 9, 20, -21, -16),            # short and thick, 3 inside the shoulder, 3 under its top
          ("skull", 12, 11, 19, -26, -21),            # narrower: the eyes and ears ride on it
          ("muzzle", 14, 11, 17, -32, -26)),          # the widest part of the head, wide and shallow
    eye_bump=(3, 2, 3), eye_at=(3, 19, -26),           # the right bump's inner side, bottom, front
    nostril=(3, 1, 3), nostril_at=(3, 17, -31),        # the raised pads the nostrils open on
    jaw_hinge=(0, 11, -22), jaw=(12, 8, 11, -32, -21),   # (width, y bottom, y top, z front, z back)
    canine=(2, 3, 2), canine_at=(4, -31),              # inside the muzzle at rest
    ear=(2, 2, 1), ear_at=(4, 19, -22),                # a texel behind the eye bump
    legs={"front": (-13, (6, 12, 6), 4), "hind": (13, (6, 12, 6), 3)},   # (pivot z, size, the right leg's inner x)
    tail_pivot=(0, 21, 18), tail=(2, 5, 2), tuft=(2, 2, 2),
    graze=(-25, 3),                                    # the head's pitch and drop (the neck reaching down) that put the lips on the grass
    lying_head=(-2, -3),                               # the head's pitch lying down, awake and asleep
    kneel=-12, sit=13,                                 # the body's pitch on its knees and sitting up
)
# The old bull: heavier jowls (the jaw as wide as the muzzle and a texel deeper) and longer
# lower canines; the scars are painted.
OLD = {**ADULT, "jaw": (14, 7, 11, -32, -21), "canine": (2, 4, 2), "graze": (-19, 3),
       "lying_head": (0, -1)}   # the deeper jaw: less pitch to the grass, the chin higher lying
# The calf of a few months: about half the adult's size (the back 13 against 24, the body 18 long
# against 34), a larger head for its body (10 of 18 in front of the chest against 19 of 34), a
# short soft muzzle no wider than the skull, no canines, short legs (4 show under the belly).
CALF = dict(
    body_pivot=(0, 9, 0),
    body=(("barrel", 12, 4, 13, -9, 4), ("rump", 10, 4, 12, 4, 9)),
    neck=(0, 9, -8),
    head=(("neck", 8, 6, 11, -11, -7),
          ("skull", 8, 6, 11, -14, -11),
          ("muzzle", 8, 6, 10, -17, -14)),
    eye_bump=(2, 1, 2), eye_at=(2, 11, -14),
    nostril=None, nostril_at=None,                     # painted: its muzzle is still smooth
    jaw_hinge=(0, 6, -12), jaw=(6, 4, 6, -17, -11),
    canine=None, canine_at=None,
    ear=(1, 2, 1), ear_at=(2, 11, -11),                # behind the eye bump
    legs={"front": (-6, (4, 7, 4), 1), "hind": (6, (4, 7, 4), 0)},
    tail_pivot=(0, 11, 8), tail=(2, 3, 2), tuft=(2, 1, 2),
    graze=(-28, 0),
    lying_head=(2, 0), kneel=-14, sit=13,              # the chin, low on the short legs, clear of the ground
)
FORMS = {None: ADULT, "old": OLD, "young": CALF}
TAIL_LEAN = -18              # degrees the hanging tail stands back, so that it is clear of the rump


def leg(end, size):
    z, box, x = size["legs"][end]
    w, h, d = box
    part = Part(f"{end}_leg_right", pivot=(x + w // 2, h, z))
    part.add(Box(f"{end}_leg_right", box)).at((x, 0, z - d // 2))
    return part


def build(form=None):
    """The main model (the adult), or a form: "old" (the old bull, heavier jowls, longer canines,
    scars) or "young" (the calf: half the size, a larger head, short muzzle and legs, pinker)."""
    mob = Model("common_hippopotamus")
    size = FORMS[form]

    body = mob.add(Part("body", pivot=size["body_pivot"]))
    for name, w, y0, y1, z0, z1 in size["body"]:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=size["neck"]))
    for name, w, y0, y1, z0, z1 in size["head"]:
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    ew = size["eye_bump"][0]
    ex, ey, ez = size["eye_at"]
    head.add(Box("eye_bump_right", size["eye_bump"])).at((ex, ey, ez))
    head.add(Box("eye_bump_left", size["eye_bump"])).at((-ex - ew, ey, ez))
    if size["nostril"]:
        nw = size["nostril"][0]
        nx, ny, nz = size["nostril_at"]
        head.add(Box("nostril_right", size["nostril"])).at((nx, ny, nz))
        head.add(Box("nostril_left", size["nostril"])).at((-nx - nw, ny, nz))

    jaw = head.add(Part("jaw", pivot=size["jaw_hinge"]))
    w, y0, y1, z0, z1 = size["jaw"]
    jaw.add(Box("jaw", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    if size["canine"]:
        cw = size["canine"][0]
        cx, cz = size["canine_at"]
        jaw.add(Box("canine_right", size["canine"])).at((cx, y1, cz))
        jaw.add(Box("canine_left", size["canine"])).at((-cx - cw, y1, cz))

    ax, ay, az = size["ear_at"]
    ear = head.add(Part("ear_right", pivot=(ax + 1, ay, az + 1)))
    ear.add(Box("ear_right", size["ear"])).at(size["ear_at"])
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(end, size))
        body.add(mirror(right))

    tp = size["tail_pivot"]
    tail = body.add(Part("tail", pivot=tp, rotation=(TAIL_LEAN, 0, 0)))
    tw, th, _ = size["tail"]
    tail.add(Box("tail", size["tail"])).at((-tw // 2, tp[1] - th, tp[2]))
    tail.add(Box("tail_tuft", size["tuft"])).at((-tw // 2, tp[1] - th - size["tuft"][1], tp[2]))

    P = poses(size)
    for animate in (walk, swim, run, breathe, sway, gestures):
        animate(mob)
    for animate in (graze, warn, attack, sleep):
        animate(mob, P)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


# Poses (offsets from rest), from the form's own measures. -x on the head lowers the nose; -x on
# the jaw opens it; on a part hanging below its pivot (legs, tail) +x swings the lower end forward;
# +z lifts the right side.
def poses(size):
    (fore_z, leg, fore_x), (hind_z, _, hind_x) = size["legs"]["front"], size["legs"]["hind"]
    k = leg[1] / 12
    hips = (0, leg[1], hind_z)
    width, belly, back = size["body"][0][1], size["body"][0][2], size["body"][1][5]
    ears_back = Pose(ear_right=rot(20), ear_left=rot(20))   # not into the chest, a texel behind them

    def folded(angle, hip, out=0, lean=0):
        """A leg turned to `angle` from upright (`lean` of it is the body's) that lies on the ground: moved
        up or down so its lowest corner is there, with its hip `hip` above the ground, and `out` to the side."""
        a = np.radians(abs(angle))
        return rot(angle - lean) + pos(out, leg[1] * np.cos(a) + leg[2] / 2 * np.sin(a) - hip, 0)

    # On its belly: the forelegs folded wholly under the chest, the hind legs forward beside the flanks.
    beside = width / 2 + 1 - hind_x - leg[0]
    down = leg[1] - belly
    fore, haunch = folded(-90, down), folded(90, down, out=beside)
    lying = Pose(body=pos(0, -belly, 0), head=rot(size["lying_head"][0]), tail=rot(-6), front_leg_right=fore, front_leg_left=fore,
                 hind_leg_right=haunch, hind_leg_left=haunch.mirrored())
    # On its knees: the chest dips about the hips. Sitting up: the chest rises first, the rump's end on the ground.
    kneel, sit = size["kneel"], size["sit"]
    reach, dip, tip = hind_z - fore_z, np.sin(np.radians(-kneel)), np.sin(np.radians(sit))
    knee = folded(-85, leg[1] - reach * dip, lean=kneel)
    rise = (back - hind_z) * tip + belly * (np.cos(np.radians(sit)) - 1)
    prop, seat = folded(0, down + rise + reach * tip, lean=sit), folded(82, down + rise, out=beside, lean=sit)
    return {
        # Grazing: the lips to the grass.
        "grazing": Pose(head=rot(size["graze"][0]) + pos(0, -size["graze"][1], 0), ear_right=rot(8), ear_left=rot(8)),
        # The threat yawn: head up, the jaw dropped; the ears laid back.
        "gape": Pose(head=rot(22), jaw=rot(-85), ear_right=rot(8), ear_left=rot(8)),   # the ears half back: a texel off the chest
        # The bite: the jaw open, the head back a little, then a lunge forward and down, the jaw shut.
        "open": Pose(head=rot(14), jaw=rot(-55)) | ears_back,
        "bite": Pose(head=rot(-8) + pos(0, 0, -2 * k), jaw=rot(0)) | ears_back,
        # Lying down on the belly: onto the knees, down; up again front first.
        "kneel": Pose(body=rot(kneel, about=hips), head=rot(16), front_leg_right=knee, front_leg_left=knee,
                      hind_leg_right=rot(-kneel), hind_leg_left=rot(-kneel)),
        "lying": lying,
        "asleep": lying | Pose(head=rot(size["lying_head"][1])),            # the chin on the ground
        "sitting": Pose(body=rot(sit, about=hips) + pos(0, rise - belly, 0), head=rot(-5), tail=rot(-40), front_leg_right=prop,
                        front_leg_left=prop, hind_leg_right=seat, hind_leg_left=seat.mirrored()),
    }


POSES = (poses(ADULT) | {f"young_{name}": pose for name, pose in poses(CALF).items()}   # the forms' for measure --pose
         | {f"old_{name}": pose for name, pose in poses(OLD).items()})

# The walk: diagonal couplets, each hind foot just before the opposite forefoot (behaviour.md, Gait).
WALK = {"hind_left": (0.0, 0.7), "fore_right": (0.08, 0.7), "hind_right": (0.5, 0.7), "fore_left": (0.58, 0.7)}
# The run: a trot, the diagonals together, a short flight phase.
RUN_DUTY, RUN_SWING = 0.28, 33   # a short duty and a long reach: a longer stride (#253)
TROT = {"hind_left": (0.0, RUN_DUTY), "fore_right": (0.02, RUN_DUTY), "hind_right": (0.5, RUN_DUTY), "fore_left": (0.52, RUN_DUTY)}
RUN = 0.46   # seconds a trot stride: near the plan's 6.3 blocks/s (#253)
# Under water: the walk's order, slow, long suspended phases between the pushes.
SWIM = 0.88   # seconds a bounce cycle on the bottom: the plan's 1.9 blocks/s (#253)
BOUNCE = {"hind_left": (0.0, 0.35), "fore_right": (0.08, 0.35), "hind_right": (0.5, 0.35), "fore_left": (0.58, 0.35)}
EARS = ("ear_right", "ear_left")


def walk(mob):
    """Slow and heavy: the barrel rolls onto each supporting diagonal, the head nods and swings
    once a stride, ears and tail follow late."""
    anim = mob.animation("walk", 1.2, "loop")
    gait.walk(mob, anim, WALK, swing=15, body=gait.body_motion(roll=1.8, pitch=0.6, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(2, 1.2, -0.1), y=wave(1.5, 1.2, -0.05))
    curve(anim, "tail", "rotation", x=-4, z=wave(7, 1.2, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(4, 1.2, -0.3))


def swim(mob):
    """Walking and bouncing along the bottom: a push off, a long float with the legs reaching,
    the body rising and sinking; the head level, the ears flat. Played by time; the pushing feet move back past
    the body as fast as the game moves it (#253)."""
    anim = mob.animation("swim", SWIM, "loop")
    gait.walk(mob, anim, BOUNCE, swing=22, body=gait.body_motion(pitch=2, heave=1.2, surge=0.4))
    curve(anim, "head", "rotation", x=wave(1.5, SWIM, 0.15))
    curve(anim, "tail", "rotation", z=wave(6, SWIM, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=20 + wave(3, SWIM, -0.2))


def run(mob):
    """The trot, for fleeing and the charge's rush: the body heaves, the head low and forward,
    the ears back, the tail stiff."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, TROT, swing=RUN_SWING, body=gait.body_motion(heave=0.1, pitch=0.2))   # next to none: more sinks the forefeet at this stride
    curve(anim, "head", "rotation", x=-6 + wave(1, RUN, 0.1))       # held steady: one small nod a stride
    curve(anim, "tail", "rotation", z=wave(10, RUN, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=25 + wave(3, RUN, -0.15))


def breathe(mob):
    """Breathing: the barrel widens and settles, one breath in 3 s; the rest keeps its size."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0), y=1.003 + wave(0.003, 3.0))


def sway(mob):
    """At ease: the heavy head drifts a little to each side and nods, slower than the rhinoceros's."""
    anim = mob.animation("sway", 9.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 9.0, 0.1), y=wave(5, 9.0))


def gestures(mob):
    """The ear flick: a small ear twirls back and forth once, fast, as after surfacing."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 25), z=twitch(0.05, 12 * out))


def graze(mob, P):
    """The lips to the grass, cropping: a small sweep of the head as the jaw snaps shut on a
    bite (the loop section: one bite), then up again. Head, jaw and ears only, so it
    plays over the walk: a hippo crops as it walks on."""
    anim = mob.animation("graze", 4.8, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    late = {"ear_right": 0.12, "ear_left": 0.18}
    t.at(0, REST).at(1.1, P["grazing"], ease="in_out", lag=late)
    t.hold(until=3.5, lag={})
    t.at(4.5, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(1.0 + wave(1.0, 1.6), 1.2, 3.6), y=between(wave(5, 1.6), 1.2, 3.6))
    t.add("jaw", "rotation", x=between(-3 + wave(3, 1.6, 0.25), 1.2, 3.6))
    t.write()


# The loop sections must close within check's 0.2 degree and 0.02 texel.
CLOSE = {"rotation": 0.15, "position": 0.01}


def warn(mob, P):
    """The threat yawn: the head comes up and the jaw drops (the way in); held wide open, the head
    swinging slowly from side to side (the loop section: one swing, 0.9 to 3.3 s); shut, back to
    rest. The rush is the run, the bite the attack."""
    anim = mob.animation("warn", 4.2, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.8, P["gape"], ease="out", lag={"ear_right": 0.05, "ear_left": 0.05})
    t.hold(until=3.4, lag={})
    t.at(3.6, P["gape"] | Pose(jaw=rot(-20)), ease="in")                 # the jaw shuts first, fast
    t.at(4.1, REST, ease="in_out", lag={"ear_right": 0.08, "ear_left": 0.08})
    t.add("head", "rotation", y=between(wave(10, 2.4, -0.9 / 2.4), 0.9, 3.3))
    t.write()


LOOSE = {"rotation": 1.5, "position": 0.12}


def attack(mob, P):
    """The bite: the jaw opens wide as the head draws back, then the head lunges forward and down
    and the jaw snaps shut (the hit); head, jaw and ears only, so it plays over standing and the run."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim, tolerance=LOOSE)
    t.at(0, REST).at(0.3, P["open"], ease="out")
    t.at(0.48, P["bite"], ease="in")                                      # the hit lands here (the card's mark)
    t.hold(until=0.62, lag={})
    t.at(1.05, REST, ease="in_out", lag={"ear_right": 0.06, "ear_left": 0.1})
    t.write()


LATE = {"tail": 0.15, "ear_right": 0.1, "ear_left": 0.12}
ASLEEP_AT, WAKING_AT = 2.9, 10.9      # the loop section: two breaths of 4 s, once everything lies


def sleep(mob, P):
    """Onto its knees, down on the belly, the chin to the ground (the way in); asleep, breathing
    slowly, an ear flicking (the loop section); then unhurried: the head lifts, up front first,
    then the rump (the hurry stretch), a pause, and a big yawn."""
    anim = mob.animation("sleep", WAKING_AT + 8.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.4, P["kneel"], ease="in_out", lag=LATE)
    t.at(2.66, P["asleep"], ease="in", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    t.at(WAKING_AT + 1.0, P["lying"] | Pose(head=rot(10)), ease="in_out")
    t.hold(until=WAKING_AT + 2.4, lag={})
    t.at(WAKING_AT + 4.0, P["sitting"], ease="in_out", lag=LATE)
    t.at(WAKING_AT + 5.4, REST, ease="out", lag=LATE)
    t.at(WAKING_AT + 6.2, P["gape"] | Pose(jaw=rot(-60)), ease="in_out")   # the yawn after waking
    t.hold(until=WAKING_AT + 6.9, lag={})
    t.at(WAKING_AT + 7.7, REST, ease="in_out", lag=LATE)

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 4), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 5.2, -16))
    t.write()
