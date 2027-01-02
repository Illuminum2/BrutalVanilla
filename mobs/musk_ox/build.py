"""The musk ox: the main model, the bull.

Size: card 2.2 x 1.3 x 0.9 blocks -> about 35 long, 21 high, 14 wide texels (without horns).
Real bulls are 200-250 cm long and 1.1-1.5 m at the withers (Wikipedia); against the bison
(3 m -> 42 texels, 1.88 m -> 29) the card fits: 21 / 29 = 0.72 against 1.35 / 1.88 = 0.72.

Part list (texels, w x h x l):
  body              chest 14x14x12, 21 high at the shoulders, and rump 14x12x13, the back 19 high
    neck            the woolly neck 10x10x12, sloping 20 degrees down from the shoulders to the boss, its
                    hind half hidden in the chest; it carries the head
      head          skull 8x8x7, muzzle 6x5x3
        boss_right/left   5x2x5 each, over the forehead a texel past the face, parted by a groove of 2 and
                          sloping 8 degrees down to the horn
        horn_right/left   three boxes each, 2x5x3, 2x4x2 and 1x3x1: a chain that lies down the cheek
                          behind the eye, then curves forward, out and up to a dark point beside the muzzle
        beard       plane 6x4 hanging under the skull: the throat hair
    skirt_right/left  planes 0x4x24 hanging from the body's lower side edges, flared out 10 degrees
    front_leg_right/left, hind_leg_right/left  4x9x4 each
  No tail and no ears: both are hidden in the coat (behaviour.md).

Proportion sheet (against the body length 26: chest and rump 24, the neck's 2 in front):
  head 10 long (skull + muzzle) = 0.38; cow 6/18 = 0.33, bison 11/30 = 0.37
  leg 7 visible under the body = 0.27, 3 of it below the skirt; bison 11/30 = 0.37, cow 0.67:
    short legs, mostly hidden in hair
  shoulder top 21, rump top 19: a low hump; bison 29 against 23
  head top 18 (the boss), below the shoulders; the muzzle's bottom 9, at the chest's lower third
  closest mobs: bison (23 boxes, legs 6x6 and 4x6, head/body 0.37), wild boar (14 boxes, 0.47)

Signature features: the hair skirt nearly to the ground, the broad boss with the horns sweeping
down the cheeks and hooking forward, the boxy body with a low shoulder hump on short pale legs.

Face (front of the skull, 8 wide x 8 high, top row first; B boss above, E eye, M muzzle, h horn beside):
  B B B B B . . B B B B B   y 17   the boss, x -6..6 parted at x -1..1, y 16..18, over the skull's front 5
  h . . . . . . . . h       y 15   the horns beside the skull behind the eye, down to y 11, the points
                                   at about x 6..7, y 11..13, z -23
    E . . . . . . E         y 14   eyes at x -4 and 3 (columns 0 and 7), the skull's front corners
    . M M M M M M .         y 13   muzzle 6 wide, rows y 9..13, 3 long; nostrils on its front at y 12
    . M M M M M M .         ...
    . M M M M M M .         y 9
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# The body per form (texels, w x h x l). belly: the body's underside; front: the chest's front face;
# face: the skull's front; skull_up: the skull's underside above the belly. The chest stands higher than the
# rump: the low hump over the shoulders.
# neck_at: the neck's pivot above the ground, and the neck's texels above and in front of it.
# boss: a half's size, its inner edge and back from the middle and its slope; None: the form has none.
# horn: its segments from root to point as (size, turn on the one above); horn_at: the root's inner back
# edge, its y from the skull's top.
BULL = dict(pivot=(0, 13, -1), chest=(14, 14, 12), rump=(14, 12, 13), belly=7, front=-12, face=-20, skull_up=2,
            skull=(8, 8, 7), muzzle=(6, 5, 3), boss=((5, 2, 5), (1, -17), -8), horn_at=(4, 0, -16),
            horn=(((2, 5, 3), (4, 0, 9)), ((2, 4, 2), (62, 3, 12)), ((1, 3, 1), (48, 3, 14))),
            leg=(4, 9, 4), beard=(6, 4), skirt=4, skirt_flare=10, neck=(10, 10, 12), neck_at=(16, 2, 4))
# The cow: shorter and narrower (real cows 135-200 cm long against the bull's 200-250 cm), on the
# same legs so every pose fits both; thinner horns from a small boss, with hair between its halves.
COW = {**BULL, **dict(chest=(12, 13, 11), rump=(12, 11, 12),
                      boss=((3, 2, 3), (2, -16), -12), horn_at=(4, 0, -16),
                      horn=(((1, 5, 2), (4, 0, 10)), ((1, 4, 1), (62, 3, 12)), ((1, 2, 1), (45, 3, 14))),
                      neck=(10, 9, 10), neck_at=(15, 2, 3), beard=(4, 3))}
# The calf of a few months: shoulders 13 high (0.62 of the bull's 21), body 14 long (0.54) and 8 wide;
# a larger head for its body (7 of 14 long against the bull's 10 of 26), more leg showing (the skirt
# 2 long, the short coat), horn buds of 2 texels leaning out, no boss. Its legs are 7 long against 9, so its
# poses are the bull's at 7/9 (poses()).
CALF = dict(pivot=(0, 9, -1), chest=(8, 8, 7), rump=(8, 7, 8), belly=5, front=-7, face=-12, skull_up=1,
            skull=(6, 6, 5), muzzle=(4, 3, 2), boss=None, horn_at=(2, 1, -8),
            horn=(((1, 2, 1), (0, 0, 25)),),
            leg=(2, 7, 2), beard=(4, 2), skirt=2, skirt_flare=10, neck=(6, 5, 7), neck_at=(11, 0, 3))
BODY = {None: BULL, "female": COW, "young": CALF}
NECK_LEAN = -20   # the woolly neck slopes down from the shoulders to the head; its hind half hides in the chest
COATS = (None, "winter", "moult", "summer")   # round the year; texture.SEASON shifts each

# Poses (offsets from rest). On the head +x rotation lifts the nose, -y turns it to the mob's right;
# on a part hanging below its pivot (legs, beard) +x swings the lower end forward; on the skirts +z
# (right) and -z (left) flare the lower edge out.
LATE = {"beard": 0.1, "skirt_right": 0.12, "skirt_left": 0.12}


CLEAR = 0.4    # texels the folded legs lie above the underside of the body, hidden in it
BELLY = 0.2    # the lying body's height, room for the skirts spread on the ground


def flare(angle):
    """Both skirts flared out by `angle` degrees more than at rest."""
    return Pose(skirt_right=rot(0, 0, angle), skirt_left=rot(0, 0, -angle))


def poses(k=1.0, hips=(0, 9, 9), kneel=17, nose=-12, belly=7, thick=4):
    """The poses for a model whose legs are k times the bull's (every move in texels times k), with
    its hind hips (kneeling turns the body about them), its kneeling angle (kneel_angle) and how far the
    head tips on the neck to graze; belly: the height of its underside, thick: its legs' depth."""
    def at(x, y, z):
        return pos(x * k, y * k, z * k)

    # The threat: head low; it rubs the gland in front of the eye down the right foreleg, then the
    # left forefoot paws.
    threat = Pose(neck=rot(-10) + at(0, -1, -1), head=rot(-6), beard=rot(15))
    # Lying down and getting up as cattle do (behaviour.md): down onto the folded forelegs first,
    # the hind end still up (kneeling); getting up the other way round, hind end first. The skirts
    # flare out so they do not sink into the ground; lying, they spread on it around the body.
    look_down = Pose(neck=rot(-6), head=rot(-6))
    kneeling = Pose(body=rot(-kneel, about=hips), front_leg_right=rot(-80), front_leg_left=rot(-80),
                    hind_leg_right=rot(kneel), hind_leg_left=rot(kneel), head=rot(14), beard=rot(65)) | flare(68)
    fold = pos(0, thick / 2 + belly - hips[1] + CLEAR, 0)
    lying = Pose(body=pos(0, BELLY - belly, 0), front_leg_right=rot(-90) + fold, front_leg_left=rot(-90) + fold,
                 hind_leg_right=rot(90) + fold, hind_leg_left=rot(90) + fold, beard=rot(80)) | flare(79)
    return {
        # Graze: the neck slides out of the chest down its own slope, its hidden half filling the way,
        # and the head tips a little further, the muzzle on the grass ahead of the forelegs.
        "grazing": Pose(neck=rot(-25) + at(0, -2.5, -3), head=rot(nose), beard=rot(45)),
        "look_down": look_down,
        "knees_bend": look_down | Pose(front_leg_right=rot(-40), front_leg_left=rot(-40)),
        "kneel": kneeling,
        "hocks": Pose(hind_leg_right=rot(60), hind_leg_left=rot(60)),
        "lying": lying,
        "sleeping": lying | Pose(neck=rot(-7) + at(0, -0.5, -0.5), head=rot(7)),     # the chin on the ground
        "front_up": Pose(front_leg_right=rot(-25), front_leg_left=rot(-45), head=rot(6)),
        "threat": threat,
        "rub": threat | Pose(neck=rot(-17, -8, 0) + at(0.5, -2, -2), head=rot(-10, -16, 0), beard=rot(50)),
        "paw_up": threat | Pose(front_leg_left=rot(-6) + at(0, 1, 0)),
        "paw_back": threat | Pose(front_leg_left=rot(-20) + at(0, 0.4, 0)),
        # Attack: the horns dip, then the head drives forward on the neck and hooks up. Body and legs
        # stay the gait's, so it plays over standing or any gait; the game carries the mob forward.
        "butt_low": threat | Pose(neck=rot(-14) + at(0, -1.5, -1), head=rot(-10)),
        "hook": threat | Pose(neck=rot(6) + at(0, -0.5, -3), head=rot(12), beard=rot(-10)),
    }


POSES = poses()   # the bull's, for preview --pose and measure --pose


def fit(mob):
    """The poses for the model being built: its scale against the bull, its hips and kneeling angle."""
    k = scale(mob)
    _, y, z = mob.part("hind_leg_right").pivot
    chest = next(b for b in mob.boxes() if b.name == "chest")
    return poses(k, (0, y, z), kneel_angle(mob, (0, y, z)), -12 if k == 1 else -4,      # the calf's jaw is nearer its forelegs
                 chest.from_[1], BODY["young" if k < 1 else None]["leg"][2])


def kneel_angle(mob, hips):
    """The steepest kneel, at most 20 degrees, that keeps the chest's lower front edge 0.75 texel
    above the ground (the bull's: 17 degrees)."""
    chest = next(b for b in mob.boxes() if b.name == "chest")
    dy, dz = chest.from_[1] - hips[1], chest.from_[2] - hips[2]
    for angle in range(20, 4, -1):
        a = np.radians(angle)
        if hips[1] + dy * np.cos(a) + dz * np.sin(a) >= 0.75:
            return angle
    return 5


def leg(name, size, hip, end, belly):
    part = Part(name)
    inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end and side
    box = part.add(Box(name, size)).attach(hip, "bottom", align=["right", end], inset=size[1] - belly,
                                           offset={**inward, "left": 1})
    part.pivot = box.point("top")
    return part


def build(form=None):
    """The main model (the bull), or a form: "female" (the cow: smaller, thin horns, a small boss) or
    "young" (the calf: small, leggy, a large head, horn buds, a short coat). Every model has the
    moult coat as textures."""
    mob = Model("musk_ox")
    size = BODY[form]
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l) = size["chest"], size["rump"]
    (skull_w, skull_h, skull_l), belly, front = size["skull"], size["belly"], size["front"]

    body = mob.add(Part("body", pivot=size["pivot"]))
    chest = body.add(Box("chest", size["chest"])).at((-chest_w // 2, belly, front))
    rump = body.add(Box("rump", size["rump"])).at((-rump_w // 2, belly, front - 1 + chest_l))

    # the woolly neck slopes from the shoulders down to the head and carries it; its hind half is
    # hidden in the chest and comes out when the neck slides down to graze or forward in the attack
    (neck_w, neck_h, neck_l), (neck_y, above, ahead) = size["neck"], size["neck_at"]
    neck = body.add(Part("neck", pivot=(0, neck_y, front)))
    wool = neck.add(Part("neck_wool", pivot=neck.pivot, rotation=(NECK_LEAN, 0, 0)))
    wool.add(Box("neck", size["neck"])).at((-neck_w // 2, neck_y + above - neck_h, front - ahead))

    # the head hangs low on the neck's front, its pivot a texel inside the neck
    skull_back = size["face"] + skull_l
    head = neck.add(Part("head", pivot=(0, belly + size["skull_up"] + skull_h * 5 // 8, skull_back)))
    skull = head.add(Box("skull", size["skull"])).at((-skull_w // 2, belly + size["skull_up"], size["face"]))
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    skull_top = skull.to[1]
    if size["boss"]:
        # two halves parted down the middle, each sloping down to the horn that grows from its end
        (boss_w, boss_h, boss_l), (boss_x, boss_z), slope = size["boss"]
        boss = Part("boss_right", pivot=(boss_x, skull_top, boss_z), rotation=(0, 0, slope))
        boss.add(Box("boss_right", (boss_w, boss_h, boss_l))).at((boss_x, skull_top - 1, boss_z - boss_l + 1))
        head.add(mirror(head.add(boss)))
    head.add(mirror(head.add(horn(size, skull_top))))
    beard_w, beard_h = size["beard"]
    beard = head.add(Part("beard"))
    plane = beard.add(Box("beard", (beard_w, beard_h, 0))).attach(skull, "bottom", align=["back"], offset={"front": 2})
    beard.pivot = plane.point("top")

    # the hair skirt: a plane along each lower side edge of the body, flared out a little
    length = chest_l + rump_l - 1
    skirt = body.add(Part("skirt_right", rotation=(0, 0, size["skirt_flare"])))
    plane = skirt.add(Box("skirt_right", (0, size["skirt"], length))).at((chest_w // 2, belly - size["skirt"], front))
    skirt.pivot = plane.point("top")
    body.add(mirror(skirt))

    for name, hip, end in (("front_leg", chest, "front"), ("hind_leg", rump, "back")):
        right = body.add(leg(f"{name}_right", size["leg"], hip, end, belly))
        body.add(mirror(right))

    for animate in (walk, run, breathe, sway, graze, warn, attack, sleep):
        animate(mob)
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def horn(size, skull_top):
    """The right horn (size's horn, from the root to the point): a chain of parts, each hanging from the one
    above and turned further forward and out about its lower inner back edge, so the outer curve runs on
    without a gap or a step."""
    x, up, back = size["horn_at"]
    y, root, parent = skull_top + up, None, None
    for i, ((w, h, l), turn) in enumerate(size["horn"], 1):
        part = Part("horn_right" if root is None else f"horn_{i}_right", pivot=(x, y, back), rotation=turn)
        part.add(Box(f"horn_{i}_right", (w, h, l))).at((x, y - h, back - l))
        root = root or part
        if parent is not None:
            parent.add(part)
        parent, y = part, y - h
    return root


def scale(mob):
    """The model's legs against the bull's: 1 for the bull and the cow, 7/9 for the calf."""
    return mob.part("front_leg_right").pivot[1] / BULL["leg"][1]


# Transverse gallop (behaviour.md, Gait): hind feet close together, then the fore feet, a flight.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.37    # seconds a gallop stride: with swing 42, near the plan's 9 blocks/s (#253)


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait): the head nods after each forefoot, the
    skirts swing late and small."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * scale(mob), surge=0.3 * scale(mob)))
    curve(anim, "head", "rotation", x=wave(1.5, 1.0, -0.1), y=wave(2, 1.0, -0.05))
    curve(anim, "beard", "rotation", x=wave(7, 1.0, -0.25))
    curve(anim, "skirt_right", "rotation", z=wave(4, 1.0, -0.3))
    curve(anim, "skirt_left", "rotation", z=wave(4, 1.0, -0.35))


def run(mob):
    """The gallop for fleeing, chasing and the charge's rush: head low and level, the skirts flaring
    out and flapping, the beard streaming back."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=42, body=gait.body_motion(heave=wave(0.4 * scale(mob), RUN, 0.3)))   # pitch sinks a forefoot (run.md)
    curve(anim, "neck", "rotation", x=-6)
    curve(anim, "head", "rotation", x=-1 + wave(-2, RUN, 0.05))        # one slow nod a stride
    curve(anim, "beard", "rotation", x=30 + wave(8, RUN, -0.25))
    curve(anim, "skirt_right", "rotation", z=12 + wave(7, RUN, -0.3))
    curve(anim, "skirt_left", "rotation", z=-12 - wave(7, RUN, -0.35))


def breathe(mob):
    """Breathing while it stands: the barrel widens by up to 2 %, one breath in 2 s (0.28 texel on
    the 14 wide body); the parts hanging from it keep their size and place."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.0))


def sway(mob):
    """Standing at ease: the head drifts slowly a little to each side and nods, the beard after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 8.0, 0.1), y=wave(5, 8.0))
    curve(anim, "beard", "rotation", x=wave(2, 8.0, 0.05))


def graze(mob):
    """Head down to the grass, one slow tug at the grass (the loop section, 1.35 to 2.75 s), then
    up again. Only head, neck and beard move, so it plays over the walk."""
    p = fit(mob)
    anim = mob.animation("graze", 4.05, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.0, p["grazing"], ease="in_out", lag={"beard": 0.15})
    t.hold(until=2.95, lag={})
    t.at(3.85, REST, ease="in_out", lag={"beard": 0.15})
    chewing = (1.15, 2.95)
    t.add("head", "rotation", x=between(wave(3, 1.4), *chewing))
    t.add("beard", "rotation", x=between(wave(4, 1.4, -0.1), *chewing))
    t.write()


def warn(mob):
    """The threat (the loop section, 0.5 to 3.0 s): head low, it rubs its face down the right foreleg,
    then the left forefoot paws once; then back to rest."""
    p = fit(mob)
    anim = mob.animation("warn", 3.75, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_right"))
    t.at(0, REST).at(0.5, p["threat"], ease="in_out")   # no lag: the beard is there when the loop section starts
    t.at(1.05, p["rub"], lag={})
    t.at(1.6, p["threat"])
    t.at(1.95, p["paw_up"]).at(2.35, p["paw_back"], ease="in").at(2.7, p["paw_up"])
    t.at(3.0, p["threat"])
    t.at(3.6, REST, ease="in_out", lag=LATE)
    t.write()


def attack(mob):
    """The hit, a butt of head and neck alone: the horns drop, then drive forward and hook up."""
    p = fit(mob)
    anim = mob.animation("attack", 1.5, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.2, p["butt_low"], ease="in_out")
    t.at(0.5, p["hook"], ease="in", lag=LATE)                      # explodes forward, the head hooks up
    t.hold(until=0.7, lag={})
    t.at(1.3, REST, ease="in_out", lag=LATE)
    t.write()


def lie_down(t, start: float, p) -> float:
    """Add lying down from `start`: a look at the spot, down onto the knees, then the hind end;
    returns when it lies on its chest."""
    t.at(start + 0.4, p["look_down"], lag={})
    t.at(start + 0.8, p["knees_bend"], lag={})
    t.at(start + 1.5, p["kneel"], ease="in", lag=LATE)          # drops onto the knees
    t.hold(until=start + 1.8, lag={})
    t.at(start + 2.1, p["kneel"] | p["hocks"], lag={})
    t.at(start + 2.7, p["lying"], ease="in", lag=LATE)          # the hind end sinks heavily
    return start + 2.7


def get_up(t, start: float, p) -> float:
    """Add getting up from `start` (lying): hind end first while it still kneels, then the front,
    the forelegs one after the other. Returns when it stands."""
    t.at(start + 1.1, p["kneel"] | p["hocks"], ease="in_out", lag=LATE)
    t.at(start + 1.6, p["kneel"], ease="in_out")
    t.hold(until=start + 2.0, lag={})
    t.at(start + 3.0, p["front_up"], ease="in_out", lag={**LATE, "front_leg_right": 0.25, "front_leg_left": 0.3})
    t.at(start + 3.6, REST, ease="in_out", lag={"front_leg_left": 0.2})
    return start + 3.8


def sleep(mob):
    """Lies down as cattle do, sleeps on its folded legs breathing slowly (the loop section, 4.0 to
    8.0 s: one breath), wakes and looks round, gets up (the hurry stretch) and shakes."""
    p = fit(mob)
    anim = mob.animation("sleep", 16.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST)
    lying = lie_down(t, 0, p)
    t.at(lying + 0.6, p["sleeping"], lag=LATE)
    t.hold(until=8.4, lag={})                                          # asleep
    t.at(9.2, p["lying"] | Pose(head=rot(6)), lag={})                       # wakes, the head comes up
    t.hold(until=10.8, lag={})                                          # and looks round
    up = get_up(t, 10.8, p)                                                # stands at 14.6
    t.hold(until=16.0, lag={})
    t.add("body", "scale", x=between(wave(0.015, 4.0), 3.7, 8.3))      # slow breathing, 4 s a breath
    t.add("head", "rotation", y=between(wave(12, 1.6), 9.2, 10.8))
    decay = lambda s: np.clip(1 - (s - up) / 0.9, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 1, 0.06), ("beard", 16, 0.08),
                                ("skirt_right", 8, 0.12), ("skirt_left", 8, 0.14)):
        shake = wave(amount, 0.45, -delay / 0.45)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 1.3, fade=0.1))
    t.write()
