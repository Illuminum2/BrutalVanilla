"""The wild boar (the main model).

Size: card 1.5 x 0.95 x 0.6 blocks -> about 24 long, 15 high, 10 wide texels.

Part list (texels, w x h x l):
  body              chest 10x8x10, rump 8x7x8 (lower and narrower: small hindquarters)
    head            skull 8x7x5, snout 4x4x3, tusks 1x2x1 each on the snout's sides
      ear_right/left  planes 2x3 upright at the back of the skull
    ridge           plane 0x2x10, the bristle ridge standing on the chest
    front_leg_right/left  3x6x4 each, one texel in from the chest's sides (note 4)
    hind_leg_right/left   2x6x4 each, thin, one texel in from the rump's sides
    tail            plane 2x4 hanging from the rump's back
  12 boxes.

Forms and coats (after the animation stage): the form old (wild_boar_old) has the heavy
shoulders of an old boar, the chest 9 high instead of 8 (the ridge one higher with it), long
tusks 1x3x1 (a texel longer below) with a tip 1x1x1 curving out at the top, and a grizzled snout;
its pivots are the main model's. The coat winter is the coat 0.7 of a shade darker with fewer
grizzled tips, and the ridge 3 texels high instead of 2: its top row is the plane in the group
coat_winter_ridge, which hangs from the ridge so it rises with it in the charge. The old
variant piglet_stripes is not made any more (young animals); its built file stays.

The form female (wild_boar_female), the sow: no tusks (her short canines stay inside the lips), a
lighter head (skull 6x6x5, snout 4x3x3) and no heavy forequarter: the chest 8x7x8 is as wide as
the rump and two texels shorter at the front, the front legs 2 wide like the hind legs, the back a
texel lower (12, rump 11) and the ridge one texel high (8 long; two with the winter coat), since
the mane is the boar's. 22 long, 13 high and 8 wide against the boar's 24, 15 and 10. Her hind
legs and rump stand where the boar's do, so the poses about the hind hips fit her as they are;
lying on her side she is laid a texel lower (`lying`), by her narrower flank.

Proportion sheet (against the body length 17 = chest 10 + rump 8 - 1 overlap):
  head 7 long out of the chest (skull 5 - 1 + snout 3) = 0.41; vanilla pig 8/16 = 0.5,
    longer here for the wedge, but lower and narrower so the body stays heavier
  leg 6 high = 0.35 of the body length (pig 6/16 = 0.38)
  chest top 13, ridge top 15, rump top 12: high shoulders, low rump
  head top 11, snout bottom 4: the head is carried low, below the back

Signature features: the big wedge head carried low with tusks, the high
bristle ridge over the shoulders, the small low rump on thin hind legs.

Face (front of the skull, 8 wide x 7 high, top row first; S snout, E eye, T tusk beside the snout):
  . . . . . . . .   y 10
  . . . . . . . .   y 9
  . E . . . . E .   y 9    eyes at x -3 and +2 (columns 1 and 6), above the snout's corners (note 3)
  . T S S S S T .   y 7    snout 4 wide, centred, rows y 4..7, 3 long; tusks y 7..8 beside it, 1 above the snout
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
    body=rot(-8, about=HIND_HIPS),
    head=rot(-28),                       # snout into the ground, about 1.5 texels deep
    ear_right=rot(10), ear_left=rot(10), tail=rot(-10),
)
ROOT_PUSH = ROOT_DOWN | Pose(head=rot(-20), body=rot(-6, about=HIND_HIPS))   # shoves forward and up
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
BELLY = Pose(
    body=pos(0, -3, 0), head=rot(2),
    front_leg_right=rot(-90) + pos(0, -1, 0), front_leg_left=rot(-90) + pos(0, -1, 0),   # the body rests on the folded legs
    hind_leg_right=rot(90) + pos(0, -1, 0), hind_leg_left=rot(90) + pos(0, -1, 0),       # feet forward, under the belly
)
SIDE = Pose(
    body=rot(0, 3, -90) + pos(3, -4, 0),
    head=rot(-4, -20, 0) + pos(0, 0, -0.5), ear_right=rot(15), ear_left=rot(20, 0, 10), tail=rot(0, 0, 12),
    front_leg_right=rot(-8, 0, 9), front_leg_left=rot(14, 0, 16),   # the lower leg back, out of the head's way
    hind_leg_right=rot(8, 0, 10), hind_leg_left=rot(-16, 0, 18),
)
HEAD_UP = SIDE | Pose(head=rot(0, 24, 18) + pos(0, 0, -0.5), front_leg_left=rot(-8, 0, 16), ear_right=rot(-5), ear_left=rot(-5))        # the head off the ground, looking round
SIT = Pose(body=pitch(17) + pos(0, -3, 0), head=rot(-12), hind_leg_right=rot(75) + pos(0, -1, 0), hind_leg_left=rot(75) + pos(0, -1, 0))   # front up first
RUB = SIDE | Pose(
    body=rot(0, 0, -118) + pos(3, -4, 0), head=rot(4, -6, 0) + pos(0, 0, -0.7),
    front_leg_right=rot(20, 0, 4), front_leg_left=rot(-15, 0, 14), hind_leg_right=rot(12, 0, 4), hind_leg_left=rot(-20, 0, 14),
)
POSES = {"root_down": ROOT_DOWN, "root_push": ROOT_PUSH, "charge": CHARGE, "dip": DIP, "toss": TOSS, "kneel": KNEEL,
         "belly": BELLY, "side": SIDE, "head_up": HEAD_UP, "sit": SIT, "rub": RUB}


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
    skull = head.add(Box("skull", (6, 6, 5) if sow else (8, 7, 5))).attach(chest, "front", align=["bottom"], inset=1, offset={"bottom": 1})
    snout = head.add(Box("snout", (4, 3 if sow else 4, 3))).attach(skull, "front", align=["bottom"])
    tusks = None if sow else head.add(Part("tusks", pivot=(0, 7, -13)))   # a small part of their own, so the head keeps its boxes
    for side in () if sow else ("right", "left"):   # the sow's canines are short and stay inside the lips
        # the old boar's are a texel longer downwards (their tops stay below the eyes) and curve out at the tip
        tusk = tusks.add(Box(f"tusk_{side}", (1, 3 if old else 2, 1))).attach(
            snout, side, align=["top", "front"], offset={"back": 1, "top": 1})
        if old:
            tusks.add(Box(f"tusk_tip_{side}", (1, 1, 1))).attach(tusk, side, align=["top"])
    ear = head.add(Part("ear_right"))
    ear_plane = ear.add(Box("ear_right", (2, 3, 0))).attach(skull, "top", align=["right", "back"], offset={"front": 2})   # note 5
    ear.pivot = ear_plane.point("bottom")
    head.add(mirror(ear))

    ridge = body.add(Part("ridge"))
    ridge_plane = ridge.add(Box("ridge", (0, 1, 8) if sow else (0, 2, 10))).attach(chest, "top", align=["front"])   # the mane is the boar's
    ridge.pivot = ridge_plane.point("bottom")
    winter = ridge.add(Part("coat_winter_ridge", pivot=ridge.pivot))     # the winter coat's taller ridge: its top row
    winter.add(Box("ridge_winter", (0, 1, 8 if sow else 10))).attach(ridge_plane, "top", align=["front"])

    for name, hip, size, end, inward in (("front_leg", chest, (2 if sow else 3, 6, 4), "front", {"back": 1, "left": 1}),
                                         ("hind_leg", rump, (2, 6, 4), "back", {"left": 1})):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", size)).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        # The 3-wide front leg (note 4) has no whole-texel middle: its pivot sits half a texel
        # towards the mob's middle, the same on both sides through the mirror.
        top = box.point("top", "left") if size[0] % 2 else box.point("top")
        leg.pivot = (top[0] + size[0] // 2, top[1], top[2]) if size[0] % 2 else top
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(-12, 0, 0)))   # hangs a little off the rump, not flat on it
    tail_plane = tail.add(Box("tail", (2, 4, 0))).attach(rump, "back", align=["top"], offset={"bottom": 1})
    tail.pivot = tail_plane.point("top")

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
    """Quick short-stepped lateral walk; the heavy head nods after each front footfall."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, BOAR_WALK, swing=20, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1), y=wave(3, 1.0, -0.05))
    curve(anim, "tail", "rotation", x=wave(5, 0.5, -0.25), z=wave(10, 1.0, -0.2))
    for ear, phase in zip(EARS, (-0.3, -0.35)):
        curve(anim, ear, "rotation", x=wave(8, 0.5, phase))


def breathe(mob):
    """Breathing while it stands (the Ambients table's medium row): the barrel widens 0 to 2.5 % and
    rises a third as much, one breath in 2 s; head, legs, ridge and tail keep their size and place."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """At ease: the low head drifts a little to each side and nods (the medium row), out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(5, 6.0) + wave(1, 1.5, 0.3))


def gestures(mob):
    """Short one-shots from rest to rest, played by the game at random on top of what the boar does: an
    ear flicks back (+x tips the upright ear back) and out; the thin tail flicks to one side and the
    other; the snout lifts and works the air in quick small nods."""
    for side, out in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 8 * out))
    anim = mob.animation("tail_swish", 0.8, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25) + twitch(0.4, -30))
    anim = mob.animation("sniff", 1.0, "once")
    lift = Curve(lambda t: 6 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)    # up 6 degrees and down again
    curve(anim, "head", "rotation", x=lift + between(wave(2, 0.25), 0.2, 0.8, fade=0.1))


# A loop section's two ends may differ by 0.2 degree and 0.02 texel: fit tighter than the default.
SEAM = {"rotation": 0.1, "position": 0.01}


def graze(mob):
    """Foraging: snout down into the ground (the way in, settled by 0.7 s), short shoves forward and up
    (the loop section, 0.7 to 2.7 s: four shoves, every one of them), up again (the way out).
    The tail is left to tail_swish."""
    anim = mob.animation("graze", 3.3, "once")
    t = Timeline(anim, planted=LEGS, tolerance=SEAM)
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15}
    t.at(0, REST).at(0.5, ROOT_DOWN, lag=late).hold(until=0.7, lag={})
    for start in (0.75, 1.25, 1.75, 2.25):
        t.at(start + 0.15, ROOT_PUSH, ease="out").at(start + 0.45, ROOT_DOWN, ease="in_out")
    t.at(3.1, REST, lag=late)
    t.hold(until=3.3, lag={})
    t.write()


def charge(mob):
    """Head low, bristles up, tail up, a fast trot under it; the game moves the mob."""
    anim = mob.animation("charge", 0.5, "loop")
    gait.walk(mob, anim, gait.TROT, swing=26, body=gait.body_motion(pitch=1.5, heave=0.4))
    curve(anim, "head", "rotation", x=-14 + wave(3, 0.25, -0.1))
    curve(anim, "ridge", "scale", y=1.6)        # the bristles up; the winter coat's top row rises with them
    curve(anim, "tail", "rotation", x=-140 + wave(5, 0.25, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=25 + wave(4, 0.25, -0.3))


# A boar gallops on short legs: the hind feet land close together, then the front feet, then all
# four are gathered under it in the air.
GALLOP = {"hind_left": (0.0, 0.25), "hind_right": (0.12, 0.25), "fore_left": (0.45, 0.25), "fore_right": (0.57, 0.25)}
RUN, RUN_SWING = 0.24, 32   # seconds a gallop stride: a 1.7 block stride, the plan's 7.3 blocks/s (#253)


def run(mob):
    """Flight: a gallop rocking from the hind feet to the front feet, the tail straight up, the head
    level (the head-low rush with the bristles up is charge)."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(pitch=wave(2.5, RUN, 0.1), heave=0.25))
    curve(anim, "head", "rotation", x=3 + wave(-4, RUN, 0.05))
    curve(anim, "tail", "rotation", x=-140 + wave(6, RUN, -0.2), z=wave(5, RUN))
    for ear, phase in zip(EARS, (-0.2, -0.25)):
        curve(anim, ear, "rotation", x=20 + wave(8, RUN, phase))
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


def get_down(start, side, pace=1.0):
    """The stops from standing to lying on the right side (`side`: SIDE for this model), from `start`;
    pace 2 takes twice as long."""
    at = lambda s: start + s * pace
    return [(at(0.8), KNEEL, "in_out", LATE), (at(1.5), BELLY, "in_out", LATE),
            (at(2.2), side, "in", LATE | {"head": 0.12})]


def shake(start, length, strength=1.0):
    """A shake that runs from the head back to the tail and dies away, as layers."""
    fade = lambda f: lambda t: between(f, start, start + length, fade=0.1)(t) * np.clip(1 - (t - start) / length, 0, 1)
    return [(part, "rotation", {"z": fade(wave(amount * strength, 0.18, -delay / 0.18))})
            for part, amount, delay in (("head", 16, 0.0), ("ear_right", 25, 0.04), ("ear_left", 25, 0.05),
                                        ("body", 5, 0.06), ("ridge", 12, 0.1), ("tail", 25, 0.14))]


def sleep(mob):
    """One action in three parts. The way in: down on its knees, the rump after it, then over onto its
    right side, the head last. Asleep (the loop section, 2.8 to 8.8 s): the flank rises slowly, an ear
    flicks, the upper legs twitch in a dream. The way out: the head comes up and looks round, it rolls
    onto its belly, sits up on the front legs and heaves the rump up after them (the hurry stretch,
    10.4 to 13.5 s), then shakes itself from head to tail."""
    anim = mob.animation("sleep", 15.3, "once")
    up = 8.8                                                             # the way out begins
    side, head_up = lying(mob, SIDE), lying(mob, HEAD_UP)
    on_ground(mob, anim, [(0, REST, "linear", {})] + get_down(0.1, side) + [
        (up, side, "linear", {}), (up + 0.9, head_up, "in_out", {}), (up + 1.6, head_up, "linear", {}),
        (up + 2.4, BELLY, "in_out", LATE), (up + 2.8, BELLY, "linear", {}),
        (up + 3.5, SIT, "in_out", LATE), (up + 3.9, SIT, "linear", {}), (up + 4.5, REST, "in_out", LATE),
        (up + 6.5, REST, "linear", {})],
        {"front_leg_right": [(0, 0.35), (up + 2.75, up + 6.5)], "front_leg_left": [(0, 0.5), (up + 2.9, up + 6.5)],
         "hind_leg_right": [(0, 1.4), (up + 3.85, up + 6.5)], "hind_leg_left": [(0, 1.5), (up + 4.0, up + 6.5)]},
        [("body", "scale", {"x": between(wave(0.02, 3), 2.5, 9.1)}),    # two slow breaths in the loop section
         ("ear_left", "rotation", {"x": twitch(4.7, 20)}),
         ("front_leg_left", "rotation", {"x": twitch(6.9, 7) + twitch(7.25, 5)}),
         ("hind_leg_left", "rotation", {"x": twitch(7.05, -6)}),
         ("tail", "rotation", {"z": twitch(4.9, 15)})] + shake(up + 5.0, 1.3))


def wallow(mob):
    """Rolling in the mud: down onto its side, over towards the back (the way in), rubbing shoulder and
    neck with kicking legs (the loop section, 3.0 to 5.4 s: three rocks), back onto the side and up (the
    hurry stretch, 5.55 to 7.65 s) with a short shake."""
    anim = mob.animation("wallow", 8.65, "once")
    side, rub = lying(mob, SIDE), lying(mob, RUB)
    on_ground(mob, anim, [(0, REST, "linear", {})] + get_down(0.1, side, 0.9) + [
        (2.8, rub, "in_out", {}), (5.55, rub, "linear", {}), (6.05, side, "in_out", {}),
        (6.55, BELLY, "in_out", LATE), (7.05, SIT, "in_out", LATE), (7.55, REST, "in_out", LATE), (8.65, REST, "linear", {})],
        {"front_leg_right": [(0, 0.35), (6.55, 8.65)], "front_leg_left": [(0, 0.5), (6.65, 8.65)],
         "hind_leg_right": [(0, 1.3), (7.0, 8.65)], "hind_leg_left": [(0, 1.4), (7.1, 8.65)]},
        [("body", "rotation", {"z": between(wave(12, 0.8), 2.7, 5.65), "y": between(wave(5, 0.8, 0.25), 2.7, 5.65)}),
         ("head", "rotation", {"x": between(wave(6, 0.8, 0.2), 2.7, 5.65)})]
        + [(leg, "rotation", {"x": between(wave(18, 0.4, phase), 2.8, 5.55)})
           for leg, phase in zip(LEGS, (0.0, 0.3, 0.55, 0.8))] + shake(7.65, 0.9, 0.8))
