"""The three-banded armadillo (the main model).

Size: a little over twice life (note 2; the real animal is about 25 cm head and body and 15 cm high): 12 long
nose to rump, 6 high and 6 wide texels. The bands are 5 long because three bands need two grooves between them.

Built like the other small mammals (alpine_marmot/build.py): one head box with a snout box, ears a texel deep, four
straight legs of one box flush with the body's sides. Only the shell takes a second box: a crown a texel in from it on
all four sides, so it is domed both ways. The three bands are painted.

Part list (texels, w x h x l):
  body              shell 6x4x9 (y 1..5), crown 4x1x7 on it
    head            skull 4x3x3 (1 in the shell; the head shield on top), snout 2x2x1; hangs low, its top a texel
                    under the shell's rim
      ear_right/left  1x2x1, on the skull's front top corners, laid back 25 degrees (note 7)
    front_leg_right/left, hind_leg_right/left  2x3x2 each, 2 texels in the shell, 1 showing
    tail            short armoured cone 2x1x3 out of the shell's back, drooping 25 degrees
  11 boxes.

Signature features: the high domed shell with three pale bands round its middle; the
narrow, low, plated head with a pointed snout; the round ears standing up before the shell.

Face (front of the skull, 4 wide x 3 high, top row first; E eye on the skull's side, S snout):
  . . . .   y 3    head shield, painted
  E . . E   y 2    eyes on the side faces at the front, small and dark
  . S S .   y 2    snout 2 wide, centred, rows y 1..2, 1 long
  . S S .   y 1
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHELL_WIDTH = 6
SHELL_BOTTOM = 1          # the shell's flat underside; the legs show 1 texel below it (note 3)
FRONT_END = -4            # the shell's front face
LEG = (2, 3, 2)           # hinged high in the shell, so it swings far
# The measures a form changes. The young (the pup): a shell a texel lower and shorter, so the same head
# reads larger against it; a short, low snout; small ears; a stub of a tail.
MEASURES = {
    None: {"height": 4, "length": 9, "snout": (2, 2, 1), "ear": (1, 2, 1), "tail": (2, 1, 3)},
    "young": {"height": 3, "length": 7, "snout": (2, 1, 1), "ear": (1, 1, 1), "tail": (2, 1, 2)},
}
EAR_BACK = 25             # degrees each ear lies back (note 7)
TAIL_DROOP = 25

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle; short quick steps.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run: a fast trot on diagonal pairs, beginning with the left hind foot like the walk.
TROT = {"hind_left": (0.0, 0.36), "fore_right": (0.0, 0.36), "hind_right": (0.5, 0.36), "fore_left": (0.5, 0.36)}
RUN = 0.335   # seconds a trot cycle: 3 a second at the plan speed (#253)
RUN_SWING = 32   # degrees each leg swings in the trot, about its hinge high in the shell: a long stride

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
HIND = ("hind_leg_right", "hind_leg_left")
HIP = (0, 1, 4)              # between the hind legs: the body tips nose-down about here (dig, eat)

# Poses (offsets from rest). On the head, -x tips the snout down. A box shell cannot close into a sphere: rolled
# up, it draws together to a block as long as it is wide, set down on the ground with nothing below it, the legs, the
# head and the tail drawn in out of sight.
BALL = Pose(body=pos(0, -1, 0) + scale(1, 1.08, 0.72), head=pos(0, -0.4, 5) + scale(0.6), tail=rot(-TAIL_DROOP) + pos(0, 0, -4),
            ear_right=rot(65) + pos(0, -0.6, 0), ear_left=rot(65) + pos(0, -0.6, 0),
            **{leg: pos(-0.4 if leg.endswith("right") else 0.4, 0.95, 0) for leg in LEGS})
PEEK = BALL | Pose(body=pos(0, -1, 0) + scale(1, 1.04, 0.86), head=pos(0, 0.2, 1))   # it opens a little, the snout shows
NOSE_DOWN = Pose(body=rot(-6, about=HIP), head=rot(-30))    # front low, snout to the ground
LICK = Pose(body=rot(-5, about=HIP), head=rot(-28))
POSES = {"ball": BALL, "peek": PEEK, "nose_down": NOSE_DOWN, "lick": LICK}


def leg(name, z):
    """A leg on the right side: 2x3x2, its upper texels inside the shell."""
    part = Part(name, pivot=(2, LEG[1], z + 1))
    part.add(Box(name, LEG)).at((1, 0, z))
    return part


def build(form=None):
    mob = Model("three_banded_armadillo")
    m = MEASURES[form]
    back = FRONT_END + m["length"]

    body = mob.add(Part("body", pivot=(0, SHELL_BOTTOM + 2, 0)))
    shell = body.add(Box("shell", (SHELL_WIDTH, m["height"], m["length"]))).at((-SHELL_WIDTH // 2, SHELL_BOTTOM, FRONT_END))
    body.add(Box("shell_crown", (SHELL_WIDTH - 2, 1, m["length"] - 2))).attach(shell, "top")

    head = body.add(Part("head", pivot=(0, 3, FRONT_END)))
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, SHELL_BOTTOM, FRONT_END - 2))
    head.add(Box("snout", m["snout"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(1, 4, FRONT_END - 1), rotation=(EAR_BACK, 0, 0)))
    ear.add(Box("ear_right", m["ear"])).attach(skull, "top", align=["right", "front"])
    head.add(mirror(ear))

    for right in (leg("front_leg_right", FRONT_END + 1), leg("hind_leg_right", back - 3)):
        body.add(right)
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 3, back), rotation=(TAIL_DROOP, 0, 0)))
    tail.add(Box("tail", m["tail"])).at((-1, 2, back - 1))   # note 3: 2 -> 1 high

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
    gait.walk(mob, anim, WALK, swing=26, body=gait.body_motion(roll=1.2, pitch=0.5, heave=0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.6, -0.1), z=wave(1.5, 0.6, -0.1))
    curve(anim, "tail", "rotation", y=wave(6, 0.6, -0.25))


def run(mob):
    """The scurry when fleeing: a fast trot on diagonals, the shell rolling once a cycle, the head held level and
    a little low, the tail out behind."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, TROT, swing=RUN_SWING, body=gait.body_motion(roll=1))
    curve(anim, "head", "rotation", x=-2, z=wave(1, RUN, -0.1))
    curve(anim, "tail", "rotation", x=-15, y=wave(4, RUN, -0.3))


def breathe(mob):
    """A small animal: one breath a second, the shell 2 % wider and a third of that higher; the parts hanging from
    the body keep their size and place."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 1.0), y=1.003 + wave(0.003, 1.0))


def sway(mob):
    """Small: the low head drifts a few degrees to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 6.0, 0.1), y=wave(4, 6.0))


def sniff(mob):
    """A gesture: the snout lifts into the air once and settles."""
    anim = mob.animation("sniff", 1.0, "once")
    curve(anim, "head", "rotation", x=between(12, 0.0, 1.0, fade=0.4))


def roll_up(mob):
    """Shuts into a ball: the legs draw in as the body drops onto the ground and the shell draws together, the head and
    the tail go in with it (the way in). Held shut, quite still (the loop section). The way out begins with a peek: the
    shell opens a crack and the snout shows; then it unrolls and stands, slower than it closed
    (note 11: the peek is not part of the hold)."""
    anim = mob.animation("roll_up", 3.8, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.5, BALL, ease="in")
    t.hold(until=0.7, lag={}).hold(until=1.7, lag={}).hold(until=1.8, lag={})
    t.at(2.2, PEEK, ease="out").hold(until=2.7)
    t.at(3.6, REST, ease="out").hold(until=3.8)
    t.write()


def dig(mob):
    """Nose down at a termite mound: the front low, the front claws scraping down and back, once each (the loop
    section); up again."""
    anim = mob.animation("dig", 2.2, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})   # the body tips about the hind feet (HIP), so they stay put
    t.at(0, REST).at(0.4, NOSE_DOWN, ease="out").hold(until=0.6).hold(until=1.6).hold(until=1.8).at(2.2, REST)
    for leg_, phase in (("front_leg_right", 0.0), ("front_leg_left", 0.5)):
        t.add(leg_, "rotation", x=between(wave(30, 1.0, phase - 0.6), 0.4, 1.8, fade=0.2))
    t.add("head", "rotation", x=between(wave(2, 1.0, -0.6), 0.4, 1.8, fade=0.2))
    t.write()


def eat_ground(mob):
    """Licking up ants: the head goes down to the ground (the way in), one slow lick, the snout rising a little and
    sinking (the loop section); the head comes up again."""
    anim = mob.animation("eat_ground", 2.2, "once")
    t = Timeline(anim, planted=LEGS, ground=True, tolerance={"rotation": 0.05, "position": 0.01})
    t.at(0, REST).at(0.5, LICK, ease="out").hold(until=0.6).hold(until=1.6).hold(until=1.7).at(2.2, REST)
    t.add("head", "rotation", x=between(3 - wave(3, 1.0, 0.25 - 0.6), 0.6, 1.6, fade=0.01))   # only ever up from the ground
    t.write()


def sleep(mob):
    """Shuts into its ball (the way in: a look at the spot, then legs, head and tail drawn in). Asleep (the loop
    section): one slow breath. Waking: the snout comes out first, then it unrolls, slower than it curled, and
    ends with one shake of the head."""
    anim = mob.animation("sleep", 7.0, "once")
    t = Timeline(anim, ground=True, tolerance={"scale": 0.0005})
    t.at(0, REST).at(0.4, Pose(head=rot(-12)))
    t.at(1.4, BALL, ease="in")
    t.hold(until=1.6, lag={}).hold(until=3.6, lag={})                     # asleep: keys on the loop's ends
    t.at(4.4, PEEK, ease="out").hold(until=4.9)
    t.at(6.0, REST).hold(until=7.0, lag={})
    t.add("body", "scale", x=between(0.012 - wave(0.012, 2.0, 0.25 - 0.8), 1.6, 3.6, fade=0.01))
    t.add("head", "rotation", z=between(wave(10, 0.5, -6.1 / 0.5), 6.1, 6.6, fade=0.15))
    t.write()
