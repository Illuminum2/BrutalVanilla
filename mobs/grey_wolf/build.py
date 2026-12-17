"""The grey wolf, its main model and its forms (old, young): a rework of vanilla's wolf, its silhouette kept (a deep maned
chest, a slimmer body behind it, a square head with a long muzzle, upright ears, a hanging tail),
built from a few clean boxes with the detail painted.

Size: a real grey wolf is 1.05-1.6 m head and body, 0.6-0.85 m at the shoulder; the card says
1.3 x 0.85 x 0.4 blocks -> about 21 long (head and body, no tail), 14 to the shoulder, 8 wide
(the mane). Larger than the lynx (body 12, back 13), as in life.

Part list (texels, w x h x l):
  body              chest 8x7x7, y 7..14, z -8..-1 (the mane, the vanilla wolf's "mane" box);
                    rump 6x6x7, y 7..13, z -1..6, a texel lower and narrower behind
    head            a cube 6x6x5, its top at 16, 1 into the chest; muzzle 4x3x3 at its bottom
      ear_right/left  2x3x1 on the head's top outer corners, upright
    front_leg_right/left, hind_leg_right/left  plain columns 2x8x3, 7 below the body, 1 inside it,
                    flush with the chest's and rump's sides and ends (hind legs 2 apart, front 4)
    tail            2x9x3 hanging from the rump's top back edge, swung back 25 deg
  11 boxes. The forms change only these measures (MEASURES); every part, pivot and pose follows.

Proportion sheet (against the body length 14; the closest mobs: lynx 13 boxes, vanilla wolf 10):
  head 5 + muzzle 3 = 8 long = 0.57 of the body (lynx 0.58); 6 wide on the 8-wide chest (vanilla 6 on 8)
  legs 7 below the body = 0.5 of it, 2x3 = 2/8 of the chest's width (vanilla wolf 2/8, lynx 3/8)
  back 14 at the shoulder, 13 at the rump, head top 16, ear tips 19

Signature features: the long muzzle, the upright ears, the deep maned chest over a slim rump, the
low hanging bushy tail; the mask, saddle and pale belly are painted.

Face (front of the head, 6 wide x 6 high, top row first; E eye, B brow, M muzzle, C pale cheek):
      . . . . . .     y 15
      . B . . B .     y 14   pale brows over the eyes
      E E . . E E     y 13   eyes 2 wide on the outer columns, 2 apart
      C M M M M C     y 12   muzzle 4 wide, centred, rows y 10..12, 3 long; the cheeks beside it pale
      C M M M M C     y 11
      C M M M M C     y 10
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# The measures of each model (texels, w x h x l): the main model, the old wolf (a deeper mane and
# neck, a longer, heavier skull) and the pup (a shorter body on shorter legs, a big head for its
# size with a short muzzle, small round ears, a short tail).
MEASURES = {
    None: dict(chest=(8, 7, 7), rump=(6, 6, 7), head=(6, 6, 5), muzzle=(4, 3, 3), ear=(2, 3, 1), leg=(2, 8, 3), tail=(2, 9, 3)),
    "old": dict(chest=(8, 8, 7), rump=(6, 6, 7), head=(6, 6, 6), muzzle=(4, 3, 3), ear=(2, 3, 1), leg=(2, 8, 3), tail=(2, 9, 3)),
    "young": dict(chest=(6, 5, 5), rump=(6, 4, 5), head=(6, 5, 4), muzzle=(4, 2, 2), ear=(2, 2, 1), leg=(2, 6, 3), tail=(2, 5, 2)),
}
TAIL_HANG = -25   # degrees: the tail's tip swung back from hanging straight down


# The gaits (behaviour.md, Gait), each beginning with the left hind foot landing.
WOLF_WALK = gait.WALK                                  # lateral sequence, each foot down 65 %
WOLF_TROT = gait.TROT                                  # diagonal pairs, each down 45 %: a short float
# The rotary gallop: the hind feet land one after the other, then the fore feet in the turning
# order (left hind, right hind, right fore, left fore), each down 25 %, a flight after the fore feet.
GALLOP = {"hind_left": (0.0, 0.25), "hind_right": (0.1, 0.25), "fore_right": (0.42, 0.25), "fore_left": (0.52, 0.25)}
RUN, RUN_SWING = 0.26, 32   # seconds a gallop stride: a 2.2 block stride, the plan's 8.5 blocks/s (#253)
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


def sides(**right):
    """A pose given for the right side, with its mirror on the left."""
    pose = Pose(**right)
    return pose | pose.mirrored()


def poses(front_hips, hind_hips, drop, hind_out, head_lift=0):
    """The poses of a model whose front and hind hips are at those points, whose body's underside is
    `drop` above the ground, whose folded hind legs move `hind_out` sideways to lie beside the chest,
    and whose lying head is lifted `head_lift` so its chin rests on the forepaws as the main model's does."""
    # Sitting the dog way: the rump goes down about the front hips, the front legs stay straight under
    # the raised chest, the hind legs fold forward along the flanks; the head stays level.
    sit = Pose(body=rot(30, about=front_hips), head=rot(-28) + pos(0, 0.3, -0.6), tail=rot(-65)) \
        | legs(rot(-30), rot(60) + pos(0, 0.4, 1.5))
    # Howling: the head thrown up and back, the ears laid back, the chest lifted a little.
    howl = Pose(body=rot(-4, about=hind_hips), head=rot(48) + pos(0, 0.5, -1.2), ear_right=rot(22), ear_left=rot(22),
                tail=rot(6)) | legs(rot(4), None)
    # Lying like a sphinx, the head on the forepaws, the hind legs folded forward beside the chest,
    # the tail laid round on the ground.
    lying = Pose(body=pos(0, -drop, 0), head=rot(-4) + pos(0, head_lift, 0), tail=rot(-62, 40, 0)) | sides(
        front_leg_right=rot(90) + pos(0, 1, 0), hind_leg_right=rot(90) + pos(hind_out, 1, 0))
    sleeping = lying | Pose(head=rot(-6, 0, 5) + pos(0, head_lift, 0), ear_right=rot(14), ear_left=rot(14))
    stretch = Pose(body=rot(-14, about=hind_hips), head=rot(10), tail=rot(-20)) | legs(rot(70), rot(14))
    gather = Pose(head=rot(8) + pos(0, 0.3, 0.6), ear_right=rot(14), ear_left=rot(14))
    bite = Pose(head=rot(-16) + pos(0, -0.4, -1.0), ear_right=rot(18), ear_left=rot(18))
    feeding = Pose(body=pos(0, -1.5, 0) + rot(-6, about=hind_hips), head=rot(-45) + pos(0, -1.2, -0.6),
                   ear_right=rot(6), ear_left=rot(6), tail=rot(8)) | legs(pos(0, 1.5, 0), pos(0, 1.5, 0))
    return {"sit": sit, "howl": howl, "lying": lying, "sleeping": sleeping, "stretch": stretch,
            "gather": gather, "bite": bite, "feeding": feeding}


SHAKE_STANCE = Pose(ear_right=rot(10), ear_left=rot(10))
POSES = poses(front_hips=(0, 8, -7), hind_hips=(0, 8, 4), drop=7, hind_out=2.5)   # the main model's, for preview and measure


def _hip(box):
    """The top middle of a 3-deep leg box has no whole-texel z: the pivot sits half a texel towards
    the front."""
    return ((box.from_[0] + box.to[0]) // 2, box.to[1], (box.from_[2] + box.to[2]) // 2)


def build(form=None):
    m = MEASURES[form]
    mob = Model("grey_wolf")

    drop = m["leg"][1] - 1                     # the body's underside: the legs reach 1 into it
    chest_w, chest_h, chest_l = m["chest"]
    rump_w, rump_h, rump_l = m["rump"]
    body = mob.add(Part("body", pivot=(0, drop + 3, 0)))
    chest = body.add(Box("chest", m["chest"])).at((-chest_w // 2, drop, -1 - chest_l))
    rump = body.add(Box("rump", m["rump"])).at((-rump_w // 2, drop, -1))

    head = body.add(Part("head", pivot=(0, drop + chest_h - 2, -1 - chest_l)))   # the neck, at the chest's front face
    skull = head.add(Box("head", m["head"])).attach(chest, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", m["muzzle"])).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", m["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    hips = {}
    for name, torso, end in (("front_leg_right", chest, "front"), ("hind_leg_right", rump, "back")):
        leg = Part(name)
        column = leg.add(Box(name, m["leg"])).attach(torso, "bottom", align=["right", end], inset=1)
        leg.pivot = hips[name] = _hip(column)
        body.add(leg)
        body.add(mirror(leg))

    tail_w, tail_h, tail_l = m["tail"]
    top, back = drop + rump_h - 1, rump_l - 1      # just under the rump's top back edge
    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    tail.add(Box("tail", m["tail"])).at((-tail_w // 2, top - tail_h, back - 1))   # 1 into the rump
    tail.pivot = (0, top, back)

    front_hips = (0,) + hips["front_leg_right"][1:]
    hind_hips = (0,) + hips["hind_leg_right"][1:]
    chin = chest_h + 2 - m["head"][1]               # the head's underside above the body's, 3 on the main model
    pose = poses(front_hips, hind_hips, drop, (chest_w - rump_w) / 2 + 1.5, head_lift=3 - chin)
    for animate in (walk, trot, run, breathe, sway, gestures, sit, howl, shake, sleep, eat_ground, attack):
        animate(mob, pose)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, form=form))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, form=form))
    return mob


def walk(mob, pose):
    """The lateral four-beat walk with a little weight: the shoulders roll and dip onto each fore
    foot; the head nods softly after the body, the ears bob late, the tail swings after the hips."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WOLF_WALK, swing=22,
                       body=gait.body_motion(roll=1.0, pitch=0.7, heave=0.25, surge=0.2, sway=0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.15), y=wave(2, 1.0, -0.1))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, 0.5, -0.25))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.25), x=wave(3, 0.5, -0.25))
    return result


def trot(mob, pose):
    """The wolf's travel gait: diagonal pairs, the back level, the head steady and a little low, the
    tail hanging and swinging a little."""
    anim = mob.animation("trot", 0.6, "loop")
    result = gait.walk(mob, anim, WOLF_TROT, swing=26, body=gait.body_motion(heave=0.3, roll=0.5))
    curve(anim, "head", "rotation", x=-4 + wave(1, 0.3, -0.1))
    for ear in EARS:
        curve(anim, ear, "rotation", x=6 + wave(2, 0.3, -0.2))
    curve(anim, "tail", "rotation", x=-8 + wave(3, 0.3, -0.2), y=wave(5, 0.6, -0.2))
    return result


def run(mob, pose):
    """The rotary gallop: the body pitches and heaves with the bounds, the head low and level, the
    ears back, the tail streaming out behind."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(heave=0.2, pitch=0.5))
    curve(anim, "head", "rotation", x=-8 + wave(-4, RUN, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=22 + wave(4, RUN, -0.15))
    curve(anim, "tail", "rotation", x=-40 + wave(8, RUN, -0.2))
    return result


def breathe(mob, pose):
    """Breathing while it stands (the Ambients table's medium row, as the lynx): the body widens 0 to
    2.5 % and rises a third as much, one breath in 1.75 s."""
    anim = mob.animation("breathe", 3.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob, pose):
    """Standing at ease: the head drifts a little to each side and nods; the tail drifts after it."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3), z=wave(1, 6.0, 0.05))


def gestures(mob, pose):
    """An ear flicks back and out, one ear per clip."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 16), z=twitch(0.05, 10 * sign))


def sit(mob, pose):
    """Sits down the dog way (the way in), sits with a slow look round and a tail sweep (the loop
    section), stands up front first (the way out)."""
    anim = mob.animation("sit", 5.0, "once")
    t = Timeline(anim, ground=True, planted=("front_leg_right", "front_leg_left"),
                 tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.8, pose["sit"], lag=LATE)
    t.hold(until=4.0, lag={})
    t.at(4.8, REST, lag=LATE)
    t.add("head", "rotation", y=between(wave(10, 3.0), 1.0, 4.0, fade=0.3))
    t.add("tail", "rotation", y=between(wave(6, 1.5, 0.2), 1.0, 4.0, fade=0.3))
    return t.write()


def howl(mob, pose):
    """Head up (the way in), the howl held with the head rising a little more and a slow sway (the
    loop section), the head down again."""
    anim = mob.animation("howl", 4.7, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.7, pose["howl"], ease="in_out", lag=LATE)
    t.hold(until=3.8, lag={})
    t.at(4.6, REST, lag=LATE)
    t.add("head", "rotation", x=between(wave(3, 3.0, -0.25) + 3, 0.8, 3.8, fade=0.4),
          z=between(wave(2, 3.0), 0.8, 3.8, fade=0.4))
    return t.write()


def shake(mob, pose):
    """The wet-dog shake: it starts at the head, runs back through the body to the tail, the ears
    flapping after it; the feet stay planted."""
    anim = mob.animation("shake", 1.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.2, "position": 0.02})
    t.at(0, REST).at(0.15, SHAKE_STANCE).hold(until=1.3).at(1.5, REST)
    shiver = 0.16   # one twist each way
    t.add("head", "rotation", z=between(wave(22, shiver), 0.15, 1.0, fade=0.1))
    t.add("body", "rotation", z=between(wave(7, shiver, -0.15), 0.3, 1.2, fade=0.12))
    t.add("tail", "rotation", y=between(wave(25, shiver, -0.3), 0.5, 1.35, fade=0.12))
    for ear, sign in (("ear_right", -1), ("ear_left", 1)):
        t.add(ear, "rotation", z=between(wave(20 * sign, shiver, -0.1), 0.15, 1.1, fade=0.1))
    return t.write()


def sleep(mob, pose):
    """Lies down (the way in): a look at the spot, the rump drops through the sit, the front slides
    down, the head goes onto the forepaws turned a little aside, the tail round. Asleep (the loop
    section): slow breathing, an ear twitch. The way out: wakes and looks round; gets up front first
    through the sit (the card's hurry stretch); stretches; shakes off."""
    anim = mob.animation("sleep", 13.4, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, Pose(head=rot(-14)))
    t.at(1.3, pose["sit"], ease="in_out", lag=LATE)
    t.at(2.1, pose["lying"], ease="in", lag=LATE)
    t.at(2.8, pose["sleeping"], lag=LATE)
    t.hold(until=7.7, lag={})                                         # asleep, two breaths a 2.4 s
    t.at(8.2, pose["lying"], ease="out", lag={})                              # wakes, the head comes up
    t.hold(until=9.2, lag={})
    t.at(10.3, pose["sit"], ease="in_out", lag=LATE)                          # up front first
    t.at(11.2, REST, ease="in_out", lag=LATE)
    t.at(11.9, pose["stretch"], ease="in_out", lag=LATE)                      # the play bow stretch
    t.hold(until=12.3, lag={})
    t.at(13.2, REST, ease="in_out", lag=LATE)
    t.add("body", "scale", x=between(wave(0.02, 2.4, 0.125), 2.9, 7.7))
    t.add("head", "rotation", y=between(wave(14, 1.0), 8.2, 9.2))
    t.add("ear_left", "rotation", x=twitch(4.6, 14))
    return t.write()


def eat_ground(mob, pose):
    """At a kill: the head down at it, tearing tugs up and back with a twist (the loop section, four
    tugs), then up again."""
    anim = mob.animation("eat_ground", 4.0, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, pose["feeding"], lag=LATE)
    t.hold(until=3.3, lag={})
    t.at(3.9, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(wave(6, 0.5, -0.25) + 6, 0.7, 3.2, fade=0.2),
          y=between(wave(5, 0.5), 0.7, 3.2, fade=0.2), z=between(wave(8, 1.0), 0.7, 3.2, fade=0.2))
    return t.write()


def attack(mob, pose):
    """The lunging bite: the head draws back, ears flat, then snaps forward and down (the hit), holds
    the grip a moment and lets go. Head and ears only, so it plays over the gaits."""
    anim = mob.animation("attack", 0.9, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.12, pose["gather"], ease="out")
    t.at(0.3, pose["bite"], ease="in")
    t.hold(until=0.42, lag={})
    t.at(0.85, REST, ease="in_out", lag={"ear_right": 0.04, "ear_left": 0.04})
    return t.write()
