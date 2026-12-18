"""The platypus (the main model).

Size: the real animal is about 0.40 m from bill tip to rump and 0.12 m more of tail (Wikipedia: males
about 50 cm in all, females 43). Built at about 1.8 times life, as a small animal may be (style guide,
size), so the bill, the flat tail and the feet have texels at all: 12 texels (0.75 blocks) from bill
to rump, 15.9 (0.99) with the tail (the owner asked for the body one texel longer and the tail 4 to 5
long). The body follows the Eurasian beaver's build (a torso with a
smaller back box on it, feet under its corners) at a lower section: the owner found a single slab too
flat and a 2-high back not flat enough, so the back is 1 high. Next to the beaver (16.8 long, 8 high)
it is clearly the smaller animal (15.9 long with its longer tail, 5 high).

Part list (texels, w x h x l):
  body              torso 6x3x7, belly 1 texel off the ground; back 4x1x6 on it, a texel in from the
                    torso's sides and back, from its front edge
    head            skull 4x3x3 (1 inside the torso), narrower than the body, carried with no neck
                    bill 4x1x3, flat, on the skull's lower front
    front_leg_right/left  2x2x2 each, under the torso's front corners, flush with its sides and front
    hind_leg_right/left   2x2x2 each, under its back corners: all four feet alike (the owner: two
                          sizes of foot looked jarring); the webbed front paddles are painted and animated
    tail            flat paddle 4x1x5 (1 inside the torso), resting 11 degrees down, its tip just off the ground
  9 boxes.

Proportion sheet (against the torso length 7):
  height 5 over length 15.9 = 0.31 (beaver 8 over 16.8 = 0.48): lower than the beaver, not a slab
  head + bill 5 long in front of the torso = 0.71 (beaver 0.62); the bill alone 3 = 0.43, the signature
  skull width 4 = 0.67 of the torso's 6 (beaver 0.75); bill as wide as the skull, as in the photos
  body section 6 wide x 4 high above the belly (beaver 8 x 6)
  legs 2 high, 1 visible under the belly = 0.14 (beaver 3 high): very low
  back top 5, head top 4: the back rises 1 behind the head
  tail 4 wide x 4 free = 0.67 of the torso's width, 0.57 of its length
  from the front and back the outline is the body's 6: nothing reaches past it

Young (build(form="young")): a juvenile just out of the burrow, the adult's proportions with the bill
and the torso a texel shorter (bill 4x1x2, torso 6x3x6, back 4x1x5, tail 4x1x4): 13.9 texels long; softer fur.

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
# forward and raises the tail (it rests 11 degrees down); on a right leg +z spreads the foot out.
HIND_HIPS = (0, 2, 3)  # the hind legs' pivots: the body tips nose-down about them to dig
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
ALL = ("body", "head", "tail") + LEGS
# In water: the hind feet trail back and splayed, the tail level, both steering.
_TRAIL = Pose(hind_leg_right=rot(-70, 0, 20), tail=rot(-11))
TRAIL = _TRAIL | _TRAIL.mirrored()
_PADDLE = Pose(front_leg_right=rot(-10, 0, 35))      # the front paddles out to the sides
SWIMMING = TRAIL | _PADDLE | _PADDLE.mirrored()
FORAGING = SWIMMING | Pose(body=rot(-15), head=rot(-15))                    # nose-down over the bottom
_SPREAD = Pose(front_leg_right=rot(15, 0, 60), hind_leg_right=rot(-60, 0, 35))
FLOATING = Pose(tail=rot(-11), head=rot(4)) | _SPREAD | _SPREAD.mirrored()  # flat on the surface
DIGGING = Pose(body=rot(-8, about=HIND_HIPS), head=rot(-6))   # the bill pushed into the earth
# Lying: the belly on the ground, the legs drawn up into the body.
_TUCK = Pose(front_leg_right=pos(0, 1, 0), hind_leg_right=pos(0, 1, 0))
LYING = Pose(body=pos(0, -1, 0), tail=rot(-11)) | _TUCK | _TUCK.mirrored()
CURLED = LYING | Pose(head=rot(-6, -35, 0), tail=rot(-11, 35, 0))
_REACH = Pose(front_leg_right=rot(30))
STRETCH = Pose(body=rot(-6, about=HIND_HIPS), head=rot(10)) | _REACH | _REACH.mirrored()
POSES = {"swimming": SWIMMING, "foraging": FORAGING, "floating": FLOATING, "digging": DIGGING,
         "lying": LYING, "curled": CURLED, "stretch": STRETCH}

# The walk: a sprawled lateral-sequence walk, three feet down most of the time (behaviour.md, Gait).
SPRAWL_WALK = {"hind_left": (0.0, 0.7), "fore_left": (0.25, 0.7), "hind_right": (0.5, 0.7), "fore_right": (0.75, 0.7)}
STROKE, STROKE_SWING = 0.5, 45   # seconds a paddle stroke, degrees each way: the plan's 0.86 blocks/s (#253)
RUN, RUN_SWING = 0.33, 30   # seconds a trot stride: a 0.31 block stride, the plan's 0.95 blocks/s (#253)


def build(form=None):
    mob = Model("platypus")

    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (6, 3, TORSO_LENGTH[form]))).at((-3, 1, -3))
    # The rounded back: 1 high (the owner: 2 is not flat enough), a texel in from the torso's
    # sides and back. It starts at the torso's front edge, so it also covers the strip where the
    # skull's top meets the torso's top.
    body.add(Box("back", (4, 1, TORSO_LENGTH[form] - 1))).attach(torso, "top", align=["front"])

    head = body.add(Part("head", pivot=(0, 2, -3)))   # the head's back edge, at the torso's front
    skull = head.add(Box("skull", (4, 3, 3))).attach(torso, "front", align=["bottom"], inset=1)
    head.add(Box("bill", (4, 1, BILL_LENGTH[form]))).attach(skull, "front", align=["bottom"])

    # Four feet alike, as the beaver's sit: under the torso's corners, flush with its sides and
    # ends, the top texel inside it. That the front feet are the broad webbed paddles is painted
    # and animated, not built: two sizes of foot on a body this small read as a mistake (the owner).
    for name, end in (("front_leg", "front"), ("hind_leg", "back")):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", (2, 2, 2))).attach(torso, "bottom", align=["right", end], inset=1)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 2, TORSO_LENGTH[form] - 4), rotation=(11, 0, 0)))   # the tip rests on the ground
    tail.add(Box("tail", (4, 1, TAIL_LENGTH[form]))).attach(torso, "back", align=["bottom"], inset=1)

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
    gait.walk(mob, anim, gait.TROT, swing=RUN_SWING, body=gait.body_motion(heave=0.15))
    curve(anim, "head", "rotation", x=2 + wave(-2, RUN / 2, -0.05))
    curve(anim, "tail", "rotation", x=-6 + wave(6, RUN / 2, -0.2))


def breathe(mob):
    """Breathing, the small row (docs/mobs/animating.md#ambients): one breath in 1 s, the body 0 to 4 %
    wider (a quarter of a texel on its 6) and a third of that higher."""
    anim = mob.animation("breathe", 2.0, "loop")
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
    """Foraging on the bottom: nose-down, the bill swept side to side over the gravel, a sweep each way
    in 0.6 s, the front paddles holding it in place. The loop section (the card's [play]) is 0.9 to 3.3 s:
    four sweeps, two strokes of the paddles."""
    anim = mob.animation("graze", 4.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST).at(0.6, FORAGING, lag={"tail": 0.1})
    t.hold(until=3.6, lag={})
    t.at(4.1, REST, lag={"tail": 0.1})
    t.add("head", "rotation", y=between(wave(16, 0.6), 0.6, 3.6))
    t.add("body", "rotation", z=between(wave(2, 0.6, 0.1), 0.6, 3.6))
    t.add("front_leg_right", "rotation", x=between(wave(12, 1.2), 0.6, 3.6))
    t.add("front_leg_left", "rotation", x=between(wave(12, 1.2, 0.5), 0.6, 3.6))
    t.write()


def float_(mob):
    """Lying flat at the surface after a dive, the feet spread, chewing what it brought up: a faint
    nod of the head, 1 degree, one in 1.2 s (quicker or larger ones read as shaking). The loop section
    0.9 to 3.3 s is two nods; the tail sways slowly."""
    anim = mob.animation("float", 4.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST).at(0.6, FLOATING, lag={"tail": 0.1})
    t.hold(until=3.6, lag={})
    t.at(4.1, REST, lag={"tail": 0.1})
    t.add("head", "rotation", x=between(wave(1, 1.2), 0.6, 3.6))
    t.add("tail", "rotation", y=between(wave(4, 2.4), 0.6, 3.6))
    t.write()


def dig(mob):
    """Digging into a bank: the front tips down about the hind hips, the head down, the front claws scrape
    in turn, a stroke each in 0.4 s, the head bobbing at twice the rate. The loop section 0.6 to 2.6 s is
    five strokes of each paw; the hind feet stay braced."""
    anim = mob.animation("dig", 3.3, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"), ground=True, loose=("head",),
                 tolerance={"rotation": 0.1, "position": 0.005})   # so the loop section closes
    t.at(0, REST).at(0.4, DIGGING, lag={"tail": 0.05})
    t.hold(until=2.8, lag={})
    t.at(3.25, REST, lag={"tail": 0.05})
    t.add("front_leg_right", "rotation", x=between(wave(35, 0.4), 0.4, 2.8, fade=0.1))
    t.add("front_leg_left", "rotation", x=between(wave(35, 0.4, 0.5), 0.4, 2.8, fade=0.1))
    t.add("head", "rotation", x=between(wave(3, 0.2), 0.4, 2.8, fade=0.1))
    t.add("body", "rotation", z=between(wave(2, 0.4), 0.4, 2.8, fade=0.1))
    t.write()


def sleep(mob):
    """The way in: sinks onto the belly, then curls the head and tail round to one side. Asleep, the loop
    section 2.6 to 6.6 s: slow breathing, one breath in 2 s. The way out, one after the other: uncurls and
    looks round (waking); gets up (the hurry stretch, 9.6 to 10.6 s); stretches low in front and shakes."""
    anim = mob.animation("sleep", 12.8, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1})
    t.at(0, REST).at(1.0, LYING)
    t.at(2.0, CURLED, lag={"tail": 0.2})
    t.hold(until=8.2, lag={})                                            # asleep
    t.at(9.0, LYING)                                                     # uncurls
    t.hold(until=9.6, lag={})                                            # and looks round
    t.at(10.6, REST)                                                     # gets up
    t.at(11.0, STRETCH).hold(until=11.4, lag={})
    t.at(11.9, REST).hold(until=12.8, lag={})
    t.add("body", "scale", x=between(0.02 + wave(0.02, 2.0), 2.2, 8.2), y=between(0.007 + wave(0.007, 2.0), 2.2, 8.2))
    t.add("head", "rotation", x=between(wave(1, 2.0), 2.2, 8.2), y=between(wave(10, 0.6, 0.5), 9.0, 9.6))
    for part, amount, delay in (("head", 12, 0.0), ("body", 4, 0.05), ("tail", 10, 0.15)):
        t.add(part, "rotation", z=between(wave(amount, 0.2, -delay), 12.0 + delay, 12.55 + delay, fade=0.1))
    t.write()
