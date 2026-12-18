"""The three-banded armadillo (the main model).

Size: twice life (note 2). The real animal is about 25 cm head and body and 15 cm high, so the
model aims at about 8 long, 6 high and 6 wide texels; nose to rump comes to 10 with the head out in front.

No box rests at an angle except the drooping tail and the splayed ears: the dome is two
axis-aligned steps (the shields a texel lower on top than the bands; the underside level), so no faces lie skewed across
each other (owner's feedback on the first model: tilted shields read as bent and crumpled).

Part list (texels, w x h x l):
  body              bands 6x5x3: the three movable bands, the shell's high middle
    shell_front     shoulder shield 6x4x2 in front of the bands, its top a texel lower; hinged
                    at the bands' top front edge, level at rest, turns down to roll up
    shell_rear      hip shield 6x4x2 behind the bands, the same; hinged at their top back edge
    head            skull 4x3x2 (the head shield on top), snout 2x2x1; hangs low, flush in front
                    of the shoulder shield, its top a texel under the shield's
      ear_right/left  1x2x1, on the skull's front top corners, laid back 35 degrees and
                      splayed 15 degrees outward (note 7)
    front_leg_right/left  1x2x1, a texel in from the shell's side and front, under the shoulder
                    shield, 1 texel inside the shell and 1 showing: slim and mostly hidden, as in life
    hind_leg_right/left   1x2x1, a texel in from the side and from the hip shield's back
    tail            short armoured cone 2x1x2 on the hip shield's back, drooping 25 degrees
  12 boxes.

Proportion sheet (against the shell length 7):
  head 3 long (skull 2 + snout 1), all of it out of the shell's front, = 0.43 of the shell; the head is
  low and narrow: 4 of the shell's 6 wide = 0.67, the snout 2 wide
  shell 5 high in the middle, 4 at the ends, on 1 texel of leg
  legs 1 x 1 (the marmot's are 2 x 2 under a 6-wide body): the real legs are slim and short
  next to the marmot (#24: nose to rump 10, 8 high with ears, 11 boxes): the armadillo nose to
  rump 10, 6 high, 12 boxes; real marmot about 50 cm, real three-banded armadillo about 25 cm

Signature features: the high domed shell with the bands raised between the shields; the
narrow, low, plated head with a pointed snout; the round ears standing up before the shell.

Face (front of the skull, 4 wide x 3 high, top row first; E eye on the skull's side, S snout):
  . . . .   y 3    head shield, painted
  E . . E   y 2    eyes on the side faces at the front, small and dark
  . S S .   y 2    snout 2 wide, centred, rows y 1..2, 1 long
  . S S .   y 1
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHELL_WIDTH = 6
SHELL_BOTTOM = 1          # the shell's flat underside; the legs show 1 texel below it (note 3)
SHIELD_LENGTH = 2
LEG = (1, 2, 1)           # 1 texel showing below the shields (note 3: legs were a texel too high)
# The measures a form changes. The young (the pup): a shell a texel lower and a band shorter, so the same head
# reads larger against it; a short, low snout; small ears; a stub of a tail.
MEASURES = {
    None: {"bands_height": 5, "shield_height": 4, "bands_length": 3, "snout": (2, 2, 1), "ear": (1, 2, 1), "tail": (2, 1, 2)},
    "young": {"bands_height": 4, "shield_height": 3, "bands_length": 2, "snout": (2, 1, 1), "ear": (1, 1, 1), "tail": (2, 1, 1)},
}
# BANDS_HEIGHT is a texel higher than the shields: the dome's step; the underside level (note 4).
EAR_SPLAY = 15            # degrees each ear leans outward
EAR_BACK = 35             # degrees each ear lies back (note 7)
TAIL_DROOP = 25

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle; short quick steps.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run: a fast trot on diagonal pairs, beginning with the left hind foot like the walk.
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
RUN = 0.225   # seconds a trot cycle: short steps at a high rate (#253: 0.36 -> 0.225 for the plan speed)
RUN_SWING = 40   # degrees each leg swings in the trot (#253: 30 -> 40, a longer stride)

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
HIND = ("hind_leg_right", "hind_leg_left")
HIP = (0, 1, 3)              # under the hip shield: the body tips nose-down about here (dig, eat)

# Poses (offsets from rest). On the head, -x tips the snout down. A box shell cannot close into a sphere: rolled
# up, it is the shell's block set down on the ground with nothing below it. The legs draw up inside, the shields
# tip their lower edges in under the belly (the shoulder shield -x, the hip shield +x, about their top hinges),
# the head draws back under the shoulder shield with its snout tucked, so its plated top closes the front
# (note 8: turned 90 degrees down about its own pivot, it swung out forward through the unrolling), and the tail
# turns down to close the back.
SHIELDS_SHUT = 10            # degrees each shield tips in, rolled up (notes 9 and 10: 25, then 15, were too much)
_DRAWN_IN = {leg: pos(0, 2.5, 2 if leg in FRONT else -1.5) for leg in LEGS}   # the legs pulled up and in, inside the bands
BALL = Pose(
    body=pos(0, -0.5, 0),                                  # the shell on the ground, its tipped shields just touching
    shell_front=rot(-SHIELDS_SHUT), shell_rear=rot(SHIELDS_SHUT),
    head=rot(-25) + pos(0, 0.5, 3),                        # drawn back under the shield, snout tucked
    tail=rot(95),                                          # tucked down and in under the hip shield (note 9)
    ear_right=rot(85 - EAR_BACK, 0, EAR_SPLAY), ear_left=rot(85 - EAR_BACK, 0, -EAR_SPLAY),   # ears flat on the skull, under the shield (note 9)
    **_DRAWN_IN,
)
PEEK = BALL | Pose(head=rot(-15) + pos(0, 0.5, 1), shell_front=rot(-4))   # the front opens a little, the snout shows
CURLED = BALL | Pose(                                      # asleep: the same ball, a little looser
    shell_front=rot(-SHIELDS_SHUT), shell_rear=rot(SHIELDS_SHUT), head=rot(-25) + pos(0, 1, 2.5), tail=rot(50),
)
NOSE_DOWN = Pose(body=rot(10, about=HIP), head=rot(-30))   # front low, snout to the ground
LICK = Pose(body=rot(6, about=HIP), head=rot(-35))
POSES = {"ball": BALL, "peek": PEEK, "curled": CURLED, "nose_down": NOSE_DOWN, "lick": LICK}


def leg(name, x, z):
    """A slim leg column, its top a texel inside the shell; pivot at its top front edge."""
    part = Part(name, pivot=(x, LEG[1], z))
    part.add(Box(name, LEG)).at((x, 0, z))
    return part


def build(form=None):
    mob = Model("three_banded_armadillo")
    m = MEASURES[form]
    half = SHELL_WIDTH // 2
    shield_top = SHELL_BOTTOM + m["shield_height"]
    back = m["bands_length"] - 1           # the bands run z -1 .. back

    body = mob.add(Part("body", pivot=(0, SHELL_BOTTOM + 2, 0)))
    bands = body.add(Box("bands", (SHELL_WIDTH, m["bands_height"], m["bands_length"]))).at((-half, SHELL_BOTTOM, -1))

    front = body.add(Part("shell_front", pivot=(0, shield_top, -1)))
    shoulder = front.add(Box("shoulder_shield", (SHELL_WIDTH, m["shield_height"], SHIELD_LENGTH))).attach(bands, "front", align=["bottom"])
    rear = body.add(Part("shell_rear", pivot=(0, shield_top, back)))
    hip = rear.add(Box("hip_shield", (SHELL_WIDTH, m["shield_height"], SHIELD_LENGTH))).attach(bands, "back", align=["bottom"])

    head = body.add(Part("head", pivot=(0, 3, -3)))
    skull = head.add(Box("skull", (4, 3, 2))).attach(shoulder, "front", align=["bottom"])   # flush: no coplanar overlap
    head.add(Box("snout", m["snout"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(1, 4, -5), rotation=(EAR_BACK, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", m["ear"])).attach(skull, "top", align=["right", "front"])
    head.add(mirror(ear))

    for right in (leg("front_leg_right", 1, -2), leg("hind_leg_right", 1, back)):
        body.add(right)
        body.add(mirror(right))

    tail = body.add(Part("tail", rotation=(TAIL_DROOP, 0, 0)))
    tail_box = tail.add(Box("tail", m["tail"])).attach(hip, "back", align=["bottom"], offset={"top": 1})   # note 3: 2 -> 1 high
    tail.pivot = tail_box.point("front", "top")

    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    sniff(mob)
    roll_up(mob)
    dig(mob)
    eat_ground(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def walk(mob):
    """Quick short steps on the front claw tips; the high shell rolls a little over each planted front foot, the
    low head nods small and late, the short tail follows."""
    anim = mob.animation("walk", 0.6, "loop")
    gait.walk(mob, anim, WALK, swing=26, body=gait.body_motion(roll=1.5, pitch=0.5, heave=0.1))
    curve(anim, "head", "rotation", x=wave(2, 0.3, -0.1), z=wave(1.5, 0.6, -0.1))
    curve(anim, "tail", "rotation", y=wave(6, 0.6, -0.25))


def run(mob):
    """The scurry when fleeing: a fast trot on diagonals, the shell bobbing twice a cycle, the head held level and
    a little low, the tail out behind."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, TROT, swing=RUN_SWING, body=gait.body_motion(pitch=wave(1.5, RUN / 2), heave=wave(0.2, RUN / 2, -0.1)))
    curve(anim, "head", "rotation", x=-4 + wave(-2, RUN / 2, -0.1))
    curve(anim, "tail", "rotation", x=-10 + wave(4, RUN / 2, -0.3))


def breathe(mob):
    """A small animal: one breath a second, the shell 2 % wider and a third of that higher; the parts hanging from
    the body keep their size and place."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 1.0), y=1.006 + wave(0.006, 1.0))


def sway(mob):
    """Small: the low head drifts a few degrees to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3))


def sniff(mob):
    """A gesture: the snout lifts a little and works the air in three quick small nods, then settles."""
    anim = mob.animation("sniff", 1.2, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.2, Pose(head=rot(10)), ease="out").hold(until=0.95)
    t.at(1.2, REST, ease="in_out")
    t.add("head", "rotation", x=between(wave(3, 0.2), 0.25, 0.9, fade=0.05))
    t.write()


def roll_up(mob):
    """Shuts into a ball: the legs draw in as the body drops onto the ground, the shoulder and hip shields tip in,
    the head and tail draw in to plug the front and back (the way in, 0.5 s). Held shut, quite still (the loop
    section, 0.7 to 2.7 s). The way out begins with a peek: the front opens a crack and the snout shows, a look;
    then it unrolls and stands, slower than it closed (note 11: the peek is not part of the hold)."""
    anim = mob.animation("roll_up", 4.8, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.5, BALL, ease="in", lag={"tail": 0.05})
    t.hold(until=2.8, lag={})
    t.at(3.2, PEEK, ease="out").hold(until=3.8)
    t.at(4.6, REST, ease="out", lag={"tail": 0.08, "head": 0.05})
    t.hold(until=4.8, lag={})
    t.write()


def dig(mob):
    """Nose down at a termite mound: the front low, the front claws scraping down and back in turn (the loop
    section, at least three strokes of each), the head bobbing with the strokes; up again."""
    anim = mob.animation("dig", 3.2, "once")
    t = Timeline(anim, ground=True)   # the body tips about the hind feet (HIP), so they stay put
    t.at(0, REST).at(0.4, NOSE_DOWN, ease="out").hold(until=2.7)
    t.at(3.2, REST)
    for leg_, phase in (("front_leg_right", 0.0), ("front_leg_left", 0.5)):
        t.add(leg_, "rotation", x=between(wave(30, 0.4, phase), 0.5, 2.6, fade=0.1))
    t.add("head", "rotation", x=between(wave(3, 0.2), 0.5, 2.6, fade=0.1))
    t.write()


def eat_ground(mob):
    """Licking up ants: the head goes down to the ground (0.5 s), quick small licking nods (the loop section),
    the head comes up again."""
    anim = mob.animation("eat_ground", 3.0, "once")
    t = Timeline(anim, planted=LEGS, ground=True)
    t.at(0, REST).at(0.5, LICK, ease="out").hold(until=2.5)
    t.at(3.0, REST)
    t.add("head", "rotation", x=between(wave(4, 0.25), 0.6, 2.4, fade=0.1))
    t.write()


def sleep(mob):
    """Curls into a loose ball (the way in: a look at the spot, the legs drawn in, the shields and head down).
    Asleep (the loop section): slow breathing, one breath in 2 s. Waking: the head comes out first and looks,
    then it unrolls, slower than it curled, and ends with a shake of the head."""
    anim = mob.animation("sleep", 9.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.4, Pose(head=rot(-12)))
    t.at(1.4, CURLED, ease="in", lag={"tail": 0.1})
    t.hold(until=6.0, lag={})
    t.at(6.6, CURLED | Pose(head=rot(-30) + pos(0, 0.5, 0), shell_front=rot(-5)), ease="out")
    t.hold(until=7.0)
    t.at(8.2, REST, lag={"tail": 0.1})
    t.hold(until=9.0, lag={})
    t.add("body", "scale", x=between(wave(0.025, 2.0), 1.6, 6.0))
    t.add("head", "rotation", y=between(wave(10, 0.4), 6.6, 7.0, fade=0.05))
    decay = lambda s: np.clip(1 - (s - 8.3) / 0.6, 0, 1)
    t.add("head", "rotation", z=between(lambda s: wave(10, 0.2)(s) * decay(s), 8.3, 9.0, fade=0.05))
    t.write()
