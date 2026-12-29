"""The grey seal (the main model: an adult bull).

Size: card 2.6 x 0.8 x 0.8 blocks -> 42 texels nose to tail (the real standard length, flippers not
counted), 13 high with the head raised, 13 wide; the hind flippers add 4 behind the tail.
It lies on its belly: the chest, loin and pelvis rest on y = 0. Seals have no standing pose; the rig's
leg parts are the flippers.

Part list (texels, w x h x l; z grows towards the tail):
  body                  chest 12x10x14: shoulders to the waist, the widest and highest part
    neck                neck 10x8x6, thick (a bull's), 1 inside the chest
      head              skull 8x6x6, muzzle 6x5x5 (the long, nearly straight "Roman" profile)
        jaw             jaw 4x1x5 under the muzzle
    front_leg_right/left  fore flipper 2x7x6 (note 8), hanging at the chest's side, 1 inside it
    hips                loin 10x8x7, pelvis 8x6x6: the lower back bends here (galumph, swim)
      tail              2x1x3, between the hind flippers' roots
      hind_leg_right/left  hind flipper 2x4x7 each, held together pointing back, soles inward
  12 boxes, 10 groups. The forms (female, young) have the same parts with their own measures (MEASURES).

Proportion sheet (against the nose-to-tail length 42):
  head (skull + muzzle) 11 = 0.26; neck 5 visible = 0.12; chest 14 = 0.33; loin + pelvis 12 = 0.29
  height: chest 10 = 0.24, head top 12; width: chest 12, loin 10, pelvis 8 (the spindle tapers back)
  fore flipper 6 high, 4 long; hind flipper 7 long = 0.17
Closest mobs: crocodile (low, belly near the ground; 29 cubes, body 12x8x20, head/body length 0.8) and
eurasian_beaver (aquatic, 12 cubes). The seal has fewer parts that stick out, so fewer boxes.

Signature features: the spindle-shaped body that tapers to the hind flippers, the long straight
head of the bull, the thick neck; the blotched coat is texture.

Face (front, 8 wide, right of the mob on the left; E eye, M muzzle, N nostrils, J jaw):
  # # # # # # # #   y 11   skull top row (forehead)
  E M M M M M M E   y 10   eyes on the skull's front corners and sides, 1 texel beside the muzzle
  E M M M M M M E   y 9
  . M N N N N M .   y 8    nostrils across the muzzle's front
  . M M M M M M .   y 7
  . M M M M M M .   y 6    muzzle bottom; skull bottom at y 6 too
  . . J J J J . .   y 5    jaw 4 wide
"""

import math

import numpy as np

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The measures per model (texels, w x h x l), and k: its length against the bull's, which scales every
# move in texels (strides, lifts). The bull is the main model (the part list above).
BULL = dict(chest=(12, 10, 14), chest_front=-9, loin=(10, 8, 7), pelvis=(8, 6, 6), neck=(10, 8, 7),
            skull=(8, 6, 6), muzzle=(6, 5, 5), jaw=(4, 1, 5), fore=(2, 7, 6), fore_back=2, hind=(2, 4, 7),
            tail=(2, 1, 3), k=1.0, down=1.0)
# The cow: about 0.8 of the bull's length and height (real: 1.6-2.0 m against 2.0-2.5 m), a slimmer
# neck, and a flatter, slimmer head: the muzzle as high as the skull's lower part, 4 wide (the bull's 6).
COW = dict(chest=(10, 8, 12), chest_front=-8, loin=(8, 7, 6), pelvis=(6, 5, 5), neck=(8, 5, 6),
           skull=(6, 5, 5), muzzle=(4, 4, 4), jaw=(2, 1, 4), fore=(2, 6, 4), fore_back=2, hind=(2, 3, 6),
           tail=(2, 1, 2), k=0.83, down=1.12)
# The pup of a few weeks: about half the bull's length, round (the chest nearly as wide as long), a
# large head on almost no neck, a short snout, small flippers.
PUP = dict(chest=(8, 6, 7), chest_front=-4, loin=(6, 5, 4), pelvis=(4, 4, 3), neck=(6, 5, 3),
           skull=(6, 5, 5), muzzle=(4, 3, 2), jaw=(2, 1, 2), fore=(2, 4, 4), fore_back=1, hind=(1, 2, 4),
           tail=(2, 1, 2), k=0.5, down=0.33)
MEASURES = {None: BULL, "female": COW, "young": PUP}
NECK_TILT = 20            # degrees the neck rises forward at rest; the head is turned back level
FORE_REST = -25           # degrees the fore flippers lie back at rest

# What the animations need of the model being built, set by build(): the bull's here. down scales
# how far the neck bends to lay the head on the ground (eating, asleep): the pup's large head on its
# short neck is nearly there at rest, the cow's flatter head needs a little more (measured: the head's
# lowest point 0.04 to 0.07 below the ground on every model).
FIT = {"down": 1.0, "k": 1.0, "chest_back": (0, 0, 5), "hind_root": (0, 2, 15), "shoulder": (6, 8, -4),
       "fore_ground": 0.39, "loin_to_root": 11, "right_edge": (6, 0, -2)}


def build(form=None):
    """The main model (the bull), or a form: "female" (the cow) or "young" (the white pup)."""
    m = MEASURES[form]
    mob = Model("grey_seal")

    cw, ch, cl = m["chest"]
    chest_front = m["chest_front"]
    body = mob.add(Part("body", pivot=(0, ch // 2, chest_front + cl // 2)))
    chest = body.add(Box("chest", m["chest"])).at((-cw // 2, 0, chest_front))
    chest_back = chest_front + cl

    # The neck leaves the chest's front low, a texel inside it, its top level with the chest's, and
    # rises forward at NECK_TILT; the head on it is turned back level. Children are placed as if the
    # neck were not turned.
    nw, nh, nl = m["neck"]
    neck_low = ch - nh
    neck = body.add(Part("neck", pivot=(0, neck_low + nh // 2, chest_front + 1), rotation=(NECK_TILT, 0, 0)))
    neck_front = chest_front + 1 - nl
    neck_box = neck.add(Box("neck", m["neck"])).at((-nw // 2, neck_low, neck_front))

    head = neck.add(Part("head", pivot=(0, neck_low + nh // 2, neck_front + 1), rotation=(-NECK_TILT, 0, 0)))
    skull = head.add(Box("skull", m["skull"])).attach(neck_box, "front", inset=1)
    muzzle = head.add(Box("muzzle", m["muzzle"])).attach(skull, "front", align=["bottom"])
    jaw = head.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", m["jaw"])).attach(muzzle, "bottom", align=["front"])
    jaw.pivot = jaw_box.point("back", "top")

    # Fore flippers: at the chest's sides, a texel inside, behind its front; at rest they lie back
    # along the body (FORE_REST), the tip behind the shoulder.
    fore = Part("front_leg_right", rotation=(FORE_REST, 0, 0))
    flipper = fore.add(Box("front_leg_right", m["fore"])).attach(
        chest, "right", align=["bottom", "front"], inset=1, offset={"back": m["fore_back"], "top": 1})
    fore.pivot = flipper.point("top")
    body.add(fore)
    body.add(mirror(fore))

    # The lower back: loin and pelvis taper towards the tail; the joint is at the chest's back.
    lw, lh, ll = m["loin"]
    hips = body.add(Part("hips", pivot=(0, lh // 2, chest_back - 1)))
    loin = hips.add(Box("loin", m["loin"])).attach(chest, "back", align=["bottom"], inset=1)
    pelvis = hips.add(Box("pelvis", m["pelvis"])).attach(loin, "back", align=["bottom"], inset=1)
    pelvis_back = chest_back - 1 + ll - 1 + m["pelvis"][2]

    ph = m["pelvis"][1]
    tail = hips.add(Part("tail", pivot=(0, ph - 2, pelvis_back - 1)))
    tail.add(Box("tail", m["tail"])).attach(pelvis, "back", align=["bottom"], inset=1, offset={"top": ph - 2})

    # Hind flippers: side by side behind the pelvis, soles facing each other, resting on the ground.
    hw, hh, _ = m["hind"]
    hind = Part("hind_leg_right", pivot=(hw // 2, hh // 2, pelvis_back - 1))
    hind.add(Box("hind_leg_right", m["hind"])).at((0, 0, pelvis_back - 1))
    hips.add(hind)
    hips.add(mirror(hind))

    # The points the galumph keeps on the ground, read from this model.
    FIT.update(k=m["k"], down=m["down"], chest_back=(0, 0, chest_back), hind_root=hind.pivot, shoulder=fore.pivot,
               fore_ground=_lowest(flipper, fore.pivot, FORE_REST), loin_to_root=hind.pivot[2] - hips.pivot[2],
               right_edge=(cw / 2, 0, body.pivot[2]))
    for animate in (walk, run, swim, breathe, sway, flipper_scratch, eat_ground, bask, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def _lowest(box, pivot, deg):
    """The lowest y of a box turned by deg about x through pivot."""
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    ys = [pivot[1] + (y - pivot[1]) * c + (z - pivot[2]) * s
          for y in (box.from_[1], box.to[1]) for z in (box.from_[2], box.to[2])]
    return min(ys)


# ---------------------------------------------------------------------------------------------
# The galumph (walk and run): on land a seal hitches forward in heaves, no leg standing.
#   planted (0 .. duty of the cycle): the belly and both fore flippers lie still on the ground while the
#     hips are drawn up: the loin rises into an arch over the hind flippers' root;
#   lunge (duty .. 1): the chest is thrown up and forward (nose up, lifted), the back flattens, the fore
#     flippers lift and reach forward quickly, then settle back slowly while the body overtakes them.
# Seen from the mob (which moves towards -z at stride per cycle), the planted seal moves backwards as fast
# as the ground; in the lunge everything moves forward, never back, so the game reads the stride from all
# four flippers alike (docs/animating.md: the play data reads it from every part named *leg*). The whole
# body moves as one: the loin never slides into the chest (note 5), and the arch stays small (2 texels) so
# the joint at the top opens a quarter texel at most.

EASE = 0.5                   # how much the lunge eases in and out; above 0.5 a flipper would drift back in the air


def _turned(vec, deg):
    """(y, z) of a vector turned by deg about x (+ raises the front)."""
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return vec[0] * c - vec[1] * s, vec[0] * s + vec[1] * c


def _galumph_pose(u, stride, duty, hump, lift, pitch, reach, flipper_lift, hind_up, nod, dip, arch_at, rise_at):
    """The pose at phase u (0..1): stride in texels a cycle; hump: texels the loin's front rises while
    planted; lift and pitch: the chest's rise (texels) and nose-up (degrees) in the lunge; reach: degrees
    the fore flippers swing forward in the lunge, flipper_lift texels they rise; hind_up: degrees the
    hind flippers are held up; nod: degrees the neck rises with the lunge, dip: degrees it lowers while
    the back arches; arch_at and rise_at: the
    (start, end) of the arch and of the chest's rise in the cycle. Before the arch starts the seal
    lies still for a moment after each touchdown (note 9)."""
    # The arch and the chest's rise are one wave running forward along the back (note 6): they
    # overlap, the chest starting to rise as the arch peaks. Both lie inside the heave, so the seal
    # rests between heaves (note 9).
    ease = min(EASE, duty - 0.02)
    arch = _bump(u, *arch_at)
    rise = _bump(u, *rise_at)
    late = _bump(u, rise_at[0] + 0.05, min(rise_at[1] + 0.05, 1.0))   # the neck's nod, a little after the chest
    later = _bump(u, rise_at[0] + 0.1, min(rise_at[1] + 0.1, 1.0))    # the head after the neck
    if u < duty:                                     # planted: still on the ground
        s = u / duty
        moved = 0.0
        fore_swing = fore_up = 0.0
    else:                                            # the lunge: forward, eased but never backwards
        s = (u - duty) / (1 - duty)
        moved = s - ease * math.sin(2 * math.pi * s) / (2 * math.pi)
        fore_swing = math.sin(math.pi * min(s / 0.35, 1) / 2) if s < 0.35 else _smooth_down(min((s - 0.35) / 0.45, 1))   # back by 0.8 of the lunge, before the body slows
        fore_up = math.sin(math.pi * s)
    body_z = stride * (u - moved) - stride * duty / 2   # world position minus the mob's own travel
    p_deg = pitch * rise
    y_lift = lift * rise
    k = FIT["k"]
    stride, hump, lift, flipper_lift = stride * k, hump * k, lift * k, flipper_lift * k
    CHEST_BACK, HIND_ROOT = FIT["chest_back"], FIT["hind_root"]
    theta = math.degrees(math.asin(hump * arch / FIT["loin_to_root"]))

    # Where the chest's rocking carries a point of it, relative to rest: (dy, dz).
    def carried(point):
        arm = (point[1] - CHEST_BACK[1], point[2] - CHEST_BACK[2])
        y, z = _turned(arm, p_deg)
        return y - arm[0] + y_lift, z - arm[1]

    def local(dy, dz):                               # a world offset into the turned chest's frame
        return _turned((dy, dz), -p_deg)

    # Fore flippers: their angle to the ground held, the tip kept where it is (lifted in the lunge).
    dy, dz = carried(FIT["shoulder"])
    ly, lz = local(-dy - FIT["fore_ground"] + flipper_lift * fore_up, -dz)
    fore = rot(-p_deg + reach * fore_swing) + pos(0, ly, lz)

    # Hips: level in the world (against the chest's rocking), the root of the hind flippers kept on its
    # line, arched about it while planted.
    dy, dz = carried(HIND_ROOT)
    hy, hz = local(-dy, -dz)
    hips = rot(theta - p_deg, about=HIND_ROOT) + pos(0, hy, hz)
    hind = rot(-hind_up - theta)                     # held at one angle to the ground
    return Pose(body=rot(p_deg, about=CHEST_BACK) + pos(0, y_lift, body_z), hips=hips,
                front_leg_right=fore, front_leg_left=fore, hind_leg_right=hind, hind_leg_left=hind,
                # The head moves with the heave (note 10) but does not fling (note 5): the neck takes
                # back half the chest's pitch, dips as the back arches and nods up after the chest.
                neck=rot(-0.5 * p_deg + nod * late - dip * arch), head=rot(0.4 * nod * later))


def _bump(u, start, end):
    """0 outside start..end, rising smoothly to 1 in the middle and back."""
    if not start < u < end:
        return 0.0
    return math.sin(math.pi * (u - start) / (end - start)) ** 2


def _smooth_down(s):
    """1 at s = 0 to 0 at s = 1, slow at both ends."""
    return (1 + math.cos(math.pi * s)) / 2


def _galumph(mob, name, length, samples=48, **shape):
    anim = mob.animation(name, length, "loop")
    t = Timeline(anim)
    for i in range(samples + 1):
        u = i / samples
        t.at(length * u, _galumph_pose(u % 1.0, **shape), ease="linear")
    return t.write()


def walk(mob):
    """A slow galumph, 1.25 heaves a second: 6.5 texels a cycle of 0.8 s (0.51 blocks per second).
    Planted 0.6 of the cycle: still for the first 0.25 after the touchdown, then the back arches (0.25
    to 0.8), the chest rises from 0.55 and lunges from 0.6, 1.5 texels and 7 degrees up."""
    _galumph(mob, "walk", 0.8, stride=6.5, duty=0.6, hump=2, lift=1.5, pitch=7, reach=20, flipper_lift=1.5,
             hind_up=12, nod=4, dip=3, arch_at=(0.25, 0.8), rise_at=(0.55, 1.0))


def run(mob):
    """A fast galumph, 1.9 heaves a second: 11 texels a cycle of 0.53 s (1.3 blocks per second, #253).
    Planted 0.5 of the cycle: a short rest (0.1), the arch 0.1 to 0.7, the chest rising from 0.4 and
    lunging from 0.5, 2.5 texels and 10 degrees up."""
    _galumph(mob, "run", 0.53, stride=11, duty=0.5, hump=2, lift=2.5, pitch=10, reach=20, flipper_lift=2,
             hind_up=15, nod=5, dip=4, arch_at=(0.1, 0.7), rise_at=(0.4, 1.0))


# ---------------------------------------------------------------------------------------------
# Poses. Offsets from rest. +x raises the front of a forward-pointing part (neck, head) and swings a
# flipper's tip forward; -x opens the jaw. +y turns a part's right side forwards (its front to the
# left); +z lifts its right side.
ALL = ["body", "neck", "head", "jaw", "front_leg_right", "front_leg_left", "hips", "tail",
       "hind_leg_right", "hind_leg_left"]

def _eat_down():
    return Pose(neck=rot(-11 * FIT["down"]), head=rot(-6 * FIT["down"]))


def _bite():
    return _eat_down() | Pose(head=rot(2), jaw=rot(-18))      # the upper jaw lifts as the lower opens


TOSS = Pose(neck=rot(14), head=rot(22), jaw=rot(-22))
GULP = Pose(neck=rot(8), head=rot(12))

SCRATCH_REACH = Pose(front_leg_right=rot(55, 0, 6), head=rot(4, -8, -6))

# The banana pose: on the right side, head and hind flippers raised (towards the seal's left, now up).
_FLIPPERS_BACK = Pose(front_leg_right=rot(-45), front_leg_left=rot(-35))
def _banana():
    """On the chest's lower right edge (FIT, for the model being built)."""
    return Pose(body=rot(0, 0, -70, about=FIT["right_edge"]), neck=rot(-8, 24, 0), head=rot(0, 12, 0),
                hips=rot(0, -12, 0), hind_leg_right=rot(0, -18, 0), hind_leg_left=rot(0, -18, 0)) | _FLIPPERS_BACK

def _asleep():
    return Pose(neck=rot(-14 * FIT["down"]), head=rot(0)) | _FLIPPERS_BACK


YAWN = Pose(neck=rot(-6), head=rot(16), jaw=rot(-30)) | _FLIPPERS_BACK
STRETCH = Pose(neck=rot(10), head=rot(8), front_leg_right=rot(25), front_leg_left=rot(25),
               hind_leg_right=rot(-22, 0, 8), hind_leg_left=rot(-22, 0, -8))

POSES = {"eat_down": _eat_down(), "bite": _bite(), "toss": TOSS, "gulp": GULP, "flipper_scratch": SCRATCH_REACH,
         "banana": _banana(), "asleep": _asleep(), "yawn": YAWN, "stretch": STRETCH}
CLOSE = {"rotation": 0.15, "position": 0.01, "scale": 0.001}


def swim(mob):
    """The hips and hind flippers sweep side to side (the flippers later and wider); the chest sways a
    little against them, the head holds steady; the fore flippers lie back against the body. One sweep covers
    0.7 of the 2.91-block body: 0.7 x 2.91 / 4.3 blocks/s (the plan) = 0.47 s (#253)."""
    length = 0.47
    anim = mob.animation("swim", length, "loop")
    curve(anim, "body", "rotation", y=wave(3, length, 0.5))
    curve(anim, "neck", "rotation", y=wave(2, length, 0.0))
    curve(anim, "hips", "rotation", y=wave(12, length, 0.0))
    for side in ("right", "left"):
        curve(anim, f"hind_leg_{side}", "rotation", x=-8, y=wave(18, length, -0.12))
        curve(anim, f"front_leg_{side}", "rotation", x=-50)


def breathe(mob):
    """Slow and a little uneven: one breath in 3 s, every other one deeper."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.012 + wave(0.009, 3.0) + wave(0.003, 6.0, 0.25), y=1.003 + wave(0.003, 3.0))


def sway(mob):
    """At ease the head drifts a little to each side and nods; the neck carries the nod."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "neck", "rotation", x=wave(1.2, 4.0, 0.1))
    curve(anim, "head", "rotation", x=wave(0.8, 4.0, 0.05), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))


def flipper_scratch(mob):
    """A fore flipper reaches forward to the throat and chest and scratches in three quick strokes; the
    head tilts towards it. One clip per side."""
    for side, pose in (("right", SCRATCH_REACH), ("left", SCRATCH_REACH.mirrored())):
        anim = mob.animation(f"flipper_scratch_{side}", 1.8, "once")
        t = Timeline(anim)
        t.at(0, REST).at(0.4, pose, ease="out")
        t.hold(until=1.3)
        t.at(1.8, REST)
        t.add(f"front_leg_{side}", "rotation", x=between(wave(9, 0.3), 0.4, 1.3, fade=0.05))
        t.write()


def eat_ground(mob):
    """Head down to the food; the hold grabs it, shakes it with the head and tosses it up to swallow;
    then the head comes back up."""
    anim = mob.animation("eat_ground", 3.8, "once")
    t = Timeline(anim, tolerance=CLOSE)
    eat_down = _eat_down()
    t.at(0, REST).at(0.6, eat_down)
    t.at(0.8, _bite()).at(1.0, eat_down, ease="in")
    t.hold(until=1.8)
    t.at(2.2, TOSS, ease="out").at(2.6, GULP).at(3.0, eat_down)
    t.at(3.8, REST)
    t.add("head", "rotation", y=between(wave(14, 0.4), 1.0, 1.8, fade=0.05))   # two shakes of the fish
    return t.write()


def bask(mob):
    """Rolls onto its right side and lifts head and hind flippers into the banana pose; holds it with
    slow breaths and a drifting head (the loop section); rolls back onto the belly."""
    anim = mob.animation("bask", 11.0, "once")
    t = Timeline(anim, tolerance=CLOSE, ground=True)
    t.at(0, REST).at(2.4, _banana(), lag={"neck": 0.3, "head": 0.4, "hips": 0.3, "hind_leg_right": 0.5,
                                         "hind_leg_left": 0.5})
    t.hold(until=8.6, lag={})
    t.at(11.0, REST, lag={"neck": -0.2, "head": -0.2})
    life = (3.0, 8.6)
    t.add("body", "scale", x=between(0.01 + wave(0.01, 4.0), *life))
    t.add("head", "rotation", x=between(wave(2, 4.0, 0.1), *life))
    t.add("hind_leg_right", "rotation", z=between(wave(4, 4.0, 0.3), *life))
    t.add("hind_leg_left", "rotation", z=between(wave(-4, 4.0, 0.3), *life))
    return t.write()


def sleep(mob):
    """Settles flat, the head lowered onto the ground; asleep, only a slow breath (the loop section);
    then a yawn, a stretch and back to rest."""
    anim = mob.animation("sleep", 12.0, "once")
    t = Timeline(anim, tolerance=CLOSE, ground=True)
    t.at(0, REST).at(2.0, _asleep(), lag={"head": 0.3})
    t.hold(until=8.4, lag={})
    t.at(9.2, YAWN).hold(until=9.6)
    t.at(10.4, STRETCH)
    t.at(12.0, REST)
    t.add("body", "scale", x=between(0.012 + wave(0.012, 5.0), 2.4, 8.4))
    return t.write()
