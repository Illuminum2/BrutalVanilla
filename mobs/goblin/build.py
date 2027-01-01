"""The goblin (the main model).

Size: card 0.6 x 1.1 x 0.5 blocks -> about 10 wide, 18 high, 8 long texels.

Part list (texels, w x h x l):
  leg_right/left    2x7x2 each (6 below the hip, 1 into the body), thin, at the root (the body leans, the legs stand)
  body              torso 6x6x4, belly 4x3x1 on its front, loincloth plane 4x3 hanging in front
    head            skull 8x7x6, nose 2x2x1
      ear_right/left  planes 7x4, cut to a point (texture), from the skull's sides, swept back and up
    arm_right/left  3x9x2 each (3 wide so the club shaft sits centred), hanging to the knees
      club          (in arm_right) shaft 1x1x5 through the hand, end 3x3x5, both centred on the hand
  10 boxes.

Proportion sheet (against the zombie: head 8, body 12, legs 12, arms 12 = 32 high):
  legs 6 = 0.33 of the height (zombie 0.38): short and bent-looking
  torso 6 = 0.33 (zombie 0.38); head 7 = 0.39 (zombie 0.25): the head is big
  arms 9 = 1.5 x the torso (zombie 1.0): hands at the knees
  head 8 wide against the torso's 6 (zombie 8 against 8)
  the body leans 20 degrees forward about the hips; head and arms turn back against it

Signature features: the big head with large swept-back ears, the forward
hunch, the long arms and the club.

Face (front of the skull, 8 wide x 7 high, top row first; B brow, E eye, N nose, M mouth):
  . . . . . . . .   row 0
  . B B . . B B .   row 1   heavy brow over the eyes (texture)
  . E E . . E E .   row 2   eyes 2 wide, columns 1-2 and 5-6, 2 apart
  . . . N N . . .   row 3   nose box 2x2x1, rows 3-4, centred
  . . . N N . . .   row 4
  . M M M M M M .   row 5   wide mouth 6 wide (texture)
  . . . . . . . .   row 6
"""

import numpy as np

from brutalvanilla import gait, geometry
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

DUTY, SWING, RUN_S = 0.3, 48, 0.34   # run: duty, swing and seconds a stride, near the plan's 5.8 blocks/s (#253)
LEAN = 20   # the hunch: degrees the body tips forward about the hips
RUN = {"left": (0.0, DUTY), "right": (0.5, DUTY)}   # a run: each foot down DUTY of the cycle, a short flight

# Poses (offsets from rest). +x tips a part's top backwards, so on a hanging arm it swings the hand forward.
WINDUP = Pose(body=rot(8), head=rot(-6), arm_right=rot(145, 0, -30), arm_left=rot(25, 0, -10),
              ear_right=rot(0, -30, 10), ear_left=rot(0, 15, -10))   # the right ear out of the club's way
STRIKE = Pose(body=rot(-14), head=rot(8), arm_right=rot(45, 0, 5), arm_left=rot(-25, 0, -8),
              ear_right=rot(0, 0, -8), ear_left=rot(0, 0, 8))
LIFT = Pose(body=rot(3), arm_right=rot(50, 0, 40), club=rot(-40))   # the arm swings out sideways first, clear of the big head
POSES = {"lift": LIFT, "windup": WINDUP, "strike": STRIKE}

# Poses of the grounded animations (eating, sleeping): `hips` is not a part but the whole goblin, see grounded().
BEND = Pose(body=rot(-33), head=rot(20), arm_right=rot(28), arm_left=rot(28), club=rot(-20), loincloth=rot(30))
EAT = Pose(body=rot(-15), head=rot(-12) + pos(0, -0.5, -1), arm_right=rot(75, 20, 0) + pos(0, -1.1, 0),
           arm_left=rot(75, -20, 0) + pos(0, -1.1, 0), loincloth=rot(14))   # the head craned out over the hands
OVER = Pose(body=rot(-8), head=rot(0), arm_right=rot(45, 12, -12), arm_left=rot(45, -12, 12), loincloth=rot(7))   # hands clear of the club
SIT = Pose(body=rot(14) + pos(0, -0.75, 0), head=rot(-14), arm_right=rot(54, 4), arm_left=rot(54, -4),
           leg_right=rot(90, -8), leg_left=rot(90, 8), loincloth=rot(85))
# `hips` is where sitting down and tipping over on the spot ends (grounded() rolls it there without a slide).
CURLED = Pose(hips=rot(0, -50, 90) + pos(-5.16, 0, 4.98), body=rot(-18), head=rot(-25) + pos(1, 0, 0),
              arm_left=rot(80) + pos(3, -2, -2.1), arm_right=rot(58, 20) + pos(0, -1.2, -0.5),
              leg_left=rot(52) + pos(0, -1, 0), leg_right=rot(58, 0, -8) + pos(0, -1, 0), loincloth=rot(70),
              ear_left=rot(0, 33, 15) + pos(0.25, 0, 0))
# Standing after sleep: the stretch and the ear scratch, the upper body as it was in the seated poses of the old wake_up.
STRETCH = Pose(body=rot(28), head=rot(8), arm_right=rot(-15, 0, 130) + pos(1.3, -2, 0),
               arm_left=rot(-15, 0, -130) + pos(-1.3, -2, 0), ear_right=rot(0, -25, 0), ear_left=rot(0, 25, 0))
BRANDISH = WINDUP | Pose(body=rot(-4), head=rot(2), arm_left=rot(20, 0, -35), ear_right=rot(0, -25, 0), ear_left=rot(0, 25, 0))
# Halfway over: the knees and the arm it will lie on are drawn in, so that it rolls over its side, not over them.
TIPPING = SIT.blend(CURLED, 0.5) | Pose(body=rot(2), arm_left=rot(95) + pos(1.4, -2, -2.1),
                                        arm_right=rot(66, 20) + pos(0, -1, 0), leg_left=rot(92, -5), leg_right=rot(84))
SCRATCH = Pose(body=rot(14), head=rot(-14, -10, 16), arm_left=rot(-5, 0, -160) + pos(-2.4, -2.8, -0.7), ear_left=rot(0, 12))
# On the way up into them and down again the arms swing forward, as they came from the knees when it sat, so that the
# shoulders do not open.
REACH = Pose(body=rot(14), arm_right=rot(54, 4), arm_left=rot(54, -4))
_HALFWAY = REACH.blend(SCRATCH, 0.5)
RAISING = _HALFWAY | Pose(arm_left=_HALFWAY.parts["arm_left"] + pos(0.4, 0, 0))   # held in at the shoulder halfway up
POSES.update(stretch=STRETCH, scratch=SCRATCH, reach=REACH)


COATS = (None, "black")   # the card's [coats]: the main skin and the black one, textures of the same model


def build():
    mob = Model("goblin")

    leg = Part("leg_right")
    leg_box = leg.add(Box("leg_right", (2, 7, 2))).at((1, 0, -1))
    leg.pivot = (2, 6, 0)   # the hip, 1 texel below the box top: the leg reaches 1 into the body
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 0), rotation=(-LEAN, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 4))).at((-3, 6, -2))
    body.add(Box("belly", (4, 3, 1))).attach(torso, "front", align=["bottom"])
    loincloth = body.add(Part("loincloth"))
    cloth = loincloth.add(Box("loincloth", (4, 3, 0))).attach(torso, "front", align=["bottom"], offset={"bottom": 2},
                                                              inset=-1)
    loincloth.pivot = cloth.point("top")

    head = body.add(Part("head", rotation=(LEAN - 5, 0, 0)))
    skull = head.add(Box("skull", (8, 7, 6))).attach(torso, "top", align=["front"], inset=1, offset={"front": 2})
    head.pivot = skull.point("bottom")
    head.add(Box("nose", (2, 2, 1))).attach(skull, "front", align=["top"], offset={"bottom": 3})
    ear = Part("ear_right", rotation=(0, -55, 15))
    ear_plane = ear.add(Box("ear_right", (7, 4, 0))).attach(skull, "right", align=["top"], offset={"bottom": 1})
    ear.pivot = ear_plane.point("left")
    head.add(ear)
    head.add(mirror(ear))

    arm = Part("arm_right", rotation=(LEAN + 5, 0, 0))
    arm_box = arm.add(Box("arm_right", (3, 9, 2))).attach(torso, "right", align=["top"], offset={"bottom": 1})
    arm.pivot = arm_box.point("top", "left")   # the shoulder, at the torso
    left_arm = mirror(arm)
    club = arm.add(Part("club", rotation=(20, 0, 0)))
    shaft = club.add(Box("club_shaft", (1, 1, 5))).attach(arm_box, "bottom", align=["back"], inset=2,
                                                         offset={"front": 1})
    club.pivot = arm_box.point("bottom", "left")
    club.add(Box("club_end", (3, 3, 5))).attach(shaft, "front", inset=1)
    body.add(arm)
    body.add(left_arm)

    for animate in (walk, run, stalk, breathe, sway, ear_flick, attack, eat_held, sleep, warn):
        animate(mob)

    for coat in COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob


def strides(mob, name, table, swing, length, lean=0):
    """A gait on the two legs; arms swing opposite the legs and late.
    `lean`: degrees the body leans further forward, which swings the loincloth back by as much."""
    anim = mob.animation(name, length, "loop")
    result = gait.walk(mob, anim, table, swing=swing)
    gait.follow(anim, "arm_right", "leg_left", lag=0.04 * length, scale=(0.8, 0, 0), source_axis="x")
    gait.follow(anim, "arm_left", "leg_right", lag=0.04 * length, scale=(0.8, 0, 0), source_axis="x")
    curve(anim, "loincloth", "rotation", x=lean + swing * 0.55 + wave(swing * 0.25, length / 2, 0.32))   # only forward, furthest out as each knee comes forward
    return anim, result


def walk(mob):
    """Crouched biped walk (behaviour.md, Gait); the body sways to the standing leg, head and ears follow its bob."""
    length = 1.0
    anim, _ = strides(mob, "walk", gait.BIPED_WALK, swing=25, length=length)
    gait.follow(anim, "head", "body", lag=0.06 * length, scale=(-4, 0, 0), source_channel="position", source_axis="y")
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        gait.follow(anim, ear, "body", lag=0.12 * length, scale=(0, 0, 10 * sign), source_channel="position",
                    source_axis="y")
    curve(anim, "body", "rotation", z=wave(3, 1.0, 0.1), y=wave(4, 1.0, 0.05))


def run(mob):
    """Charge or flee: wider steps, a deeper lean, the body swinging harder under a head held level, the ears laid back."""
    anim, _ = strides(mob, "run", RUN, swing=SWING, length=RUN_S, lean=12)
    pitch, twist = wave(2, RUN_S / 2, 0.1), wave(6, RUN_S, 0.05)
    curve(anim, "body", "rotation", x=-12 + pitch, y=twist)
    # The body bobs with every step, six a second: the head takes that out and looks ahead.
    curve(anim, "head", "rotation", x=8 + wave(-2, RUN_S / 2, 0.1), y=wave(-5, RUN_S, 0.05))
    keys = sorted((t, v[1]) for (part, channel, t), (v, _) in anim.keys.items() if (part, channel) == ("body", "position"))
    times, heights = zip(*keys)
    curve(anim, "head", "position", y=lambda t: 0.8 * (np.mean(heights) - np.interp(np.mod(t, RUN_S), times, heights)))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", y=sign * -10 + wave(3, RUN_S, -0.1))


def breathe(mob):
    """Breathing while it stands: the torso widens and narrows, one breath in 1.75 s, and deepens by half as much (a
    biped's chest). Head and arms keep their size and place; the loincloth swells with the body, so that the belly
    stays behind it (own_scale's inverse scale and position, written out here to leave the loincloth out)."""
    anim = mob.animation("breathe", 3.5, "loop")
    width, depth = 1.0125 + wave(0.0125, 1.75), 1.00625 + wave(0.00625, 1.75)
    curve(anim, "body", "scale", x=width, z=depth)
    body = mob.part("body")
    for child in (c for c in body.children if isinstance(c, Part) and c.name != "loincloth"):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", x=lambda t: 1 / width(t), z=lambda t: 1 / depth(t))
        curve(anim, child.name, "position", x=lambda t, d=arm[0]: (1 / width(t) - 1) * d,
              z=lambda t, d=arm[2]: (1 / depth(t) - 1) * d)


def sway(mob):
    """Standing at ease: the big head drifts a little to each side and nods, small as a biped's. Looking round is the
    game's."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 1.5, 0.3))


def ear_flick(mob):
    """A gesture: one big ear flicks back and returns (the old idle's ear twitch), one clip per side."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", y=twitch(0.05, 20 * sign))


def attack(mob):
    """Overhead club swing: wind up leaning back, chop down leaning in, recover."""
    anim = mob.animation("attack", 1.1, "once")
    t = Timeline(anim)
    late = {"ear_right": 0.06, "ear_left": 0.06, "loincloth": 0.08}
    t.at(0, REST).at(0.15, LIFT, ease="in")
    t.at(0.32, WINDUP, ease="out", lag=late)
    t.at(0.47, STRIKE, ease="in", lag=late)
    t.hold(until=0.62)
    t.at(1.0, REST, ease="out", lag=late)
    t.write()


# Lying down and putting the club aside. The legs hang from the root, not from the body, and the club from
# the hand, so grounded() works out what poses cannot say.
HIPS = np.array((0.0, 6.0, 0.0))
LEGS = ("leg_right", "leg_left")
HOLDING = ("body", "arm_right", "club")                      # a far lever: keyed finer, so that the club lies still
RESTING = ("body", "head", "arm_right", "arm_left") + LEGS   # what the goblin stands, sits or lies on


def corners(part):
    """The corners of a part's own boxes at rest, as rows (x, y, z, 1)."""
    return np.array([(x, y, z, 1.0) for b in part.children if isinstance(b, Box)
                     for x in (b.from_[0], b.to[0]) for y in (b.from_[1], b.to[1]) for z in (b.from_[2], b.to[2])])


def offsets_for(part, parent, target):
    """The rotation and position offset that put a part where the matrix `target` says."""
    m = np.linalg.inv(parent) @ target
    pivot = np.append(np.array(part.pivot, dtype=float), 1)
    return gait.euler(m) - np.array(part.rotation), (m @ pivot - pivot)[:3]


def lying_club(mob):
    """Where the club lies once put down: flat on the ground under the hand of BEND."""
    club = mob.part("club")
    m = gait.world(club, {p: (np.array(v.rotation), np.array(v.position)) for p, v in BEND.parts.items()})
    m[1, 3] -= (corners(club) @ m.T)[:, 1].min()
    return m


def grounded(mob, t, planted=(), club=None, loop=None):
    """Key a timeline for a goblin that sits and lies. Its pose part `hips` turns the whole goblin about the hips
    (roll, then yaw), body and legs together. The goblin always rests on the ground, with its lowest point at y 0;
    in each span of `planted` (start, end) its feet keep their spot and the hips move; off its feet the edge its body
    rests on does, until it lies fully over on its side, where the pose says where it lies. Between the times `club`
    the club lies on the ground, whatever the arm does, and the hand takes it up where it left it. `loop`: the loop
    section's two ends, keyed exactly so that its seam closes."""
    anim, n = t.animation, int(round(t.animation.length * 60))
    ts = np.linspace(0, anim.length, n + 1)
    names = {p for _, pose, _, _ in t.stops for p in pose.parts} | {p for p, _ in t.extra} | {"hips", "body", *LEGS}
    names |= {"club"} if club else set()
    told = {p: [t.function(p, c)[0](ts) for c in ("rotation", "position")] for p in names}
    out = {p: np.zeros((n + 1, 6)) for p in names - {"hips"}}
    boxes = {p: corners(mob.part(p)) for p in RESTING}
    foot = {p: np.array([(x, 0, z, 1.0) for x in mob.part(p).pivot[:1] for z in (-1, 1)]) for p in LEGS}
    lies = lying_club(mob) if club else None

    def at(i):
        """Every part's offsets at sample i, before the goblin is put on the ground."""
        now = {p: [told[p][0][i], told[p][1][i]] for p in out}
        roll, yaw = told["hips"][0][i][2], told["hips"][0][i][1]
        whole = (geometry.translation(HIPS + told["hips"][1][i]) @ geometry.rotation(0, yaw, 0)
                 @ geometry.rotation(0, 0, roll) @ geometry.translation(-HIPS))
        for p in ("body", *LEGS):
            now[p] = list(offsets_for(mob.part(p), np.eye(4), whole @ gait.local(mob.part(p), now[p])))
        return now

    def foot_z(i):
        """How far the edges the feet stand on are from their place at rest."""
        now, slip = at(i), []
        for p in LEGS:
            m = gait.world(mob.part(p), now)
            edge = foot[p][int(now[p][0][0] > 0)]          # tipped back it stands on the heel, forward on the toes
            slip.append((m @ edge - edge)[2])
        return np.mean(slip)

    over = np.zeros((n + 1, 3))                            # how far the goblin is moved over the ground
    spans = [[int(np.searchsorted(ts, x)) for x in span] for span in planted]
    standing = np.zeros(n + 1, dtype=bool)
    for first, last in spans:
        standing[first:last + 1] = True
        over[first:last + 1, 2] = [-foot_z(i) for i in range(first, last + 1)]
    lying = np.abs(told["hips"][0][:, 2]) > 89.99
    for (first, last), step in ((span, step) for span in spans for step in (1, -1)):
        steps, i = [], last + 1 if step == 1 else first - 1
        while 0 <= i <= n and not standing[i]:
            steps.append(i)
            if lying[i]:
                break
            i += step
        for i in steps:                                    # off its feet it rolls on the spot its body rests on
            was, is_ = (boxes["body"] @ gait.world(mob.part("body"), at(j)).T for j in (i - step, i))
            over[i] = over[i - step] - (is_ - was)[was[:, 1] < was[:, 1].min() + 0.2].mean(axis=0)[:3] * (1, 0, 1)
        if steps:
            share = np.abs(told["hips"][0][steps, 2] / 90)[:, None]          # ends exactly where the pose says
            over[steps] -= over[steps[-1]] * share
    for i in range(n + 1):
        now = at(i)
        shift = over[i] - (0, min((boxes[p] @ gait.world(mob.part(p), now).T)[:, 1].min() for p in RESTING), 0)
        for p in ("body", *LEGS):
            now[p][1] = now[p][1] + shift
        if club:
            part = mob.part("club")
            r, q = offsets_for(part, gait.world(part.parent, now), lies)
            r = (r - now["club"][0] + 180) % 360 - 180 + now["club"][0]
            down = np.clip(min((ts[i] - club[0]) / 0.15 + 1, (club[1] - ts[i]) / 0.15 + 1), 0, 1)
            now["club"] = [now["club"][0] + (r - now["club"][0]) * down, now["club"][1] + (q - now["club"][1]) * down]
        for p in out:
            out[p][i] = np.concatenate(now[p])
    for p, v in out.items():
        order = v[::-1] if abs(told["hips"][0][-1][2]) < abs(told["hips"][0][0][2]) else v   # unwind from the standing end
        order[:, :3] = np.unwrap(order[:, :3], period=360, axis=0)
        for k, channel in ((0, "rotation"), (3, "position")):
            if np.abs(v[:, k:k + 3]).max() > 1e-3:
                tolerance = {"rotation": 0.4, "position": 0.04}[channel] * (0.4 if club and p in HOLDING else 1)
                for at_time, value in gait.fit_keys(ts, v[:, k:k + 3], [0, *(x / anim.length for x in loop or ())],
                                                    tolerance):
                    anim.key(p, channel, round(float(at_time), 4), [round(float(x), 3) for x in value])


LATE = {"ear_right": 0.12, "ear_left": 0.12, "loincloth": 0.1}


EAT_LOOP = (1.5, 4.5)   # both bouts and the look up between, from the eating pose to leaving it (the card's [play])


def eat_held(mob):
    """Lays the club down, hunches over the food in both hands and gnaws at it, takes the club up again."""
    t = Timeline(mob.animation("eat_held", 6.0, "once"))
    t.at(0, REST).at(0.6, BEND, lag=LATE).hold(until=0.8).at(1.15, OVER, ease="in").at(1.5, EAT, ease="out").hold(until=4.5)
    t.at(4.8, OVER, ease="in").at(5.15, BEND, ease="out").hold(until=5.3).at(5.85, REST, lag=LATE)
    gnaw = between(wave(5, 0.35), 1.6, 2.7) + between(wave(5, 0.35), 3.1, 4.4)     # two bouts, a look up between
    t.add("head", "rotation", x=gnaw + between(wave(8, 0.8), 2.7, 3.1), y=between(wave(7, 0.7), 1.5, 2.7))
    for arm in ("arm_right", "arm_left"):
        t.add(arm, "rotation", x=gnaw * -0.4)
    grounded(mob, t, club=(0.7, 5.2), loop=EAT_LOOP)


SLEEP_LOOP = (3.75, 9.75)   # two slow breaths, asleep (the card's [play])
HURRY = (10.4, 14.2)        # the getting up alone, from lying curled to standing with the club (the card's [play])


def sleep(mob):
    """Lays the club down, drops onto its backside, tips over to the left and curls up (the way in); asleep, slow
    breathing and an ear twitch (the loop section); then it sits up, leans over its feet and gets up taking the club
    along (the hurry stretch), stretches both arms and scratches its left ear standing."""
    t = Timeline(mob.animation("sleep", 19.0, "once"))
    t.at(0, REST).at(0.7, BEND, lag=LATE).hold(until=0.9).at(1.7, SIT, ease="in").hold(until=2.1, lag={})
    t.at(2.8, TIPPING, ease="in").at(3.6, CURLED, ease="out").hold(until=HURRY[0])
    t.at(11.2, TIPPING, ease="in").at(12.0, SIT, ease="out").hold(until=12.2)
    t.at(13.2, BEND, ease="in_out").hold(until=13.4).at(14.05, REST, lag=LATE).hold(until=14.4, lag={})
    t.at(14.75, REACH).at(15.2, STRETCH, ease="out", lag=LATE).hold(until=16.1)
    t.at(16.55, REACH, lag=LATE).at(16.875, RAISING, ease="in").at(17.2, SCRATCH, ease="out").hold(until=18.3)
    t.at(18.425, RAISING, ease="in").at(18.55, REACH, ease="out").at(18.85, REST, lag=LATE)
    t.add("body", "rotation", x=between(wave(1.5, 3), 3.6, 10.0))                  # a breath in 3 s
    for part, amount, late in (("head", -1.5, 0.08), ("arm_right", -2.5, 0.05)):
        t.add(part, "rotation", x=between(wave(amount, 3, -late), 3.6, 10.0))
    t.add("ear_right", "rotation", y=twitch(7.85, -18))
    t.add("arm_right", "rotation", z=between(wave(3, 0.25), 15.3, 16.1))          # trembles in the stretch
    t.add("arm_left", "rotation", z=between(wave(-3, 0.25), 15.3, 16.1) + between(wave(7, 0.2), 17.2, 18.2))
    t.add("ear_left", "rotation", y=between(wave(10, 0.2, -0.2), 17.2, 18.2))
    grounded(mob, t, planted=((0, 1.7), (12.0, 19.0)), club=(0.8, 13.3), loop=SLEEP_LOOP)


WARN_LOOP = (0.85, 3.1)   # five hops, from just past the top of the first (the shake faded in) to the same point of the sixth


def warn(mob):
    """Before a pack charges: the club raised and shaken overhead, ears back, hops on the spot."""
    t = Timeline(mob.animation("warn", 3.95, "once"), tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.2, LIFT, ease="in").at(0.5, BRANDISH, ease="out", lag=LATE)
    for until in (*WARN_LOOP, 3.35):          # keys at the loop section's ends, so that its seam closes
        t.hold(until=until, lag={})
    t.at(3.6, LIFT, ease="in").at(3.85, REST, ease="out")
    hops = tuple(round(0.65 + 0.45 * i, 2) for i in range(6))   # one every 0.45 s, the shake's period
    air = 0.32      # seconds in the air: a parabola 2 texels high

    def hop(x):
        return sum(np.clip(8 * (x - h) * (h + air - x) / air ** 2, 0, None) for h in hops)

    def dip(x):         # into the knees before each hop and after the last
        ground = zip((hops[0] - 0.15, *(h + air for h in hops)), (*hops, hops[-1] + air + 0.2))
        return sum(-0.7 * np.sin(np.pi * np.clip((x - a) / (b - a), 0, 1)) for a, b in ground)

    for part in LEGS:
        t.add(part, "position", y=hop)
    t.add("body", "position", y=lambda x: hop(x) + dip(x))
    t.add("arm_right", "rotation", x=between(wave(14, 0.45, 0.1), 0.6, 3.35))
    t.add("arm_left", "rotation", z=between(wave(-10, 0.45), 0.6, 3.35))
    t.add("ear_right", "rotation", z=lambda x: 5 * hop(x - 0.08))
    t.add("ear_left", "rotation", z=lambda x: -5 * hop(x - 0.08))
    t.add("loincloth", "rotation", x=lambda x: 12 * hop(x - 0.06))
    t.write()


SKULK = {"left": (0.0, 0.7), "right": (0.5, 0.7)}   # short slow steps with a long stand on both feet between them


def stalk(mob):
    """Skulking alone: leaning low, the face up, short placed steps with a pause on both feet after each."""
    length = 1.6
    anim = mob.animation("stalk", length, "loop")
    gait.walk(mob, anim, SKULK, swing=22)
    curve(anim, "body", "rotation", x=-15 + wave(1.5, length / 2), z=wave(2, length, 0.1))
    curve(anim, "head", "rotation", x=13 + wave(-1.5, length / 2, -0.1), y=wave(9, length, 0.3))
    curve(anim, "arm_right", "rotation", x=17 + wave(7, length, 0.2))
    curve(anim, "arm_left", "rotation", x=17 + wave(-7, length, 0.2))
    curve(anim, "ear_right", "rotation", y=-12 + wave(3, length / 2, -0.2))
    curve(anim, "ear_left", "rotation", y=12 + wave(-3, length / 2, -0.2))
    curve(anim, "loincloth", "rotation", x=26 + wave(4, length / 2, 0.3))
