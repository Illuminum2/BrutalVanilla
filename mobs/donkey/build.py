"""The donkey: the main model (grey-dun adult). Forms and coats come after the animation stage.

Size: card 1.9 x 1.4 x 0.6 blocks. A real donkey is about 1.0 to 1.2 m at the withers and about
2.0 m from nose to rump; our red deer is about 1.1 times life size (withers 22 for a real 1.2 to
1.3 m), so the donkey would stand 19 at the withers; the contributor chose the card's 22 (note 3),
as tall as the deer, and the extra height went into the legs. About 34 long, 10 wide:
stockier than the deer (8 wide).

Approach: blocky, as the style guide asks. One box per body part, the body two shaped boxes as
the deer's and the ibex's, the muzzle tipped nose-down as the badger's. The pale muzzle, belly
and eye rings, the dark cross and the stockings are painted. Only the upright mane is a box of
its own on the neck: it stands proud of the neck's crest and reads from far.

Part list (texels, w x h x l):
  body              chest 10x10x11 (the withers), rump 10x9x10: the belly rises a texel to the flank
    neck            4x13x6, rests leaning forward 40 degrees about its base's middle (carried low)
                    mane 2x13x3 on the neck's crest: 1 sunk in it, 2 standing out behind it, its
                    top level with the neck's (notes 6, 9, 10)
      head          skull 6x6x6; rests 20 degrees back, so the face is 20 degrees nose-down
        muzzle      4x4x5, tipped 10 degrees further nose-down about its top back edge (MUZZLE_TIP)
          jaw       4x1x5 under the muzzle; only it opens (bray, graze)
        ear_right/left   3x7x2 each: very long, splayed 15 degrees out, tipped 12 back
    front_leg_right/left   3x15x3 columns, pivot at the shoulder (y 14), 3 inside the chest
    hind_leg_right/left    3x16x4 columns, pivot at the hip (y 15), deeper for the thigh
    tail            2x7x1 hanging from the rump's top back edge
      tail_tuft     2x4x2 the tuft at its end, swings late
  15 boxes (red deer 31 with antlers, 17 for the hind; vanilla cow 10).

Proportion sheet (against the body length 21 = chest 11 + rump 10):
  head 11 long (skull 6 + muzzle 5) = 0.52; red deer 0.52, cow 0.33: a donkey's head is big
  leg 12 visible under the chest = 0.57; red deer 0.57
  leg / withers height 12/22 = 0.55 (a real donkey about 0.5 to 0.55)
  body 10 wide and 10 deep (red deer 8 and 10, cow 12 and 10); legs 3 wide (deer 2, cow 4)
  ears 7 long = 0.64 of the head: the signature (red deer 5 = 0.45)
  withers 22, croup 22: a level back

Signature features: the big head with the very long ears, the short upright mane, the tufted
tail (and the pale muzzle and the dark cross over the withers, painted).

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 30   ears above, at x 1..4 and -4..-1
  E . . . . E   y 29   eyes on the sides of the skull at y 28..29, z -14..-13
  E M M M M E   y 28   muzzle 4 wide (x -2..2), y 24..28, 5 long in front of the skull, tipped
  . M M M M .   y 27
  . M M M M .   y 26
  . M M M M .   y 25
  . J J J J .   y 24   jaw 4 wide under the muzzle
  (head-local, before the neck's lean and the head's tilt)
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -40   # the neck's top forward: carried low, the poll not far above the withers
HEAD_TILT = 20    # the head back against the neck: net 20 degrees nose-down
# The clips' neck and head poses were set against a neck leaning 30 degrees; this keeps them where
# they were (the neck's pose less by the lean's change, the head's more), so only the rest changes.
RELEAN = NECK_LEAN + 30
MUZZLE_TIP = -10  # muzzle and jaw further nose-down from the skull, about the muzzle's top back
                  # edge, so its back swings into the skull and no notch opens (notes 11, 12)
EAR_SPLAY = 15    # each ear out from upright
EAR_BACK = 12     # each ear tipped back on the head

# The body per form (texels; boxes w x h x l). top: the withers; chest, rump: the body's boxes, the
# chest's front at front; neck: its box, its base `drop` under the withers, its pivot's z, its length
# to the poll; mane: its depth (1 sunk in the neck, the rest behind it); skull, muzzle (and the jaw
# under it, as long), ear; fore, hind: each leg's width and depth, its front z; tail and tuft lengths.
ADULT = dict(top=22, chest=(10, 10, 11), rump=(10, 9, 10), front=-10, neck=(4, 13, 6), neck_drop=3, neck_z=-7,
             poll=9, mane=3, skull=(6, 6, 6), muzzle=(4, 4, 5), ear=(3, 7, 2), fore=(3, 3, -9), hind=(3, 4, 6),
             tail=7, tuft=4)
# The foal of a few months: withers 15 (0.68 of the adult's), the body 13 long (0.62), a big head (9
# long, 0.69 of the body against the adult's 0.52), long legs (9 of the 15 show under the chest
# against 12 of 22), legs 2 wide, a short fluffy mane, shorter ears and tail.
FOAL = dict(top=15, chest=(6, 6, 7), rump=(6, 5, 6), front=-7, neck=(4, 9, 3), neck_drop=2, neck_z=-5,
            poll=6, mane=2, skull=(6, 5, 5), muzzle=(4, 3, 4), ear=(2, 5, 2), fore=(2, 2, -6), hind=(2, 3, 2),
            tail=4, tuft=2)
BODY = {None: ADULT, "young": FOAL}
MANE_SKIP = {None: 3, "young": 2}   # texels left off the mane's bottom, buried in the chest at rest
COATS = (None, "dark", "pale", "winter", "spotted")

# Lateral-sequence walk (behaviour.md, Gait): touchdown and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# Gallop: the hind pair lands close together, then the fore pair, then a moment off the ground; the
# left hind lands first, as in the walk.
GALLOP = {"hind_left": (0.0, 0.32), "hind_right": (0.1, 0.32), "fore_left": (0.42, 0.32), "fore_right": (0.52, 0.32)}
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12, "tail_tuft": 0.2}


def measures(d):
    """Heights and points of a form's body that the model, the poses and the texture use."""
    top, chest, rump, front = d["top"], d["chest"], d["rump"], d["front"]
    fore_w, fore_d, fore_z = d["fore"]
    hind_w, hind_d, hind_z = d["hind"]
    m = dict(top=top, chest_bottom=top - chest[1], rump_bottom=top - rump[1], front=front,
             back=front + chest[2] + rump[2], neck_base=top - d["neck_drop"], half_width=chest[0] / 2)
    m["fore_hip"] = (fore_w, m["chest_bottom"] + 2, fore_z + fore_d // 2)
    m["hind_hip"] = (hind_w, m["rump_bottom"] + 2, hind_z + hind_d // 2)
    m["hips"] = (0, m["hind_hip"][1], m["hind_hip"][2])          # the hind hips, which kneeling turns about
    m["heel"] = (0, m["rump_bottom"], m["back"])                   # the rump's lower back edge: sitting turns about it
    m["k"] = m["fore_hip"][1] / 14                                 # the form's leg length against the adult's
    return m


def folded(front, hind):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    return right | right.mirrored()


def poses(form=None):
    """The poses for a form: its points to turn about, and every move in texels at its leg length (k).
    On body, neck and head +x lifts the nose; on a leg +x swings the foot forward; on an ear +x tips
    it back; on the jaw -x opens it."""
    m = measures(BODY[form])
    k, hips, heel = m["k"], m["hips"], m["heel"]
    at = lambda x, y, z: pos(x * k, y * k, z * k)
    lie = pos(0, -10 * k, 0)
    held = lambda neck, head: dict(neck=rot(neck - RELEAN), head=rot(head + RELEAN))
    P = {}
    P["ears_back"] = Pose(ear_right=rot(55, 0, -10), ear_left=rot(55, 0, 10))   # laid back along the neck
    # The neck turns down only so far that it still leaves the chest through its front face, above
    # the lower front edge (note 16); the head hangs further down instead. Muzzle 3.5 above the
    # ground on the adult, 2.5 on the foal (its shallow chest needs a flatter neck).
    if form is None:
        P["graze"] = Pose(**held(-100, 45))
        P["graze_pull"] = P["graze"] | Pose(**held(-103, 51))
    else:
        P["graze"] = Pose(**held(-90, 40))
        P["graze_pull"] = P["graze"] | Pose(**held(-93, 46))
    P["bray"] = Pose(**held(8, 38), jaw=rot(-20)) | P["ears_back"]
    # Lying down as equids do, front end first: onto the folded forelegs (kneeling, the hind end
    # still up), then the hind end sinks. Folded, the forelegs lie a texel in and the hind legs two
    # out, so the columns pass beside each other under the body. Getting up is the other way round
    # from cattle and deer: the forelegs unfold from under the chest while it lifts, the front end
    # heaves up onto them (sitting), then the hind end rises.
    P["look_down"] = Pose(**held(-12, 4))
    P["knees_bend"] = P["look_down"] | folded(rot(-25), rot(0))
    P["kneel"] = (Pose(body=rot(-25, about=hips), **held(12, 4), tail=rot(-5))
                  | folded(rot(-36) + at(-1, 0, 0), rot(12) + at(2, 0, 0)))
    P["hocks_bend"] = P["kneel"] | folded(rot(-36) + at(-1, 0, 0), rot(50) + at(2, 0, 0))
    P["lying"] = Pose(body=lie) | folded(rot(-90) + at(-1, -3, -2), rot(90) + at(2, -3, 1))
    P["sleeping"] = P["lying"] | Pose(**held(-40, 25), ear_right=rot(25, 0, 5), ear_left=rot(25, 0, -5))
    # The front end heaves up a little while the forelegs unfold from under the chest towards the ground.
    P["push_up"] = (Pose(body=rot(14, about=heel) + lie, **held(5, 0))
                    | folded(rot(-78) + at(-1, -2, -1), rot(76) + at(2, -3, 1)))
    P["sitting"] = (Pose(body=rot(32, about=heel) + lie, **held(-18, -5))
                    | folded(rot(-32) + at(-1, 0, 0), rot(58) + at(2, -3, 1)))
    return P


# The adult's poses, for preview --pose and measure --pose (the shake after getting up stands on rest).
POSES = {name: pose for name, pose in poses().items() if name not in ("ears_back", "look_down", "knees_bend")}


def build(form=None):
    d = BODY[form]
    m = measures(d)
    mob = Model("donkey")
    top, front = m["top"], m["front"]
    chest, rump = d["chest"], d["rump"]

    body = mob.add(Part("body", pivot=(0, top - 4 if form is None else top - 3, 0)))
    body.add(Box("chest", chest)).at((-chest[0] // 2, m["chest_bottom"], front))
    body.add(Box("rump", rump)).at((-rump[0] // 2, m["rump_bottom"], front + chest[2]))

    # The neck turns about the middle of its base, deep in the chest, so its base stays covered
    # from the bray (neck up) to the graze (neck down).
    base, (nw, nl, nd) = m["neck_base"], d["neck"]
    neck = body.add(Part("neck", pivot=(0, base, d["neck_z"]), rotation=(NECK_LEAN, 0, 0)))
    neck.add(Box("neck", (nw, nl, nd))).at((-nw // 2, base - 2, front))
    # The upright mane on the neck's crest, 1 sunk in the neck and the rest standing out behind it
    # along its whole length, nothing of the neck beside it (note 9); its top level with the neck's
    # (note 10).
    skip = MANE_SKIP[form]
    neck.add(Box("mane", (2, nl - skip, d["mane"]))).at((-1, base - 2 + skip, front + nd - 1))

    # The head sits on the neck's top, its back over the neck's top edge; the skull's top 3 above the poll.
    poll = base + d["poll"]
    sw, sh, sl = d["skull"]
    skull_front = front - 2
    head = neck.add(Part("head", pivot=(0, poll, d["neck_z"]), rotation=(HEAD_TILT, 0, 0)))
    head.add(Box("skull", (sw, sh, sl))).at((-sw // 2, poll + 3 - sh, skull_front))
    mw, mh, ml = d["muzzle"]
    muzzle = head.add(Part("muzzle", pivot=(0, poll + 2, skull_front), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (mw, mh, ml))).at((-mw // 2, poll + 2 - mh, skull_front - ml))
    jaw = muzzle.add(Part("jaw", pivot=(0, poll + 2 - mh, skull_front)))
    jaw.add(Box("jaw", (mw, 1, ml))).at((-mw // 2, poll + 1 - mh, skull_front - ml))

    # The long ears stand on the skull's top back half, one row sunk in the skull so no gap opens
    # under an ear when it turns.
    ew = d["ear"][0]
    ear_z = skull_front + sl - 2
    ear = head.add(Part("ear_right", pivot=(2, poll + 3, ear_z), rotation=(EAR_BACK, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", d["ear"])).at((1, poll + 2, ear_z))
    head.add(mirror(ear))

    # Legs: the pivot is near the column's top, so its top stays in the body when it swings.
    for name, (lw, ld, lz), hip in (("front_leg", d["fore"], m["fore_hip"]), ("hind_leg", d["hind"], m["hind_hip"])):
        leg = Part(f"{name}_right", pivot=hip)
        leg.add(Box(f"{name}_right", (lw, hip[1] + 1, ld))).at((1, 0, lz))
        body.add(leg)
        body.add(mirror(leg))

    back, tl, ul = m["back"], d["tail"], d["tuft"]
    tail = body.add(Part("tail", pivot=(0, top - 1, back)))
    tail.add(Box("tail", (2, tl, 1))).at((-1, top - 1 - tl, back))
    tuft = tail.add(Part("tail_tuft", pivot=(0, top - 1 - tl, back)))
    tuft.add(Box("tail_tuft", (2, ul, 2))).at((-1, top - 1 - tl - ul, back))

    P = poses(form)
    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    graze(mob, P)
    roar(mob, P)
    sleep(mob, P)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, m, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, m, blink=True, form=form, coat=coat))
    return mob


def walk(mob):
    """Short steady four-beat walk; the neck and head nod after each front footfall, more than they
    roll; ears and tail late, the tuft later."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, WALK, swing=18, lift=1, body=gait.body_motion(roll=1.2, pitch=0.7, heave=0.25, surge=0.25))
    curve(anim, "neck", "rotation", x=wave(2.5, 0.5, -0.1))
    curve(anim, "head", "rotation", x=wave(2, 0.5, -0.2), y=wave(1.5, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(4, 1.0, -0.2))
    curve(anim, "tail_tuft", "rotation", z=wave(4, 1.0, -0.35))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.3))
    return result


def run(mob):
    """Short gallop when chased: the body rocks once a stride, head and neck forward, ears back,
    the tail out behind."""
    anim = mob.animation("run", 0.6, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=24, lift=1.5,
                       body=gait.body_motion(pitch=wave(2, 0.6, 0.1), heave=wave(0.3, 0.6, 0.35)))
    curve(anim, "neck", "rotation", x=-15 + wave(5, 0.6, 0.2))
    curve(anim, "head", "rotation", x=-2 + wave(3, 0.6, 0.3))
    curve(anim, "tail", "rotation", x=-35 + wave(8, 0.6, 0.4))
    curve(anim, "tail_tuft", "rotation", x=-15 + wave(10, 0.6, 0.25))
    curve(anim, "ear_right", "rotation", x=35 + wave(4, 0.6, 0.4), z=-5)
    curve(anim, "ear_left", "rotation", x=35 + wave(4, 0.6, 0.4), z=5)
    return result


def breathe(mob):
    """The barrel widens and narrows, one breath in 2 s (a medium animal, docs/mobs/animating.md,
    Ambients); the height by a third as much."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1.25, 1.5, 0.3))


def gestures(mob):
    """One long ear swivels back and returns; the tufted tail swishes to one side, back and a little
    to the other, the tuft late."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.45, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 20, length=0.35), z=twitch(0.05, 10 * sign, length=0.35))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))
    curve(anim, "tail_tuft", "rotation", z=twitch(0.15, 20, length=0.6) + twitch(0.85, -12, length=0.5))


def graze(mob, P):
    """Neck down to the grass, a pull of the head every second with chewing between (the loop
    section, two pulls), up again from the last pull. Only neck, head, jaw and ears move, so it
    plays over the walk."""
    anim = mob.animation("graze", 5.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.2, P["graze"], ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    for start in (1.85, 2.85):
        t.at(start, P["graze_pull"], ease="out").at(start + 0.35, P["graze"], ease="in")
    t.at(3.85, P["graze_pull"], ease="out")
    t.at(5.05, REST, ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.add("jaw", "rotation", x=between(lambda s: -3 + wave(3, 0.5)(s), 1.2, 4.0))
    t.write()


def roar(mob, P):
    """The bray: neck and head stretched forward and up, ears laid back, the jaw open; each hee-haw
    pumps head and jaw (one in 1.2 s; the loop section is three), then it settles."""
    anim = mob.animation("roar", 5.8, "once")
    t = Timeline(anim, planted=ALL_LEGS, tolerance={"rotation": 0.05})   # so the loop section closes smoothly
    t.at(0, REST).at(0.6, P["bray"], ease="in_out", lag=LATE)
    t.hold(until=4.9, lag={})
    t.at(5.6, REST, ease="in_out", lag=LATE)
    pump = lambda f: between(f, 0.7, 4.9, fade=0.2)
    t.add("jaw", "rotation", x=pump(wave(10, 1.2, 0.25)))
    t.add("head", "rotation", x=pump(wave(6, 1.2)))
    t.add("neck", "rotation", x=pump(wave(3, 1.2, 0.1)))
    t.write()


def sleep(mob, P):
    """Lies down front end first (the way in), sleeps with the head low, breathing slowly with an
    ear twitch (the loop section), then the way out: it wakes and lifts the head, gets up front end
    first as every equid does (forelegs unfold, heave onto them, then the hind end; the card's hurry
    stretch), and shakes."""
    anim = mob.animation("sleep", 18.6, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, P["look_down"], lag={})
    t.at(1.0, P["knees_bend"], lag={})
    t.at(1.7, P["kneel"], ease="in", lag=LATE)                       # drops onto the knees
    t.hold(until=2.0, lag={})
    t.at(2.4, P["hocks_bend"], lag={})
    t.at(3.0, P["lying"], ease="in", lag=LATE)                       # the hind end sinks
    t.at(3.8, P["sleeping"], lag=LATE)                               # the head goes low
    t.hold(until=10.8, lag={})                                  # asleep
    t.at(11.6, P["lying"], lag=LATE)                                 # wakes, the head comes up
    t.hold(until=12.4, lag={})
    t.at(13.2, P["push_up"], ease="in_out", lag={"front_leg_left": 0.15})   # forelegs unfold, the chest lifts
    t.at(14.0, P["sitting"], ease="in_out", lag=LATE)                # heaves the front end up onto them
    t.hold(until=14.3, lag={})
    t.at(15.3, REST, ease="in_out", lag=LATE)                   # the hind end up; stands at 15.5
    asleep = (4.2, 10.2)
    t.add("body", "scale", x=between(wave(0.015, 3.0), *asleep))          # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), *asleep))
    t.add("ear_left", "rotation", x=twitch(7.0, 14))
    shake_at = 16.2
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("neck", 4, 0.03), ("body", 1, 0.06), ("ear_right", 18, 0.1),
                                ("ear_left", 18, 0.1), ("tail", 14, 0.2), ("tail_tuft", 16, 0.28)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.25, fade=0.1))
    t.write()
