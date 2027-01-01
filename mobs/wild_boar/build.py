"""The wild boar (the main model).

Size: card 1.5 x 0.95 x 0.6 blocks -> about 24 long, 15 high, 10 wide texels.

Part list (texels, w x h x l):
  body              chest 10x8x10, rump 8x7x8 (lower and narrower: small hindquarters)
    head            skull 8x7x4, running on 4 deep into the chest as the neck (8x5x4), snout 4x4x4, tusks 1x2x1 each on the snout's sides
      ear_right/left  2x3x1 upright at the back of the skull
    ridge           the mane: a fringe of bristles (plane 0x2x8) along the withers
    front_leg_right/left, hind_leg_right/left  3x6x4 each, flush with the rump's sides, a texel in from the chest's
    tail            2x5x1 hanging from the rump's back
  15 boxes.

Forms and coats (after the animation stage): the form old (wild_boar_old) has the heavy
shoulders of an old boar, the chest 9 high instead of 8 (the ridge one higher with it), long
tusks that grow out and then up (two boxes 1x2x1, the outer one a texel higher), and a grizzled snout;
its pivots are the main model's. The coat winter is the coat 0.7 of a shade darker with fewer
grizzled tips, and the ridge 3 texels high instead of 2: its top row is the plane in the group
coat_winter_ridge, which hangs from the ridge so it rises with it in the charge. The old
variant piglet_stripes is not made any more (young animals); its built file stays.

The form female (wild_boar_female), the sow: no tusks (her short canines stay inside the lips), a
lighter head (skull 6x6x4, snout 4x3x4) and no heavy forequarter: the chest 8x7x8 is as wide as
the rump and two texels shorter at the front, the back a texel lower (12, rump 11) and the ridge one
texel high and 6 long, since the mane is the boar's. 22 long, 13 high and 8 wide against the boar's 24, 15 and 10. Her hind
legs and rump stand where the boar's do, so the poses about the hind hips fit her as they are;
lying on her side she is laid a texel lower (`lying`), by her narrower flank.

Proportion sheet (against the body length 17 = chest 10 + rump 8 - 1 overlap):
  head 7 long out of the chest (skull 4 - 1 + snout 4) = 0.41; vanilla pig 8/16 = 0.5,
    longer here for the wedge, but lower and narrower so the body stays heavier
  leg 6 high = 0.35 of the body length (pig 6/16 = 0.38)
  chest top 13, ridge top 15, rump top 12: high shoulders, low rump
  head top 11, snout bottom 4: the head is carried low, below the back

Signature features: the big wedge head carried low with tusks, the high
bristle ridge over the shoulders, the small low rump.

Face (front of the skull, 8 wide x 7 high, top row first; S snout, E eye, T tusk beside the snout):
  . . . . . . . .   y 10
  . . . . . . . .   y 9
  . E . . . . E .   y 9    eyes at x -3 and +2 (columns 1 and 6), above the snout's corners (note 3)
  . T S S S S T .   y 7    snout 4 wide, centred, rows y 4..7, 4 long; tusks y 7..8 beside it, 1 above the snout
  . T S S S S T .   y 6
  . . S S S S . .   y 5
  . . S S S S . .   y 4
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The walk (behaviour.md, Gait): lateral sequence, each foot down 60 % of the cycle.
BOAR_WALK = {"hind_left": (0.0, 0.6), "fore_left": (0.25, 0.6), "hind_right": (0.5, 0.6), "fore_right": (0.75, 0.6)}

# Poses (offsets from rest). On the head, which reaches forward from its pivot, -x tips the snout down.
FRONT_HIPS = (0, 6, -6)   # the front legs' pivots
HIND_HIPS = (0, 6, 7)     # the hind legs' pivots: rooting pitches the body forward about them
ROOT_DOWN = Pose(
    body=rot(-6, about=HIND_HIPS),
    head=rot(-19) + pos(0, 0.4, -2.8),   # the neck slides out of the chest: the disc on the ground, in front of the legs
    ear_right=rot(10), ear_left=rot(10), tail=rot(-10),
)
ROOT_PUSH = ROOT_DOWN | Pose(head=rot(-14) + pos(0, 0.1, -3.4), body=rot(-5, about=HIND_HIPS))   # shoves forward and up
CHARGE = Pose(head=rot(-14), ear_right=rot(25), ear_left=rot(25), tail=rot(-140))   # tusks forward, tail straight up


def pitch(angle, hip=(6, 7), pivot=(9, 0)):
    """The body pitched `angle` with the hind hips kept in place (their y, z and the body's pivot)."""
    a = math.radians(angle)
    y, z = hip[0] - pivot[0], hip[1] - pivot[1]
    return rot(angle) + pos(0, y - (y * math.cos(a) - z * math.sin(a)), z - (z * math.cos(a) + y * math.sin(a)))


# The toss of the attack: the tusks dip under the target, then rip up and to the left. Head, ears and
# tail only, so it plays over a gait; the head takes the body's old pitch (-5 and +7) as its own.
DIP = Pose(head=rot(-21, -8), ear_right=rot(20), ear_left=rot(20), tail=rot(-50))
TOSS = Pose(head=rot(30, 12, 10) + pos(0, 1.6, -2.0), ear_right=rot(6), ear_left=rot(6), tail=rot(-65))

# Lying down: front first onto the knees, the rump after it, then over onto the right side. The legs
# are one box each: folding, they also draw up into the body a little (the bent knee).
KNEEL = Pose(
    body=pitch(-15), head=rot(8) + pos(0, 0.5, 0), tail=rot(-15),
    front_leg_right=rot(-75), front_leg_left=rot(-75),   # feet back, under the chest
)
# On the belly: the forelegs folded back inside the body, the hind legs forward along the flanks with their
# outer half texel showing; asleep the chin lies on the ground too.
BELLY = Pose(
    body=pos(0, -5, 0), head=rot(4) + pos(0, 1.5, 0),
    front_leg_right=rot(-90) + pos(-0.5, 1.5, 0), front_leg_left=rot(-90) + pos(0.5, 1.5, 0),
    hind_leg_right=rot(90) + pos(0.5, 1, 0), hind_leg_left=rot(90) + pos(-0.5, 1, 0),
)
ASLEEP = BELLY | Pose(head=pos(0, 1, 0), ear_right=rot(12), ear_left=rot(12))
SIDE = Pose(
    body=rot(0, 3, -90) + pos(3, -4, 0),
    head=rot(-4, -20, 0) + pos(0, 0, -0.5), ear_right=rot(15), ear_left=rot(20, 0, 10), tail=rot(0, 0, 12),
    front_leg_right=rot(-8, 0, 9), front_leg_left=rot(14, 0, 16),   # the lower leg back, out of the head's way
    hind_leg_right=rot(8, 0, 10), hind_leg_left=rot(-16, 0, 18),
)
SIT = Pose(body=pitch(17) + pos(0, -3, 0), head=rot(-12), hind_leg_right=rot(75) + pos(0, -1, 0), hind_leg_left=rot(75) + pos(0, -1, 0))   # front up first
RUB = SIDE | Pose(
    body=rot(0, 0, -118) + pos(3, -4, 0), head=rot(4, -6, 0) + pos(0, 0, -0.7),
    front_leg_right=rot(20, 0, 4), front_leg_left=rot(-15, 0, 14), hind_leg_right=rot(12, 0, 4), hind_leg_left=rot(-20, 0, 14),
)
POSES = {"root_down": ROOT_DOWN, "root_push": ROOT_PUSH, "charge": CHARGE, "dip": DIP, "toss": TOSS, "kneel": KNEEL,
         "belly": BELLY, "asleep": ASLEEP, "side": SIDE, "sit": SIT, "rub": RUB}


COATS = (None, "winter")


def build(form=None):
    mob = Model("wild_boar")
    old, sow = form == "old", form == "female"

    body = mob.add(Part("body", pivot=(0, 9, 0)))
    if sow:   # no heavy forequarter: the chest as wide as the rump, lower, and shorter at the front
        chest = body.add(Box("chest", (8, 7, 8))).at((-4, 5, -6))
    else:
        chest = body.add(Box("chest", (10, 9 if old else 8, 10))).at((-5, 5, -8))   # the old boar's shoulders a texel higher
    rump = body.add(Box("rump", (8, 6 if sow else 7, 8))).attach(chest, "back", align=["bottom"], inset=1)

    head = body.add(Part("head", pivot=(0, 7, -6 if sow else -8)))    # low in the neck, inside the chest's front: the head dips without swinging into the front legs
    skull = head.add(Box("skull", (6, 6, 4) if sow else (8, 7, 4))).attach(chest, "front", align=["bottom"], inset=1, offset={"bottom": 1})
    # The head's own outline runs on into the chest, hidden there: it slides out to root and shows in the toss.
    head.add(Box("neck", (6, 4, 4) if sow else (8, 5, 4))).attach(skull, "back", align=["top"])
    snout = head.add(Box("snout", (4, 3 if sow else 4, 4))).attach(skull, "front", align=["bottom"])
    tusks = None if sow else head.add(Part("tusks", pivot=(0, 7, -13)))   # a small part of their own, so the head keeps its boxes
    for side in () if sow else ("right", "left"):   # the sow's canines are short and stay inside the lips
        # the old boar's grow out of the lip and then up, in two steps; their tops stay below the eyes
        tusk = tusks.add(Box(f"tusk_{side}", (1, 2, 1))).attach(
            snout, side, align=["top", "front"], offset={"back": 1} if old else {"back": 1, "top": 1})
        if old:
            tusks.add(Box(f"tusk_tip_{side}", (1, 2, 1))).attach(tusk, side, align=["top"], offset={"top": 1})
    ear = head.add(Part("ear_right", rotation=(-8, 0, 6)))    # upright, a little forward and out; its lowest texel in the skull
    x, y, z = ear.add(Box("ear_right", (2, 4, 1))).attach(skull, "top", align=["right", "back"], inset=1,
                                                          offset={"front": 1}).point("bottom", "front")
    ear.pivot = (x, y + 1, z)
    head.add(mirror(ear))

    # The mane: a fringe of bristles along the withers, lower on the sow; the winter coat's is a texel taller.
    ridge = body.add(Part("ridge"))
    long = 6 if sow else 8
    bristles = ridge.add(Box("ridge", (0, 1 if sow else 2, long))).attach(chest, "top", align=["front"], offset={"back": 0 if sow else 1})
    ridge.pivot = bristles.point("bottom")
    winter = ridge.add(Part("coat_winter_ridge", pivot=ridge.pivot))     # the winter coat's taller ridge: its top row
    winter.add(Box("ridge_winter", (0, 1, long))).attach(bristles, "top", align=["front"])

    # Four like legs, the front pair in line with the hind pair under the narrower rump.
    for name, hip, end, inward in (("front_leg", chest, "front", {"back": 1, "left": 0 if sow else 1}),
                                   ("hind_leg", rump, "back", {})):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (3, 6, 4))).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        # A 3-wide leg has no whole-texel middle: its pivot sits half a texel towards the mob's middle,
        # the same on both sides through the mirror.
        top = box.point("top", "left")
        leg.pivot = (top[0] + 1, top[1], top[2])
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(-8, 0, 0)))    # hangs down the rump from its upper edge
    box = tail.add(Box("tail", (2, 5, 1))).attach(rump, "back", align=["top"], offset={"bottom": 1})
    tail.pivot = box.point("top", "front")

    for animate in (walk, run, charge, breathe, sway, gestures, graze, attack, sleep, wallow):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


EARS = ("ear_right", "ear_left")


def walk(mob):
    """Quick short-stepped lateral walk; one nod of the heavy head, one ear beat and one swing of the tail a cycle."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, BOAR_WALK, swing=20, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.2, 1.0, -0.1), y=wave(2, 1.0, -0.05))
    curve(anim, "tail", "rotation", z=wave(10, 1.0, -0.2))
    for ear, phase in zip(EARS, (-0.3, -0.35)):
        curve(anim, ear, "rotation", x=wave(7, 1.0, phase))


def breathe(mob):
    """Breathing while it stands (the Ambients table's medium row): the barrel widens 0 to 2.5 % and
    rises a third as much, one breath in 2 s; head, legs, ridge and tail keep their size and place."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """At ease: the low head drifts a little to each side and nods (the medium row), out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(5, 6.0))


def gestures(mob):
    """Short one-shots from rest to rest, played by the game at random on top of what the boar does: an
    ear flicks back (+x tips the upright ear back) and out; the thin tail flicks to one side; the
    snout lifts and sinks again."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 8 * out))
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 30, 0.4))
    anim = mob.animation("sniff", 1.0, "once")
    lift = Curve(lambda t: 8 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)    # up 8 degrees and down again
    curve(anim, "head", "rotation", x=lift)


# A loop section's two ends may differ by 0.2 degree and 0.02 texel: fit tighter than the default.
SEAM = {"rotation": 0.1, "position": 0.01}


def graze(mob):
    """Foraging: snout down into the ground (the way in, settled by 0.7 s), one shove forward and up (the
    loop section, 0.7 to 1.9 s), up again (the way out). The tail is left to tail_swish."""
    anim = mob.animation("graze", 2.5, "once")
    t = Timeline(anim, planted=LEGS, tolerance=SEAM)
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15}
    t.at(0, REST).at(0.5, ROOT_DOWN, lag=late).hold(until=0.7, lag={})
    t.at(1.2, ROOT_PUSH).at(1.9, ROOT_DOWN)
    t.at(2.3, REST, lag=late)
    t.hold(until=2.5, lag={})
    t.write()


def charge(mob):
    """Head low, bristles up, tail up, a fast trot under it; the game moves the mob."""
    anim = mob.animation("charge", 0.5, "loop")
    gait.walk(mob, anim, gait.TROT, swing=26, body=gait.body_motion(roll=1))
    curve(anim, "head", "rotation", x=-14)
    curve(anim, "ridge", "scale", y=1.35)       # the mane up; the winter coat's top row rises with them
    curve(anim, "tail", "rotation", x=-140 + wave(5, 0.5, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=25 + wave(4, 0.5, -0.3))


# A boar gallops on short legs: the hind feet land close together, then the front feet, then all
# four are gathered under it in the air.
GALLOP = {"hind_left": (0.0, 0.2), "hind_right": (0.12, 0.2), "fore_left": (0.45, 0.2), "fore_right": (0.57, 0.2)}
RUN, RUN_SWING = 0.37, 40   # seconds a gallop stride: long bounds, the plan's 7.3 blocks/s (#253)


def run(mob):
    """Flight: a gallop rocking from the hind feet to the front feet, the tail straight up, the head
    level (the head-low rush with the bristles up is charge)."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(pitch=wave(1.2, RUN, 0.1)))
    curve(anim, "head", "rotation", x=3 + wave(-0.8, RUN, 0.1))
    curve(anim, "tail", "rotation", x=-140 + wave(6, RUN, -0.2), z=wave(5, RUN))
    for ear, phase in zip(EARS, (-0.2, -0.25)):
        curve(anim, ear, "rotation", x=20 + wave(4, RUN, phase))
    return result


def attack(mob):
    """The hit: the head dips, then rips up and to the side with the tusks (the hit lands at 0.34 s).
    Legs and body are left to the gait, so it plays over standing and the run."""
    anim = mob.animation("attack", 0.9, "once")
    t = Timeline(anim)
    late = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.08}
    t.at(0, REST).at(0.2, DIP).at(0.34, TOSS, ease="out", lag=late)
    t.hold(until=0.44, lag=late)
    t.at(0.8, REST, lag=late)
    t.write()


# ---- Lying down and getting up

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
SOLID = ("body", "head") + LEGS


def on_ground(mob, anim, stops, standing, layers=(), tolerance=SEAM):
    """Key poses that lie down or get up. stops: (time, pose, ease, lag) each; standing: per leg the
    (start, end) times between which its foot stays on its spot; layers: (part, channel, axes) on top;
    tolerance: the fit's, tight enough for a loop section's seam.
    The body is lifted wherever it would sink into the ground, so it rolls over its own edges; a leg
    that would is drawn up into the body instead (the bent knee of a leg that is one box)."""
    t, legs = Timeline(anim, tolerance=tolerance), Timeline(anim, tolerance=tolerance)
    for time, pose, ease, lag in stops:
        for line, own in ((t, False), (legs, True)):
            line.at(time, Pose(**{k: v for k, v in pose.parts.items() if (k in LEGS) == own}), ease,
                    lag={k: v for k, v in lag.items() if (k in LEGS) == own})
    for part, channel, axes in layers:
        (legs if part in LEGS else t).add(part, channel, **axes)

    times = np.linspace(0, anim.length, int(round(anim.length * 120)) + 1)
    moves = {p: [(legs if p in LEGS else t).function(p, c)[0](times) for c in ("rotation", "position")] for p in SOLID}
    stands = {}
    for leg in LEGS:
        stands[leg] = np.zeros(len(times))
        for start, end in standing.get(leg, ()):
            up = np.clip((times - start) / 0.2, 0, 1) if start > 0 else np.ones(len(times))
            down = np.clip((end - times) / 0.2, 0, 1) if end < anim.length else np.ones(len(times))
            stands[leg] = np.maximum(stands[leg], (1 - np.cos(np.pi * np.minimum(up, down))) / 2)

    corners = {p: np.array([[(b.from_, b.to)[i][0], (b.from_, b.to)[j][1], (b.from_, b.to)[k][2], 1.0]
                            for b in mob.part(p).children if isinstance(b, Box)
                            for i in (0, 1) for j in (0, 1) for k in (0, 1)]) for p in SOLID}
    lowest = lambda part, offsets: (corners[part] @ gait.world(mob.part(part), offsets).T)[:, 1].min()
    lift = np.zeros(len(times))
    for i in range(len(times)):
        offsets = {p: (moves[p][0][i], moves[p][1][i]) for p in SOLID}
        lift[i] = max(0.0, -min(lowest(p, offsets) for p in ("body", "head")))
    t.add("body", "position", y=lambda x: np.interp(x, times, lift))
    t.write()

    moves["body"][1] = moves["body"][1] + np.outer(lift, (0, 1, 0))
    for name in LEGS:
        leg, guess = gait.leg(mob, name), (0.0, 0.0)
        for i in np.flatnonzero(stands[name]):
            parent = gait.world(leg.part.parent, {"body": (moves["body"][0][i], moves["body"][1][i])})
            target = (parent @ np.append(np.array(leg.part.pivot, dtype=float), 1))[:3]
            guess, r, p = gait.stand(leg, parent, target, 0.0, guess)
            for c, v in enumerate((r, p)):
                moves[name][c][i] += (v - moves[name][c][i]) * stands[name][i]
        for i in range(len(times)):
            offsets = {p: (moves[p][0][i], moves[p][1][i]) for p in ("body", name)}
            sunk = min(0.0, lowest(name, offsets))
            moves[name][1][i] = moves[name][1][i] - gait.world(leg.part.parent, offsets)[1, :3] * sunk
        for channel, values in zip(("rotation", "position"), moves[name]):
            curve(anim, name, channel, *(lambda x, v=values[:, a]: np.interp(x, times, v) for a in range(3)),
                  tolerance=tolerance[channel])


LATE = {"ear_right": 0.08, "ear_left": 0.1, "tail": 0.15}


def lying(mob, pose):
    """A pose on the side for this model. SIDE, HEAD_UP and RUB lay the boar's flank, 5 texels from
    its middle, on the ground; a narrower form (the sow) is laid lower by the difference."""
    narrower = 5 - max(box.to[0] for box in mob.part("body").children if isinstance(box, Box))
    return pose | Pose(body=pose.move("body") + pos(0, -narrower, 0)) if narrower else pose


LIE = [(0, REST, "linear", {}), (0.9, KNEEL, "in_out", LATE), (1.7, BELLY, "in_out", LATE)]    # standing to the belly


def shake(start, length, strength=1.0):
    """A shake that runs from the head back to the tail and dies away, as layers."""
    fade = lambda f: lambda t: between(f, start, start + length, fade=0.1)(t) * np.clip(1 - (t - start) / length, 0, 1)
    return [(part, "rotation", {"z": fade(wave(amount * strength, 0.18, -delay / 0.18))})
            for part, amount, delay in (("head", 16, 0.0), ("ear_right", 25, 0.04), ("ear_left", 25, 0.05),
                                        ("body", 5, 0.06), ("ridge", 12, 0.1), ("tail", 25, 0.14))]


def sleep(mob):
    """The way in: down on its knees, the rump after it onto the belly, the chin on the ground last. Asleep
    (the loop section, 2.8 to 6.8 s): one slow breath. The way out: the head comes up, it sits up on the
    front legs and heaves the rump up after them (the hurry stretch, 8.4 to 11.5 s), then shakes itself."""
    anim = mob.animation("sleep", 13.3, "once")
    up = 6.8
    on_ground(mob, anim, LIE + [
        (2.5, ASLEEP, "in_out", {}), (up, ASLEEP, "linear", {}), (up + 0.9, BELLY, "in_out", {}),
        (up + 2.8, BELLY, "linear", {}), (up + 3.5, SIT, "in_out", LATE), (up + 3.9, SIT, "linear", {}),
        (up + 4.5, REST, "in_out", LATE), (up + 6.5, REST, "linear", {})],
        {"front_leg_right": [(0, 0.45), (up + 2.75, up + 6.5)], "front_leg_left": [(0, 0.6), (up + 2.9, up + 6.5)],
         "hind_leg_right": [(0, 1.5), (up + 3.85, up + 6.5)], "hind_leg_left": [(0, 1.6), (up + 4.0, up + 6.5)]},
        [("body", "scale", {"x": between(wave(0.02, 4), 2.6, 7.0)})] + shake(up + 5.0, 1.3))


def wallow(mob):
    """Rolling in the mud: down onto its belly, over onto its side and towards the back (the way in), rubbing
    shoulder and neck with kicking legs (the loop section, 3.4 to 4.8 s: one rock), back over the belly and up
    (the hurry stretch, 4.95 to 7.05 s) with a short shake."""
    anim = mob.animation("wallow", 8.05, "once")
    side, rub, rock = lying(mob, SIDE), lying(mob, RUB), 1.4
    on_ground(mob, anim, LIE + [
        (2.5, side, "in", LATE | {"head": 0.12}), (3.1, rub, "in_out", {}), (4.95, rub, "linear", {}), (5.45, side, "in_out", {}),
        (5.95, BELLY, "in_out", LATE), (6.45, SIT, "in_out", LATE), (6.95, REST, "in_out", LATE), (8.05, REST, "linear", {})],
        {"front_leg_right": [(0, 0.45), (5.95, 8.05)], "front_leg_left": [(0, 0.6), (6.05, 8.05)],
         "hind_leg_right": [(0, 1.5), (6.4, 8.05)], "hind_leg_left": [(0, 1.6), (6.5, 8.05)]},
        [("body", "rotation", {"z": between(wave(12, rock), 3.0, 5.05), "y": between(wave(5, rock, 0.25), 3.0, 5.05)}),
         ("head", "rotation", {"x": between(wave(6, rock, 0.2), 3.0, 5.05)})]
        + [(leg, "rotation", {"x": between(wave(18, rock, phase), 3.0, 5.05)})
           for leg, phase in zip(LEGS, (0.0, 0.3, 0.55, 0.8))] + shake(7.05, 0.9, 0.8))
