"""The platypus (the main model).

Size: the real animal is about 0.40 m from bill tip to rump and 0.12 m more of tail (Wikipedia: males
about 50 cm in all, females 43). Built at about 1.8 times life, as a small animal may be (style guide,
size), so the bill, the flat tail and the feet have texels at all: 12 texels (0.75 blocks) from bill
to rump, 15.9 (0.99) with the tail (the owner asked for the body one texel longer and the tail 4 to 5
long). Built like the other small mammals (alpine_marmot/build.py): one body box, one head box with the bill for a
snout, four straight legs of one box flush with the body's sides. The body is 4 high: the owner found 3 too flat
and 5 not flat enough. Next to the beaver (16.8 long, 8 high)
it is clearly the smaller animal (15.9 long with its longer tail, 5 high).

Part list (texels, w x h x l):
  body              torso 6x4x7 (y 1..5)
    head            skull 4x3x3 (1 inside the torso), narrower than the body, carried with no neck
                    bill 4x1x3, flat, on the skull's lower front
    front_leg_right/left, hind_leg_right/left  2x2x2 each, 1 texel in the torso, 1 showing; the webbed front
                    paddles are painted and animated
    tail            flat paddle 4x1x5 (1 inside the torso), resting 14 degrees down
  8 boxes.

Proportion sheet (against the torso length 7):
  height 5 over length 15.9 = 0.31 (beaver 8 over 16.8 = 0.48): lower than the beaver, not a slab
  head + bill 5 long in front of the torso = 0.71 (beaver 0.62); the bill alone 3 = 0.43, the signature
  skull width 4 = 0.67 of the torso's 6 (beaver 0.75); bill as wide as the skull, as in the photos
  body section 6 wide x 4 high above the belly (beaver 8 x 6)
  legs 1 visible under the belly = 0.14: very low
  back top 5, head top 4: the back rises 1 behind the head
  tail 4 wide x 4 free = 0.67 of the torso's width, 0.57 of its length
  from the front and back the outline is the body's 6: nothing reaches past it

Young (build(form="young")): a juvenile just out of the burrow, the adult's proportions with the bill
and the torso a texel shorter (bill 4x1x2, torso 6x4x6, tail 4x1x4): 13.9 texels long; softer fur.

Signature features: the broad flat bill, the flat paddle tail, the low rounded body on short feet.

Face (front of the head, 4 wide, top row first; E eye on the skull's side, B bill):
  # # # #     y 3   skull 4 wide and 3 high
  E # # E     y 2   eyes on its outer columns, in the groove just above the bill
  B B B B     y 1   bill 4 wide and 1 high, 3 long in front of the skull
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures a form may change: the young's bill and torso are a texel shorter.
BILL_LENGTH = {None: 3, "young": 2}
TORSO_LENGTH = {None: 7, "young": 6}
TAIL_LENGTH = {None: 5, "young": 4}   # 1 texel of it inside the torso

# Poses: offsets from rest. +x raises the front of the body and the nose, swings a leg's foot
# forward and raises the tail (it rests TAIL_DROOP degrees down); on a right leg +z spreads the foot out.
TAIL_DROOP = 14
HIND_HIPS = (0, 2, 3)  # the hind legs' pivots: the body tips nose-down about them to dig
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
ALL = ("body", "head", "tail") + LEGS
# In water: the hind feet trail back and splayed, the tail level, both steering.
_TRAIL = Pose(hind_leg_right=rot(-70, 0, 20), tail=rot(-TAIL_DROOP))
TRAIL = _TRAIL | _TRAIL.mirrored()
_PADDLE = Pose(front_leg_right=rot(-10, 0, 35))      # the front paddles out to the sides
SWIMMING = TRAIL | _PADDLE | _PADDLE.mirrored()
FORAGING = SWIMMING | Pose(body=rot(-12) + pos(0, 0.5, 0), head=rot(-14))  # nose-down over the bottom
_SPREAD = Pose(front_leg_right=rot(15, 0, 60), hind_leg_right=rot(-60, 0, 35))
FLOATING = Pose(tail=rot(-TAIL_DROOP), head=rot(4)) | _SPREAD | _SPREAD.mirrored()  # flat on the surface
# The front low, the paws reached out beside the head, where their scraping shows; the bill just off the earth.
_SCRAPE = Pose(front_leg_right=rot(35, 0, 45) + pos(0.5, 0, -0.5))
DIGGING = Pose(body=rot(-4, about=HIND_HIPS), head=rot(1)) | _SCRAPE | _SCRAPE.mirrored()
# Lying: the belly on the ground, the legs folded wholly inside the body.
_TUCK = Pose(front_leg_right=pos(-0.4, 1.4, 0.4), hind_leg_right=pos(-0.4, 1.4, -0.4))
LYING = Pose(body=pos(0, -1, 0), tail=rot(-2)) | _TUCK | _TUCK.mirrored()
CURLED = LYING | Pose(head=rot(0, -25, 0) + pos(0.3, 0, 0), tail=rot(-2, 25, 0))   # the bill flat on the ground
_REACH = Pose(front_leg_right=rot(30))
STRETCH = Pose(body=rot(-6, about=HIND_HIPS), head=rot(10)) | _REACH | _REACH.mirrored()
POSES = {"swimming": SWIMMING, "foraging": FORAGING, "floating": FLOATING, "digging": DIGGING,
         "lying": LYING, "curled": CURLED, "stretch": STRETCH}

# The walk: a sprawled lateral-sequence walk, three feet down most of the time (behaviour.md, Gait).
SPRAWL_WALK = {"hind_left": (0.0, 0.7), "fore_left": (0.25, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.75, 0.7)}
STROKE, STROKE_SWING = 0.5, 45   # seconds a paddle stroke, degrees each way: the plan's 0.86 blocks/s (#253)
RUN, RUN_SWING = 0.44, 40   # seconds a trot stride: a 0.42 block stride, the plan's 0.95 blocks/s (#253)


def build(form=None):
    mob = Model("platypus")

    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (6, 4, TORSO_LENGTH[form]))).at((-3, 1, -3))

    head = body.add(Part("head", pivot=(0, 2, -3)))   # the head's back edge, at the torso's front
    skull = head.add(Box("skull", (4, 3, 3))).attach(torso, "front", align=["bottom"], inset=1)
    head.add(Box("bill", (4, 1, BILL_LENGTH[form]))).attach(skull, "front", align=["bottom"])

    for name, z in (("front_leg", -3), ("hind_leg", TORSO_LENGTH[form] - 5)):
        leg = Part(f"{name}_right", pivot=(2, 2, z + 1))
        leg.add(Box(f"{name}_right", (2, 2, 2))).at((1, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    back = TORSO_LENGTH[form] - 3
    tail = body.add(Part("tail", pivot=(0, 3, back - 1), rotation=(TAIL_DROOP, 0, 0)))
    tail.add(Box("tail", (4, 1, TAIL_LENGTH[form]))).at((-2, 2, back - 1))

    walk(mob)
    run(mob)
    breathe(mob)
    swim(mob)
    graze(mob)
    float_(mob)
    dig(mob)
    sleep(mob)

    name = "platypus" if form is None else f"platypus_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob


def walk(mob):
    """The sprawled walk: the body swings from side to side (yaw) and rolls over the planted legs, as a
    lizard's; the head swings back against it to keep pointing ahead, the tail follows late."""
    anim = mob.animation("walk", 0.8, "loop")
    gait.walk(mob, anim, SPRAWL_WALK, swing=22, body=gait.body_motion(roll=1.5, yaw=3, heave=0.1, sway=0.15))
    gait.follow(anim, "head", "body", lag=0.0, scale=(0, -0.7, 0))
    gait.follow(anim, "tail", "body", lag=0.1, scale=(0, 1.5, 0.5))


def run(mob):
    """The running trot to the water, on the diagonals; the tail bounces late."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, gait.TROT, swing=RUN_SWING, body=gait.body_motion(heave=wave(0.15, RUN)))
    curve(anim, "head", "rotation", x=2 + wave(-0.5, RUN, -0.05))
    curve(anim, "tail", "rotation", x=-6 + wave(4, RUN, -0.2))


def breathe(mob):
    """Breathing, the small row (docs/mobs/animating.md#ambients): one breath in 1 s, the body 0 to 4 %
    wider (a quarter of a texel on its 6) and a third of that higher."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 1.0), y=1.007 + wave(0.007, 1.0))


def swim(mob):
    """Rows with the front paddles in turn, one stroke each per STROKE; the hind feet trail splayed and the
    tail steers with small slow beats; the body yaws a little with each stroke. The paddles push back past
    the body as fast as the game moves it (#253)."""
    anim = mob.animation("swim", STROKE, "loop")
    base = SWIMMING
    for leg, phase in (("front_leg_right", 0.0), ("front_leg_left", 0.5)):
        rx, _, rz = base.parts[leg].rotation
        curve(anim, leg, "rotation", x=rx + wave(STROKE_SWING, STROKE, phase), z=rz + wave(8, STROKE, phase + 0.25))
    for leg in ("hind_leg_right", "hind_leg_left"):
        rx, ry, rz = base.parts[leg].rotation
        curve(anim, leg, "rotation", x=rx + wave(4, STROKE, 0.1), z=rz)
    curve(anim, "body", "rotation", y=wave(2, STROKE, 0.25))
    curve(anim, "head", "rotation", y=wave(-1.5, STROKE, 0.25))
    curve(anim, "tail", "rotation", x=-11 + wave(3, STROKE, -0.1), y=wave(6, STROKE, 0.1))


def graze(mob):
    """Foraging on the bottom: nose-down, the bill swept side to side over the gravel, the front paddles
    holding it in place. The loop section (the card's [play], 0.9 to 2.1 s) is one sweep there and back."""
    anim = mob.animation("graze", 3.0, "once")
    # SwimDriver sets the depth by the bill. Leave it room to dig below the feet as it sweeps.
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.005})   # so the loop section closes
    t.at(0, REST).at(0.6, FORAGING, lag={"tail": 0.1})
    t.hold(until=2.4, lag={})
    t.at(2.9, REST, lag={"tail": 0.1})
    t.add("head", "rotation", y=between(wave(16, 1.2), 0.6, 2.4))
    t.add("body", "rotation", z=between(wave(2, 1.2, 0.1), 0.6, 2.4))
    t.add("front_leg_right", "rotation", x=between(wave(12, 1.2), 0.6, 2.4))
    t.add("front_leg_left", "rotation", x=between(wave(12, 1.2, 0.5), 0.6, 2.4))
    t.write()


def float_(mob):
    """Lying flat at the surface after a dive, the feet spread, chewing what it brought up: a slow
    nod of the head and one sway of the tail (the loop section, 0.9 to 2.1 s)."""
    anim = mob.animation("float", 3.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST).at(0.6, FLOATING, lag={"tail": 0.1})
    t.hold(until=2.4, lag={})
    t.at(2.9, REST, lag={"tail": 0.1})
    t.add("head", "rotation", x=between(wave(2, 1.2), 0.6, 2.4))
    t.add("tail", "rotation", y=between(wave(4, 1.2), 0.6, 2.4))
    t.write()


def dig(mob):
    """Digging into a bank: the front tips down about the hind hips, the front paws reach out beside
    the head and scrape in turn. The loop section, 0.7 to 1.7 s, is one stroke of each paw, the head nodding once; the
    hind feet stay braced."""
    anim = mob.animation("dig", 2.5, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), ground=True, loose=("head",),
                 tolerance={"rotation": 0.1, "position": 0.005})   # so the loop section closes
    t.at(0, REST).at(0.4, DIGGING, lag={"tail": 0.05})
    t.hold(until=2.0, lag={})
    t.at(2.45, REST, lag={"tail": 0.05})
    t.add("front_leg_right", "rotation", x=between(wave(30, 1.0), 0.4, 2.0, fade=0.2))
    t.add("front_leg_left", "rotation", x=between(wave(30, 1.0, 0.5), 0.4, 2.0, fade=0.2))
    t.add("head", "rotation", x=between(wave(1.5, 1.0), 0.4, 2.0, fade=0.2))
    t.add("body", "rotation", z=between(wave(2, 1.0), 0.4, 2.0, fade=0.2))
    t.write()


def sleep(mob):
    """The way in: sinks onto the belly, then lays the head and tail a little to one side. Asleep, the loop section
    2.6 to 4.6 s: one slow breath. The way out: lifts the head and looks round, gets up (the hurry stretch, 6.1 to
    7.1 s), stretches low in front and shakes once, from the head to the tail."""
    anim = mob.animation("sleep", 9.3, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.0, LYING)
    t.at(2.0, CURLED, lag={"tail": 0.2})
    t.hold(until=4.8, lag={})                                            # asleep
    t.at(5.6, LYING | Pose(head=rot(6, 20, 0)))                          # looks round
    t.hold(until=6.1, lag={})
    t.at(7.1, REST)                                                      # gets up
    t.at(7.6, STRETCH).hold(until=7.9, lag={})
    t.at(8.4, REST).hold(until=9.3, lag={})
    t.add("body", "scale", x=between(0.02 + wave(0.02, 2.0), 2.2, 4.8), y=between(0.007 + wave(0.007, 2.0), 2.2, 4.8))
    for part, amount, delay in (("head", 10, 0.0), ("tail", 8, 0.1)):
        t.add(part, "rotation", z=between(wave(amount, 0.5, -delay / 0.5), 8.5 + delay, 9.0 + delay, fade=0.2))
    t.write()
