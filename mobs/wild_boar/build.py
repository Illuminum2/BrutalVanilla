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

Variants (after the animation stage): winter = the coat 0.7 of a shade darker with fewer
grizzled tips and the ridge 3 texels high instead of 2; piglet_stripes = the coat from the
lighter half of boar_bristle with cream stripes (boar_tusk) along the flanks and back, no tusks.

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

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, curve, own_scale, rot, twitch, wave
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
CHARGE = Pose(head=rot(-14), ear_right=rot(25), ear_left=rot(25), tail=rot(-70))   # tusks forward, tail straight up
POSES = {"root_down": ROOT_DOWN, "root_push": ROOT_PUSH, "charge": CHARGE}


def build(variant=None):
    mob = Model("wild_boar")

    body = mob.add(Part("body", pivot=(0, 9, 0)))
    chest = body.add(Box("chest", (10, 8, 10))).at((-5, 5, -8))
    rump = body.add(Box("rump", (8, 7, 8))).attach(chest, "back", align=["bottom"], inset=1)

    head = body.add(Part("head", pivot=(0, 7, -8)))    # low in the neck, inside the chest's front: the head dips without swinging into the front legs
    skull = head.add(Box("skull", (8, 7, 5))).attach(chest, "front", align=["bottom"], inset=1, offset={"bottom": 1})
    snout = head.add(Box("snout", (4, 4, 3))).attach(skull, "front", align=["bottom"])
    if variant != "piglet_stripes":   # a piglet has no tusks yet; a small part of their own, so the head keeps its boxes
        tusks = head.add(Part("tusks", pivot=(0, 7, -13)))
        tusks.add(Box("tusk_right", (1, 2, 1))).attach(snout, "right", align=["top", "front"], offset={"back": 1, "top": 1})
        tusks.add(Box("tusk_left", (1, 2, 1))).attach(snout, "left", align=["top", "front"], offset={"back": 1, "top": 1})
    ear = head.add(Part("ear_right"))
    ear_plane = ear.add(Box("ear_right", (2, 3, 0))).attach(skull, "top", align=["right", "back"], offset={"front": 2})   # note 5
    ear.pivot = ear_plane.point("bottom")
    head.add(mirror(ear))

    ridge = body.add(Part("ridge"))
    ridge_plane = ridge.add(Box("ridge", (0, 3 if variant == "winter" else 2, 10))).attach(chest, "top", align=["front"])
    ridge.pivot = ridge_plane.point("bottom")

    for name, hip, size, end, inward in (("front_leg", chest, (3, 6, 4), "front", {"back": 1, "left": 1}),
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

    walk(mob)
    idle(mob)
    root(mob)
    charge(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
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


def idle(mob):
    """Standing: breathing, sniffing and a look around, ears turning on their own, tail flicks."""
    anim = mob.animation("idle", 6.0, "loop")
    own_scale(anim, "body", x=1.012 + wave(0.012, 2), y=1.006 + wave(0.006, 2))
    curve(anim, "head", "rotation", x=wave(2, 3, 0.1), y=wave(10, 6) + wave(2, 1.5, 0.3))
    curve(anim, "ear_right", "rotation", x=twitch(1.4, 20) + twitch(4.3, 12), z=twitch(1.4, -8))
    curve(anim, "ear_left", "rotation", x=twitch(2.9, 18), z=twitch(2.9, 8))
    curve(anim, "tail", "rotation", z=twitch(0.6, 25) + twitch(2.2, -30) + twitch(3.7, 25) + twitch(5.1, -20))


def root(mob):
    """Foraging: snout down into the ground, three short shoves forward and up, chewing up again."""
    anim = mob.animation("rooting", 3.0, "loop")
    t = Timeline(anim, planted=("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"))
    late = {"ear_right": 0.1, "ear_left": 0.1, "tail": 0.15}
    t.at(0, REST).at(0.5, ROOT_DOWN, lag=late)
    for start in (0.75, 1.25, 1.75):
        t.at(start + 0.15, ROOT_PUSH, ease="out").at(start + 0.45, ROOT_DOWN, ease="in_out")
    t.at(2.6, REST, lag=late)
    t.hold(until=3.0, lag={})
    t.add("tail", "rotation", z=wave(15, 0.75))
    t.write()


def charge(mob):
    """Head low, bristles up, tail up, a fast trot under it; the game moves the mob."""
    anim = mob.animation("charge", 0.5, "loop")
    gait.walk(mob, anim, gait.TROT, swing=26, body=gait.body_motion(pitch=1.5, heave=0.4))
    curve(anim, "head", "rotation", x=-14 + wave(3, 0.25, -0.1))
    own_scale(anim, "ridge", y=1.6)
    curve(anim, "tail", "rotation", x=-70 + wave(5, 0.25, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=25 + wave(4, 0.25, -0.3))
