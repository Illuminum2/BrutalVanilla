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
# The run (behaviour.md, Gait): a clumsy gallop near a half-bound. The hind feet land almost together, the left
# first, as every gait of the skunk begins; a moment later the fore feet one after the other.
RUN_DUTY, RUN_SWING = 0.25, 26
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.05, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.24                # seconds a bound: stride 0.92 blocks, the plan's 3.9 blocks/s (#253)

# Poses (offsets from rest). On the head and chest, which reach forward from their pivots, -x tips
# the front down, +x up; on a leg +x swings the foot forward; on the tail -x lifts the far end; +y
# turns a part's right side forwards (the front swings to the mob's left).
SNIFF = Pose(head=rot(-18))
TAIL_UP = Pose(tail=rot(-80), tail_mid=rot(-5) + scale(1.25, 1.15, 1), tail_tip=rot(-10) + scale(1.3, 1.2, 1))
ALERT = TAIL_UP | Pose(head=rot(8))                     # faces the threat, nose up, tail up and fanned
# The U bend: the waist and the chest each turn about half of it, the head looks back the rest of
# the way; the rump and hind legs stay, the tail straight up and fanned at the threat. Notes 12, 13:
# no sideways shift; note 16: the front legs turn with the chest, no counter-turn.
U_BEND = TAIL_UP | Pose(waist=rot(0, 30, 0), chest=rot(0, 35, 0), head=rot(5, 35, 0))
EATING = Pose(head=rot(-26))                            # the nose just off the ground in front of the paws
# Sleep: flat on the belly (it is 2 texels off the ground at rest) with the legs drawn up into the body, a little in
# from its sides so their faces do not lie in the body's; curled round to the left, the head against the flank, the
# tail over it.
LOW = 2
_TUCKED = Pose(front_leg_right=pos(-0.3, LOW, 0), hind_leg_right=pos(-0.3, LOW, -0.3))
TUCKED = _TUCKED | _TUCKED.mirrored()
SETTLE = Pose(head=rot(-12))                                    # a look at the spot
DOWN = Pose(body=pos(0, -LOW, 0), head=rot(3)) | TUCKED
CURLED = DOWN | Pose(waist=rot(0, 25, 0), chest=rot(0, 30, 0), head=rot(0, 45, 0) + pos(0, 0, -0.8),
                     tail=rot(-115, -10, 0), tail_mid=rot(-55, -10, 0), tail_tip=rot(-35, -10, 0))
WAKING = DOWN | Pose(waist=rot(0, 15, 0), chest=rot(0, 20, 0), head=rot(8, 15, 0), tail=rot(-60, -5, 0), tail_mid=rot(-20, 0, 0))
# The stretch after getting up: the chest low and the front legs reaching forward (lifted in their sockets so the
# feet stay on the ground), the rump left high, the nose and tail up.
STRETCH = Pose(chest=rot(-6), front_leg_right=rot(30) + pos(0, 0.4, 0), front_leg_left=rot(30) + pos(0, 0.4, 0),
               head=rot(14), tail=rot(-20), tail_mid=rot(-5), tail_tip=rot(-5))
POSES = {"sniff": SNIFF, "alert": ALERT, "u_bend": U_BEND, "eating": EATING, "down": DOWN, "curled": CURLED,
         "waking": WAKING, "stretch": STRETCH}


def build(variant=None):
    mob = Model("striped_skunk")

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
    run(mob)
    breathe(mob)
    sniff(mob)
    eat_ground(mob)
    sleep(mob)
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


def run(mob):
    """The clumsy gallop when it hurries, near a half-bound: the hind feet push off almost together, the fore
    feet land one after the other. The body rocks once a bound, nose up as the hind feet push and down onto the
    fore feet; the low head is held against the rocking, the tail streams out behind, each section later."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(2, RUN, 0.05), heave=wave(0.3, RUN, -0.125)))
    curve(anim, "head", "rotation", x=wave(-2, RUN, 0.0))
    for i, (part, raised) in enumerate(zip(TAIL_PARTS, (-8, -4, -12))):   # nearly level out behind, rippling
        curve(anim, part, "rotation", x=raised + wave(3 + 2 * i, RUN, -0.15 - 0.1 * i))
    return result


def breathe(mob):
    """Breathing while it stands, fast as a small animal's: one breath a second, the waist (the ribs between rump
    and chest) 0 to 3.5 % wider and a third as much higher. The chest and what hangs from it keep their size and
    place."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "waist", x=1.0175 + wave(0.0175, 1.0), y=1.006 + wave(0.006, 1.0))


def sniff(mob):
    """A gesture, the old idle's sniffing: the nose dips to the ground and works in quick nods, then comes up again."""
    anim = mob.animation("sniff", 1.6, "once")
    curve(anim, "head", "rotation", x=between(-18 + wave(2, 0.25), 0.0, 1.6, fade=0.4))


def lift(t, start, height=0.4, length=0.3):
    """A foot's rise over one step: up to `height` texels and down again over `length` seconds."""
    s = (np.asarray(t, dtype=float) - start) / length
    return np.where((s >= 0) & (s <= 1), height * np.sin(np.pi * np.clip(s, 0, 1)), 0.0)


def eat_ground(mob):
    """The head goes down (the way in), then nosing about on the ground for the food, quick bites at it and
    chewing with the nose just off the ground (the loop section, 0.45 to 3.45 s: one round of all three); the
    head comes up again. Only the head moves."""
    anim = mob.animation("eat_ground", 4.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.45, EATING).hold(until=3.45)
    t.at(3.9, REST, ease="out").hold(until=4.0)
    nosing, bites, chews = wave(1.5, 0.2), 3 - wave(3, 0.45, 0.25), 2.5 + wave(1.5, 0.25)   # only ever up from the ground
    t.add("head", "rotation", x=between(nosing, 0.45, 1.45) + between(bites, 1.35, 2.25) + between(chews, 2.15, 3.45),
          y=between(wave(6, 1.0), 0.45, 1.45))
    t.write()


def sleep(mob):
    """Curls up (the way in): a look at the spot, down onto the belly with the legs drawn under it, then the body
    bends round to the left, the head tucked against the flank, and the tail is laid forward over the back. Asleep (the
    loop section, 2.6 to 6.6 s): slow breathing, one breath in 2 s, and a twitch of the tail tip. The way out, one
    part after the other: it wakes and lifts the head; gets up (the card's hurry stretch, 7.6 to 8.6 s); stretches,
    the front legs reaching forward and the rump up; and shakes itself, head first, the tail last."""
    anim = mob.animation("sleep", 11.0, "once")
    t = Timeline(anim)
    tail_lag = {"tail": 0.1, "tail_mid": 0.2, "tail_tip": 0.3}
    t.at(0, REST).at(0.4, SETTLE)
    t.at(1.0, DOWN, ease="in")                                           # drops onto the belly
    t.at(2.0, CURLED, lag=tail_lag)
    t.hold(until=7.0, lag={})                                            # asleep
    t.at(7.5, WAKING, ease="out")                                        # wakes, the head comes up
    t.hold(until=7.6, lag={})
    t.at(8.6, REST)                                                      # uncurls and stands up
    quick = {part: lag / 2 for part, lag in tail_lag.items()}
    t.at(9.2, STRETCH, lag=quick).hold(until=9.5, lag={})
    t.at(9.9, REST, lag=quick)
    t.hold(until=11.0, lag={})
    t.add("waist", "scale", x=between(wave(0.03, 2.0), 2.35, 6.95))       # slow breathing
    t.add("tail_tip", "rotation", y=twitch(4.3, -8))
    decay = lambda s: np.clip(1 - (s - 10.0) / 0.8, 0, 1)
    for part, amount, delay in (("head", 12, 0.0), ("tail", 8, 0.06), ("tail_mid", 10, 0.1), ("tail_tip", 12, 0.14)):
        shake = wave(amount, 0.2, -delay / 0.2)                          # the shake, head first
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), 10.0, 10.9, fade=0.08))
    t.write()


def warn(mob):
    """Tail up and fanned (the way in), then the display (the loop section, 0.6 to 2.6 s): the front feet stamped
    in turn, two of each, a short hop in place and a still moment; then down again."""
    anim = mob.animation("warn", 3.35, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    lag = {"tail_mid": 0.06, "tail_tip": 0.12}
    t.at(0, REST).at(0.35, ALERT, ease="overshoot", amount=0.08, lag=lag).hold(until=1.75)
    # notes 10, 11: the hop is straight up and down, in place
    t.at(1.92, ALERT | Pose(body=pos(0, 1, 0)), ease="out")
    t.at(2.08, ALERT, ease="in").hold(until=2.75)
    t.at(3.2, REST, lag=lag)
    for i, at in enumerate((0.65, 0.95, 1.25, 1.55)):                   # the stamps, right first
        side = "right" if i % 2 == 0 else "left"
        t.add(f"front_leg_{side}", "rotation", x=twitch(at, 24, 0.25))
        t.add(f"front_leg_{side}", "position", y=lambda s, a=at: lift(s, a, 0.5, 0.25))
    t.add("tail_tip", "rotation", x=between(wave(3, 0.2), 0.4, 2.75))    # the raised hair quivering
    t.write()


def spray(mob):
    """Tail up, bends into a U so head and rear both face the threat, holds while it sprays (the loop section, 1.4
    to 3.2 s: two sweeps of the head, twelve jolts of the tail)."""
    anim = mob.animation("spray", 4.25, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    lag = {"tail_mid": 0.06, "tail_tip": 0.12, "head": 0.08}
    t.at(0, REST).at(0.4, TAIL_UP, ease="overshoot", amount=0.06, lag=lag)
    t.at(1.0, U_BEND, lag={"chest": 0.06, "head": 0.12}).hold(until=3.35)
    t.at(4.0, REST, lag={"waist": 0.1, "tail": 0.15, "tail_mid": 0.2, "tail_tip": 0.25})
    for i, side in enumerate(("left", "right")):                          # the fore feet step round
        first, second = 0.45 + 0.2 * i, 3.5 + 0.2 * i
        t.add(f"front_leg_{side}", "rotation", x=twitch(first, 18, 0.25) + twitch(second, 18, 0.25))
        # lifted while it swings: a box leg turning about its top dips a corner below the ground
        t.add(f"front_leg_{side}", "position", y=lambda s, a=first, b=second: lift(s, a) + lift(s, b))
    t.add("tail", "rotation", z=between(wave(2, 0.15), 1.2, 3.35))        # the spray's jolt
    t.add("head", "rotation", y=between(wave(4, 0.9), 1.1, 3.35))         # keeps the threat in view
    t.write()
