"""The red deer: the main model (the stag), its forms female and old, and the coats highland and winter.

Size: card 2.0 x 1.4 x 0.7 blocks -> about 32 long (nose to tail), 22 high at the withers,
11 wide texels. Head, neck and antlers stand above the withers.

Approach: blocky, as the style guide asks (owner's 3D review: 42 boxes, 14 of them tiny, were
3D pixel art). One box per body part, the body two shaped boxes as the ibex's, the muzzle tipped
nose-down as the badger's, and the mane, belly, rump patch, stockings and hooves painted. Only
the antlers are built in detail: real 3D tines 1 texel thick.

Part list (texels, w x h x l):
  body              chest 8x10x11 (the withers), rump 8x8x10: the back falls a texel to the rump
    neck            4x14x6, rests leaning forward 25 degrees about its base's middle; the mane is painted on it
      head          skull 6x6x7; rests 15 degrees back, so the face is 10 degrees nose-down
        muzzle      4x4x4, tipped 10 degrees further nose-down about the skull's front (MUZZLE_TIP)
          jaw       4x1x4 under the muzzle; only it opens (note 10)
        ear_right/left      3x5x1 each, behind the antlers, splayed out
        antler_right/left   1 texel thick, in 3D (ANTLER): lower beam 1x8x1 back and out, upper
                            beam 1x7x1 curving in, brow 1x6x1, bez 1x4x1, trez 1x5x1 forward,
                            up and in, crown tines 1x4x1 forward and back: each its own part
    front_leg_right/left   2x10x2 columns, pivot at the shoulder (y 15); shoulder 3x5x3 on top
      front_shin_right/left  2x7x2 below the knee (y 6), a texel up into the leg (#346)
    hind_leg_right/left    2x12x2 columns, pivot at the hip (y 18); thigh 3x7x6 on top
      hind_shin_right/left   2x8x2 below the hock (y 7), a texel up into the leg (#346)
                           (the muscles, 1 out of the body's side and 2 below it: note 22)
    tail            2x4x1
  35 boxes (ibex 25), 14 of them the antlers, the signature feature.
  Forms: female (no antlers, neck 4x14x5: 21 boxes), old (antlers spread wider, a second brow
  tine and a third crown tine: 39 boxes). Coat highland: greyer, the mane painted further up the
  neck (note 33: no mane box). Coat winter: grey-brown, the mane darker and two columns
  further up the neck, painted as the highland's; no coat-only parts.

Proportion sheet (against the body length 21 = chest 11 + rump 10):
  head 11 long (skull 7 + muzzle 4) = 0.52; cow 6/18 = 0.33, moose 0.48: a deer's head is long
  leg 12 visible under the chest = 0.57; cow 12/18 = 0.67, but the deer's body is only 10 deep
  leg / withers height 12/22 = 0.55 (a real red deer about 0.58)
  body 8 wide and 10 deep against the cow's 12 and 10: slim; legs 2 wide (ibex 3, cow 4)
  withers 22, rump 21

Signature features: tall branching antlers, the long neck carried up, big ears, slim legs
(and the pale rump patch and dark mane, painted).

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 32   ears and antler beams above, at x 2..5 and -5..-2
  E . . . . E   y 31   eyes on the sides of the skull at y 30..31, z -10..-9
  E M M M M E   y 30   muzzle 4 wide (x -2..2), y 28..32, 4 long in front of the skull, tipped
  . M M M M .   y 29
  . M M M M .   y 28
  . J J J J .   y 27   jaw 4 wide under the muzzle; the skull's bottom row behind it
  (head-local, before the neck's lean and the head's tilt)
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -25   # the neck's top forward
HEAD_TILT = 15    # the head back against the neck: net 10 degrees nose-down
MUZZLE_TIP = -10  # muzzle and jaw nose-down from the skull, so the nose bridge slopes

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground
# (a guess from footage of deer in general, not measured). The left hind lands first, as in the
# walk and the trot, so the legs agree while the game fades from one gait to the next.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.35, 0.28), "fore_right": (0.45, 0.28)}
RUN = 0.435   # seconds a gallop stride: with swing 26 a 3.57 block stride, the plan's 8.2 blocks/s (#253)
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 18, 9)

# Poses (offsets from rest). On head, neck and body +x lifts the nose; on a leg +x swings the foot
# forward; on an ear +x tips it back.
EARS_BACK = Pose(ear_right=rot(20, -35, -10), ear_left=rot(20, 35, 10))   # tipped back onto the head (note 20)
EARS_FORWARD = Pose(ear_right=rot(-15, 0, 25), ear_left=rot(-15, 0, -25))
GRAZE = Pose(neck=rot(-121), head=rot(46))
GRAZE_PULL = GRAZE | Pose(neck=rot(-117), head=rot(52))
ALERT = Pose(neck=rot(18), head=rot(-8), tail=rot(-60)) | EARS_FORWARD
STAMP_UP = ALERT | Pose(front_leg_right=rot(18) + pos(0, 2, 0))
ROAR = Pose(neck=rot(-10), head=rot(45), jaw=rot(-25)) | EARS_BACK


def folded(front, hind, front_shin=None, hind_shin=None):
    """Both sides' legs from the right ones; the shins bend at the knee (front) and hock (hind)."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    if front_shin is not None:
        right = right | Pose(front_shin_right=front_shin)
    if hind_shin is not None:
        right = right | Pose(hind_shin_right=hind_shin)
    return right | right.mirrored()


# Lying down as deer do, front end first (#346): the knees bend, the body tips forward about the
# hind hips onto the knees (kneeling, the hind end still up), then the hocks bend and the hind end
# sinks until the chest rests on the ground. Kneeling, the forearms stand upright on the knees
# with the shins back along the ground. Lying, the forearms reach forward under the chest, the
# knees just ahead of it and the shins folded back beneath; the hind legs fold at the hock beside
# the belly, the thigh on the flank and the shin forward along the ground. The hind legs fold
# with the hip moved forward, so the hock stays under the rump and never swings out behind it
# (note 35).
# On a shin +x swings the foot forward from the knee or hock.
KNEEL_TIP = 17.6     # the body's tip about the hind hips that puts the knees a texel above the ground
LIE_DROP = 12        # the chest's underside, 12 up at rest, on the ground
LOOK_DOWN = Pose(neck=rot(-12), head=rot(4))
KNEES_BEND = LOOK_DOWN | Pose(body=rot(-6, about=HIND_HIPS)) | folded(rot(16), rot(6), front_shin=rot(-63))
KNEEL = (Pose(body=rot(-KNEEL_TIP, about=HIND_HIPS), neck=rot(10), head=rot(4), tail=rot(-5))
         | folded(rot(KNEEL_TIP), rot(KNEEL_TIP), front_shin=rot(-90)))
HOCKS_BEND = (Pose(body=rot(-10, about=HIND_HIPS) + pos(0, -3.85, 0), neck=rot(8), head=rot(4), tail=rot(-5))
              | folded(rot(48), rot(-10) + pos(1, 3, -3), front_shin=rot(-138), hind_shin=rot(56)))
LYING = (Pose(body=pos(0, -LIE_DROP, 0))
         | folded(rot(50) + pos(2, 3.8, 4), rot(-25) + pos(2, 5, -4), front_shin=rot(-140), hind_shin=rot(115)))
# Asleep: the neck laid forward and down, the chin resting on the ground; the ears a little
# less splayed, clear of the neck.
SLEEPING = LYING | Pose(neck=rot(-80), head=rot(86), ear_right=rot(0, 0, 15), ear_left=rot(0, 0, -15))
# Getting up, the hind end already up: the right foreleg plants its hoof forward, the knee still
# bent; the left comes up off its knee, folded.
FRONT_UP = (Pose(body=rot(-8, about=HIND_HIPS), neck=rot(10), head=rot(-4), front_leg_right=rot(20), front_shin_right=rot(-72),
                 front_leg_left=rot(40), front_shin_left=rot(-110), hind_leg_right=rot(8), hind_leg_left=rot(8)))
# The stretch after getting up: the forelegs reach forward, the chest goes down, the neck long.
STRETCH = Pose(body=rot(-8, about=HIND_HIPS), neck=rot(-14), head=rot(14), tail=rot(-30)) | folded(rot(20) + pos(0, 2.3, 0), rot(8))
# Clash: stags in the rut, antlers locked. The head goes down so the antlers point forward, the
# body leans in with the hind legs braced, and the two push and twist (the loop section).
LOWER = Pose(neck=rot(-45), head=rot(-20)) | EARS_BACK
ENGAGE = LOWER | Pose(body=rot(-4, about=HIND_HIPS) + pos(0, 0, -1), neck=rot(-50), tail=rot(-20))
PUSH = ENGAGE | Pose(body=rot(-5, about=HIND_HIPS) + pos(0, 0, -1.6), neck=rot(-54))
BRACE = ENGAGE | Pose(body=rot(-3, about=HIND_HIPS) + pos(0, 0, -0.4), neck=rot(-46))
POSES = {"graze": GRAZE, "graze_pull": GRAZE_PULL, "alert": ALERT, "stamp_up": STAMP_UP, "roar": ROAR,
         "knees_bend": KNEES_BEND, "kneel": KNEEL, "hocks": HOCKS_BEND, "lying": LYING, "sleeping": SLEEPING, "front_up": FRONT_UP, "stretch": STRETCH,
         "lower": LOWER, "push": PUSH, "brace": BRACE}
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12}

# Per leg: name, column front z, column height, pivot height (shoulder, hip), and the muscle box on
# the upper leg (name, size, corner): a small shoulder in front, the thigh behind (note 22).
LEGS = (("front_leg", -9, 16, 15, ("shoulder", (3, 5, 3), (2, 10, -9))),
        ("hind_leg", 8, 19, 18, ("thigh", (3, 7, 6), (2, 11, 5))))
# The knee (front) and hock (hind) heights in texels, where each leg bends (#346); a real red
# deer's knee is about 0.4 of the shoulder's height, its hock a little higher.
JOINT = {"front_leg": 6, "hind_leg": 7}

# The right antler in 3D (note 26): every segment a 1x1 column in a part of its own, set at its
# angle (pitch, yaw, roll; on a tine -x tips it forward and +y turns it in towards the head's middle).
# The lower beam rises back and out, the upper beam curves back in, so the two antlers form a wide
# lyre seen from the front; brow, bez and trez point forward, up and in, and the crown forks into
# a forward and a back tine beside the beam's tip. Rows: name, parent, base (pivot = box corner),
# length, rotation.
ANTLER = (
    ("beam_1", None, (2, 33, -8), 8, (25, 0, -40)),
    ("brow", "beam_1", (2, 34, -8), 6, (-75, 25, 0)),
    ("bez", "beam_1", (2, 38, -8), 4, (-65, 15, 0)),
    ("beam_2", "beam_1", (2, 41, -8), 7, (10, 0, 22)),
    ("trez", "beam_2", (2, 42, -8), 5, (-60, 20, 0)),
    ("crown_1", "beam_2", (2, 47, -8), 4, (-45, 30, 0)),
    ("crown_2", "beam_2", (2, 47, -8), 4, (35, -25, 10)),
)
# The old stag's: spread wider, a second brow tine and a third crown tine.
OLD_ANTLER = tuple(
    ("beam_1", None, (2, 33, -8), 8, (25, 0, -47)) if row[0] == "beam_1" else row for row in ANTLER) + (
    ("brow_2", "beam_1", (2, 35, -8), 5, (-70, 40, 0)),
    ("crown_3", "beam_2", (2, 46, -8), 4, (-15, 45, 0)),
)


def build(form=None):
    mob = Model("red_deer")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    body.add(Box("chest", (8, 10, 11))).at((-4, 12, -10))
    body.add(Box("rump", (8, 8, 10))).at((-4, 13, 1))

    # The neck turns about the middle of its base (z -7), not its front, so its base stays inside
    # the chest from the alert (neck up) to the graze (neck down 140 degrees from upright) (note 25).
    neck = body.add(Part("neck", pivot=(0, 18, -7), rotation=(NECK_LEAN, 0, 0)))
    # 4 wide, narrower than the skull, so their sides never lie in one plane (note 24); 6 deep (the
    # female's 5). Its base at y 16 stays in the chest (notes 23, 25); its top reaches 2 into the skull.
    neck.add(Box("neck", (4, 14, 5 if form == "female" else 6))).at((-2, 16, -10))

    # The head sits back over the neck's top, the skull 7 deep, so its back covers the neck's top
    # edge (note 28).
    head = neck.add(Part("head", pivot=(0, 29, -7), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (6, 6, 7))).at((-3, 27, -11))
    muzzle = head.add(Part("muzzle", pivot=(0, 32, -11), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (4, 4, 4))).at((-2, 28, -15))
    jaw = muzzle.add(Part("jaw", pivot=(0, 28, -11)))
    jaw.add(Box("jaw", (4, 1, 4))).at((-2, 27, -15))

    ear = head.add(Part("ear_right", pivot=(2, 33, -6), rotation=(0, 0, -40)))
    # One row below the pivot, inside the skull at rest, so no gap opens under the ear when it turns (note 19).
    ear.add(Box("ear_right", (3, 5, 1))).at((2, 32, -6))
    head.add(mirror(ear))
    if form != "female":     # the female has no antlers
        head.add(mirror(head.add(antler(form))))

    for name, front, height, hip, muscle in LEGS:
        # The pivot at the real joint, near the column's top, so its top stays in the body (note 8).
        # Each column splits at the knee (front) or hock (hind) into the leg above and a shin below
        # that bends for lying down and getting up (#346); the shin reaches a texel up into the leg,
        # so the joint shows no gap when it bends.
        joint = JOINT[name]
        shin_name = name.replace("_leg", "_shin")
        leg = Part(f"{name}_right", pivot=(3, hip, front + 1))
        leg.add(Box(f"{name}_right", (2, height - joint, 2))).at((2, joint, front))
        shin = leg.add(Part(f"{shin_name}_right", pivot=(3, joint, front + 1)))
        shin.add(Box(f"{shin_name}_right", (2, joint + 1, 2))).at((2, 0, front))
        # The upper leg's muscle, 1 out of the body's side and 2 below it (note 22).
        label, size, corner = muscle
        leg.add(Box(f"{label}_right", size)).at(corner)
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 20, 11)))
    tail.add(Box("tail", (2, 4, 1))).at((-1, 16, 11))

    walk(mob)
    trot(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    graze(mob)
    alert(mob)
    roar(mob)
    clash(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "highland", "winter"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def antler(form=None):
    """The right antler (ANTLER; OLD_ANTLER for the old stag), 1 texel thick, in 3D."""
    parts = {}
    for name, parent, base, length, rotation in OLD_ANTLER if form == "old" else ANTLER:
        part = Part("antler_right" if parent is None else f"{name}_right", pivot=base, rotation=rotation)
        part.add(Box(f"{name}_right", (1, length, 1))).at(base)
        if parent is not None:
            parts[parent].add(part)
        parts[name] = part
    return parts["beam_1"]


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


def trot(mob):
    """Hurrying: diagonal pairs together, the body bobs twice a cycle; head carried higher than in the
    run, nodding less than in the walk; the tail a little raised."""
    anim = mob.animation("trot", 0.7, "loop")
    result = gait.walk(mob, anim, gait.TROT, swing=22, lift=1.5, body=gait.body_motion(pitch=0.6, heave=0.2))
    curve(anim, "neck", "rotation", x=wave(1.5, 0.35, -0.1))
    curve(anim, "head", "rotation", x=wave(1.5, 0.35, -0.2))
    curve(anim, "tail", "rotation", x=-15 + wave(4, 0.35, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.35, -0.3))
    return result


def run(mob):
    """Escape gallop: long leaps, the body rocking once a stride, neck low and forward, tail up, ears back."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=26, lift=1.5,
                       body=gait.body_motion(pitch=wave(2.5, RUN, 0.1), heave=wave(0.3, RUN, 0.35)))
    curve(anim, "neck", "rotation", x=-20 + wave(5, RUN, 0.2))
    curve(anim, "head", "rotation", x=-4 + wave(3, RUN, 0.3))
    curve(anim, "tail", "rotation", x=-55 + wave(8, RUN, 0.4))
    curve(anim, "ear_right", "rotation", x=20 + wave(3, RUN, 0.4), y=-35, z=-10)
    curve(anim, "ear_left", "rotation", x=20 + wave(3, RUN, 0.4), y=35, z=10)
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 1.75 s (a medium animal, docs/mobs/animating.md,
    Ambients); the height by a third as much. The parts hanging from the body keep size and place."""
    anim = mob.animation("breathe", 3.5, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1.25, 1.5, 0.3))


def gestures(mob):
    """Short one-shots on a part, from rest to rest, which the game plays at random on top of whatever
    the mob does: an ear flicks back and out; the short tail flicks to the side and up."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", x=twitch(0.05, -15, length=0.4), z=twitch(0.05, 25, length=0.4))


def graze(mob):
    """Neck down to the grass, a pull of the head every second with chewing between (the loop section,
    two pulls), then up again from the last pull. Only neck, head, jaw and ears move, so it plays
    over the walk. The pulls start as soon as the head is down, so the loop section begins inside
    the first one; the way out finishes the last pull and lifts the head."""
    anim = mob.animation("graze", 5.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})   # so the loop section closes smoothly
    t.at(0, REST).at(1.2, GRAZE, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    for start in (1.85, 2.85):
        t.at(start, GRAZE_PULL, ease="out").at(start + 0.35, GRAZE, ease="in")
    t.at(3.85, GRAZE_PULL, ease="out")
    t.at(5.05, REST, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.add("jaw", "rotation", x=between(lambda s: -3 + wave(3, 0.5)(s), 1.2, 4.0))
    t.write()


def alert(mob):
    """Freezes: neck up, ears forward, tail up; one stamp of the right fore hoof, holds still listening
    (the loop section), relaxes."""
    anim = mob.animation("alert", 4.0, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
    t.at(0, REST).at(0.35, ALERT, ease="out", lag=LATE)
    t.at(1.0, STAMP_UP, ease="out").at(1.15, ALERT, ease="in")
    t.hold(until=3.0, lag={})
    t.at(3.8, REST, ease="in_out", lag=LATE)
    t.write()


def roar(mob):
    """Stag: neck stretched forward and up, jaw open, bellows pumping neck, head and jaw, one bellow in
    0.9 s (the loop section is three bellows; none outside it)."""
    anim = mob.animation("roar", 4.6, "once")
    t = Timeline(anim, planted=ALL_LEGS, tolerance={"rotation": 0.05})   # so the loop section closes smoothly
    t.at(0, REST).at(0.6, ROAR, ease="in_out", lag=LATE)
    t.hold(until=3.8, lag={})
    t.at(4.4, REST, ease="in_out", lag=LATE)
    pump = lambda f: between(f, 0.7, 3.8, fade=0.2)
    t.add("jaw", "rotation", x=pump(wave(8, 0.9, 0.25)))
    t.add("head", "rotation", x=pump(wave(4, 0.9)))
    t.add("neck", "rotation", x=pump(wave(2, 0.9, 0.1)))
    t.write()


def clash(mob):
    """Stags in the rut: the head goes down, antlers forward, the body leans in on braced legs; they
    push and twist with the antlers locked (one push in 1.2 s; the loop section is two), then break off
    with a toss of the head."""
    anim = mob.animation("clash", 5.6, "once")
    t = Timeline(anim, planted=ALL_LEGS, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes smoothly
    t.at(0, REST).at(0.5, LOWER, ease="in_out", lag=LATE)
    t.at(0.9, ENGAGE, ease="in", lag=LATE)
    for start in (1.5, 2.7, 3.9):
        t.at(start, PUSH, ease="in_out").at(start + 0.6, BRACE, ease="in_out")
    t.at(4.8, Pose(neck=rot(-10), head=rot(10)), ease="out", lag=LATE)     # breaks off, the head tossed up
    t.at(5.4, REST, ease="in_out", lag=LATE)
    twist = lambda f: between(f, 1.1, 4.5, fade=0.3)
    t.add("head", "rotation", z=twist(wave(8, 1.2, 0.25)))
    t.add("neck", "rotation", y=twist(wave(5, 1.2)))
    t.write()


def sleep(mob):
    """Lies down front end first (the way in), sleeps with the chin on the ground, breathing slowly
    with an ear twitch (the loop section), then the way out in three parts, one after the other: it
    wakes and lifts the head, gets up hind end first (the card's hurry stretch), stretches and
    shakes."""
    anim = mob.animation("sleep", 19.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.5, LOOK_DOWN, lag={})
    t.at(1.0, KNEES_BEND, lag={})
    t.at(1.7, KNEEL, ease="in", lag=LATE)                       # drops onto the knees
    t.hold(until=2.0, lag={})
    t.at(2.4, HOCKS_BEND, lag={})
    t.at(3.0, LYING, ease="in", lag=LATE)                       # the hind end sinks
    t.at(3.8, SLEEPING, lag=LATE)                               # the chin goes down
    t.hold(until=10.8, lag={})                                  # asleep
    t.at(11.6, LYING, lag=LATE)                                 # wakes, the head comes up
    t.hold(until=12.4, lag={})
    t.at(13.5, HOCKS_BEND, ease="in_out", lag=LATE)             # hind end up first
    t.at(14.0, KNEEL, ease="in_out")
    t.hold(until=14.4, lag={})
    t.at(15.4, FRONT_UP, ease="in_out", lag={**LATE, "front_leg_right": 0.25, "front_leg_left": 0.3,
                                                         "front_shin_right": 0.25, "front_shin_left": 0.3})
    t.at(16.0, REST, ease="in_out", lag={"front_leg_left": 0.2, "front_shin_left": 0.2})   # stands at 16.2
    t.at(16.8, STRETCH, ease="in_out", lag=LATE)
    t.hold(until=17.1, lag={})
    t.at(17.6, REST, ease="in_out", lag=LATE)
    t.hold(until=19.0, lag={})
    asleep = (4.2, 10.6)
    t.add("body", "scale", x=between(wave(0.015, 3.0), *asleep))          # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), *asleep))
    t.add("ear_left", "rotation", x=twitch(7.0, 14))
    shake_at = 17.7
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("neck", 4, 0.03), ("body", 1, 0.06), ("ear_right", 18, 0.1),
                                ("ear_left", 18, 0.1), ("tail", 14, 0.2)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.25, fade=0.1))
    t.write()
