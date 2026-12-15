"""The European badger (the main model).

Size: 18 long (nose to rump; 20.5 with the tail), 7 high, 8 wide texels: about 1.1 x 0.44 x 0.5
blocks. The idea had 0.9 x 0.4 x 0.4; the first model was 23 x 10 x 10 (1.43 blocks nose to rump),
taken that large for a smooth outline and a larger striped face (notes 1 to 3). Update 1 made it
about three quarters of that, box by box in whole texels: the owner found it too big next to the
vanilla fox. The note numbers below are the first model's; its measures are given as "was".

Approach: a smooth outline in 1-texel steps, read from the side reference
(refs/side.jpg on a grid): the back nearly level, a steep rounded rump, the belly fur
hanging low between the legs, a long low head with no visible neck whose nose
fills the snout's front; proportions from the owner's concept image (head about half the
height, legs about 0.3 of it).

Side view (z from the nose tip, about -12, to the rump, 6; y up):
  top line      snout tip about 4.2, sloping up over snout and muzzle to 5 at the skull (notes 19,
                21), skull 6,
                torso 6, back 7 (z -5..3), torso 6 to z 5, rump 5..2
  underside     snout tip about 2.2 rising to 3 under the muzzle, skull 2 (no throat or chin box: notes 8,
                9), belly 1 between
                the legs, flanks 2
                (the flank fringe hangs to 1)
Top view, the width from the nose: snout 2 (its front the nose pad), muzzle 4, skull 6, torso 8, rump 6;
  the back's top 4 wide.

Part list (texels, w x h x l; at() corners are the left, bottom, front corner):
  body              torso 8x4x10 (y 2..6; was 10x5x13), back 4x1x8 on it (y 6..7, z -5..3): a rounded top;
                    belly 6x1x7 under it (y 1..2); rump 6x3x1 behind it
    head            skull 6x4x4 (1 in the torso; was 8x5x5)
      muzzle        muzzle 4x2x2 and snout 2x2x2 (were 6x3x3 and 4x3x2), tipped 12 degrees nose-down
                    about the skull's front, their tops in one line (notes 19, 21, 26); the nose pad
                    (2x2) painted on the snout's front, all of it
    neck            4x2x3, hidden in the skull at rest; fills the bend when the head curls round (note 16)
      ear_right/left  2x1x1 each (were 2x2x1), on the skull's top corners, a texel in front of the body
    fringe_right/left  planes 0x1x3 hanging from the torso's lower side edges between the
                       legs: the long flank fur
    front_leg_right/left  leg 3x3x3 (1 texel sunk in, 2 showing; was 4x4x4), claws 3x1x1 in front of
                          its foot: the long digging claws
    hind_leg_right/left   leg 3x3x3, flush with the torso's back; claws 3x1x1 in front of its
                          foot: shorter than the front ones in life, but a texel is the least a box has
    tail            2x2x3 out of the rump, hanging 25 degrees
  21 boxes.

Proportion sheet (against the torso length 10; the first model's ratio in brackets):
  head 6.9 out in front of the torso (skull 3 + tipped muzzle and snout 3.9); 6.9/10 = 0.69 (0.68)
  head height 4 (y 2..6) of 7 = 0.57 (0.56; concept about 0.5); width 6/8 = 0.75 (0.8)
  legs 2 showing of 7 = 0.29 (0.33; concept about 0.28); 3 thick (the hip a half texel off the middle)
  body 6 deep (y 1..7) of 10 = 0.6 (0.54); width 8

Signature features: the striped face, the long low wedge of a head, the low wide body
with fur hanging low, the long front claws (the hind claws, shorter in life, the same box).

Face (fronts from the skull forward, top row first; W white, B black stripe, E eye in
the stripe, . covered by the box in front):
  skull 6 x 4, x -3..3, y 2..6   B E W W E B   y 5   eyes x -2 and +1, in the stripes
                                 B . . . . B   y 4
                                 W . . . . W   y 3, muzzle in front
                                 G G G G G G   y 2, grey below the muzzle (note 27)
  muzzle 4 x 2 and snout 2 x 2, tipped (notes 19, 21): the stripes run on over the muzzle, the white
  centre stripe x -1..1 between them and over the snout; the snout's front is the nose pad (2 x 2).
  texture.py paints them from where they lie tipped.
Stripes: |x| 1..3 on the skull's top, over the eyes to the ears; on the sides the front column
two rows deep (the eye), white behind it under the ears, the white cheek below and grey under that
(notes 27, 29, 31).
"""

import tomllib
from pathlib import Path

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, easing, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

MUZZLE_TIP = -12   # degrees muzzle and snout tip nose-down at rest from the skull's front (notes 19-26)
TAIL_DROOP = 25   # degrees the tail hangs at rest (+x lowers a part reaching backwards)

# Poses (offsets from rest). +x rotation tips a part's top backwards: on the body or head it
# lifts the nose, on a part hanging below its pivot it swings the lower end forward, on the
# tail (reaching back) it lowers the tip. +z lifts a part's right side: on fringe_right,
# hanging below its pivot, it swings the lower edge out.
HIND_HIPS = (0, 2, 3)   # the hind legs' pivots: the body tips about them when digging
DIG_PITCH = -3          # body nose-down while digging; front hips drop about 0.3 texel
DIGGING = Pose(
    body=rot(DIG_PITCH, about=HIND_HIPS),
    head=rot(-6) + pos(0, 0.3, -0.3),                  # nose down to the hole, lifted a little off the paws under the chin
    tail=rot(-10),                                     # the tail lifts a little against the tip
    ear_right=rot(12), ear_left=rot(12),               # ears folded back
)
CROUCH = Pose(head=rot(-5), ear_right=rot(10), ear_left=rot(10), tail=rot(-8))
BRISTLED = Pose(
    head=rot(-10, 0, 0),                               # low and forward, the teeth towards the threat
    tail=rot(-45),                                     # raised
    ear_right=rot(25), ear_left=rot(25),               # flat back
    fringe_right=rot(0, 0, 25), fringe_left=rot(0, 0, -25),   # the flank fur stands out
)
HIND = ("hind_leg_right", "hind_leg_left")
LEGS = ("front_leg_right", "front_leg_left") + HIND
LATE = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.07, "fringe_right": 0.1, "fringe_left": 0.12}
EARS_BACK = Pose(ear_right=rot(20), ear_left=rot(20))

# Eating: the nose and lip down to the ground in front of the planted paws.
EATING = Pose(body=rot(-3) + pos(0, -0.3, 0), head=rot(-13), neck=rot(-6), tail=rot(-6))

# The bite, of the head alone: drawn back, then thrown forward out of the chest (the neck filler
# shows behind it) and snapped down. Legs and body are the gait's; the game carries the mob forward.
LUNGE = 0.75  # texels the head reaches out of the chest
GATHERED = Pose(head=rot(-6) + pos(0, 0, 0.5), tail=rot(-15)) | EARS_BACK
BITING = Pose(head=rot(10) + pos(0, 0, -LUNGE), neck=pos(0, 0, -LUNGE / 2), tail=rot(-30)) | EARS_BACK
BITTEN = Pose(head=rot(-12) + pos(0, 0, -LUNGE), neck=pos(0, 0, -LUNGE / 2), tail=rot(-30)) | EARS_BACK

# Lying: the belly (y 1) on the ground, the legs folded up into the body; they move in a little,
# so their sides do not lie in the plane of the body's. The flank fur lies over them.
LOW = 1
TUCKED = Pose(front_leg_right=pos(-0.3, LOW, 0), hind_leg_right=pos(-0.3, LOW, 0),
              fringe_right=rot(0, 0, 14))
TUCKED = TUCKED | TUCKED.mirrored()
LYING = Pose(body=pos(0, -LOW, 0), head=pos(0, -1, 0), neck=pos(0, -0.5, 0)) | TUCKED
CURLED = Pose(
    body=pos(0, -LOW, 0),
    head=rot(0, -115, 0) + pos(-2.25, -1, -4.5),   # turned right across the chest, the cheek against it
    neck=pos(-0.75, -1, 0),                     # hidden in the skull again
    tail=rot(5, 75, 0),                         # round the rump to the same side
) | TUCKED

# Getting up.
LOOKING = LYING | Pose(head=rot(8, -20, 0) + pos(0, -0.4, -0.4), neck=rot(4, -10, 0) + pos(0, -0.2, 0))
YAWN = LYING | Pose(head=rot(20), neck=rot(10)) | EARS_BACK
FRONT_UP = Pose(body=rot(10) + pos(0, -0.5, 0), head=rot(-6))
STRETCH = Pose(body=rot(-10) + pos(0, -0.2, 1.0), head=rot(22), neck=rot(11), tail=rot(-25)) | EARS_BACK
STRETCH_BACK = Pose(body=rot(3) + pos(0, 0, -0.9), head=rot(4), tail=rot(-10))
POSES = {"digging": DIGGING, "crouch": CROUCH, "bristled": BRISTLED, "eating": EATING, "gathered": GATHERED,
         "biting": BITING, "bitten": BITTEN, "lying": LYING, "curled": CURLED, "looking": LOOKING, "yawn": YAWN,
         "front_up": FRONT_UP, "stretch": STRETCH, "stretch_back": STRETCH_BACK}


HIP = (2, 2)   # a leg's pivot, x and y: half a texel in from the middle of its 3 texels, at the torso's underside
BODY_PIVOT_Y = 4


def leg(name, front):
    """A leg on the right side: 3x3x3, its top a texel inside the torso (y 2), with claws
    reaching a texel forward along the ground (front and hind). The hip is over the middle of
    the sole, claws included."""
    part = Part(name)
    z = -4 if front else 2
    part.add(Box(name, (3, 3, 3))).at((1, 0, z))
    part.add(Box(name.replace("leg", "claws"), (3, 1, 1))).at((1, 0, z - 1))
    part.pivot = (HIP[0], HIP[1], z + 1)
    return part


def build(variant=None):
    mob = Model("badger")

    body = mob.add(Part("body", pivot=(0, BODY_PIVOT_Y, 0)))
    body.add(Box("torso", (8, 4, 10))).at((-4, 2, -5))
    body.add(Box("back", (4, 1, 8))).at((-2, 6, -5))      # rounds the top; ends 2 before the rump (note 12)
    body.add(Box("belly", (6, 1, 7))).at((-3, 1, -3))     # hanging fur between the legs
    body.add(Box("rump", (6, 3, 1))).at((-3, 2, 5))       # rounds the rear off

    # A neck inside the skull at rest (note 16): what shows behind the head while it curls round.
    neck = body.add(Part("neck", pivot=(0, 4, -4)))
    neck.add(Box("neck", (4, 2, 3))).at((-2, 3, -6))
    head = body.add(Part("head", pivot=(0, 4, -4)))     # the neck, a texel inside the torso
    head.add(Box("skull", (6, 4, 4))).at((-3, 2, -8))
    # In front of the skull a smaller muzzle and a still smaller snout, tipped together, their tops
    # in one line: the bridge of the nose slopes down instead of stepping (notes 19, 21, 26).
    muzzle = head.add(Part("muzzle", pivot=(0, 5, -8), rotation=(MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", (4, 2, 2))).at((-2, 3, -10))
    muzzle.add(Box("snout", (2, 2, 2))).at((-1, 3, -12))     # its front is the nose pad, painted
    ear = head.add(Part("ear_right", pivot=(2, 6, -6)))
    ear.add(Box("ear_right", (2, 1, 1))).at((1, 6, -7))   # a texel clear of the body: free to nod (note 11: kept here)
    head.add(mirror(ear))

    fringe = body.add(Part("fringe_right", pivot=(4, 2, 0)))
    fringe.add(Box("fringe_right", (0, 1, 3))).at((4, 1, -1))
    body.add(mirror(fringe))

    for name, front in (("front_leg_right", True), ("hind_leg_right", False)):
        right = body.add(leg(name, front))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=(0, 5, 6), rotation=(TAIL_DROOP, 0, 0)))
    tail.add(Box("tail", (2, 2, 3))).at((-1, 3, 5))   # 3 long (note 13 made the first model's 4)

    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    sniff(mob)
    dig(mob)
    warn(mob)
    eat_ground(mob)
    attack(mob)
    sleep(mob)

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob



def stood(mob, pose, legs=LEGS):
    """The pose with these legs' feet on their spots on the ground, under its tilted or moved body."""
    body = pose.move("body")
    offsets = {"body": (body.channel("rotation"), body.channel("position"))}
    feet = {}
    for name in legs:
        leg = gait.leg(mob, name)
        parent = gait.world(leg.part.parent, offsets)
        target = (parent @ np.append(np.array(leg.part.pivot, dtype=float), 1))[:3]
        _, turn, move = gait.stand(leg, parent, target)
        feet[name] = rot(*turn) + pos(*move)
    return pose | Pose(**feet)


def keep_feet(timeline, mob, start, a, end, b, legs=LEGS, ease="in_out", steps=24):
    """Between the stood poses a (at start) and b (at end) the legs' blend alone lets the feet sink
    and lift together: this adds what is missing for them to stand at every step in between."""
    times = np.linspace(start, end, steps + 1)
    amounts = easing(ease)(np.linspace(0, 1, steps + 1))
    ends = stood(mob, a, legs), stood(mob, b, legs)
    solved = [stood(mob, a.blend(b, s), legs) for s in amounts]
    for leg in legs:
        for channel in ("rotation", "position"):
            missing = np.array([np.subtract(pose.move(leg).channel(channel),
                                            ends[0].blend(ends[1], s).move(leg).channel(channel))
                                for pose, s in zip(solved, amounts)])
            timeline.add(leg, channel, **{axis: lambda t, v=missing[:, i]: np.interp(t, times, v)
                                          for i, axis in enumerate("xyz")})


def bend_neck(timeline, start, end):
    """While the head curls round or back between these times, the neck turns about half as far
    and leans out to the left, filling the bend; before and after it is hidden in the skull."""
    def part_way(amount):
        return lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - start) / (end - start), 0, 1))
    timeline.add("neck", "rotation", y=part_way(-28))
    timeline.add("neck", "position", x=part_way(-0.75), z=part_way(-0.75))


# The game picks a gait by its natural speed (stride / cycle) and turns the legs by distance, one cycle
# per stride (#266): each cycle is set so the gait plays at its own rate at behaviour.toml's speed.
SPEED = tomllib.loads((Path(__file__).parent / "behaviour.toml").read_text())["profile"]["moves"]["ground"]   # blocks/s
WALK_STRIDE = 0.19                  # blocks per cycle
RUN_STRIDE = 1.0                   # with the lunge (RUN_SURGE): swing about 42 degrees each way on the 2-texel legs
RUN_DUTY = 0.3    # shorter makes the gait tool's swing curve reverse in the air
RUN_SURGE = 0.65  # texels: the body lunges forward in each leap and falls back over the planted pair (note 35)


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait), the rolling waddle as body roll the
    legs are solved under (more roll makes the short legs splay over 4 degrees)."""
    cycle = round(WALK_STRIDE / SPEED["walk"], 4)   # the gait tool keys to 0.1 ms
    anim = mob.animation("walk", cycle, "loop")
    gait.walk(mob, anim, gait.WALK, stride=WALK_STRIDE,
              body=gait.body_motion(roll=1.5, pitch=0.3, heave=0.11, surge=0.15))
    # The head stays low and swings a little against the roll, nods after each front
    # footfall (0.25, 0.75); ears, tail and flank fur follow later and smaller.
    half = cycle / 2
    curve(anim, "head", "rotation", x=wave(1.5, half, -0.1), y=wave(4, cycle, 0.5), z=wave(2, cycle, 0.45))
    curve(anim, "tail", "rotation", x=wave(3, half, -0.3), y=wave(9, cycle, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(4, half, -0.35))
    curve(anim, "fringe_right", "rotation", z=wave(6, cycle, -0.2))
    curve(anim, "fringe_left", "rotation", z=wave(6, cycle, -0.25))


def breathe(mob):
    """Breathing while it stands: the wide body widens and narrows, one breath in 2 s, and rises a third
    as much; the flank fur rocks with it, a little late. Head, legs and tail keep their size and place."""
    anim = mob.animation("breathe", 4.0, "loop")
    own_scale(anim, "body", x=1.012 + wave(0.012, 2.0), y=1.004 + wave(0.004, 2.0))
    for plane, phase in (("fringe_right", -0.15), ("fringe_left", -0.2)):
        curve(anim, plane, "rotation", z=wave(1.5, 2.0, phase))


def sway(mob):
    """At ease: the low head drifts a little to each side and nods. Small: the nose stays near the
    ground, and looking up and around is the game's."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 3.0, 0.1), y=wave(3, 6.0) + wave(1, 2.0, 0.3))


def sniff(mob):
    """A gesture: the nose dips towards the ground and sniffs in three quick nods, then comes back."""
    anim = mob.animation("sniff", 1.4, "once")
    curve(anim, "head", "rotation", x=between(-9 + wave(2.5, 0.2), 0.0, 1.4, fade=0.4))


def dig(mob):
    """Digging: tipped nose-down about the planted hind feet (the way in), the front paws scraping
    in turn, reach forward and down, rake back under the chest (the loop section, four scrapes and
    two rocks), then up again."""
    anim = mob.animation("dig", 4.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"),
                 tolerance={"rotation": 0.1, "position": 0.01})   # so the loop section closes
    # The paws' middle position (10 degrees forward, 0.75 texel up in the socket) comes with the pose, so
    # the front feet stay out of the ground while the chest tips down onto them.
    paws = Pose(front_leg_right=rot(10) + pos(0, 0.75, 0), front_leg_left=rot(10) + pos(0, 0.75, 0))
    # The loop's ends (0.825, 3.225) lie clear of the scraping's fades, an eighth of a scrape before a
    # paw's middle, where neither the swing nor the lift turns sharply; keys on them.
    t.at(0, REST).at(0.4, DIGGING | paws).hold(until=0.825).hold(until=3.225).hold(until=3.6).at(4.0, REST)
    scraping = (0.4, 3.6)
    for leg, phase in (("front_leg_right", 0.0), ("front_leg_left", 0.5)):
        # forward (lower end out) to 30 degrees, back to -10: the paw rakes the earth back;
        # lifted in its socket most at both ends of the swing (0.5 to 1 texel, twice per
        # scrape): the heel dips when the paw reaches forward, the claws when it rakes back
        t.add(leg, "rotation", x=between(wave(20, 0.6, phase), *scraping, fade=0.3))
        t.add(leg, "position", y=between(wave(0.25, 0.3, 2 * phase - 0.25), *scraping, fade=0.3))
    t.add("head", "rotation", x=between(wave(2, 0.6, 0.1), *scraping, fade=0.3))   # bobs with the scraping
    t.add("body", "rotation", z=between(wave(1.5, 1.2), *scraping, fade=0.3))       # rocks onto each working paw
    t.write()


def warn(mob):
    """The threat display: gather, then the fur stands up (the body swells), head low and
    forward, tail up, ears flat; holds with a growling tremor (the loop section), then settles back."""
    anim = mob.animation("warn", 3.9, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05})   # the growl is small and quick: so the loop section closes
    late = {"tail": 0.12, "ear_right": 0.05, "ear_left": 0.05, "fringe_right": 0.1, "fringe_left": 0.12}
    t.at(0, REST).at(0.25, CROUCH)
    t.at(0.6, BRISTLED, ease="overshoot", amount=0.08, lag=late)
    t.hold(until=0.825, lag={}).hold(until=3.025, lag={}).hold(until=3.225, lag={})   # keys on the loop's ends
    t.at(3.725, REST, ease="in_out", lag=late)
    t.add("head", "rotation", x=between(wave(1.2, 0.11), 0.6, 3.225, fade=0.2))   # the growl; the loop's ends at its zero crossings
    t.write()
    # Fur up: the body's own boxes swell 7% across and 5% up while bristled; the legs, head
    # and tail keep their size and place.
    swell = between(1, 0.3, 3.725, fade=0.4)
    own_scale(anim, "body", x=1 + 0.07 * swell, y=1 + 0.05 * swell)


GALLOP = {"hind_left": (0.0, RUN_DUTY), "hind_right": (0.1, RUN_DUTY), "fore_left": (0.45, RUN_DUTY), "fore_right": (0.55, RUN_DUTY)}


def run(mob):
    """The bounding gallop of a fleeing badger: the hind feet land close together with the front
    up, then the front feet with the rump up, off the ground in between; head level."""
    cycle = round(RUN_STRIDE / SPEED["run"], 4)
    anim = mob.animation("run", cycle, "loop")
    # The lunge, twice a cycle: back (surge +) fastest near the middle of each pair's stance (0.165, 0.665;
    # the pairs are 0.45 apart, so one wave fits both only roughly: -0.33 keeps every foot from sinking).
    lunge = wave(RUN_SURGE, cycle / 2, -0.33)
    gait.walk(mob, anim, GALLOP, stride=RUN_STRIDE,
              body=gait.body_motion(heave=0.15, pitch=wave(2, cycle, 0.1), surge=lunge))
    curve(anim, "head", "rotation", x=2 + wave(-3, cycle, 0.05))
    curve(anim, "head", "position", y=0.25, z=-0.5)   # up and forward, clear of the front paws reaching under it
    curve(anim, "tail", "rotation", x=-18 + wave(6, cycle, -0.1))
    for ear, phase in (("ear_right", 0.0), ("ear_left", -0.04)):
        curve(anim, ear, "rotation", x=15 + wave(4, cycle, phase))
    curve(anim, "fringe_right", "rotation", z=12 + wave(7, cycle, -0.1))
    curve(anim, "fringe_left", "rotation", z=-12 + wave(7, cycle, 0.35))


def eat_ground(mob):
    """The nose down to the food (the way in); then snuffling along the ground from side to side,
    biting at the food there, a tug, and chewing with the nose just off the ground (the loop
    section, one such round); the head up again."""
    anim = mob.animation("eat_ground", 4.15, "once")
    t = Timeline(anim, tolerance={"rotation": 0.05, "position": 0.01})   # so the loop section closes
    t.at(0, REST).at(0.5, stood(mob, EATING), lag=LATE)
    t.hold(until=0.65, lag={}).hold(until=3.55, lag={})   # keys on the loop's ends
    t.at(4.0, REST, lag=LATE)
    t.hold(until=4.15, lag={})
    # Only ever up from the ground: short sniffs, then bites with a tug to the side, then chewing.
    sniffs, bites, chews = 1.2 + wave(1.2, 0.2), 3 - wave(3, 0.5, 0.25), 3 + wave(1.5, 0.25)
    # The round starts once the tail and ears have arrived (0.62 s) and ends where the chews have faded.
    t.add("head", "rotation", x=between(sniffs, 0.65, 1.65) + between(bites, 1.55, 2.65) + between(chews, 2.55, 3.55),
          y=between(wave(9, 1.0), 0.65, 1.65) + between(wave(4, 0.5), 1.55, 2.65), z=between(wave(5, 0.5), 1.55, 2.65))
    t.write()


def attack(mob):
    """A short lunge and bite of the head: draws back, throws the head forward, snaps down (the
    hit), worries the bite with two quick shakes and draws back. Legs and body are left to the
    gait; the game carries the mob forward during the lunge (the card's travel)."""
    anim = mob.animation("attack", 1.2, "once")
    t = Timeline(anim)
    quick = {part: lag / 2 for part, lag in LATE.items()}
    t.at(0, REST).at(0.2, GATHERED)
    t.at(0.36, BITING, ease="in", lag=quick)
    t.at(0.46, BITTEN, ease="in", lag=quick)
    t.hold(until=0.8, lag=quick)
    t.at(1.1, REST, lag=quick)
    t.hold(until=1.2, lag={})
    t.add("head", "rotation", y=between(wave(9, 0.16), 0.46, 0.8, fade=0.06), z=between(wave(5, 0.16), 0.46, 0.8, fade=0.06))
    t.write()


def later(f, start, end=None):
    """f, which starts at 0 s, played from `start` instead (and only until `end`, where given)."""
    def g(t):
        t = np.asarray(t, dtype=float)
        value = f(t - start)
        return value if end is None else np.where((t >= start) & (t <= end), value, 0.0)
    return g


ASLEEP = (2.9, 8.9)   # the loop section of sleep: curled up, two slow breaths


def sleep(mob):
    """One action in three parts. The way in: sinks onto the belly, the rump first, lays the head down,
    then curls it round against the chest and the tail round the rump. Asleep (the loop section):
    slow breathing; once the ear and the nose twitch. The way out, unhurried, after a day's sleep:
    uncurls and looks round, yawns with the nose up, gets up front first (the card's hurry stretch),
    a long stretch (chest down, rump up, then forward over the trailing hind legs), and a shake that
    runs from the head back to the tail."""
    anim = mob.animation("sleep", 15.9, "once")
    t = Timeline(anim, tolerance={"scale": 0.0005})   # the breath is small: so the loop section closes
    # The way in.
    t.at(0, REST).at(0.6, stood(mob, FRONT_UP), lag=LATE)
    t.at(1.2, LYING, lag=LATE)
    t.hold(until=1.5, lag={})
    t.at(2.7, CURLED, lag=LATE)
    bend_neck(t, 1.5, 2.7)
    # Asleep. Every formula is still at both ends of the section.
    start, end = ASLEEP
    t.hold(until=start, lag={}).hold(until=end, lag={})   # keys on the loop's ends
    t.add("body", "scale", x=later(0.012 - wave(0.012, 3, 0.25), start, end),
          y=later(0.007 - wave(0.007, 3, 0.25), start, end))
    t.add("ear_right", "rotation", x=later(twitch(4.1, 14), start))
    t.add("head", "rotation", y=later(between(wave(1.2, 0.3), 4.2, 4.8), start))
    # The way out, from the section's end.
    w = end
    t.at(w + 1.1, LOOKING, lag=LATE)
    t.hold(until=w + 1.5, lag={})
    t.at(w + 2.0, YAWN, lag=LATE)
    t.hold(until=w + 2.6, lag={})
    t.at(w + 3.2, stood(mob, FRONT_UP), lag=LATE)            # getting up: the hurry stretch, to w + 3.8
    t.at(w + 3.8, REST, lag=LATE)
    t.at(w + 4.4, stood(mob, STRETCH), lag=LATE)
    t.hold(until=w + 5.0, lag={})
    t.at(w + 5.5, stood(mob, STRETCH_BACK), lag=LATE)
    t.at(w + 5.9, REST, lag=LATE)
    t.hold(until=w + 7.0, lag={})

    keep_feet(t, mob, w + 3.8, REST, w + 4.4, STRETCH)
    keep_feet(t, mob, w + 5.0, STRETCH, w + 5.5, STRETCH_BACK)
    keep_feet(t, mob, w + 5.5, STRETCH_BACK, w + 5.9, REST)
    bend_neck(t, w, w + 1.1)

    def shake(amount, delay, scale=1.0):
        swing = wave(amount, 0.22, -delay / 0.22)
        fading = lambda x: scale * swing(x) * np.clip(1 - (x - 5.85) / 1.1, 0, 1)
        return later(between(fading, 5.85, 6.9, fade=0.1), w)

    for part, amount, delay in (("head", 12, 0.0), ("ear_right", 14, 0.04), ("ear_left", 14, 0.04), ("body", 4, 0.06),
                                ("fringe_right", 14, 0.12), ("fringe_left", 14, 0.12), ("tail", 14, 0.16)):
        t.add(part, "rotation", z=shake(amount, delay))
    for leg in LEGS:                    # the feet stay flat on the ground under the rolling body
        side = 1 if leg.endswith("right") else -1
        t.add(leg, "rotation", z=shake(-4, 0.06))
        t.add(leg, "position", x=shake(-4, 0.06, (BODY_PIVOT_Y - HIP[1]) * np.pi / 180),
              y=shake(-4, 0.06, side * HIP[0] * np.pi / 180))
    t.write()
