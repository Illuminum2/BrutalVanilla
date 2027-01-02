"""The striped skunk (the main model).

Size: card 0.7 x 0.35 x 0.3 blocks -> about 11.2 long, 5.6 high, 4.8 wide texels. Nose to rump 12
(head 4 in front of the body 8), the back at 6, 6 wide: a texel wider than the card so the
legs can sit apart under an even, centred body, as the fox's 6-wide body does. The tail, carried
low out behind, comes on top of the length.

Built like the other small mammals (alpine_marmot/build.py): one body box, one head box with a snout box, ears
a texel deep, four straight legs of one box flush with the body's sides.

Part list (texels, w x h x l; z grows backwards):
  body                torso 6x4x8 (y 2..6, z -4..4), kept flat on top to carry the stripes
    head              skull 4x3x3 (1 in the torso), its top a texel below the back; snout 2x2x2 below its front
      ear_right/left  1x1x1 on the skull's top corners
    front_leg_right/left, hind_leg_right/left  2x3x2 each, 1 texel in the torso, 2 showing
    tail, tail_tip    4x3x5 out of the rump, its top in line with the back, and 4x4x5, a texel inside the first;
                      out behind, the bushy end drooping (note 2: both 4 wide)
  10 boxes.

Proportions against the torso length 8: head 4 long showing = 0.5 (vanilla fox 0.55), 4 wide of the body's 6;
legs 2 showing = 0.25: short-legged, low; the tail about 9 long, 4 wide: the huge bushy tail is the signature.

Signature features: the huge bushy tail; the white stripes on black (the texture's job).

Face (front of the skull, 4 wide x 3 high, top row first; E eye, S snout in front of it):
  E . . E   y 4    eyes at x -2 and +1 (columns 0 and 3), wrapping round to the skull's sides
  . S S .   y 3    snout 2 wide, centred, rows y 2..3, 2 long, the nose on its front top
  . S S .   y 2
  The white blaze runs up the middle column pair between the eyes.
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

TAIL_BEND = {"tail": 5, "tail_tip": 15}   # degrees at rest from the part before (+x lowers the far end)
TAIL_PARTS = tuple(TAIL_BEND)

# The walk (behaviour.md, Gait): a slow lateral-sequence shuffle, hind feet down a little longer.
SHUFFLE = {"hind_left": (0.0, 0.70), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.70), "fore_right": (0.75, 0.65)}
SWING = 22                # short legs: a little more swing than a heavy mob's for a busy, shuffling step
# The run (behaviour.md, Gait): a clumsy gallop near a half-bound. The hind feet land almost together, the left
# first, as every gait of the skunk begins; a moment later the fore feet one after the other.
RUN_DUTY, RUN_SWING = 0.2, 32
GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.05, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}
RUN = 0.34                # seconds a bound: stride 1.3 blocks at the plan's 3.9 blocks/s (#253)

# Poses (offsets from rest). On the head and chest, which reach forward from their pivots, -x tips
# the front down, +x up; on a leg +x swings the foot forward; on the tail -x lifts the far end; +y
# turns a part's right side forwards (the front swings to the mob's left).
# Raised, the tail is a plume: up, the fanned end arching over backwards.
TAIL_UP = Pose(tail=rot(-86) + scale(1.08, 1.05, 1), tail_tip=rot(4) + scale(1.1, 1.05, 1.15))
ALERT = TAIL_UP | Pose(head=rot(8) + pos(0, 0, 0.3))    # faces the threat, nose up, tail up and fanned
TURN = 50
# Broadside to the threat, the raised tail and the head towards it; the feet turn with the body.
SPRAYING = TAIL_UP | Pose(body=rot(0, TURN, 0), head=rot(4, -TURN, 0) + pos(-0.5, 0, 0))
# The nose just off the ground in front of the paws, the head tipped about its top edge, so no gap opens behind the ears.
# Only the head moves: the skunk shuffles on as it feeds, so the walk keeps the legs and the body.
EATING = Pose(head=rot(-22) + pos(0, 0, -0.3))
# Sleep: flat on the belly with the legs drawn up wholly inside the body, the chin on the ground, the tail laid round to
# the left on the ground.
LOW = 2
_TUCKED = Pose(front_leg_right=pos(-0.4, LOW + 0.4, 0), hind_leg_right=pos(-0.4, LOW + 0.4, 0))
TUCKED = _TUCKED | _TUCKED.mirrored()
SETTLE = Pose(head=rot(-12))                                    # a look at the spot
LYING = Pose(body=pos(0, -LOW, 0), tail=rot(-5), tail_tip=rot(-15)) | TUCKED
ASLEEP = LYING | Pose(head=rot(0, 25, 0), tail=rot(-5, -35, 0), tail_tip=rot(-15, -45, 0))
LOOKING = LYING | Pose(head=rot(8, -20, 0) + pos(0, 0.5, 0), tail=rot(-5, -20, 0), tail_tip=rot(-15, -25, 0))
# The stretch after getting up: the head and the tail up and long.
STRETCH = Pose(head=rot(14) + pos(0, 0, -0.4), tail=rot(-30), tail_tip=rot(-12))
POSES = {"alert": ALERT, "spraying": SPRAYING, "eating": EATING, "lying": LYING, "asleep": ASLEEP,
         "looking": LOOKING, "stretch": STRETCH}


def build(variant=None):
    mob = Model("striped_skunk")

    body = mob.add(Part("body", pivot=(0, 4, 0)))
    body.add(Box("torso", (6, 4, 8))).at((-3, 2, -4))

    head = body.add(Part("head", pivot=(0, 4, -4)))       # the neck, at the torso's front
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 2, -6))
    head.add(Box("snout", (2, 2, 2))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(1, 5, -4)))   # its inner bottom edge
    ear.add(Box("ear_right", (1, 1, 1))).at((1, 5, -5))
    head.add(mirror(ear))

    for name, z in (("front_leg_right", -4), ("hind_leg_right", 2)):
        leg = body.add(Part(name, pivot=(2, 3, z + 1)))
        leg.add(Box(name, (2, 3, 2))).at((1, 0, z))
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 5, 4), rotation=(TAIL_BEND["tail"], 0, 0)))
    tail.add(Box("tail", (4, 3, 5))).at((-2, 3, 3))
    tip = tail.add(Part("tail_tip", pivot=(0, 4, 8), rotation=(TAIL_BEND["tail_tip"], 0, 0)))
    tip.add(Box("tail_tip", (4, 4, 5))).at((-2, 2, 7))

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
    curve(anim, "head", "rotation", x=wave(1.5, 1.0, -0.05))           # a small nod
    for i, part in enumerate(TAIL_PARTS):                              # each section later and larger
        curve(anim, part, "rotation", y=wave(4 + 4 * i, 1.0, -0.1 - 0.1 * i))
    return result


def run(mob):
    """The clumsy gallop when it hurries, near a half-bound: the hind feet push off almost together, the fore
    feet land one after the other. The body rocks once a bound, nose up as the hind feet push and down onto the
    fore feet; the low head is held against the rocking, the tail streams out behind."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(3, RUN, 0.05), heave=wave(0.4, RUN, -0.125)))
    curve(anim, "head", "rotation", x=wave(-3, RUN, 0.05))
    for part, raised, amount, late in (("tail", -8, 3, 0.15), ("tail_tip", -12, 4, 0.25)):   # nearly level out behind
        curve(anim, part, "rotation", x=raised + wave(amount, RUN, -late))
    return result


def breathe(mob):
    """Breathing while it stands, fast as a small animal's: one breath a second, the body up to 3 % wider and a third as
    much higher. Head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 1.0), y=1.005 + wave(0.005, 1.0))


def sniff(mob):
    """A gesture: the nose dips to the ground once and comes up again."""
    anim = mob.animation("sniff", 1.0, "once")
    curve(anim, "head", "rotation", x=between(-16, 0.0, 1.0, fade=0.45))


def eat_ground(mob):
    """The head goes down (the way in), the nose works along the ground once from side to side, lifting a little on
    the way (the loop section); the head comes up again. Only the head moves."""
    anim = mob.animation("eat_ground", 2.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.5, EATING).hold(until=0.6).hold(until=1.6).hold(until=1.7).at(2.2, REST)
    t.add("head", "rotation", x=between(1.5 - wave(1.5, 1.0, 0.25 - 0.6), 0.6, 1.6, fade=0.01),   # only ever up from the ground
          y=between(wave(7, 1.0, -0.6), 0.55, 1.65, fade=0.05))
    t.write()


def sleep(mob):
    """A look at the spot, down onto the belly with the legs drawn up under it, the head turned a little to the left
    and the tail laid round that side on the ground. Asleep (the loop section): one slow breath. The way out: it lifts the
    head and looks round; gets up (the card's hurry stretch); stretches, nose and tail up; and shakes itself
    once, head first, the tail last."""
    anim = mob.animation("sleep", 8.4, "once")
    t = Timeline(anim, tolerance={"scale": 0.0005})
    late = {"tail": 0.1, "tail_tip": 0.2}
    t.at(0, REST).at(0.4, SETTLE)
    t.at(1.0, LYING, ease="in")                                           # drops onto the belly
    t.at(1.8, ASLEEP, lag=late)
    t.hold(until=2.2, lag={}).hold(until=4.2, lag={})                     # asleep: keys on the loop's ends
    t.at(5.0, LOOKING, lag=late).hold(until=5.5, lag={})
    t.at(6.3, REST, lag=late)                                             # stands up
    t.at(6.8, STRETCH, lag=late).hold(until=7.2, lag={})
    t.at(7.6, REST, lag=late).hold(until=8.4, lag={})
    t.add("body", "scale", x=between(0.012 - wave(0.012, 2.0, 0.25 - 1.1), 2.2, 4.2, fade=0.01))
    for part, amount, delay in (("head", 12, 0.0), ("tail", 8, 0.1), ("tail_tip", 10, 0.16)):   # the shake, head first
        t.add(part, "rotation", z=between(wave(amount, 0.5, -(7.6 + delay) / 0.5), 7.6 + delay, 8.1 + delay, fade=0.15))
    t.write()


def stamp(leg, start, length=0.3):
    """One stamp: the foot swings a little forward and up, and down onto its spot again."""
    def bump(t):
        s = (np.asarray(t, dtype=float) - start) / length
        return np.where((s > 0) & (s < 1), np.sin(np.pi * np.clip(s, 0, 1)) ** 2, 0.0)
    leg("rotation", x=lambda t: 16 * bump(t))
    leg("position", y=lambda t: 0.6 * bump(t))


def warn(mob):
    """Tail up and fanned (the way in), then the display (the loop section): one stamp of each front foot; then
    down again."""
    anim = mob.animation("warn", 2.4, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    lag = {"tail_tip": 0.12}
    t.at(0, REST).at(0.4, ALERT, ease="overshoot", amount=0.08, lag=lag)
    t.hold(until=0.7, lag={}).hold(until=1.7, lag={}).hold(until=1.8, lag={})
    t.at(2.25, REST, lag=lag).hold(until=2.4, lag={})
    for side, start in (("right", 0.75), ("left", 1.25)):
        stamp(lambda channel, s=side, **axes: t.add(f"front_leg_{s}", channel, **axes), start)
    t.write()


def spray(mob):
    """Tail up, a hop round broadside, the tail and the head towards the threat; holds while it sprays, the tail
    pressing forward once (the loop section); a hop back and down."""
    anim = mob.animation("spray", 3.1, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01})   # so the loop section closes
    lag = {"tail_tip": 0.12}
    hop = Pose(body=pos(0, 1, 0))
    t.at(0, REST).at(0.35, TAIL_UP, ease="overshoot", amount=0.06, lag=lag)
    t.at(0.55, TAIL_UP.blend(SPRAYING, 0.5) | hop, ease="out", lag={}).at(0.75, SPRAYING, ease="in", lag={})
    t.hold(until=0.9, lag={}).hold(until=1.9, lag={}).hold(until=2.0, lag={})
    t.at(2.2, TAIL_UP.blend(SPRAYING, 0.5) | hop, ease="out", lag={}).at(2.4, TAIL_UP, ease="in", lag={})
    t.at(2.95, REST, lag=lag).hold(until=3.1, lag={})
    t.add("tail", "rotation", x=between(wave(3, 1.0, 0.25 - 0.9) - 3, 0.9, 1.9, fade=0.01))
    t.write()
