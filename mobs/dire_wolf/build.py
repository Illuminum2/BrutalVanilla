"""The dire wolf (the main model): a heavier grey wolf, a few clean boxes with the detail painted.

Size (note 2): card 1.65 x 1.2 x 0.65 blocks (length without the tail x height to the ear tips x width)
-> about 26 long, 20 high, 10 wide texels (note 5: the head 1 higher, 1.25 blocks to the ear tips). A real dire wolf stands about 0.8 m at the shoulder and is
about 1.5 m nose to rump; the lynx (real shoulder 0.6-0.75 m) has its back at 13, so the dire wolf's
shoulders are at 15 (0.94 m) and its rump at 14.

Part list (texels, w x h x l):
  body              chest 10x9x9, y 6..15: the deep chest with the neck ruff, 1 above the back (the hackles)
                    rump 8x7x8, y 7..14, behind it: narrower and lower, the back level
    neck            6x6x5, y 9..15, hidden in the chest's front at rest; tilts out while feeding (note 11)
    head            skull 8x6x6, y 11..17 (note 5), 1 into the chest; muzzle 6x2x4 in front, y 12..14, tipped 12 deg nose-down with the jaw (note 6) (broad, heavy)
      jaw           the lower jaw 4x1x4 under the muzzle, narrower than it, y 11..12, hinged at its top back edge
      ear_right/left  2x3x1 on the skull's top outer corners, upright
    front_leg_right/left  columns 4x7x4 under the chest, flush with its sides and front, 1 into it
    hind_leg_right/left   columns 3x8x3 under the rump, flush with its sides and back, 1 into it
    tail            4x4x9 (bushy), from the rump's top back edge, hanging 45 deg (the tip at y 5, near the hocks)
  12 boxes in 10 groups.

Proportion sheet (against the torso length 17; the closest mobs: the lynx (13 boxes, legs 3x3, head
0.58 of its body), the bear (16 boxes, legs 6x6, head 0.38) and vanilla's wolf (legs 2x2)):
  head 6 + muzzle 4 = 10 long, 9 of it in front of the chest = 0.59 of the torso (lynx 0.58)
  skull 8 wide on the 10-wide chest = 0.8 (lynx 0.75, vanilla wolf 6 on its 8-wide mane), muzzle 6 of
  the skull's 8 = 0.75 (lynx 4 of 6 = 0.67): broad and heavy
  legs 7 to 8 below the body, about half the shoulder height (a grey wolf's are a little longer);
  front 4x4 (heavy forequarters), hind 3x3: sturdier than the lynx's 3x3, far slimmer than the bear's
  back: shoulders 15, rump 14, head top 17, ear tips 20

Signature features: the broad head with the wide, deep muzzle; the ruffed deep chest standing above the
back; the heavy forelegs. The jaw is its own part for the bite, the snarl and the howl (behaviour.md).

Face (front of the skull, 8 wide x 6 high, top row first; B brow, E eye, F forehead, M muzzle front
(4 texels further forward), J jaw):
      . B B F F B B .     y 16   dark brows over the eyes
      . E . F F . E .     y 15   eyes 1 texel, on columns 1 and 6, 4 apart, set forward
      . . . F F . . .     y 14   the stop, where the muzzle meets the forehead
      . M M M M M M .     y 13   the muzzle, 6 wide, centred, rows y 12..13, 4 long; the nose pad on its top front
      . M M M M M M .     y 12
      . . J J J J . .     y 11   the jaw, 4 wide under the muzzle
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form (texels, w x h x l). body: the body's pivot; chest and rump: size and corner; head: the
# neck pivot; k: the form's size against the adult's, for every move in texels in the poses.
ADULT = dict(body=(0, 11, 0), chest=((10, 9, 9), (-5, 6, -9)), rump=((8, 7, 8), (-4, 7, 0)), head=(0, 14, -9),
             skull=(8, 6, 6), muzzle=(6, 2, 4), jaw=(4, 1, 4), ear=(2, 3, 1), front=(4, 7, 4), hind=(3, 8, 3),
             tail=(4, 4, 9), neck=(6, 6, 5), k=1.0)
# The old wolf: the same body under a heavier head, the skull a texel deeper (its jaw line lower).
OLD = {**ADULT, "skull": (8, 7, 6)}
# The pup of a few months, about 0.6 of the adult: the back 9 high (the adult's 15), the body 11 long
# (17), a large head for it (the skull 6 wide and as deep as the chest), a short broad muzzle 4x2x2,
# small round ears 2x2, thick legs for its size (big paws), a short tail.
PUP = dict(body=(0, 7, 0), chest=((8, 5, 6), (-4, 4, -6)), rump=((6, 4, 5), (-3, 5, 0)), head=(0, 8, -6),
           skull=(6, 6, 5), muzzle=(4, 2, 2), jaw=(2, 1, 2), ear=(2, 2, 1), front=(3, 5, 3), hind=(2, 6, 2),
           tail=(2, 2, 5), neck=(4, 3, 3), k=0.65)
BODY = {None: ADULT, "old": OLD, "young": PUP}
COATS = (None, "winter", "dark")   # the card's [coats]: textures painted by texture.paint(coat=...)
MUZZLE_TIP = -12   # degrees nose-down at rest (note 6), as the badger's
TAIL_HANG = 45   # degrees down from level; steeper, its underside would cut into the hind legs


# The gaits (behaviour.md, Gait), each beginning with the left hind foot.
WOLF_WALK = gait.WALK      # lateral sequence, each foot down 65 % of the cycle
WOLF_TROT = gait.TROT      # diagonal pairs, each foot down 45 %
# The lope, a slow rotary gallop: hind left, hind right, then fore right, fore left (round the body).
LOPE = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_right": (0.45, 0.3), "fore_left": (0.55, 0.3)}
WALK_CYCLE, TROT_CYCLE, RUN_CYCLE = 1.0, 0.6, 0.5   # seconds

EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 8, 6)     # the adult's hind legs' pivots; a form's are read from its model
FRONT_HIPS = (0, 7, -7)   # the adult's front legs' pivots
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


def ears(offset):
    return Pose(ear_right=offset, ear_left=offset)


def poses(hind_hips=HIND_HIPS, front_hips=FRONT_HIPS, k=1.0):
    """The action poses for a model whose hips are at these points; every move in texels is scaled by
    k, the form's size against the adult's (the pup's 0.65)."""
    def at(x, y, z):
        return pos(x * k, y * k, z * k)

    HIND, FRONT = hind_hips, front_hips
    # warn: the stare before an attack. Head lowered and pushed forward, ears laid back, the lips drawn
    # up (the jaw a little open shows the teeth), the weight forward over braced front legs, the tail
    # held out level.
    threat = Pose(body=rot(-2, about=HIND) + at(0, -0.2, -0.3), head=rot(-14) + at(0, -1.2, -0.8),
                  jaw=rot(-14), tail=rot(-38)) | ears(rot(32))
    # attack: gather (the head draws back, the jaw opens wide), the lunge and the snap shut (the hit),
    # the pull back on braced legs with the head twisting, then rest.
    gather = Pose(body=at(0, -0.4, 0.8), head=rot(6) + at(0, 0, 0.4), jaw=rot(-30), tail=rot(-20)) | ears(rot(30))
    lunge = Pose(body=at(0, -0.1, -1.6), head=rot(-10) + at(0, -0.4, -1.2), jaw=rot(-4), tail=rot(-28)) | ears(rot(34))
    pull = Pose(body=rot(3, about=HIND) + at(0, -0.3, 1.0), head=rot(-14, 10, 6) + at(0, -0.5, -0.6),
                jaw=rot(-4), tail=rot(-22)) | ears(rot(30))
    # howl: the muzzle raised about 45 degrees, the jaw a little open, the ears back; the body sits back
    # a little onto the hind legs.
    howl = Pose(body=rot(3, about=HIND), head=rot(42) + at(0, 1.2, -1.0), jaw=rot(-12), tail=rot(-8)) | ears(rot(22))
    howl_high = howl | Pose(head=rot(48) + at(0, 1.4, -1.1), jaw=rot(-18))
    # eat_ground: braced over the kill, the front lowered, the head down at it.
    feeding = Pose(body=rot(-6, about=HIND), head=rot(-58) + at(0, -2.2, -2.6), neck=rot(-36) + at(0, -0.2, -1.4), jaw=rot(-10), tail=rot(-6)) | ears(rot(8))
    # sleep: lies down: the hind end first, then the front, the head laid on the forepaws turned a little
    # to the side, the tail brought round the flank.
    look_down = Pose(head=rot(-16))
    sit = Pose(body=rot(28, about=FRONT), head=rot(-24) + at(0, 0, -0.9)) | legs(rot(-28), rot(55) + at(0, 0, 1.6))
    fold = Pose(front_leg_right=rot(90) + at(0, 1, 0), hind_leg_right=rot(90) + at(3, 1, 0))   # the hind legs along the flanks
    lying = Pose(body=at(0, -6, 0), head=rot(-4), tail=rot(-30, 40, 0)) | fold | fold.mirrored()
    sleeping = lying | Pose(head=rot(-8, 12, 6) + at(0, -0.2, -0.8)) | ears(rot(14))
    stretch = Pose(body=rot(-8, about=HIND), head=rot(12), tail=rot(-25)) | legs(rot(70), rot(12))
    return {"threat": threat, "gather": gather, "lunge": lunge, "pull": pull, "howl": howl, "howl_high": howl_high,
            "feeding": feeding, "look_down": look_down, "sit": sit, "lying": lying, "sleeping": sleeping,
            "stretch": stretch}


POSES = poses()     # the adult's, for preview and measure
PS = dict(POSES)    # the poses of the model being built (build() sets them)


def _hip(box):
    """The top middle of a leg box; an odd width or depth puts it half a texel towards the mob's
    middle (and the front), the same on both sides through the mirror."""
    return (box.from_[0] + box.size[0] // 2 if box.size[0] % 2 == 0 else box.from_[0] + 1,
            box.to[1], box.from_[2] + box.size[2] // 2)


def build(form=None):
    """The main model (the adult), or a form: "old" (a heavier head, a grey muzzle, scars, a torn ear)
    or "young" (the pup: about 0.6 of the adult, a large head, a short broad muzzle, round ears)."""
    d = BODY[form]
    mob = Model("dire_wolf")

    body = mob.add(Part("body", pivot=d["body"]))
    chest = body.add(Box("chest", d["chest"][0])).at(d["chest"][1])
    rump = body.add(Box("rump", d["rump"][0])).at(d["rump"][1])
    # The neck (note 11): a filler part of its own, hidden in the chest's front at rest (joints lists
    # it as buried); while feeding it tilts about its back edge, about half as far as the head, so the
    # lowered head does not look cut off from the chest.
    (cw, ch, cl), (cx, cy, cz) = d["chest"]
    nw, nh, nl = d["neck"]
    neck = body.add(Part("neck", pivot=(0, cy + ch - nh // 2, cz + nl)))
    neck.add(Box("neck", d["neck"])).at((-nw // 2, cy + ch - nh, cz))

    head = body.add(Part("head", pivot=d["head"]))   # the neck, at the chest's front face inside the skull
    skull = head.add(Box("head", d["skull"])).attach(chest, "front", align=["top"], inset=1, offset={"top": 2})   # note 5: 1 higher
    # Muzzle and jaw tipped together nose-down from the muzzle's top back edge (note 6), as the
    # badger's: the bridge of the nose slopes down from the forehead instead of stepping.
    snout = head.add(Part("muzzle", rotation=(MUZZLE_TIP, 0, 0)))
    muzzle = snout.add(Box("muzzle", d["muzzle"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    snout.pivot = muzzle.point("top", "back")
    jaw = snout.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", d["jaw"])).attach(muzzle, "bottom")
    jaw.pivot = jaw_box.point("top", "back")

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", d["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", d["front"])).attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", d["hind"])).attach(rump, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    brush = tail.add(Box("tail", d["tail"])).attach(rump, "back", align=["top"])
    tail.pivot = brush.point("top", "front")

    PS.clear()
    PS.update(poses(hind_hips=(0,) + tuple(hind.pivot[1:]), front_hips=(0,) + tuple(front.pivot[1:]), k=d["k"]))
    for animate in (walk, trot, run, breathe, sway, gestures, warn, attack, howl, eat_ground, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def walk(mob):
    """The lateral four-beat walk with weight: the shoulders roll, the body dips onto each fore foot;
    the heavy head nods once per front step, a little late; ears and tail follow late."""
    anim = mob.animation("walk", WALK_CYCLE, "loop")
    result = gait.walk(mob, anim, WOLF_WALK, swing=20,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.3, surge=0.25, sway=0.15))
    curve(anim, "head", "rotation", x=wave(-0.8, 0.5, -0.05) + wave(1.5, 0.5, -0.15),   # level against the pitch, a nod after it
          y=wave(2, 1.0, -0.1), z=wave(-0.8, 1.0, -0.05))
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(3, 0.5, -0.25), z=side * wave(1.5, 1.0, -0.3))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.25), x=wave(3, 0.5, -0.25))
    return result


def trot(mob):
    """The diagonal trot, its travelling gait: level and steady, the head carried low and still, the
    tail held out behind, the ears a little back."""
    anim = mob.animation("trot", TROT_CYCLE, "loop")
    result = gait.walk(mob, anim, WOLF_TROT, swing=24, body=gait.body_motion(heave=0.2, roll=0.6))
    curve(anim, "head", "rotation", x=-10 + wave(-1, TROT_CYCLE / 2, -0.05))
    curve(anim, "head", "position", y=-0.5)
    for ear in EARS:
        curve(anim, ear, "rotation", x=10 + wave(2, TROT_CYCLE / 2, -0.2))
    curve(anim, "tail", "rotation", x=-25 + wave(3, TROT_CYCLE / 2, -0.25), y=wave(4, TROT_CYCLE, -0.25))
    return result


def run(mob):
    """The lope: a slow rotary gallop, the body rocking once a stride, the head low and forward
    against it, the ears back, the tail streaming out."""
    anim = mob.animation("run", RUN_CYCLE, "loop")
    result = gait.walk(mob, anim, LOPE, swing=26,
                       body=gait.body_motion(pitch=wave(2.0, RUN_CYCLE, 0.05), heave=wave(0.3, RUN_CYCLE, -0.125)))
    curve(anim, "head", "rotation", x=-8 + wave(-2.0, RUN_CYCLE, 0.0))
    for ear in EARS:
        curve(anim, ear, "rotation", x=22 + wave(4, RUN_CYCLE, -0.15))
    curve(anim, "tail", "rotation", x=-35 + wave(6, RUN_CYCLE, -0.2))
    return result


def breathe(mob):
    """Breathing while it stands (the Ambients table's medium row): the deep chest widens 0 to 2.5 %
    and rises a third as much, one breath in 2 s; head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """Standing at ease: the heavy head drifts a little to each side and nods, out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3), z=wave(1, 6.0, 0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(1.5, 3.0, 0.02))   # the ears follow the nod a little late


def gestures(mob):
    """Short flicks from rest to rest, played by the game at random on top of what the mob does:
    an ear flicks back and up; the sniff lifts the nose and works the air in three small nods."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("sniff", 1.2, "once")
    curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2, fade=0.35))


def warn(mob):
    """The stare before an attack: into the threat pose (the way in), then held with growls, the head
    jerking a little forward and the lips quivering (the loop section, two growls), back to rest."""
    anim = mob.animation("warn", 3.4, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, PS["threat"], ease="out", lag=LATE)
    t.hold(until=2.5, lag={})
    t.at(3.3, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", x=between(twitch(0.95, -4, length=0.5) + twitch(1.75, -4, length=0.5), 0.8, 2.5, fade=0.05))
    t.add("jaw", "rotation", x=between(wave(1.5, 0.2), 0.8, 2.4, fade=0.1))
    return t.write()


def attack(mob):
    """The bite: the head draws back with the jaw wide (gather), the lunge snaps it shut (the hit),
    a tug back on braced legs with the head twisting, then rest."""
    anim = mob.animation("attack", 1.3, "once")
    t = Timeline(anim, planted=LEGS)
    t.at(0, REST).at(0.18, PS["gather"], ease="out")
    t.at(0.38, PS["lunge"], ease="in", lag={"tail": 0.05})            # speeds up into the bite
    t.at(0.7, PS["pull"], ease="in_out", lag={"tail": 0.05})
    t.at(1.2, REST, ease="in_out", lag=LATE)
    return t.write()


def howl(mob):
    """Standing, the muzzle raised to the sky (the way in), one long howl (the loop section): the head
    rises slowly, the jaw opens wider and narrows at the end; back to rest."""
    anim = mob.animation("howl", 5.0, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.8, PS["howl"], ease="in_out", lag=LATE)
    t.hold(until=1.0, lag={})
    t.at(2.6, PS["howl_high"], ease="in_out", lag={})
    t.at(3.9, PS["howl"], ease="in_out", lag={})
    t.at(4.8, REST, ease="in_out", lag=LATE)
    return t.write()


def eat_ground(mob):
    """Braced over the kill: the front lowered, the head down at it (the way in), tearing bites, the
    jaw closing on the meat and the head tugging back and up with a twist (the loop section, two
    tugs), then up again."""
    anim = mob.animation("eat_ground", 3.6, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.6, PS["feeding"], lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.5, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    # Each tug starts and ends with no offset and no speed (1 - cos), so the hold's seam is smooth.
    tug = lambda period, amount: lambda t: amount * (1 - np.cos(2 * np.pi * (t - 0.7) / period)) / 2
    t.add("head", "rotation", x=between(tug(1.0, 12), 0.7, 2.7, fade=0.05),
          z=between(wave(6, 1.0, -0.7), 0.7, 2.7, fade=0.2))
    t.add("jaw", "rotation", x=between(tug(0.5, -14), 0.7, 2.7, fade=0.05))
    return t.write()


def sleep(mob):
    """Lies down (the way in): a look at the spot, the hind end down, the front slides down, the head
    laid on the forepaws turned a little aside. Asleep (the loop section): slow breathing, one breath
    in 2.4 s, an ear twitch. The way out: wakes and lifts the head, gets up front first through the
    sit (the card's hurry stretch), slower than it lay down, and stretches, forelegs out, rump high."""
    anim = mob.animation("sleep", 14.5, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, PS["look_down"])
    t.at(1.3, PS["sit"], ease="in_out", lag=LATE)                           # the hind end down
    t.at(2.1, PS["lying"], ease="in", lag=LATE)                             # the front slides down
    t.at(2.8, PS["sleeping"], lag=LATE)                                     # the head onto the paws
    t.hold(until=8.2, lag={})                                         # asleep
    t.at(8.8, PS["lying"], ease="out", lag={})                              # wakes, the head comes up
    t.hold(until=9.9, lag={})
    t.at(11.1, PS["sit"], ease="in_out", lag=LATE)                          # up front first
    t.at(12.1, REST, ease="in_out", lag=LATE)                         # then the hind end
    t.at(12.9, PS["stretch"], ease="in_out", lag=LATE)                      # the stretch
    t.hold(until=13.3, lag={})
    t.at(14.2, REST, ease="in_out", lag=LATE)
    t.add("body", "scale", x=between(wave(0.02, 2.4, 0.125), 2.8, 8.0))        # slow breathing
    t.add("head", "rotation", x=between(wave(0.8, 2.4, 0.025), 2.8, 8.0), y=between(wave(12, 1.1), 8.8, 9.9))
    t.add("ear_left", "rotation", x=twitch(4.6, 14))
    return t.write()
