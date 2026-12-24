"""The dromedary (the main model: an adult in the sandy coat). A rework of vanilla's camel.

Size: card 2.6 x 2.4 x 0.9 blocks -> about 42 long, 38 high (head up), 14 wide texels. A real
dromedary stands 1.8 to 2.0 m at the shoulder, the hump to about 2.2 m; the trunk is about 1.6 m
long and 0.7 m wide. The moose (real shoulder 1.9 m) has its withers at 33.9 texels; the
dromedary's back stands at 30 and its hump peak at 35, about life size, as the moose.

Approach: blocky, as the style guide asks. One box per body part; the body a deep chest and a
lower, narrower rump with the hump one box on top; the long neck two boxes, a lower one sloping
forward and a little down from the chest and an upper one rising almost upright, so the
camel's S-curve comes from two angled boxes; the head a skull, a muzzle and a jaw (the jaw grinds
sideways when it chews). Every leg has a knee (a shin part below it), because the dromedary
kneels on all four folded legs; the broad pads are the shins' bottom rows, painted grey. Eyes, nostrils,
the chest pad and knee calluses are painted.

Part list (texels, w x h x l):
  body              chest 10x12x13, rump 8x10x12 (1 lower and 2 narrower)
    hump            8x6x12 on the back, its peak at y 35, a little ahead of the middle
    neck            6x6x13 from the chest's front, sloping 25 degrees front-down (its low point at y 18)
      neck_upper    4x14x5 rising from the lower neck's front end, net 5 degrees top-forward
        head        skull 6x6x7, level, its top at y 37.8 (above the hump's 35)
          muzzle    4x4x6 (part of the head group; the upper lip painted)
          jaw       4x2x6 under the muzzle, its own part: chews (sideways), browses
          ear_right/left   2x3x1 small, on the skull's back top corners
    front_leg_right/left   forearm 3x14x4, pivot at the shoulder (y 24)
      front_shin_right/left  3x11x2 below the knee (y 10), its bottom row the grey pad
    hind_leg_right/left    thigh 3x13x4, pivot at the hip (y 23)
      hind_shin_right/left   3x11x2 below the hock (y 11), its bottom row the grey pad
    tail            2x12x2, its top inside the rump
  19 boxes (moose 38 with 18 antler boxes, red deer 31, bison 23).

Closest mobs (measure): moose (38 boxes; legs 2x3 columns plus a shoulder 3x6x4 and a thigh 3x7x7,
  withers 33.9, head/body length 0.37); red deer (31 boxes); bison (23 boxes, legs 6x6 and 4x6).

Proportion sheet (against the body length 25 = chest 13 + rump 12):
  head 13 long (skull 7 + muzzle 6) = 0.52; red deer 0.52, moose 0.59
  neck: lower 13 + upper 14 = 27, the camel's long neck (moose 9)
  legs: 18 visible under the chest (belly at y 18); legs / back 18/30 = 0.6 (a real dromedary 0.6)
  back 30 over the shoulder, 29 over the rump; hump peak 35
  body 10 wide, 12 deep (moose 10 x 13, cow 12 x 10)

Signature features: the single hump, the long S-curved neck with the head carried high and level,
  long legs on broad pads (and the drooping upper lip, painted).

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   y 41   ears behind, at the back top corners
  E . . . . E   y 40   eyes on the sides at y 39..40, high and near the skull's front, a heavy brow
  E . . . . E   y 39
  . M M M M .   y 38   muzzle 4 wide (x -2..2), y 37..41, 6 long in front of the skull
  . M M M M .   y 37
  . J J J J .   y 36   jaw 4 wide, y 35..37, under the muzzle, reaching 1 below the skull
  (head-local, before the necks' and the head's angles)
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import numpy as np

import texture

NECK_DIP = -25     # the lower neck's front down
NECK_LEAN = 20     # the upper neck against the lower: net -5, its top a little forward
HEAD_TIP = 5       # the head's nose up against the upper neck: net 0, the head level

# The body of each form, in texels: (size, corner) per box, pivots, and per leg: name, upper box
# (size, corner), pivot, knee height, shin box (size, corner). `k` scales the poses'
# texel amounts (the leg's length against the adult's).
SHAPES = {
    None: dict(
        k=1.0, body=(0, 24, 0), chest=((10, 12, 13), (-5, 18, -13)), rump=((8, 10, 12), (-4, 19, 0)),
        hump_pivot=(0, 30, -2), hump=((8, 6, 12), (-4, 29, -8)),
        neck_pivot=(0, 27, -12), neck=((6, 6, 13), (-3, 23, -24)),
        upper_pivot=(0, 26, -22), upper=((4, 14, 5), (-2, 24, -25)),
        head_pivot=(0, 37, -22), skull=((6, 6, 7), (-3, 36, -27)), muzzle=((4, 4, 6), (-2, 37, -33)),
        jaw_pivot=(0, 37, -27), jaw=((4, 2, 6), (-2, 35, -33)),
        ear_pivot=(2, 42, -21), ear=((2, 3, 1), (2, 41, -21)),
        legs=(("front", (3, 14, 4), (3, 10, -10), (4, 24, -8), 10, (3, 11, 2), (3, 0, -9)),
              ("hind", (3, 13, 4), (2, 10, 6), (3, 23, 8), 11, (3, 12, 2), (2, 0, 7))),
        tail_pivot=(0, 28, 12), tail=((2, 12, 2), (-1, 16, 11))),
    # The calf: a short body high on very long thin legs, a large head on a thin neck, a small hump
    # only 2 above the back; shoulder about 1.2 m (back at y 19).
    "young": dict(
        k=0.62, body=(0, 15, 0), chest=((6, 7, 8), (-3, 12, -8)), rump=((6, 6, 7), (-3, 13, 0)),
        hump_pivot=(0, 19, -2), hump=((4, 2, 6), (-2, 18, -5)),
        neck_pivot=(0, 17, -7), neck=((4, 4, 8), (-2, 14, -14)),
        upper_pivot=(0, 16, -13), upper=((2, 9, 3), (-1, 15, -15)),
        head_pivot=(0, 23, -13), skull=((4, 4, 5), (-2, 22, -17)), muzzle=((2, 3, 4), (-1, 23, -21)),
        jaw_pivot=(0, 23, -17), jaw=((2, 1, 4), (-1, 22, -21)),
        ear_pivot=(2, 26, -13), ear=((1, 2, 1), (1, 25, -13)),
        legs=(("front", (2, 9, 2), (1, 6, -6), (2, 15, -5), 6, (2, 7, 2), (1, 0, -6)),
              ("hind", (2, 8, 2), (1, 6, 3), (2, 14, 4), 7, (2, 8, 2), (1, 0, 3))),
        tail_pivot=(0, 18, 7), tail=((2, 6, 2), (-1, 12, 6))),
}
# No pad boxes: the shin's bottom row is the foot, painted grey (contributor).
COATS = (None, "pale", "dark")


def box(part, name, spec):
    size, corner = spec
    return part.add(Box(name, size)).at(corner)


def build(form=None):
    """The main model (the adult), or the form "young" (the calf). Every model has the coats "pale"
    and "dark" as textures."""
    s = SHAPES[form]
    mob = Model("dromedary")

    body = mob.add(Part("body", pivot=s["body"]))
    box(body, "chest", s["chest"])
    box(body, "rump", s["rump"])
    hump = body.add(Part("hump", pivot=s["hump_pivot"]))
    box(hump, "hump", s["hump"])

    neck = body.add(Part("neck", pivot=s["neck_pivot"], rotation=(NECK_DIP, 0, 0)))
    box(neck, "neck", s["neck"])                       # its back 2 inside the chest
    upper = neck.add(Part("neck_upper", pivot=s["upper_pivot"], rotation=(NECK_LEAN, 0, 0)))
    box(upper, "neck_upper", s["upper"])               # its foot inside the lower neck

    head = upper.add(Part("head", pivot=s["head_pivot"], rotation=(HEAD_TIP, 0, 0)))
    box(head, "skull", s["skull"])                     # its bottom over the neck's top
    box(head, "muzzle", s["muzzle"])
    jaw = head.add(Part("jaw", pivot=s["jaw_pivot"]))
    box(jaw, "jaw", s["jaw"])
    ear = head.add(Part("ear_right", pivot=s["ear_pivot"], rotation=(0, 0, -15)))
    box(ear, "ear_right", s["ear"])                    # its bottom row inside the skull
    head.add(mirror(ear))

    for name, upper_size, upper_corner, pivot, knee, shin_size, shin_corner in s["legs"]:
        leg = Part(f"{name}_leg_right", pivot=pivot)
        leg.add(Box(f"{name}_leg_right", upper_size)).at(upper_corner)
        shin = leg.add(Part(f"{name}_shin_right", pivot=(pivot[0], knee, pivot[2])))
        shin.add(Box(f"{name}_shin_right", shin_size)).at(shin_corner)   # 1 into the column above
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=s["tail_pivot"]))
    box(tail, "tail", s["tail"])                       # its front half in the rump's back

    p = poses(s)
    for animate in (walk, run, breathe, sway, gestures, browse, graze, kneel, sleep, dash):
        animate(mob, p)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat_name=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat_name=coat))
    return mob


# Gaits (behaviour.md): a pace-like walk, the fore foot of a side 0.12 of a cycle after the hind
# foot; the run is the pace proper, same-side pairs together with a short flight.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.12, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.62, 0.65)}
PACE = gait.PACE
WALK_LENGTH, RUN_LENGTH = 1.3, 0.397   # run: stride 2.74 blocks, the plan's 6.9 blocks/s (#253)
WALK_KNEE, RUN_KNEE = -16, -30     # the front knee's fold while the foot is in the air
ALL_LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12}
EARS_LATE = {"ear_right": 0.08, "ear_left": 0.08}
CLOSE = {"rotation": 0.1, "position": 0.01}


def in_air(table, role, bend, length):
    """A knee's bend over a gait: zero while the foot is down, so it cannot slide."""
    down_at, duty = table[role]

    def f(t):
        s = ((np.asarray(t) / length - down_at - duty) % 1.0) / (1 - duty)     # 0..1 while the foot is in the air
        return np.where(s < 1, bend * np.sin(np.pi * np.minimum(s, 1.0)) ** 2, 0.0)
    return f


def walk(mob, p=None):
    """The pace-like walk: the body rolls onto the side whose legs are down, the neck swings forward
    and back with each pair, the head stays steady, tail and ears late."""
    anim = mob.animation("walk", WALK_LENGTH, "loop")
    result = gait.walk(mob, anim, WALK, swing=18, lift=2, body=gait.body_motion(roll=2.5, heave=0.2, surge=0.2, sway=0.2))
    for side in ("right", "left"):
        curve(anim, f"front_shin_{side}", "rotation", x=in_air(WALK, f"fore_{side}", WALK_KNEE, WALK_LENGTH), tolerance=0.2)
    half = WALK_LENGTH / 2
    curve(anim, "neck", "rotation", x=wave(2.5, half, -0.1))
    curve(anim, "head", "rotation", x=wave(-2, half, -0.1), z=wave(-2, WALK_LENGTH, 0.0))
    curve(anim, "tail", "rotation", z=wave(5, WALK_LENGTH, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(3, half, -0.3))
    return result


def run(mob, p=None):
    """The pace proper: both legs of a side together, a short flight, a strong roll; the neck
    stretched forward and low, the head level, the tail lifted a little and swinging."""
    anim = mob.animation("run", RUN_LENGTH, "loop")
    result = gait.walk(mob, anim, PACE, swing=24, lift=3, body=gait.body_motion(roll=4, heave=0.3, sway=0.3))
    for side in ("right", "left"):
        curve(anim, f"front_shin_{side}", "rotation", x=in_air(PACE, f"fore_{side}", RUN_KNEE, RUN_LENGTH), tolerance=0.2)
    half = RUN_LENGTH / 2
    curve(anim, "neck", "rotation", x=-6 + wave(3, half, -0.1))
    curve(anim, "neck_upper", "rotation", x=-12 + wave(2, half, -0.15))
    curve(anim, "head", "rotation", x=18 + wave(-3, half, -0.15), z=wave(-3, RUN_LENGTH, 0.0))
    curve(anim, "tail", "rotation", x=-15 + wave(4, half, -0.2), z=wave(10, RUN_LENGTH, -0.2))
    for ear, out in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=25 + wave(4, half, -0.3), z=-8 * out)
    return result


def breathe(mob, p=None):
    """One slow breath in 3 s: the barrel widens about a quarter texel, rises a third as much."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 3.0), y=1.004 + wave(0.004, 3.0))


def sway(mob, p=None):
    """At ease: the long neck drifts slowly to each side, the head after it and nodding."""
    anim = mob.animation("sway", 10.0, "loop")
    curve(anim, "neck", "rotation", y=wave(3, 10.0) + wave(1, 2.5, 0.3))
    curve(anim, "head", "rotation", x=wave(2, 5.0, 0.2), y=wave(4, 10.0, -0.05))


def gestures(mob, p=None):
    """Ear flicks (one ear back and out) and the tail's swish against flies."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * out))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))


def legs(front=None, front_shin=None, hind=None, hind_shin=None):
    """The same pose on both sides."""
    right = Pose(**{k: v for k, v in (("front_leg_right", front), ("front_shin_right", front_shin),
                                      ("hind_leg_right", hind), ("hind_shin_right", hind_shin)) if v is not None})
    return right | right.mirrored()


def poses(s):
    """The poses of a form, from its own measures (SHAPES)."""
    k = s["k"]
    (_, _, front_z), (_, hind_y, hind_z) = s["legs"][0][3], s["legs"][1][3]
    front_y, knee_y = s["legs"][0][3][1], s["legs"][0][4]
    hind_hips, front_shoulders = (0, hind_y, hind_z), (0, front_y, front_z)
    # Kneeling (behaviour.md): the front goes down first onto the knees, the hind legs stay
    # straight (front_down): the body tips about the hips until the knee is 1.5 texels up. Then
    # the hind legs fold and the body sinks onto the chest pad (kneeling). Getting up passes
    # front_down again: the hind end rises first, then the front.
    tilt = -float(np.degrees(np.arcsin((knee_y - 1.5) / (hind_z - front_z))))
    front_down = (Pose(body=rot(tilt, about=hind_hips), neck=rot(18), head=rot(10)) |
                  legs(front=rot(-tilt), front_shin=rot(-95), hind=rot(-tilt)))
    chest_bottom = s["chest"][1][1]
    drop = -(chest_bottom - 2 * k)
    kneeling = (Pose(body=pos(0, drop, 0), neck=rot(10), head=rot(-6)) |
                legs(front=rot(70), front_shin=rot(-160), hind=rot(70), hind_shin=rot(-160)))
    # Asleep: the neck laid forward along the ground, the chin down.
    asleep = kneeling | Pose(neck=rot(-15), neck_upper=rot(-70), head=rot(85), ear_right=rot(25), ear_left=rot(25))
    # Browsing: the neck stretched up into a tree's branches, the nose tipped up (note 3).
    browse = Pose(neck=rot(48), neck_upper=rot(-6), head=rot(-30))
    browse_pull = browse | Pose(neck=rot(43), head=rot(-20))
    # Grazing: the neck hangs down in front of the forelegs, the nose just over the ground.
    graze = Pose(neck=rot(-55) + pos(0, -k, -k), neck_upper=rot(-58), head=rot(62))
    graze_pull = graze | Pose(neck=rot(-48) + pos(0, -k, -k), head=rot(49))
    # Dash: a crouch on the hind legs, the push, one long galloping bound, the landing on the fore legs.
    crouch = (Pose(body=rot(5, about=front_shoulders), neck=rot(-6), head=rot(-4)) |
              legs(front=rot(-5), hind=rot(20) + pos(0, 0.5 * k, 0), hind_shin=rot(-30)))
    push = (Pose(body=rot(-6, about=hind_hips), neck=rot(-14), neck_upper=rot(-10), head=rot(20)) |
            legs(front=rot(40), front_shin=rot(-40), hind=rot(-30)))
    flight = (Pose(body=pos(0, 2 * k, 0), neck=rot(-12), neck_upper=rot(-10), head=rot(18)) |
              legs(front=rot(25), front_shin=rot(-60), hind=rot(-20), hind_shin=rot(-30)))
    reach = (Pose(body=rot(4, about=front_shoulders), neck=rot(-8), neck_upper=rot(-6), head=rot(12)) |
             legs(front=rot(20), hind=rot(-28)))
    return {"front_down": front_down, "kneeling": kneeling, "asleep": asleep, "browse": browse, "browse_pull": browse_pull,
            "graze": graze, "graze_pull": graze_pull,
            "crouch": crouch, "push": push, "flight": flight, "reach": reach}


POSES = poses(SHAPES[None])


def chewing(start, end, period=0.6):
    """The jaw grinds from side to side, one chew a period, full only between start and end."""
    return {"y": between(wave(6, period), start, end), "z": between(wave(2, period, 0.25), start, end)}


def browse(mob, p=None):
    """At a shrub: the neck reaches up and out (the way in), the head pulls twice and the jaw grinds
    sideways (the loop section 1.2..4.0 s, 2 pulls of 1.4 s, 4 chews of 0.7 s), then back. Legs and body stay free."""
    anim = mob.animation("browse", 5.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.0, p["browse"], ease="in_out", lag=EARS_LATE)
    t.hold(until=1.2, lag={})
    for start in (1.2, 2.6):
        t.at(start + 0.8, p["browse_pull"], ease="out").at(start + 1.4, p["browse"], ease="in")
    t.at(4.9, REST, ease="in_out", lag=EARS_LATE)
    t.add("jaw", "rotation", **chewing(1.0, 4.3, period=0.7))     # 4 chews in the loop section 1.2..4.0
    t.write()


def graze(mob, p=None):
    """At a low shrub or grass: the neck swings down in one long arc (the way in), the head tears off a mouthful
    twice and the jaw grinds sideways (the loop section 1.6..4.4 s, as browse), then up. Legs and body stay free."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.4, p["graze"], ease="in_out", lag=EARS_LATE)
    t.hold(until=1.6, lag={})
    for start in (1.6, 3.0):
        t.at(start + 0.8, p["graze_pull"], ease="out").at(start + 1.4, p["graze"], ease="in")
    t.at(5.9, REST, ease="in_out", lag=EARS_LATE)
    t.add("jaw", "rotation", **chewing(1.4, 4.7, period=0.7))
    t.write()


KNEEL_HOLD = (3.2, 7.4)     # the loop section: seven chews of 0.6 s


def kneel(mob, p=None):
    """Front knees down (front first), then the hind legs fold and it sinks onto the chest pad;
    held, chewing (the loop section); up hind end first, then the front."""
    anim = mob.animation("kneel", 10.4, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.2, p["front_down"], ease="in", lag=LATE)
    t.hold(until=1.6, lag={})
    t.at(2.8, p["kneeling"], ease="in_out", lag=LATE)
    t.hold(until=KNEEL_HOLD[1], lag={})
    t.at(8.6, p["front_down"], ease="in_out", lag=LATE)       # the hind end up first
    t.hold(until=8.9, lag={})
    t.at(10.2, REST, ease="out", lag=LATE)              # then the front
    t.hold(until=10.4, lag={})
    t.add("jaw", "rotation", **chewing(KNEEL_HOLD[0] - 0.3, KNEEL_HOLD[1] + 0.3))
    t.write()


ASLEEP_AT, WAKING_AT = 5.0, 11.0     # the loop section: two breaths of 3 s


def sleep(mob, p=None):
    """As kneel down, then the neck laid forward along the ground; slow breathing and an ear twitch
    (the loop section); waking: the neck comes up, then up hind end first, a shake of the head."""
    anim = mob.animation("sleep", 18.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.2, p["front_down"], ease="in", lag=LATE)
    t.hold(until=1.6, lag={})
    t.at(2.8, p["kneeling"], ease="in_out", lag=LATE)
    t.hold(until=3.2, lag={})
    t.at(4.6, p["asleep"], ease="in_out", lag=LATE)
    t.hold(until=WAKING_AT, lag={})
    w = WAKING_AT
    t.at(w + 1.6, p["kneeling"], ease="in_out", lag=LATE)
    t.hold(until=w + 2.2, lag={})
    t.at(w + 3.6, p["front_down"], ease="in_out", lag=LATE)
    t.hold(until=w + 3.9, lag={})
    t.at(w + 5.4, REST, ease="out", lag=LATE)
    t.hold(until=18.0, lag={})

    def breath(s):                   # 0 at the bottom of each breath, 2 at its top; 0 while awake
        return np.where((s >= ASLEEP_AT) & (s <= WAKING_AT), 1 - np.cos(2 * np.pi * (s - ASLEEP_AT) / 3), 0)

    t.add("body", "position", y=lambda s: 0.12 * breath(s))
    t.add("ear_left", "rotation", x=twitch(ASLEEP_AT + 3.4, -14))
    for part, size, late in (("neck_upper", 3, 0.0), ("head", 10, 0.05), ("ear_right", 14, 0.12), ("ear_left", 14, 0.12)):
        t.add(part, "rotation", z=between(wave(size, 0.3, -(w + 5.5 + late) / 0.3), w + 5.5, w + 6.6, fade=0.2))
    t.write()


def dash(mob, p=None):
    """A crouch on the hind legs, the push, one long galloping bound, landing on the fore legs and
    back into the stance. The game moves the mob forward; the clip only lifts the body a little."""
    anim = mob.animation("dash", 1.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.3, p["crouch"], ease="out", lag=LATE)
    t.at(0.5, p["push"], ease="in", lag=LATE)
    t.at(0.75, p["flight"], ease="out", lag=LATE)
    t.at(0.95, p["reach"], ease="in", lag=LATE)
    t.at(1.45, REST, ease="out", lag=LATE)
    t.hold(until=1.6, lag={})
    t.write()
