"""The fennec fox (the main model).

Size: a real fennec is 24-41 cm head and body (about 35), 19-21 cm at the shoulder. A small animal may be up to
twice its real size (style guide, Size); the striped skunk (about 40 cm real) is 12 texels nose to rump, so the
fennec, a little shorter, gets 11 (0.69 blocks, about 2x) with the back at 7 (0.44 blocks, about 2.2x: a texel
more, so the legs show). The card's 0.6 x 0.35 x 0.25 is set to what measure gives.

Part list (texels, w x h x l; z grows backwards, the mob faces -z):
  body              chest 4x4x3 (y 3..7, z -3..0): the deep chest
                    loin 4x3x5 (y 4..7, z -1..4), a texel inside the chest: the belly tucked up a texel behind it
                    (note 2: a little more detail)
    neck            4x3x3 (y 4..7, z -4..-1), most of it inside the chest: it slides out to feed, dig and sleep
      head          skull 4x3x3 (y 5..8, z -5..-2), a texel inside the torso's front and a texel above its back:
                    the head carried a little above the back line (behaviour.md)
      muzzle        muzzle 2x2x2 below the skull's front (y 5..7, z -7..-5): short and pointed; its own group
                    tipped MUZZLE_TIP degrees nose down about the skull's front top, so the nose bridge slopes
                    (as the badger's; note 2)
      ear_right/left  3x4x1 boxes, a texel into the skull's top back edge (y 7..11), meeting in the middle, splayed out
                    EAR_SPLAY degrees at rest about their inner bottom edge: the signature
    front_leg_right/left  1x4x2 (y 0..4), flush with the chest's sides, 3 showing
    hind_leg_right/left   1x5x2 (y 0..5), flush with the loin's sides at its back, 4 showing
    tail            2x2x3 root, a texel inside the loin's top back, hanging TAIL_DROOP degrees
      tail_tip      2x3x4 brush, a texel inside the root, a texel deeper below it, drooping TIP_DROOP more
  13 boxes (skunk 14, badger 21, vanilla fox 10).

Proportion sheet (against the body length 7):
  head 4 showing in front (skull 2 + muzzle 2) = 0.57 of the body; vanilla fox 6/11 = 0.55, skunk 0.5
  head 4 wide = the body's 4 (vanilla fox 8/6): the face is as wide as the slim body; the ears make it read wider
  ears 4 high = 1.33 of the skull's 3: "ears as long as the head" (idea); tip to tip about 7 wide
  legs 3 (front) and 4 (hind) showing below the belly = 0.43 and 0.57 of the body (vanilla fox 6/11 = 0.55, skunk 0.25): lighter on its feet
    than the skunk; 1 wide so the left and right legs stand apart under a 4-wide body (the fennec's legs are thin)
  tail 6 long (3 + 4 less the overlap) = 0.86 of the body; the brush 2 x 3, thicker than the root: bushy

Signature features: the ears (spend the boxes there); the short pointed muzzle with the dark eye stripes
(texture); the bushy black-tipped tail (a thin root and a thicker brush, the tip painted).

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front of it):
  E . . E   y 7    eyes at x -2 and +1 (columns 0 and 3), beside the muzzle's top
  . M M .   y 6    muzzle 2 wide, centred, rows y 5..6, 2 long; the black nose on its front top
  . M M .   y 5
  The dark stripe runs from each eye's inner corner down the muzzle's side (texture).
"""
import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

EAR = (3, 4, 1)        # w x h x d; a form (young) gives it shorter ears
POINTED_EARS = False   # note 4: the ear's top outer corner left out (option B): a 3x3 ear and a 2x1 tip above its inner side
EAR_SPLAY = 15         # degrees each ear leans out from upright at rest
MUZZLE = (2, 2, 2)     # a form (young) gives it a shorter muzzle
MUZZLE_TIP = 10        # degrees the muzzle tips nose down
TAIL_ROOT = (2, 2, 3)
TAIL_BRUSH = (2, 3, 4)
TAIL_DROOP = 30        # degrees below level: the tail hangs low behind (side.jpg)
TIP_DROOP = 10         # degrees the brush hangs further than the root
SKULL = (4, 3, 3)
# The forms (behaviour.md, Forms and coats): what differs from the adult. The kit: a rounder head a texel higher,
# ears a texel shorter (3 x 3 showing 2), a muzzle half as long, a shorter brush. The body, legs and pivots stay, so
# every animation fits it; the game scales it down.
FORMS = {None: {}, "young": {"skull": (4, 4, 3), "ear": (3, 3, 1), "muzzle": (2, 2, 1), "brush": (2, 3, 3)}}

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND_HIPS = (0, 5, 3)
FRONT_HIPS = (0, 4, -2)

# The walk (behaviour.md, Gait): a quick lateral-sequence walk, each foot down 62 % of the cycle.
LATERAL = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}
SWING = 18                # 25 and 22 overlapped the fore and hind leg of a side (only 3 texels apart); 18 is clean
# The run: a half-bound, the hind feet landing together, the fore feet a tenth of a cycle apart (as the marmot's).
# Swing 46 and duty 0.22 give a 2.2-block bound, so 0.35 s a bound travels the plan's 6.3 blocks/s (#253).
HALF_BOUND = {"hind_left": (0.0, 0.22), "hind_right": (0.0, 0.22), "fore_left": (0.45, 0.22), "fore_right": (0.55, 0.22)}
RUN = 0.35                # seconds a bound: stride / plan speed, 2.9 bounds a second
RUN_SWING = 46            # the run's own swing: the fore and hind legs are half a cycle apart, so they never meet


def legs(front=None, hind=None):
    """The same offset on both front legs and on both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


def ears(x=0, splay=0):
    """Both ears: x tips their tops back (+) or forward (-), splay leans them further out (+) or in (-)."""
    return Pose(ear_right=rot(x, 0, -splay), ear_left=rot(x, 0, splay))


# Poses (offsets from rest). On the head and body +x tips the front up; on a leg +x swings the foot forward;
# on the tail -x lifts the far end; on an ear +x tips it back.
# Alert, the idea's "listen": head up and tipped, both ears forward and a little upright, the right forepaw lifted.
ALERT = Pose(head=rot(10, 0, 8), tail=rot(-8), front_leg_right=rot(35) + pos(0, 0.8, 0)) | ears(-14, -6)
# Pounce, mousing: gather low over the sound with the head down at it; push off nose up; fly; come down nose first.
CROUCH = Pose(body=pos(0, -1, 0.5), head=rot(-16), tail=rot(-10)) | ears(-16, -4) | legs(rot(5) + pos(0, 1, 0), rot(5) + pos(0, 1, 0))
LEAP = Pose(body=rot(25, about=HIND_HIPS), head=rot(-10), tail=rot(-20)) | ears(10) | legs(rot(45), rot(-35))
AIR = Pose(body=rot(-15, about=(0, 5, 0)), head=rot(-12), tail=rot(-25)) | ears(14) | legs(rot(35), rot(-30))
LAND = Pose(body=rot(-14, about=FRONT_HIPS), head=rot(-22), tail=rot(-15)) | ears(6) | legs(rot(14), rot(-18))
LEAP_HEIGHT, TAKEOFF, TOUCHDOWN = 8, 1.6, 2.15   # texels, seconds: g = 8 h / T^2 = 212, as the lynx's
# Dig: the front low, the hind legs planted, the nose just over the sand, the tail up for balance; the forepaws
# scrape on top.
DIG = Pose(body=rot(-13, about=HIND_HIPS), neck=rot(-22) + pos(0, -0.4, -0.6), head=rot(-8), tail=rot(-24)) \
    | ears(8) | legs(pos(0, 1.2, 0))
# Eat (eat_ground): the front low, the neck slid out of the chest, the muzzle at the catch in front of the paws.
FEEDING = Pose(body=rot(-12, about=HIND_HIPS) + pos(0, -0.4, 0), neck=rot(-23) + pos(0, -0.3, -1), head=rot(-6),
               tail=rot(5)) | ears(4) | legs(pos(0, 1.2, 0), pos(0, 0.4, 0))
# Sleep, as the wolves: flat on the belly, the forelegs stretched out in front, the hind legs folded forward along the
# flanks, the chin on the forepaws, the tail on the ground behind, turned to one side; the ears laid back a little.
SETTLE = Pose(head=rot(-14))
HAUNCH = Pose(hind_leg_right=rot(60) + pos(0.5, 0.2, 0.8))
SIT = Pose(body=rot(28, about=FRONT_HIPS), head=rot(-24) + pos(0, 0, -0.3), tail=rot(-25), tail_tip=rot(-10)) | legs(rot(-28)) | HAUNCH | HAUNCH.mirrored()
FOLD = Pose(front_leg_right=rot(90) + pos(-0.4, 0, 0), hind_leg_right=rot(90) + pos(0.5, -1, 0))
LYING = Pose(body=pos(0, -3, 0), tail=rot(0, 28, 0), tail_tip=rot(-30, 12, 0)) | FOLD | FOLD.mirrored()
SLEEPING = LYING | Pose(head=rot(-4)) | ears(22, 4)
STRETCH = Pose(body=rot(-14, about=HIND_HIPS), head=rot(12) + pos(0, 1, 0), tail=rot(-20)) | legs(rot(60) + pos(0, 0.8, 0), rot(10))
POSES = {"alert": ALERT, "crouch": CROUCH, "leap": LEAP, "air": AIR, "land": LAND, "dig": DIG, "feeding": FEEDING,
         "settle": SETTLE, "sit": SIT, "lying": LYING, "sleeping": SLEEPING, "stretch": STRETCH}


def build(form=None, pointed_ears=POINTED_EARS, pink_ears=texture.PINK_EARS):
    mob = Model("fennec_fox")
    shape = FORMS[form]
    skull_size, ear_size = shape.get("skull", SKULL), shape.get("ear", EAR)
    muzzle_size, brush = shape.get("muzzle", MUZZLE), shape.get("brush", TAIL_BRUSH)
    top = 5 + skull_size[1]                                  # the skull's top
    body = mob.add(Part("body", pivot=(0, 5, 0)))
    body.add(Box("chest", (4, 4, 3))).at((-2, 3, -3))
    body.add(Box("loin", (4, 3, 5))).at((-2, 4, -1))

    neck = body.add(Part("neck", pivot=(0, 5, -2)))        # slides out of the chest to feed, dig and sleep
    neck.add(Box("neck", (4, 3, 3))).at((-2, 4, -4))
    head = neck.add(Part("head", pivot=(0, 6, -3)))
    skull = head.add(Box("skull", skull_size)).at((-2, 5, -5))
    muzzle = head.add(Part("muzzle", pivot=(0, 7, -5), rotation=(-MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", muzzle_size)).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(0, top, -3), rotation=(0, 0, -EAR_SPLAY)))
    w, h, d = ear_size
    if pointed_ears:
        ear.add(Box("ear_right", (w, h - 1, d))).at((0, top - 1, -3))
        ear.add(Box("ear_tip_right", (w - 1, 1, d))).at((0, top - 1 + h - 1, -3))
    else:
        ear.add(Box("ear_right", ear_size)).at((0, top - 1, -3))   # a texel into the skull: no gap under the splayed ear
    head.add(mirror(ear))

    front = body.add(Part("front_leg_right", pivot=(1, 4, -2)))
    front.add(Box("front_leg_right", (1, 4, 2))).at((1, 0, -3))
    body.add(mirror(front))
    hind = body.add(Part("hind_leg_right", pivot=(1, 5, 3)))
    hind.add(Box("hind_leg_right", (1, 5, 2))).at((1, 0, 2))
    body.add(mirror(hind))

    tail = body.add(Part("tail", pivot=(0, 6, 3), rotation=(TAIL_DROOP, 0, 0)))
    w, h, length = TAIL_ROOT
    tail.add(Box("tail", TAIL_ROOT)).at((-w // 2, 7 - h, 3))
    tip = tail.add(Part("tail_tip", pivot=(0, 6, 5), rotation=(TIP_DROOP, 0, 0)))
    w, h, length = brush
    tip.add(Box("tail_tip", brush)).at((-w // 2, 7 - h, 5))

    walk(mob)
    run(mob)
    breathe(mob)
    gestures(mob)
    alert(mob)
    pounce(mob)
    dig(mob)
    eat_ground(mob)
    sleep(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, pink_ears=pink_ears, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, pink_ears=pink_ears, form=form))
    return mob


def walk(mob):
    """The quick four-beat walk: a light roll and dip with each step, the head level; the ears and the tail swing late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, LATERAL, swing=SWING,
                       body=gait.body_motion(roll=1, pitch=0.5, heave=0.15, surge=0.15, sway=0.1))
    curve(anim, "head", "rotation", x=wave(-0.5, 0.5, -0.05))           # level against the pitch
    curve(anim, "tail", "rotation", y=wave(5, 1.0, -0.12))
    curve(anim, "tail_tip", "rotation", y=wave(5, 1.0, -0.2))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=wave(2, 1.0, -0.15))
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
    """The half-bound when it flees: the hind feet push off together, the fore feet land one after the other. The body
    rocks once a bound, the head is held low against it, the ears lie back and the tail streams out behind."""
    anim = mob.animation("run", RUN, "loop")
    jolt = landing_jolt(mob, HALF_BOUND, RUN_SWING, RUN)
    result = gait.walk(mob, anim, HALF_BOUND, swing=RUN_SWING, body=gait.body_motion(
        pitch=wave(2.5, RUN, 0.05), heave=lambda s: -0.5 + wave(0.3, RUN, -0.125)(s) - jolt(s)))
    curve(anim, "head", "rotation", x=-6 + wave(-2.5, RUN, 0.05))
    for side, sign in (("right", -1), ("left", 1)):
        curve(anim, f"ear_{side}", "rotation", x=28 + wave(3, RUN, -0.1), z=6 * sign)   # laid back, a little out
    curve(anim, "tail", "rotation", x=-25 + wave(4, RUN, -0.15))                      # out behind, rippling
    curve(anim, "tail_tip", "rotation", x=-8 + wave(5, RUN, -0.25))
    return result


def breathe(mob):
    """Breathing, quick as a small animal's: one breath in 0.9 s, the body 0 to 4 % wider and a third as much higher."""
    anim = mob.animation("breathe", 0.9, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 0.9), y=1.007 + wave(0.007, 0.9))


def gestures(mob):
    """An ear flicks back and out, one per side; the tail swishes to one side and back, the brush after it."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 0.9, "once")
    curve(anim, "tail", "rotation", y=twitch(0.05, 20, length=0.7))
    curve(anim, "tail_tip", "rotation", y=twitch(0.15, 14, length=0.7))


def alert(mob):
    """Listening: it freezes, the head comes up and tips, both ears swing forward, a forepaw lifts (the way in); it holds
    still and listens (the loop section); it relaxes. The game turns the head and ears onto the sound."""
    anim = mob.animation("alert", 2.4, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.35, ALERT, ease="overshoot", amount=0.06,
                     lag={"ear_right": -0.05, "ear_left": -0.05, "tail": 0.1})
    t.hold(until=1.75, lag={})
    t.at(2.3, REST, lag={"front_leg_right": 0.05}).hold(until=2.4, lag={})
    return t.write()


def arc(s):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return np.maximum(0.0, LEAP_HEIGHT * (1 - ((s - TAKEOFF - half) / half) ** 2))


def pounce(mob):
    """Mousing: it gathers low with the head down over the sound and tips the head to place it (the loop section); then
    a high hop on the spot, nose up off the ground, nose down in the air, landing front paws and nose first; settles."""
    anim = mob.animation("pounce", 3.1, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    late = {"tail": 0.06, "tail_tip": 0.1, "ear_right": 0.04, "ear_left": 0.04}
    t.at(0, REST).at(0.3, CROUCH, lag=late)
    t.hold(until=1.5, lag={})
    t.at(TAKEOFF, LEAP, ease="in", lag=late)                     # the push: fast out of the crouch
    t.at((TAKEOFF + TOUCHDOWN) / 2, AIR, lag=late)
    t.at(TOUCHDOWN, LAND, ease="in", lag=late)                   # down onto the forepaws, the nose in the sand
    t.hold(until=2.4, lag={})
    t.at(2.95, REST, ease="settle", amount=0.06, lag=late).hold(until=3.1, lag={})
    t.add("body", "position", y=arc)
    t.add("head", "rotation", z=between(wave(7, 1.0), 0.45, 1.45, fade=0.12))   # tipping the head to place the sound
    return t.write()


def dig(mob):
    """Digging: the front goes down, the nose low, the tail up (the way in); the forepaws scrape in turn, fast (the loop
    section, one scrape of each paw); it comes up again. The hind legs stay planted."""
    anim = mob.animation("dig", 1.3, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.35, DIG, lag={"tail": 0.08})
    t.hold(until=0.85, lag={})
    t.at(1.2, REST, lag={"tail": 0.05}).hold(until=1.3, lag={})
    for side, phase in (("right", 0.0), ("left", 0.5)):
        scrape = lambda s, ph=phase: -6 + 24 * np.sin(2 * np.pi * (s / 0.3 + ph))
        t.add(f"front_leg_{side}", "rotation", x=between(scrape, 0.35, 0.85, fade=0.1))
        lift = lambda s, ph=phase: 0.6 * np.maximum(0, np.sin(2 * np.pi * (s / 0.3 + ph + 0.25)))
        t.add(f"front_leg_{side}", "position", y=between(lift, 0.35, 0.85, fade=0.1))
    t.add("head", "rotation", x=between(wave(2, 0.3, 0.1), 0.35, 0.85, fade=0.1))
    return t.write()


def eat_ground(mob):
    """Eating a catch: the front low, the head down at it (the way in); a quick tug up and back with a twist
    (the loop section, one tug); the head comes up and it swallows."""
    anim = mob.animation("eat_ground", 2.4, "once")
    t = Timeline(anim, planted=LEGS, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.5, FEEDING, lag={"tail": 0.06})
    t.hold(until=1.65, lag={})
    t.at(2.2, REST, lag={"ear_right": 0.05, "ear_left": 0.05}).hold(until=2.4, lag={})
    t.add("head", "rotation", x=between(lambda s: 5 * (1 - np.cos(2 * np.pi * (s - 0.6))), 0.6, 1.6),
          z=between(lambda s: 6 * np.sin(2 * np.pi * (s - 0.6)), 0.6, 1.6))
    return t.write()


def sleep(mob):
    """Lies down (the way in): a look at the spot, the rump down through the sit, then the front, the chin onto the
    forepaws, the tail round on the ground. Asleep (the loop section): one slow breath. The way out: it wakes and looks
    round; gets up front first through the sit (the hurry stretch); and stretches, front legs forward and chest low."""
    anim = mob.animation("sleep", 9.0, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    late = {"tail": 0.08, "tail_tip": 0.1}
    t.at(0, REST).at(0.4, SETTLE)
    t.at(1.1, SIT, ease="in_out", lag=late)
    t.at(1.7, LYING, ease="in", lag=late)
    t.at(2.3, SLEEPING, lag=late)
    t.hold(until=4.4, lag={})                                            # asleep, one breath of 2 s
    t.at(4.9, LYING, ease="out", lag={})                                 # wakes, the head comes up
    t.hold(until=5.9, lag={})
    t.at(6.6, SIT, ease="in_out", lag=late)
    t.at(7.2, REST, ease="in_out", lag=late)
    t.at(7.8, STRETCH, lag=late).hold(until=8.2, lag={})
    t.at(8.8, REST, lag=late).hold(until=9.0, lag={})
    t.add("body", "scale", x=between(lambda s: 0.015 * (1 - np.cos(np.pi * (s - 2.4))), 2.4, 4.4))
    t.add("head", "rotation", y=between(wave(14, 1.0), 4.9, 5.9))
    return t.write()
