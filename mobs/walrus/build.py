"""The walrus (the main model: an adult bull).

Size: card 3.0 x 1.2 x 1.4 blocks -> 48 long, 19 high, 22 wide texels. A Pacific bull is 2.2 to 3.5 m
long and 800 to 1700 kg; the white rhinoceros next to it is 3.45 blocks long and 1.25 wide in our model
and heavier in life, so the walrus stays a little shorter and, with its splayed fore flippers, a little wider.
At rest it lies propped on its fore flippers, the belly 3 texels off the ground.

Part list (texels, w x h x l):
  body              chest 18x14x17 (the bull's heavy front half)
    head            neck 14x11x5 (2 inside the chest), skull 10x9x5, muzzle 10x6x3 (the whisker pad)
      jaw           jaw 8x3x5: the chin, filling the underside of the head from the whisker pad back to the neck
      tusk_right/left   tusk 2x9x2 each, hanging from the muzzle, the tips swept 10 degrees back at rest
    front_leg_right/left  leg 4x9x5 and front_flipper 5x1x9 lying on the ground, pointing forward
    body_rear       rump 16x12x14, hips 12x8x8: the hindquarters, turning at the waist
      hind_leg_right/left   leg 4x5x4
        hind_flipper_right/left   flipper 4x1x8, turned forward under the rump on land
  17 boxes (the rhinoceros has 25, the crocodile 29).

Proportion sheet (against the body length 37, chest front to hips end):
  head 10 long in front of the chest (neck, skull, muzzle) = 0.27; skull 10 wide = 0.56 of the chest's 18
  chest 18 wide, rump 16, hips 12: the body tapers to the back as the real one does
  legs: 3 texels of the fore leg show below the belly; the flippers carry the look, not the legs
  tusks 9 long, 8 of them below the muzzle; the head's top at 19, two texels above the chest

Signature features: the two long white tusks, the broad whisker pad, the thick neck and heavy front half.

Face (front, the muzzle and skull 10 wide, the neck 14 behind; top row first; E eye on the skull's
side, M muzzle, T tusk, J jaw):
  . . # # # # # # # # # # . .   y 18   skull 10 wide (y 10..19), neck 2 wider on each side behind it
  . . E # # # # # # # # E . .   y 16   eyes on the side faces, 2 texels below the top, 1 from the front
  . . M M M M M M M M M M . .   y 13   whisker pad 10 wide, 6 high
  . . M M M M M M M M M M . .   y 9
  . . . M T T M M T T M . . .   y 8    tusks 2 wide, x 2..4 and -4..-2, 4 apart (the jaw between)
  . . . . T T J J T T . . . .   y 7    the chin's lowest row, 8 wide behind the tusks, a texel below the pad
  . . . . T T . . T T . . . .   y 1    tusk tips, a texel above the ground
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Every box and pivot per form, in texels: (origin, size) for boxes.
# The bull is the main model (the part list above). The cow is smaller where whole texels allow:
# 42 long against 47 (0.89; Pacific cows 2.3 to 3.1 m, bulls 2.7 to 3.6), the chest 16 wide and 12
# high against 18 and 14, the head's top at 17 against 19; slender tusks 1x6x1 (against 2x9x2),
# their tips 3 above the ground; no neck bosses (texture). The calf of about a year: 27 long (0.57),
# the chest 10 wide and 8 high, a big head for the body with a short snout (2 deep against 3), no
# tusks, its belly 2 above the ground.
BULL = dict(
    body=(0, 10, 0), chest=((-9, 3, -16), (18, 14, 17)),
    head=(0, 13, -16), neck=((-7, 6, -19), (14, 11, 5)), skull=((-5, 10, -23), (10, 9, 5)),
    muzzle=((-5, 8, -26), (10, 6, 3)), jaw=(0, 9, -19), jaw_box=((-4, 7, -23), (8, 3, 5)),
    tusk=dict(pivot=(3, 9, -24), box=((2, 1, -25), (2, 9, 2)), tilt=-10),
    fore=(9, 10, -9), fore_box=((7, 1, -11), (4, 9, 5)), fore_flipper=((6, 0, -15), (5, 1, 9)),
    rear=(0, 10, 1), rump=((-8, 3, 0), (16, 12, 14)), hips=((-6, 3, 13), (12, 8, 8)),
    hind=(7, 6, 17), hind_box=((5, 1, 15), (4, 5, 4)), hind_flipper=((7, 1, 17), (5, 0, 10), (4, 1, 8)),
    belly=3, hips_back=(0, 3, 20), lean_about=(-9, 3, -4), scale=1.0)
COW = dict(
    body=(0, 9, 0), chest=((-8, 3, -14), (16, 12, 15)),
    head=(0, 12, -14), neck=((-6, 5, -17), (12, 10, 5)), skull=((-4, 9, -21), (8, 8, 5)),
    muzzle=((-4, 7, -24), (8, 5, 3)), jaw=(0, 8, -17), jaw_box=((-3, 6, -21), (6, 3, 5)),
    tusk=dict(pivot=(2, 8, -22), box=((2, 3, -23), (1, 6, 1)), tilt=-10),
    fore=(8, 9, -8), fore_box=((6, 1, -10), (4, 8, 4)), fore_flipper=((6, 0, -14), (4, 1, 8)),
    rear=(0, 9, 1), rump=((-7, 3, 0), (14, 11, 12)), hips=((-5, 3, 11), (10, 7, 7)),
    hind=(6, 6, 15), hind_box=((4, 1, 13), (4, 5, 4)), hind_flipper=((6, 1, 15), (4, 0, 8), (4, 1, 7)),
    belly=3, hips_back=(0, 3, 18), lean_about=(-8, 3, -4), scale=0.9)
CALF = dict(
    body=(0, 6, 0), chest=((-5, 2, -9), (10, 8, 10)),
    head=(0, 8, -9), neck=((-4, 4, -11), (8, 6, 3)), skull=((-3, 6, -14), (6, 6, 4)),
    muzzle=((-3, 5, -16), (6, 4, 2)), jaw=(0, 6, -11), jaw_box=((-2, 4, -14), (4, 2, 3)),
    tusk=None,
    fore=(4, 6, -5), fore_box=((3, 1, -6), (3, 5, 3)), fore_flipper=((3, 0, -8), (4, 1, 5)),
    rear=(0, 6, 1), rump=((-4, 2, 0), (8, 7, 7)), hips=((-3, 2, 6), (6, 5, 5)),
    hind=(3, 5, 10), hind_box=((2, 1, 8), (3, 4, 3)), hind_flipper=((3, 1, 10), (2, 0, 5), (3, 1, 5)),
    belly=2, hips_back=(0, 2, 11), lean_about=(-5, 2, -2), scale=0.55)
BODY = {None: BULL, "female": COW, "young": CALF}

# Offsets from rest. +x raises the front of a part (the nose) and swings a leg's foot forward; -x
# opens the jaw; +z lifts the right side.
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
FORE = ("front_leg_right", "front_leg_left")
# Lateral sequence, as behaviour.md: each hind flipper, then the fore flipper of its side.
WALK = {"hind_left": (0.0, 0.75), "fore_left": (0.25, 0.75), "hind_right": (0.5, 0.75), "fore_right": (0.75, 0.75)}
# Hurrying on land (note 10): a lurching half-bound, not a gallop. Both hind flippers push nearly
# together, the chest is thrown forward and both fore flippers land nearly together; the body
# arches and heaves once per stride. The cycle still begins with the hind left landing, as the walk.
LURCH = {"hind_left": (0.0, 0.5), "hind_right": (0.03, 0.5), "fore_left": (0.5, 0.4), "fore_right": (0.55, 0.4)}
CLOSE = {"rotation": 0.15, "position": 0.01, "scale": 0.001}


def make_poses(f):
    """The poses for one form: the bull's angles; moves in texels at the form's scale, about its own
    points (the back of the belly, the left foot of the chest), lying down by its own belly height."""
    k, hips = f["scale"], f["hips_back"]
    poses = {
        # Threat: the chest up on the fore flippers, the head raised and tipped back to show the tusks.
        "threat": Pose(body=rot(8, about=hips), head=rot(22) + pos(0, 0, -1 * k), jaw=rot(-4)),
        # The tusk stab: the head up, then driven down with the body lunging after it.
        "raise": Pose(body=rot(6, about=hips), head=rot(24)),
        "stab": Pose(body=pos(0, -0.5 * k, -1.5 * k), head=rot(-6)),
        # Rooting: the head down, the whisker pad near the ground, the tusk tips in the sediment.
        "rooting": Pose(head=rot(-14) + pos(0, -0.5 * k, -1.5 * k), jaw=rot(-3)),
        # Bellowing: the head raised, the mouth open under the whiskers.
        "bellow": Pose(body=rot(4, about=hips), head=rot(26), jaw=rot(-16)),
        # Scratching: rolled a little onto the left side, the right fore flipper up at the neck.
        "lean": Pose(body=rot(0, 0, 10, about=f["lean_about"]), head=rot(0, 8, 8) + pos(0, 0, -1 * k),
                     front_leg_right=rot(40, -20, 55)),
        # Hauling out: the head reaches up and over the edge, hooks the tusks down on it, the body heaves up after.
        "reach": Pose(body=rot(14, about=hips), head=rot(30), front_leg_right=rot(25), front_leg_left=rot(25)),
        "hook": Pose(body=rot(16, about=hips), head=rot(-6), front_leg_right=rot(10), front_leg_left=rot(30)),
        "heave": Pose(body=rot(10, about=hips) + pos(0, 1 * k, -3 * k), head=rot(-14) + pos(0, 0, -1.5 * k),
                      front_leg_right=rot(-20), front_leg_left=rot(-10), body_rear=rot(-6)),
    }
    # Asleep: flat on the belly, the flippers spread flat to the sides, the head resting with the chin
    # lifted a little so the tusk tips lie on the ground.
    spread = Pose(front_leg_right=rot(0, 0, 70), hind_leg_right=rot(0, 0, 60))
    poses["asleep"] = Pose(body=pos(0, -f["belly"], 0), head=rot(8, 0, 3)) | spread | spread.mirrored()
    poses["settle"] = (Pose(body=pos(0, -f["belly"] / 2, 0), head=rot(-3)) | spread.blend(REST, 0.5)
                       | spread.mirrored().blend(REST, 0.5))
    return poses


POSES = make_poses(BULL)     # the main model's, for preview and measure --pose
FIT = {"form": BULL, "poses": POSES}   # the form being built: build() sets it before the animations


def front_leg(f):
    """The right fore flipper: a short arm and the flat hand lying on the ground, pointing forward."""
    leg = Part("front_leg_right", pivot=f["fore"])
    leg.add(Box("front_leg_right", f["fore_box"][1])).at(f["fore_box"][0])
    leg.add(Box("front_flipper_right", f["fore_flipper"][1])).at(f["fore_flipper"][0])
    return leg


def hind_leg(f):
    """The right hind leg: a short shank in the hips and the flipper turned forward under the rump."""
    leg = Part("hind_leg_right", pivot=f["hind"])
    leg.add(Box("hind_leg_right", f["hind_box"][1])).at(f["hind_box"][0])
    pivot, origin, size = f["hind_flipper"]
    flipper = leg.add(Part("hind_flipper_right", pivot=pivot, rotation=(0, -15, 0)))
    flipper.add(Box("hind_flipper_right", size)).at(origin)
    return leg


def tusk(t):
    """The right tusk, from inside the muzzle down towards the ground, tipped back."""
    part = Part("tusk_right", pivot=t["pivot"], rotation=(t["tilt"], 0, 0))
    part.add(Box("tusk_right", t["box"][1])).at(t["box"][0])
    return part


def build(form=None):
    """The main model (the bull), or a form: "female" (the cow) or "young" (the calf)."""
    f = BODY[form]
    FIT.update(form=f, poses=make_poses(f))
    mob = Model("walrus")

    body = mob.add(Part("body", pivot=f["body"]))
    body.add(Box("chest", f["chest"][1])).at(f["chest"][0])

    head = body.add(Part("head", pivot=f["head"]))
    for name in ("neck", "skull", "muzzle"):
        head.add(Box(name, f[name][1])).at(f[name][0])
    # The chin: from the back of the whisker pad to a texel inside the neck, under the skull; it opens
    # about its back edge.
    jaw = head.add(Part("jaw", pivot=f["jaw"]))
    jaw.add(Box("jaw", f["jaw_box"][1])).at(f["jaw_box"][0])
    if f["tusk"]:                      # the calf has none yet
        right_tusk = head.add(tusk(f["tusk"]))
        head.add(mirror(right_tusk))

    right = body.add(front_leg(f))
    body.add(mirror(right))

    rear = body.add(Part("body_rear", pivot=f["rear"]))
    rear.add(Box("rump", f["rump"][1])).at(f["rump"][0])
    rear.add(Box("hips", f["hips"][1])).at(f["hips"][0])
    right = rear.add(hind_leg(f))
    rear.add(mirror(right))

    for animate in (walk, run, swim, breathe, sway, sniff, eat_ground, sleep, warn, attack, haul_out, scratch,
                    roar):
        animate(mob)

    name = "walrus" if form is None else f"walrus_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, form=form, blink=True))
    return mob


def walk(mob, length=0.9):
    """The slow lateral-sequence walk on all four flippers: the heavy body rolls over the planted side
    and heaves at each fore flipper's push; the head nods after it."""
    anim = mob.animation("walk", length, "loop")
    result = gait.walk(mob, anim, WALK, swing=14, body=gait.body_motion(roll=1.2, heave=0.3 * FIT["form"]["scale"], surge=0.3 * FIT["form"]["scale"], sway=0.15))
    gait.follow(anim, "head", "body", lag=0.08, scale=(-3, 0, 0), source_channel="position", source_axis="y")
    return result


def run(mob, length=0.44):
    """The lurch: the hind flippers push together and the body heaves up and forward, nose up; the fore
    flippers land together and the body drops onto them, nose down. Uneven within the stride: a fast
    rise, a slower sag, a little twist to one side, the head bobbing off the beat."""
    anim = mob.animation("run", length, "loop")
    k = FIT["form"]["scale"]
    u = lambda t: t / length
    # A rise that peaks early (0.3) and a long sag: the second harmonic skews the wave.
    heave = lambda t: k * (0.35 * np.sin(2 * np.pi * (u(t) - 0.05)) + 0.12 * np.sin(4 * np.pi * (u(t) - 0.05)))
    pitch = lambda t: 2.5 * np.sin(2 * np.pi * u(t)) + 0.8 * np.sin(4 * np.pi * u(t) + 0.6)
    yaw = lambda t: 1.2 * np.sin(2 * np.pi * u(t) + 0.6)
    result = gait.walk(mob, anim, LURCH, swing=10, body=gait.body_motion(heave=heave, pitch=pitch, yaw=yaw))
    curve(anim, "head", "rotation", x=lambda t: -2.5 * np.sin(2 * np.pi * (u(t) - 0.12)) + 1.2 * np.sin(4 * np.pi * u(t) + 1.0))
    return result


def swim(mob):
    """The hind flippers turned back and the rear body sweep side to side; the fore flippers lie
    back against the sides; the head steady. One sweep covers 0.7 of the 2.94-block body:
    0.7 x 2.94 / 6.2 blocks/s (the plan) = 0.33 s (#253)."""
    length = 0.33
    anim = mob.animation("swim", length, "loop")
    curve(anim, "body", "rotation", y=wave(2, length, 0.5))
    curve(anim, "head", "rotation", y=wave(2, length, 0))                    # against the body's sway
    curve(anim, "body_rear", "rotation", y=wave(7, length, 0))
    for side in ("right", "left"):
        curve(anim, f"hind_leg_{side}", "rotation", x=-80, y=wave(8, length, -0.12))
        curve(anim, f"hind_flipper_{side}", "rotation", x=-90)
        out = 40 if side == "right" else -40                                  # spread out along the flank
        curve(anim, f"front_leg_{side}", "rotation", x=-60 + wave(4, length, 0.25), z=out)
        curve(anim, f"front_leg_{side}", "position", x=(1 if side == "right" else -1) * FIT["form"]["scale"])   # clear of the chest


def breathe(mob):
    """The barrel widens and settles, one breath in 3 s: the chest, where the ribs are; the rump keeps its size."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0))


def sway(mob):
    """The heavy head drifts a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 4.0, 0.1), y=wave(3, 8.0) + wave(1, 2.0, 0.3))


def sniff(mob):
    """The head lifts 6 degrees and nods twice; the chin works with it."""
    length = 1.2
    anim = mob.animation("sniff", length, "once")
    # Formulas get arrays of times: the nods are switched on between 0.3 and 0.9 s, where the wave is at 0.
    nodding = lambda t: (t >= 0.3) & (t <= 0.9)
    lift = lambda t: 6 * np.sin(np.pi * t / length) ** 2
    nods = lambda t: np.where(nodding(t), 2 * np.sin(2 * np.pi * t / 0.3), 0.0)
    curve(anim, "head", "rotation", x=lambda t: lift(t) + nods(t))
    curve(anim, "jaw", "rotation", x=lambda t: np.where(nodding(t), -2 * np.sin(2 * np.pi * t / 0.3) ** 2, 0.0))


def eat_ground(mob):
    """Rooting for clams: the head goes down (the way in); the snout sweeps to one side and the other
    with the chin working, six chews to a sweep (the loop section, 1.2 to 3.0 s); the head comes up."""
    anim = mob.animation("eat_ground", 4.2, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.0, FIT["poses"]["rooting"])
    t.hold(until=3.2)
    t.at(4.2, REST)
    t.add("head", "rotation", y=between(wave(6, 1.8), 1.05, 3.15))     # full from 1.2 to 3.0: the loop
    t.add("jaw", "rotation", x=between(wave(2, 0.3), 1.05, 3.15))
    return t.write()


def sleep(mob):
    """Sinks onto its belly, the flippers spreading flat (the way in); asleep, slow heavy breaths (the
    loop section); wakes, lifts the head, heaves up on the flippers (the hurry stretch), then a shake
    of the head."""
    anim = mob.animation("sleep", 16.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.2, FIT["poses"]["settle"])
    t.at(3.0, FIT["poses"]["asleep"], ease="in")
    t.hold(until=10.5)
    t.at(11.5, FIT["poses"]["asleep"] | Pose(head=rot(6, 0, 6)))
    t.at(14.0, REST)
    t.add("body", "scale", x=between(0.012 + wave(0.012, 3.0), 3.0, 10.0))   # the loop 3.5 to 9.5: two breaths
    t.add("head", "rotation", y=between(wave(8, 0.5), 14.2, 15.8))           # the shake after getting up
    return t.write()


def warn(mob):
    """Rises on the fore flippers with the head raised and tipped back to show the tusks (the way in);
    a toss of the head, up and to the side (the loop section, 1.0 to 2.0 s); down again."""
    anim = mob.animation("warn", 3.0, "once")
    t = Timeline(anim, planted=LEGS, tolerance=CLOSE)
    t.at(0, REST).at(0.6, FIT["poses"]["threat"], ease="overshoot", amount=0.08)
    t.hold(until=2.3)
    t.at(3.0, REST)
    toss = lambda f: between(f, 0.85, 2.15)                              # full from 1.0 to 2.0: the loop
    t.add("head", "rotation", x=toss(wave(4, 1.0)), y=toss(wave(5, 1.0, 0.25)))
    return t.write()


def attack(mob):
    """The head goes up, then the tusks stab down with the body lunging after them; back to rest."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, planted=LEGS)
    t.at(0, REST).at(0.35, FIT["poses"]["raise"])
    t.at(0.55, FIT["poses"]["stab"], ease="in")
    t.hold(until=0.75)
    t.at(1.3, REST)
    return t.write()


def haul_out(mob):
    """Hauling out onto ice: the head reaches up over the edge, hooks the tusks down on it, and the
    body heaves up after it with the fore flippers scrabbling; then it settles."""
    anim = mob.animation("haul_out", 2.6, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.5, FIT["poses"]["reach"])
    t.at(0.8, FIT["poses"]["hook"], ease="in")
    t.at(1.5, FIT["poses"]["heave"], lag={"body_rear": 0.15})
    t.at(2.4, REST, lag={"body_rear": 0.1})
    return t.write()


def scratch(mob):
    """Leans onto the left side (the way in); scratches the neck with the right fore flipper in a burst
    of four strokes and a pause (the loop section, 1.0 to 2.4 s); back onto all four."""
    anim = mob.animation("scratch", 3.4, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.8, FIT["poses"]["lean"])
    t.hold(until=2.6)
    t.at(3.4, REST)
    # Formulas get arrays of times: the burst is on from 1.0 to 2.0 s, starting and ending at 0.
    burst = lambda s: np.where((s >= 1.0) & (s <= 2.0), 16 * np.sin(np.pi * s / 0.25) ** 2, 0.0)   # strokes start and end still
    t.add("front_leg_right", "rotation", x=burst)
    return t.write()


def roar(mob):
    """The bull's bellow: head raised, mouth opening under the whiskers (the way in); three pulses of
    the call (the loop section, 1.0 to 2.8 s); the head comes down."""
    anim = mob.animation("roar", 3.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance=CLOSE)
    t.at(0, REST).at(0.6, FIT["poses"]["bellow"], ease="out")
    t.hold(until=3.0)
    t.at(3.6, REST)
    pulses = lambda f: between(f, 0.85, 2.95)                            # full from 1.0 to 2.8: the loop
    t.add("jaw", "rotation", x=pulses(wave(4, 0.6)))
    t.add("head", "rotation", x=pulses(wave(2, 0.6, 0.25)))
    return t.write()