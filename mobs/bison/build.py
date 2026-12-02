"""The European bison (the main model).

Size: card 2.6 x 1.8 x 1.0 blocks -> about 42 long, 29 high, 16 wide texels.

Part list (texels, w x h x l):
  body              chest 16x14x16, hump 14x4x12 on its front, rump 14x11x15
    neck            8x8x7, hidden in the chest at rest, shown when grazing
    head            skull 10x10x8, muzzle 8x6x3,  horns 2x2x2 + tip 1x2x1 each side (boxes of the head)
      ear_right/left  3x2x1 each, below the horns
      beard         plane 6x4 hanging under the skull
    shag            plane 14x6 hanging back from the hump's top back edge at 45 degrees, over the back
    shag_right/left planes 0x5x12 hanging from the hump's side top edges, splayed out 20 degrees
    mane            plane 14x5 hanging from the chest's lower front edge, in front of the legs
    front_leg_right/left  6x12x6 each
    hind_leg_right/left   4x13x6 each
    tail            2x10x2 with a tuft plane 4x5 across its end
  20 boxes.

Proportion sheet (against the body length 31 = chest 16 + rump 15):
  head 11 long (skull + muzzle) = 0.35; vanilla cow 6/18 = 0.33, a bison's head is heavier
  leg 11 visible under the chest = 0.35; cow 12/18 = 0.67: the bison is all body
  hump top 29 above the ground, rump top 23: the hump stands 6 higher
  head top 23, its bottom 2 above the chest's (11): below the hump, as in the side references (note 3)
  chest 16 wide, rump 14: the small, smooth rear

Signature features: the shoulder hump, the low heavy head with short upcurved
horns, the shaggy front (mane, beard) against the small rear.

Face (front of the skull, 10 wide x 10 high, top row first; M muzzle, E eye, H horn base beside):
  H . . . . . . . . . H   y 22   horns stick out sideways at y 20..22
    . . . . . . . . . .   y 21   forehead curls
    E . . . . . . . . E   y 20   eyes at x -5 and +4 (columns 0 and 9), at the skull's front corners
    . M M M M M M M M .   y 18   muzzle 8 wide, centred, rows y 13..18, 3 long; nostrils on its front at y 16
    . M M M M M M M M .   ...
    . M M M M M M M M .   y 13
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


# Poses (offsets from rest). On the head +x rotation lifts the nose; on a part hanging
# below its pivot (legs, tail, hair) +x swings the lower end forward.
HIND_HIPS = (0, 13, 10)
FRONT_FEET = (0, 0, -12)
HAIR = ("mane", "beard", "shag", "shag_right", "shag_left")

GRAZING = Pose(head=rot(-55, about=(0, 15, -16)) + pos(0, -4, 0), neck=rot(-33) + pos(0, 0, -2), beard=rot(45), mane=rot(-20), ear_right=rot(0, 0, -10), ear_left=rot(0, 0, 10))
# Wallow: down onto the chest with all legs folded under the body (forelegs back, hind legs
# forward; they cross inside the body, where nothing shows), then rolled onto the left side
# about the left lower edge of the body.
LYING = Pose(
    body=pos(0, -7, 0),
    front_leg_right=rot(-80), front_leg_left=rot(-80),
    hind_leg_right=rot(80), hind_leg_left=rot(80),
    head=rot(5) + pos(0, 1, -1), beard=rot(60), mane=rot(-40), tail=rot(-10),
)
ROLLED = LYING | Pose(body=rot(0, 0, 35, about=(-8, 4, 0)) + pos(0, -7, 0), head=rot(5, 0, -20) + pos(0, 1, -1))
# Charge: the warning (head low, horns forward, tail up stiff), the paw, the lunge with a hook.
THREAT = Pose(head=rot(-20) + pos(0, -1, -1), tail=rot(-70), ear_right=rot(-20), ear_left=rot(-20), beard=rot(20))
PAW_UP = THREAT | Pose(front_leg_right=rot(-6) + pos(0, 1, 0))
PAW_BACK = THREAT | Pose(front_leg_right=rot(-20))
LUNGE = 4   # texels forward
HOOK = THREAT | Pose(body=pos(0, 0, -LUNGE), head=rot(25) + pos(0, 1, -1), tail=rot(-80))
POSES = {"grazing": GRAZING, "lying": LYING, "rolled": ROLLED, "threat": THREAT, "paw_up": PAW_UP, "hook": HOOK}


def build(variant=None):
    mob = Model("bison")

    body = mob.add(Part("body", pivot=(0, 18, -2)))
    chest = body.add(Box("chest", (16, 14, 16))).at((-8, 11, -16))
    body.add(Box("hump", (14, 4, 12))).at((-7, 25, -15))
    rump = body.add(Box("rump", (14, 11, 15))).at((-7, 12, -1))

    # The neck (notes 17, 18): its own part, inside the chest at rest; while grazing it tilts
    # about half as far as the head, so it fills the gap without its end leaving the chest.
    neck = body.add(Part("neck", pivot=(0, 14, -9)))
    neck.add(Box("neck", (8, 8, 7))).at((-4, 14, -16))
    head = body.add(Part("head", pivot=(0, 20, -15)))   # the neck, inside the chest's front
    skull = head.add(Box("skull", (10, 10, 8))).at((-5, 13, -23))
    head.add(Box("muzzle", (8, 6, 3))).attach(skull, "front", align=["bottom"])
    for side, sign in (("right", 1), ("left", -1)):
        x = 5 if sign > 0 else -7
        head.add(Box(f"horn_{side}", (2, 2, 2))).at((x, 20, -21))
        head.add(Box(f"horn_tip_{side}", (1, 2, 1))).at((x + (1 if sign > 0 else 0), 22, -21))
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).at((5, 17, -19))
    ear.pivot = ear_box.point("left", "bottom", "back")
    head.add(mirror(ear))
    beard = head.add(Part("beard"))
    beard_plane = beard.add(Box("beard", (6, 4, 0))).at((-3, 9, -20))
    beard.pivot = beard_plane.point("top")

    # Hair hanging back from the hump's top edge over the back, for tufts in the texture (note 1)
    shag = body.add(Part("shag", rotation=(-45, 0, 0)))
    shag_plane = shag.add(Box("shag", (14, 6, 0))).at((-7, 23, -3))   # 6 -> 8 long (note 10), 8 -> 6 (notes 12, 13)
    shag.pivot = shag_plane.point("top")
    # Fluffier (note 10): hair hanging from the hump's side top edges, splayed out a little
    side = body.add(Part("shag_right", rotation=(0, 0, 20)))
    side_plane = side.add(Box("shag_right", (0, 5, 12))).at((7, 24, -15))
    side.pivot = side_plane.point("top")
    body.add(mirror(side))

    mane = body.add(Part("mane", rotation=(15, 0, 0)))   # hangs a little forward, clear of the swinging forelegs (note 16)
    mane_plane = mane.add(Box("mane", (14, 5, 0))).at((-7, 6, -16))
    mane.pivot = mane_plane.point("top")

    for name, hip, end, size in (("front_leg", chest, "front", (6, 12, 6)), ("hind_leg", rump, "back", (4, 13, 6))):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", size)).attach(hip, "bottom", align=["right", end], inset=1,
                                                         offset={**inward, "left": 1})
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", (2, 10, 2))).at((-1, 10, 14))
    # The tuft: one hair plane across the tail's end, not a block (notes 2 and 4)
    tail.add(Box("tail_tuft", (4, 5, 0))).at((-2, 6, 15))
    tail.pivot = tail_box.point("top", "front")

    walk(mob)
    idle(mob)
    graze(mob)
    wallow(mob)
    charge(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob



def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait); the heavy head nods, hair and tail follow."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=15, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    # The head nods after each front footfall (0.25, 0.75), deeper than the bear's: the heavy head.
    curve(anim, "head", "rotation", x=wave(4, 0.5, -0.1), y=wave(3, 1.0, -0.05))
    curve(anim, "tail", "rotation", x=wave(3, 0.5, -0.25), z=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(6, 0.5, -0.3))
    # Hair swings across its own surface, after the nod and the roll, later the further back.
    curve(anim, "beard", "rotation", x=wave(8, 0.5, -0.25))
    curve(anim, "mane", "rotation", x=wave(3, 0.5, -0.35))
    curve(anim, "shag", "rotation", x=wave(4, 0.5, -0.4))
    curve(anim, "shag_right", "rotation", z=wave(5, 1.0, -0.3))
    curve(anim, "shag_left", "rotation", z=wave(5, 1.0, -0.35))


def idle(mob):
    """Standing: slow breathing, a slow look around, an ear flick, a tail swish against flies."""
    anim = mob.animation("idle", 8.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.0), y=1.005 + wave(0.005, 2.0))
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(10, 8.0) + wave(2, 2.0, 0.3))
    curve(anim, "ear_right", "rotation", x=twitch(2.7, -18), z=twitch(2.7, -10))
    curve(anim, "ear_left", "rotation", x=twitch(6.1, -12))
    curve(anim, "tail", "rotation", z=twitch(4.2, 25, length=0.6) + twitch(4.9, -15, length=0.5))
    curve(anim, "beard", "rotation", x=wave(2, 4.0, -0.05))
    curve(anim, "mane", "rotation", x=wave(1.5, 2.0, -0.1))


def graze(mob):
    """Head down to the grass, slow chewing nods, then up again."""
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim)
    late = {"beard": 0.15, "mane": 0.2, "ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(1.0, GRAZING, ease="in_out", lag=late)
    t.hold(until=4.9, lag={})
    t.at(5.8, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(wave(3, 0.8), 1.3, 4.7))      # chewing nods, a tug at the grass
    t.add("beard", "rotation", x=between(wave(4, 0.8, -0.1), 1.3, 4.7))
    t.write()


def wallow(mob):
    """Lies down, rolls onto its left side and rubs its hump in the dust, kicks, gets up."""
    anim = mob.animation("wallow", 7.0, "once")
    t = Timeline(anim)
    late = {"tail": 0.15, "beard": 0.15, "mane": 0.15, "shag": 0.2, "shag_right": 0.2, "shag_left": 0.2}
    t.at(0, REST).at(1.2, LYING, ease="in", lag=late)        # drops heavily, speeds up into the ground
    t.at(2.0, ROLLED, ease="in_out", lag=late)
    t.hold(until=5.0, lag={})
    t.at(5.8, LYING, ease="in_out", lag=late)
    t.at(6.8, REST, ease="out", lag=late)                     # pushes up, slows into the stance
    # Rubbing: the body rocks on its shoulder, the free legs kick.
    t.add("body", "rotation", z=between(wave(6, 0.9), 2.1, 4.9), x=between(wave(3, 0.9, 0.25), 2.1, 4.9))
    t.add("front_leg_right", "rotation", x=between(wave(15, 0.45), 2.3, 4.7))
    t.add("hind_leg_right", "rotation", x=between(wave(15, 0.45, 0.5), 2.3, 4.7))
    t.write()


def charge(mob):
    """Warning: head low, tail up, the right forefoot paws twice; then a lunge with a hook of the horns."""
    anim = mob.animation("charge", 3.2, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_left"))
    late = {"tail": 0.15, "beard": 0.1, "mane": 0.12, "shag": 0.15, "shag_right": 0.15, "shag_left": 0.15}
    t.at(0, REST).at(0.5, THREAT, ease="in_out", lag=late)
    t.at(0.75, PAW_UP).at(0.95, PAW_BACK, ease="in").at(1.15, PAW_UP).at(1.35, PAW_BACK, ease="in")
    t.at(1.6, THREAT)
    t.at(2.0, HOOK, ease="in", lag=late)                      # explodes forward, the head hooks up
    t.hold(until=2.3, lag={})
    t.at(3.0, REST, ease="in_out", lag=late)
    t.write()
