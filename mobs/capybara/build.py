"""The capybara (the main model: the adult male).

Size: card 1.1 x 0.6 x 0.45 blocks -> about 18 long, 10 high, 7 wide texels.
The real animal: head and body 1.06 to 1.34 m, 0.50 to 0.62 m at the shoulder.
The width is 8 because pivots on the middle line need an even width.
Closest mobs: eurasian_beaver (12 boxes, 1.05 long, legs 2x3x2 / 2x3x4, head/body
length 0.62), wild_boar (14 boxes, 1.55 long, legs 3x6x4 / 2x6x4, 0.47),
alpine_marmot (11 boxes). Both the beaver and the boar are within 0.05 blocks of
their real size, so the capybara is too.

Part list (texels, w x h x l):
  body              chest 8x6x7, rump 8x7x7 behind it, one texel higher (the rump
                    stands above the shoulders: longer hind legs)
    head            skull 6x6x5 (its back texel sunk in the chest, for grazing),
                    muzzle 4x5x3 (deep and blunt, top one texel below the skull's)
      ear_right/left  2x2x1 each, small and round, at the back corners of the skull
    front_leg_right/left  2x4x2 each
    hind_leg_right/left   2x4x3 each (long hind feet)
  No tail: the real one is a stub hidden in the fur.
  10 boxes.

Proportion sheet (against the body length 13):
  head 7 long beyond the chest (4 skull + 3 muzzle) = 0.54; beaver 0.62, boar 0.47:
    the capybara's head is large and long, vanilla heads are large
  head width 6 = 0.75 of the body's 8 (beaver 0.75)
  body depth 6 to 7 = 0.5 of its length: a barrel
  legs 4 high, 3 of them below the body = 0.23 of the body length: low, short legs
  back: shoulders at y 9, rump at y 10; head top 10 with the ears to 12
  overall 8 x 10 (12 with the ears) x 20 texels = 1.25 blocks: longer than the card's
  1.1 since the rump was made as long as the chest (note 4), within the real 1.06 to 1.34 m

Signature features: the large blunt box head with eyes, ears and nostrils high on it,
the barrel body with the raised rump, the short legs. The morrillo (the male's dark
scent gland on the top of the muzzle) and the webbed toes are painted.

Face (front of the head, 6 wide x 6 high, top row first; K skull, M muzzle, N nostril):
  K K K K K K   y 9    forehead: the skull's front face above the muzzle
  K N M M N K   y 8    nostrils high, at the muzzle's top corners (x -2 and +1), 4 apart
  K M M M M K   y 7
  K M M M M K   y 6    the muzzle is 4 wide: one texel of skull shows at each side
  K M M M M K   y 5
  K M M M M K   y 4
  The eyes are on the skull's sides, high and back: y 8, the second texel behind the
  skull's front (z -8), as on the real animal; seen from the front they are not visible.
  The ears sit behind them on the top corners.
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

import math

# Measures by name, per form (the main model is the adult male). The female has the same body: her
# difference is painted (no morrillo); a little more weight alone is the game's scale.
ADULT = {
    "body_w": 8,
    "chest": (8, 6, 7),
    "rump": (8, 7, 7),          # as long as the chest (note 4)
    "belly_y": 3,               # underside of the body
    "chest_z": -5,              # front of the chest
    "skull": (6, 6, 5),
    "muzzle": (4, 5, 3),
    "head_y": 4,                # underside of the skull and muzzle
    "ear": (2, 2, 1),
    "front_leg": (2, 4, 2),
    "hind_leg": (2, 4, 3),
    "leg_x": 2,                 # inner side of the right legs; the outer side is flush with the body
}
# The pup: the head as wide as the body and large against it, a short body, short legs.
# 6 x 8 x 14 texels; the game scales it.
YOUNG = {
    "body_w": 6,
    "chest": (6, 5, 5),
    "rump": (6, 6, 5),
    "belly_y": 2,
    "chest_z": -4,
    "skull": (6, 5, 4),
    "muzzle": (4, 4, 2),
    "head_y": 3,
    "ear": (2, 2, 1),
    "front_leg": (2, 3, 2),
    "hind_leg": (2, 3, 2),
    "leg_x": 1,
}
COATS = {None: "bear_fur", "dark": "boar_bristle", "pale": "lynx_fur"}


def measures(form=None):
    """The form's measures, and the places derived from them that the poses and the face use."""
    m = dict(YOUNG if form == "young" else ADULT)
    m["rump_z"] = m["chest_z"] + m["chest"][2] - 1           # one texel of overlap
    m["back_z"] = m["rump_z"] + m["rump"][2]
    m["skull_z"] = m["chest_z"] + 1 - m["skull"][2]          # its back texel inside the chest
    m["muzzle_z"] = m["skull_z"] - m["muzzle"][2]
    m["neck"] = (0, m["head_y"] + 3, m["chest_z"])           # the head's pivot, the top of the short neck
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
    tuck = Pose(front_leg_right=pos(-0.3, belly, 0), hind_leg_right=pos(-0.3, belly, 0))
    lying = Pose(body=pos(0, -belly, 0), head=rot(-8), ear_right=rot(14), ear_left=rot(14)) | tuck | tuck.mirrored()
    return {
        "sit": sit,
        "grazing": Pose(head=rot(-40) + pos(0, -0.3, -0.8), ear_right=rot(6), ear_left=rot(6)),
        "alert": Pose(head=rot(10), ear_right=rot(-14), ear_left=rot(-14)),
        "lying": lying,
        "waking": lying | Pose(head=rot(4), ear_right=rot(0), ear_left=rot(0)),
    }


POSES = poses(measures())

LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
EARS = ("ear_right", "ear_left")

# Gaits (behaviour.md, ## Gait). Both begin with the left hind foot landing.
WALK = {"hind_left": (0.0, 0.68), "fore_left": (0.25, 0.68), "hind_right": (0.5, 0.68), "fore_right": (0.75, 0.68)}
GALLOP = {"hind_left": (0.0, 0.25), "hind_right": (0.1, 0.25), "fore_left": (0.45, 0.25), "fore_right": (0.55, 0.25)}
# Cycle times and swings, set so the walk and the gallop read apart (#267) and the gallop's natural speed
# meets the plan's 6.8 blocks/s (#253): walk 0.64 blocks/s at 1.8 cycles/s, gallop 6.93 at 4.8 bounds/s.
# The gallop gets its long stride from a wide swing and a short duty, not only from a fast cycle.
WALK_S, WALK_SWING = 0.55, 26
RUN_S, RUN_SWING = 0.21, 40
SWIM = 0.42   # seconds a paddle cycle: the plan's 1.3 blocks/s (#253)


def build(form=None):
    m = measures(form)
    mob = Model("capybara")

    w = m["body_w"]
    body = mob.add(Part("body", pivot=(0, m["belly_y"] + 3, 0)))
    body.add(Box("chest", m["chest"])).at((-w // 2, m["belly_y"], m["chest_z"]))
    body.add(Box("rump", m["rump"])).at((-w // 2, m["belly_y"], m["rump_z"]))

    head = body.add(Part("head", pivot=m["neck"]))
    skull, muzzle = m["skull"], m["muzzle"]
    head.add(Box("skull", skull)).at((-skull[0] // 2, m["head_y"], m["skull_z"]))
    head.add(Box("muzzle", muzzle)).at((-muzzle[0] // 2, m["head_y"], m["muzzle_z"]))

    skull_top = m["head_y"] + skull[1]
    ear_size = m["ear"]
    ear_x = skull[0] // 2 - ear_size[0]                  # flush with the skull's side
    ear_z = m["skull_z"] + 2                             # behind the eyes
    ear = head.add(Part("ear_right", pivot=(ear_x + 1, skull_top, ear_z + ear_size[2])))
    ear.add(Box("ear_right", ear_size)).at((ear_x, skull_top, ear_z))
    head.add(mirror(ear))

    x = m["leg_x"]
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
    gait.walk(mob, anim, WALK, swing=WALK_SWING, body=gait.body_motion(roll=2, pitch=1, heave=0.25, surge=0.3))
    curve(anim, "head", "rotation", x=wave(1.5, WALK_S / 2, -0.1), y=wave(2, WALK_S, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, WALK_S / 2, -0.3))


def run(mob):
    """The gallop to the water: hind feet one after the other, then the fore feet; head low, ears back."""
    anim = mob.animation("run", RUN_S, "loop")
    gait.walk(mob, anim, GALLOP, swing=RUN_SWING, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=-5 + wave(-3, RUN_S / 2, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=12 + wave(4, RUN_S / 2, -0.2))


def swim(mob):
    """The dog paddle: diagonal pairs of legs stroke in turn; the body rolls a little, the nose is up. The feet
    push back past the body as fast as the game moves it (#253)."""
    anim = mob.animation("swim", SWIM, "loop")
    for leg, phase in (("front_leg_right", 0.0), ("hind_leg_left", 0.0), ("front_leg_left", 0.5),
                       ("hind_leg_right", 0.5)):
        curve(anim, leg, "rotation", x=wave(30, SWIM, phase))
    curve(anim, "body", "rotation", z=wave(1.5, SWIM, 0.1))
    curve(anim, "head", "rotation", x=8 + wave(1.5, SWIM / 2, -0.1))
    for ear in EARS:
        curve(anim, ear, "rotation", x=wave(3, SWIM / 2, -0.3))


def breathe(mob):
    """Breathing while it stands: the barrel widens and narrows, one breath in 2 s, 0 to 2.5 % wide and a third
    of that high (docs/mobs/animating.md#ambients, the medium row: the card's length is 1.25 blocks)."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """The head drifts a little to each side and nods; the medium row: yaw 4 degrees over 6 s, nod 1.5 over 3 s."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1, 2.0, 0.3))


def gestures(mob):
    """An ear flicks back and out, each ear a clip of its own (most often after surfacing)."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 8 * sign))


def graze(mob, p):
    """The head goes down to the grass, crops and chews in nods (the loop section 0.9 to 3.7 s, seven nods of
    0.4 s), and comes up. Only the head and the ears, so it plays over the walk."""
    anim = mob.animation("graze", 4.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})
    t.at(0, REST).at(0.7, p["grazing"], lag={"ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=4.0, lag={})
    t.at(4.6, REST, ease="out")
    t.add("head", "rotation", x=between(wave(2, 0.4), 0.7, 4.1))
    t.write()


def sit(mob, p):
    """Sits back on the haunches, the front legs straight and the feet where they stood; holds it, breathing slowly
    with a small nod (the loop section 1.3 to 5.3 s, two breaths of 2 s), and gets up."""
    anim = mob.animation("sit", 6.8, "once")
    t = Timeline(anim, planted=("front_leg_right", "front_leg_left"), tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.0, p["sit"], lag={"head": 0.1, "ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=5.6, lag={})
    t.at(6.6, REST)
    t.add("body", "scale", x=between(0.0125 + wave(0.0125, 2.0), 1.1, 5.6), y=between(0.004 + wave(0.004, 2.0), 1.1, 5.6))
    t.add("head", "rotation", x=between(wave(1, 4.0, 0.25), 1.1, 5.6))
    t.write()


def sleep(mob, p):
    """Sinks onto the belly, the legs tucked under and the chin on the ground. Asleep, the loop section 2.2 to
    8.2 s: slow breathing, one breath in 3 s, an ear twitch. Then it lifts the head and looks round (waking),
    gets up (the hurry stretch, 10.0 to 11.2 s) and shakes its head."""
    anim = mob.animation("sleep", 12.4, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.6, p["lying"], lag={"head": 0.2, "ear_right": 0.2, "ear_left": 0.2})
    t.hold(until=8.6, lag={})
    t.at(9.4, p["waking"]).hold(until=10.0, lag={})
    t.at(11.2, REST)
    t.hold(until=12.4, lag={})
    t.add("body", "scale", x=between(0.015 + wave(0.015, 3.0), 1.8, 8.6), y=between(0.005 + wave(0.005, 3.0), 1.8, 8.6))
    t.add("ear_right", "rotation", x=twitch(5.0, -12))
    t.add("head", "rotation", y=between(wave(10, 0.8, 0.5), 9.4, 10.0, fade=0.1),
          z=between(wave(10, 0.2), 11.3, 12.0, fade=0.15))
    for ear, delay in (("ear_right", 0.05), ("ear_left", 0.05)):
        t.add(ear, "rotation", z=between(wave(14, 0.2, -delay), 11.3 + delay, 12.0, fade=0.15))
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
