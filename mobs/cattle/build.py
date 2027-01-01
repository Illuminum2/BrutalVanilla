"""Cattle: the vanilla cow reworked. The main model is the cow (with udder); the forms are the bull ("male") and the
calf ("young"), the same build with other numbers (SHAPES) and the same animations, posed from each model's own
measures (poses()). The coats are textures (texture.py); the Highland coat's forelock and long horns are
coat_highland_* parts (highland()).

Size: card 2.0 x 1.4 x 0.7 blocks. Against the bison (real 1.88 m at the withers) a cow of about 1.40 m comes to a back
21 texels high, 33 long, 12 wide; the horn tips reach 25.

Part list (texels, w x h x l):
  body              barrel 12x11x22 (y 10..21), one box; the udder 4x2x5 under its back half
    neck            6x8x14, one box as the other hoofed animals have: it leaves the chest's front at the back's height,
                    rises 10 degrees and shows 4 texels; the rest lies in the barrel, and to graze it slides out down its
                    own slope. Under it the dewlap 2x3x5
      head          level, on the neck's front end: skull 8x7x5, muzzle 6x4x3 flush with its bottom;
                    horn 2x1x1 out of each top corner, horn_tip 1x2x1 up from its end
        ear_right/left       3x2x1, out of the skull's sides below the horns
    front_leg_right/left     4x6x4, flush with the barrel's sides, a texel in from its front, the top texel inside;
                             front_shin 4x5x4, the knee at y 5
    hind_leg_right/left      4x5x4, a texel in from the back; hind_shin 4x6x4, the hock at y 6
    tail            2x9x1 from the back's height, tipped a little out; the switch 2x4x2 at its end
  21 boxes (vanilla cow 10, bison 20, horse 18).

Proportions against the barrel's length 22: head 8 long (0.36; vanilla cow 0.33, bison 0.37), leg under the barrel 10
(0.45; bison 0.35: a cow stands on longer legs). The head is carried a texel above the back.

Signature features: the long, level box of a back on four straight legs; the large blunt head with a broad muzzle;
short horns curving up and the ears out sideways below them; the udder.

Face (front of the head, 8 wide, top row first; E eye on the skull's front corner, H horn beside it, M muzzle, N nostril):
  H . . . . . . . . H   horns stick out sideways at the skull's top row, their tips up from there
    . . . . . . . .
    E . . . . . . E     eyes in columns 0 and 7
    . M M M M M M .     muzzle 6 wide, centred, 3 long
    . M N M M N M .
    . M M M M M M .
    . M M M M M M .
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body (texels), sizes w x h x l. neck_up: the neck's underside above the belly where it leaves the chest, neck_out
# how far it shows, rise its slope; skull_up: the skull's underside above the neck's; ear_drop: the ear under the skull's
# top. graze and sleeping: the neck's and the head's turn and the neck's shift (up, forward -); tail_lying: the tail's turn.
COW = dict(
    barrel=(12, 11, 22), belly=10,
    neck=(6, 8, 14), neck_up=3, neck_out=4, rise=10,
    skull=(8, 7, 5), skull_up=1, muzzle=(6, 4, 3),
    horn=(2, 1, 1), horn_tip=(1, 2, 1), ear=(3, 2, 1), ear_drop=4,
    leg=(4, 11, 4), knee=5, hock=6,
    udder=(4, 2, 5), dewlap=(2, 3, 5),
    tail=(2, 9, 1), switch=(2, 4, 2), tail_lying=-20,
    graze=(-56, -6, (-6.3, -1.2)), sleeping=(-25, 22, (-2.9, -0.3)),
)
# The bull: a barrel 2 wider, a texel deeper and 2 longer; a thick crested neck rising a texel above the back, a
# deeper dewlap, thicker horns, no udder. Legs the cow's length; real bulls are 10 to 15 % taller at the withers, which
# the game may scale.
BULL = {**COW, **dict(barrel=(14, 12, 24), neck=(8, 9, 14), skull_up=2, horn=(3, 2, 2), horn_tip=(1, 2, 2),
                      dewlap=(2, 3, 5), udder=None, ear_drop=5,
                      graze=(-63, 1, (-6.4, -0.6)), sleeping=(-27, 24, (-3.7, 0.1)))}
# The calf of a few months: about 0.6 of the cow's length on legs 9 long (0.82 of hers), so the legs are longer for the
# body; a larger head for the body (6 of 13 long against 8 of 22); no horns, udder or dewlap.
CALF = dict(barrel=(8, 7, 13), belly=8, neck=(4, 5, 9), neck_up=2, neck_out=3, rise=10,
            skull=(6, 6, 4), skull_up=0, muzzle=(4, 3, 2), horn=None, horn_tip=None, ear=(2, 2, 1), ear_drop=3,
            leg=(2, 9, 2), knee=4, hock=5, udder=None, dewlap=None,
            tail=(2, 5, 1), switch=(2, 2, 2), tail_lying=-20,
            graze=(-59, -2, (-4.1, -1.0)), sleeping=(-21, 18, (-1.5, -0.1)))
SHAPES = {None: COW, "male": BULL, "young": CALF}

# Gaits (behaviour.md, Gait), each beginning with the left hind foot.
WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
TROT = {"hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.48          # seconds a gallop stride: with swing 39, near the plan's 6.9 blocks/s (#253)
THIGH_SHARE = 0.4   # how much of a joint's bend the thigh gives way against it
INSET = 0.1         # texels the legs stand in from the flanks while it goes
SET_IN = {"front": 0.7, "hind": -0.4}   # and in from the body's ends, so a leg swung out stays behind the breast or buttock
EARS = ("ear_right", "ear_left")
LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.08}
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's limits


def jointed_leg(name, shape, z):
    """The right leg from the depth z on: a thigh box and a shin box end to end, both the same width and depth.

    A knee folds back about the leg's front edge, a hock folds forward about its back edge, so the shin's far top
    corner turns up into the thigh and no corner ever stands out of the leg."""
    w, h, d = shape["leg"]
    joint = shape["knee" if name == "front" else "hock"]
    x = shape["barrel"][0] // 2 - w
    leg = Part(f"{name}_leg_right", pivot=(x + w // 2, h, z + d // 2))
    leg.add(Box(f"{name}_leg_right", (w, h - joint, d))).at((x, joint, z))
    shin = leg.add(Part(f"{name}_shin_right", pivot=(x + w // 2, joint, z if name == "front" else z + d)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((x, 0, z))
    return leg


def neck_and_head(shape):
    """One neck box out of the chest's front, turned up by `rise` about the chest's front, most of it hidden in the
    barrel; on its front end the level head."""
    (w, h, l), rise = shape["neck"], shape["rise"]
    under, front = shape["belly"] + shape["neck_up"], -shape["barrel"][2] // 2
    end = front - shape["neck_out"]
    neck = Part("neck", pivot=(0, under + h // 2, front), rotation=(rise, 0, 0))
    neck.add(Box("neck", (w, h, l))).at((-w // 2, under, end))
    if shape["dewlap"]:   # the fold of skin from the throat down to the brisket
        fold_w, fold_h, fold_l = shape["dewlap"]
        dewlap = neck.add(Part("dewlap", pivot=(0, under, front)))
        dewlap.add(Box("dewlap", shape["dewlap"])).at((-fold_w // 2, under - fold_h, end + 1))

    skull_w, skull_h, skull_l = shape["skull"]
    bottom = under + shape["skull_up"]
    half, top, face = skull_w // 2, bottom + skull_h, end + 1 - skull_l
    head = neck.add(Part("head", pivot=(0, under + h // 2 + 1, end + 1), rotation=(-rise, 0, 0)))
    skull = head.add(Box("skull", shape["skull"])).at((-half, bottom, face))
    head.add(Box("muzzle", shape["muzzle"])).attach(skull, "front", align=["bottom"])
    if shape["horn"]:
        horn_w, horn_h, _ = shape["horn"]
        tip_w = shape["horn_tip"][0]
        for side, sign in (("right", 1), ("left", -1)):
            x = half if sign > 0 else -half - horn_w
            tip_x = x + horn_w - tip_w if sign > 0 else x
            head.add(Box(f"horn_{side}", shape["horn"])).at((x, top - horn_h, face + 2))
            head.add(Box(f"horn_tip_{side}", shape["horn_tip"])).at((tip_x, top, face + 2))
    highland(head, shape, half, top, face)
    ear = head.add(Part("ear_right"))
    box = ear.add(Box("ear_right", shape["ear"])).at((half, top - shape["ear_drop"], face + min(3, skull_l - 1)))
    ear.pivot = box.point("left", "bottom", "back")
    head.add(mirror(ear))
    return neck


def highland(head, shape, half, top, face):
    """The Highland coat's own parts, shown only with that coat: a forelock hanging over the eyes
    from the skull's top front edge, tipped 15 degrees forward off the face, and, where the model
    has horns, a longer horn: from each tip's top outwards, then up again."""
    lock = head.add(Part("coat_highland_fringe", rotation=(15, 0, 0)))
    plane = lock.add(Box("coat_highland_fringe", (shape["skull"][0], 3, 0))).at((-half, top - 3, face))
    lock.pivot = plane.point("top")
    if not shape["horn"]:
        return
    tip_w, tip_h, _ = shape["horn_tip"]
    outer = half + shape["horn"][0]           # the right tip's outer face
    longer = head.add(Part("coat_highland_horn_right"))
    out = longer.add(Box("coat_highland_horn_right", (3, tip_w, tip_w))).at((outer, top + tip_h - tip_w, face + 2))
    longer.add(Box("coat_highland_tip_right", (tip_w, 2, tip_w))).at((outer + 3 - tip_w, top + tip_h, face + 2))
    longer.pivot = out.point("left", "bottom", "front")
    head.add(mirror(longer))


def build(form=None):
    """The main model, the cow, or a form: "male" (the bull) or "young" (the calf); every coat of the card as a texture."""
    shape = SHAPES[form]
    mob = Model("cattle")
    barrel_w, barrel_h, barrel_l = shape["barrel"]
    belly, front = shape["belly"], -barrel_l // 2
    back, leg_l = front + barrel_l, shape["leg"][2]
    body = mob.add(Part("body", pivot=(0, belly + barrel_h // 2, 0)))
    body.add(Box("barrel", shape["barrel"])).at((-barrel_w // 2, belly, front))
    body.add(neck_and_head(shape))
    if shape["udder"]:   # in front of the hind legs; a part of its own, so the ground can press it up
        udder_w, udder_h, udder_l = shape["udder"]
        udder = body.add(Part("udder", pivot=(0, belly, back - 1 - leg_l - udder_l // 2)))
        udder.add(Box("udder", shape["udder"])).at((-udder_w // 2, belly - udder_h, back - 1 - leg_l - udder_l))
    for name, z in (("front", front + 1), ("hind", back - 1 - leg_l)):
        leg = jointed_leg(name, shape, z)
        body.add(leg)
        body.add(mirror(leg))
    # the tail from the back's height: a stick with a tuft, the switch
    (w, stick, d), (tuft_w, tuft_h, tuft_d) = shape["tail"], shape["switch"]
    root = belly + barrel_h - 1
    tail = body.add(Part("tail", pivot=(0, root, back), rotation=(-12, 0, 0)))
    tail.add(Box("tail", shape["tail"])).at((-w // 2, root - stick, back))
    tail.add(Box("switch", shape["switch"])).at((-tuft_w // 2, root - stick - tuft_h, back))

    POSE.clear()
    POSE.update(poses(shape))
    for animate in (walk, trot, run, breathe, sway, gestures, graze, sleep):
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


def poses(shape):
    """The poses from a form's own measures. On body, neck and head +x lifts the nose; on a leg +x swings the hoof
    forward."""
    leg_w, leg_h, leg_d = shape["leg"]
    front, belly = -shape["barrel"][2] // 2, shape["belly"]
    back = front + shape["barrel"][2]
    shoulder, hips = (leg_h, front + 1 + leg_d // 2), (leg_h, back - 1 - leg_d + leg_d // 2)   # y, z of the legs' pivots
    down = belly - 0.2                                  # lying: the belly on the ground
    held = lambda key: dict(zip(("neck", "head"), (rot(shape[key][0]) + pos(0, *shape[key][2]), rot(shape[key][1]))))
    flat = 0.2 + leg_d - leg_d // 2                     # a leg's pivot over the ground when the leg lies on it
    lay = lambda joint, y, z, x: rot(90) + pos(x, y + down - joint[0], z - joint[1])
    udder = shape["udder"][1] if shape["udder"] else 0
    pressed = Pose(udder=pos(0, udder, 0)) if udder else REST
    folded = Pose(dewlap=pos(0, shape["dewlap"][1], 0)) if shape["dewlap"] else REST   # tight on the stretched neck

    P = {"graze": Pose(**held("graze")) | folded}
    # Front end first: onto the knees, the shins flat behind them, the rump still high.
    lean = float(np.degrees(np.arcsin(shape["knee"] / (hips[1] - shoulder[1]))))
    P["kneel"] = Pose(body=rot(-lean, about=(0, *hips)), neck=rot(lean / 2), head=rot(lean / 2), tail=rot(lean / 2)) | both(
        rot(lean + 8), rot(lean), front_shin=rot(-98))
    # On the belly, as the horses lie. Forelegs: the thigh forward along the ground, the shin folded back inside it, only
    # the knee looking out of the chest. Hind legs: forward along the flank.
    knee_out = (flat, front - 1.5 + leg_h - shape["knee"])
    along = (flat, min(max(hips[1], front + 1 + leg_h), back - 1))
    P["lying_awake"] = Pose(body=pos(0, -down, 0), neck=rot(4), head=rot(0), tail=rot(shape["tail_lying"])) | pressed | both(
        lay(shoulder, *knee_out, -0.4), lay(hips, *along, 0.6), front_shin=rot(-180) + pos(0, 0, leg_d))
    P["lying"] = P["lying_awake"] | Pose(**held("sleeping")) | folded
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
    """A slow lateral four-beat walk; the head nods once a stride, ears and tail late."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, WALK, swing=16, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    bend_joints(anim, WALK, 1.0, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(1.5, 1.0, -0.1))
    curve(anim, "head", "rotation", x=wave(1, 1.0, -0.1))
    curve(anim, "tail", "rotation", z=wave(4, 1.0, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, 1.0, -0.3))


def trot(mob):
    """A heavy diagonal trot, the head held steady."""
    anim = mob.animation("trot", 0.7, "loop")
    gait.walk(mob, anim, TROT, swing=16, body=gait.body_motion(roll=0.8))
    bend_joints(anim, TROT, 0.7, knee=45, hock=30)
    curve(anim, "neck", "rotation", x=wave(1, 0.7, -0.05))
    curve(anim, "head", "rotation", x=wave(-1, 0.7, -0.05))
    curve(anim, "tail", "rotation", x=-10 + wave(3, 0.7, -0.25))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-6 + wave(3, 0.7, -0.3))


def calm_gallop(mob, anim, table, length, heave, body=None, **legs):
    """gait.walk with the body rising once a stride: a gallop's footfalls alone would lift it at each of them, and head
    and ears would shake with it. The legs make up the difference."""
    result = gait.walk(mob, anim, table, body=gait.body_motion(heave=heave, **(body or {})), **legs)
    heights = sorted((k[2], v[1]) for k, (v, _) in anim.keys.items() if k[:2] == ("body", "position"))
    times = np.arange(120) / 120
    waves = np.fft.rfft(np.interp(times * length, *np.array(heights, dtype=float).T))
    waves[:2] = 0
    extra = np.append(small := np.fft.irfft(waves, 120), small[0])
    anim.keys = {}
    calm = Curve(lambda t: heave(t) - 0.5 * np.interp((np.asarray(t) / length) % 1.0, np.linspace(0, 1, 121), extra))
    return gait.walk(mob, anim, table, body=gait.body_motion(heave=calm, **(body or {})), **legs)


def run(mob):
    """The short heavy gallop of a panic: the body rocks once a stride and the neck turns against it, so the head
    glides, low and level; the tail is up, the ears lie back."""
    anim = mob.animation("run", RUN, "loop")
    calm_gallop(mob, anim, GALLOP, RUN, wave(0.3, RUN, 0.35), body={"pitch": wave(1.5, RUN, 0.1)}, swing=39, lift=1.6)
    bend_joints(anim, GALLOP, RUN, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-4 + wave(-1.5, RUN, 0.1))   # its hidden end stays under the back
    curve(anim, "neck", "position", y=-0.4)
    curve(anim, "head", "rotation", x=-4 + wave(0.3, RUN, 0.1))
    curve(anim, "tail", "rotation", x=-35 + wave(5, RUN, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-20 + wave(3, RUN, -0.2))


def breathe(mob):
    """The barrel widens and settles, one breath; the parts on it keep their size and place."""
    anim = mob.animation("breathe", 3.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0), y=1.002 + wave(0.002, 3.0))


def sway(mob):
    """Standing at ease: the head drifts to one side and the other, the ears after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(5, 8.0))
    for ear, sign in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", z=wave(3 * sign, 8.0, -0.05))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def gestures(mob):
    """An ear flicks back and returns; the tail swishes out to one side and returns."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, -18, 0.35), z=flick(0.03, 12 * sign, 0.35))
    anim = mob.animation("tail_swish", 1.1, "once")
    curve(anim, "tail", "rotation", z=flick(0.05, 26, 0.95))


GRAZING = (1.35, 2.75)   # the loop section: one tug at the grass


def graze(mob):
    """The neck slides out of the chest and down in one slope from the withers; the loop section: the head tugs once.
    Only neck and head move, so it plays over the walk."""
    anim = mob.animation("graze", 4.05, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.1, POSE["graze"], ease="in_out", lag=LATE)
    t.hold(until=GRAZING[1] + 0.1, lag={})
    t.at(3.95, REST, ease="in_out", lag=LATE)
    start, tug = GRAZING[0], GRAZING[1] - GRAZING[0]
    t.add("head", "rotation", x=Curve(lambda s: 6 * np.sin(np.pi * np.clip((np.asarray(s) - start) / tug, 0, 1)) ** 2))
    t.write()


ASLEEP = (4.0, 8.0)   # the sleep's loop section: one slow breath


def sleep(mob):
    """Lies down as cattle do, front knees first, then the hind end, the head last (the way in); asleep on the belly with
    the chin on the ground, one slow breath (the loop section); the head comes up, then up hind end first, the
    forelegs after it (the card's hurry stretch)."""
    anim = mob.animation("sleep", 13.0, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.1, POSE["kneel"], lag=LATE)
    t.at(2.3, POSE["lying_awake"], lag=LATE)
    t.hold(until=2.6, lag={})
    t.at(3.8, POSE["lying"], lag=LATE)
    t.hold(until=ASLEEP[1] + 0.2, lag={})
    t.at(9.2, POSE["lying_awake"], lag=LATE)
    t.hold(until=10.2, lag={})
    t.at(11.4, POSE["kneel"], ease="in_out", lag=LATE)
    t.at(12.8, REST, ease="in_out", lag=LATE)
    breath = ASLEEP[1] - ASLEEP[0]
    t.add("body", "position", y=Curve(lambda s: 0.25 * np.sin(np.pi * np.clip((np.asarray(s) - ASLEEP[0]) / breath, 0, 1)) ** 2))
    t.write()
