"""The plains zebra: the main model (the adult stallion).

Size: card 2.3 x 1.4 x 0.6 blocks -> 38.4 long overall (body 22, the muzzle 15.4 in front of the
chest), 22 high at the withers, about 29 at the poll, 32 at the ears, 10 wide texels. The head is
carried low and relaxed, in front of the withers rather than over them (note 4; the owner's pass
of 2026-12-11 gave the neck back its length, so the poll sits higher than note 4's 1.55 blocks).

Approach: blocky, as the style guide asks. One box per part, the body two shaped boxes as the
ibex's (a deep chest, a slightly shallower rump), the neck one box rising from the chest at its
lean, the head on the neck's top as the red deer's, skull + muzzle + jaw. The stripes, the black
muzzle, the hooves and the tail tuft are painted; no box for them.

Part list (texels, w x h x l):
  body              chest 8x9x12 (the withers), rump 8x8x10: the belly rises a texel to the flank
    neck            4x14x6 (the foal's 4x13x6), rests leaning forward 50 degrees about its base's middle
      mane          a strip 2 wide x 9 long x 1 proud on the crest, from the withers to the poll (notes 3, 6, 8)
      head          skull 6x6x8 on the neck's top; rests 30 degrees nose-down (lean 50, tilt 20)
        muzzle      4x4x4, in line with the skull (MUZZLE_TIP)
          jaw       4x1x4 under the muzzle; only it opens
        ear_right/left      2x4x1 each, standing up from the skull's top, splayed 10 degrees out
    front_leg_right/left   3x13x3 columns, pivot at the shoulder (y 13)
    hind_leg_right/left    3x14x3 columns, pivot at the hip (y 14); thigh 4x6x5 on the flank (y 13..19)
    tail            2x8x1 column with a tuft plane 4x5x0 at its end
  17 boxes in 14 groups (bison 23, red deer 31); the tail tuft is the one flat plane.

Proportion sheet (against the body length 22 = chest 12 + rump 10):
  head 12 long (skull 8 + muzzle 4) = 0.55; red deer 11/21 = 0.52, bison 11/30 = 0.37
  neck 14 long = 0.64; red deer 14/21 = 0.67
  leg 13 under the chest = 0.59 of the body length; bison 12/30 = 0.4, red deer 0.57
  leg / withers height 13/22 = 0.59 (a real plains zebra about 0.55 to 0.6)
  body 8 wide and 9 deep; a real zebra is 0.5 m wide to 0.6: 8 to 10 texels
  withers 22, rump 22 (one back line), belly 13 at the chest, 14 at the flank

Signature features: the stripes (painted), the erect striped mane and the black muzzle (painted),
the horse-like build: a deep barrel, a deep neck carried forward and low, long slim
legs and a tufted tail.

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  the ears sit on the top row's outer texels, the mane on the neck behind them
  . . . . . .
  E . . . . E   eyes on the sides of the skull, one texel below its top
  E M M M M E   muzzle 4 wide (x -2..2) in front of the skull
  . M M M M .
  . M M M M .
  . J J J J .   jaw 4 wide under the muzzle
  (head-local, before the neck's lean and the head's tilt)
"""

import numpy as np

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -50   # the neck's top forward, the head carried low and relaxed in front of the withers
HEAD_TILT = 20    # the head back against the neck: net 30 degrees nose-down (note 2: forward, not hanging)
MUZZLE_TIP = 0    # muzzle and jaw in line with the skull
EAR_TIP = 22      # the ears back against the head's tilt, so they stand near upright


def build(form=None):
    # The young form: a shorter body (20 instead of 22 texels), a shorter neck (13 instead of 14) and
    # a longer head (14 instead of 12) on the same legs, so the legs read longer and the head bigger;
    # the mane stops short of the poll (6 instead of 9 texels up the crest). Its colours are in texture.py.
    foal = form == "young"
    mob = Model("plains_zebra")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("chest", (8, 9, 11 if foal else 12))).at((-4, 13, -11 if foal else -12))
    body.add(Box("rump", (8, 8, 9 if foal else 10))).at((-4, 14, 0))

    # The neck: one box rising from the chest's front at its lean, turning about the middle of its
    # base, so its base stays inside the chest from the alert (neck up) to the graze (neck down).
    # 4 wide, narrower than the skull, so their sides never lie in one plane (red deer, note 24).
    top = 29 if foal else 30                      # the neck's top, where the head sits (the poll)
    neck = body.add(Part("neck", pivot=(0, 18, -8), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (4, top - 16, 6))).at((-2, 16, -11))

    # The erect mane: a thin strip lying along the neck's crest, from the withers to the poll (notes
    # 3, 6, 8); the foal's stops short of the poll. Painted with the neck's stripes.
    mane = neck.add(Part("mane", pivot=(0, 21, -5)))
    mane.add(Box("mane", (2, top - (23 if foal else 21), 1))).at((-1, 21, -5))

    # The head sits on the neck's top, as a horse's does: the skull's back covers the end of the
    # neck, so the two meet in one clean corner at the poll and the throat.
    length = 9 if foal else 8
    head = neck.add(Part("head", pivot=(0, top, -8), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, length))).at((-3, top - 2, -6 - length))
    face = -6 - length                            # the skull's front, where the muzzle starts
    muzzle = head.add(Part("muzzle", pivot=(0, top + 2, face), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (4, 4, 5 if foal else 4))).at((-2, top - 1, face - (5 if foal else 4)))
    jaw = muzzle.add(Part("jaw", pivot=(0, top - 1, face)))
    jaw.add(Box("jaw", (4, 1, 5 if foal else 4))).at((-2, top - 2, face - (5 if foal else 4)))

    ear = head.add(Part("ear_right", pivot=(2, top + 4, -8), rotation=(EAR_TIP, 0, -10)))
    ear.add(Box("ear_right", (2, 4, 1))).at((2, top + 3, -9))
    head.add(mirror(ear))

    # Legs: the pivot at the real joint, near the column's top, so its top stays in the body.
    front = Part("front_leg_right", pivot=(3, 13, -8))
    front.add(Box("front_leg_right", (3, 14, 3))).at((1, 0, -10))   # the top texel inside the chest
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", pivot=(3, 14, 7))
    hind.add(Box("hind_leg_right", (3, 15, 3))).at((1, 0, 6))   # the top texel inside the rump
    hind.add(Box("thigh_right", (4, 6, 5))).at((1, 13, 4))   # high on the flank, as the red deer's (notes 14, 15)
    body.add(hind)
    body.add(mirror(hind))

    tail = body.add(Part("tail", pivot=(0, 21, 9 if foal else 10)))
    tail.add(Box("tail", (2, 8, 1))).at((-1, 13, 9 if foal else 10))
    tuft = tail.add(Part("tail_tuft", pivot=(-2, 13, 10 if foal else 11)))
    tuft.add(Box("tail_tuft", (4, 5, 0))).at((-2, 8, 10 if foal else 11))

    animate(mob)
    # One texture per coat of the card, for every model: the main one and each form's (building.md).
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "shadow"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# --- animations (docs/mobs/animating.md) -------------------------------------------------------

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground; the
# left hind first, as in the walk, so the legs agree while the game fades from one gait to the next.
RUN, RUN_DUTY, RUN_SWING = 0.4, 0.25, 30   # the bolt at the plan's 9 blocks/s (#253)
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.35, RUN_DUTY),
          "fore_right": (0.45, RUN_DUTY)}
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")

# Poses (offsets from rest). On head and neck +x lifts the nose; on a leg +x swings the foot forward;
# on an ear +x tips it back.
EARS_BACK = Pose(ear_right=rot(18, -30, -8), ear_left=rot(18, 30, 8))
EARS_FORWARD = Pose(ear_right=rot(-14, 0, 20), ear_left=rot(-14, 0, -20))
EARS_DROOP = Pose(ear_right=rot(10, -12, -35), ear_left=rot(10, 12, 35))
# The neck slides only 2.5 texels out of the chest, just enough to clear the front legs: more makes it
# look far longer than at rest (note 13).
GRAZE = Pose(neck=rot(-78) + pos(0, 0, -2.5), head=rot(25))
GRAZE_PULL = Pose(neck=rot(-74) + pos(0, 0, -2.5), head=rot(33))
ALERT = Pose(neck=rot(16), head=rot(-8), tail=rot(-45)) | EARS_FORWARD
# Dozing: head low, ears drooping, and the near hind hoof rested on its toe (rotated back so the
# toe stays down, the heel lifts), as zebras stand when they sleep.
DOZE = Pose(neck=rot(-30), head=rot(14), tail=rot(6), hind_leg_right=rot(-7)) | EARS_DROOP
POSES = {"graze": GRAZE, "graze_pull": GRAZE_PULL, "alert": ALERT, "doze": DOZE}
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12}


def animate(mob):
    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    graze(mob)
    alert(mob)
    sleep(mob)


def walk(mob):
    """Four-beat lateral-sequence walk, head level; head, mane and tail follow late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=24, lift=1.5,
                       body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "neck", "rotation", x=wave(2, 0.5, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.2), y=wave(1.5, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.3))
    print("\n".join(result.lines()))


def run(mob):
    """The herd's bolt: a gallop, head stretched forward and low, tail up, ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, lift=1.5,
                       body=gait.body_motion(pitch=wave(2.5, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    curve(anim, "neck", "rotation", x=-16 + wave(4, RUN, 0.2))
    curve(anim, "head", "rotation", x=-4 + wave(3, RUN, 0.3))
    curve(anim, "tail", "rotation", x=-50 + wave(8, RUN, 0.4))
    curve(anim, "ear_right", "rotation", x=18 + wave(3, RUN, 0.4), y=-30, z=-8)
    curve(anim, "ear_left", "rotation", x=18 + wave(3, RUN, 0.4), y=30, z=8)
    print("\n".join(result.lines()))


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s; the parts hanging from it keep their size."""
    anim = mob.animation("breathe", 3.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1.25, 1.5, 0.3))


def gestures(mob):
    """Short one-shots on a part, from rest to rest: an ear flicks back and out, the tail swishes."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 9 * sign))
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", x=twitch(0.05, -12, length=0.4), z=twitch(0.05, 22, length=0.4))


def graze(mob):
    """Head down to the grass, a pull and chewing (the loop section, three pulls), up again.
    Only neck, head and jaw move, so it plays over the walk."""
    anim = mob.animation("graze", 5.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.2, GRAZE, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    for start in (1.85, 2.85):
        t.at(start, GRAZE_PULL, ease="out").at(start + 0.35, GRAZE, ease="in")
    t.at(3.85, GRAZE_PULL, ease="out")
    t.at(5.05, REST, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.add("jaw", "rotation", x=between(lambda s: -3 + wave(3, 0.5)(s), 1.2, 4.0))
    t.write()


def alert(mob):
    """Freezes: neck up, ears forward, tail up; holds still listening (the loop section), relaxes."""
    anim = mob.animation("alert", 4.0, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.4, ALERT, ease="out", lag=LATE)
    t.hold(until=3.0, lag={})
    t.at(3.8, REST, ease="in_out", lag=LATE)
    t.write()


def sleep(mob):
    """Doze on its feet, as zebras mostly do: head low, ears drooping, breathing slowly (the loop
    section), a sway now and then; then the head comes up and it shakes itself awake."""
    anim = mob.animation("sleep", 16.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "scale": 0.002})
    t.at(0, REST).at(1.8, DOZE, ease="in_out", lag=LATE)
    t.hold(until=10.0, lag={})
    t.at(10.6, DOZE | Pose(neck=rot(-22), head=rot(10)), lag=LATE)     # wakes, the head comes up
    t.hold(until=11.4, lag={})
    t.at(12.2, REST, ease="in_out", lag=LATE)
    t.hold(until=13.0, lag={})
    asleep = (2.0, 10.0)
    t.add("body", "scale", x=between(wave(0.02, 4.0), *asleep))        # slow breathing, 4 s a breath
    t.add("head", "rotation", x=between(wave(1.5, 4.0, -0.1), *asleep))
    t.add("neck", "rotation", x=between(wave(1, 4.0, -0.1), *asleep))
    t.add("ear_left", "rotation", x=twitch(6.6, 12))
    shake_at = 13.1
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 11, 0.0), ("neck", 4, 0.03), ("body", 1, 0.06),
                                ("ear_right", 16, 0.1), ("ear_left", 16, 0.1), ("tail", 12, 0.2),
                                ("mane", 6, 0.05)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.25, fade=0.1))
    t.write()
