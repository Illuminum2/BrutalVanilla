"""The dromedary (the main model: an adult in the sandy coat) and its calf ("young"), one build with other numbers
(SHAPES). A rework of vanilla's camel.

Size: card 2.6 x 2.4 x 0.9 blocks -> about 42 long, 42 high (head up), 10 wide texels. A real dromedary stands 1.8 to
2.0 m at the shoulder, the hump to about 2.2 m; the back stands at 30, the hump's top at 36.

Approach: blocky, as the style guide asks: one box per body part. The body is a deep chest and a rump that is tucked up
behind it, both the same width, and the hump two steps, each narrower and shorter than the one below. The neck is the
other hoofed animals' neck with one bend: a deep box out of the chest's front that hangs from the withers (it turns about
its top back edge, so nothing of it rises above the back when the head goes down) and a slim one standing on its end, which
turns about the throat. Each leg is two boxes end to end, as the horse's (jointed_leg). Eyes, nostrils and knee
calluses are painted.

Part list (texels, w x h x l):
  body              chest 10x12x13 (y 18..30), rump 10x9x12 (y 20..29); hump 8x4x13, hump_top 6x3x7
    neck            6x7x11 out of the chest below the withers, sloping 12 degrees down
      neck_upper    4x17x5 on its end, rising 80 degrees
        head        skull 6x6x7, level, its top at y 42; muzzle 4x3x6
          jaw       4x2x6 under the muzzle, its own part: chews (sideways)
          ear_right/left   2x3x1, on the skull's back top corners
    front_leg_right/left   3x12x3, flush with the chest's sides, its top 3 texels inside; front_shin 3x9x3, the knee at y 9
    hind_leg_right/left    3x13x3; hind_shin 3x10x3, the hock at y 10
    tail            2x8x1 from the back's height, a tuft 2x4x2 at its end
  21 boxes (cattle 21, bison 20, horse 18).

Proportions against the body's length 25: head 13 long (0.52; red deer 0.52, moose 0.59); legs 18 under the chest, 0.6 of
the back's height, as a real dromedary's.

Signature features: the single hump, the long S-curved neck with the head carried high and level, long legs, the
drooping upper lip.

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle, J jaw):
  . . . . . .   ears behind, at the back top corners
  E . . . . E   eyes on the sides, high and near the skull's front, a heavy brow
  E M M M M E   muzzle 4 wide, 3 high, 6 long in front of the skull
  . M M M M .
  . M M M M .
  . J J J J .   jaw 4 wide under the muzzle, reaching 1 below the skull
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body of each form (texels), sizes w x h x l. The chest ends and the rump begins at z 0. hump: the boxes from the
# lowest up, each with the depth it begins at. neck_drop: the neck's top under the chest's. eyes and mouth: how far the
# muzzle stands above the skull's bottom. graze, browse, asleep: how steeply the neck's two boxes rise and the nose's
# turn; chin: how far the head is let down onto the ground asleep.
SHAPES = {
    None: dict(chest=(10, 12, 13), belly=18, rump=(10, 9, 12), tuck=2, hump=(((8, 4, 13), -6), ((6, 3, 7), -3)),
               neck=(6, 7, 11), neck_drop=1, upper=(4, 17, 5), skull=(6, 6, 7), muzzle=(4, 3, 6), jaw=(4, 2, 6), ear=(2, 3, 1),
               front_leg=(3, 21, 3), knee=9, hind_leg=(3, 23, 3), hock=10, tail=(2, 8, 1), tuft=(2, 4, 2),
               graze=(-38, -37, -56), browse=(4, 86, 18), asleep=(-10, -7, 0), chin=-1.0),
    # The calf: a short body high on long thin legs, a large head on a thin neck, a small hump of one box.
    "young": dict(chest=(6, 7, 8), belly=12, rump=(6, 5, 7), tuck=1, hump=(((4, 2, 6), -3),),
                  neck=(4, 5, 6), neck_drop=1, upper=(2, 9, 3), skull=(4, 4, 5), muzzle=(2, 2, 4), jaw=(2, 1, 4), ear=(1, 2, 1),
                  front_leg=(2, 14, 2), knee=6, hind_leg=(2, 15, 2), hock=7, tail=(2, 4, 1), tuft=(2, 2, 2),
                  graze=(-43, -42, -56), browse=(4, 86, 18), asleep=(-10, 0, 0), chin=-0.8),
}
NECK_REST = (-12, 80)     # how steeply the neck's two boxes rise towards the head

# Gaits (behaviour.md): a pace-like walk, the fore foot of a side 0.12 of a cycle after the hind foot; the run is the pace
# proper, same-side pairs together with a short flight.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.12, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.62, 0.65)}
PACE = gait.PACE
WALK_LENGTH, RUN_LENGTH = 1.3, 0.488   # the run at the plan's 6.9 blocks/s (#253)
WALK_SWING, RUN_SWING = 18.6, 31        # the strides of the gaits' natural speeds
THIGH_SHARE = 0.4   # how much of a joint's bend the thigh gives way against it
INSET = 0.1         # texels the legs stand in from the flanks while it goes
SET_IN = {"front": 0.7, "hind": -0.4}   # and in from the body's ends, so a leg swung out stays behind the breast or buttock
EARS = ("ear_right", "ear_left")
LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12}
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's limits


def jointed_leg(name, shape, z):
    """The right leg from the depth z on: a thigh box and a shin box end to end, both the same width and depth.

    A knee folds back about the leg's front edge, a hock folds forward about its back edge, so the shin's far top
    corner turns up into the thigh and no corner ever stands out of the leg."""
    w, h, d = shape[f"{name}_leg"]
    joint = shape["knee" if name == "front" else "hock"]
    x = shape["chest"][0] // 2 - w
    leg = Part(f"{name}_leg_right", pivot=(x + w // 2, h, z + d // 2))
    leg.add(Box(f"{name}_leg_right", (w, h - joint, d))).at((x, joint, z))
    shin = leg.add(Part(f"{name}_shin_right", pivot=(x + w // 2, joint, z if name == "front" else z + d)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((x, 0, z))
    return leg


def neck_and_head(shape):
    """The neck's deep lower box, hung from the withers by its top back edge a texel inside the chest; on its front end
    the slim upper box, drawn upright and turned about the throat's edge; on that the level head."""
    (w, h, l), (up_w, up_h, up_l) = shape["neck"], shape["upper"]
    top, back = shape["belly"] + shape["chest"][1] - shape["neck_drop"], 1 - shape["chest"][2]
    low, high = NECK_REST
    neck = Part("neck", pivot=(0, top, back), rotation=(low, 0, 0))
    neck.add(Box("neck", (w, h, l))).at((-w // 2, top - h, back - l))
    throat, front = top - h, back - l
    upper = neck.add(Part("neck_upper", pivot=(0, throat, front), rotation=(high - 90 - low, 0, 0)))
    upper.add(Box("neck_upper", (up_w, up_h, up_l))).at((-up_w // 2, throat, front))

    skull_w, skull_h, skull_l = shape["skull"]
    bottom = throat + up_h - 1                         # the skull's bottom row over the neck's top
    face = front + up_l - skull_l
    head = upper.add(Part("head", pivot=(0, bottom, front + up_l // 2), rotation=(90 - high, 0, 0)))
    head.add(Box("skull", shape["skull"])).at((-skull_w // 2, bottom, face))
    muzzle_w, muzzle_h, muzzle_l = shape["muzzle"]
    lip = bottom + 1
    head.add(Box("muzzle", shape["muzzle"])).at((-muzzle_w // 2, lip, face - muzzle_l))
    jaw_w, jaw_h, jaw_l = shape["jaw"]
    jaw = head.add(Part("jaw", pivot=(0, lip, face)))
    jaw.add(Box("jaw", shape["jaw"])).at((-jaw_w // 2, lip - jaw_h, face - jaw_l))
    ear_w, ear_h, ear_l = shape["ear"]
    x, y, z = skull_w // 2 - 1, bottom + skull_h - 1, face + skull_l - 1 - ear_l
    ear = head.add(Part("ear_right", pivot=(x, y, z), rotation=(0, 0, -15)))
    ear.add(Box("ear_right", shape["ear"])).at((x, y, z))   # its bottom row inside the skull
    head.add(mirror(ear))
    return neck


def build(form=None):
    """The main model (the adult), or the form "young" (the calf); every coat of the card as a texture."""
    shape = SHAPES[form]
    mob = Model("dromedary")
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l) = shape["chest"], shape["rump"]
    belly, top = shape["belly"], shape["belly"] + chest_h
    body = mob.add(Part("body", pivot=(0, belly + chest_h // 2, 0)))
    body.add(Box("chest", shape["chest"])).at((-chest_w // 2, belly, -chest_l))
    body.add(Box("rump", shape["rump"])).at((-rump_w // 2, belly + shape["tuck"], 0))
    y = belly + shape["tuck"] + rump_h                 # the hump stands on the rump, the lower of the two backs
    for name, (size, z) in zip(("hump", "hump_top"), shape["hump"]):
        body.add(Box(name, size)).at((-size[0] // 2, y, z))
        y += size[1]
    body.add(neck_and_head(shape))
    for name, z in (("front", 1 - chest_l), ("hind", rump_l - 1 - shape["hind_leg"][2])):
        leg = jointed_leg(name, shape, z)
        body.add(leg)
        body.add(mirror(leg))
    (w, stick, d), (tuft_w, tuft_h, tuft_d) = shape["tail"], shape["tuft"]
    root = belly + shape["tuck"] + rump_h - 1
    tail = body.add(Part("tail", pivot=(0, root, rump_l), rotation=(-12, 0, 0)))
    tail.add(Box("tail", shape["tail"])).at((-w // 2, root - stick, rump_l))
    tail.add(Box("tuft", shape["tuft"])).at((-tuft_w // 2, root - stick - tuft_h, rump_l))

    POSE.clear()
    POSE.update(poses(shape))
    for animate in (walk, run, breathe, sway, gestures, browse, graze, kneel, sleep, dash):
        animate(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat_name=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat_name=coat))
    return mob


def both(front, hind, front_shin=rot(0), hind_shin=rot(0)):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind, front_shin_right=front_shin, hind_shin_right=hind_shin)
    return right | right.mirrored()


def neck_at(low, high, nose=0, body=0):
    """The pose with the neck's two boxes rising at these angles in the world and the nose up by `nose`, on a body
    pitched by `body`. The upper box never rises less than the lower one, or the nape would open."""
    rest_low, rest_high = NECK_REST
    return Pose(neck=rot(low - rest_low - body), neck_upper=rot(high - rest_high - low + rest_low), head=rot(nose - high + rest_high))


def poses(shape):
    """The poses from a form's own measures. On body, neck and head +x lifts the nose; on a leg +x swings the foot
    forward."""
    (_, fore_h, fore_d), (_, hind_h, hind_d) = shape["front_leg"], shape["hind_leg"]
    front, back, belly = -shape["chest"][2], shape["rump"][2], shape["belly"]
    shoulder, hips = (fore_h, front + 1 + fore_d // 2), (hind_h, back - 1 - hind_d + hind_d // 2)   # y, z of the legs' pivots
    down = belly - 0.2                                  # lying: the chest on the ground

    P = {"graze": neck_at(*shape["graze"]), "browse": neck_at(*shape["browse"])}
    # Front end first: onto the knees, the shins flat behind them, the rump still high.
    lean = float(np.degrees(np.arcsin(shape["knee"] / (hips[1] - shoulder[1]))))
    P["kneel"] = Pose(body=rot(-lean, about=(0, *hips)), tail=rot(lean / 2)) | neck_at(-20, 72, 0, body=-lean) | both(
        rot(lean + 8), rot(lean), front_shin=rot(-98))
    # Couched, as camels lie: all four legs folded under the body. Forelegs: the thigh forward along the ground, the shin
    # folded back inside it, only the knee looking out of the chest. Hind legs the other way round: the hock looks out
    # behind and the foot points forward.
    fore = rot(90) + pos(-0.4, 0.2 + fore_d - fore_d // 2 + down - fore_h, front - 1.5 + fore_h - shape["knee"] - shoulder[1])
    hind = rot(-90) + pos(0.4, 0.2 + hind_d // 2 + down - hind_h, back + 1 - hind_h + shape["hock"] - hips[1])
    P["couched"] = Pose(body=pos(0, -down, 0), tail=rot(-10)) | neck_at(-8, 80) | both(
        fore, hind, front_shin=rot(-180) + pos(0, 0, fore_d), hind_shin=rot(180) + pos(0, 0, -hind_d))
    # Asleep: the neck laid forward along the ground, the chin down.
    P["asleep"] = P["couched"] | neck_at(*shape["asleep"]) | Pose(ear_right=rot(-20), ear_left=rot(-20))
    P["asleep"] = P["asleep"] | Pose(head=P["asleep"].move("head") + pos(0, 0, shape["chin"]))

    # Dash: a crouch on the hind legs, the push, one long bound, the landing on the fore legs.
    k = fore_h / 21
    P["crouch"] = Pose(body=rot(5, about=(0, *shoulder))) | neck_at(-16, 74, 0, body=5) | both(rot(-5), rot(-27), hind_shin=rot(42))
    P["push"] = Pose(body=rot(-6, about=(0, *hips))) | neck_at(-16, 62, 0, body=-6) | both(rot(40), rot(-30), front_shin=rot(-40))
    P["flight"] = Pose(body=pos(0, 2 * k, 0)) | neck_at(-14, 62) | both(rot(25), rot(-28), front_shin=rot(-50), hind_shin=rot(20))
    P["reach"] = Pose(body=rot(4, about=(0, *shoulder))) | neck_at(-14, 72, 0, body=4) | both(rot(20), rot(-28), hind_shin=rot(15))
    return P


POSE = {}   # the poses of the model being built


def in_air(table, role, length):
    """0 while the foot is down, so a bend cannot make it slide, and 1 in the middle of its way through the air."""
    down_at, duty = table[role]
    return Curve(lambda t: np.sin(np.pi * np.clip(((np.asarray(t) / length - down_at) % 1.0 - duty) / (1 - duty), 0, 1)) ** 2)


def taken_out(anim, part, channel):
    """A part's keys of one channel, taken out of the clip, as a curve per axis."""
    keys = sorted((k[2], tuple(v)) for k, (v, _) in anim.keys.items() if k[:2] == (part, channel))
    anim.keys = {k: v for k, v in anim.keys.items() if k[:2] != (part, channel)}
    times, values = [float(t) for t, _ in keys] or [0.0], np.array([v for _, v in keys] or [(0, 0, 0)], dtype=float)
    return [Curve(lambda t, a=a: np.interp(t, times, values[:, a])) for a in range(3)]


def bend_joints(anim, table, length, knee, hock):
    """In the air the knee folds the fore hoof back and the hock the hind hoof forward. The thigh gives way by part of
    the bend the other way, so the joint moves out and the hoof stays under the leg. Legs a hair in from the
    flanks and shins in from the thighs: they slide past each other instead of flickering in one plane."""
    for side in ("right", "left"):
        for end, bend in (("fore", -knee), ("hind", hock)):
            leg, air = f"{'front' if end == 'fore' else end}_leg_{side}", in_air(table, f"{end}_{side}", length)
            swing, shift = taken_out(anim, leg, "rotation"), taken_out(anim, leg, "position")
            curve(anim, leg, "rotation", swing[0] - THIGH_SHARE * bend * air, swing[1], swing[2], tolerance=0.1)
            curve(anim, leg, "position", shift[0] - (INSET if side == "right" else -INSET), shift[1],
                  shift[2] + SET_IN[leg.split("_")[0]], tolerance=0.02)
            curve(anim, leg.replace("leg", "shin"), "rotation", x=bend * air, tolerance=0.2)
            curve(anim, leg.replace("leg", "shin"), "position", x=-INSET if side == "right" else INSET)


def walk(mob):
    """The pace-like walk: the body rolls onto the side whose legs are down, the neck swings forward and back once a stride,
    the head stays level, tail and ears late."""
    anim = mob.animation("walk", WALK_LENGTH, "loop")
    gait.walk(mob, anim, WALK, swing=WALK_SWING, body=gait.body_motion(roll=2, heave=0.2, surge=0.2))
    bend_joints(anim, WALK, WALK_LENGTH, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(1.5, WALK_LENGTH, -0.1))
    curve(anim, "head", "rotation", x=wave(-1.5, WALK_LENGTH, -0.1), z=wave(-1.5, WALK_LENGTH, 0.0))
    curve(anim, "tail", "rotation", z=wave(4, WALK_LENGTH, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, WALK_LENGTH, -0.3))


def run(mob):
    """The pace proper: both legs of a side together, a short flight, a roll from side to side; the neck stretched
    forward, the head level and steady, the tail lifted a little."""
    anim = mob.animation("run", RUN_LENGTH, "loop")
    # The legs' spread alone would drop the body by 2.5 texels twice a stride: a third of it the legs make up by
    # reaching out of the body.
    phase, lead = np.linspace(0, 1, 121), gait.leg(mob, "hind_leg_right")
    stride = gait.stride_from_swing(lead, PACE["hind_left"][1], RUN_SWING)
    drop = np.mean([gait.cycle(lead, *PACE[role], stride, 0, phase)[1] for role in PACE], axis=0)
    held_up = Curve(lambda t: -0.35 * np.interp((np.asarray(t) / RUN_LENGTH) % 1.0, phase, drop))
    gait.walk(mob, anim, PACE, swing=RUN_SWING, lift=2.2, body=gait.body_motion(roll=2, heave=held_up))
    bend_joints(anim, PACE, RUN_LENGTH, knee=60, hock=40)
    stretched = neck_at(-14, 62)
    curve(anim, "neck", "rotation", x=stretched.move("neck").rotation[0])
    curve(anim, "neck_upper", "rotation", x=stretched.move("neck_upper").rotation[0])
    curve(anim, "head", "rotation", x=stretched.move("head").rotation[0], z=wave(-2.5, RUN_LENGTH, 0.0))
    curve(anim, "tail", "rotation", x=-15, z=wave(5, RUN_LENGTH, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-20 + wave(3, RUN_LENGTH, -0.3))


def breathe(mob):
    """One slow breath: the barrel widens about a quarter texel, rises a third as much."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 3.0), y=1.002 + wave(0.002, 3.0))


def sway(mob):
    """At ease: the long neck drifts slowly to one side and the other, the head after it."""
    anim = mob.animation("sway", 10.0, "loop")
    curve(anim, "neck_upper", "rotation", z=wave(2, 10.0))
    curve(anim, "head", "rotation", x=wave(1.5, 10.0, 0.2), y=wave(5, 10.0, -0.05))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def gestures(mob):
    """An ear flicks back and returns; the tail swishes out to one side and returns."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, -18, 0.35), z=flick(0.03, 10 * sign, 0.35))
    anim = mob.animation("tail_swish", 1.1, "once")
    curve(anim, "tail", "rotation", z=flick(0.05, 26, 0.95))


def once(start, end):
    """0, up to 1 and back to 0 between start and end."""
    return Curve(lambda t: np.sin(np.pi * np.clip((np.asarray(t) - start) / (end - start), 0, 1)) ** 2)


def chew(start, end):
    """One grind of the jaw between start and end: out to the side and back."""
    return dict(y=7 * once(start, end), z=2 * once(start, end))


FEEDING = (1.35, 2.75)   # the loop section of browse and graze: one pull, one grind of the jaw


def feed(mob, name, pull):
    """The neck goes to the food (the way in), the head pulls once and the jaw grinds (the loop section), then back. Legs
    and body stay free, so it plays over the walk."""
    anim = mob.animation(name, 4.05, "once")
    t = Timeline(anim, tolerance=CLOSE)
    late = {ear: LATE[ear] for ear in EARS}
    t.at(0, REST).at(1.1, POSE[name], ease="in_out", lag=late)
    t.hold(until=FEEDING[1] + 0.1, lag={})
    t.at(3.95, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=pull * once(*FEEDING))
    t.add("jaw", "rotation", **chew(*FEEDING))
    t.write()


def browse(mob):
    """At a shrub or tree: the neck stretched up, the nose tipped into the branches."""
    feed(mob, "browse", pull=-7)


def graze(mob):
    """At a low shrub or grass: the neck swings down from the withers in one slope, the nose just over the ground."""
    feed(mob, "graze", pull=6)


KNEELING = (3.2, 4.5)     # the loop section: one grind of the jaw


def couch(t):
    """The way down: onto the front knees, then the hind legs fold and it sinks onto its chest."""
    t.at(0, REST).at(1.2, POSE["kneel"], lag=LATE)
    t.at(2.7, POSE["couched"], ease="in_out", lag=LATE)


def rise(t, start):
    """The way up from `start` on: the hind end first, then the front."""
    t.at(start + 1.3, POSE["kneel"], ease="in_out", lag=LATE)
    t.at(start + 2.7, REST, ease="in_out", lag=LATE)
    t.hold(until=start + 2.9, lag={})


def kneel(mob):
    """Down as camels go; held awake on the chest, chewing (the loop section); up hind end first."""
    anim = mob.animation("kneel", 7.5, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    couch(t)
    t.hold(until=KNEELING[1] + 0.1, lag={})
    rise(t, KNEELING[1] + 0.1)
    t.add("jaw", "rotation", **chew(*KNEELING))
    t.write()


ASLEEP = (5.0, 9.0)     # the loop section: one slow breath


def sleep(mob):
    """As kneel down, then the neck laid forward along the ground; one slow breath (the loop section); the neck comes up,
    then the hind end, then the front."""
    anim = mob.animation("sleep", 14.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    couch(t)
    t.hold(until=3.0, lag={})
    t.at(4.7, POSE["asleep"], ease="in_out", lag=LATE)
    t.hold(until=ASLEEP[1] + 0.1, lag={})
    t.at(10.7, POSE["couched"], ease="in_out", lag=LATE)
    t.hold(until=11.1, lag={})
    rise(t, 11.1)
    t.add("body", "position", y=0.25 * once(*ASLEEP))
    t.write()


def dash(mob):
    """A crouch on the hind legs, the push, one long bound, landing on the fore legs and back into the stance. The game
    moves the mob forward; the clip only lifts the body a little."""
    anim = mob.animation("dash", 1.6, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.3, POSE["crouch"], ease="out", lag=LATE)
    t.at(0.5, POSE["push"], ease="in", lag=LATE)
    t.at(0.75, POSE["flight"], ease="out", lag=LATE)
    t.at(0.95, POSE["reach"], ease="in", lag=LATE)
    t.at(1.45, REST, ease="out", lag=LATE)
    t.hold(until=1.6, lag={})
    t.write()
