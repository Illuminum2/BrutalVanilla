"""The spotted hyena (the main model; the sexes look alike).

Size: a real hyena stands about 0.8 m at the shoulder and is 1.3 m long (head and body). Our lynx (real
shoulder 0.65 m) stands 13 texels at the back and is 20.5 long; the hyena, larger in life, keeps that
relation: shoulders at 14, rump at 12, 26 long from the nose to the rump, 8 wide; the head carried up,
its crown at 16, 2 above the shoulders, the highest point the ear tips at 19.

Part list (texels, w x h x l):
  body              chest 8x7x9, y 7..14; rump 8x5x6, y 7..12 behind it: the back drops 2 from the
                    shoulders to the rump, the hyena's slope (the ibex's chest-and-rump build)
    head            pivot inside the chest at the neck's root, so the neck and the head go down together
      neck          a long thick neck 4x5x7 rising 30 deg forward about the chest's top front edge (3 of it
                    behind that edge, inside the chest): its top runs on from the shoulders up to the skull's
                    back (y 14 to 15.7 over 3 texels), its underside from the chest's front (y 8.2) up to the
                    skull's bottom back edge (y 10); both ends buried, no step, no corner; 1 narrower than
                    the skull on each side
      skull 6x6x5 with the muzzle 4x3x2 at its bottom front, the head carried up, its crown 2 above the
                    shoulders, 3 in front of the chest
      ear_right/left  round ears 2x3x1 on the skull's top outer corners, 1 in from its back (the roundness painted)
    front_leg_right/left, hind_leg_right/left  plain columns 3x8x3, 1 into the body, flush with its
                    sides and ends: 7 below the body
    tail            2x2x6 from the rump's top back edge (clear of the hind legs), hanging 60 deg down; the black brush painted
    neck_filler     4x4x3 inside the chest's front at rest, shown when the head reaches forward
  12 boxes, none of them planes, and the hidden filler.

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

NECK_RISE = 30      # degrees; the neck at rest, rising forward from the chest's top front edge
TAIL_HANG = 60      # degrees; the tail at rest, hanging back and down

# The body per form (texels, w x h x l; *_at: a box's left, bottom, front corner). The adult above.
ADULT = dict(body_pivot=(0, 10, 0), head_pivot=(0, 11, -6), chest=(8, 7, 9), chest_at=(-4, 7, -7), rump=(8, 5, 6),
             neck=(4, 5, 7), neck_at=(-2, 9, -11), filler=(4, 4, 3), filler_at=(-2, 9, -7), skull=(6, 6, 5),
             skull_at=(-3, 10, -15),
             muzzle=(4, 3, 2), ear=(2, 3, 1), leg=(3, 8, 3), tail=(2, 2, 6))
# The cub of a few months (young): shoulders 10 high (0.71 of the adult's 14), the body 10 long and 6
# wide, legs 2x2 showing 5 (the adult's 7); a larger head for its body (skull 6x5x4 and muzzle 2 on a
# 6-wide body), the neck 4 thick, the crown 2 above the shoulders, small ears 2x2; the back slopes 1 instead of 2. Its poses are the
# adult's at 5/7 (poses()).
CUB = dict(body_pivot=(0, 7, 1), head_pivot=(0, 8, -3), chest=(6, 5, 6), chest_at=(-3, 5, -4), rump=(6, 4, 4),
           neck=(4, 4, 7), neck_at=(-2, 6, -8), filler=(4, 3, 2), filler_at=(-2, 6, -4), skull=(6, 5, 4),
           skull_at=(-3, 7, -11),
           muzzle=(4, 2, 2), ear=(2, 2, 1), leg=(2, 6, 2), tail=(2, 2, 3))
BODY = {None: ADULT, "young": CUB}

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a transverse gallop: the hind feet land one after the other, then the fore feet; it begins
# with the left hind foot like the walk. Each foot is down 28 % of the stride.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.235          # seconds per gallop stride: with swing 34 a 2.11 block stride, the plan's 9 blocks/s (#253)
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


def poses(k=1.0, hips=(0, 8, 6), lie_down=6, front_angle=30):
    """The poses for a model whose legs are k times the adult's (every move in texels times k), with
    its hind hips, how far its body sinks to lie (the belly 1 above the ground) and the angle that
    lifts its shoulders by that much about the hind hips. Offsets from rest: on head and body +x
    lifts the nose; on a leg +x swings the foot forward; on the tail (hanging 60 deg) -x lifts it."""
    def at(x, y, z):
        return pos(x * k, y * k, z * k)

    # Lying on the belly: the body down, the forelegs folded forward, the hind legs stretched back,
    # the head low on the forepaws, the tail out behind on the ground. The raised neck already holds
    # the head up: tipped down a little, not scaled, the skull's underside comes to rest at about y 3.5,
    # on top of the folded forelegs.
    lying = Pose(body=pos(0, -lie_down, 0), head=rot(-4) + pos(0, 0, 1), tail=rot(-48),
                 ear_right=rot(10), ear_left=rot(10)) | legs(rot(90), rot(-90))
    return {
        # Whoop: the head and neck swing down from the raised rest almost to the ground (the muzzle
        # about 2 above it), the front dipping a little onto the forelegs; the skull clear of the front
        # legs (the neck filler closes the chest).
        "whoop_low": Pose(body=rot(-3, about=hips), head=rot(-46) + at(0, 0, -0.5), ear_right=rot(8), ear_left=rot(8)),
        # Eating: braced over the kill, the front low, the head down at it.
        "feeding": Pose(body=at(0, -1.5, 0) + rot(-5, about=hips), head=rot(-47) + at(0, 0.5, -2),
                        ear_right=rot(6), ear_left=rot(6), tail=rot(-10)) | legs(at(0, 1.5, 0), at(0, 1.5, 0)),
        # The bite: the head draws back, then lunges forward and snaps; ears back, the tail up.
        "gather": Pose(head=rot(8) + at(0, 0.3, 0.8), ear_right=rot(16), ear_left=rot(16), tail=rot(-20)),
        "bite": Pose(head=rot(-10) + at(0, -0.4, -1.5), ear_right=rot(18), ear_left=rot(18), tail=rot(-30)),
        "lying": lying,
        "sleeping": lying | Pose(head=rot(-7) + pos(0, 0, 1), ear_right=rot(22, 0, -8), ear_left=rot(22, 0, 8)),
        # Halfway down, the head up and forward, clear of the folding forelegs.
        "lying_down": REST.blend(lying, 0.5) | Pose(head=rot(2)),
        "awake": lying | Pose(head=pos(0, 0, 0.5)),
        # Getting up front first: the body turned about the hind hips, still down; the hind legs still flat.
        "front_up": Pose(body=rot(front_angle, about=hips) + pos(0, -lie_down, 0), head=rot(-front_angle + 14),
                         tail=rot(-75)) | legs(rot(-front_angle), rot(-90 - front_angle)),
    }


POSES = poses()   # the adult's, for preview --pose and measure --pose


def fit(mob):
    """The poses for the model being built: its legs against the adult's, its hips, its lying depth."""
    front, hind = mob.part("front_leg_right").pivot, mob.part("hind_leg_right").pivot
    k = (hind[1] - 1) / 7                                   # the leg showing below the body, the adult's 7
    lie_down = hind[1] - 2                                  # the belly 1 above the ground
    angle = round(float(np.degrees(np.arcsin(lie_down / (hind[2] - front[2])))))
    return poses(k, (0, hind[1], hind[2]), lie_down, angle)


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
    # Raised about the chest's top front edge: the top goes on from the back up to the skull, the back
    # end (3 behind the edge) sinks into the chest, the front end into the skull.
    neck = head.add(Part("neck", pivot=chest.point("top", "front"), rotation=(NECK_RISE, 0, 0)))
    neck.add(Box("neck", size["neck"])).at(size["neck_at"])
    # A hidden filler in the chest's front: what shows when the head reaches forward and down to eat or whoop.
    head.add(Box("neck_filler", size["filler"])).at(size["filler_at"])
    skull = head.add(Box("skull", size["skull"])).at(size["skull_at"])   # around the raised neck's front end
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", size["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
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
    foot; the head, carried low, nods a little after it; ears and tail follow late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=18,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.3, surge=0.25, sway=0.15))
    curve(anim, "head", "rotation", x=wave(-0.8, 0.5, -0.05) + wave(1.5, 0.5, -0.15),   # level against the pitch, a nod after it
          y=wave(3, 1.0, -0.1), z=wave(-0.8, 1.0, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.25), z=side * wave(2, 1.0, -0.3))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.25), x=wave(3, 0.5, -0.25))
    return result


def run(mob):
    """The gallop of a chase: the head low and forward, the ears back, the tail lifted; head and tail
    rock with the strides."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=-6 + wave(-4, RUN / 2, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=14 + wave(4, RUN / 2, -0.15))
    curve(anim, "tail", "rotation", x=-25 + wave(6, RUN / 2, -0.2))
    return result


def breathe(mob):
    """Breathing while it stands: the body widens 0 to 2.5 % and rises a third as much, one breath
    in 1.75 s; head, legs and tail keep their size and place (the lynx's numbers)."""
    anim = mob.animation("breathe", 3.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the low head drifts a little to each side, nods and tilts, out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3), z=wave(1.5, 6.0, 0.05))


def gestures(mob):
    """Played by the game at random on top of what the mob does: a round ear flicks back and out;
    the sniff, the nose lifted to work the air in three quick nods."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))
    anim = mob.animation("sniff", 1.2, "once")
    curve(anim, "head", "rotation", x=between(6 + wave(2, 0.2), 0.0, 1.2, fade=0.35))


def whoop(mob):
    """The long call: the head and neck go down almost to the ground; with each whoop the head lifts
    a little and sinks again (the loop section, four whoops of 1.2 s); then up again."""
    anim = mob.animation("whoop", 6.4, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.7, fit(mob)["whoop_low"], lag=LATE)
    t.hold(until=5.7, lag={})
    t.at(6.3, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(4 + wave(-4, 1.2), 0.9, 5.7, fade=0.3))
    return t.write()


def eat_ground(mob):
    """Braced over the kill: the head down at it, tearing tugs up and back with a twist (the loop
    section, four tugs), then up again."""
    anim = mob.animation("eat_ground", 4.0, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, fit(mob)["feeding"], lag=LATE)
    t.hold(until=3.3, lag={})
    t.at(3.9, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(wave(6, 0.5, -0.25) + 6, 0.7, 3.2, fade=0.2),
          y=between(wave(4, 0.5), 0.7, 3.2, fade=0.2), z=between(wave(6, 1.0), 0.7, 3.2, fade=0.2))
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
    """Lies down on its belly (the way in), sleeps with slow breathing and an ear twitch (the loop
    section), then the way out: it wakes and looks round, gets up front first (the card's hurry
    stretch), and shakes."""
    anim = mob.animation("sleep", 14.6, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    late = {"head": 0.1, "ear_right": 0.15, "ear_left": 0.15, "tail": 0.2}
    down = {"ear_right": 0.15, "ear_left": 0.15, "tail": 0.2}   # lying down, the head leads: it must clear the forelegs
    t.at(0, REST)
    pose = fit(mob)
    t.at(1.2, pose["lying_down"], lag=down)
    t.at(2.2, pose["lying"], ease="in", lag=late)                 # the weight drops onto the belly
    t.at(2.8, pose["sleeping"], lag=late)
    asleep = (3.0, 8.4)                                           # the loop section: two breaths of 2.7 s
    t.hold(until=8.6, lag={})
    wake = 9.2
    t.at(wake, pose["awake"], lag={})                             # wakes, the head comes up
    t.hold(until=10.4, lag={})                                    # and looks round
    t.at(11.8, pose["front_up"], lag=late)                                # up in front first
    t.at(13.0, REST, lag=late)                                    # then the rump: it stands
    t.add("body", "scale", x=between(wave(0.018, 2.7), *asleep))  # slow breathing, 2.7 s a breath
    t.add("head", "rotation", x=between(wave(1, 2.7, -0.1), *asleep),
          y=between(wave(12, 1.2, -wake / 1.2), wake, 10.4))
    t.add("ear_left", "rotation", x=twitch(5.6, -12))
    shake_at = 13.3
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.0, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1), ("tail", 12, 0.2)):
        shake = wave(amount, 0.22, -(shake_at + delay) / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.2, fade=0.1))
    return t.write()
