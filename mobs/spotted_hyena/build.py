"""The spotted hyena (the main model; the sexes look alike).

Size: a real hyena stands about 0.8 m at the shoulder and is 1.3 m long (head and body). Our lynx (real
shoulder 0.65 m) stands 13 texels at the back and is 20.5 long; the hyena, larger in life, keeps that
relation: shoulders at 14, rump at 12, 26 long from the nose to the rump, 8 wide; the head carried up,
its crown at 16, 2 above the shoulders, the highest point the ear tips at 19.

Part list (texels, w x h x l):
  body              chest 8x7x9, y 7..14; rump 8x5x6, y 7..12 behind it: the back drops 2 from the
                    shoulders to the rump, the hyena's slope
    head            pivot inside the chest at the neck's root, so the neck and the head go down together
      neck          a deep thick neck 6x6x9 rising 19 deg forward about the chest's top front edge: its top runs
                    on from the shoulders up to the crown (y 14 to 15 over 3 texels), the throat in one line
                    from under the jaw to the chest's bottom (y 7.5); both ends buried in every pose. As wide as
                    the skull: their sides are painted in one shade where they overlap (texture.py, nape)
      skull 6x6x5 with the muzzle 4x3x2 at its bottom front, the head carried up, its crown 2 above the
                    shoulders, 3 in front of the chest
      ear_right/left  broad round ears 3x3x1 on the skull's top, 1 out over its sides, 1 in from its back
    front_leg_right/left, hind_leg_right/left  plain columns 3x8x3, 1 into the body, flush with its
                    sides and ends: 7 below the body
    tail            2x2x6 from the rump's top back edge (clear of the hind legs), hanging 60 deg down; the black brush painted
  12 boxes, none of them planes.

Proportion sheet (against the body length 15 = chest 9 + rump 6; the closest mobs: the lynx, 13 boxes,
legs 3x3, head 7/12 = 0.58 of the body; the vanilla wolf):
  head 5 + muzzle 2 = 7 long = 0.47 of the body, 6 wide on the 8-wide body; the neck 4 more
  legs 7 below the body = 0.47 of it, 3x3 = 3/8 of the body's width (as the lynx)
  shoulders 14, rump 12, skull y 10..16, ear tips 19

Signature features: the back sloping from high shoulders to the low rump, the big head on the thick
neck carried up and forward, the round ears; the spots, the dark muzzle and the black tail brush are painted.

Face (front of the skull, 6 wide x 6 high, top row first; E eye, M muzzle, N nose, m mouth):
      . . . . . .     y 15   brow
      . E . . E .     y 14   eyes 1 texel each at x -2 and x 1 (columns 1 and 4), 2 apart
      . . . . . .     y 13   above the muzzle's top
      . N N N N .     y 12   muzzle 4 wide, centred, rows y 10..12, 2 long; nose across its top row
      . M M M M .     y 11
      . m m m m .     y 10   the mouth line
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_RISE = 19      # degrees; the neck at rest, rising forward from the chest's top front edge
TAIL_HANG = 60      # degrees; the tail at rest, hanging back and down

# The body per form (texels, w x h x l; *_at: a box's left, bottom, front corner). The adult above.
ADULT = dict(body_pivot=(0, 10, 0), head_pivot=(0, 11, -6), chest=(8, 7, 9), chest_at=(-4, 7, -7), rump=(8, 5, 6),
             neck=(6, 6, 9), neck_front=-12, skull=(6, 6, 5), skull_at=(-3, 10, -15),
             muzzle=(4, 3, 2), ear=(3, 3, 1), ear_out=1, leg=(3, 8, 3), tail=(2, 2, 6))
# The cub of a few months (young): shoulders 10 high (0.71 of the adult's 14), the body 10 long and 6
# wide, legs 2x2 showing 5 (the adult's 7); a larger head for its body (skull 6x5x4 and muzzle 2 on a
# 6-wide body), the neck 4 thick, the crown 2 above the shoulders, small ears 2x2; the back slopes 1 instead of 2. Its poses are the
# adult's at 5/7 (poses()).
CUB = dict(body_pivot=(0, 7, 1), head_pivot=(0, 8, -3), chest=(6, 5, 6), chest_at=(-3, 5, -4), rump=(6, 4, 4),
           neck=(4, 4, 7), neck_front=-8, skull=(6, 5, 4), skull_at=(-3, 7, -11),
           muzzle=(4, 2, 2), ear=(2, 2, 1), ear_out=0, leg=(2, 6, 2), tail=(2, 2, 3))
BODY = {None: ADULT, "young": CUB}

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a transverse gallop: the hind feet land one after the other, then the fore feet; it begins
# with the left hind foot like the walk. Each foot is down 24 % of the stride.
GALLOP = {"hind_left": (0.0, 0.24), "hind_right": (0.1, 0.24), "fore_left": (0.45, 0.24), "fore_right": (0.55, 0.24)}
RUN_SWING = 40
RUN = 0.314          # seconds per gallop stride: a 2.83 block stride, the plan's 9 blocks/s (#253)
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.1}   # the passive parts arrive a little after the rest


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


def poses(k=1.0, hips=(0, 8, 6), front_hips=(0, 8, -6), drop=7, flat=1, long_head=0):
    """The poses for a model whose legs are k times the adult's (every move in texels times k), with
    its hips, the height of its belly (drop, how far it sinks to lie) and how far a folded leg then rises to
    lie flat on the ground; long_head: degrees less that the head goes down
    where it is longer against the legs. Offsets from rest: on head and body +x
    lifts the nose; on a leg +x swings the foot forward; on the tail (hanging 60 deg) -x lifts it."""
    def at(x, y, z):
        return pos(x * k, y * k, z * k)

    # Lying like a sphinx, as the wolves: the belly on the ground, the forelegs flat in front of it, the hind
    # legs folded forward along the flanks, the skull on the forepaws, the tail on the ground behind.
    fold = Pose(front_leg_right=rot(90) + pos(-0.4, flat, 0), hind_leg_right=rot(90) + pos(0.5, flat, 0))
    lying = Pose(body=pos(0, -drop, 0), tail=rot(-24, 24, 0), ear_right=rot(6), ear_left=rot(6)) | fold | fold.mirrored()
    # Sitting, on the way down and up: the rump lowered about the front hips, the forelegs straight.
    haunch = Pose(hind_leg_right=rot(60) + at(0.5, 0.4, 1.5))
    sit = Pose(body=rot(28, about=front_hips), head=rot(-24) + at(0, 0, -0.6), tail=rot(-42)) | legs(rot(-28)) \
        | haunch | haunch.mirrored()
    return {
        # Whoop: the head and neck swing down from the raised rest almost to the ground, sliding 2 out of
        # the chest so the throat clears the front legs, the front dipping a little onto the forelegs.
        "whoop_low": Pose(body=rot(-3, about=hips), head=rot(-39 + long_head) + at(0, 0, -2), ear_right=rot(8), ear_left=rot(8)),
        # Eating: braced over the kill, the front low, the head reaching down in front of the forelegs.
        "feeding": Pose(body=at(0, -1.5, 0) + rot(-5, about=hips), head=rot(-34 + long_head) + at(0, -0.3, -2),
                        ear_right=rot(6), ear_left=rot(6), tail=rot(-10)) | legs(at(0, 1.5, 0), at(0, 1.5, 0)),
        # The bite: the head draws back, then lunges forward and snaps; ears back, the tail up.
        "gather": Pose(head=rot(8) + at(0, 0.3, 0.8), ear_right=rot(16), ear_left=rot(16), tail=rot(-20)),
        "bite": Pose(head=rot(-10) + at(0, -0.4, -1.5), ear_right=rot(18), ear_left=rot(18), tail=rot(-30)),
        "lying": lying,
        "sleeping": lying | Pose(head=rot(-3), ear_right=rot(18), ear_left=rot(18)),
        "sit": sit,
    }


POSES = poses()   # the adult's, for preview --pose and measure --pose


def fit(mob):
    """The poses for the model being built: its legs against the adult's, its hips, its belly's height."""
    front, hind = mob.part("front_leg_right").pivot, mob.part("hind_leg_right").pivot
    k = (hind[1] - 1) / 7                                   # the leg showing below the body, the adult's 7
    small = k < 1                                           # the cub: 2 deep legs, a longer head for them
    return poses(k, (0, *hind[1:]), (0, *front[1:]), drop=hind[1] - 1, flat=0 if small else 1, long_head=9 if small else 0)


def _hip(box):
    """A leg's pivot: the top middle; for a 3-wide leg half a texel towards the mob's middle and
    front, the same on both sides through the mirror."""
    return (box.from_[0] + box.size[0] // 2, box.to[1], box.from_[2] + box.size[2] // 2)


def build(form=None):
    """The main model (the adult), or the form "young" (the cub: smaller, a larger head, near-black)."""
    size = BODY[form]
    mob = Model("spotted_hyena")

    body = mob.add(Part("body", pivot=size["body_pivot"]))
    chest = body.add(Box("chest", size["chest"])).at(size["chest_at"])
    rump = body.add(Box("rump", size["rump"])).attach(chest, "back", align=["bottom"])

    head = body.add(Part("head", pivot=size["head_pivot"]))   # the neck's root, inside the chest's front
    # Raised about the chest's top front edge: the top goes on from the back up to the crown, the throat
    # from under the jaw down to the chest's bottom; the front end lies in the skull, the back end stays in the chest.
    neck = head.add(Part("neck", pivot=chest.point("top", "front"), rotation=(NECK_RISE, 0, 0)))
    width, height, _ = size["neck"]
    neck.add(Box("neck", size["neck"])).at((-width // 2, neck.pivot[1] - height, size["neck_front"]))
    skull = head.add(Box("skull", size["skull"])).at(size["skull_at"])   # around the raised neck's front end
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", size["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 1, "right": size["ear_out"]})
    ear.pivot = (ear_box.from_[0] + ear_box.size[0] // 2, *ear_box.point("bottom", "back", "right")[1:])
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", size["leg"])).attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", size["leg"])).attach(rump, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    stub = tail.add(Box("tail", size["tail"])).attach(rump, "back", align=["top"])
    tail.pivot = stub.point("top", "front")

    for animate in (walk, run, breathe, sway, gestures, whoop, eat_ground, attack, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def walk(mob):
    """Lateral-sequence walk with weight: the heavy shoulders roll and the body sinks onto each fore
    foot; the head stays level; ears and tail follow late, once a stride."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=18,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.3, surge=0.25, sway=0.15))
    curve(anim, "head", "rotation", x=wave(-0.8, 0.5, -0.05),   # level against the pitch
          y=wave(3, 1.0, -0.1), z=wave(-0.8, 1.0, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(2, 1.0, -0.25), z=side * wave(1.5, 1.0, -0.3))
    curve(anim, "tail", "rotation", y=wave(6, 1.0, -0.25))
    return result


def landing_jolt(mob, footfalls, swing, cycle):
    """How far stiff legs push the body up and down at each landing, over a cycle: taken off the heave, the
    body rides on one smooth bound and the legs give way instead."""
    legs = {role: gait.leg(mob, name) for role, name in gait.roles(mob).items()}
    longest = max(footfalls, key=lambda role: legs[role].length)
    stride = gait.stride_from_swing(legs[longest], footfalls[longest][1], swing)
    phase = np.linspace(0, 1, 201)
    height = np.mean([gait.cycle(legs[role], *footfalls[role], stride, 1.0, phase)[1] for role in footfalls], axis=0)
    return lambda s: np.interp(np.asarray(s) / cycle % 1, phase, height)


def run(mob):
    """The gallop of a chase: the head low and forward, the ears back, the tail lifted. The body
    rocks once a stride and the neck turns against it, so the head glides."""
    anim = mob.animation("run", RUN, "loop")
    rock = wave(2, RUN, 0.1)
    jolt = landing_jolt(mob, GALLOP, RUN_SWING, RUN)
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(
        pitch=rock, heave=lambda s: -0.6 + wave(0.3, RUN, 0.85)(s) - jolt(s)))
    curve(anim, "head", "rotation", x=lambda s: -6 - 1.3 * rock(s))
    for ear in EARS:
        curve(anim, ear, "rotation", x=14 + wave(3, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-25 + wave(6, RUN, -0.2))
    return result


def breathe(mob):
    """Breathing while it stands: the body widens 0 to 2.5 % and rises a third as much, one breath
    in 1.75 s; head, legs and tail keep their size and place (the lynx's numbers)."""
    anim = mob.animation("breathe", 1.75, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the low head drifts a little to each side, nods and tilts with it."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(4, 6.0), z=wave(1.5, 6.0, 0.05))


def gestures(mob):
    """Played by the game at random on top of what the mob does: a round ear flicks back and out;
    the sniff, the nose lifted into the air and down again."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("sniff", 0.9, "once")
    curve(anim, "head", "rotation", x=lambda s: 4 * (1 - np.cos(2 * np.pi * s / 0.9)))


def whoop(mob):
    """The long call: the head and neck go down almost to the ground; with the whoop the head lifts
    a little and sinks again (the loop section, one whoop of 1.2 s); then up again."""
    anim = mob.animation("whoop", 2.9, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.7, fit(mob)["whoop_low"], lag=LATE)
    t.hold(until=2.15, lag={})
    t.at(2.8, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(lambda s: 4 * (1 - np.cos(2 * np.pi * (s - 0.9) / 1.2)), 0.9, 2.1))
    return t.write()


def eat_ground(mob):
    """Braced over the kill: the head down at it, a tearing tug up and back with a twist (the loop
    section, one tug), then up again."""
    anim = mob.animation("eat_ground", 2.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, fit(mob)["feeding"], lag=LATE)
    t.hold(until=1.85, lag={})
    t.at(2.5, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(lambda s: 5 * (1 - np.cos(2 * np.pi * (s - 0.8))), 0.8, 1.8),
          z=between(lambda s: 6 * np.sin(2 * np.pi * (s - 0.8)), 0.8, 1.8))
    return t.write()


def attack(mob):
    """The lunging bite: the head draws back, ears flat and the tail up, then lunges forward and
    snaps (the hit), holds the grip a moment and lets go. Head, ears and tail only."""
    anim = mob.animation("attack", 0.9, "once")
    t = Timeline(anim)
    pose = fit(mob)
    t.at(0, REST).at(0.12, pose["gather"], ease="out")
    t.at(0.3, pose["bite"], ease="in")                                    # speeds up into the bite
    t.hold(until=0.42, lag={})
    t.at(0.85, REST, ease="in_out", lag={"ear_right": 0.04, "ear_left": 0.04})
    return t.write()


def sleep(mob):
    """Lies down on its belly through the sit (the way in), sleeps, one slow breath (the loop section),
    then the way out: it wakes and looks round and gets up front first through the sit (the card's hurry
    stretch)."""
    anim = mob.animation("sleep", 9.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    pose = fit(mob)
    t.at(0, REST).at(1.0, pose["sit"], ease="in_out", lag=LATE)
    t.at(1.9, pose["lying"], ease="in", lag=LATE)                 # the weight drops onto the belly
    t.at(2.6, pose["sleeping"], lag=LATE)
    t.hold(until=5.4, lag={})                                     # asleep, one breath of 2.7 s
    t.at(5.9, pose["lying"], ease="out", lag={})                  # wakes, the head comes up
    t.hold(until=6.9, lag={})
    t.at(7.9, pose["sit"], ease="in_out", lag=LATE)               # up in front first
    t.at(8.8, REST, ease="in_out", lag=LATE)                      # then the rump: it stands
    t.add("body", "scale", x=between(lambda s: 0.0125 * (1 - np.cos(2 * np.pi * (s - 2.7) / 2.7)), 2.7, 5.4))
    t.add("head", "rotation", y=between(wave(12, 1.0), 5.9, 6.9))
    return t.write()
