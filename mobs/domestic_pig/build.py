"""The domestic pig (the main model: the sow, pink).

A rework of the vanilla pig: its low box barrel, short legs, square head and flat snout disc, with a
model of our own. Slimmer and shorter in the head than our wild boar, without its bristle ridge.

Size: card 1.3 x 0.9 x 0.6 blocks -> about 21 long, 14 high, 10 wide texels (without ears and
tail). Real: a farm sow about 1.2 to 1.5 m head and body, 0.8 to 0.9 m at the shoulder; the wild
boar mob is 1.55 x 0.94 blocks.

Part list (texels, w x h x l):
  body              torso 10x9x14, one even barrel as vanilla's (the saddle sits on its flat top)
    head            skull 8x7x5, running on 4 deep into the torso as the neck, snout 4x3x2 (the flat disc, low on the face)
      ear_right/left  2x3x1 upright at the back of the skull, tipped forward (Large White)
    front_leg_right/left  3x6x4 each, one texel in from the torso's sides
    hind_leg_right/left   3x6x4 each, the same
    tail            2x3x3 out from the rump; the curl is painted on it
  11 boxes (the wild boar has 14).

Proportion sheet (against the body length 14):
  head 7 long out of the torso (skull 5 + snout 2) = 0.5, as vanilla's pig 8/16; boar 0.47
  head 7 high against the torso's 9 = 0.78; 8 wide against 10 = 0.8 (boar: 0.88, 0.8)
  leg 6 high = 0.43 of the body length (vanilla pig 6/16 = 0.38, boar 6/17 = 0.35)
  torso y 5..14, level from shoulder to rump; skull y 6..13, a texel under the back
  legs 3 wide (boar: front 3, hind 2): a heavier, even-legged farm animal

Signature features: the long even barrel on short legs, the flat snout disc, the upright ears
tipped forward over the eyes, the curled tail.

Face (front of the skull, 8 wide x 7 high, rows y 6..12, top row first; E eye, S snout):
  . . . . . . . .   y 12
  . E . . . . E .   y 11    eyes at x -3 and +2 (columns 1 and 6), one texel in from the sides
  . . . . . . . .   y 10    the brow between eyes and snout
  . . S S S S . .   y 9     snout disc 4 wide (x -2..2), rows y 7..9, 2 long, 1 above the skull's bottom
  . . S S S S . .   y 8
  . . S S S S . .   y 7
  . . . . . . . .   y 6     the jowl under the snout
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body per form (texels, w x h x l). pivot: the body's; torso_z: the torso's front; head: the head's
# pivot; aside: how far the legs stand in from the torso's sides; neck: the head's box inside the torso
# (it slides out to root); drop: how far the neck comes down for the disc to reach the ground.
SOW = dict(pivot=(0, 10, 0), torso=(10, 9, 14), torso_z=-7, head=(0, 9, -6), skull=(8, 7, 5), snout=(4, 3, 2),
           leg=(3, 6, 4), aside=1, neck=(8, 7, 4), drop=1.0, ear=(2, 3, 1), tail=(2, 3, 3), tusks=False)
# The boar: a texel deeper in the barrel, and short tusks that grow out of the lower lip.
BOAR = {**SOW, **dict(torso=(10, 10, 14), tusks=True)}
TUSK_OUT = 18      # degrees the tusks lean out
# The piglet of a few weeks: 12 long, 8 high, 6 wide against the sow's 21, 14, 10; a big head for
# its body (skull 6x5x4 on a torso 6x5x7), short legs 2x3x2 flush with its sides, small ears.
PIGLET = dict(pivot=(0, 5, 0), torso=(6, 5, 7), torso_z=-3, head=(0, 5, -2), skull=(6, 5, 4), snout=(4, 2, 1),
              leg=(2, 3, 2), aside=0, neck=(4, 3, 2), drop=-0.3, ear=(2, 2, 1), tail=(2, 2, 2), tusks=False)
BODY = {None: SOW, "male": BOAR, "young": PIGLET}
EAR_TIP = -20      # ears tipped forward (-x tips the top forwards)
EAR_OUT = 10       # and a little out to the side


def build(form=None):
    """The main model (the sow), or a form: "male" (the boar: deeper, with short tusks) or
    "young" (the piglet: small, a big head on a short body and short legs)."""
    mob = Model("domestic_pig")
    size = BODY[form]
    torso_size, leg_size = size["torso"], size["leg"]

    body = mob.add(Part("body", pivot=size["pivot"]))
    torso = body.add(Box("torso", torso_size)).at((-torso_size[0] // 2, leg_size[1] - 1, size["torso_z"]))   # the legs reach a texel into it

    # The head hangs from the neck, low inside the torso's front, so it can dip to root.
    head = body.add(Part("head", pivot=size["head"]))
    skull = head.add(Box("skull", size["skull"])).attach(torso, "front", align=["bottom"], offset={"top": 1})
    snout = head.add(Box("snout", size["snout"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    # The neck: the head's own outline runs on into the torso, hidden there at rest; it slides out to root.
    # (The piglet's stays below its back, which its head stands a texel above.)
    head.add(Box("neck", size["neck"])).attach(skull, "back", align=["bottom"])
    if size["tusks"]:   # a small part of their own, so the head keeps its boxes
        tusks = head.add(Part("tusks", pivot=snout.point("top")))
        for side in ("right", "left"):
            tusk = tusks.add(Part(f"tusk_{side}", rotation=(0, 0, -TUSK_OUT if side == "right" else TUSK_OUT)))
            box = tusk.add(Box(f"tusk_{side}", (1, 2, 1))).attach(snout, side, align=["bottom", "front"], offset={"back": 1})
            tusk.pivot = box.point("bottom", "left" if side == "right" else "right", "front")

    ear = head.add(Part("ear_right", rotation=(EAR_TIP, 0, EAR_OUT)))
    width, height, thick = size["ear"]    # a texel more stands in the skull, so the tipped ear leaves no gap
    box = ear.add(Box("ear_right", (width, height + 1, thick))).attach(skull, "top", align=["right", "back"], inset=1,
                                                                       offset={"front": 1})
    x, y, z = box.point("bottom", "front")
    ear.pivot = (x, y + 1, z)
    head.add(mirror(ear))

    for name, end in (("front_leg", "front"), ("hind_leg", "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}
        box = leg.add(Box(f"{name}_right", leg_size)).attach(torso, "bottom", align=["right", end], inset=1,
                                                             offset={**inward, "left": size["aside"]})
        if leg_size[0] % 2:
            # A 3-wide leg has no whole-texel middle: its pivot sits half a texel towards the
            # mob's middle, the same on both sides through the mirror.
            top = box.point("top", "left")
            leg.pivot = (top[0] + leg_size[0] // 2, top[1], top[2])
        else:
            leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))     # its front texel stands in the rump, so it swings without coming off
    _, height, long = size["tail"]
    tail.add(Box("tail", size["tail"])).at((-1, torso.to[1] - 1 - height, torso.to[2] - 1))
    tail.pivot = (0, torso.to[1] - 1, torso.to[2])

    for animate in (walk, trot, run, breathe, sway, gestures, graze, sleep):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# ---- Animations (behaviour.md). Poses are offsets from rest; on the head, which reaches forward from
# its pivot, -x tips the snout down.

EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
SOLID = ("body", "head") + LEGS

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
PIG_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The trot: diagonal pairs, each foot down 45 %, the left hind foot first as in every gait.
PIG_TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
# The panic gallop, short-legged like the wild boar's: hind feet close together, then the fore feet.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.12, 0.3), "fore_left": (0.45, 0.3), "fore_right": (0.57, 0.3)}


def make_poses(hip, pivot, k=1.0, belly=5, thick=4, out=1.5, drop=SOW["drop"]):
    """The poses for one body. hip: the hind legs' pivot (y, z), about which lying down and rooting
    turn the body; pivot: the body's (y, z); k: the legs' length against the sow's 6, which scales how
    far the body drops; belly: the belly's height, which lying down brings to the ground; thick: the legs'
    depth; out: how far the hind legs move outwards to show beside the flanks; drop: how far the neck comes
    down to root."""
    def pitch(angle):
        """The body pitched `angle` with the hind hips kept in place."""
        a = math.radians(angle)
        y, z = hip[0] - pivot[0], hip[1] - pivot[1]
        return rot(angle) + pos(0, y - (y * math.cos(a) - z * math.sin(a)), z - (z * math.cos(a) + y * math.sin(a)))

    root_down = Pose(body=pitch(-6), head=rot(-33) + pos(0, -drop, -2.5 * k),   # the neck slides out of the
                     ear_right=rot(8), ear_left=rot(8))                                 # chest: the disc on the ground
    # Lying: the belly on the ground, the forelegs folded back inside it, the hind legs forward along the
    # flanks with their outer half texel showing.
    tuck = thick / 2 - 1      # lifts a leg turned level so that it lies on the ground
    lying = Pose(body=pos(0, -belly, 0), head=rot(-2),
                 front_leg_right=rot(-90) + pos(-0.5, tuck + 0.5, 0), front_leg_left=rot(-90) + pos(0.5, tuck + 0.5, 0),
                 hind_leg_right=rot(90) + pos(out, tuck, 0), hind_leg_left=rot(90) + pos(-out, tuck, 0))
    return {
        "root_down": root_down,
        "root_push": root_down | Pose(head=rot(-28) + pos(0, -drop, -3.2 * k), body=pitch(-5)),    # a shove forward and up
        "kneel": Pose(body=pitch(-15), head=rot(8) + pos(0, 0.5 * k, 0), tail=rot(-15),
                      front_leg_right=rot(-75), front_leg_left=rot(-75)),
        "belly": lying,
        "asleep": lying | Pose(head=pos(0, -1, 0), ear_right=rot(12), ear_left=rot(12)),     # the chin on the ground
        "sit": Pose(body=pitch(17) + pos(0, -3 * k, 0), head=rot(-10),                       # front up first, like a dog
                    hind_leg_right=rot(75) + pos(0, -k, 0), hind_leg_left=rot(75) + pos(0, -k, 0)),
    }


def poses(mob):
    """The poses for this model, from its own measures."""
    hip, pivot = mob.part("hind_leg_left").pivot, mob.part("body").pivot
    leg = next(b for b in mob.part("hind_leg_left").boxes())
    torso = next(b for b in mob.part("body").children if isinstance(b, Box))
    size = SOW if leg.size[1] == SOW["leg"][1] else PIGLET
    return make_poses((hip[1], hip[2]), (pivot[1], pivot[2]), leg.size[1] / 6, torso.from_[1], leg.size[2],
                      size["aside"] + 0.5, size["drop"])


POSES = make_poses((6, 5), (10, 0))     # the sow's, for preview --pose


# A loop section's two ends may differ by 0.2 degree and 0.02 texel: fit tighter than the default.
SEAM = {"rotation": 0.1, "position": 0.01}


def walk(mob):
    """Short-stepped lateral walk; one nod, one ear beat and one swing of the tail a cycle."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, PIG_WALK, swing=18, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.2, 1.0, -0.1), y=wave(2, 1.0, -0.05))
    curve(anim, "tail", "rotation", y=wave(8, 1.0, -0.2))
    for ear, phase in zip(EARS, (-0.3, -0.35)):
        curve(anim, ear, "rotation", x=wave(6, 1.0, phase))


def trot(mob):
    """The short bursts: diagonal pairs, the body level, the ears flapping once a cycle, the tail a
    little up."""
    anim = mob.animation("trot", 0.5, "loop")
    gait.walk(mob, anim, PIG_TROT, swing=24, body=gait.body_motion(roll=1))
    curve(anim, "tail", "rotation", x=-15 + wave(4, 0.5, -0.2))
    for ear, phase in zip(EARS, (-0.3, -0.38)):
        curve(anim, ear, "rotation", x=wave(7, 0.5, phase))


def run(mob):
    """Panic after a hit: a short gallop rocking from the hind feet to the front feet, ears back, the
    tail up."""
    anim = mob.animation("run", 0.4, "loop")
    gait.walk(mob, anim, GALLOP, swing=30, body=gait.body_motion(pitch=wave(2.5, 0.4, 0.1), heave=wave(0.3, 0.4, 0.3)))
    curve(anim, "head", "rotation", x=3 + wave(-4, 0.4, 0.05))
    curve(anim, "tail", "rotation", x=-35 + wave(6, 0.4, -0.2))
    for ear, phase in zip(EARS, (-0.2, -0.25)):
        curve(anim, ear, "rotation", x=25 + wave(8, 0.4, phase))


def breathe(mob):
    """Breathing while it stands (the Ambients table's medium row): the barrel widens 0 to 2.5 % and
    rises a third as much, one breath in 2 s."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """At ease: the head drifts a little to each side and nods (the medium row), out of step."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(4, 6.0))


def gestures(mob):
    """Short one-shots from rest to rest: an ear flicks back and out; the curled tail flicks to one
    side; the snout lifts and sinks again."""
    for side, out in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 8 * out))
    anim = mob.animation("tail_swish", 0.5, "once")
    curve(anim, "tail", "rotation", y=twitch(0.05, 28, 0.4))
    anim = mob.animation("sniff", 1.0, "once")
    lift = Curve(lambda t: 8 * np.sin(np.pi * np.clip(t, 0, 1)) ** 2)    # up 8 degrees and down again
    curve(anim, "head", "rotation", x=lift)


def graze(mob):
    """Rooting: snout down into the soil (the way in, 0.5 s), one shove forward and up (the loop
    section, 0.7 to 1.9 s), up again (the way out)."""
    anim = mob.animation("graze", 2.5, "once")
    P = poses(mob)
    ROOT_DOWN, ROOT_PUSH = P["root_down"], P["root_push"]
    t = Timeline(anim, planted=LEGS, tolerance=SEAM)
    late = {"ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(0.5, ROOT_DOWN, lag=late).hold(until=0.7, lag={})
    t.at(1.2, ROOT_PUSH).at(1.9, ROOT_DOWN)
    t.at(2.3, REST, lag=late)
    t.hold(until=2.5, lag={})
    t.write()


def on_ground(mob, anim, stops, standing, layers=(), tolerance=SEAM):
    """Key poses that lie down or get up (the wild boar's way). stops: (time, pose, ease, lag) each;
    standing: per leg the (start, end) times between which its foot stays on its spot; layers:
    (part, channel, axes) on top. The body is lifted wherever it would sink into the ground; a leg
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


def shake(start, length, strength=1.0):
    """A shake that runs from the head back to the tail and dies away, as layers."""
    fade = lambda f: lambda t: between(f, start, start + length, fade=0.1)(t) * np.clip(1 - (t - start) / length, 0, 1)
    return [(part, "rotation", {"z": fade(wave(amount * strength, 0.18, -delay / 0.18))})
            for part, amount, delay in (("head", 16, 0.0), ("ear_right", 25, 0.04), ("ear_left", 25, 0.05),
                                        ("body", 5, 0.06), ("tail", 25, 0.14))]


def sleep(mob):
    """The way in: down on its knees, the rump after it onto the belly, the chin on the ground last. Asleep
    (the loop section, 2.8 to 6.8 s): one slow breath. The way out: the head comes up, it sits up on the
    front legs and heaves the rump up after them (the hurry stretch, 8.4 to 11.5 s), then shakes itself."""
    anim = mob.animation("sleep", 13.3, "once")
    P = poses(mob)
    KNEEL, BELLY, ASLEEP, SIT = P["kneel"], P["belly"], P["asleep"], P["sit"]
    up = 6.8
    on_ground(mob, anim, [(0, REST, "linear", {}), (0.9, KNEEL, "in_out", LATE), (1.7, BELLY, "in_out", LATE),
                          (2.5, ASLEEP, "in_out", {}),
                          (up, ASLEEP, "linear", {}), (up + 0.9, BELLY, "in_out", {}), (up + 2.8, BELLY, "linear", {}),
                          (up + 3.5, SIT, "in_out", LATE), (up + 3.9, SIT, "linear", {}), (up + 4.5, REST, "in_out", LATE),
                          (up + 6.5, REST, "linear", {})],
              {"front_leg_right": [(0, 0.45), (up + 2.75, up + 6.5)], "front_leg_left": [(0, 0.6), (up + 2.9, up + 6.5)],
               "hind_leg_right": [(0, 1.5), (up + 3.85, up + 6.5)], "hind_leg_left": [(0, 1.6), (up + 4.0, up + 6.5)]},
              [("body", "scale", {"x": between(wave(0.02, 4), 2.6, 7.0)})] + shake(up + 5.0, 1.3))
