"""The Eurasian beaver (the main model).

Size: card 1.0 x 0.45 x 0.45 blocks -> about 16 long, 7 high, 7 wide texels.
The width is 8 because pivots on the middle line need an even width.

Built like the other small mammals (alpine_marmot/build.py): one body box, one head box with a snout box, ears a
texel deep, four straight legs of one box flush with the body's sides.

Part list (texels, w x h x l):
  body              torso 8x6x8 (y 2..8)
    head            skull 6x4x4 (1 in the torso), snout 4x2x1, teeth 2x1x1 under it (note 3)
      ear_right/left  2x2x1 each, half sunk, one texel out at the sides
    front_leg_right/left, hind_leg_right/left  2x4x2 each, 2 texels in the torso, 2 showing
    tail            one flat paddle 6x1x6, resting 15 degrees down
  11 boxes.

Proportion sheet (against the body length 8):
  head 5 long (skull + snout) = 0.62; vanilla fox about 0.55, heads are large
  head width 6 = 0.75 of the body's 8
  leg 2 of its 4 texels visible = 0.25 of the body length: low on the ground
  back 8, head top 7: the head is carried below the back, as in the photos
  tail 6 wide = 0.75 of the body's width, 5 of its 6 texels free

Signature features: broad flat tail, heavy body, light front teeth.

Face (front of the skull, 6 wide x 4 high, top row first; S snout, E eye):
  . . . . . .   y 6
  E . . . . E   y 5   eyes at x -3 and +2 (columns 0 and 5), 4 apart, each wrapped one texel onto the side
  . S S S S .   y 4   snout 4 wide, rows y 3..4, 1 long
  . S S S S .   y 3
      T T       y 2   teeth 2 wide under the snout
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Poses: offsets from rest. +x raises the front of the body, swings a leg's foot forward
# and lowers the tail.
HIPS = (0, 3, 2)      # the hind legs' pivots: the beaver sits up about them
SIT_ANGLE = 50
_PAW = Pose(front_leg_right=rot(20, 0, -15))          # front paws forward and inward, to the mouth
SIT = Pose(
    body=rot(SIT_ANGLE, about=HIPS),
    head=rot(-SIT_ANGLE + 20),                        # the face looks forward and a little up
    hind_leg_right=rot(-SIT_ANGLE), hind_leg_left=rot(-SIT_ANGLE),
    tail=rot(-SIT_ANGLE - 3),                         # flat on the ground behind it
) | _PAW | _PAW.mirrored()
TAIL_UP = Pose(body=rot(6, about=HIPS), hind_leg_right=rot(-6), hind_leg_left=rot(-6), head=rot(-4), tail=rot(-50))
TAIL_DOWN = Pose(body=rot(-18), head=rot(-8), tail=rot(22), hind_leg_right=rot(-25), hind_leg_left=rot(-25),
                 front_leg_right=rot(-20), front_leg_left=rot(-20))
STAND_ANGLE = 65
_REACH = Pose(front_leg_right=rot(25, 0, 8))         # front paws forward, against the trunk
STAND = Pose(
    body=rot(STAND_ANGLE, about=HIPS),
    head=rot(-STAND_ANGLE + 30),
    hind_leg_right=rot(-STAND_ANGLE), hind_leg_left=rot(-STAND_ANGLE),
    tail=rot(-STAND_ANGLE - 8),                       # a prop, flat on the ground
) | _REACH | _REACH.mirrored()
# Lying: the belly on the ground, the legs folded wholly inside the body.
_TUCK = Pose(front_leg_right=pos(-0.4, 2.4, 0), hind_leg_right=pos(-0.4, 2.4, 0))
LYING = Pose(body=pos(0, -2, 0), tail=rot(-15) + pos(0, -0.9, 0)) | _TUCK | _TUCK.mirrored()
CURLED = LYING | Pose(head=rot(0, -25, 0) + pos(0.4, 0, 0), tail=rot(-15, 25, 0) + pos(0, -0.9, 0))   # the chin on the ground
STRETCH = Pose(body=rot(-7, about=HIPS) + pos(0, 0, 0.3), head=rot(16), front_leg_right=rot(22) + pos(0, 0.65, 0),
               front_leg_left=rot(22) + pos(0, 0.65, 0), hind_leg_right=rot(7), hind_leg_left=rot(7), tail=rot(-8))
POSES = {"sit": SIT, "tail_up": TAIL_UP, "tail_down": TAIL_DOWN, "stand": STAND, "lying": LYING, "curled": CURLED,
         "stretch": STRETCH}

# The gallop: the hind feet land just after one another, then the front feet.
GALLOP = {"hind_left": (0.0, 0.3), "hind_right": (0.1, 0.3), "fore_left": (0.45, 0.3), "fore_right": (0.55, 0.3)}


# Cycle lengths in s: each gait's stride over its length is its natural speed, the plan's walk 0.5 and run
# 1.7 blocks/s (behaviour.toml), so the game plays both at their own cadence.
WALK = 0.4
RUN = 0.39
STROKE, STROKE_SWING = 0.4, 44   # seconds a paddle stroke, degrees each way: the plan's 1.7 blocks/s (#253)

COATS = (None, "dark")


def build(form=None):
    mob = Model("eurasian_beaver")

    body = mob.add(Part("body", pivot=(0, 5, 0)))
    torso = body.add(Box("torso", (8, 6, 8))).at((-4, 2, -4))

    head = body.add(Part("head", pivot=(0, 6, -3)))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", (6, 4, 4))).at((-3, 3, -7))
    snout = head.add(Box("snout", (4, 2, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("teeth", (2, 1, 1))).attach(snout, "bottom", align=["front"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 2, 1))).attach(skull, "top", align=["right", "back"], inset=1,
                                                          offset={"right": 1, "front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, z in (("front_leg", -3), ("hind_leg", 1)):       # pivots a texel inside the torso
        leg = Part(f"{name}_right", pivot=(3, 3, z + 1))
        leg.add(Box(f"{name}_right", (2, 4, 2))).at((2, 0, z))
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", pivot=(0, 4, 4), rotation=(15, 0, 0)))   # hangs towards the ground
    tail.add(Box("tail", (6, 1, 6))).at((-3, 3, 3))
    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    eat_held(mob)
    fell(mob)
    swim(mob)
    tail_slap(mob)
    sleep(mob)
    gestures(mob)

    for coat in COATS:
        name = f"eurasian_beaver_{coat}" if coat else "eurasian_beaver"
        mob.add_texture(name, texture.paint(mob, coat_name=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat_name=coat))
    return mob


def walk(mob):
    """A slow waddle: the body rolls over its planted legs; head, tail and ears follow late."""
    anim = mob.animation("walk", WALK, "loop")
    # At 18 degrees the hind foot lands just behind the lifting fore foot (they brush by 0.3 texel, as the
    # hind foot steps into the fore track); the sway goes against the roll, so the short legs stay upright.
    gait.walk(mob, anim, gait.WALK, swing=18, body=gait.body_motion(roll=3, yaw=1, heave=0.1, sway=-0.25))
    curve(anim, "head", "rotation", x=wave(0.8, WALK, -0.1), y=wave(2, WALK, -0.05))
    curve(anim, "tail", "rotation", x=wave(2, WALK, -0.25), y=wave(8, WALK, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(1.5, WALK, -0.3))


def run(mob):
    """The clumsy gallop to the water: hind feet, then front feet; the tail bounces behind."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=28, body=gait.body_motion(heave=0.25))
    curve(anim, "head", "rotation", x=4 + wave(1.2, RUN, -0.05))
    curve(anim, "tail", "rotation", x=-8 + wave(8, RUN, -0.25))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-10 + wave(2.5, RUN, -0.2))


def breathe(mob):
    """Breathing while it stands: the round body widens and narrows, one breath in 2 s, 0 to 2.5 % wide and a third
    of that high (docs/mobs/animating.md#ambients, the medium row: the card's length is 1 block)."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.0125 + wave(0.0125, 2.0), y=1.004 + wave(0.004, 2.0))


def sway(mob):
    """The head drifts a little to each side and nods once, slower than it breathes; the ears go with it."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 6.0, 0.1), y=wave(4, 6.0))


def gestures(mob):
    """The gestures, each one movement from rest to rest: the sniff (the nose lifts once) and an ear flicking back,
    each ear a clip of its own."""
    anim = mob.animation("sniff", 1.0, "once")
    curve(anim, "head", "rotation", x=between(9, 0.0, 1.0, fade=0.4))
    for side in ("right", "left"):
        anim = mob.animation(f"ear_flick_{side}", 0.5, "once")
        curve(anim, f"ear_{side}", "rotation", x=between(20, 0.0, 0.5, fade=0.25))


def eat_held(mob):
    """Sits up on the hind feet, gnaws, drops back to all fours. The loop section (the card's [play], 1.2 to
    2.2 s) is one bite: the head nods down onto the paws and up."""
    anim = mob.animation("eat_held", 3.4, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"),
                 tolerance={"rotation": 0.1})   # so the loop section closes
    late = {"tail": 0.1, "ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(0.9, SIT, lag=late)
    t.hold(until=1.2, lag={}).hold(until=2.2, lag={}).hold(until=2.4, lag={})   # keys on the loop's ends
    t.at(3.2, REST, lag=late)
    t.hold(until=3.4, lag={})
    t.add("head", "rotation", x=between(wave(4, 1.0), 1.0, 2.4, fade=0.2))
    for paw in ("front_leg_right", "front_leg_left"):
        t.add(paw, "rotation", x=between(wave(3, 1.0, 0.5), 1.0, 2.4, fade=0.2))
    t.write()


def swim(mob):
    """Swims low: hind feet paddle in turn, front paws tucked back, the tail steers. The hind feet push back
    past the body as fast as the game moves it (#253)."""
    anim = mob.animation("swim", STROKE, "loop")
    curve(anim, "body", "rotation", y=wave(3, STROKE), z=wave(2, STROKE, 0.1))
    curve(anim, "head", "rotation", x=8 + wave(1.5, STROKE), y=wave(-2, STROKE))
    curve(anim, "hind_leg_right", "rotation", x=-25 + wave(STROKE_SWING, STROKE))
    curve(anim, "hind_leg_left", "rotation", x=-25 + wave(STROKE_SWING, STROKE, 0.5))
    for paw, inward in (("front_leg_right", -0.3), ("front_leg_left", 0.3)):   # folded back flat against the chest
        curve(anim, paw, "rotation", x=-75 + wave(2, STROKE))
        curve(anim, paw, "position", x=inward, y=1.2)
    curve(anim, "tail", "rotation", x=-12 + wave(3, STROKE, -0.1), y=wave(10, STROKE, -0.2))


def tail_slap(mob):
    """The alarm: the tail rises, strikes flat and fast, the body tips nose-down."""
    anim = mob.animation("tail_slap", 1.4, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.35, TAIL_UP)
    t.at(0.5, TAIL_DOWN, ease="in", lag={"head": 0.05, "ear_right": 0.05, "ear_left": 0.05})
    t.hold(until=0.75, lag={})
    t.at(1.3, REST)
    t.write()


def fell(mob):
    """Stands up at a trunk, tilts the head and gnaws, then drops back. The loop section (the card's [play], 1.5 to
    2.5 s) is one bite."""
    anim = mob.animation("fell", 3.6, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"),
                 tolerance={"rotation": 0.1})   # so the loop section closes
    late = {"tail": 0.1, "ear_right": 0.1, "ear_left": 0.1}
    t.at(0, REST).at(1.0, STAND, lag=late)
    t.hold(until=1.5, lag={}).hold(until=2.5, lag={}).hold(until=2.7, lag={})   # keys on the loop's ends
    t.at(3.4, REST, lag=late)
    t.hold(until=3.6, lag={})
    t.add("head", "rotation", x=between(wave(5, 1.0), 1.0, 2.7, fade=0.2), z=between(18, 0.7, 2.9, fade=0.4))
    t.write()


def sleep(mob):
    """The way in: sinks onto the belly, then lays the head and tail a little to one side, the chin on the ground.
    Asleep, the loop section 3.0 to 6.0 s (the card's [play]): one slow breath. The way out: it lifts the head and
    looks round, gets up (the card's hurry stretch, 7.6 to 8.8 s), stretches low in front and shakes once, from the
    head to the tail."""
    anim = mob.animation("sleep", 11.4, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})   # so the loop section closes
    t.at(0, REST).at(1.2, LYING, ease="in_out")
    t.at(2.5, CURLED, lag={"tail": 0.2})
    t.hold(until=6.2, lag={})                                            # asleep
    t.at(7.0, LYING | Pose(head=rot(6, 20, 0)))                          # looks round
    t.hold(until=7.6, lag={})
    t.at(8.8, REST)                                                      # gets up
    t.at(9.5, STRETCH).hold(until=9.9, lag={})
    t.at(10.5, REST).hold(until=11.4, lag={})
    t.add("body", "scale", x=between(0.015 + wave(0.015, 3), 2.8, 6.2), y=between(0.008 + wave(0.008, 3), 2.8, 6.2))
    for part, amount, delay in (("head", 12, 0.0), ("tail", 8, 0.1)):
        t.add(part, "rotation", z=between(wave(amount, 0.5, -delay / 0.5), 10.6 + delay, 11.1 + delay, fade=0.2))
    t.write()
