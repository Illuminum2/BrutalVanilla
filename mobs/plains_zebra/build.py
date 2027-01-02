"""The plains zebra: the main model (the adult stallion) and its foal.

Size: card 2.3 x 1.4 x 0.6 blocks: the body 22 long and 10 wide, 22 high at the withers, about 32 at the ears. The head
is carried low and relaxed, in front of the withers rather than over them (note 4).

Approach: blocky, as the style guide asks, and one build for the whole horse family (horse, donkey, mule, plains
zebra): two body boxes on one back line, one neck box with the mane on its crest, a skull and a muzzle, one-joint legs a
texel in from the body's sides and two from its ends. Only the numbers in SHAPES and GAITS, the coats and the extra
clips differ. The stripes, the black muzzle, the hooves and the black tail are painted; no box for them.

Part list (texels, w x h x l):
  body                chest 10x10x12, rump 10x9x10 (y 12..22 and 13..22: one back line)
    neck              6x12x6, rising from the chest's front, leaning forward 50 degrees; 5 rows more inside the chest,
                      which the grazing neck slides out of it; on its crest the erect mane, 2 wide, 2 proud (the foal's 1)
      head            skull 6x6x8, 30 degrees nose-down (lean 50, tilt 20), the forelock ending the mane between the ears
        muzzle        4x5x4 in front of the skull, flush with its bottom
        ear_right/left       2x4x1, standing up from the skull's top, splayed 10 degrees out
    front_leg_right/left     3x9x3, the top 4 inside the chest; front_shin 3x7x3, the knee at y 7
    hind_leg_right/left      3x8x3, the top 4 inside the rump; hind_shin 3x9x3, the hock at y 9
    tail              a stick 2x8x1 with the tuft 2x4x2 at its end
  18 boxes in 14 groups.

Proportions against the body length 22: head 12 (0.55), neck 12, leg under the chest 12 (0.55; a real plains zebra about
0.55 to 0.6). The foal is as high on a shorter body with a shorter neck and a longer head; the game scales it.

Face (front of the skull, 6 wide x 6 high, top row first; E eye on the side, M muzzle in front):
  . . . . . .   ears behind the top row's outer texels, the mane's end between them
  E . . . . E   eyes on the skull's sides, one texel below its top
  . M M M M .   muzzle 4 wide, flush with the skull's bottom
  . M M M M .
  . M M M M .
  . M M M M .
"""

ID = "plains_zebra"

# Each form's boxes as (w, h, l). top: the back; front: the chest's front; neck: width, length showing, depth, its foot
# at neck_base, `inside` and `mane_inside` rows more below it; mane: how far it stands proud; lean, tilt: the neck's and
# the head's pitch at rest; ear_turn: back and out; legs: (size with the hidden top, front z, joint height); graze and
# sleeping: the neck's and the head's turn and the neck's shift (up, forward -); tail_lying: the tail's turn lying down.
SHAPES = {
    None: dict(top=22, front=-12, chest=(10, 10, 12), rump=(10, 9, 10),
               neck=(6, 12, 6), neck_base=18, inside=5, mane=2, mane_inside=3, lean=-50, tilt=20,
               skull=(6, 6, 8), muzzle=(4, 5, 4), muzzle_tip=0, jaw=False, ear=(2, 4, 1), ear_turn=(22, 10),
               leg_x=1, front_leg=((3, 16, 3), -10, 7), hind_leg=((3, 17, 3), 5, 9),
               tail=(2, 8, 1), tuft=(2, 4, 2), tail_lift=-12,
               graze=(-65, 20, (-5.1, 0.1)), sleeping=(-42, 70, (-3.5, -0.1)), tail_lying=-20),
    # The foal: a shorter body and neck and a bigger head on the same legs.
    "young": dict(top=22, front=-11, chest=(10, 10, 11), rump=(10, 9, 9),
                  neck=(6, 11, 6), neck_base=18, inside=5, mane=1, mane_inside=2, lean=-50, tilt=20,
                  skull=(6, 6, 9), muzzle=(4, 5, 5), muzzle_tip=0, jaw=False, ear=(2, 4, 1), ear_turn=(22, 10),
                  leg_x=1, front_leg=((3, 16, 3), -9, 7), hind_leg=((3, 17, 3), 4, 9),
                  tail=(2, 8, 1), tuft=(2, 4, 2), tail_lift=-12,
                  graze=(-63, 18, (-3.9, -0.3)), sleeping=(-46, 74, (-2.8, -0.1)), tail_lying=-20),
}
# Each gait's length in seconds, the legs' swing and the hoof's lift.
GAITS = {"walk": (1.0, 20.7, 1.5), "run": (0.4, 26, 1.5)}


# --- the horse family's model: the same code for horse, donkey, mule and plains zebra, which differ in SHAPES,
# GAITS, their coats and their extra clips. A change here belongs in all four files. ---------------------------

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


def jointed_leg(name, shape):
    """The right leg: a thigh box and a shin box end to end, both the same width and depth.

    A knee folds back about the leg's front edge, a hock folds forward about its back edge, so the shin's far top
    corner turns up into the thigh and no corner ever stands out of the leg."""
    (w, h, d), z, joint = shape[f"{name}_leg"]
    x = shape["leg_x"]
    leg = Part(f"{name}_leg_right", pivot=(x + 1, h, z + d // 2))
    leg.add(Box(f"{name}_leg_right", (w, h - joint, d))).at((x, joint, z))
    shin = leg.add(Part(f"{name}_shin_right", pivot=(x + 1, joint, z if name == "front" else z + d)))
    shin.add(Box(f"{name}_shin_right", (w, joint, d))).at((x, 0, z))
    return leg


def neck_and_head(shape):
    """The neck with the mane on its crest, set out upright and leaned forward about the middle of its base: its
    lower rows stay hidden in the chest until it slides out to graze. On it the head: skull, muzzle, forelock, ears."""
    w, length, d = shape["neck"]
    base, inside, proud = shape["neck_base"], shape["inside"], shape["mane"]
    z, end = shape["front"] + 1, base + length
    crest = z + d
    neck = Part("neck", pivot=(0, base + 2, z + d // 2), rotation=(shape["lean"], 0, 0))
    neck.add(Box("neck", (w, length + inside, d))).at((-w // 2, base - inside, z))
    neck.add(Box("mane", (2, length + shape["mane_inside"], proud + 1))).at((-1, base - shape["mane_inside"], crest - 1))

    skull_w, skull_h, skull_l = shape["skull"]
    bottom, face = end - skull_h // 2, crest - 1 - skull_l
    top = bottom + skull_h
    head = neck.add(Part("head", pivot=(0, end, z + 2), rotation=(shape["tilt"], 0, 0)))
    head.add(Box("skull", (skull_w, skull_h, skull_l))).at((-skull_w // 2, bottom, face))
    head.add(Box("forelock", (2, top + 1 - end, proud + 2))).at((-1, end, crest - 2))   # the mane's line on over the poll

    muzzle_w, muzzle_h, muzzle_l = shape["muzzle"]
    muzzle = head.add(Part("muzzle", pivot=(0, bottom + muzzle_h, face), rotation=(shape["muzzle_tip"], 0, 0)))
    muzzle.add(Box("muzzle", (muzzle_w, muzzle_h, muzzle_l))).at((-muzzle_w // 2, bottom, face - muzzle_l))
    if shape["jaw"]:
        jaw = muzzle.add(Part("jaw", pivot=(0, bottom, face)))
        jaw.add(Box("jaw", (muzzle_w, 1, muzzle_l))).at((-muzzle_w // 2, bottom - 1, face - muzzle_l))

    tip, splay = shape["ear_turn"]
    ear = head.add(Part("ear_right", pivot=(2, top - 1, crest - 3), rotation=(tip, 0, -splay)))
    ear.add(Box("ear_right", shape["ear"])).at((1, top - 1, crest - 3))   # one row inside the skull's top
    head.add(mirror(ear))
    return neck


def tail_of(shape, back):
    """The tail from the back's height: long hair in two parts (horse, mule), or a stick with a tuft (donkey, zebra)."""
    root = shape["top"] - 1
    if "tuft" in shape:
        (w, stick, d), (tuft_w, tuft_h, tuft_d) = shape["tail"], shape["tuft"]
        tail = Part("tail", pivot=(0, root, back), rotation=(shape["tail_lift"], 0, 0))
        tail.add(Box("tail", (w, stick, d))).at((-w // 2, root - stick, back))
        tail.add(Box("tuft", (tuft_w, tuft_h, tuft_d))).at((-tuft_w // 2, root - stick - tuft_h, back))
        return tail
    w, length, d = shape["tail"]
    low = length // 2
    tail = Part("tail", pivot=(0, root, back), rotation=(shape["tail_lift"], 0, 0))
    tail.add(Box("tail", (w, length - low, d))).at((-w // 2, root + 1 - length + low, back - 1))
    end = tail.add(Part("tail_end", pivot=(0, root + 1 - length + low, back)))
    end.add(Box("tail_end", (w, low, d))).at((-w // 2, root + 1 - length, back - 1))
    return tail


def build(form=None):
    """The main model (the adult) or the form "young" (the foal), every coat of the card as a texture."""
    shape = SHAPES[form]
    mob = Model(ID)
    body = mob.add(Part("body", pivot=(0, shape["top"] - shape["chest"][1] // 2, 0)))
    z = shape["front"]
    for name in ("chest", "rump"):          # one width and one back line
        w, h, l = shape[name]
        body.add(Box(name, (w, h, l))).at((-w // 2, shape["top"] - h, z))
        z += l
    body.add(neck_and_head(shape))
    for name in ("front", "hind"):
        leg = jointed_leg(name, shape)
        body.add(leg)
        body.add(mirror(leg))
    body.add(tail_of(shape, z))

    POSE.clear()
    POSE.update(poses(shape))
    for animate in CLIPS:
        animate(mob)

    name = ID if form is None else f"{ID}_{form}"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# Touchdown and duty factor per leg: the lateral-sequence walk, the trot on diagonal pairs, the gallop with the hind
# pair landing first. The left hind leads in all three, so the legs agree while the game fades from one to the next.
WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
TROT = {"hind_left": (0.0, 0.42), "fore_right": (0.0, 0.42), "hind_right": (0.5, 0.42), "fore_left": (0.5, 0.42)}
GALLOP = {"hind_left": (0.0, 0.26), "hind_right": (0.1, 0.26), "fore_left": (0.4, 0.26), "fore_right": (0.5, 0.26)}
THIGH_SHARE = 0.4   # how much of a joint's bend the thigh gives way against it
INSET = 0.1         # texels the legs stand in from the flanks while it goes
SET_IN = {"front": 0.7, "hind": -0.4}   # and in from the body's ends, so a leg swung out stays behind the breast or buttock
EARS = ("ear_right", "ear_left")
LATE = {"ear_right": 0.06, "ear_left": 0.06, "tail": 0.08, "tail_end": 0.09}
CLOSE = {"rotation": 0.1, "position": 0.01}   # loop sections close within check's limits


def both(front, hind, front_shin=rot(0), hind_shin=rot(0)):
    """Both sides' legs from the right ones."""
    right = Pose(front_leg_right=front, hind_leg_right=hind, front_shin_right=front_shin, hind_shin_right=hind_shin)
    return right | right.mirrored()


def tail_turn(shape, x):
    """The tail turned by x about its root; long hair bends the rest of the way at its middle."""
    return Pose(tail=rot(x)) if "tuft" in shape else Pose(tail=rot(x * 0.7), tail_end=rot(x * 0.3))


def poses(shape):
    """The poses from a form's own measures. On body, neck and head +x lifts the nose; on a leg +x swings the hoof
    forward; on an ear +x tips it back."""
    (fore_w, fore_h, fore_d), fore_z, knee = shape["front_leg"]
    (hind_w, hind_h, hind_d), hind_z, hock = shape["hind_leg"]
    shoulder, hips = (fore_h, fore_z + fore_d // 2), (hind_h, hind_z + hind_d // 2)   # y, z of the legs' pivots
    top, half = shape["top"], shape["chest"][0] // 2
    belly = top - shape["chest"][1]
    back = shape["front"] + shape["chest"][2] + shape["rump"][2]
    down = belly - 0.2                                  # lying: the belly on the ground
    heel = (top - shape["rump"][1], back)               # the rump's lower back edge, which sitting up turns about
    out = half - shape["leg_x"] - hind_w + 0.6          # the lying hind legs, half a texel out of the flank
    held = lambda key: dict(zip(("neck", "head"), (rot(shape[key][0]) + pos(0, *shape[key][2]), rot(shape[key][1]))))

    def lay(pitch, joint, to, angle, x=0.0):
        """A leg's turn and shift that bring its pivot to the height and depth `to` in the world and hang it at `angle`,
        while the lying body is pitched about its heel."""
        a = np.radians(-pitch)
        dy, dz = to[0] + down - heel[0], to[1] - heel[1]
        y = np.cos(a) * dy - np.sin(a) * dz + heel[0] - joint[0]
        z = np.sin(a) * dy + np.cos(a) * dz + heel[1] - joint[1]
        return rot(angle - pitch) + pos(x, y, z)

    def carried(pitch, joint):
        """Where a leg's pivot is when the lying body is pitched about its heel."""
        a = np.radians(pitch)
        dy, dz = joint[0] - heel[0], joint[1] - heel[1]
        return np.cos(a) * dy - np.sin(a) * dz + heel[0] - down, np.sin(a) * dy + np.cos(a) * dz + heel[1]

    P = {"graze": Pose(**held("graze"))}
    # Down front end first: onto the knees, the shins flat behind them, the rump still high.
    lean = float(np.degrees(np.arcsin(knee / (hips[1] - shoulder[1]))))
    P["kneel"] = Pose(body=rot(-lean, about=(0, *hips)), neck=rot(8), head=rot(lean - 8)) | tail_turn(shape, lean / 2) | both(
        rot(lean + 8), rot(lean), front_shin=rot(-98))
    # On the belly. Forelegs: the thigh forward along the ground, the shin folded back inside it, only the knee looking
    # out of the chest. Hind legs: forward along the flank.
    flat = lambda d: 0.2 + d - d // 2
    knee_out = (flat(fore_d), shape["front"] - 1.5 + fore_h - knee)
    along = (flat(hind_d), min(max(hips[1], shape["front"] + 1 + hind_h), back - 1))   # the hoof stays beside the chest
    folded = rot(-180) + pos(0, 0, fore_d)
    P["lying_awake"] = Pose(body=pos(0, -down, 0), neck=rot(6), head=rot(2)) | tail_turn(shape, shape["tail_lying"]) | both(
        lay(0, shoulder, knee_out, 90, -0.3), lay(0, hips, along, 90, out), front_shin=folded)
    P["lying"] = P["lying_awake"] | Pose(**held("sleeping"))
    # Between the two the neck is deeper in the chest, half turned: its crest never rises over the back.
    turn, _, shift = shape["sleeping"]
    P["nodding"] = P["lying_awake"] | Pose(neck=rot(0.5 * turn) + pos(0, shift[0] - 2, shift[1]), head=rot(0.5 * shape["sleeping"][1]))
    # Up front end first, as every equid: the forelegs unfold with the hooves in front, then push the chest up, and the
    # rump rises last.
    pitch = 12
    height, z = carried(pitch, shoulder)
    P["push_up"] = P["lying_awake"] | Pose(body=rot(pitch, about=(0, *heel)) + pos(0, -down, 0), neck=rot(0), head=rot(0)) | tail_turn(
        shape, shape["tail_lying"] - pitch - 3) | both(
        rot(80 - pitch), lay(pitch, hips, along, 90, out), front_shin=rot(-80))
    pitch = 28
    height, z = carried(pitch, shoulder)
    straight = float(np.degrees(np.arccos(np.clip(height / fore_h, -1, 1))))
    P["sitting"] = P["lying_awake"] | Pose(body=rot(pitch, about=(0, *heel)) + pos(0, -down, 0), neck=rot(-8), head=rot(-4)) | tail_turn(
        shape, shape["tail_lying"] - pitch - 3) | both(
        rot(straight - pitch), lay(pitch, hips, along, 90, out))
    return P | extra_poses(shape, (0, *hips), (0, *shoulder))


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


def swing_tail(mob, anim, x=None, z=None):
    """The tail's turn; long hair adds a third of it at its middle, a little late."""
    curve(anim, "tail", "rotation", **{a: f for a, f in (("x", x), ("z", z)) if f is not None})
    if mob.part("tail").children[1:] and isinstance(mob.part("tail").children[1], Part):
        late = lambda f: Curve(lambda t: 0.35 * (f(np.asarray(t) - 0.05) - f(-0.05)) + 0.35 * f(-0.05))
        curve(anim, "tail_end", "rotation", **{a: late(f) for a, f in (("x", x), ("z", z)) if f is not None})


def walk(mob):
    """A calm four-beat walk; neck and head nod once a stride, ears and tail late."""
    length, swing, lift = GAITS["walk"]
    anim = mob.animation("walk", length, "loop")
    result = gait.walk(mob, anim, WALK, swing=swing, lift=lift, body=gait.body_motion(roll=1, pitch=0.6, heave=0.2, surge=0.2))
    bend_joints(anim, WALK, length, knee=36, hock=24)
    curve(anim, "neck", "rotation", x=wave(1.5, length, -0.1))
    curve(anim, "head", "rotation", x=wave(-1, length, -0.1))
    swing_tail(mob, anim, z=wave(4, length, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, length, -0.3))
    return result


def trot(mob):
    """Diagonal pairs, the head held steady, the tail carried a little out."""
    length, swing, lift = GAITS["trot"]
    anim = mob.animation("trot", length, "loop")
    result = gait.walk(mob, anim, TROT, swing=swing, lift=lift, body=gait.body_motion(roll=0.5))
    bend_joints(anim, TROT, length, knee=45, hock=30)
    curve(anim, "neck", "rotation", x=-3 + wave(1, length, -0.05))
    curve(anim, "head", "rotation", x=3 + wave(-1, length, -0.05))
    swing_tail(mob, anim, x=-12 + wave(3, length, -0.25))
    for ear in EARS:
        curve(anim, ear, "rotation", x=6 + wave(3, length, -0.3))
    return result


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
    """A gallop: the body rocks once a stride and the neck turns against it, so the head reaches forward and glides;
    the tail streams, the ears lie back."""
    length, swing, lift = GAITS["run"]
    anim = mob.animation("run", length, "loop")
    result = calm_gallop(mob, anim, GALLOP, length, wave(0.3, length, 0.35), body={"pitch": wave(2, length, 0.1)},
                         swing=swing, lift=lift)
    bend_joints(anim, GALLOP, length, knee=60, hock=40)
    curve(anim, "neck", "rotation", x=-14 + wave(-2.8, length, 0.1))
    curve(anim, "head", "rotation", x=6 + wave(0.6, length, 0.1))
    swing_tail(mob, anim, x=-32 + wave(5, length, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=26 + wave(3, length, -0.2))
    return result


def breathe(mob):
    """The barrel widens and settles, one breath; the parts on it keep their size and place."""
    anim = mob.animation("breathe", 2.5, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.003 + wave(0.003, 2.5))


def sway(mob):
    """At ease: the head drifts to one side and the other."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(5, 8.0))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(2, 8.0, 0.02))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def gestures(mob):
    """An ear flicks back and returns; the tail swishes out to one side and returns."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=flick(0.03, 25, 0.35), z=flick(0.03, 12 * sign, 0.35))
    anim = mob.animation("tail_swish", 1.1, "once")
    swing_tail(mob, anim, z=flick(0.05, 26, 0.95))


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


def lie_down(mob):
    """Down on the knees, the rump after them, the head last (the way in); asleep on the belly with the chin on the
    ground, one slow breath (the loop section); the head comes up, then up front end first (the card's hurry stretch)."""
    anim = mob.animation("sleep", 13.6, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)
    t.at(0, REST).at(1.1, POSE["kneel"], lag=LATE)
    t.at(2.3, POSE["lying_awake"], lag=LATE)
    t.hold(until=2.6, lag={})
    t.at(3.2, POSE["nodding"], ease="in", lag={})
    t.at(3.8, POSE["lying"], ease="out", lag=LATE)
    t.hold(until=ASLEEP[1] + 0.2, lag={})
    t.at(8.7, POSE["nodding"], ease="in", lag={})
    t.at(9.2, POSE["lying_awake"], ease="out", lag=LATE)
    t.hold(until=10.2, lag={})
    t.at(11.1, POSE["push_up"], ease="in_out", lag={})
    t.at(12.0, POSE["sitting"], ease="in_out", lag=LATE)
    t.at(13.3, REST, ease="in_out", lag=LATE)
    breath = ASLEEP[1] - ASLEEP[0]
    t.add("body", "position", y=Curve(lambda s: 0.25 * np.sin(np.pi * np.clip((np.asarray(s) - ASLEEP[0]) / breath, 0, 1)) ** 2))
    t.write()


# --- the zebra's own clips ---------------------------------------------------------------------

def extra_poses(shape, hips, shoulder):
    ears_forward = Pose(ear_right=rot(-14, 0, 20), ear_left=rot(-14, 0, -20))
    ears_droop = Pose(ear_right=rot(10, -12, -35), ear_left=rot(10, 12, 35))
    alert = Pose(neck=rot(16), head=rot(-8)) | tail_turn(shape, -30) | ears_forward
    # Dozing on its feet: the neck level with the back, the head low, the near hind leg relaxed with its hoof on the toe.
    doze = Pose(neck=rot(-36) + pos(0, -4, -2.5), head=rot(12), hind_leg_right=rot(-16), hind_shin_right=rot(12)) | ears_droop
    nodding = Pose(neck=rot(-18) + pos(0, -5.5, -2), head=rot(6), hind_leg_right=rot(-8), hind_shin_right=rot(6)) | ears_droop   # into the chest first
    return {"alert": alert, "nodding_off": nodding, "doze": doze}


def alert(mob):
    """Freezes: neck up, ears forward, tail out; holds still listening (the loop section), relaxes."""
    anim = mob.animation("alert", 4.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(0.4, POSE["alert"], ease="out", lag=LATE)
    t.hold(until=3.1, lag={})
    t.at(3.8, REST, ease="in_out", lag=LATE)
    t.write()


DOZING = (2.0, 6.0)   # the loop section: one slow breath


def sleep(mob):
    """Dozes on its feet, as zebras mostly do: head low, ears drooping, one slow breath (the loop section); then the
    head comes up."""
    anim = mob.animation("sleep", 8.0, "once")
    t = Timeline(anim, tolerance=CLOSE)
    t.at(0, REST).at(1.1, POSE["nodding_off"], ease="in", lag={}).at(1.8, POSE["doze"], ease="out", lag=LATE)
    t.hold(until=DOZING[1] + 0.2, lag={})
    t.at(6.8, POSE["nodding_off"], ease="in", lag={}).at(7.8, REST, ease="out", lag=LATE)
    breath = DOZING[1] - DOZING[0]
    rise = Curve(lambda s: np.sin(np.pi * np.clip((np.asarray(s) - DOZING[0]) / breath, 0, 1)) ** 2)
    t.add("body", "scale", x=0.02 * rise)
    t.add("neck", "rotation", x=1.5 * rise)
    t.write()


# The shared trot is planned for the zebra; it dozes standing (behaviour.md), so the shared lying down stays unused.
CLIPS = (walk, run, breathe, sway, gestures, graze, alert, sleep)
POSES = poses(SHAPES[None])   # the main model's, for preview --pose and measure --pose
