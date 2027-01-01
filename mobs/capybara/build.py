"""The capybara (the main model: the adult male).

Size: card 1.1 x 0.6 x 0.45 blocks -> about 18 long, 10 high, 7 wide texels.
The real animal: head and body 1.06 to 1.34 m, 0.50 to 0.62 m at the shoulder.
The width is 8 because pivots on the middle line need an even width.
Closest mobs: eurasian_beaver (12 boxes, 1.05 long, legs 2x3x2 / 2x3x4, head/body
length 0.62), wild_boar (14 boxes, 1.55 long, legs 3x6x4 / 2x6x4, 0.47),
alpine_marmot (11 boxes). Both the beaver and the boar are within 0.05 blocks of
their real size, so the capybara is too.

Part list (texels, w x h x l):
  body              one barrel 8x7x13
    head            skull 6x6x6 (its two back texels in the barrel, its top a texel above the back),
                    muzzle 4x5x3 (deep and blunt, top one texel below the skull's)
      ear_right/left  2x2x1 each, half sunk in the skull's top corners: small and round
    front_leg_right/left, hind_leg_right/left  3x5x3 each, all alike, flush with the barrel's sides; the upper
                    two rows are hidden in it (a high hip: a long stride on short legs)
  No tail: the real one is a stub hidden in the fur. 9 boxes: the small-mammal build of the marmot.

Proportions against the body length 13: head 7 beyond the chest = 0.54, its width 0.75 of the body's, body
depth 0.54, legs 3 below the body = 0.23. Overall 8 x 11 x 20 texels = 1.25 blocks, within the real 1.06 to 1.34 m.

Signature features: the large blunt box head with eyes, ears and nostrils high on it,
the barrel body, the short legs. The morrillo (the male's dark
scent gland on the top of the muzzle) and the webbed toes are painted.

Face (front of the head, 6 wide x 6 high, top row first; K skull, M muzzle, N nostril):
  K K K K K K   y 10   forehead: the skull's front face above the muzzle
  K N M M N K   y 9    nostrils high, at the muzzle's top corners (x -2 and +1), 4 apart
  K M M M M K   y 8
  K M M M M K   y 7    the muzzle is 4 wide: one texel of skull shows at each side
  K M M M M K   y 6
  K M M M M K   y 5
  The eyes are on the skull's sides, high and back: y 9, the second texel behind the
  skull's front (z -8), as on the real animal; seen from the front they are not visible.
  The ears sit behind them on the top corners.
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import math

import numpy as np

import texture

# Measures by name, per form (the main model is the adult male). The female has the same body: her
# difference is painted (no morrillo); a little more weight alone is the game's scale.
ADULT = {
    "body_w": 8,
    "barrel": (8, 7, 13),
    "belly_y": 3,               # underside of the body
    "chest_z": -5,              # front of the chest
    "skull": (6, 6, 6),
    "muzzle": (4, 5, 3),
    "head_y": 5,                # underside of the skull and muzzle
    "ear": (2, 2, 1),
    "front_leg": (3, 5, 3),
    "hind_leg": (3, 5, 3),
    "graze": 42,                # degrees the head goes down to bring the muzzle to the ground
}
# The pup: a large head (as long as 0.6 of the short, stocky body), short legs.
# 8 x 8 x 16 texels; the game scales it.
YOUNG = {
    "body_w": 8,
    "barrel": (8, 6, 10),
    "belly_y": 2,
    "chest_z": -4,
    "skull": (6, 5, 6),
    "muzzle": (4, 4, 2),
    "head_y": 4,
    "ear": (2, 2, 1),
    "front_leg": (2, 4, 2),
    "hind_leg": (2, 4, 2),
    "graze": 30,
}
COATS = {None: "bear_fur", "dark": "boar_bristle", "pale": "lynx_fur"}


def measures(form=None):
    """The form's measures, and the places derived from them that the poses and the face use."""
    m = dict(YOUNG if form == "young" else ADULT)
    m["back_y"] = m["belly_y"] + m["barrel"][1]
    m["back_z"] = m["chest_z"] + m["barrel"][2]
    m["skull_z"] = m["chest_z"] + 2 - m["skull"][2]          # its two back texels inside the barrel
    m["muzzle_z"] = m["skull_z"] - m["muzzle"][2]
    m["neck"] = (0, m["back_y"], m["chest_z"])                # the head's pivot: the barrel's front top edge
    m["front_z"] = m["chest_z"] + 1
    m["hind_z"] = m["back_z"] - m["hind_leg"][2] - 1
    m["shoulders"] = (0, m["front_leg"][1], m["front_z"] + 1)  # the front legs' pivots
    # The face (texture.py): eyes high and back on the skull's sides, nostrils high on the muzzle.
    m["eye_y"] = m["head_y"] + m["skull"][1] - 2
    m["eye_z"] = m["skull_z"] + 1
    m["nostril_y"] = m["head_y"] + m["muzzle"][1] - 1
    m["mouth_y"] = m["head_y"] + 1
    return m


def sit_angle(m):
    """The most the body can pitch about the shoulders with the front legs straight and down: until the
    rump's lower back corner reaches the ground (docs/mobs/clips/sit.md). Whole degrees."""
    leg = m["front_leg"][1]
    dy = m["belly_y"] - leg
    dz = m["back_z"] - m["shoulders"][2]
    angle = 0
    while dy * math.cos(math.radians(angle + 1)) - dz * math.sin(math.radians(angle + 1)) >= -leg:
        angle += 1
    return angle


def poses(m):
    """The poses, offsets from rest, from the form's measures. +x raises the nose (head) or the front of the
    body, swings a leg's foot forward and tips an ear back."""
    angle = sit_angle(m)                                  # 16 on the adult
    belly = m["belly_y"]
    sit = Pose(
        body=rot(angle, about=m["shoulders"]),
        front_leg_right=rot(-angle), front_leg_left=rot(-angle),   # straight down, the feet where they stood
        hind_leg_right=rot(70) + pos(0, 0.5, 0), hind_leg_left=rot(70) + pos(0, 0.5, 0),   # folded under it
        head=rot(-angle + 4),                             # the face forward, a little up
    )
    tuck = Pose(front_leg_right=pos(-0.4, belly + 0.4, 0), hind_leg_right=pos(-0.4, belly + 0.4, 0))   # wholly inside the body
    lying = Pose(body=pos(0, -belly, 0), head=pos(0, belly - m["head_y"], -0.6)) | tuck | tuck.mirrored()
    return {
        "sit": sit,
        "grazing": Pose(head=rot(-m["graze"]) + pos(0, -1.6, -0.4), ear_right=rot(6), ear_left=rot(6)),
        "alert": Pose(head=rot(10), ear_right=rot(-14), ear_left=rot(-14)),
        "lying": lying,
        "waking": lying | Pose(head=rot(4)),
    }


POSES = poses(measures())

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
EARS = ("ear_right", "ear_left")

# Gaits (behaviour.md, ## Gait). Both begin with the left hind foot landing.
WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
GALLOP = {"hind_left": (0.0, 0.18), "hind_right": (0.1, 0.18), "fore_left": (0.4, 0.18), "fore_right": (0.5, 0.18)}
# Cycle times and swings, set so the walk and the gallop read apart (#267) and the gallop's natural speed
# meets the plan's 6.8 blocks/s (#253) at a calm 3 bounds/s: the high hips (5 above the ground, hidden in the
# barrel), a wide swing and a short duty give the short legs a stride of 2.4 blocks.
WALK_S, WALK_SWING = 0.55, 26
RUN_S, RUN_SWING = 0.32, 40
SWIM = 0.42   # seconds a paddle cycle: the plan's 1.3 blocks/s (#253)


def build(form=None):
    m = measures(form)
    mob = Model("capybara")

    w = m["body_w"]
    body = mob.add(Part("body", pivot=(0, m["belly_y"] + 3, 0)))
    body.add(Box("barrel", m["barrel"])).at((-w // 2, m["belly_y"], m["chest_z"]))

    head = body.add(Part("head", pivot=m["neck"]))
    skull, muzzle = m["skull"], m["muzzle"]
    head.add(Box("skull", skull)).at((-skull[0] // 2, m["head_y"], m["skull_z"]))
    head.add(Box("muzzle", muzzle)).at((-muzzle[0] // 2, m["head_y"], m["muzzle_z"]))

    skull_top = m["head_y"] + skull[1]
    ear_size = m["ear"]
    ear_x = skull[0] // 2 - 1                            # over the skull's top corner
    ear_z = m["skull_z"] + 3                             # behind the eyes
    ear = head.add(Part("ear_right", pivot=(ear_x + 1, skull_top, ear_z + ear_size[2])))
    ear.add(Box("ear_right", ear_size)).at((ear_x, skull_top - 1, ear_z))
    head.add(mirror(ear))

    x = w // 2 - m["front_leg"][0]                       # flush with the barrel's sides
    leg = body.add(Part("front_leg_right", pivot=(x + 1, m["front_leg"][1], m["front_z"] + 1)))
    leg.add(Box("front_leg_right", m["front_leg"])).at((x, 0, m["front_z"]))
    body.add(mirror(leg))

    leg = body.add(Part("hind_leg_right", pivot=(x + 1, m["hind_leg"][1], m["hind_z"] + 1)))
    leg.add(Box("hind_leg_right", m["hind_leg"])).at((x, 0, m["hind_z"]))
    body.add(mirror(leg))

    p = poses(m)
    walk(mob)
    run(mob)
    swim(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    graze(mob, p)
    sit(mob, p)
    sleep(mob, p)
    alert(mob, p)

    name = "capybara" if form is None else f"capybara_{form}"
    for coat, fur in COATS.items():
        coat_name = name if coat is None else f"{name}_{coat}"
        for blink in (False, True):
            image = texture.paint(mob, m, fur=fur, morrillo=form is None, pup=form == "young", blink=blink)
            mob.add_texture(f"{coat_name}_blink" if blink else coat_name, image)
    return mob


def walk(mob):
    """The slow lateral-sequence walk: the barrel rolls over its planted legs, the head nods late."""
    anim = mob.animation("walk", WALK_S, "loop")
    gait.walk(mob, anim, WALK, swing=WALK_SWING, body=gait.body_motion(roll=1.2, pitch=0.5, heave=0.1, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1, WALK_S, -0.1), y=wave(2, WALK_S, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, WALK_S, -0.3))


def smoothed(anim):
    """What to add to the body's keyed height so that only its slowest wave, one rise and fall a cycle, is left."""
    keys = sorted((t, v[1]) for (part, channel, t), (v, _) in anim.keys.items() if (part, channel) == ("body", "position"))
    height = lambda s: np.interp(np.mod(s, anim.length), *zip(*keys))
    s = np.arange(64) / 64 * anim.length
    turn = np.exp(-2j * np.pi * s / anim.length)
    slow = 2 * np.mean(height(s) * turn)
    return lambda t: np.mean(height(s)) + np.real(slow * np.exp(2j * np.pi * t / anim.length)) - height(t)


def run(mob):
    """The gallop to the water: hind feet one after the other, then the fore feet; head low, ears back."""
    anim = mob.animation("run", RUN_S, "loop")
    rock = wave(1.5, RUN_S, 0.25)               # the nose up as the hind feet land, down on the fore feet
    gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(pitch=rock, heave=wave(0.3, RUN_S, -0.125)))
    curve(anim, "head", "position", y=smoothed(anim))    # the body dips with every landing, the head glides over them
    curve(anim, "head", "rotation", x=-4 - 0.7 * rock)   # the head stays level in the rocking
    for ear in EARS:
        curve(anim, ear, "rotation", x=12 + wave(3, RUN_S, -0.2))


def swim(mob):
    """The dog paddle: diagonal pairs of legs stroke in turn; the body rolls a little, the nose is up. The feet
    push back past the body as fast as the game moves it (#253)."""
    anim = mob.animation("swim", SWIM, "loop")
    for leg, phase in (("front_leg_right", 0.0), ("hind_leg_left", 0.0), ("front_leg_left", 0.5),
                       ("hind_leg_right", 0.5)):
        curve(anim, leg, "rotation", x=wave(30, SWIM, phase))
    curve(anim, "body", "rotation", z=wave(1.5, SWIM, 0.1))
    curve(anim, "head", "rotation", x=8 + wave(1.5, SWIM, -0.1))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, SWIM, -0.3))


def breathe(mob):
    """Breathing while it stands: the barrel widens and narrows, one breath in 2 s, 0 to 2.5 % wide and a third
    of that high (docs/mobs/animating.md#ambients, the medium row: the card's length is 1.25 blocks)."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """The head drifts a little to each side and dips on the way: yaw 4 degrees, nod 1.5, over 6 s."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(4, 6.0))


def gestures(mob):
    """An ear flicks back and out, each ear a clip of its own (most often after surfacing)."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 8 * sign))


def graze(mob, p):
    """The head goes down to the grass, chews (the loop section 0.9 to 1.9 s, one slow nod), and comes up. Only
    the head and the ears, so it plays over the walk."""
    anim = mob.animation("graze", 2.8, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})
    t.at(0, REST).at(0.7, p["grazing"], lag={"ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=2.2, lag={})
    t.at(2.8, REST, ease="out")
    t.add("head", "rotation", x=between(wave(3, 1.0), 0.7, 2.1))
    t.write()


def sit(mob, p):
    """Sits back on the haunches, the front legs straight and the feet where they stood; holds it, breathing slowly
    with a small nod (the loop section 1.3 to 3.3 s, one breath), and gets up."""
    anim = mob.animation("sit", 4.8, "once")
    t = Timeline(anim, planted=("front_leg_right", "front_leg_left"), tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.0, p["sit"], lag={"head": 0.1, "ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=3.6, lag={})
    t.at(4.6, REST)
    t.add("body", "scale", x=between(0.0125 + wave(0.0125, 2.0), 1.1, 3.6), y=between(0.004 + wave(0.004, 2.0), 1.1, 3.6))
    t.add("head", "rotation", x=between(wave(1, 2.0, 0.25), 1.1, 3.6))
    for leg in ("hind_leg_right", "hind_leg_left"):       # lifted clear of the ground while they fold and unfold
        t.add(leg, "position", y=between(1.1, 0, 1.0, 0.45) + between(1.1, 3.6, 4.6, 0.45))
    t.write()


def sleep(mob, p):
    """Sinks onto the belly, the legs folded in under it and the chin on the ground. Asleep, the loop section 2.2
    to 5.2 s, one slow breath. Then it lifts the head (waking), gets up (the hurry stretch, 6.8 to 8.0 s) and
    shakes its head once."""
    anim = mob.animation("sleep", 8.9, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.6, p["lying"], lag={"head": 0.2, "ear_right": 0.2, "ear_left": 0.2})
    t.hold(until=5.4, lag={})
    t.at(6.2, p["waking"]).hold(until=6.8, lag={})
    t.at(8.0, REST)
    t.hold(until=8.9, lag={})
    t.add("body", "scale", x=between(0.015 + wave(0.015, 3.0), 1.8, 5.4), y=between(0.005 + wave(0.005, 3.0), 1.8, 5.4))
    t.add("head", "rotation", z=between(wave(10, 0.5), 8.1, 8.8, fade=0.2))
    t.write()


def alert(mob, p):
    """Freezes at a noise: the head comes up and the ears forward, one short bark jerks the head, then it stands
    still and listens (the loop section 1.0 to 2.0 s) and relaxes."""
    anim = mob.animation("alert", 2.8, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.35, p["alert"], ease="overshoot", amount=0.1)
    t.hold(until=2.0, lag={})
    t.at(2.6, REST)
    t.add("head", "rotation", x=twitch(0.5, 6, length=0.3))
    t.write()
