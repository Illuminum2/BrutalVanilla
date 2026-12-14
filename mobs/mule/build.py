"""The mule: the main model (the adult, bay-brown). A rework of vanilla's mule, started from the
horse's build script (mob/horse): the horse's body and legs with the donkey's long ears, heavy
straight head and short upright mane, and a tail haired from near the dock.

Size: card 2.3 x 1.55 x 0.65 blocks. A real mule stands about 1.4 to 1.6 m at the withers, a
little under the horse it is bred from (our horse: 25 texels at the withers for a real 1.55 m, card
2.2 x 1.6 x 0.7; our donkey: 22). So the mule is 24 at the withers with a body (point of shoulder to
buttock) of 25 texels and 12 wide, a texel under the horse in each. Both the horse and the donkey
are still in work (unmerged branches), so these comparisons can move with them.
Nose to buttock the model is 37 texels (2.3 blocks); the card was set to 2.3 to match (note 2).

Approach: blocky, as the style guide asks, and as the horse: the body two boxes (a deep chest, a
rump as wide), the neck one box set at its rise, the head a skull and a muzzle; each leg an
upper box and a lower one at the knee or hock. The pale muzzle, eye rings and belly, the hooves and
the tail's hair are painted. Only the upright mane, the long ears and the tail's hair are boxes of
their own: they stand out and read from far.

Part list (texels, w x h x l):
  body                chest 12x10x13, rump 12x9x12 (y 14..24 and 15..24: one back line)
                      ridge 8x1x15 on top along the spine (a trial, RIDGE), z -5..10
    neck              6x11x7 showing, rising from the chest's front, leaning forward NECK_LEAN
      mane            2x11x3 on the neck's crest: 1 sunk in it, 2 standing upright behind it
      head            skull 6x6x7 at the poll
        muzzle        4x5x6 in front of the skull, flush with its bottom: the long heavy face
        ear_right/left       2x6x1, upright on the skull's back top corners, splayed EAR_SPLAY out
    front_leg_right/left     3x8x3, pivot at the shoulder (y 16), the top 2 inside the chest
      front_shin_right/left  3x9x3, the knee at y 8, reaching 1 into the leg above: one plain column
    hind_leg_right/left      3x10x3, pivot at the hip (y 18), the top 3 inside the rump; the same
                             plain column as the front legs (note 4)
                             thigh 4x8x7 behind it (y 13..21, z 4..11): the thigh and gaskin muscle,
                             1 out of the rump's side and 2 below it, as the red deer's
      hind_shin_right/left   3x9x3, the hock at y 8, in line with the leg above
    tail              2x5x2, the dock hanging from the croup, nearly straight down (TAIL_LIFT)
      tail_hair       2x9x2, the hair from the dock's end, as thick as the dock both ways, not a flat
                      paddle (note 9), swings late
  21 boxes in 17 groups (with the ridge): the horse 17, the donkey 15, the red deer 17 without antlers.

Proportion sheet (against the body length 25 = chest 13 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.52; horse 13 = 0.5, donkey 11 = 0.52: the mule's head is
  heavy and long, as the donkey's
  leg 14 under the chest = 0.56 of the body length; legs / withers 14/24 = 0.58 (horse 0.56)
  front knee and hock both at y 8 = 0.33 of the withers: the four legs alike (note 4)
  body 12 wide at chest and rump, 10 deep at the chest; neck 11 showing, about as long as the head: horse 12 x 11, donkey 10 x 10
  ears 6 long = 0.46 of the head (horse 3 = 0.23, donkey 7 = 0.64): between its parents
  withers 24, croup 24: a level back, the croup not higher (a mule's back is straighter than a donkey's)

Signature features: the long ears, the heavy straight head on a horse's neck, the short upright mane,
the tail (and the pale muzzle and eye rings, painted).

Face (front of the skull, 6 wide x 6 high, top row first; e ear, E eye on the side, M muzzle):
  e . . . . e   y 33..38  ears on the back top corners (x 1..3 and -3..-1), 6 tall
  E . . . . E   y 32      eyes on the skull's sides, 1 below its top, 2 behind its front
  . M M M M .   y 28..32  muzzle 4 wide (x -2..2), flush with the skull's bottom, 6 long
  . M M M M .
  . M M M M .   nostrils painted on the muzzle's front, mouth on its bottom front row
  . M M M M .
  (head-local, before the neck's lean)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

NECK_LEAN = -30   # the neck's top forward from upright: rising about 60 degrees, the face about 30 down (head carried level)
EAR_TIP = 30      # the ears back against the neck's lean, so they stand upright
EAR_SPLAY = 12    # each ear out from upright
TAIL_LIFT = -4    # the tail hangs nearly straight down along the buttocks

# The body per form (texels; boxes w x h x l). top: the withers and the croup; chest, rump: the body's
# boxes, the chest's front at front; ridge: the back's ridge (width, height, z from and to), a trial
# the owner asked for (None takes it out): 2 narrower than the body each side, from behind the mane
# to 2 short of the croup's end, on top of the body, so the spine stands 1 above the shoulders while
# legs, neck and head keep their places. neck: width, depth, length showing, its base `neck_drop`
# under the withers; mane: its depth (1 sunk in the crest); mane_lift: how far the mane's box sits up
# its slot, its top end behind the skull's back (note 11, option D); poll: how far the skull's back sits
# behind the crest's front edge, over the mane's top end; skull, muzzle, ear: boxes; leg: the
# columns' width and their x inset from the body's side, the knee and hock height `joint`;
# thigh: the thigh and gaskin muscle box behind the hind column (as the red deer's), 1 out of the
# rump's side and 2 below it (note 3); dock, hair: the tail's boxes.
ADULT = dict(one_body=True, top=24, chest=(12, 10, 13), rump=(12, 9, 12), front=-13, ridge=(8, 1, (-5, 10)),
             neck=(6, 7, 11), neck_drop=4, mane=3, mane_lift=2, poll=1, skull=(6, 6, 7), muzzle=(4, 5, 6), ear=(2, 6, 1),
             leg=(3, 1), joint=8, thigh=(4, 8, 7), dock=(2, 5, 2), hair=(2, 9, 2))
# The foal of a few months: withers 16 (0.67 of the adult's), the body 16 long (0.64), legs long (10
# of the 16 under the chest, against 14 of 24), legs 2 wide, a big head (9 long against a body of 16,
# 0.56), big ears, a short brush of a mane and a short tail.
FOAL = dict(one_body=True, top=16, chest=(8, 7, 8), rump=(8, 6, 8), front=-8, ridge=(4, 1, (-3, 6)),
            neck=(4, 5, 7), neck_drop=3, mane=2, mane_lift=1, poll=1, skull=(6, 5, 5), muzzle=(4, 4, 4), ear=(2, 5, 1),
            leg=(2, 1), joint=6, thigh=(3, 5, 5), dock=(2, 3, 2), hair=(2, 6, 2))
BODY = {None: ADULT, "young": FOAL}
COATS = (None, "dark", "red", "grey")


def measures(d):
    """Heights and points of a form's body that the model, the poses and the texture use."""
    top, chest, rump, front = d["top"], d["chest"], d["rump"], d["front"]
    w, inset = d["leg"]
    half = chest[0] // 2
    m = dict(top=top, chest_bottom=top - chest[1], rump_bottom=top - rump[1], front=front,
             rump_front=front + chest[2], back=front + chest[2] + rump[2], half=half,
             leg_x=half - inset - w, neck_base=top - d["neck_drop"])
    m["fore_z"] = front + 3                          # the front column's front face
    m["hind_z"] = m["rump_front"] + rump[2] // 2     # the hind column's front face
    m["fore_hip"] = (m["leg_x"] + 1, m["chest_bottom"] + 2, m["fore_z"] + 1)
    m["hind_hip"] = (m["leg_x"] + 1, m["rump_bottom"] + 3, m["hind_z"] + 2)
    m["k"] = m["fore_hip"][1] / 16                   # the form's leg length against the adult's
    m["skull_len"] = d["skull"][2]
    return m


def build(form=None):
    d = BODY[form]
    m = measures(d)
    top_y, front = d["top"], d["front"]
    mob = Model("mule")

    body = mob.add(Part("body", pivot=(0, (m["chest_bottom"] + top_y) // 2, 0)))
    trunk = (("chest", d["chest"], front), ("rump", d["rump"], m["rump_front"]))
    if d.get("one_body"):   # note 14 (owner): chest and rump as one box, the chest's height, back to the croup
        w, h, l = d["chest"]
        trunk = (("chest", (w, h, m["back"] - front), front),)
    for name, (w, h, l), z in trunk:
        body.add(Box(name, (w, h, l))).at((-w // 2, top_y - h, z))
    if d["ridge"]:   # a trial (owner): the back's ridge, so the top is not flat from the front
        w, h, (z0, z1) = d["ridge"]
        body.add(Box("ridge", (w, h, z1 - z0))).at((-w // 2, top_y, z0))

    # The neck turns about the middle of its base, so the base stays in the chest from graze to sleep.
    nw, nd, nl = d["neck"]
    base = m["neck_base"]
    neck = body.add(Part("neck", pivot=(0, base + 2, front + 3), rotation=(NECK_LEAN, 0, 0)))
    # 3 rows more inside the chest than show at rest: what shows when the neck slides out to graze.
    neck.add(Box("neck", (nw, nl + 3, nd))).at((-nw // 2, base - 3, front + 6 - nd))
    top = base + nl
    back = front + 6        # the neck's back face (its crest)
    # Short and upright: it moves only with the neck, never on its own (note 8).
    mane = neck.add(Part("mane", pivot=(0, top, back)))
    mane.add(Box("mane", (2, nl, d["mane"]))).at((-1, base + d["mane_lift"], back - 1))   # 1 inside the crest, the rest upright

    sw, sh, sl = d["skull"]
    mw, mh, ml = d["muzzle"]
    ew, eh, el = d["ear"]
    head = neck.add(Part("head", pivot=(0, top, back - 4)))
    # The skull sits `poll` back over the crest, so its back covers the mane's top end and no notch
    # shows behind the head (note 11).
    poll = back - 1 + d["poll"]   # the skull's back face
    head.add(Box("skull", (sw, sh, sl))).at((-sw // 2, top - sh // 2, poll - sl))
    snout = poll - sl   # the skull's front
    muzzle = head.add(Part("muzzle", pivot=(0, top - sh // 2, snout)))
    muzzle.add(Box("muzzle", (mw, mh, ml))).at((-mw // 2, top - sh // 2, snout - ml))
    ear_x = sw // 2 - ew          # on the skull's back top corners
    ear_top = top - sh // 2 + sh - 1   # one row inside the skull's top
    ear = head.add(Part("ear_right", pivot=(ear_x + 1, ear_top, poll - 2), rotation=(EAR_TIP, 0, -EAR_SPLAY)))
    ear.add(Box("ear_right", (ew, eh, el))).at((ear_x, ear_top, poll - 2))
    head.add(mirror(ear))

    w, _ = d["leg"]
    x, joint = m["leg_x"], d["joint"]
    for end, hip, z in (("front", m["fore_hip"], m["fore_z"]), ("hind", m["hind_hip"], m["hind_z"])):
        leg = Part(f"{end}_leg_right", pivot=hip)
        # The upper column reaches 1 below the joint and covers the outside of the bend; the lower one
        # ends at the joint, so nothing of it swings out past the upper when the knee or hock folds
        # (notes 10, 12).
        leg.add(Box(f"{end}_leg_right", (w, hip[1] - joint + 1, w))).at((x, joint - 1, z))
        if end == "hind":
            tw, th, tl = d["thigh"]
            leg.add(Box("thigh_right", (tw, th, tl))).at((m["half"] + 1 - tw, m["rump_bottom"] - 2, z - 2))
        shin = leg.add(Part(f"{end}_shin_right", pivot=(hip[0], joint, hip[2])))
        shin.add(Box(f"{end}_shin_right", (w, joint, w))).at((x, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    rear = m["back"]   # the rump's back face
    dw, dh, dl = d["dock"]
    hw, hh, hl = d["hair"]
    tail = body.add(Part("tail", pivot=(0, top_y - 1, rear), rotation=(TAIL_LIFT, 0, 0)))
    tail.add(Box("tail", (dw, dh, dl))).at((-dw // 2, top_y - dh, rear - 1))   # the dock; its top 1 inside the rump's back
    hair = tail.add(Part("tail_hair", pivot=(0, top_y - dh + 1, rear)))
    hair.add(Box("tail_hair", (hw, hh, hl))).at((-hw // 2, top_y - dh + 1 - hh, rear - 1))   # 1 into the dock's end

    P = poses(form)
    for animate in (walk, trot, run, breathe, sway, gestures, graze, attack, sleep):
        animate(mob, P)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, m, coat=coat, form=form))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, m, coat=coat, form=form, blink=True))
    return mob


# --- animations (docs/mobs/animating.md), started from the horse's ---------------------------------

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave

# Lateral-sequence walk (behaviour.md, Gait): touch-down and duty factor per leg.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.0, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.5, 0.42)}   # diagonal pairs
# Transverse gallop: the hind feet land one after the other, then the fore feet; the left hind first,
# as in the walk and the trot, so the legs agree while the game fades from one gait to the next.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_left": (0.35, 0.3), "fore_right": (0.45, 0.3)}
# In the air the front knee folds (the hoof back, -x) and the hock flexes (the hoof forward, +x).
KNEE, HOCK = -1, 1
EARS = ("ear_right", "ear_left")


def in_air(table, role, bend, length):
    """A knee's bend over a gait: zero while the foot is down, so it cannot slide."""
    down_at, duty = table[role]

    def f(t):
        s = ((np.asarray(t) / length - down_at - duty) % 1.0) / (1 - duty)     # 0..1 while the foot is in the air
        return np.where(s < 1, bend * np.sin(np.pi * np.minimum(s, 1.0)) ** 2, 0.0)
    return f


def joints_in_air(anim, table, length, front, hind):
    for side in ("right", "left"):
        curve(anim, f"front_shin_{side}", "rotation", x=in_air(table, f"fore_{side}", KNEE * front, length), tolerance=0.2)
        curve(anim, f"hind_shin_{side}", "rotation", x=in_air(table, f"hind_{side}", HOCK * hind, length), tolerance=0.2)


def walk(mob, P):
    """Sure-footed four-beat walk: short careful steps, the head carried level with a small nod at
    each front footfall (smaller than the horse's); the long ears and the tail swing late; the short upright mane stays fixed on the crest (note 8)."""
    length = 1.2
    anim = mob.animation("walk", length, "loop")
    result = gait.walk(mob, anim, WALK, swing=16, lift=2, body=gait.body_motion(roll=1, pitch=0.4, heave=0.2, surge=0.2))
    joints_in_air(anim, WALK, length, 30, 25)
    curve(anim, "neck", "rotation", x=wave(1.5, length / 2, -0.35))
    curve(anim, "head", "rotation", x=wave(1.5, length / 2, -0.45))
    curve(anim, "tail", "rotation", z=wave(4, length, -0.2), x=wave(1.5, length / 2, -0.3))
    curve(anim, "tail_hair", "rotation", z=wave(4, length, -0.35))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(5, length / 2, -0.6))
    return result


def trot(mob, P):
    """Diagonal pairs with a short float; the head held steady, ears and tail bounce on each beat."""
    length = 0.7
    anim = mob.animation("trot", length, "loop")
    result = gait.walk(mob, anim, TROT, swing=22, lift=3, body=gait.body_motion(heave=0.5, roll=0.5))
    joints_in_air(anim, TROT, length, 60, 45)
    curve(anim, "neck", "rotation", x=wave(1, length / 2, -0.1))
    curve(anim, "tail", "rotation", x=-10 + wave(5, length / 2, -0.3))
    curve(anim, "tail_hair", "rotation", x=-6 + wave(6, length / 2, -0.45))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(5, length / 2, -0.4))
    return result


def run(mob, P):
    """A gallop: the body rocks once a stride, the neck reaches and nods with it, ears laid back,
    the tail streaming."""
    length = 0.65
    anim = mob.animation("run", length, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=26, lift=3,
                       body=gait.body_motion(pitch=wave(3, length, 0.1), heave=wave(0.5, length, 0.35)))
    joints_in_air(anim, GALLOP, length, 80, 55)
    curve(anim, "neck", "rotation", x=-12 + wave(6, length, 0.2))
    curve(anim, "head", "rotation", x=4 + wave(3, length, 0.3))
    curve(anim, "tail", "rotation", x=-45 + wave(8, length, 0.4))
    curve(anim, "tail_hair", "rotation", x=-15 + wave(8, length, 0.55))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=45 + wave(4, length, 0.3), z=-8 * sign)
    return result


def breathe(mob, P):
    """The barrel widens and settles, one breath in 2.5 s (the large row of animating's ambients)."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob, P):
    """At ease: the head drifts slowly a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))


def gestures(mob, P):
    """A long ear swivels back (+x tips the upright ear back) and out, and returns; the tail swishes
    to one side and back, its long hair late."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.5, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 35), z=twitch(0.05, 10 * out), y=twitch(0.05, 25 * out))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5), x=twitch(0.05, -6, length=0.6))
    curve(anim, "tail_hair", "rotation", z=twitch(0.2, 20, length=0.6) + twitch(0.9, -12, length=0.45))


LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.1, "tail_hair": 0.16}
EARS_BACK = Pose(ear_right=rot(-35, 0, 8), ear_left=rot(-35, 0, -8))


def legs(front, hind, front_shin=None, hind_shin=None):
    """Both sides' legs (and shins) from one move each."""
    right = Pose(front_leg_right=front, hind_leg_right=hind)
    if front_shin is not None:
        right = right | Pose(front_shin_right=front_shin)
    if hind_shin is not None:
        right = right | Pose(hind_shin_right=hind_shin)
    return right | right.mirrored()


def poses(form=None):
    """The poses for a form: its points to turn about, and every move in texels at its leg length (k).
    On body, neck and head +x lifts the nose; on a leg +x swings the foot forward; on an ear +x tips
    it back."""
    m = measures(BODY[form])
    k = m["k"]
    at = lambda x, y, z: pos(x * k, y * k, z * k)
    hind_hips = (0,) + m["hind_hip"][1:]
    front_hips = (0,) + m["fore_hip"][1:]
    P = {}
    # Grazing: the neck down to the grass, sliding forward and down out of the chest as it turns.
    P["graze"] = Pose(neck=rot(-100) + at(0, -5, -8), head=rot(30))
    P["graze_pull"] = P["graze"] | Pose(neck=rot(-94) + at(0, -5, -8), head=rot(36))
    # The kick when crowded: the weight goes onto the forelegs (the body tips nose-down about the
    # shoulders), head and neck down, ears back; both hind legs lash back with the hocks straight.
    P["kick_gather"] = (Pose(body=rot(-4, about=front_hips), neck=rot(-6), head=rot(-4)) | EARS_BACK
                        | legs(rot(0), rot(12), None, rot(25)))
    P["kick"] = (Pose(body=rot(-12, about=front_hips), neck=rot(-12), head=rot(-6), tail=rot(-35), tail_hair=rot(-15))
                 | EARS_BACK | legs(rot(4), rot(-50), None, rot(-5)))
    # Lying down, front first: onto the knees, then the hind end sinks; legs folded under (behaviour.md).
    P["kneel"] = Pose(body=rot(-23, about=hind_hips), neck=rot(14), head=rot(4)) | legs(rot(23), rot(23), rot(-95), None)
    P["sink"] = (Pose(body=rot(-10, about=hind_hips) + at(0, -5, 2), neck=rot(8))
                 | legs(rot(50), rot(40, -5, 0), rot(-130), rot(-90)))
    # Lying: the forearms forward with the cannons folded back under them, the hind legs forward along
    # the belly; the angles tried in steps until all four hooves rest on the ground (0 to 0.03 texel).
    P["lying_awake"] = (Pose(body=at(0, -8.85, 3), neck=rot(6), head=rot(2), tail=rot(8))
                        | legs(rot(52), rot(66, -10, 0), rot(-140), rot(-132)))
    P["lying"] = P["lying_awake"] | Pose(neck=rot(-14), head=rot(-6), ear_right=rot(-10, -20, 15), ear_left=rot(-10, 20, -15))
    P["stretch"] = Pose(neck=rot(14), head=rot(10)) | EARS_BACK
    return P


POSES = poses()
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's 0.2 degree and 0.02 texel


def graze(mob, P):
    """Neck down to the grass (the way in), pulls and chewing (the loop section: three pulls), up again."""
    anim = mob.animation("graze", 5.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.3, P["graze"], ease="in_out", lag=LATE)
    t.hold(until=1.5, lag={})
    for start in (1.5, 2.4, 3.3):        # a pull every 0.9 s: up in 0.55 s, down in 0.35 s
        t.at(start + 0.55, P["graze_pull"], ease="in_out").at(start + 0.9, P["graze"], ease="in_out")
    t.at(5.4, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", y=between(wave(2, 0.45), 1.5, 4.2))   # chewing
    t.write()


def attack(mob, P):
    """The kick: a short gather onto the forelegs, both hind legs lash back fast (the hit at 0.45 s),
    held to 0.7 s, then slowly back to rest."""
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim, planted=("front_leg_right", "front_leg_left"), tolerance=CLOSE)
    t.at(0, REST).at(0.25, P["kick_gather"], ease="in_out", lag=LATE)
    t.at(0.45, P["kick"], ease="in", lag=LATE)
    t.hold(until=0.7, lag={})
    t.at(1.3, REST, ease="in_out", lag=LATE)
    t.hold(until=1.5, lag={})
    t.write()


ASLEEP_AT, WAKING_AT = 4.0, 10.0    # the loop section: two breaths of 3 s


def sleep(mob, P):
    """Down onto the knees, the hind end sinks, the head settles (the way in); asleep with slow
    breathing and an ear twitch (the loop section); wakes, gets up front first (the hurry stretch),
    then a stretch of the neck and a shake."""
    anim = mob.animation("sleep", 17.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.1, P["kneel"], lag=LATE).at(1.7, P["sink"]).at(2.3, P["lying_awake"], lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.8, P["lying"], lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    w = WAKING_AT
    t.at(w + 1.0, P["lying_awake"], lag=LATE)
    t.hold(until=w + 1.6, lag={})
    t.at(w + 2.4, P["sink"]).at(w + 3.2, P["kneel"]).at(w + 4.2, REST, lag=LATE)       # getting up: 2.6 s
    t.at(w + 4.8, P["stretch"], lag=LATE)
    t.hold(until=w + 5.3, lag={})
    t.at(w + 5.8, REST, lag=LATE)
    t.hold(until=17.0, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 3), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("head", "rotation", x=lambda s: 0.6 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 4.2, -14))
    for part, size, late in (("neck", 4, 0.0), ("head", 12, 0.06), ("ear_right", 16, 0.1), ("ear_left", 16, 0.1)):
        t.add(part, "rotation", z=between(wave(size, 0.3, -(w + 5.9 + late) / 0.3), w + 5.9, w + 7.0, fade=0.2))
    t.write()
