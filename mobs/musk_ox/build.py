"""The musk ox: the main model, the bull.

Size: card 2.2 x 1.3 x 0.9 blocks -> about 35 long, 21 high, 14 wide texels (without horns).
Real bulls are 200-250 cm long and 1.1-1.5 m at the withers (Wikipedia); against the bison
(3 m -> 42 texels, 1.88 m -> 29) the card fits: 21 / 29 = 0.72 against 1.35 / 1.88 = 0.72.

Part list (texels, w x h x l):
  body              chest 14x14x14 (the shoulders, 2 higher than the rump), rump 14x12x13
    head            skull 8x8x7, muzzle 6x5x3, boss 12x2x3 across the skull's top in two
                    halves 5x2x3 parted by a groove of 2,
                    horn 2x3x2 down each cheek to eye level + tip 1x2x4 hooking forward beside it
      beard         plane 6x4 hanging under the skull: the throat hair
    skirt_right/left  planes 0x4x26 hanging from the body's lower side edges, flared out 10 degrees
    front_leg_right/left  4x9x4 each
    hind_leg_right/left   4x10x4 each
  16 boxes. No tail and no ears: both are hidden in the coat (behaviour.md).

Proportion sheet (against the body length 26 = chest 14 + rump 13 - 1 overlap):
  head 10 long (skull + muzzle) = 0.38; cow 6/18 = 0.33, bison 11/30 = 0.37
  leg 7 visible under the body = 0.27, 3 of it below the skirt; bison 11/30 = 0.37, cow 0.67:
    short legs, mostly hidden in hair
  shoulder top 21, rump top 19: a low hump; bison 29 against 23
  head top 19 (the boss), below the shoulders; the muzzle's bottom 9, at the chest's lower third
  closest mobs: bison (23 boxes, legs 6x6 and 4x6, head/body 0.37), wild boar (14 boxes, 0.47)

Signature features: the hair skirt nearly to the ground, the broad boss with the horns sweeping
down the cheeks and hooking forward, the boxy body with a low shoulder hump on short pale legs.

Face (front of the skull, 8 wide x 8 high, top row first; B boss above, E eye, M muzzle, h horn beside):
  B B B B B . . B B B B B   y 18   the boss, 12 wide (x -6..6) parted at x -1..1, y 17..19, over the skull's back 3
  h . . . . . . . . h       y 16   horns at x -6..-4 and 4..6 beside the skull, y 13..16; tips x 5..6, y 13..15, z -19..-15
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
# head_up, skull_up: the head's pivot and the skull's underside above the belly. The head and the
# neck turn about the skull's lower back edge, a texel inside the chest, so the skull never swings
# back into the forelegs. boss and horn_tip None: the form has none.
BULL = dict(pivot=(0, 13, -1), chest=(14, 14, 14), rump=(14, 12, 13), belly=7, front=-14, head_up=3, skull_up=2,
            skull=(8, 8, 7), muzzle=(6, 5, 3), boss=(12, 2, 3), horn=(2, 3, 2), horn_tip=(1, 2, 4),
            fore=(4, 9, 4), hind=(4, 10, 4), beard=(6, 4), skirt=4, skirt_flare=10, neck=(8, 7, 5), neck_up=3)
# The cow: shorter and narrower (real cows 135-200 cm long against the bull's 200-250 cm), on the
# same legs so every pose fits both; thin horns down the cheeks with hair between them, no boss.
COW = {**BULL, **dict(chest=(12, 13, 13), rump=(12, 11, 12), boss=None, horn=(1, 3, 1), horn_tip=(1, 1, 4),
                      neck=(6, 6, 4), beard=(4, 3))}
# The calf of a few months: back 13 high (0.62 of the bull's 21), body 14 long (0.54) and 8 wide;
# a larger head for its body (7 of 14 long against the bull's 10 of 26), more leg showing (the skirt
# 2 long, the short coat), horn buds of one texel, no boss. Its legs are 7 long against 9, so its
# poses are the bull's at 7/9 (poses()).
CALF = dict(pivot=(0, 9, -1), chest=(8, 8, 8), rump=(8, 7, 7), belly=5, front=-8, head_up=2, skull_up=1,
            skull=(6, 6, 5), muzzle=(4, 3, 2), boss=None, horn=(1, 1, 1), horn_tip=None,
            fore=(2, 7, 2), hind=(2, 8, 2), beard=(4, 2), skirt=2, skirt_flare=10, neck=(4, 5, 3), neck_up=2)
BODY = {None: BULL, "female": COW, "young": CALF}
COATS = (None, "winter", "moult", "summer")   # round the year; texture.SEASON shifts each

# Poses (offsets from rest). On the head +x rotation lifts the nose, -y turns it to the mob's right;
# on a part hanging below its pivot (legs, beard) +x swings the lower end forward; on the skirts +z
# (right) and -z (left) flare the lower edge out.
LATE = {"beard": 0.1, "skirt_right": 0.12, "skirt_left": 0.12}


def flare(angle):
    """Both skirts flared out by `angle` degrees more than at rest."""
    return Pose(skirt_right=rot(0, 0, angle), skirt_left=rot(0, 0, -angle))


def poses(k=1.0, hips=(0, 10, 9), kneel=16):
    """The poses for a model whose legs are k times the bull's (every move in texels times k), with
    its hind hips (kneeling turns the body about them) and its kneeling angle (kneel_angle)."""
    def at(x, y, z):
        return pos(x * k, y * k, z * k)

    # The threat: head low; it rubs the gland in front of the eye down the right foreleg, then the
    # left forefoot paws.
    threat = Pose(head=rot(-15) + at(0, -1, 0), beard=rot(15))
    # Lying down and getting up as cattle do (behaviour.md): down onto the folded forelegs first,
    # the hind end still up (kneeling); getting up the other way round, hind end first. The skirts
    # flare out so they do not sink into the ground; lying, they spread on it around the body.
    look_down = Pose(head=rot(-12))
    kneeling = Pose(body=rot(-kneel, about=hips), front_leg_right=rot(-80), front_leg_left=rot(-80),
                    hind_leg_right=rot(kneel), hind_leg_left=rot(kneel), head=rot(14), beard=rot(30)) | flare(60)
    lying = Pose(body=at(0, -5, 0), front_leg_right=rot(-80), front_leg_left=rot(-80),
                 hind_leg_right=rot(80), hind_leg_left=rot(80), head=rot(5), beard=rot(60)) | flare(75)
    return {
        # Graze: the head down to the grass, the neck filler nearly as far (docs/mobs/animating.md, a large gap).
        "grazing": Pose(head=rot(-40) + at(0, -2, -0.5), neck=rot(-36) + at(0, -2, -0.5), beard=rot(40)),
        "look_down": look_down,
        "knees_bend": look_down | Pose(front_leg_right=rot(-40), front_leg_left=rot(-40)),
        "kneel": kneeling,
        "hocks": Pose(hind_leg_right=rot(60), hind_leg_left=rot(60)),
        "lying": lying,
        "sleeping": lying | Pose(head=rot(-6) + at(0, -1, 0)),
        "front_up": Pose(front_leg_right=rot(-25), front_leg_left=rot(-45), head=rot(6)),
        "threat": threat,
        "rub": threat | Pose(head=rot(-28, -24, 0) + at(0.5, -1.5, -1), beard=rot(50)),
        "paw_up": threat | Pose(front_leg_left=rot(-6) + at(0, 1, 0)),
        "paw_back": threat | Pose(front_leg_left=rot(-20) + at(0, 0.4, 0)),
        # Attack: the horns dip, then the head drives forward on the neck and hooks up. Body and legs
        # stay the gait's, so it plays over standing or any gait; the game carries the mob forward.
        "butt_low": threat | Pose(head=rot(-24) + at(0, -1, -1), neck=rot(-8) + at(0, -1, -1)),
        "hook": threat | Pose(head=rot(18) + at(0, 1, -3), neck=at(0, 1, -3), beard=rot(-10)),
    }


POSES = poses()   # the bull's, for preview --pose and measure --pose


def fit(mob):
    """The poses for the model being built: its scale against the bull, its hips and kneeling angle."""
    k = scale(mob)
    _, y, z = mob.part("hind_leg_right").pivot
    return poses(k, (0, y, z), kneel_angle(mob, (0, y, z)))


def kneel_angle(mob, hips):
    """The steepest kneel, at most 20 degrees, that keeps the chest's lower front edge 0.75 texel
    above the ground (the bull's: 16 degrees)."""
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
    """The main model (the bull), or a form: "female" (the cow: smaller, thin horns, no boss) or
    "young" (the calf: small, leggy, a large head, horn buds, a short coat). Every model has the
    moult coat as textures."""
    mob = Model("musk_ox")
    size = BODY[form]
    (chest_w, chest_h, chest_l), (rump_w, rump_h, rump_l) = size["chest"], size["rump"]
    (skull_w, skull_h, skull_l), belly, front = size["skull"], size["belly"], size["front"]

    body = mob.add(Part("body", pivot=size["pivot"]))
    chest = body.add(Box("chest", size["chest"])).at((-chest_w // 2, belly, front))
    rump = body.add(Box("rump", size["rump"])).at((-rump_w // 2, belly, front - 1 + chest_l))

    # the neck: hidden in the chest at rest, a texel behind its front; it comes out to fill the
    # gap behind the head when the head goes down to graze or drives forward in the attack
    neck_w, neck_h, neck_l = size["neck"]
    neck = body.add(Part("neck", pivot=(0, belly + size["neck_up"], front + 1)))
    neck.add(Box("neck", size["neck"])).at((-neck_w // 2, belly + size["neck_up"], front + 1))

    # the head hangs low from the chest's front, its pivot a texel inside it
    head = body.add(Part("head", pivot=(0, belly + size["head_up"], front + 1)))
    skull = head.add(Box("skull", size["skull"])).at((-skull_w // 2, belly + size["skull_up"], front + 1 - skull_l))
    head.add(Box("muzzle", size["muzzle"])).attach(skull, "front", align=["bottom"])
    horn_w, horn_h, horn_l = size["horn"]
    horn_top, horn_z = skull.to[1] - 1, skull.to[2] - 3    # under the boss's ends, over the skull's back 3
    if size["boss"]:
        # two halves parted by a groove of 2 down the middle, the skull's hair showing in it (note 4)
        boss_w, boss_h, boss_l = size["boss"]
        half = (boss_w - 2) // 2
        head.add(Box("boss_right", (half, boss_h, boss_l))).at((1, horn_top, horn_z))
        head.add(Box("boss_left", (half, boss_h, boss_l))).at((-1 - half, horn_top, horn_z))
    for side, sign in (("right", 1), ("left", -1)):
        # down the cheek to eye level, then the tip hooks forward beside its lower end, reaching the
        # eye's depth 3 ahead of the horn's front (the owner's review: not down to the jaw); the calf's is a bud
        x = skull_w // 2 if sign > 0 else -skull_w // 2 - horn_w
        if size["horn_tip"] is None:
            head.add(Box(f"horn_{side}", size["horn"])).at((x - sign, skull.to[1], horn_z))   # on the skull's top corner
            continue
        horn = head.add(Box(f"horn_{side}", size["horn"])).at((x, horn_top - horn_h, horn_z))
        tip_x = skull_w // 2 + 1 if sign > 0 else -skull_w // 2 - 2    # a texel out from the cheek (note 3)
        head.add(Box(f"horn_tip_{side}", size["horn_tip"])).at((tip_x, horn.from_[1], horn.from_[2] - 3))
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

    for name, hip, end, leg_size in (("front_leg", chest, "front", size["fore"]), ("hind_leg", rump, "back", size["hind"])):
        right = body.add(leg(f"{name}_right", leg_size, hip, end, belly))
        body.add(mirror(right))

    for animate in (walk, run, breathe, sway, graze, warn, attack, sleep):
        animate(mob)
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


def scale(mob):
    """The model's legs against the bull's: 1 for the bull and the cow, 7/9 for the calf."""
    return mob.part("front_leg_right").pivot[1] / BULL["fore"][1]


# Transverse gallop (behaviour.md, Gait): hind feet close together, then the fore feet, a flight.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.29   # seconds a gallop stride: with swing 34, near the plan's 9 blocks/s (#253)


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait): the head nods after each forefoot, the
    skirts swing late and small."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3 * scale(mob), surge=0.3 * scale(mob)))
    curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1), y=wave(2, 1.0, -0.05))
    curve(anim, "beard", "rotation", x=wave(7, 0.5, -0.25))
    curve(anim, "skirt_right", "rotation", z=wave(4, 1.0, -0.3))
    curve(anim, "skirt_left", "rotation", z=wave(4, 1.0, -0.35))


def run(mob):
    """The gallop for fleeing, chasing and the charge's rush: head low and level, the skirts flaring
    out and flapping, the beard streaming back."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.25 * scale(mob)))   # pitch sinks a forefoot (run.md)
    curve(anim, "head", "rotation", x=-8 + wave(-4, RUN / 2, -0.05))
    curve(anim, "beard", "rotation", x=36 + wave(8, RUN / 2, -0.25))
    curve(anim, "skirt_right", "rotation", z=12 + wave(8, RUN / 2, -0.3))
    curve(anim, "skirt_left", "rotation", z=-12 - wave(8, RUN / 2, -0.35))


def breathe(mob):
    """Breathing while it stands: the barrel widens by up to 2 %, one breath in 2 s (0.28 texel on
    the 14 wide body); the parts hanging from it keep their size and place."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.0))


def sway(mob):
    """Standing at ease: the head drifts slowly a little to each side and nods, the beard after it."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(5, 8.0) + wave(1.5, 2.0, 0.3))
    curve(anim, "beard", "rotation", x=wave(2, 4.0, -0.05))


def graze(mob):
    """Head down to the grass, slow chewing nods (the loop section, 1.35 to 3.75 s: three nods), then
    up again. Only head, neck and beard move, so it plays over the walk."""
    p = fit(mob)
    anim = mob.animation("graze", 5.05, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(1.0, p["grazing"], ease="in_out", lag={"beard": 0.15, "neck": 0.05})
    t.hold(until=3.95, lag={})
    t.at(4.85, REST, ease="in_out", lag={"beard": 0.15})
    chewing = (1.15, 3.95)
    t.add("head", "rotation", x=between(wave(3, 0.8), *chewing))      # chewing nods, a tug at the grass
    t.add("beard", "rotation", x=between(wave(4, 0.8, -0.1), *chewing))
    t.write()


def warn(mob):
    """The threat (the loop section, 0.5 to 4.55 s): head low, it rubs its face down the right
    foreleg three times, then the left forefoot paws four strokes of 0.4 s; then back to rest."""
    p = fit(mob)
    anim = mob.animation("warn", 5.3, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_right"))
    t.at(0, REST).at(0.5, p["threat"], ease="in_out")   # no lag: the beard is there when the loop section starts
    t.at(0.9, p["rub"], lag={})
    t.hold(until=2.1, lag={})
    t.at(2.5, p["threat"])
    t.at(2.75, p["paw_up"])
    for stroke in range(4):
        start = 2.75 + 0.4 * stroke
        t.at(start + 0.2, p["paw_back"], ease="in").at(start + 0.4, p["paw_up"])
    t.at(4.55, p["threat"])
    t.at(5.15, REST, ease="in_out", lag=LATE)
    t.add("head", "rotation", x=between(wave(6, 0.4), 0.9, 2.1, fade=0.1))   # three rubs up and down the leg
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
    10.0 s: two breaths), wakes and looks round, gets up (the hurry stretch) and shakes."""
    p = fit(mob)
    anim = mob.animation("sleep", 18.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST)
    lying = lie_down(t, 0, p)
    t.at(lying + 0.6, p["sleeping"], lag=LATE)
    t.hold(until=10.4, lag={})                                          # asleep
    t.at(11.2, p["lying"] | Pose(head=rot(6)), lag={})                       # wakes, the head comes up
    t.hold(until=12.8, lag={})                                          # and looks round
    up = get_up(t, 12.8, p)                                                # stands at 16.6
    t.hold(until=18.0, lag={})
    t.add("body", "scale", x=between(wave(0.015, 3.0), 3.7, 10.3))     # slow breathing, 3 s a breath
    t.add("head", "rotation", x=between(wave(1, 3.0, -0.1), 3.7, 10.3), y=between(wave(12, 1.6), 11.2, 12.8))
    decay = lambda s: np.clip(1 - (s - up) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 1, 0.06), ("beard", 16, 0.08),
                                ("skirt_right", 8, 0.12), ("skirt_left", 8, 0.14)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 1.3, fade=0.1))
    t.write()
