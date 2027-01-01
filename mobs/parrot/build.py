"""The parrot (the main model): a scarlet macaw, a rework of vanilla's parrot.

Size: card 0.5 x 0.6 x 0.3 blocks (length x height x width) -> about 8 long, 11 high, 5 wide texels
without the tail. The real macaw is about 0.38 m from bill to tail base and 0.35-0.40 m tall
perched, so the model is about 1.3 x life (a small animal may be up to 2 x); the tail is longer
than the body, as in life (0.45-0.55 m).

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest, as
the golden eagle; the head turns back by the same angle so it sits level. On the ground a macaw
holds its long tail a little above level, off the ground; TAIL does that against the tipped body.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     shank 1x3x1, 1 into the body, and one flat foot box 2x1x3 two texels ahead of it:
                     the legs of every bird here
  body               torso 4x4x6
    head             skull 4x4x4, its chin sunk 1 into the chest's top so no wedge opens under the jaw or nape;
                     bill 2x3x1 in front of it, deep and short, flush with the chin (note 2: smaller);
                     hook 2x3x1 in front of the bill, a step lower, to 1 below it (note 4)
    tail             a slab 2x1x9 from the torso's back, a texel under its top, 1 of it inside: longer than the body
    wing_right/left  one box each, 6 span x 1 x 4 chord (SPAN longer when spread), modelled spread from the shoulder at the
                     torso's top edge and folded along the flank by FOLD
  11 boxes, 12 with the grey coat's crest (vanilla's parrot about 10).

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3, and our
golden eagle: skull 4x5x4 on a torso 6x5x9):
  head 4 wide on a 4-wide body: a parrot's head is as wide as its chest, larger than the eagle's
  torso 6 long: skull 4 + bill 1 + hook 1 = 1.0 of it (eagle 0.78): the big head is the mark
  legs: 3 showing of an 11 height, as the other small birds'
  folded wing 6 long: from a texel behind the chest, clear of the cheek, past the torso's end; its tip just clears the ground
  tail 8 showing = 1.33 x the torso (real: about 1.3 x bill to tail base)
  spread span 2 x 5 x 1.2 + 4 = 16 texels = 1.0 blocks (real 1.0-1.2 m; a little short of 1.3 x life)

Signature features: the big hooked bill on a large head, the long pointed tail, the upright perch;
the bare pale face and the red, yellow and blue wing are the texture's.

Face (front of the skull, 4 wide x 4 high, top row first; F the bare face round the corners, K bill, 2 wide,
the skull's bottom 3 rows, H the hook in front of it a row lower, its tip dark). The eye is on the side, one
texel back from the front, bare face all round it:
  . . . .   row 0
  F K K F   row 1
  F H H F   row 2
  F H H F   row 3
  . H H .   below   the hook's dark tip, 1 below the chin
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, own_scale, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.wingbeat import Beat, SideWing, wing_trims, still, strokes

import texture

PERCH = 35            # degrees the body is tipped up about the hips at rest
TAIL = -25            # degrees the tail is raised against the body line: held off the ground, as a macaw on the ground
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank
SPAN = 1.2            # spread wings stretched along the span: folded at rest they are shorter, as a real wing
COATS = (None, "indigo", "green", "cyan", "grey")

WALK_SWING = 25       # degrees each way: a short-legged bird's waddling step
STRIDE = {"left": (0.0, 0.70), "right": (0.5, 0.70)}   # behaviour.md, Gait: alternating, each foot down 70 %
WAKE = 5.0            # sleep: the way out begins


def wings(right, span=SPAN):
    """Both wings in one pose: `right` the right wing's offset, the left one mirrored; spread wings
    stretched along the span."""
    pose = Pose(wing_right=right + scale(span, 1, 1))
    return pose | pose.mirrored()


def legs(move):
    """Both legs: `move` for the right leg, the left one mirrored."""
    pose = Pose(leg_right=move)
    return pose | pose.mirrored()


# Poses (offsets from rest). The wing's rest is FOLD, so rot(0, 90, -90 + z) spreads it level with
# the hand lifted z degrees (+z up); the body's rest is PERCH, so rot(-PERCH) lays it level. In
# flight the legs (at the root) are drawn up into the belly; the tail lines up with the body.
LEVEL = Pose(body=rot(-PERCH - 5), head=rot(PERCH + 5) + pos(0, 0, 0.8), tail=rot(-TAIL - 5)) | legs(pos(-1.1, 2.7, 0))
BEATING = SideWing(Beat(0.25, slow_down=0.1), span=SPAN, raised=2, depth=27, sweep=90, hand=None, give=0.4)   # shallow, 4 a second
SPREAD = LEVEL | BEATING.pose()                              # fly's first frame: the middle of the downstroke
GLIDE = LEVEL | wings(rot(0, 86, -82))                       # held out, a little raised and swept back
CROUCH = Pose(body=rot(-12) + pos(0, -0.6, 0), head=rot(8), tail=rot(-6)) | wings(rot(0, 30, 0), span=1)     # take-off: down, wings lifting off the flank
RAISED = Pose(body=rot(-25) + pos(0, -0.3, 0), head=rot(20)) | wings(rot(0, 90, -40))            # take-off: springing, wings high
PUSH = Pose(body=rot(-38) + pos(0, 0.8, 0), head=rot(33), tail=rot(-TAIL - 20)) | legs(rot(-30)) | wings(rot(0, 90, -125))
BRAKING = Pose(body=rot(27), head=rot(-27), tail=rot(-15) + scale(1.8, 1, 1)) | legs(rot(40))   # body up, tail fanned, feet forward
FLARE = BRAKING | wings(rot(0, 100, -60))                    # brake and land: wings up and forward
BRAKE = BRAKING | wings(rot(0, 110, -115))                   # brake and land: the braking stroke
TOUCH = Pose(body=rot(12), head=rot(-12), tail=rot(-8) + scale(1.4, 1, 1)) | wings(rot(0, 80, -50))
GIVE = Pose(body=rot(-10) + pos(0, -0.5, 0), head=rot(8), tail=rot(3)) | wings(rot(0, 40, 0), span=1)
# Eating: on the right foot, the left foot holding the food up to the bill, the head down to it.
HOLD = (Pose(body=rot(-6, 0, 4), head=rot(-28, 0, -4), leg_left=rot(105) + pos(0, 1.5, -0.5), tail=rot(4)))
BITE = HOLD | Pose(head=rot(-38, 8, -4))
# Preening: the bill in the chest feathers, under the left wing, drawn along the tail.
CHEST = Pose(head=rot(-48) + pos(0, -0.3, 0))
UNDER = Pose(head=rot(5, 100, 0) + pos(0, 0.8, 0), wing_left=rot(0, -18, 0), body=rot(0, 0, -4))
ALONG = Pose(head=rot(38, 140, 0) + pos(0, 1, 0), tail=rot(0, -22, 0), body=rot(0, -10, 0))
PUFFED = Pose(body=scale(1.1, 1.04, 1))                      # the rousing shake: feathers on end
# Asleep on its feet: settled onto the legs, feathers puffed, the head drawn down into the shoulders.
ASLEEP = Pose(body=rot(4) + pos(0, -0.8, 0) + scale(1.06, 1.02, 1), head=rot(2) + pos(0, -1.1, 0.9), tail=rot(-4))
STRETCH = (Pose(body=rot(-8, 0, -5), head=rot(4, 0, 5), tail=rot(0, 14, 0), leg_left=rot(-45) + pos(0, 0.8, 0),
                wing_left=rot(60, -60, 0)))                   # waking: the left wing and leg stretched back
# On a shoulder: upright, the tail straight down, the feet together gripping.
PERCHED = Pose(body=rot(30), head=rot(-30), tail=rot(-TAIL + 10)) | legs(rot(0, 0, 6))
POSES = {"level": LEVEL, "spread": SPREAD, "crouch": CROUCH, "raised": RAISED, "push": PUSH, "flare": FLARE,
         "brake": BRAKE, "touch": TOUCH, "give": GIVE, "hold": HOLD, "bite": BITE, "chest": CHEST, "under": UNDER,
         "along": ALONG, "puffed": PUFFED, "asleep": ASLEEP, "stretch": STRETCH, "perched": PERCHED}


def walk(mob):
    """A slow rolling waddle on alternating feet (behaviour.md, Gait): the body tips over the planted
    foot, the head steadies against it, the tail swings late the other way."""
    anim = mob.animation("walk", 0.8, "loop")
    gait.walk(mob, anim, STRIDE, swing=WALK_SWING, body=gait.body_motion(roll=5, heave=0.3))
    gait.follow(anim, "head", "body", lag=0.0, scale=(0, 0, -0.7))       # the head stays near level
    gait.follow(anim, "tail", "body", lag=0.1, scale=(0, -1.5, 0.6))
    return anim


def breathe(mob):
    """Breathing: a small bird's fast, small breath, one in 0.8 s, the body 0 to 4 % wider (0.16 texel on
    the 4-wide torso). It gets no taller: the folded wings lie flush with the back. Head, tail and wings keep
    their size (own_scale)."""
    anim = mob.animation("breathe", 0.8, "loop")
    own_scale(anim, "body", x=1.02 + wave(0.02, 0.8))


def fly(mob):
    """Flapping flight: fast, shallow beats, 4 a second, the head level, the long tail straight behind.
    The body is still: the way it flies is the game's."""
    BEATING.fly(mob, LEVEL)


def take_off(mob):
    """A quick crouch, the wings lift off the flanks, a spring with the first hard downbeat, two fast
    beats with the legs trailing, into fly's first frame."""
    anim = mob.animation("take_off", 0.9, "once")
    t = Timeline(anim)
    late = {"tail": 0.05}
    t.at(0, REST).at(0.15, CROUCH, ease="in").at(0.3, RAISED, ease="out", lag=late)
    t.at(0.45, PUSH, ease="in", lag=late)
    t.at(0.6, LEVEL | wings(rot(0, 90, -45)), lag=late)
    t.at(0.72, LEVEL | wings(rot(0, 90, -125)), ease="in", lag=late)
    t.at(0.9, SPREAD)
    t.write()


def land(mob):
    """From fly's first frame: the body rears up, the tail fans, the feet swing forward, two braking
    strokes; the feet touch down at 0.75 s and stand from then on, the body gives over them and the
    wings fold."""
    anim = mob.animation("land", 1.5, "once")
    t = Timeline(anim)
    late = {"tail": 0.05}
    t.at(0, SPREAD).at(0.2, FLARE, lag=late).at(0.35, BRAKE, ease="in", lag=late)
    t.at(0.5, FLARE, lag=late).at(0.62, BRAKE, ease="in", lag=late)
    t.at(0.75, TOUCH, ease="in", lag=late)
    t.at(0.9, GIVE, ease="out", lag=late)
    t.at(1.25, REST, ease="out", lag={"tail": 0.08}).hold(until=1.5, lag={})
    for part in ("body", "leg_right", "leg_left"):      # it comes down the last texel, so the feet swing clear
        t.add(part, "position", y=lambda t: 1.0 * np.sin(np.pi * np.clip(t / 0.75 * 0.5, 0, 0.5)) ** 2 * (t < 0.75))
    t.write()


def eat_held(mob):
    """On the right foot, the left foot lifts the food to the bill; it bites and turns it once
    (the loop section, 0.6 to 1.6 s), then puts the foot down."""
    anim = mob.animation("eat_held", 2.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})      # so the loop section closes
    t.at(0, REST).at(0.5, HOLD, ease="out", lag={"leg_left": -0.1}).hold(until=1.7)
    t.at(2.1, REST, lag={"leg_left": 0.1})
    t.add("head", "rotation", x=between(wave(-7, 1.0, -0.6), 0.6, 1.6, fade=0.1))
    t.add("leg_left", "rotation", z=between(wave(8, 1.0, -0.4), 0.6, 1.6, fade=0.1))    # the foot turns the seed
    t.write()


def preen(mob):
    """The bill through the chest feathers in nibbles, under the left wing, drawn along the tail and back
    to the chest: the loop section, 0.5 to 4.1 s; the way out a rousing shake."""
    anim = mob.animation("preen", 5.4, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})   # so the loop section closes
    t.at(0, REST).at(0.4, CHEST).hold(until=1.3)
    t.at(1.8, UNDER, lag={"wing_left": 0.1}).hold(until=2.5)
    t.at(3.0, ALONG, lag={"tail": 0.1}).hold(until=3.5)
    t.at(4.0, CHEST, lag={"tail": 0.05}).hold(until=4.1, lag={})
    t.at(4.4, PUFFED).hold(until=4.9)
    t.at(5.3, REST).hold(until=5.4)
    nibbles = wave(4, 0.45)
    t.add("head", "rotation", x=between(nibbles, 0.5, 1.3, fade=0.1) + between(nibbles, 1.8, 2.5, fade=0.08))
    t.add("head", "rotation", z=between(wave(10, 0.4), 4.4, 5.0, fade=0.1))
    t.add("body", "rotation", z=between(wave(4, 0.4, -0.1), 4.45, 5.05, fade=0.1))
    t.add("tail", "rotation", y=between(wave(8, 0.4, -0.2), 4.5, 5.15, fade=0.1))
    t.write()


def sleep(mob):
    """Perched, one action. The way in: it fluffs up, settles onto its legs and draws the
    head down into the shoulders. Asleep (the loop section, 2.2 to 4.2 s, one breath): slow
    breathing. The way out, unhurried: the head comes up and looks round, the left wing and leg
    stretch back together, then a rousing shake."""
    anim = mob.animation("sleep", 10.5, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})   # so the loop section closes
    t.at(0, REST).at(0.8, REST.blend(ASLEEP, 0.4), lag={"head": 0.3})
    t.at(1.8, ASLEEP, lag={"head": 0.3}).hold(until=WAKE, lag={})
    asleep = lambda f: between(f, 2.2, 4.2, fade=0.3)
    t.add("body", "scale", x=asleep(wave(0.015, 2.0)))
    t.add("body", "position", y=asleep(wave(0.08, 2.0)))
    w = WAKE
    t.at(w + 1.0, ASLEEP.blend(REST, 0.6)).hold(until=w + 1.8)                 # the head comes up, looks
    t.at(w + 2.4, REST).hold(until=w + 2.6)
    t.at(w + 3.2, STRETCH, lag={"wing_left": 0.1}).hold(until=w + 3.8)
    t.at(w + 4.3, REST, lag={"wing_left": 0.08})
    t.at(w + 4.6, PUFFED).hold(until=w + 5.1)
    t.at(w + 5.5, REST)
    t.add("head", "rotation", y=between(wave(15, 0.8, -w / 0.8), w + 1.0, w + 1.8, fade=0.15),
          z=between(wave(10, 0.4, -(w + 4.6) / 0.4), w + 4.6, w + 5.2, fade=0.1))
    t.add("body", "rotation", z=between(wave(4, 0.4, -(w + 4.7) / 0.4), w + 4.7, w + 5.3, fade=0.1))
    t.write()


def dance(mob):
    """Dancing to a jukebox: one sway to each side with a step of each foot, the head bobbing down once on the
    way; the loop section, 0.3 to 1.3 s, holds while the music plays."""
    anim = mob.animation("dance", 1.6, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).hold(until=1.6)
    dancing = lambda f: between(f, 0.3, 1.3, fade=0.1)
    beat = lambda t: 2 * np.pi * (np.asarray(t) - 0.3)
    down = lambda t: np.sin(beat(t) / 2) ** 2
    t.add("head", "rotation", x=dancing(lambda t: -16 * down(t)), z=dancing(wave(-5, 1.0, -0.35)))
    t.add("head", "position", y=dancing(lambda t: -0.35 * down(t)))
    t.add("body", "rotation", x=dancing(lambda t: -5 * down(t)), z=dancing(wave(7, 1.0, -0.3)))
    t.add("tail", "rotation", y=dancing(wave(-8, 1.0, -0.4)))
    t.add("leg_right", "position", y=dancing(lambda t: 0.6 * np.maximum(np.sin(beat(t)), 0)))
    t.add("leg_left", "position", y=dancing(lambda t: 0.6 * np.maximum(-np.sin(beat(t)), 0)))
    t.write()


def perch(mob):
    """On a tamed player's shoulder: it steps up, settles upright with the feet together and the tail
    hanging straight down, holds still breathing (the loop section, 0.6 to 1.8 s, one breath), and
    leaves with a little crouch."""
    anim = mob.animation("perch", 2.3, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})
    t.at(0, REST).at(0.5, PERCHED, ease="out", lag={"tail": 0.1}).hold(until=1.9, lag={})
    t.at(2.1, CROUCH).at(2.3, REST)
    t.add("body", "scale", x=between(wave(0.02, 1.2, 0.25) + 0.02, 0.6, 1.8, fade=0.2))
    t.write()


def build():
    mob = Model("parrot")

    # Legs at the root, as the eagle's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(1, 4, 0))
    leg.add(Box("leg_right", (1, 3, 1))).at((1, 1, 0))
    leg.add(Box("foot_right", (2, 1, 3))).at((1, 0, -2))
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 4, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (4, 4, 6))).at((-2, 3, -3))

    head = body.add(Part("head", pivot=(0, 7, -3), rotation=(-PERCH, 0, 0)))   # the neck, at the chest's top
    skull = head.add(Box("skull", (4, 4, 4))).at((-2, 5, -7))
    # The bill: deep and short (note 2: smaller), its lower mandible flush with the chin; the hook in front of it
    # (note 4) starts one below its top and ends one below the chin, so the ridge curves down.
    beak = head.add(Box("bill", (2, 3, 1))).attach(skull, "front", align=["bottom"])
    head.add(Box("hook", (2, 3, 1))).attach(beak, "front", align=["bottom"], offset={"bottom": 1})
    # The grey coat's crest (cockatiel): a box standing on the skull's middle, swept back; shown
    # with that coat only
    crest = head.add(Part("coat_grey_crest", pivot=(0, 9, -6), rotation=(35, 0, 0)))
    crest.add(Box("crest", (2, 4, 1))).at((-1, 8, -6))

    tail = body.add(Part("tail", pivot=(0, 6, 3), rotation=(TAIL, 0, 0)))
    tail.add(Box("tail", (2, 1, 9))).at((-1, 5, 2))   # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top level
    # with the torso's top; the shoulder pivot is on the torso's top edge, so the wing folds about it. The wing
    # begins at the shoulder: a root inside the torso would come up through the back on each downstroke.
    wing = Part("wing_right", pivot=(2, 7, -2), rotation=FOLD)
    wing.add(Box("wing_right", (6, 1, 4))).at((2, 6, -2))
    body.add(wing)
    body.add(mirror(wing))

    walk(mob)
    breathe(mob)
    fly(mob)
    still(mob, "glide", GLIDE)
    strokes(mob, "brake", Beat(0.25), FLARE, BRAKE)
    wing_trims(mob, Pose(tail=rot(-6)) | legs(rot(40)), hand=False)
    take_off(mob)
    land(mob)
    eat_held(mob)
    preen(mob)
    sleep(mob)
    dance(mob)
    perch(mob)

    for coat in COATS:                    # the card's [coats]: a texture each, after the main one
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, PERCH, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, PERCH, blink=True, coat=coat))
    return mob
