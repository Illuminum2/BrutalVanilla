"""The walrus (the main model: an adult bull).

Size: card 3.0 x 1.2 x 1.4 blocks -> 48 long, 19 high, 22 wide texels. A Pacific bull is 2.2 to 3.5 m
long and 800 to 1700 kg; the white rhinoceros next to it is 3.45 blocks long and 1.25 wide in our model
and heavier in life, so the walrus stays a little shorter and, with its splayed fore flippers, a little wider.
At rest it lies propped on its fore flippers, the belly 3 texels off the ground.

Part list (texels, w x h x l):
  body              chest 18x14x17 (the bull's heavy front half)
    neck            neck 16x11x8 (4 showing, 4 back in the chest), a texel inside the chest all round
      head          skull 10x9x6 (3 inside the neck), muzzle 12x6x3 (the whisker pad, wider than the skull)
        jaw         jaw 8x3x5: the chin, filling the underside of the head from the whisker pad back to the neck
        tusk_right/left   tusk 2x6x2, hanging from the muzzle, tipped 10 degrees back
          tusk_tip_right/left   tusk_tip 1x4x2, 8 degrees further back: the tusk tapers and curves
    front_leg_right/left  leg 4x9x5 and front_flipper 5x1x9 lying on the ground, pointing forward
    body_rear       rump 16x12x14, hips 12x8x8: the hindquarters, turning at the waist
      hind_leg_right/left   leg 4x5x4
        hind_flipper_right/left   flipper 4x1x8, turned forward under the rump on land
  19 boxes (the rhinoceros has 25, the crocodile 29).

Proportion sheet (against the body length 37, chest front to hips end):
  head 10 long in front of the chest (neck, skull, muzzle) = 0.27; skull 10 wide = 0.56 of the chest's 18, the whisker pad 12
  chest 18 wide, rump 16, hips 12: the body tapers to the back as the real one does
  legs: 3 texels of the fore leg show below the belly; the flippers carry the look, not the legs
  tusks 9 long, 8 of them below the muzzle; the head's top at 19, two texels above the chest

Signature features: the two long white tusks, the broad whisker pad, the neck nearly as thick as the chest,
the heavy front half.

Face (front, the skull 10 wide, the muzzle 12, the neck 16 behind; top row first; E eye on the skull's
side, M muzzle, T tusk, J jaw):
  . . . # # # # # # # # # # . . .   y 18   skull 10 wide (y 10..19), the neck's top at 16
  . . . E # # # # # # # # E . . .   y 16   eyes on the side faces, 2 texels below the top, 1 from the front
  # # M M M M M M M M M M M M # #   y 13   whisker pad 12 wide, 6 high
  # # M M M M M M M M M M M M # #   y 9
  # # # # T T J J J J T T # # # #   y 7    tusks 2 wide, x 2..4 and -4..-2; the chin's lowest row, a texel below the pad
  . . . . . T . . . . T . . . . .   y 2    tusk tips 1 wide on the inner side, a texel above the ground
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
# their tips 3 above the ground; no other marks. The calf of about a year: 27 long (0.57),
# the chest 10 wide and 8 high, a big head for the body with a short snout (2 deep against 3), no
# tusks, its belly 2 above the ground.
# root: rooting, the neck's turn, the head's on it, and how far the neck slides down and out of the chest.
BULL = dict(
    body=(0, 10, 0), chest=((-9, 3, -16), (18, 14, 17)),
    neck=(0, 12, -15), neck_box=((-8, 5, -20), (16, 11, 8)),
    head=(0, 12, -19), skull=((-5, 10, -23), (10, 9, 6)), muzzle=((-6, 8, -26), (12, 6, 3)), jaw=(0, 9, -19), jaw_box=((-4, 7, -23), (8, 3, 5)),
    tusk=dict(pivot=(3, 9, -24), box=((2, 4, -25), (2, 6, 2)), tilt=-10, tip=((2, 1, -25), (1, 4, 2)), tip_pivot=(3, 5, -24)),
    fore=(8, 10, -9), fore_box=((6, 1, -11), (4, 9, 5)), fore_flipper=((8, 1, -9), (5, 0, -15), (5, 1, 9)),
    rear=(0, 10, 1), rump=((-8, 3, 0), (16, 12, 14)), hips=((-6, 3, 13), (12, 8, 8)),
    hind=(6, 6, 17), hind_box=((4, 1, 15), (4, 5, 4)), hind_flipper=((6, 1, 17), (4, 0, 10), (4, 1, 8)),
    belly=3, chin=(3, 5, 0), hips_back=(0, 3, 20), lean_about=(-9, 3, -4), scale=1.0, root=(-8, -42, -1.6, -3))
COW = dict(
    body=(0, 9, 0), chest=((-8, 3, -14), (16, 12, 15)),
    neck=(0, 11, -13), neck_box=((-7, 5, -18), (14, 9, 8)),
    head=(0, 11, -17), skull=((-4, 9, -21), (8, 8, 6)), muzzle=((-5, 7, -24), (10, 5, 3)), jaw=(0, 8, -17), jaw_box=((-3, 6, -21), (6, 3, 5)),
    tusk=dict(pivot=(2, 8, -22), box=((2, 3, -23), (1, 6, 1)), tilt=-10, tip=None),
    fore=(7, 9, -8), fore_box=((5, 1, -10), (4, 8, 4)), fore_flipper=((7, 1, -8), (5, 0, -14), (4, 1, 8)),
    rear=(0, 9, 1), rump=((-7, 3, 0), (14, 11, 12)), hips=((-5, 3, 11), (10, 7, 7)),
    hind=(5, 6, 15), hind_box=((3, 1, 13), (4, 5, 4)), hind_flipper=((5, 1, 15), (3, 0, 8), (4, 1, 7)),
    belly=3, chin=(3, 5, 0), hips_back=(0, 3, 18), lean_about=(-8, 3, -4), scale=0.9, root=(-10, -42, -1.6, -3))
CALF = dict(
    body=(0, 6, 0), chest=((-5, 2, -9), (10, 8, 10)),
    neck=(0, 7, -8), neck_box=((-4, 3, -11), (8, 6, 5)),
    head=(0, 8, -10), skull=((-3, 6, -14), (6, 6, 4)),
    muzzle=((-3, 5, -16), (6, 4, 2)), jaw=(0, 6, -10), jaw_box=((-2, 4, -14), (4, 2, 4)),
    tusk=None,
    fore=(4, 6, -5), fore_box=((3, 1, -6), (3, 5, 3)), fore_flipper=((4, 1, -5), (3, 0, -8), (4, 1, 5)),
    rear=(0, 6, 1), rump=((-4, 2, 0), (8, 7, 7)), hips=((-3, 2, 6), (6, 5, 5)),
    hind=(2, 5, 10), hind_box=((1, 1, 8), (3, 4, 3)), hind_flipper=((2, 1, 10), (1, 0, 5), (3, 1, 5)),
    belly=2, chin=(0, 0, 1), hips_back=(0, 2, 11), lean_about=(-5, 2, -2), scale=0.55, root=(-12, -24, -1.5, -1.5))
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
    turn, nod, down, out = f["root"]
    poses = {
        # Threat: the chest up on the fore flippers, the head raised and tipped back to show the tusks.
        "threat": Pose(body=rot(8, about=hips), neck=rot(10), head=rot(13), jaw=rot(-4)),
        # The tusk stab: the head up, then driven down with the body lunging after it.
        "raise": Pose(body=rot(6, about=hips), neck=rot(10), head=rot(14)),
        "stab": Pose(body=pos(0, -0.5 * k, -1.5 * k), neck=rot(-3), head=rot(-3)),
        # Rooting: the neck slides down and out of the chest and the head turns down on it, so the whisker
        # pad works the bottom and the tusks lie back under the chin.
        "rooting": Pose(neck=rot(turn) + pos(0, down, out), head=rot(nod), jaw=rot(-3)),
        # On the way there and back the neck lifts a little while the tusk tips swing past the ground.
        "tusks_clear": Pose(neck=rot(3) + pos(0, 0.5 * k, -1 * k), head=rot(0.5 * nod)),
        # Bellowing: the head raised, the mouth open under the whiskers.
        "bellow": Pose(body=rot(4, about=hips), neck=rot(12), head=rot(14), jaw=rot(-16)),
        # Scratching: rolled a little onto the left side, the right fore flipper up at the neck.
        "lean": Pose(body=rot(0, 0, 10, about=f["lean_about"]), neck=rot(0, 4, 2), head=rot(0, 4, 6),
                     front_leg_right=rot(40, -20, 55)),
        # Hauling out: the head reaches up and over the edge, hooks the tusks down on it, the body heaves up after.
        "reach": Pose(body=rot(14, about=hips), neck=rot(12), head=rot(18), front_leg_right=rot(25), front_leg_left=rot(25)),
        "hook": Pose(body=rot(16, about=hips), neck=rot(-2), head=rot(-4), front_leg_right=rot(10), front_leg_left=rot(30)),
        "heave": Pose(body=rot(10, about=hips) + pos(0, 1 * k, -3 * k), neck=rot(-6) + pos(0, 0, -1 * k), head=rot(-8),
                      front_leg_right=rot(-20), front_leg_left=rot(-10), body_rear=rot(-6)),
    }
    # Asleep: flat on the belly between the flippers. The arms slide up into the body by as much as it sinks, so the
    # flippers lie flat on the ground where they stood. The head rests on the tusk tips; the calf's on its chin.
    lift, nod, sink = f["chin"]
    drawn_in = Pose(**{leg: pos(0, f["belly"], 0) for leg in LEGS})
    poses["asleep"] = Pose(body=pos(0, -f["belly"], 0), neck=rot(lift) + pos(0, -sink, 0), head=rot(nod) + pos(0, -sink, 0)) | drawn_in
    return poses


POSES = make_poses(BULL)     # the main model's, for preview and measure --pose
FIT = {"form": BULL, "poses": POSES}   # the form being built: build() sets it before the animations


def front_leg(f):
    """The right fore flipper: a short arm and the flat hand lying on the ground, pointing forward."""
    leg = Part("front_leg_right", pivot=f["fore"])
    leg.add(Box("front_leg_right", f["fore_box"][1])).at(f["fore_box"][0])
    pivot, origin, size = f["fore_flipper"]
    flipper = leg.add(Part("front_flipper_right", pivot=pivot))
    flipper.add(Box("front_flipper_right", size)).at(origin)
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
    if t["tip"]:
        tip = part.add(Part("tusk_tip_right", pivot=t["tip_pivot"], rotation=(-8, 0, 0)))
        tip.add(Box("tusk_tip_right", t["tip"][1])).at(t["tip"][0])
    return part


def build(form=None):
    """The main model (the bull), or a form: "female" (the cow) or "young" (the calf)."""
    f = BODY[form]
    FIT.update(form=f, poses=make_poses(f))
    mob = Model("walrus")

    body = mob.add(Part("body", pivot=f["body"]))
    body.add(Box("chest", f["chest"][1])).at(f["chest"][0])

    # The neck reaches 4 texels back into the chest, a texel narrower and lower than it, so no clip
    # opens a gap there; the lifts and nods are shared between the neck and the head on it.
    neck = body.add(Part("neck", pivot=f["neck"]))
    neck.add(Box("neck", f["neck_box"][1])).at(f["neck_box"][0])
    head = neck.add(Part("head", pivot=f["head"]))
    for name in ("skull", "muzzle"):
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


def run(mob, length=0.58):
    """The lurch: the hind flippers push together and the body heaves up and forward, nose up; the fore
    flippers land together and the body drops onto them, nose down. One
    rise and one sag a stride, a little twist to one side. The neck turns and slides against the body, so the
    head stays steady over the lurch."""
    anim = mob.animation("run", length, "loop")
    f = FIT["form"]
    k, reach = f["scale"], f["body"][2] - f["head"][2]     # the head's lever on the body's pitch
    u = lambda t: t / length
    heave = lambda t: k * 0.35 * np.sin(2 * np.pi * (u(t) - 0.05))
    pitch = lambda t: 2.0 * np.sin(2 * np.pi * u(t))
    yaw = lambda t: 1.2 * np.sin(2 * np.pi * u(t) + 0.6)
    result = gait.walk(mob, anim, LURCH, swing=12.5, body=gait.body_motion(heave=heave, pitch=pitch, yaw=yaw))
    curve(anim, "neck", "rotation", x=lambda t: -0.6 * pitch(t))
    curve(anim, "neck", "position", y=lambda t: -0.7 * reach * np.radians(pitch(t)))
    curve(anim, "head", "rotation", x=lambda t: -0.4 * pitch(t))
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
    curve(anim, "body_rear", "position", y=0.15)                             # its belly out of the chest's plane
    for side in ("right", "left"):
        curve(anim, f"hind_leg_{side}", "rotation", x=-80, y=wave(8, length, -0.12))
        curve(anim, f"hind_flipper_{side}", "rotation", x=-90)
        out = 14 if side == "right" else -14                                  # a little off the flank
        curve(anim, f"front_leg_{side}", "rotation", x=-60, z=out)
        curve(anim, f"front_flipper_{side}", "rotation", x=-110 + wave(5, length, 0.25))   # trailing, steering


def breathe(mob):
    """The barrel widens and settles, one breath in 3 s: the chest, where the ribs are; the rump keeps its size."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0))


def sway(mob):
    """The heavy head drifts a little to each side and dips."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 8.0, 0.1), y=wave(3, 8.0))


def sniff(mob):
    """The head lifts 6 degrees and comes down again; the chin drops a little with it."""
    length = 1.0
    anim = mob.animation("sniff", length, "once")
    lift = lambda t: np.sin(np.pi * t / length) ** 2
    curve(anim, "head", "rotation", x=lambda t: 6 * lift(t))
    curve(anim, "jaw", "rotation", x=lambda t: -3 * lift(t))


def eat_ground(mob):
    """Rooting for clams: the head goes down (the way in); the snout sweeps to one side and the other
    with the chin working (the loop section, 1.2 to 3.0 s, one sweep); the head comes up."""
    anim = mob.animation("eat_ground", 4.2, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.45, FIT["poses"]["tusks_clear"]).at(1.05, FIT["poses"]["rooting"])
    t.hold(until=3.2)
    t.at(3.7, FIT["poses"]["tusks_clear"]).at(4.2, REST)
    t.add("head", "rotation", y=between(wave(6, 1.8), 1.05, 3.15))     # full from 1.2 to 3.0: the loop
    t.add("jaw", "rotation", x=between(wave(2, 1.8), 1.05, 3.15))
    return t.write()


def sleep(mob):
    """Sinks onto its belly between the flippers (the way in); asleep, one slow heavy breath (the loop
    section); wakes, lifts the head, heaves up on the flippers (the hurry stretch)."""
    anim = mob.animation("sleep", 11.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(2.6, FIT["poses"]["asleep"])
    t.hold(until=7.5)
    t.at(8.4, FIT["poses"]["asleep"] | Pose(neck=rot(4), head=rot(7)))
    t.at(10.8, REST)
    t.add("body", "scale", x=between(0.012 + wave(0.012, 4.0), 2.6, 7.4))     # the loop 3.0 to 7.0: one breath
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
    """Leans onto the left side (the way in); one stroke of the right fore flipper along the neck (the
    loop section, 1.0 to 2.0 s); back onto all four."""
    anim = mob.animation("scratch", 3.0, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.8, FIT["poses"]["lean"])
    t.hold(until=2.2)
    t.at(3.0, REST)
    # Formulas get arrays of times: the stroke is on from 1.0 to 2.0 s, starting and ending still.
    stroke = lambda s: np.where((s >= 1.0) & (s <= 2.0), 16 * np.sin(np.pi * s) ** 2, 0.0)
    t.add("front_leg_right", "rotation", x=stroke)
    return t.write()


def roar(mob):
    """The bull's bellow: head raised, mouth opening under the whiskers (the way in); one long
    call (the loop section, 1.0 to 2.8 s); the head comes down."""
    anim = mob.animation("roar", 3.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance=CLOSE)
    t.at(0, REST).at(0.6, FIT["poses"]["bellow"], ease="out")
    t.hold(until=3.0)
    t.at(3.6, REST)
    pulses = lambda f: between(f, 0.85, 2.95)                            # full from 1.0 to 2.8: the loop
    t.add("jaw", "rotation", x=pulses(wave(4, 1.8)))
    t.add("head", "rotation", x=pulses(wave(2, 1.8, 0.25)))
    return t.write()