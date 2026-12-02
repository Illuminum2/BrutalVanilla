"""The striped skunk (the main model).

Size: card 0.7 x 0.35 x 0.3 blocks -> about 11.2 long, 5.6 high, 4.8 wide texels. Nose to rump 12
(head 4 in front of the body 8), the rump's top at 6, 6 wide: a texel wider than the card so the
legs can sit apart under an even, centred body, as the fox's 6-wide body does. The tail, carried
low out behind, comes on top of the length.

Part list (texels, w x h x l; z grows backwards):
  body              rump 6x4x3 (y 2..6, z 1..4): carries the hind legs and the tail
    waist           waist 6x4x4 (y 2..6, z -2..2), a texel inside rump and chest, 2 showing:
                    the middle joint of the U bend in spray (behaviour.md), as a neck is
      chest         chest 6x3x3 (y 2..5, z -4..-1), a texel lower than the rump: the arched back
        head        skull 4x3x2 (y 2..5, z -6..-4, against the chest; note 14), snout 2x2x2 below
                    its front (y 2..4, z -8..-6); carried low, top level with the chest
          ear_right/left  plane 1x1x0 on the skull's top back corners
        front_leg_right/left  2x3x2 (y 0..3), flush with the chest's sides, 2 showing
    hind_leg_right/left   2x4x2 (y 0..4), flush with the rump's sides at its back, 2 showing
    tail, tail_mid, tail_tip  4x3x4, 4x4x4, 4x4x3 (note 2: all 4 wide), each a texel inside the one
                    before, the first a texel inside the rump (note 3), bent -5, -5, +15: out behind,
                    a little up, the bushy end drooping
  14 boxes (with the two ear planes; the neck of note 15 taken out again, note 16).

Proportion sheet (against the body length 8, z -4..4):
  head 4 long showing (skull 2 + snout 2) = 0.5 of the body; vanilla fox 6/11 = 0.55: a small,
    pointed head for a carnivore of this size
  head 4 wide of the body's 6 = 0.67 (fox 8/6): narrower than the body, the bulk is behind
  legs 2 showing below the belly = 0.25 of the body (fox 6/11 = 0.55): short-legged, low
  rump 6 high to the chest's 5 and the head's 5: the arched back, highest over the hips
  tail 4+4+3 = 11 less the overlaps, about 8 long = 1.0 of the body, 4 wide (note 2), deeper than wide:
    the huge bushy tail is the signature

Signature features: the huge bushy tail; the arched back rising to the hips; the white stripes on
black (the texture's job, so the back is kept flat and broad to carry them).

Face (front of the skull, 4 wide x 3 high, top row first; E eye, S snout in front of it):
  E . . E   y 4    eyes at x -2 and +1 (columns 0 and 3), wrapping round to the skull's sides
  . S S .   y 3    snout 2 wide, centred, rows y 2..3, 2 long, the nose on its front top
  . S S .   y 2
  The white blaze runs up the middle column pair between the eyes.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The tail's sections from the rump out: name, (width, height, length), bend from the one before
# (degrees, -x lifts the far end). Each overlaps the one before by a texel, the first the rump; each
# turns about the end of that overlap. Note 2: all 4 wide. Note 3: the first tilted -15 -> -5 so no
# gap opens under it at the rump, tail_mid +10 -> -5 so it and the tip keep their angle.
TAIL = (("tail", (4, 3, 4), -5), ("tail_mid", (4, 4, 4), -5), ("tail_tip", (4, 4, 3), 15))
TAIL_PARTS = tuple(name for name, _, _ in TAIL)

# The walk (behaviour.md, Gait): a slow lateral-sequence shuffle, hind feet down a little longer.
SHUFFLE = {"hind_left": (0.0, 0.70), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.70), "fore_right": (0.75, 0.65)}
SWING = 22                # short legs: a little more swing than a heavy mob's for a busy, shuffling step

# Poses (offsets from rest). On the head and chest, which reach forward from their pivots, -x tips
# the front down, +x up; on a leg +x swings the foot forward; on the tail -x lifts the far end; +y
# turns a part's right side forwards (the front swings to the mob's left).
SNIFF = Pose(head=rot(-18))
DIG = Pose(head=rot(-24) + pos(0, -0.3, 0))
TAIL_UP = Pose(tail=rot(-80), tail_mid=rot(-5) + scale(1.25, 1.15, 1), tail_tip=rot(-10) + scale(1.3, 1.2, 1))
ALERT = TAIL_UP | Pose(head=rot(8))                     # faces the threat, nose up, tail up and fanned
# The U bend: the waist and the chest each turn about half of it, the head looks back the rest of
# the way; the rump and hind legs stay, the tail straight up and fanned at the threat. Notes 12, 13:
# no sideways shift; note 16: the front legs turn with the chest, no counter-turn.
U_BEND = TAIL_UP | Pose(waist=rot(0, 30, 0), chest=rot(0, 35, 0), head=rot(5, 35, 0))
POSES = {"sniff": SNIFF, "dig": DIG, "alert": ALERT, "u_bend": U_BEND}


def build(variant=None):
    mob = Model("skunk")

    body = mob.add(Part("body", pivot=(0, 4, 2)))
    body.add(Box("rump", (6, 4, 3))).at((-3, 2, 1))

    waist = body.add(Part("waist", pivot=(0, 4, 1)))       # hinged at the rump's front face
    waist.add(Box("waist", (6, 4, 4))).at((-3, 2, -2))

    chest = waist.add(Part("chest", pivot=(0, 4, -1)))     # hinged at the waist's showing front
    chest.add(Box("chest", (6, 3, 3))).at((-3, 2, -4))

    head = chest.add(Part("head", pivot=(0, 4, -4)))       # the neck, at the chest's front
    skull = head.add(Box("skull", (4, 3, 2))).at((-2, 2, -6))   # note 14: no texel inside the chest
    head.add(Box("snout", (2, 2, 2))).attach(skull, "front", align=["bottom"])
    for side in ("right", "left"):
        ear = head.add(Part(f"ear_{side}"))
        x = 1 if side == "right" else -2
        ear.add(Box(f"ear_{side}", (1, 1, 0))).at((x, 5, -4))
        ear.pivot = (x + (0 if side == "right" else 1), 5, -4)   # its inner bottom edge

    front = chest.add(Part("front_leg_right", pivot=(2, 3, -3)))
    front.add(Box("front_leg_right", (2, 3, 2))).at((1, 0, -4))
    chest.add(mirror(front))

    hind = body.add(Part("hind_leg_right", pivot=(2, 4, 3)))
    hind.add(Box("hind_leg_right", (2, 4, 2))).at((1, 0, 2))
    body.add(mirror(hind))

    parent, z = body, 3
    for i, (name, (w, h, length), bend) in enumerate(TAIL):
        y = 6 - h                                            # the sections' tops in line with the rump's
        section = parent.add(Part(name, pivot=(0, y + h // 2 + (0 if i else 1), z + 1),
                                  rotation=(bend, 0, 0)))
        section.add(Box(name, (w, h, length))).at((-w // 2, y, z))
        parent, z = section, z + length - 1

    walk(mob)
    idle(mob)
    warn(mob)
    spray(mob)

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob


def walk(mob):
    """The shuffle: the body rolls onto the planted side, the rump bobs, the tail sways late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, SHUFFLE, swing=SWING,
                       body=gait.body_motion(roll=1.5, pitch=1, heave=0.2, surge=0.2, sway=0.1))
    curve(anim, "head", "rotation", x=wave(-1.5, 0.5, -0.05))          # a small nod, against the pitch
    for i, part in enumerate(TAIL_PARTS):                              # each section later and larger
        curve(anim, part, "rotation", y=wave(3 + 2 * i, 1.0, -0.1 - 0.06 * i), x=wave(1.5, 0.5, -0.1 - 0.05 * i))
    for side in ("right", "left"):
        curve(anim, f"ear_{side}", "rotation", x=wave(5, 0.5, -0.15))
    return result


def lift(t, start, height=0.4, length=0.3):
    """A foot's rise over one step: up to `height` texels and down again over `length` seconds."""
    s = (np.asarray(t, dtype=float) - start) / length
    return np.where((s >= 0) & (s <= 1), height * np.sin(np.pi * np.clip(s, 0, 1)), 0.0)


def idle(mob):
    """Nose to the ground, sniffing; looks round; scratches at the ground with the front paws in turn."""
    anim = mob.animation("idle", 8.0, "loop")
    t = Timeline(anim)
    late = {"tail": 0.08, "tail_mid": 0.12, "tail_tip": 0.16}
    t.at(0, REST).at(0.6, SNIFF, lag=late).hold(until=2.3)
    for start, turn in ((2.3, 30), (3.3, -25)):
        t.at(start + 0.35, Pose(head=rot(-4, turn, 0)), ease="out").hold(until=start + 0.9)
    t.at(4.6, REST)
    t.at(5.0, DIG).hold(until=6.7)
    t.at(7.2, REST, lag=late).hold(until=8.0, lag={})
    t.add("head", "rotation", x=between(wave(2, 0.25), 0.7, 2.2))       # the nose working
    for side, phase in (("right", 0), ("left", 0.5)):                   # the scratch, paws in turn
        t.add(f"front_leg_{side}", "rotation", x=between(lambda s, f=wave(18, 0.4, phase): f(s) - 6, 5.1, 6.6))   # pulls back, clear of the head
        t.add(f"front_leg_{side}", "position", y=between(lambda s: 0.3, 5.1, 6.6))   # clear of the ground
    t.add("waist", "scale", x=0.01 + wave(0.01, 2), y=0.005 + wave(0.005, 2))   # breathing, on top of scale 1
    t.add("ear_right", "rotation", x=twitch(3.0, -25, 0.25))
    t.add("ear_left", "rotation", x=twitch(6.9, -25, 0.25))
    for i, part in enumerate(TAIL_PARTS):
        t.add(part, "rotation", y=wave(2 + i, 4, -0.05 * i))
    t.write()


def warn(mob):
    """Tail up and fanned, the front feet stamped in turn, a short hop forward, then down again."""
    anim = mob.animation("warn", 3.0, "once")
    t = Timeline(anim)
    lag = {"tail_mid": 0.06, "tail_tip": 0.12}
    t.at(0, REST).at(0.35, ALERT, ease="overshoot", amount=0.08, lag=lag).hold(until=1.55)
    # notes 10, 11: the hop is straight up and down, in place
    t.at(1.72, ALERT | Pose(body=pos(0, 1, 0)), ease="out")
    t.at(1.88, ALERT, ease="in").hold(until=2.4)
    t.at(2.85, REST, lag=lag)
    for i, at in enumerate((0.45, 0.75, 1.05, 1.35)):                   # the stamps, right first
        side = "right" if i % 2 == 0 else "left"
        t.add(f"front_leg_{side}", "rotation", x=twitch(at, 24, 0.25))
        t.add(f"front_leg_{side}", "position", y=lambda s, a=at: lift(s, a, 0.5, 0.25))
    t.add("tail_tip", "rotation", x=between(wave(3, 0.2), 0.4, 2.4))     # the raised hair quivering
    t.write()


def spray(mob):
    """Tail up, bends into a U so head and rear both face the threat, holds while it sprays."""
    anim = mob.animation("spray", 3.4, "once")
    t = Timeline(anim)
    lag = {"tail_mid": 0.06, "tail_tip": 0.12, "head": 0.08}
    t.at(0, REST).at(0.4, TAIL_UP, ease="overshoot", amount=0.06, lag=lag)
    t.at(1.0, U_BEND, lag={"chest": 0.06, "head": 0.12}).hold(until=2.5)
    t.at(3.15, REST, lag={"waist": 0.1, "tail": 0.15, "tail_mid": 0.2, "tail_tip": 0.25})
    for i, side in enumerate(("left", "right")):                          # the fore feet step round
        first, second = 0.45 + 0.2 * i, 2.65 + 0.2 * i
        t.add(f"front_leg_{side}", "rotation", x=twitch(first, 18, 0.25) + twitch(second, 18, 0.25))
        # lifted while it swings: a box leg turning about its top dips a corner below the ground
        t.add(f"front_leg_{side}", "position", y=lambda s, a=first, b=second: lift(s, a) + lift(s, b))
    t.add("tail", "rotation", z=between(wave(2, 0.15), 1.2, 2.3))         # the spray's jolt
    t.add("head", "rotation", y=between(wave(4, 1.0), 1.1, 2.4))          # keeps the threat in view
    t.write()
