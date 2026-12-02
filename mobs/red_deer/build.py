"""The red deer (the main model: the stag).

Size: card 2.0 x 1.4 x 0.7 blocks -> about 32 long (nose to tail), 22 high at the withers,
11 wide texels. Head, neck and antlers stand above the withers.

Part list (texels, w x h x l):
  body              chest 8x9x11, rump 8x8x10, withers 4x1x6
    neck            4x12x5, rests leaning forward 25 degrees, 3 texels out of the chest; mane 6x5x4 at the throat, its own part tilted 10 degrees further
      head          skull 6x5x6, muzzle 4x4x4, throat 4x1x4; rests 15 degrees back, so the face is 10 degrees nose-down
        jaw         4x1x4 under the muzzle (the throat 4x1x4 under the skull stays with the head)
        ear_right/left      plane 3x5x0 each (its lowest row in the skull), behind the antlers, splayed out
        antler_right/left   11 boxes of 1 texel thick: beam in three steps, brow, bez and trez
                            tines forward, a crown of three tines; tipped back and out
    front_leg_right/left   2x13x2, shoulder 3x6x4 each
    hind_leg_right/left    2x14x2, thigh 3x7x6 each
    tail            2x4x1
  22 of the boxes are the antlers, the signature feature.

Proportion sheet (against the body length 21 = chest 11 + rump 10):
  head 10 long (skull + muzzle) = 0.48; cow 6/18 = 0.33, moose 0.48: a deer's head is long
  leg 12 visible under the chest = 0.57; cow 12/18 = 0.67, but the deer's body is only 9 deep
  leg / withers height 12/22 = 0.55 (a real red deer about 0.58)
  body 8 wide and 9 deep against the cow's 12 and 10: slim
  withers 22, rump 21: the back falls a texel to the rump

Signature features: tall branching antlers, the long neck carried up, big ears, slim legs
(and the pale rump patch, a texture matter).

Face (front of the skull, 6 wide x 5 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 31   ears and antler beams above, at x 2..5 and -5..-2
  E . . . . E   y 30   eyes on the sides of the skull at y 29..30, z -13..-12
  E M M M M E   y 29   muzzle 4 wide (x -2..2), y 27..31, 4 long in front of the skull
  . M M M M .   y 28
  . M M M M .   y 27
  . J J J J .   y 26   jaw 4 wide under the muzzle
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -25   # the neck's top forward
MANE_TILT = -10   # the mane leans 10 degrees further forward than the neck (note 5)
HEAD_TILT = 15    # the head back against the neck: net 10 degrees nose-down

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground
# (a guess from footage of deer in general, not measured).
GALLOP = {"hind_right": (0.0, 0.3), "hind_left": (0.1, 0.3), "fore_right": (0.35, 0.3), "fore_left": (0.45, 0.3)}
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 18, 9)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot forward.
EARS_BACK = Pose(ear_right=rot(20, -35, -10), ear_left=rot(20, 35, 10))   # tipped back onto the head (note 20)
EARS_FORWARD = Pose(ear_right=rot(-15, 0, 25), ear_left=rot(-15, 0, -25))
GRAZE = Pose(neck=rot(-115), head=rot(40), mane=rot(10) + pos(0, 5, -0.5), front_leg_right=rot(6), front_leg_left=rot(-4))
GRAZE_PULL = GRAZE | Pose(neck=rot(-111), head=rot(46))
ALERT = Pose(neck=rot(18), head=rot(-8), tail=rot(-60)) | EARS_FORWARD
STAMP_UP = ALERT | Pose(front_leg_right=rot(18) + pos(0, 2, 0))
ROAR = Pose(neck=rot(-10), head=rot(45), jaw=rot(-25)) | EARS_BACK
POSES = {"graze": GRAZE, "graze_pull": GRAZE_PULL, "alert": ALERT, "stamp_up": STAMP_UP, "roar": ROAR}
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12, "mane": 0.06}


def build(variant=None):
    mob = Model("red_deer")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("chest", (8, 9, 11))).at((-4, 12, -10))
    body.add(Box("rump", (8, 8, 10))).at((-4, 13, 1))
    body.add(Box("withers", (4, 1, 6))).at((-2, 21, -9))

    neck = body.add(Part("neck", pivot=(0, 18, -9), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (4, 12, 5))).at((-2, 16, -13))
    # Variants: the hind has no mane (a slimmer neck; the empty group keeps the animations' keys),
    # the highland deer and the old stag a mane 2 texels longer.
    mane = neck.add(Part("mane", pivot=(0, 16, -10), rotation=(MANE_TILT, 0, 0)))
    if variant in ("highland", "old_stag"):
        mane.add(Box("mane", (6, 7, 4))).at((-3, 12, -13))
    elif variant != "hind":
        mane.add(Box("mane", (6, 5, 4))).at((-3, 14, -13))

    head = neck.add(Part("head", pivot=(0, 28, -10), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 5, 6))).at((-3, 27, -14))
    head.add(Box("muzzle", (4, 4, 4))).at((-2, 27, -18))
    # The throat runs on under the skull, so there is no gap when the head bends down (note 9);
    # only the jaw in front of it opens (note 10).
    head.add(Box("throat", (4, 1, 4))).at((-2, 26, -14))
    jaw = head.add(Part("jaw", pivot=(0, 27, -14)))
    jaw.add(Box("jaw", (4, 1, 4))).at((-2, 26, -18))

    ear = head.add(Part("ear_right", rotation=(0, 0, -40)))
    # One row more below the pivot, inside the skull at rest, so no gap opens under the ear
    # when it turns (note 19).
    ear.add(Box("ear_right", (3, 5, 0))).at((2, 31, -9))
    ear.pivot = (2, 32, -9)
    head.add(mirror(ear))
    if variant != "hind":     # the hind has no antlers
        head.add(mirror(head.add(antler(old=variant == "old_stag"))))

    for name, front, height in (("front_leg", -9, 13), ("hind_leg", 8, 14)):
        leg = Part(f"{name}_right")
        leg.add(Box(f"{name}_right", (2, height, 2))).at((2, 0, front))
        # The pivot at the real joint, near the top of the shoulder or thigh box, so the box
        # stays in the body while the leg swings (note 8).
        leg.pivot = (3, 15, front + 1) if name == "front_leg" else (3, 18, front + 1)
        if name == "front_leg":
            leg.add(Box("shoulder_right", (3, 6, 4))).at((2, 10, -10))
        else:
            leg.add(Box("thigh_right", (3, 7, 6))).at((2, 11, 5))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 20, 11)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, 16, 11))

    walk(mob)
    idle(mob)
    graze(mob)
    alert(mob)
    roar(mob)
    run(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def antler(old=False):
    """The right antler, 1 texel thick: the beam rising in three steps that lean back, the brow,
    bez and trez tines pointing forward, and a crown of three tines on top; tipped back and out.
    The old stag's spread wider, with a fourth crown tine and a second tine on the brow."""
    part = Part("antler_right", pivot=(2, 32, -11), rotation=(15, 0, -38 if old else -30))
    extra = (("crown_4", (1, 3, 1), (2, 43, -12)), ("brow_2", (1, 2, 1), (2, 34, -13))) if old else ()
    for name, size, corner in extra + (
        ("beam_1", (1, 5, 1), (2, 32, -11)),
        ("beam_2", (1, 4, 1), (2, 37, -10)),
        ("beam_3", (1, 4, 1), (2, 41, -9)),
        ("brow", (1, 1, 4), (2, 33, -15)),
        ("brow_tip", (1, 1, 1), (2, 34, -15)),
        ("bez", (1, 1, 3), (2, 35, -13)),
        ("trez", (1, 1, 3), (2, 39, -12)),
        ("crown_1", (1, 3, 1), (2, 45, -9)),
        ("crown_2", (1, 1, 2), (2, 44, -11)),
        ("crown_2_tip", (1, 2, 1), (2, 45, -11)),
        ("crown_3", (1, 3, 1), (2, 44, -8)),
    ):
        part.add(Box(f"{name}_right", size)).at(corner)
    return part


def walk(mob):
    """Light four-beat walk, head high; neck and head nod after each front footfall, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=19, lift=1.5, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "neck", "rotation", x=wave(2, 0.5, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.5, -0.2), y=wave(1.5, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(5, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.3))
    return result


def idle(mob):
    """Standing: breathing, chewing the cud in two bouts, slow head turns, ear flicks, a tail flick."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 4.0), y=1.004 + wave(0.004, 4.0))
    chew = lambda f: lambda s: between(f, 0.6, 3.0)(s) + between(f, 4.8, 7.0)(s)
    curve(anim, "jaw", "rotation", x=chew(lambda s: -3 + wave(3, 0.5, 0.25)(s)))
    curve(anim, "neck", "rotation", x=wave(2, 8.0, 0.3), y=wave(4, 8.0, 0.05))
    curve(anim, "head", "rotation", x=wave(1.5, 4.0), y=wave(9, 8.0))
    curve(anim, "ear_right", "rotation", x=twitch(2.3, -20, length=0.4), y=twitch(5.5, 30, length=0.6))
    curve(anim, "ear_left", "rotation", x=twitch(3.6, -20, length=0.4), y=twitch(6.8, -25, length=0.6))
    curve(anim, "tail", "rotation", x=twitch(4.4, -30, length=0.4), z=wave(3, 8.0, 0.4))


def graze(mob):
    """Neck down to the grass, short pulls with the head and chewing, then up again."""
    anim = mob.animation("graze", 7.0, "once")
    t = Timeline(anim, planted=ALL_LEGS)
    t.at(0, REST).at(1.2, GRAZE, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1, "mane": 0.08})
    for start in (1.8, 2.6, 3.4, 4.6):
        t.at(start, GRAZE_PULL, ease="out").at(start + 0.35, GRAZE, ease="in")
    t.hold(until=5.6, lag={})
    t.at(6.8, REST, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.add("jaw", "rotation", x=between(lambda s: -3 + wave(3, 0.5)(s), 1.6, 5.4))
    t.add("ear_right", "rotation", y=between(wave(12, 3.0), 1.5, 5.5))
    t.write()


def alert(mob):
    """Freezes: neck up, ears forward, tail up; one stamp of the right fore hoof, holds, relaxes."""
    anim = mob.animation("alert", 4.0, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.35, ALERT, ease="out", lag=LATE)
    t.at(1.0, STAMP_UP, ease="out").at(1.15, ALERT, ease="in")
    t.hold(until=3.0, lag={})
    t.at(3.8, REST, ease="in_out", lag=LATE)
    t.add("ear_right", "rotation", y=between(twitch(1.8, -15, length=0.5), 1.5, 2.8))
    t.write()


def roar(mob):
    """Stag: neck stretched forward and up, jaw open, three bellows pumping neck, head and jaw."""
    anim = mob.animation("roar", 4.2, "once")
    t = Timeline(anim, planted=ALL_LEGS)
    t.at(0, REST).at(0.6, ROAR, ease="in_out", lag=LATE)
    t.hold(until=3.4, lag={})
    t.at(4.0, REST, ease="in_out", lag=LATE)
    pump = lambda f: between(f, 0.7, 3.4, fade=0.2)
    t.add("jaw", "rotation", x=pump(wave(8, 0.9, 0.25)))
    t.add("head", "rotation", x=pump(wave(4, 0.9)))
    t.add("neck", "rotation", x=pump(wave(2, 0.9, 0.1)))
    t.write()


def run(mob):
    """Escape gallop: long leaps, the body rocking once a stride, neck low and forward, tail up, ears back."""
    anim = mob.animation("run", 0.6, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=26, lift=1.5,
                       body=gait.body_motion(pitch=wave(2.5, 0.6, 0.1), heave=wave(0.3, 0.6, 0.35)))
    curve(anim, "neck", "rotation", x=-20 + wave(5, 0.6, 0.2))
    curve(anim, "head", "rotation", x=-4 + wave(3, 0.6, 0.3))
    curve(anim, "tail", "rotation", x=-55 + wave(8, 0.6, 0.4))
    curve(anim, "ear_right", "rotation", x=20 + wave(3, 0.6, 0.4), y=-35, z=-10)
    curve(anim, "ear_left", "rotation", x=20 + wave(3, 0.6, 0.4), y=35, z=10)
    curve(anim, "mane", "rotation", x=wave(5, 0.6, 0.35))
    return result
