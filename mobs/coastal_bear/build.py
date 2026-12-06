"""The coastal bear (Kodiak and the coastal brown bears), the main model.

Size: card 2.5 x 1.6 x 1.1 blocks -> about 40 long, 26 high, 18 wide texels.
Blocky, not 3D pixel art (style guide, the owner's PR #72): a few well-sized boxes, the
detail (claws, muzzle, the sleek fur) painted. Closest mob: the forest bear (16 boxes,
legs 6x10x6, head/body length 0.38).

Part list (texels, w x h x l):
  body              chest 18x14x15, rump 18x12x14 behind it (the back 2 lower over the hips)
    head            skull 10x9x7, snout 6x5x4
      ear_right/left  2x2x1 each, small and set wide at the back of the skull
    front_leg_right/left  6x12x8 each
    hind_leg_right/left   6x12x8 each
    tail            stub 4x3x2
  11 boxes. No ruff, fringe, hump or belly box: the fur is short and smooth.

Proportion sheet (against the body length 29 = chest 15 + rump 14):
  head 11 long (skull + snout) = 0.38; forest bear 0.38, vanilla polar bear about 0.37
  leg 12 high = 0.41 of the body length; body depth 14 = 0.48
  shoulders 25 above the ground, hips 23: a modest shoulder, less than the forest bear's 4
  chest bottom 11: the deep chest carries the bulk, no belly box below it
  head top 21: carried below the back

Signature features: the size and bulk, the massive broad head with a short wide snout,
small ears set wide, the deep barrel, thick straight legs.

Face (front of the skull, 10 wide x 9 high, top row first; S snout, E eye):
  . . . . . . . . . .   y 20
  . . . . . . . . . .   y 19
  . . E . . . . E . .   y 18   eyes at x -3 and +2 (columns 2 and 7), 4 apart
  . . . . . . . . . .   y 17
  . . S S S S S S . .   y 16   snout 6 wide, centred, rows y 12..16, 4 long
  . . S S S S S S . .   y 15
  . . S S S S S S . .   y 14
  . . S S S S S S . .   y 13
  . . S S S S S S . .   y 12
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

CHEST = (18, 14, 15)
RUMP = (18, 12, 14)
SKULL = (10, 9, 7)
SNOUT = (6, 5, 4)
EAR = (2, 2, 1)
LEG = (6, 12, 8)
TAIL = (4, 3, 2)


def build(form=None):
    mob = Model("coastal_bear")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    chest = body.add(Box("chest", CHEST)).at((-9, 11, -15))
    rump = body.add(Box("rump", RUMP)).attach(chest, "back", align=["bottom"])

    head = body.add(Part("head", pivot=(0, 17, -14)))   # the neck, a little inside the chest
    skull = head.add(Box("skull", SKULL)).attach(chest, "front", align=["bottom"], inset=1, offset={"top": 1})
    head.add(Box("snout", SNOUT)).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", EAR)).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, hip, end in (("front_leg", chest, "front"), ("hind_leg", rump, "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", LEG)).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", TAIL)).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front")

    for animate in (walk, run, swim, breathe, sway, gestures, pounce, eat_ground, rear, attack, sleep):
        animate(mob)

    # The old form has the main body; age shows in its texture (texture.py). Every model gets the
    # main coat and the dark one (the card's [coats]).
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "dark"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, old=form == "old"))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, old=form == "old"))
    return mob


# ---- Animations (behaviour.md). +x rotation tips a part's top backwards: the front of the body
# or head goes up, a hanging leg's lower end swings forward. Adapted from the mountain bear's,
# for this bear's 12-texel legs and its pivots.

HIND = ("hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
HIND_HIPS = (0, 12, 9)          # the hind legs' pivots: the bear rears, leans and lunges about them
LATE = {"ear_right": 0.08, "ear_left": 0.1, "tail": 0.15}
CLOSE = {"rotation": 0.1, "position": 0.01}   # fitted this closely, a loop section's two ends meet

# Poses (offsets from rest).
CROUCH = Pose(head=rot(-8), ear_right=rot(-15), ear_left=rot(-15))         # head low, gathering
REAR_ANGLE = 55
REARED = Pose(
    body=rot(REAR_ANGLE, about=HIND_HIPS),
    head=rot(-REAR_ANGLE + 14),                                             # face level, nose a little up
    hind_leg_right=rot(-REAR_ANGLE), hind_leg_left=rot(-REAR_ANGLE),        # hind legs stay upright
    front_leg_right=rot(-REAR_ANGLE + 25, 0, 4), front_leg_left=rot(-REAR_ANGLE + 30, 0, -4),   # forelegs hang
    tail=rot(-20),
)
HALF_ANGLE = 30
LUNGE = 3
HALF_REARED = Pose(
    body=rot(HALF_ANGLE, about=HIND_HIPS),
    head=rot(-HALF_ANGLE + 10, -6),
    hind_leg_right=rot(-HALF_ANGLE), hind_leg_left=rot(-HALF_ANGLE),
    front_leg_right=rot(-HALF_ANGLE + 70, 0, 30), front_leg_left=rot(-HALF_ANGLE + 40, 0, -10),
    ear_right=rot(-20), ear_left=rot(-20),
)
SWIPE = Pose(
    body=pos(0, 0, -LUNGE),
    head=rot(-6, 12),
    hind_leg_right=rot(-10) + pos(0, 0.3, LUNGE / 2), hind_leg_left=rot(-10) + pos(0, 0.3, LUNGE / 2),
    front_leg_right=rot(-6, 0, -8) + pos(0, 0.6, 0), front_leg_left=rot(8) + pos(0, 0.35, 0),
    ear_right=rot(-20), ear_left=rot(-20),
)
# Fishing (pounce): watching the water, front low and ears forward; gathering back onto the
# hind legs; up and forward with the forelegs reaching; down onto the fish, paws pinning it
# ahead, head plunging in.
WATCH = Pose(body=rot(-6, about=HIND_HIPS), head=rot(-22), ear_right=rot(8), ear_left=rot(8),
             front_leg_right=rot(6) + pos(0, 2, 0), front_leg_left=rot(6) + pos(0, 2, 0))   # elbows give: legs 2 up into the chest
GATHER = Pose(body=rot(4, about=HIND_HIPS) + pos(0, -0.5, 1), head=rot(-14), ear_right=rot(-10), ear_left=rot(-10),
              front_leg_right=rot(-4), front_leg_left=rot(-4))
LEAP_LUNGE = 5   # texels forward at the plunge
LEAP = Pose(body=rot(18, about=HIND_HIPS) + pos(0, 1, -LEAP_LUNGE / 2), head=rot(-22),
            front_leg_right=rot(40, 0, 8), front_leg_left=rot(46, 0, -8),   # forelegs reaching forward, out past the head
            hind_leg_right=rot(-18), hind_leg_left=rot(-18), ear_right=rot(-20), ear_left=rot(-20), tail=rot(10))
PIN = Pose(body=rot(-7, about=HIND_HIPS) + pos(0, 0, -LEAP_LUNGE), head=rot(-40) + pos(0, -0.5, -3),
           front_leg_right=rot(31) + pos(0, 3, 0), front_leg_left=rot(25) + pos(0, 3, 0),   # paws ahead on the fish, elbows bent
           hind_leg_right=rot(-8) + pos(0, 0, LEAP_LUNGE / 2), hind_leg_left=rot(-8) + pos(0, 0, LEAP_LUNGE / 2),
           ear_right=rot(-12), ear_left=rot(-12))
EAT = Pose(body=rot(-6, about=HIND_HIPS), head=rot(-34) + pos(0, -0.5, -3),   # neck reaches forward, clear of the legs
           front_leg_right=rot(22) + pos(0, 2.7, 0), front_leg_left=rot(6) + pos(0, 2, 0))   # the right paw holds the fish down
LIE_DOWN = 8                      # texels the body sinks lying on the belly
LYING = Pose(
    body=pos(0, -LIE_DOWN, 0),
    head=rot(-4) + pos(0, 0, -1),                                          # low, chin forward between the paws
    front_leg_right=rot(88, -20, 0) + pos(0, 0.5, 0), front_leg_left=rot(88, 20, 0) + pos(0, 0.5, 0),   # forelegs flat, apart
    hind_leg_right=rot(-90, 6, 0), hind_leg_left=rot(-90, -6, 0),           # hind legs stretched back
    tail=rot(-15), ear_right=rot(-10), ear_left=rot(-10),
)
LYING_DOWN = REST.blend(LYING, 0.5) | Pose(head=rot(-4))                  # halfway down
AWAKE = LYING | Pose(head=rot(8) + pos(0, 0, -1))                          # still lying, the head up
FRONT_UP = Pose(body=rot(14, about=(0, 4, 9)) + pos(0, -LIE_DOWN + 1.1, 0), head=rot(-10),
                front_leg_right=rot(-14) + pos(0, 2.6, 0), front_leg_left=rot(-14) + pos(0, 2.6, 0),
                hind_leg_right=rot(-100), hind_leg_left=rot(-100))         # forelegs straight, hind legs still back
STRETCH = Pose(
    body=rot(-8, about=HIND_HIPS),                                         # front down, rump up
    head=rot(14), front_leg_right=rot(30) + pos(0, 3.3, 0), front_leg_left=rot(30) + pos(0, 3.3, 0),   # paws reaching forward
    hind_leg_right=rot(8), hind_leg_left=rot(8),                         # hind legs upright under the raised rump
    ear_right=rot(-20), ear_left=rot(-20), tail=rot(15),
)
POSES = {"crouch": CROUCH, "reared": REARED, "half_reared": HALF_REARED, "swipe": SWIPE,
         "watch": WATCH, "gather": GATHER, "leap": LEAP, "pin": PIN, "eat": EAT, "lying": LYING,
         "lying_down": LYING_DOWN, "awake": AWAKE, "front_up": FRONT_UP, "stretch": STRETCH}


def walk(mob):
    """Slow, heavy lateral-sequence walk (behaviour.md, Gait); the passive parts follow the bob."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=13, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1), y=wave(5, 1.0, -0.05), z=wave(2, 1.0, 0.05))
    curve(anim, "tail", "rotation", x=wave(4, 0.5, -0.25), y=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(6, 0.5, -0.3), z=wave(4, 1.0, -0.2))


def breathe(mob):
    """Standing: the barrel (chest and rump) widens and settles, one breath in 2.5 s, height a
    third of the width; the bear's numbers."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.0033 + wave(0.0033, 2.5))


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))


def gestures(mob):
    """The ear flick of the old idle, one ear per clip; the game plays them at random. The ear stands
    on its back lower edge: +x tips its top back (the top front corner 0.67 texel towards the tail
    at 18 degrees; the old idle's -18 tipped it forward), +z on the right ear out."""
    for side, sign in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))


GALLOP = {"hind_left": (0.0, 0.35), "hind_right": (0.1, 0.35), "fore_left": (0.45, 0.35), "fore_right": (0.55, 0.35)}


def run(mob):
    """A gallop (transverse, the front feet landing close together): the body bunches and
    stretches; head level."""
    anim = mob.animation("run", 0.6, "loop")
    gait.walk(mob, anim, GALLOP, swing=18, body=gait.body_motion(heave=0.3))
    curve(anim, "head", "rotation", x=wave(-4, 0.3, -0.05))
    curve(anim, "tail", "rotation", x=12 + wave(5, 0.3, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-18 + wave(4, 0.3, -0.15))


SWIM_PERIOD = 1.2


def swim(mob):
    """A dog paddle: the front a little up, the head held up out of the water, the legs paddling
    in walk order (hind left, fore left, hind right, fore right), wide strokes in front, shorter
    kicks behind; the body rolls a little with the strokes."""
    anim = mob.animation("swim", SWIM_PERIOD, "loop")
    curve(anim, "body", "rotation", x=6 + wave(1, SWIM_PERIOD / 2, -0.1), z=wave(2, SWIM_PERIOD, -0.3))
    curve(anim, "head", "rotation", x=8 + wave(3, SWIM_PERIOD / 2, -0.2))
    for leg, phase, amount in (("hind_leg_left", 0.0, 24), ("front_leg_left", 0.25, 34),
                               ("hind_leg_right", 0.5, 24), ("front_leg_right", 0.75, 34)):
        bend = 10 if leg.startswith("front") else -14   # fore paws reach forward, hind feet trail back
        curve(anim, leg, "rotation", x=bend + wave(amount, SWIM_PERIOD, -phase))
    curve(anim, "tail", "rotation", x=-10 + wave(4, SWIM_PERIOD / 2, -0.3))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-10 + wave(3, SWIM_PERIOD / 2, -0.35))


# Fishing (seconds): watching the water to STRIKE (the loop section 0.75 to 2.95, two rounds of
# the head turning each way), then the strike once, the way out.
STRIKE = 3.1


def pounce(mob):
    """Fishing in the current (behaviour.md): watching the water with small head turns (the loop
    section, two turns each way), gathering, the plunge forward with the forelegs reaching, the paws
    pinning the fish and the head plunging in, a few tugs, then back."""
    anim = mob.animation("pounce", STRIKE + 2.3, "once")
    t = Timeline(anim, planted=HIND, tolerance=CLOSE)
    t.at(0, REST).at(0.5, WATCH, lag=LATE)
    t.hold(until=STRIKE, lag={})
    t.at(STRIKE + 0.3, GATHER, ease="in_out", lag={p: lag / 2 for p, lag in LATE.items()})
    t.at(STRIKE + 0.52, LEAP, ease="out", lag={})
    t.at(STRIKE + 0.72, PIN, ease="in", lag={p: lag / 2 for p, lag in LATE.items()})
    t.hold(until=STRIKE + 1.3, lag={})
    t.at(STRIKE + 2.0, REST, lag=LATE)
    t.hold(until=STRIKE + 2.3, lag={})
    later = STRIKE - 2.0                                 # the tugs' wave moved with them: they look as before
    t.add("head", "rotation", y=between(wave(6, 1.1), 0.5, STRIKE),
          x=between(wave(5, 0.25, -later / 0.25), STRIKE + 0.8, STRIKE + 1.3))   # tugs at the fish under the paws
    t.write()


def eat_ground(mob):
    """Eating the catch on the bank: the right paw holds it down, tearing jerks, then chewing nods
    (the loop section holds both, 0.75 to 3.25 s, still at both ends)."""
    anim = mob.animation("eat_ground", 4.1, "once")
    t = Timeline(anim, planted=HIND + ("front_leg_left",), tolerance=CLOSE)
    t.at(0, REST).at(0.6, EAT, lag=LATE)
    t.hold(until=3.3, lag={})
    t.at(3.85, REST, lag=LATE)
    t.hold(until=4.1, lag={})
    later = 0.1                                          # tearing and chewing as they were, 0.1 s later
    tear, chew = (0.7 + later, 1.6 + later), (1.8 + later, 3.1 + later)
    t.add("head", "rotation", x=between(wave(6, 0.45, -later / 0.45), *tear) + between(wave(3, 0.3, -later / 0.3), *chew),
          y=between(wave(-8, 0.45, 0.25 - later / 0.45), *tear))
    t.write()


def rear(mob):
    """Up on the hind legs to look and scent around (not a warning): rise, two bursts of short
    sniffs (the loop section holds both), drop back. The game turns the head to look."""
    anim = mob.animation("rear", 4.6, "once")
    t = Timeline(anim, planted=HIND, tolerance=CLOSE)
    t.at(0, REST).at(0.3, CROUCH)
    t.at(1.0, REARED, ease="in_out", lag=LATE)
    t.hold(until=3.7, lag={})
    t.at(4.2, REST, ease="in", lag=LATE)           # falls: speeds up into the ground
    t.add("head", "rotation", x=between(wave(2.5, 0.25), 1.3, 1.9) + between(wave(2.5, 0.25), 2.5, 3.1))
    t.write()


def attack(mob):
    """Lunge and swipe: gather, rise half onto the hind legs, come down hard and forward with the
    right paw swiping across, then back to the stance."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, planted=HIND)
    quick = {p: lag / 2 for p, lag in LATE.items()}
    t.at(0, REST).at(0.2, CROUCH)
    t.at(0.5, HALF_REARED, lag=quick)
    t.at(0.68, SWIPE, ease="in", lag=quick)
    t.hold(until=0.85, lag={})
    t.at(1.25, REST, lag=quick)
    t.hold(until=1.4, lag={})
    t.write()


# Sleep, one action (seconds): lying down to 2.55, asleep to 9.6 (the loop section 3.0 to 9.0, two
# breaths), waking and looking round to 12.2, getting up to 14.35 (the hurry stretch), the long
# stretch, the shake from 16.15.
ASLEEP = 9.6


def sleep(mob):
    """Lies down: front legs forward, the body sinks onto the belly, hind legs back, the head onto
    the paws. Asleep with slow breathing and an ear twitch. Then unhurried: the head comes up and
    looks round, the forelegs push the front up, the hind legs come under and the rump rises, a
    long stretch forward, and a shake that runs from the head back to the rump and dies away."""
    anim = mob.animation("sleep", 17.4, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)   # the legs fold without passing through the ground
    t.at(0, REST).at(1.2, LYING_DOWN, lag=LATE)
    t.at(2.4, LYING, lag=LATE)
    t.hold(until=ASLEEP, lag={})
    t.at(ASLEEP + 1.0, AWAKE, lag={})
    t.hold(until=ASLEEP + 2.6, lag={})                  # looks round
    t.at(ASLEEP + 3.6, FRONT_UP, lag=LATE)
    t.at(ASLEEP + 4.6, REST, lag=LATE)
    t.at(ASLEEP + 5.4, STRETCH, lag=LATE)
    t.hold(until=ASLEEP + 6.0, lag={})
    t.at(ASLEEP + 6.5, REST, lag=LATE)
    t.hold(until=ASLEEP + 7.8, lag={})
    asleep = (2.6, ASLEEP - 0.1)
    t.add("body", "position", y=between(wave(0.15, 3, 0.25), *asleep))   # the loop's ends at the top of a breath
    t.add("head", "rotation", x=between(wave(1, 3, 0.15), *asleep),
          y=between(wave(12, 1.6), ASLEEP + 1.0, ASLEEP + 2.6))
    t.add("ear_left", "rotation", x=twitch(6.6, -12))
    shake_at = ASLEEP + 6.55
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 5, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("tail", 12, 0.22)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.2, fade=0.1))
    t.write()
